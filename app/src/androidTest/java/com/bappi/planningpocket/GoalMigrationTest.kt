package com.bappi.planningpocket

import android.database.sqlite.SQLiteDatabase
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class GoalMigrationTest {
    @Test fun upgradingVersionTwoPreservesTransactionsAndBudgets() = runBlocking { checkMigration(2) }
    @Test fun upgradingVersionThreePreservesGoalProgress() = runBlocking { checkMigration(3) }
    @Test fun upgradingVersionFourPreservesNotes() = runBlocking { checkMigration(4) }
    @Test fun upgradingVersionFivePreservesCategoryBudgets() = runBlocking { checkMigration(5) }

    @Test fun upgradingVersionSixKeepsPriorProgressUnreserved() = runBlocking { checkMigration(6) }

    private suspend fun checkMigration(version: Int) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val name = "goal-migration-${UUID.randomUUID()}.db"
        val path = context.getDatabasePath(name)
        path.parentFile!!.mkdirs()
        val schema = JSONObject(instrumentation.context.assets.open("com.bappi.planningpocket.data.local.PlanningPocketDatabase/$version.json").bufferedReader().use { it.readText() }).getJSONObject("database")
        try {
            SQLiteDatabase.openOrCreateDatabase(path, null).use { old ->
                val entities = schema.getJSONArray("entities")
                for (i in 0 until entities.length()) {
                    val entity = entities.getJSONObject(i)
                    fun sql(value: String) = value.replace("\${TABLE_NAME}", entity.getString("tableName"))
                    old.execSQL(sql(entity.getString("createSql")))
                    val indices = entity.optJSONArray("indices") ?: org.json.JSONArray()
                    for (j in 0 until indices.length()) old.execSQL(sql(indices.getJSONObject(j).getString("createSql")))
                }
                val setup = schema.getJSONArray("setupQueries")
                for (i in 0 until setup.length()) old.execSQL(setup.getString(i))
                old.execSQL("INSERT INTO categories VALUES ('test-category','Food','EXPENSE','restaurant',0,0,1,1)")
                old.execSQL("INSERT INTO transactions VALUES ('test-transaction','EXPENSE',12345,'BDT','test-category','Preserved','note',1,'CASH',1,1)")
                old.execSQL("INSERT INTO monthly_budgets VALUES ('BDT',500000)")
                if (version >= 3) old.execSQL("INSERT INTO goals VALUES ('saved-goal','Laptop',100000,25000,'BDT',NULL,'Keep this','laptop',1,2)")
                if (version >= 4) old.execSQL("INSERT INTO notes VALUES ('saved-note','Plan','Keep this note',1,2)")
                if (version >= 5) old.execSQL("INSERT INTO category_budgets VALUES ('test-category:BDT','test-category','BDT',10000,75)")
                old.version = version
            }
            val upgraded = PlanningPocketDatabase.create(context, name)
            try {
                assertEquals(500000L, upgraded.monthlyBudgetDao().observe("BDT").first()?.amountMinor)
                upgraded.openHelper.readableDatabase.query("SELECT amountMinor FROM transactions WHERE id='test-transaction'").use { cursor ->
                    check(cursor.moveToFirst()); assertEquals(12345L, cursor.getLong(0))
                }
                if (version == 2) assertEquals(0, upgraded.goalDao().observeAll().first().size)
                else assertEquals(25000L, upgraded.goalDao().observeAll().first().single().currentAmountMinor)
                assertEquals(0L, upgraded.transactionDao().observeReserved("BDT").first())
                assertEquals(if (version >= 4) 1 else 0, upgraded.noteDao().observeAll().first().size)
                if (version >= 4) assertEquals("Keep this note", upgraded.noteDao().observeAll().first().single().body)
                assertEquals(if (version >= 5) 1 else 0, upgraded.categoryBudgetDao().observeAll().first().size)
                assertEquals(0, upgraded.reminderDao().observeAll().first().size)
            } finally { upgraded.close() }
        } finally { context.deleteDatabase(name) }
    }
}
