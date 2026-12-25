package com.bappi.planningpocket

import com.bappi.planningpocket.data.repository.saveCheckingBudget
import com.bappi.planningpocket.domain.transaction.TransactionInput
import com.bappi.planningpocket.data.auth.AccountStorage
import android.app.Application
import android.content.Context
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.repository.CategoryRepository
import com.bappi.planningpocket.data.repository.TransactionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Builds the database and repositories once for the whole app (simple manual wiring,
 * no extra dependency-injection library).
 *
 * In a ViewModel: (application as PlanningPocketApp).container.transactionRepository
 */
class AppContainer(context: Context, account: AccountStorage, isActive: () -> Boolean = { true }) {
    val settings = com.bappi.planningpocket.data.settings.AppSettings(context, account.preferencesName)
    private val database = PlanningPocketDatabase.create(context, account.databaseName)
    val exportRepository = com.bappi.planningpocket.data.export.ExportRepository(database, settings)
    val importRepository = com.bappi.planningpocket.data.export.ImportRepository(database)

    val categoryRepository = CategoryRepository(database.categoryDao())
    val monthlyBudgetDao = database.monthlyBudgetDao()
    val categoryBudgetDao = database.categoryBudgetDao()
    val goalDao = database.goalDao()
    val noteDao = database.noteDao()
    val reminderDao = database.reminderDao()
    val reminderManager = com.bappi.planningpocket.data.reminder.ReminderManager(context.applicationContext, reminderDao, isActive)
    internal suspend fun saveTransaction(id: String?, input: TransactionInput) =
        database.saveCheckingBudget(transactionRepository, id, input)

    val transactionRepository = TransactionRepository(
        transactionDao = database.transactionDao(),
        categoryDao = database.categoryDao(),
    )
}

class PlanningPocketApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this, AccountStorage.local(this))
        appScope.launch {
            container.categoryRepository.ensureDefaults()
            try {
                container.reminderManager.refresh()
            } catch (error: Exception) {
                android.util.Log.e("PlanningPocket", "Could not schedule reminders", error)
            }
        }
    }
}
