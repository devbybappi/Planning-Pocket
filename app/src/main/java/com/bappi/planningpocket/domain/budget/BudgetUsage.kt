package com.bappi.planningpocket.domain.budget

enum class BudgetStatus { UNDER, NEAR, AT, OVER }

/** Integer comparison preserves exact threshold boundaries, including large amounts. */
fun budgetStatus(spent: Long, limit: Long, threshold: Int): BudgetStatus {
    require(spent >= 0 && limit > 0 && threshold in 1..100)
    return when {
        spent > limit -> BudgetStatus.OVER
        spent == limit -> BudgetStatus.AT
        java.math.BigInteger.valueOf(spent).multiply(java.math.BigInteger.valueOf(100)) >=
            java.math.BigInteger.valueOf(limit).multiply(java.math.BigInteger.valueOf(threshold.toLong())) -> BudgetStatus.NEAR
        else -> BudgetStatus.UNDER
    }
}
