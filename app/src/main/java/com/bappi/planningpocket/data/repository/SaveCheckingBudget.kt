package com.bappi.planningpocket.data.repository

import androidx.room.withTransaction
import com.bappi.planningpocket.data.local.PlanningPocketDatabase
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.domain.time.DateRanges
import com.bappi.planningpocket.domain.transaction.TransactionError
import com.bappi.planningpocket.domain.transaction.TransactionInput
import kotlinx.coroutines.flow.first

/** Returns the excess in minor currency units when this save crosses the monthly limit. */
internal suspend fun PlanningPocketDatabase.saveCheckingBudget(
    repository: TransactionRepository, id: String?, input: TransactionInput,
): Outcome<Long?, TransactionError> = withTransaction {
    val month = DateRanges.month(System.currentTimeMillis())
    val budget = if (input.type == TransactionType.EXPENSE &&
        input.transactionDate in month.startMillis until month.endMillis
    ) monthlyBudgetDao().observe(input.currencyCode).first()?.amountMinor else null
    val oldTotal = if (budget == null) 0L else transactionDao()
        .observeTotal("EXPENSE", input.currencyCode, month.startMillis, month.endMillis).first()
    val result = if (id == null) repository.add(input) else repository.update(id, input)
    if (result is Outcome.Failure) return@withTransaction result
    val excess = if (budget != null && oldTotal <= budget) {
        val total = transactionDao().observeTotal("EXPENSE", input.currencyCode, month.startMillis, month.endMillis).first()
        (total - budget).takeIf { it > 0 }
    } else null
    Outcome.Success(excess)
}
