package com.bappi.planningpocket.domain.transaction

import com.bappi.planningpocket.data.local.entity.PaymentMethod
import com.bappi.planningpocket.data.local.entity.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransactionValidatorTest {

    private fun input(
        amountMinor: Long = 25_000L,
        currencyCode: String = "BDT",
        title: String = "Lunch",
        note: String? = null,
    ) = TransactionInput(
        type = TransactionType.EXPENSE,
        amountMinor = amountMinor,
        currencyCode = currencyCode,
        categoryId = "default_expense_food",
        title = title,
        note = note,
        transactionDate = 1_700_000_000_000L,
        paymentMethod = PaymentMethod.CASH,
    )

    @Test fun `a normal transaction is valid`() {
        assertNull(TransactionValidator.validate(input()))
    }

    @Test fun `zero and negative amounts are rejected`() {
        assertEquals(TransactionError.AMOUNT_NOT_POSITIVE, TransactionValidator.validate(input(amountMinor = 0)))
        assertEquals(TransactionError.AMOUNT_NOT_POSITIVE, TransactionValidator.validate(input(amountMinor = -1)))
        assertEquals(TransactionError.AMOUNT_NOT_POSITIVE, TransactionValidator.validate(input(amountMinor = Long.MIN_VALUE)))
    }

    @Test fun `smallest amount is accepted`() {
        assertNull(TransactionValidator.validate(input(amountMinor = 1)))
    }

    @Test fun `very large amounts are rejected above the limit`() {
        assertNull(TransactionValidator.validate(input(amountMinor = TransactionValidator.MAX_AMOUNT_MINOR)))
        assertEquals(
            TransactionError.AMOUNT_TOO_LARGE,
            TransactionValidator.validate(input(amountMinor = TransactionValidator.MAX_AMOUNT_MINOR + 1)),
        )
        assertEquals(TransactionError.AMOUNT_TOO_LARGE, TransactionValidator.validate(input(amountMinor = Long.MAX_VALUE)))
    }

    @Test fun `unknown currencies are rejected`() {
        assertEquals(TransactionError.INVALID_CURRENCY, TransactionValidator.validate(input(currencyCode = "")))
        assertEquals(TransactionError.INVALID_CURRENCY, TransactionValidator.validate(input(currencyCode = "taka")))
    }

    @Test fun `empty title is allowed but an overlong one is not`() {
        assertNull(TransactionValidator.validate(input(title = "")))
        assertNull(TransactionValidator.validate(input(title = "x".repeat(TransactionValidator.MAX_TITLE_LENGTH))))
        assertEquals(
            TransactionError.TITLE_TOO_LONG,
            TransactionValidator.validate(input(title = "x".repeat(TransactionValidator.MAX_TITLE_LENGTH + 1))),
        )
    }

    @Test fun `whitespace around the title does not count toward the limit`() {
        val padded = "  " + "x".repeat(TransactionValidator.MAX_TITLE_LENGTH) + "  "
        assertNull(TransactionValidator.validate(input(title = padded)))
    }

    @Test fun `note limits`() {
        assertNull(TransactionValidator.validate(input(note = null)))
        assertNull(TransactionValidator.validate(input(note = "y".repeat(TransactionValidator.MAX_NOTE_LENGTH))))
        assertEquals(
            TransactionError.NOTE_TOO_LONG,
            TransactionValidator.validate(input(note = "y".repeat(TransactionValidator.MAX_NOTE_LENGTH + 1))),
        )
    }
}
