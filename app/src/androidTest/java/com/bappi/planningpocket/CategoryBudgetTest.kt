package com.bappi.planningpocket

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.local.entity.*
import com.bappi.planningpocket.data.repository.TransactionRepository
import com.bappi.planningpocket.domain.time.DateRanges
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CategoryBudgetTest {
    @Test fun monthlyTotalsExcludeOtherCurrenciesCategoriesAndMonthBoundaries() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PlanningPocketDatabase::class.java).build()
        try {
            for (id in listOf("food", "travel")) db.categoryDao().insert(CategoryEntity(id, id, TransactionType.EXPENSE, "restaurant", false, 0, 1, 1))
            val month = DateRanges.month(System.currentTimeMillis())
            suspend fun entry(id: String, category: String, currency: String, amount: Long, date: Long) {
                db.transactionDao().insert(TransactionEntity(id, TransactionType.EXPENSE, amount, currency, category, "", null, date, PaymentMethod.CASH, 1, 1))
            }
            entry("start", "food", "BDT", 7500, month.startMillis)
            entry("last", "food", "BDT", 100, month.endMillis - 1)
            entry("old", "food", "BDT", 999, month.startMillis - 1)
            entry("next", "food", "BDT", 999, month.endMillis)
            entry("usd", "food", "USD", 2500, month.startMillis)
            entry("travel", "travel", "BDT", 3000, month.startMillis)
            val dao = db.categoryBudgetDao()
            dao.save(CategoryBudgetEntity("food:BDT", "food", "BDT", 10000, 75))
            dao.save(CategoryBudgetEntity("food:USD", "food", "USD", 5000, 90))
            dao.save(CategoryBudgetEntity("food:BDT", "food", "BDT", 20000, 50))
            assertEquals(2, dao.observeAll().first().size)
            val repository = TransactionRepository(db.transactionDao(), db.categoryDao())
            val totals = repository.observeTotalsByCategory(TransactionType.EXPENSE, "BDT", month).first().associate { it.categoryId to it.totalMinor }
            assertEquals(7600L, totals["food"])
            assertEquals(3000L, totals["travel"])
            assertEquals(2500L, repository.observeTotalsByCategory(TransactionType.EXPENSE, "USD", month).first().single().totalMinor)
            dao.delete("food:BDT")
            assertEquals("USD", dao.observeAll().first().single().currencyCode)
            assertEquals(6, repository.observeCount().first())
        } finally { db.close() }
    }
}
