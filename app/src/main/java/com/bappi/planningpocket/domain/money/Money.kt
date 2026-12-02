package com.bappi.planningpocket.domain.money

import java.math.BigDecimal
import java.math.BigInteger
import java.util.Currency

// ---------------------------------------------------------------------------
// All money in Planning Pocket is a Long in the currency's smallest unit
// ("minor units"): 125.50 BDT -> 12550. Double is never used for money.
//
// How many decimals a currency has comes from java.util.Currency, so
// BDT/USD = 2, JPY = 0, KWD = 3 — all handled by the same code.
// ---------------------------------------------------------------------------

enum class GroupingStyle {
    /** 1,234,567.00 */
    INTERNATIONAL,

    /** 12,34,567.00 (lakh / crore), the way people write amounts in Bangladesh and India. */
    SOUTH_ASIAN,
}

object Money {

    const val DEFAULT_CURRENCY = "BDT"

    /** Currencies offered in the app's currency pickers (Add Income shows BDT and USD). */
    val SUPPORTED_CURRENCIES = listOf("BDT", "USD", "EUR", "GBP", "INR", "SAR", "AED", "JPY")

    private val SYMBOLS = mapOf(
        "BDT" to "৳",
        "USD" to "$",
        "EUR" to "€",
        "GBP" to "£",
        "INR" to "₹",
        "JPY" to "¥",
    )

    private val SOUTH_ASIAN_CURRENCIES = setOf("BDT", "INR", "PKR", "NPR", "LKR")

    fun isValidCurrency(code: String): Boolean =
        runCatching { Currency.getInstance(code) }.isSuccess

    /** Decimal places for this currency (0 for JPY, 2 for BDT/USD, 3 for KWD). Unknown codes fall back to 2. */
    fun fractionDigits(currencyCode: String): Int =
        runCatching { Currency.getInstance(currencyCode).defaultFractionDigits }
            .getOrDefault(2)
            .coerceAtLeast(0)

    fun symbol(currencyCode: String): String = SYMBOLS[currencyCode] ?: currencyCode

    /**
     * Turns what the user typed into minor units, or null if it isn't a valid amount.
     *
     *  - Accepts English digits and Bangla digits (০১২৩৪৫৬৭৮৯).
     *  - "." is the decimal point; "," and spaces are ignored (thousands separators).
     *  - Rejects negatives, letters, more than one ".", and more decimals than the
     *    currency allows (so "12.345" is invalid for BDT instead of being silently rounded).
     *  - Rejects anything too big for a Long.
     */
    fun parseToMinor(input: String, currencyCode: String): Long? {
        val digits = fractionDigits(currencyCode)
        val cleaned = StringBuilder()
        var sawDot = false

        for (ch in input.trim()) {
            when {
                ch == ',' || ch == ' ' || ch == ' ' -> Unit
                ch == '.' -> {
                    if (sawDot) return null
                    sawDot = true
                    cleaned.append('.')
                }
                else -> {
                    val d = Character.digit(ch, 10) // handles Bangla and other Unicode digits
                    if (d < 0) return null
                    cleaned.append(('0' + d))
                }
            }
        }

        val text = cleaned.toString()
        if (text.isEmpty() || text == ".") return null

        val value = text.toBigDecimalOrNull() ?: return null
        if (value.scale() > digits) {
            // "12.50" has scale 2 — fine. "12.500" for a 2-digit currency is still exact, so allow it.
            if (value.stripTrailingZeros().scale() > digits) return null
        }
        return try {
            value.movePointRight(digits).setScale(0, java.math.RoundingMode.UNNECESSARY).longValueExact()
        } catch (e: ArithmeticException) {
            null
        }
    }

    /**
     * Formats minor units for display, e.g. 1250000 BDT -> "৳12,500.00".
     * Exact: goes through BigDecimal, never Double.
     *
     * @param localizeDigits true -> Bangla digits (৳১২,৫০০.০০)
     * @param showDecimalsForWholeAmounts false -> "৳12,500" when there are no fractional minor units
     */
    fun format(
        amountMinor: Long,
        currencyCode: String,
        grouping: GroupingStyle = defaultGrouping(currencyCode),
        localizeDigits: Boolean = false,
        showDecimalsForWholeAmounts: Boolean = true,
    ): String {
        val digits = fractionDigits(currencyCode)
        val negative = amountMinor < 0
        val absolute = BigInteger.valueOf(amountMinor).abs()
        var value = BigDecimal(absolute, digits)

        if (!showDecimalsForWholeAmounts && digits > 0 && value.stripTrailingZeros().scale() <= 0) {
            value = value.setScale(0)
        }

        val plain = value.toPlainString()
        val integerPart = plain.substringBefore('.')
        val fractionPart = plain.substringAfter('.', "")

        val groupedInteger = group(integerPart, grouping)
        var text = if (fractionPart.isEmpty()) groupedInteger else "$groupedInteger.$fractionPart"
        if (localizeDigits) text = toBanglaDigits(text)

        val symbol = symbol(currencyCode)
        val spacer = if (symbol.length > 1) " " else "" // "SAR 100" but "৳100"
        return (if (negative) "-" else "") + symbol + spacer + text
    }

    fun defaultGrouping(currencyCode: String): GroupingStyle =
        if (currencyCode in SOUTH_ASIAN_CURRENCIES) GroupingStyle.SOUTH_ASIAN else GroupingStyle.INTERNATIONAL

    private fun group(integerPart: String, style: GroupingStyle): String {
        if (integerPart.length <= 3) return integerPart
        return when (style) {
            GroupingStyle.INTERNATIONAL ->
                integerPart.reversed().chunked(3).joinToString(",").reversed()
            GroupingStyle.SOUTH_ASIAN -> {
                val lastThree = integerPart.takeLast(3)
                val rest = integerPart.dropLast(3)
                val restGrouped = rest.reversed().chunked(2).joinToString(",").reversed()
                "$restGrouped,$lastThree"
            }
        }
    }

    private fun toBanglaDigits(text: String): String =
        buildString(text.length) {
            for (ch in text) append(if (ch in '0'..'9') ('০' + (ch - '0')) else ch)
        }
}
