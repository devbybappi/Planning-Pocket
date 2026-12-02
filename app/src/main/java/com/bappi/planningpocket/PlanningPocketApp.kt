package com.bappi.planningpocket

import com.bappi.planningpocket.data.repository.saveCheckingBudget
import com.bappi.planningpocket.domain.transaction.TransactionInput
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
class AppContainer(context: Context, account: com.bappi.planningpocket.data.auth.AccountStorage, isActive: () -> Boolean = { true }) {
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
    private val stores = java.util.concurrent.ConcurrentHashMap<String, AppContainer>()
    val session = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    private val firebase get() = com.google.firebase.auth.FirebaseAuth.getInstance()
    private fun verifiedUid() = firebase.currentUser?.takeIf { it.isEmailVerified }?.uid
    val container: AppContainer
        @Synchronized get() {
            val uid = verifiedUid()
            val key = uid ?: "signed_out"
            return stores.getOrPut(key) {
                val storage = uid?.let(com.bappi.planningpocket.data.auth.AccountStorage::forUser)
                    ?: com.bappi.planningpocket.data.auth.AccountStorage.signedOut
                AppContainer(this, storage) { uid != null && uid == verifiedUid() }.also { created ->
                    appScope.launch { created.categoryRepository.ensureDefaults() }
                }
            }
        }

    override fun onCreate() {
        super.onCreate()
        firebase.addAuthStateListener {
            val user = it.currentUser
            val previous = session.value
            session.value = user?.takeIf { account -> account.isEmailVerified }?.uid
            appScope.launch {
                try {
                    previous?.let { id -> stores[id]?.reminderManager?.cancelScheduled() }
                    container.reminderManager.refresh()
                }
                catch (e: Exception) { android.util.Log.e("PlanningPocket", "Could not schedule reminders", e) }
            }
        }
        appScope.launch {
            com.bappi.planningpocket.data.auth.AuthProvider.changes.collect {
                try {
                    val previous = session.value
                    session.value = verifiedUid()
                    if (previous != session.value) {
                        previous?.let { id -> stores[id]?.reminderManager?.cancelScheduled() }
                        container.reminderManager.refresh()
                    }
                } catch (e: Exception) {
                    android.util.Log.e("PlanningPocket", "Could not update account reminders", e)
                }
            }
        }
    }
}
