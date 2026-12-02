package com.bappi.planningpocket.data.export

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import org.json.JSONObject
import org.json.JSONTokener

/** Merge backups without replacing local records or preferences. */
class ImportRepository(private val database: PlanningPocketDatabase) {
    class Backup internal constructor(internal val tables: List<Pair<String, List<ContentValues>>>) {
        val recordCount: Int get() = tables.sumOf { it.second.size }
    }
    data class Result(val added: Int, val skipped: Int)

    fun parse(text: String): Backup {
        require(text.length <= 10_000_000)
        val parser = JSONTokener(text)
        val root = parser.nextValue() as? JSONObject ?: error("Expected backup")
        require(parser.nextClean() == '\u0000')
        require(root.get("schemaVersion") in listOf(1, 2, 3) && root.get("app") == "Planning Pocket")
        require(root.get("databaseVersion") in listOf(1, 2, 3, 4, 5, 6, 7))
        val keys = listOf("categories", "transactions", "monthlyBudgets", "goals", "notes") +
            (if (root.getInt("schemaVersion") >= 2) listOf("categoryBudgets") else emptyList()) +
            (if (root.getInt("schemaVersion") >= 3) listOf("reminders") else emptyList())
        val tables = keys.map { key ->
            val array = root.getJSONArray(key)
            require(array.length() <= 50_000)
            val ids = mutableSetOf<String>()
            val rows = (0 until array.length()).map { index ->
                val json = array.getJSONObject(index)
                val values = ContentValues()
                fun string(name: String, max: Int, blank: Boolean = false, nullable: Boolean = false): String? {
                    val value = json.get(name)
                    if (nullable && value == JSONObject.NULL) { values.putNull(name); return null }
                    require(value is String && value.length <= max && (blank || value.isNotBlank()))
                    values.put(name, value)
                    return value
                }
                fun number(name: String, min: Long = 0, max: Long = Long.MAX_VALUE, nullable: Boolean = false): Long? {
                    val value = json.get(name)
                    if (nullable && value == JSONObject.NULL) { values.putNull(name); return null }
                    require(value is Long || value is Int)
                    val n = (value as Number).toLong()
                    require(n in min..max)
                    values.put(name, n)
                    return n
                }
                fun currency() { require(string("currencyCode", 3) in setOf("BDT", "USD", "EUR", "GBP", "INR", "SAR", "AED", "JPY")) }
                fun type() { require(string("type", 7) in setOf("INCOME", "EXPENSE")) }
                fun amount(name: String, min: Long = 1) { number(name, min, 99_999_999_999_999L) }
                if (key != "monthlyBudgets" && key != "categoryBudgets") {
                    string("id", 200); number("createdAt"); number("updatedAt")
                }
                when (key) {
                    "categories" -> { string("name", 100); type(); string("iconKey", 100); number("isDefault", 0, 1); number("sortOrder", Int.MIN_VALUE.toLong(), Int.MAX_VALUE.toLong()) }
                    "transactions" -> {
                        type(); amount("amountMinor"); currency(); string("categoryId", 200)
                        string("title", 100, blank = true); string("note", 1000, blank = true, nullable = true)
                        number("transactionDate"); require(string("paymentMethod", 10) in setOf("CASH", "CARD", "MOBILE"))
                    }
                    "monthlyBudgets" -> { currency(); amount("amountMinor") }
                    "categoryBudgets" -> {
                        val id = string("id", 204)
                        val category = string("categoryId", 200)
                        currency(); amount("amountMinor")
                        require(number("alertThreshold", 1, 100) in listOf(50L, 75L, 90L, 100L))
                        require(id == "$category:${values.getAsString("currencyCode")}")
                    }
                    "goals" -> {
                        string("name", 100); amount("targetAmountMinor"); amount("currentAmountMinor", 0); currency()
                        if (root.getInt("databaseVersion") >= 7) number("reservedMinor", 0, values.getAsLong("currentAmountMinor"))
                        number("targetDate", nullable = true); string("note", 1000, blank = true); string("iconKey", 100)
                    }
                    "notes" -> { string("title", 100); string("body", 10000, blank = true) }
                    "reminders" -> {
                        string("title", 100); string("description", 1000, blank = true)
                        number("scheduledAt", 0, 253402300799999L)
                        require(string("repeatRule", 10) in com.bappi.planningpocket.domain.reminder.ReminderDates.rules)
                        number("enabled", 0, 1)
                    }
                }
                require(ids.add(values.getAsString(if (key == "monthlyBudgets") "currencyCode" else "id")))
                values
            }
            (when (key) { "monthlyBudgets" -> "monthly_budgets"; "categoryBudgets" -> "category_budgets"; else -> key }) to rows
        }
        val categories = tables.first().second.associateBy { it.getAsString("id") }
        tables[1].second.forEach { transaction ->
            val category = categories[transaction.getAsString("categoryId")]
            require(category != null && category.getAsString("type") == transaction.getAsString("type"))
        }
        tables.find { it.first == "category_budgets" }?.second?.forEach { budget ->
            require(categories[budget.getAsString("categoryId")]?.getAsString("type") == "EXPENSE")
        }
        return Backup(tables)
    }

    suspend fun restore(backup: Backup): Result = database.withTransaction {
        val db = database.openHelper.writableDatabase
        var added = 0
        var skipped = 0
        for ((table, rows) in backup.tables) for (row in rows) {
            val key = if (table == "monthly_budgets") "currencyCode" else "id"
            val exists = db.query("SELECT * FROM $table WHERE $key = ?", arrayOf(row.getAsString(key))).use { cursor ->
                if (!cursor.moveToFirst()) false else {
                    // Names/icons can change after a backup. Keep the local label for the same ID,
                    // but reject a type mismatch so expenses cannot become income categories.
                    if (table == "categories") for (field in listOf("type")) {
                        require(cursor.getString(cursor.getColumnIndexOrThrow(field)) == row.getAsString(field))
                    }
                    true
                }
            }
            if (exists) skipped++ else {
                db.insert(table, SQLiteDatabase.CONFLICT_ABORT, row)
                added++
            }
        }
        Result(added, skipped)
    }
}
