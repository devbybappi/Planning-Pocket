package com.bappi.planningpocket.domain.money

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTest {

    // ---- parseToMinor ----

    @Test fun `parses whole and decimal amounts`() {
        assertEquals(25000L, Money.parseToMinor("250", "BDT"))
        assertEquals(12550L, Money.parseToMinor("125.50", "BDT"))
        assertEquals(12505L, Money.parseToMinor("125.05", "BDT"))
        assertEquals(12550L, Money.parseToMinor("125.5", "BDT"))
        assertEquals(50L, Money.parseToMinor(".5", "BDT"))
    }

    @Test fun `ignores thousands separators and spaces`() {
        assertEquals(3_000_000L, Money.parseToMinor("30,000", "BDT"))
        assertEquals(3_000_000L, Money.parseToMinor(" 30 000 ", "BDT"))
        assertEquals(123_456_700L, Money.parseToMinor("12,34,567", "BDT"))
    }

    @Test fun `accepts Bangla digits`() {
        assertEquals(25000L, Money.parseToMinor("২৫০", "BDT"))
        assertEquals(12550L, Money.parseToMinor("১২৫.৫০", "BDT"))
    }

    @Test fun `rejects invalid input`() {
        assertNull(Money.parseToMinor("", "BDT"))
        assertNull(Money.parseToMinor("   ", "BDT"))
        assertNull(Money.parseToMinor(".", "BDT"))
        assertNull(Money.parseToMinor("abc", "BDT"))
        assertNull(Money.parseToMinor("12a", "BDT"))
        assertNull(Money.parseToMinor("-5", "BDT"))
        assertNull(Money.parseToMinor("1.2.3", "BDT"))
        assertNull(Money.parseToMinor("৳250", "BDT"))
    }

    @Test fun `rejects more decimals than the currency allows`() {
        assertNull(Money.parseToMinor("12.345", "BDT"))
        assertNull(Money.parseToMinor("12.5", "JPY"))
        assertEquals(1250L, Money.parseToMinor("12.500", "BDT")) // trailing zeros are still exact
        assertEquals(12L, Money.parseToMinor("12", "JPY"))
        assertEquals(12L, Money.parseToMinor("12.0", "JPY"))
        assertEquals(12345L, Money.parseToMinor("12.345", "KWD"))
    }

    @Test fun `rejects amounts too large for a Long`() {
        assertNull(Money.parseToMinor("99999999999999999999", "BDT"))
    }

    @Test fun `float-hostile values stay exact`() {
        // 0.1 + 0.2 style traps: these must be exact, never 29 or 31.
        assertEquals(30L, Money.parseToMinor("0.30", "BDT"))
        assertEquals(1999L, Money.parseToMinor("19.99", "USD"))
        assertEquals(1_000_001L, Money.parseToMinor("10000.01", "BDT"))
    }

    // ---- format ----

    @Test fun `formats with symbol and two decimals`() {
        assertEquals("৳250.00", Money.format(25000L, "BDT"))
        assertEquals("৳125.50", Money.format(12550L, "BDT"))
        assertEquals("৳0.05", Money.format(5L, "BDT"))
        assertEquals("৳0.00", Money.format(0L, "BDT"))
        assertEquals("$19.99", Money.format(1999L, "USD"))
    }

    @Test fun `groups lakh and crore for BDT`() {
        assertEquals("৳30,000.00", Money.format(3_000_000L, "BDT"))
        assertEquals("৳1,23,456.00", Money.format(12_345_600L, "BDT"))
        assertEquals("৳12,34,567.89", Money.format(123_456_789L, "BDT"))
        assertEquals("৳1,00,00,000.00", Money.format(1_000_000_000L, "BDT"))
        assertEquals("৳999.00", Money.format(99_900L, "BDT"))
    }

    @Test fun `groups thousands for USD`() {
        assertEquals("$1,234,567.89", Money.format(123_456_789L, "USD"))
    }

    @Test fun `formats zero-decimal and three-decimal currencies`() {
        assertEquals("¥1,500", Money.format(1500L, "JPY"))
        assertEquals("KWD 12.345", Money.format(12_345L, "KWD"))
    }

    @Test fun `negative amounts and Long extremes`() {
        assertEquals("-৳45.20", Money.format(-4520L, "BDT"))
        assertEquals("৳92,23,37,20,36,85,47,758.07", Money.format(Long.MAX_VALUE, "BDT"))
        assertTrue(Money.format(Long.MIN_VALUE, "BDT").startsWith("-৳"))
    }

    @Test fun `optionally hides decimals on whole amounts`() {
        assertEquals("৳2,450", Money.format(245_000L, "BDT", showDecimalsForWholeAmounts = false))
        assertEquals("৳2,450.50", Money.format(245_050L, "BDT", showDecimalsForWholeAmounts = false))
    }

    @Test fun `can show Bangla digits`() {
        assertEquals("৳১২,৫০০.০০", Money.format(1_250_000L, "BDT", localizeDigits = true))
    }

    @Test fun `unknown symbol falls back to code with a space`() {
        assertEquals("SAR 100.00", Money.format(10_000L, "SAR"))
    }

    @Test fun `format then parse round-trips`() {
        val samples = listOf(0L, 1L, 99L, 100L, 12550L, 3_000_000L, 123_456_789L, 99_999_999_999_999L)
        for (amount in samples) {
            val text = Money.format(amount, "BDT").removePrefix("৳")
            assertEquals("round trip of $amount", amount, Money.parseToMinor(text, "BDT"))
        }
    }

    // ---- currencies ----

    @Test fun `currency helpers`() {
        assertEquals(2, Money.fractionDigits("BDT"))
        assertEquals(0, Money.fractionDigits("JPY"))
        assertEquals(3, Money.fractionDigits("KWD"))
        assertTrue(Money.isValidCurrency("BDT"))
        assertFalse(Money.isValidCurrency("ZZZ9"))
        assertFalse(Money.isValidCurrency(""))
        assertTrue(Money.SUPPORTED_CURRENCIES.all { Money.isValidCurrency(it) })
    }
}
