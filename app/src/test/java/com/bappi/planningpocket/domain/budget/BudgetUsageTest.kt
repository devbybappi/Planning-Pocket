package com.bappi.planningpocket.domain.budget

import org.junit.Assert.assertEquals
import org.junit.Test

class BudgetUsageTest {
    @Test fun thresholdsRespectExactMinorUnits() {
        assertEquals(BudgetStatus.UNDER, budgetStatus(7499, 10000, 75))
        assertEquals(BudgetStatus.NEAR, budgetStatus(7500, 10000, 75))
        assertEquals(BudgetStatus.AT, budgetStatus(10000, 10000, 75))
        assertEquals(BudgetStatus.OVER, budgetStatus(10001, 10000, 75))
        assertEquals(BudgetStatus.UNDER, budgetStatus(9999, 10000, 100))
    }
    @Test fun largeAmountsDoNotOverflowDuringComparison() {
        assertEquals(BudgetStatus.NEAR, budgetStatus(Long.MAX_VALUE - 1, Long.MAX_VALUE, 90))
        assertEquals(BudgetStatus.UNDER, budgetStatus(0, 1, 50))
    }
}
