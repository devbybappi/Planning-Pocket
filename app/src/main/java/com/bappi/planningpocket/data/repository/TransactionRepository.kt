package com.bappi.planningpocket.data.repository

import android.database.sqlite.SQLiteConstraintException
import com.bappi.planningpocket.data.local.dao.CategoryDao
import com.bappi.planningpocket.data.local.dao.TransactionDao
import com.bappi.planningpocket.data.local.entity.CategoryTotal
import com.bappi.planningpocket.data.local.entity.TransactionEntity
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.data.local.entity.TransactionWithCategory
import com.bappi.planningpocket.domain.time.TimeRange
import com.bappi.planningpocket.domain.transaction.TransactionError
import com.bappi.planningpocket.domain.transaction.TransactionInput
import com.bappi.planningpocket.domain.transaction.TransactionValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

/** What the History screen's search box and filter chips produce. Defaults mean "everything". */
data class TransactionFilter(
    val type: TransactionType? = null,
    val categoryId: String? = null,
    val currencyCode: String? = null,
    val range: TimeRange = TimeRange.ALL,
    val query: String = "",
)

/** Income, expense and balance for one currency over one period. */
data class PeriodSummary(
    val currencyCode: String,
    val incomeMinor: Long,
    val expenseMinor: Long,
    val reservedMinor: Long = 0,
) {
    val balanceMinor: Long get() = incomeMinor - expenseMinor - reservedMinor
}

class TransactionRepository(
    private val transactionDao: TransactionDao,
    private val categoryDao: CategoryDao,
    private val now: () -> Long = System::currentTimeMillis,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) {

    // ---- Reading ----

    fun observe(filter: TransactionFilter = TransactionFilter()): Flow<List<TransactionWithCategory>> =
        transactionDao.observeFiltered(
            type = filter.type?.name,
            categoryId = filter.categoryId,
            currencyCode = filter.currencyCode,
            startMillis = filter.range.startMillis,
            endMillis = filter.range.endMillis,
            query = filter.query.trim(),
        )

    fun observeRecent(limit: Int = 5): Flow<List<TransactionWithCategory>> =
        transactionDao.observeRecent(limit)

    fun observeById(id: String): Flow<TransactionWithCategory?> = transactionDao.observeById(id)

    fun observeSummary(currencyCode: String, range: TimeRange): Flow<PeriodSummary> =
        combine(
            transactionDao.observeTotal(
                TransactionType.INCOME.name, currencyCode, range.startMillis, range.endMillis,
            ),
            transactionDao.observeTotal(
                TransactionType.EXPENSE.name, currencyCode, range.startMillis, range.endMillis,
            ),
        ) { income, expense -> PeriodSummary(currencyCode, income, expense) }

    /** The dashboard's "current balance": every transaction ever, in one currency. */
    fun observeBalance(currencyCode: String): Flow<PeriodSummary> =
        combine(observeSummary(currencyCode, TimeRange.ALL), transactionDao.observeReserved(currencyCode)) { totals, reserved ->
            totals.copy(reservedMinor = reserved)
        }

    fun observeTotalsByCategory(
        type: TransactionType,
        currencyCode: String,
        range: TimeRange,
    ): Flow<List<CategoryTotal>> =
        transactionDao.observeTotalsByCategory(
            type.name, currencyCode, range.startMillis, range.endMillis,
        )

    fun observeCount(): Flow<Int> = transactionDao.observeCount()

    // ---- Writing ----

    /** Returns the new transaction's id, or the first problem found. */
    suspend fun add(input: TransactionInput): Outcome<String, TransactionError> {
        checkInput(input)?.let { return Outcome.Failure(it) }

        val timestamp = now()
        val entity = input.toEntity(id = newId(), createdAt = timestamp, updatedAt = timestamp)
        return try {
            transactionDao.insert(entity)
            Outcome.Success(entity.id)
        } catch (e: SQLiteConstraintException) {
            // The category vanished between checkInput and insert.
            Outcome.Failure(TransactionError.CATEGORY_NOT_FOUND)
        }
    }

    suspend fun update(id: String, input: TransactionInput): Outcome<Unit, TransactionError> {
        val existing = transactionDao.getById(id)
            ?: return Outcome.Failure(TransactionError.TRANSACTION_NOT_FOUND)
        checkInput(input)?.let { return Outcome.Failure(it) }

        val entity = input.toEntity(id = id, createdAt = existing.createdAt, updatedAt = now())
        return try {
            if (transactionDao.update(entity) == 0) {
                Outcome.Failure(TransactionError.TRANSACTION_NOT_FOUND)
            } else {
                Outcome.Success(Unit)
            }
        } catch (e: SQLiteConstraintException) {
            Outcome.Failure(TransactionError.CATEGORY_NOT_FOUND)
        }
    }

    suspend fun delete(id: String): Outcome<Unit, TransactionError> =
        if (transactionDao.deleteById(id) == 0) {
            Outcome.Failure(TransactionError.TRANSACTION_NOT_FOUND)
        } else {
            Outcome.Success(Unit)
        }

    // ---- Internals ----

    /** Rules that don't need the database, then the category rules that do. */
    private suspend fun checkInput(input: TransactionInput): TransactionError? {
        TransactionValidator.validate(input)?.let { return it }

        val category = categoryDao.getById(input.categoryId)
            ?: return TransactionError.CATEGORY_NOT_FOUND
        if (category.type != input.type) return TransactionError.CATEGORY_TYPE_MISMATCH
        return null
    }

    private fun TransactionInput.toEntity(id: String, createdAt: Long, updatedAt: Long) =
        TransactionEntity(
            id = id,
            type = type,
            amountMinor = amountMinor,
            currencyCode = currencyCode,
            categoryId = categoryId,
            title = title.trim(),
            note = note?.trim()?.takeIf { it.isNotEmpty() },
            transactionDate = transactionDate,
            paymentMethod = paymentMethod,
            createdAt = createdAt,
            updatedAt = updatedAt,
        )
}
