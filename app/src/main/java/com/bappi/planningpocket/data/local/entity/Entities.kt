package com.bappi.planningpocket.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

// ---------------------------------------------------------------------------
// Database tables. These are storage shapes only; screens build their own UI
// state from them (see the project rules: UI state != database entities).
//
// IDs are random UUID strings, not auto-numbers, so records created on two
// devices can never collide when cloud sync arrives later.
// ---------------------------------------------------------------------------

@Entity(
    tableName = "categories",
    indices = [Index(value = ["type", "sortOrder"])],
)
data class CategoryEntity(
    @PrimaryKey val id: String,
    val name: String,
    val type: TransactionType,
    /** Key such as "restaurant" or "bolt". The UI maps it to an icon, so changing icon sets never touches the database. */
    val iconKey: String,
    val isDefault: Boolean,
    /** Keeps the designed order (e.g. "Other" last). Custom categories go after the defaults. */
    val sortOrder: Int,
    val createdAt: Long,
    val updatedAt: Long,
)

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            // A category that still has transactions can't be deleted out from under them.
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["transactionDate"]),
        Index(value = ["type", "currencyCode", "transactionDate"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val type: TransactionType,
    /** Smallest currency unit: 125.50 BDT is stored as 12550. Always positive; [type] says which direction. */
    val amountMinor: Long,
    val currencyCode: String,
    val categoryId: String,
    /** The design's "Description". May be empty; screens then show the category name. */
    val title: String,
    val note: String?,
    /** When the money moved (date + time), epoch milliseconds UTC. */
    val transactionDate: Long,
    val paymentMethod: PaymentMethod,
    val createdAt: Long,
    val updatedAt: Long,
)

/** A transaction together with its category, loaded in one query. */
data class TransactionWithCategory(
    @Embedded val transaction: TransactionEntity,
    @Embedded(prefix = "cat_") val category: CategoryEntity,
)

/** One slice of the dashboard's "spending by category" chart. */
data class CategoryTotal(
    val categoryId: String,
    @ColumnInfo(name = "totalMinor") val totalMinor: Long,
)
