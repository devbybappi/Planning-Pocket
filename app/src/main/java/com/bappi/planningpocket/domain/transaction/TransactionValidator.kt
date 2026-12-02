package com.bappi.planningpocket.domain.transaction

import com.bappi.planningpocket.data.local.entity.PaymentMethod
import com.bappi.planningpocket.data.local.entity.TransactionType
import com.bappi.planningpocket.domain.money.Money

enum class TransactionError {
    AMOUNT_NOT_POSITIVE,
    AMOUNT_TOO_LARGE,
    INVALID_CURRENCY,
    TITLE_TOO_LONG,
    NOTE_TOO_LONG,
    CATEGORY_NOT_FOUND,
    CATEGORY_TYPE_MISMATCH,
    TRANSACTION_NOT_FOUND,
}

/** Everything the Add / Edit screens collect. Amount is already in minor units. */
data class TransactionInput(
    val type: TransactionType,
    val amountMinor: Long,
    val currencyCode: String,
    val categoryId: String,
    val title: String,
    val note: String?,
    val transactionDate: Long,
    val paymentMethod: PaymentMethod,
)

/** Rules that need no database. Category checks live in the repository. */
object TransactionValidator {

    /** About 99.9 trillion minor units — far beyond any real amount, far below Long's limit, so sums can't overflow. */
    const val MAX_AMOUNT_MINOR = 99_999_999_999_999L
    const val MAX_TITLE_LENGTH = 100
    const val MAX_NOTE_LENGTH = 1_000

    fun validate(input: TransactionInput): TransactionError? = when {
        input.amountMinor <= 0L -> TransactionError.AMOUNT_NOT_POSITIVE
        input.amountMinor > MAX_AMOUNT_MINOR -> TransactionError.AMOUNT_TOO_LARGE
        !Money.isValidCurrency(input.currencyCode) -> TransactionError.INVALID_CURRENCY
        input.title.trim().length > MAX_TITLE_LENGTH -> TransactionError.TITLE_TOO_LONG
        (input.note?.trim()?.length ?: 0) > MAX_NOTE_LENGTH -> TransactionError.NOTE_TOO_LONG
        else -> null
    }
}
