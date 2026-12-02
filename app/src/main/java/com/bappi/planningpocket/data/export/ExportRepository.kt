package com.bappi.planningpocket.data.export

import androidx.room.withTransaction
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.settings.AppSettings
import com.bappi.planningpocket.domain.money.Money
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal

enum class ExportFormat { JSON, CSV }

class ExportRepository(private val database: PlanningPocketDatabase, private val settings: AppSettings) {
    suspend fun render(format: ExportFormat): String = when (format) {
        ExportFormat.JSON -> backup().toString(2)
        ExportFormat.CSV -> transactionsCsv()
    }

    private suspend fun backup(): JSONObject = database.withTransaction {
        val root = JSONObject().put("schemaVersion", 3).put("databaseVersion", database.openHelper.readableDatabase.version)
            .put("app", "Planning Pocket").put("exportedAt", System.currentTimeMillis())
        // A single read transaction keeps related records consistent during export.
        for ((key, table) in listOf("categories" to "categories", "transactions" to "transactions", "monthlyBudgets" to "monthly_budgets", "goals" to "goals", "notes" to "notes", "categoryBudgets" to "category_budgets", "reminders" to "reminders")) {
            val rows = JSONArray()
            database.openHelper.readableDatabase.query("SELECT * FROM $table ORDER BY 1").use { cursor ->
                while (cursor.moveToNext()) {
                    val row = JSONObject()
                    for (column in 0 until cursor.columnCount) {
                        val value: Any = when (cursor.getType(column)) {
                            android.database.Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                            android.database.Cursor.FIELD_TYPE_INTEGER -> cursor.getLong(column)
                            else -> cursor.getString(column)
                        }
                        row.put(cursor.getColumnName(column), value)
                    }
                    rows.put(row)
                }
            }
            root.put(key, rows)
        }
        root.put("settings", JSONObject().put("appearance", settings.appearance.value.name).put("defaultCurrency", settings.currency.value))
    }

    private suspend fun transactionsCsv(): String = database.withTransaction {
        buildString {
            append("id,type,amount,currency,category,title,note,paymentMethod,transactionDateEpochMillis,createdAtEpochMillis,updatedAtEpochMillis\r\n")
            database.openHelper.readableDatabase.query("SELECT t.*, c.name AS categoryName FROM transactions t JOIN categories c ON c.id=t.categoryId ORDER BY t.transactionDate, t.id").use { cursor ->
                fun text(name: String): String = cursor.getColumnIndexOrThrow(name).let { if (cursor.isNull(it)) "" else cursor.getString(it) }
                fun number(name: String) = cursor.getLong(cursor.getColumnIndexOrThrow(name))
                while (cursor.moveToNext()) {
                    val currency = text("currencyCode")
                    val amount = BigDecimal.valueOf(number("amountMinor"), Money.fractionDigits(currency)).toPlainString()
                    val cells = listOf(text("id"), text("type"), amount, currency, text("categoryName"), text("title"), text("note"), text("paymentMethod"), number("transactionDate").toString(), number("createdAt").toString(), number("updatedAt").toString())
                    append(cells.joinToString(",", transform = ::csvCell)).append("\r\n")
                }
            }
        }
    }

    private fun csvCell(value: String): String {
        // Keep user-entered text from being interpreted as spreadsheet formulas.
        val safe = if (value.trimStart().firstOrNull() in listOf('=', '+', '-', '@') || value.startsWith('\t') || value.startsWith('\r')) "'$value" else value
        return "\"" + safe.replace("\"", "\"\"") + "\""
    }
}
