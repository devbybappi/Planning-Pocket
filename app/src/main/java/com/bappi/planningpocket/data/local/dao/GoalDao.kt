package com.bappi.planningpocket.data.local.dao

import androidx.room.*
import com.bappi.planningpocket.data.local.entity.GoalEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY createdAt DESC, id")
    fun observeAll(): Flow<List<GoalEntity>>
    @Insert
    suspend fun insert(goal: GoalEntity)
    @Query("UPDATE goals SET name=:name, targetAmountMinor=:target, targetDate=:date, note=:note, iconKey=:icon, updatedAt=:now WHERE id=:id")
    suspend fun edit(id: String, name: String, target: Long, date: Long?, note: String, icon: String, now: Long): Int
    // Atomic addition avoids losing contributions from overlapping saves.
    @Query("""
        UPDATE goals SET currentAmountMinor=currentAmountMinor+:amount,
            reservedMinor=reservedMinor+:amount, updatedAt=:now
        WHERE id=:id AND :amount > 0 AND currentAmountMinor <= :limit - :amount
        AND :amount <= (SELECT COALESCE(SUM(CASE WHEN type='INCOME' THEN amountMinor ELSE -amountMinor END),0)
                        FROM transactions t WHERE t.currencyCode=goals.currencyCode)
                     - (SELECT COALESCE(SUM(g.reservedMinor),0) FROM goals g WHERE g.currencyCode=goals.currencyCode)
    """)
    suspend fun contribute(id: String, amount: Long, now: Long, limit: Long): Int
    @Query("DELETE FROM goals WHERE id=:id")
    suspend fun delete(id: String)
}
