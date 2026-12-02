package com.bappi.planningpocket.data.local.entity

enum class TransactionType { INCOME, EXPENSE }

/**
 * Matches the design's "Payment Method" selector.
 * Add Expense shows Cash / Card / Mobile; Add Income shows Cash / Bank-Card / Mobile Banking,
 * so CARD means "card or bank" and MOBILE means "mobile banking".
 */
enum class PaymentMethod { CASH, CARD, MOBILE }
