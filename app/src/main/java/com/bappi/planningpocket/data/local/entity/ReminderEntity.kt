package com.bappi.planningpocket.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val scheduledAt: Long,
    val repeatRule: String,
    val enabled: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)
