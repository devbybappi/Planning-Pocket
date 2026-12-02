package com.bappi.planningpocket.domain.reminder

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReminderDatesTest {
    private val zone = TimeZone.getTimeZone("America/New_York")
    private fun date(month: Int, day: Int, hour: Int) = Calendar.getInstance(zone).apply { clear(); set(2026, month - 1, day, hour, 0) }.timeInMillis
    @Test fun dailyPreservesHourAcrossDaylightSavingBoundary() {
        val scheduled = date(3, 7, 9)
        val next = ReminderDates.next(scheduled, "DAILY", scheduled, zone)!!
        assertEquals(date(3, 8, 9), next)
        assertEquals(23 * 3_600_000L, next - scheduled)
    }
    @Test fun weeklySkipsMissedOccurrencesWithoutChangingWeekday() {
        assertEquals(date(3, 28, 9), ReminderDates.next(date(3, 7, 9), "WEEKLY", date(3, 24, 10), zone))
    }
    @Test fun oneTimeDoesNotRepeatAndFutureOccurrenceIsPreserved() {
        assertNull(ReminderDates.next(100, "NONE", 200))
        assertEquals(300L, ReminderDates.next(300, "DAILY", 200))
    }
}
