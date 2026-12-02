package com.bappi.planningpocket.domain.transaction

import com.bappi.planningpocket.data.local.entity.*
import com.bappi.planningpocket.domain.time.DateRanges
import com.bappi.planningpocket.domain.time.TimeRange
import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class HistorySelectionTest {
    private fun entry(id: String, date: Long, currency: String = "BDT", category: String = "food", type: TransactionType = TransactionType.EXPENSE, title: String = "Lunch") =
        TransactionWithCategory(TransactionEntity(id, type, 100, currency, category, title, "Note", date, PaymentMethod.CASH, date, date),
            CategoryEntity(category, category, type, "label", false, 0, 0, 0))
    @Test fun combinesTypeCurrencyCategoryAndDateFilters() {
        val rows = listOf(entry("match", 10), entry("old", 9), entry("end", 20), entry("usd", 10, "USD"),
            entry("travel", 10, category = "travel"), entry("income", 10, type = TransactionType.INCOME))
        assertEquals(listOf("match"), HistorySelection.select(rows, "EXPENSE", "", "BDT", "food", TimeRange(10, 20), false, emptyMap()).map { it.transaction.id })
    }
    @Test fun supportsLocalizedNamesLiteralSearchAndStableDateOrdering() {
        val rows = listOf(entry("b", 10), entry("a", 10), entry("c", 20, title = "50% sale"))
        assertEquals(listOf("a", "b", "c"), HistorySelection.select(rows, "ALL", " খাবার ", null, null, TimeRange.ALL, true, mapOf("food" to "খাবার")).map { it.transaction.id })
        assertEquals(listOf("c", "b", "a"), HistorySelection.select(rows, "ALL", "", null, null, TimeRange.ALL, false, emptyMap()).map { it.transaction.id })
        assertEquals(listOf("c"), HistorySelection.select(rows, "ALL", "%", null, null, TimeRange.ALL, false, emptyMap()).map { it.transaction.id })
        assertTrue(HistorySelection.select(rows, "ALL", "missing", null, null, TimeRange.ALL, false, emptyMap()).isEmpty())
    }
    @Test fun inclusiveEndDayWorksAcrossDaylightSavingChange() {
        val zone = TimeZone.getTimeZone("America/New_York")
        val date = Calendar.getInstance(zone).apply { clear(); set(2026, Calendar.MARCH, 8, 12, 0) }.timeInMillis
        val day = DateRanges.day(date, zone)
        val rows = listOf(entry("start", day.startMillis), entry("last", day.endMillis - 1), entry("tomorrow", day.endMillis))
        assertEquals(listOf("start", "last"), HistorySelection.select(rows, "ALL", "", null, null, day, true, emptyMap()).map { it.transaction.id })
    }
}
