package com.bappi.planningpocket.ui.transaction

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import com.bappi.planningpocket.R
import com.bappi.planningpocket.data.local.entity.CategoryEntity

private val defaultCategoryLabels = mapOf(
    "default_expense_food" to R.string.category_food,
    "default_expense_transport" to R.string.category_transport,
    "default_expense_shopping" to R.string.category_shopping,
    "default_expense_bills" to R.string.category_bills,
    "default_expense_education" to R.string.category_education,
    "default_expense_entertainment" to R.string.category_entertainment,
    "default_expense_health" to R.string.category_health,
    "default_expense_travel" to R.string.category_travel,
    "default_expense_subscriptions" to R.string.category_subscriptions,
    "default_expense_other" to R.string.category_other,
    "default_income_salary" to R.string.category_salary,
    "default_income_freelance" to R.string.category_freelance,
    "default_income_business" to R.string.category_business,
    "default_income_gift" to R.string.category_gift,
    "default_income_investment" to R.string.category_investment,
    "default_income_other" to R.string.category_other,
)

@Composable
internal fun categoryName(category: CategoryEntity): String {
    val label = defaultCategoryLabels[category.id] ?: return category.name
    return stringResource(label)
}

@Composable
internal fun CategorySymbol(category: CategoryEntity, modifier: Modifier = Modifier) {
    val drawable = when (category.iconKey) {
        "restaurant" -> R.drawable.ic_category_food
        "commute" -> R.drawable.ic_category_transport
        "work", "storefront" -> R.drawable.ic_category_income
        else -> null
    }
    if (drawable != null) {
        Icon(painterResource(drawable), contentDescription = null, modifier = modifier)
    } else {
        val vector = when (category.iconKey) {
            "computer" -> Icons.Outlined.Build
            "school" -> Icons.Outlined.Create
            "subscriptions" -> Icons.Outlined.DateRange
            "bolt" -> Icons.Outlined.Email
            "health_and_safety", "redeem" -> Icons.Outlined.FavoriteBorder
            "flight" -> Icons.Outlined.Place
            "movie" -> Icons.Outlined.PlayArrow
            "trending_up" -> Icons.Outlined.Star
            "shopping_bag" -> Icons.Outlined.ShoppingCart
            else -> Icons.Outlined.MoreVert
        }
        Icon(vector, contentDescription = null, modifier = modifier)
    }
}
