package com.bappi.planningpocket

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
