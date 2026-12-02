package com.bappi.planningpocket.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.bappi.planningpocket.data.local.entity.CategoryTotal
import com.bappi.planningpocket.data.local.entity.TransactionEntity
import com.bappi.planningpocket.data.local.entity.TransactionWithCategory
import kotlinx.coroutines.flow.Flow

/** Transaction + its category in one row. The "cat_" aliases match @Embedded(prefix = "cat_"). */
internal const val SELECT_WITH_CATEGORY = """
    SELECT t.*,
           c.id AS cat_id, c.name AS cat_name, c.type AS cat_type, c.iconKey AS cat_iconKey,
           c.isDefault AS cat_isDefault, c.sortOrder AS cat_sortOrder,
           c.createdAt AS cat_createdAt, c.updatedAt AS cat_updatedAt
    FROM transactions t
    INNER JOIN categories c ON c.id = t.categoryId
"""

@Dao
interface TransactionDao {

    // ---- Writes ----

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(transaction: TransactionEntity)

    /** Returns how many rows changed (0 if the id doesn't exist). */
    @Update
    suspend fun update(transaction: TransactionEntity): Int

    /** Returns how many rows were deleted (0 if the id doesn't exist). */
    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: String): Int

    // ---- Reads ----

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: String): TransactionEntity?

    @Query("$SELECT_WITH_CATEGORY WHERE t.id = :id")
    fun observeById(id: String): Flow<TransactionWithCategory?>

    @Query(
        "$SELECT_WITH_CATEGORY ORDER BY t.transactionDate DESC, t.createdAt DESC LIMIT :limit"
    )
    fun observeRecent(limit: Int): Flow<List<TransactionWithCategory>>

    /**
     * The one query behind History, search, filters and the calendar's daily list.
     * A null / empty argument means "don't filter on this".
     * [type] is the enum NAME ("INCOME" / "EXPENSE") or null.
     */
    @Query(
        SELECT_WITH_CATEGORY + """
        WHERE (:type IS NULL OR t.type = :type)
          AND (:categoryId IS NULL OR t.categoryId = :categoryId)
          AND (:currencyCode IS NULL OR t.currencyCode = :currencyCode)
          AND t.transactionDate >= :startMillis
          AND t.transactionDate < :endMillis
          AND (:query = ''
               OR t.title LIKE '%' || :query || '%'
               OR t.note LIKE '%' || :query || '%'
               OR c.name LIKE '%' || :query || '%')
        ORDER BY t.transactionDate DESC, t.createdAt DESC
        """
    )
    fun observeFiltered(
        type: String?,
        categoryId: String?,
        currencyCode: String?,
        startMillis: Long,
        endMillis: Long,
        query: String,
    ): Flow<List<TransactionWithCategory>>

    // ---- Totals (balance is always calculated, never stored) ----

    /** Sum of one type in one currency from startMillis up to (not including) endMillis. 0 when there are none. */
    @Query(
        """
        SELECT COALESCE(SUM(amountMinor), 0) FROM transactions
        WHERE type = :type AND currencyCode = :currencyCode
          AND transactionDate >= :startMillis AND transactionDate < :endMillis
        """
    )
    fun observeTotal(
        type: String,
        currencyCode: String,
        startMillis: Long,
        endMillis: Long,
    ): Flow<Long>

    /** Per-category totals for the dashboard chart, biggest first. */
    @Query(
        """
        SELECT categoryId, SUM(amountMinor) AS totalMinor FROM transactions
        WHERE type = :type AND currencyCode = :currencyCode
          AND transactionDate >= :startMillis AND transactionDate < :endMillis
        GROUP BY categoryId
        ORDER BY totalMinor DESC
        """
    )
    fun observeTotalsByCategory(
        type: String,
        currencyCode: String,
        startMillis: Long,
        endMillis: Long,
    ): Flow<List<CategoryTotal>>

    @Query("SELECT COALESCE(SUM(reservedMinor), 0) FROM goals WHERE currencyCode=:currencyCode")
    fun observeReserved(currencyCode: String): Flow<Long>

    @Query("SELECT COUNT(*) FROM transactions")
    fun observeCount(): Flow<Int>
}
