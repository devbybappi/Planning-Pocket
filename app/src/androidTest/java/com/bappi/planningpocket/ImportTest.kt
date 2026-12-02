package com.bappi.planningpocket

import kotlinx.coroutines.flow.first
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bappi.planningpocket.data.export.*
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.local.entity.*
import com.bappi.planningpocket.data.settings.AppSettings
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class ImportTest {
    @Test fun filePreviewDoesNotMutateDataAndUnreadableFileReportsError() = runBlocking {
        val instrumentation = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext.applicationContext as PlanningPocketApp
        val file = java.io.File(app.cacheDir, "import-test-${UUID.randomUUID()}.json")
        lateinit var model: com.bappi.planningpocket.ui.settings.ImportViewModel
        try {
            file.writeText(app.container.exportRepository.render(ExportFormat.JSON), Charsets.UTF_8)
            instrumentation.runOnMainSync {
                model = com.bappi.planningpocket.ui.settings.ImportViewModel(app)
                model.read(android.net.Uri.fromFile(file))
            }
            kotlinx.coroutines.withTimeout(15000) { while (model.busy) kotlinx.coroutines.delay(100) }
            assertNotNull(model.pending)
            assertNull(model.result)
            instrumentation.runOnMainSync { model.cancel() }
            assertNull(model.pending)
            file.delete()
            instrumentation.runOnMainSync { model.read(android.net.Uri.fromFile(file)) }
            kotlinx.coroutines.withTimeout(15000) { while (model.busy) kotlinx.coroutines.delay(100) }
            assertEquals(R.string.import_error, model.message)
        } finally { file.delete() }
    }

    @Test fun roundTripPreservesPrecisionAndRepeatRestoreSkipsExistingRecords() = runBlocking {
        withDatabases { source, target, settings ->
            seed(source)
            val importer = ImportRepository(target)
            val backup = importer.parse(ExportRepository(source, settings).render(ExportFormat.JSON))
            assertEquals(7, importer.restore(backup).added)
            val category = target.categoryDao().getById("z-category")!!
            target.categoryDao().update(category.copy(name = "Renamed locally"))
            assertEquals(7, importer.restore(backup).skipped)
            val json = JSONObject(ExportRepository(target, settings).render(ExportFormat.JSON))
            assertEquals(99_999_999_999_999L, json.getJSONArray("transactions").getJSONObject(0).getLong("amountMinor"))
            assertEquals("বাংলা", json.getJSONArray("notes").getJSONObject(0).getString("body"))
            assertEquals(123L, json.getJSONArray("goals").getJSONObject(0).getLong("currentAmountMinor"))
            assertEquals(100L, target.transactionDao().observeReserved("JPY").first())
            assertEquals(75, json.getJSONArray("categoryBudgets").getJSONObject(0).getInt("alertThreshold"))
            assertEquals("WEEKLY", json.getJSONArray("reminders").getJSONObject(0).getString("repeatRule"))
            assertEquals("Renamed locally", json.getJSONArray("categories").getJSONObject(0).getString("name"))
        }
    }

    @Test fun invalidBackupAndConflictingCategoryNeverLeavePartialRecords() = runBlocking {
        withDatabases { source, target, settings ->
            seed(source)
            val text = ExportRepository(source, settings).render(ExportFormat.JSON)
            val importer = ImportRepository(target)
            fun invalid(change: (JSONObject) -> Unit) {
                val json = JSONObject(text).also(change)
                assertTrue(runCatching { importer.parse(json.toString()) }.isFailure)
            }
            invalid { it.put("schemaVersion", 99) }
            invalid { it.getJSONArray("transactions").getJSONObject(0).put("amountMinor", 1.5) }
            invalid { it.getJSONArray("transactions").getJSONObject(0).put("currencyCode", "XYZ") }
            invalid { it.getJSONArray("transactions").getJSONObject(0).put("categoryId", "missing") }
            invalid { it.getJSONArray("notes").put(it.getJSONArray("notes").getJSONObject(0)) }
            invalid { it.getJSONArray("categoryBudgets").getJSONObject(0).put("id", "invalid") }
            invalid { it.getJSONArray("categoryBudgets").getJSONObject(0).put("alertThreshold", 101) }
            invalid { it.getJSONArray("reminders").getJSONObject(0).put("repeatRule", "INVALID") }
            assertTrue(runCatching { importer.parse(text + " trailing") }.isFailure)
            target.categoryDao().insert(CategoryEntity("z-category", "Different", TransactionType.INCOME, "restaurant", false, 0, 1, 2))
            source.categoryDao().insert(CategoryEntity("a-new", "New", TransactionType.EXPENSE, "restaurant", false, 0, 1, 2))
            val backup = importer.parse(ExportRepository(source, settings).render(ExportFormat.JSON))
            assertTrue(runCatching { importer.restore(backup) }.isFailure)
            val after = JSONObject(ExportRepository(target, settings).render(ExportFormat.JSON))
            assertEquals(1, after.getJSONArray("categories").length())
            assertEquals(0, after.getJSONArray("transactions").length())
            assertEquals(0, after.getJSONArray("notes").length())
        }
    }

    private suspend fun seed(db: PlanningPocketDatabase) {
        db.categoryDao().insert(CategoryEntity("z-category", "Food", TransactionType.EXPENSE, "restaurant", false, 0, 1, 2))
        db.transactionDao().insert(TransactionEntity("entry", TransactionType.EXPENSE, 99_999_999_999_999L, "BDT", "z-category", "Lunch", null, 100, PaymentMethod.CASH, 1, 2))
        db.monthlyBudgetDao().save(MonthlyBudgetEntity("JPY", 1000))
        db.goalDao().insert(GoalEntity("goal", "Trip", 1000, 123, "JPY", null, "", "flight", 1, 2, reservedMinor = 100))
        db.noteDao().insert(NoteEntity("note", "Plan", "বাংলা", 1, 2))
        db.categoryBudgetDao().save(CategoryBudgetEntity("z-category:BDT", "z-category", "BDT", 50000, 75))
        db.reminderDao().save(ReminderEntity("reminder", "Pay bill", "বাংলা", 1000, "WEEKLY", false, 1, 2))
    }

    @Test fun legacyBackupStillRestores() = runBlocking {
        withDatabases { source, target, settings ->
            seed(source)
            val old = JSONObject(ExportRepository(source, settings).render(ExportFormat.JSON))
                .put("schemaVersion", 1).put("databaseVersion", 4)
            old.remove("categoryBudgets")
            old.remove("reminders")
            val importer = ImportRepository(target)
            assertEquals(5, importer.restore(importer.parse(old.toString())).added)
        }
    }

    private suspend fun withDatabases(block: suspend (PlanningPocketDatabase, PlanningPocketDatabase, AppSettings) -> Unit) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val source = Room.inMemoryDatabaseBuilder(context, PlanningPocketDatabase::class.java).build()
        val target = Room.inMemoryDatabaseBuilder(context, PlanningPocketDatabase::class.java).build()
        val name = "import-${UUID.randomUUID()}"
        try { block(source, target, AppSettings(context, name)) }
        finally { source.close(); target.close(); context.deleteSharedPreferences(name) }
    }
}
