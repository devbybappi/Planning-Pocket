package com.bappi.planningpocket.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A recurring calendar-month limit. ID is categoryId + ':' + currencyCode. */
@Entity(tableName = "category_budgets", foreignKeys = [ForeignKey(
    entity = CategoryEntity::class, parentColumns = ["id"], childColumns = ["categoryId"], onDelete = ForeignKey.RESTRICT,
)], indices = [Index("categoryId")])
data class CategoryBudgetEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val currencyCode: String,
    val amountMinor: Long,
    val alertThreshold: Int,
)
