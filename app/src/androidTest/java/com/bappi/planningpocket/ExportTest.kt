package com.bappi.planningpocket

import android.content.Context
import android.net.Uri
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.bappi.planningpocket.data.export.*
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.local.entity.*
import com.bappi.planningpocket.data.settings.AppSettings
import com.bappi.planningpocket.ui.settings.ExportViewModel
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ExportTest {
    @Test fun backupKeepsExactAmountsRelationsAndUnicodeAndCsvEscapesText() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, PlanningPocketDatabase::class.java).build()
        val preferencesName = "export-${UUID.randomUUID()}"
        try {
            val settings = AppSettings(context, preferencesName)
            settings.setCurrency("JPY")
            val category = CategoryEntity("category", "Food, drink", TransactionType.EXPENSE, "restaurant", false, 0, 1, 2)
            db.categoryDao().insert(category)
            db.transactionDao().insert(TransactionEntity("entry", TransactionType.EXPENSE, 99_999_999_999_999L, "BDT", category.id, "=1+1", "সঞ্চয়, \"quoted\"\nsecond line", 100, PaymentMethod.CASH, 1, 2))
            db.transactionDao().insert(TransactionEntity("yen", TransactionType.INCOME, 123, "JPY", category.id, "JPY", null, 101, PaymentMethod.CARD, 1, 2))
            db.monthlyBudgetDao().save(MonthlyBudgetEntity("BDT", 500000))
            db.goalDao().insert(GoalEntity("goal", "Laptop", 500000, 150000, "BDT", null, "", "laptop", 1, 2))
            db.noteDao().insert(NoteEntity("note", "Plan", "বাংলা", 1, 2))
            val repository = ExportRepository(db, settings)
            val json = JSONObject(repository.render(ExportFormat.JSON))
            assertEquals(3, json.getInt("schemaVersion"))
            val transaction = json.getJSONArray("transactions").getJSONObject(0)
            assertEquals(99_999_999_999_999L, transaction.getLong("amountMinor"))
            assertEquals(category.id, transaction.getString("categoryId"))
            assertEquals("সঞ্চয়, \"quoted\"\nsecond line", transaction.getString("note"))
            assertTrue(json.getJSONArray("transactions").getJSONObject(1).isNull("note"))
            assertEquals(500000L, json.getJSONArray("monthlyBudgets").getJSONObject(0).getLong("amountMinor"))
            assertEquals(150000L, json.getJSONArray("goals").getJSONObject(0).getLong("currentAmountMinor"))
            assertEquals("বাংলা", json.getJSONArray("notes").getJSONObject(0).getString("body"))
            assertEquals("JPY", json.getJSONObject("settings").getString("defaultCurrency"))
            val csv = repository.render(ExportFormat.CSV)
            assertTrue(csv.contains("\"999999999999.99\",\"BDT\""))
            assertTrue(csv.contains("\"123\",\"JPY\""))
            assertTrue(csv.contains("\"'=1+1\""))
            assertTrue(csv.contains("\"সঞ্চয়, \"\"quoted\"\"\nsecond line\""))
        } finally { db.close(); context.deleteSharedPreferences(preferencesName) }
    }

    @Test fun exportWritesUtf8AndReportsFileErrors() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as PlanningPocketApp
        val output = File(app.cacheDir, "export-test-${UUID.randomUUID()}.json")
        lateinit var model: ExportViewModel
        try {
            instrumentation.runOnMainSync { model = ExportViewModel(app); model.export(Uri.fromFile(output), ExportFormat.JSON) }
            withTimeout(15000) { while (model.busy) delay(100) }
            assertEquals(R.string.export_success, model.message)
            assertEquals(3, JSONObject(output.readText(Charsets.UTF_8)).getInt("schemaVersion"))
            val missing = File(app.cacheDir, "missing-${UUID.randomUUID()}/export.json")
            instrumentation.runOnMainSync { model.export(Uri.fromFile(missing), ExportFormat.CSV) }
            withTimeout(15000) { while (model.busy) delay(100) }
            assertEquals(R.string.export_error, model.message)
        } finally { output.delete() }
    }
}
