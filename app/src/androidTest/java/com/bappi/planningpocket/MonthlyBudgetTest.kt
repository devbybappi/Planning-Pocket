package com.bappi.planningpocket

import com.bappi.planningpocket.data.repository.*
import com.bappi.planningpocket.domain.transaction.TransactionInput
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.data.local.entity.PaymentMethod
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.local.entity.MonthlyBudgetEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MonthlyBudgetTest {
    @Test fun savingAnExpenseWarnsOnlyWhenItCrossesTheLimit() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PlanningPocketDatabase::class.java).build()
        try {
            val repo = TransactionRepository(db.transactionDao(), db.categoryDao())
            CategoryRepository(db.categoryDao()).ensureDefaults()
            db.monthlyBudgetDao().save(MonthlyBudgetEntity("BDT", 1000))
            val expense = TransactionInput(TransactionType.EXPENSE, 1000, "BDT", "default_expense_transport", "", null, System.currentTimeMillis(), PaymentMethod.CASH)
            assertEquals(Outcome.Success(null), db.saveCheckingBudget(repo, null, expense))
            val id = repo.observeRecent(1).first().single().transaction.id
            assertEquals(Outcome.Success(1L), db.saveCheckingBudget(repo, id, expense.copy(amountMinor = 1001)))
            assertEquals(Outcome.Success(null), db.saveCheckingBudget(repo, id, expense.copy(amountMinor = 1001)))
            assertEquals(Outcome.Success(null), db.saveCheckingBudget(repo, null, expense.copy(currencyCode = "USD")))
            assertEquals(Outcome.Success(null), db.saveCheckingBudget(repo, null, expense.copy(transactionDate = 1)))
        } finally { db.close() }
    }

    @Test
    fun budgetsRemainIndependentPerCurrency() = runBlocking {
        val database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            PlanningPocketDatabase::class.java,
        ).build()
        try {
            val budgets = database.monthlyBudgetDao()
            assertNull(budgets.observe("BDT").first())
            budgets.save(MonthlyBudgetEntity("BDT", 500_000))
            budgets.save(MonthlyBudgetEntity("USD", 10_000))
            budgets.save(MonthlyBudgetEntity("BDT", 600_000))
            assertEquals(600_000L, budgets.observe("BDT").first()?.amountMinor)
            assertEquals(10_000L, budgets.observe("USD").first()?.amountMinor)
        } finally {
            database.close()
        }
    }
}
