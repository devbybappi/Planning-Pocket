package com.bappi.planningpocket.data.local

import com.bappi.planningpocket.data.local.entity.CategoryEntity
import com.bappi.planningpocket.data.local.entity.TransactionType

/**
 * The built-in categories from the spec, in the order the design shows them.
 *
 * IDs are fixed ("default_expense_food"), so seeding is idempotent and, later, every device
 * agrees on what a default category is. Screens translate default names into Bangla by id;
 * [name] here is the English fallback.
 */
object DefaultCategories {

    private data class Seed(val key: String, val name: String, val iconKey: String)

    private val EXPENSE = listOf(
        Seed("food", "Food & Drink", "restaurant"),
        Seed("transport", "Transport", "commute"),
        Seed("shopping", "Shopping", "shopping_bag"),
        Seed("bills", "Bills", "bolt"),
        Seed("education", "Education", "school"),
        Seed("entertainment", "Entertainment", "movie"),
        Seed("health", "Health", "health_and_safety"),
        Seed("travel", "Travel", "flight"),
        Seed("subscriptions", "Subscriptions", "subscriptions"),
        Seed("other", "Other", "more_horiz"),
    )

    private val INCOME = listOf(
        Seed("salary", "Salary", "work"),
        Seed("freelance", "Freelance", "computer"),
        Seed("business", "Business", "storefront"),
        Seed("gift", "Gift", "redeem"),
        Seed("investment", "Investment", "trending_up"),
        Seed("other", "Other", "more_horiz"),
    )

    fun id(type: TransactionType, key: String): String = "default_${type.name.lowercase()}_$key"

    fun build(now: Long): List<CategoryEntity> =
        EXPENSE.mapIndexed { index, seed -> seed.toEntity(TransactionType.EXPENSE, index, now) } +
            INCOME.mapIndexed { index, seed -> seed.toEntity(TransactionType.INCOME, index, now) }

    private fun Seed.toEntity(type: TransactionType, order: Int, now: Long) = CategoryEntity(
        id = id(type, key),
        name = name,
        type = type,
        iconKey = iconKey,
        isDefault = true,
        sortOrder = order,
        createdAt = now,
        updatedAt = now,
    )
}
