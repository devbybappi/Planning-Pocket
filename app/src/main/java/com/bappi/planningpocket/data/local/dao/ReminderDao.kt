package com.bappi.planningpocket.data.local.dao

import androidx.room.*
import com.bappi.planningpocket.data.local.entity.ReminderEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY enabled DESC, scheduledAt, id")
    fun observeAll(): Flow<List<ReminderEntity>>
    @Query("SELECT * FROM reminders WHERE enabled = 1 AND scheduledAt <= :now ORDER BY scheduledAt LIMIT 50")
    suspend fun due(now: Long): List<ReminderEntity>
    @Query("SELECT MIN(scheduledAt) FROM reminders WHERE enabled = 1")
    suspend fun nextTime(): Long?
    @Upsert suspend fun save(reminder: ReminderEntity)
    @Query("DELETE FROM reminders WHERE id = :id") suspend fun delete(id: String)
}
