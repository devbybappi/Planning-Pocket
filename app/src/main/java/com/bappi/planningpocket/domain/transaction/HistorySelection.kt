package com.bappi.planningpocket.domain.transaction

import com.bappi.planningpocket.data.local.entity.TransactionWithCategory
import com.bappi.planningpocket.domain.time.TimeRange

object HistorySelection {
    fun select(rows: List<TransactionWithCategory>, type: String, query: String, currency: String?, categoryId: String?,
        range: TimeRange, oldestFirst: Boolean, categoryNames: Map<String, String>): List<TransactionWithCategory> {
        val needle = query.trim()
        val matches = rows.filter { item ->
            val t = item.transaction
            (type == "ALL" || t.type.name == type) && (currency == null || t.currencyCode == currency) &&
                (categoryId == null || t.categoryId == categoryId) &&
                t.transactionDate >= range.startMillis && t.transactionDate < range.endMillis &&
                (needle.isEmpty() || t.title.contains(needle, true) || t.note.orEmpty().contains(needle, true) ||
                    item.category.name.contains(needle, true) || categoryNames[t.categoryId].orEmpty().contains(needle, true))
        }
        val order = compareBy<TransactionWithCategory> { it.transaction.transactionDate }
            .thenBy { it.transaction.createdAt }.thenBy { it.transaction.id }
        return matches.sortedWith(if (oldestFirst) order else order.reversed())
    }
}
