package com.bappi.planningpocket.domain.time

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DateRangesTest {

    private val dhaka = TimeZone.getTimeZone("Asia/Dhaka") // UTC+6, no daylight saving
    private val newYork = TimeZone.getTimeZone("America/New_York")

    private fun millis(
        zone: TimeZone, year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0,
    ): Long = Calendar.getInstance(zone).apply {
        clear()
        set(year, month - 1, day, hour, minute, 0)
    }.timeInMillis

    @Test fun `day covers midnight to midnight local time`() {
        val range = DateRanges.day(millis(dhaka, 2026, 10, 24, 14, 30), dhaka)
        assertEquals(millis(dhaka, 2026, 10, 24), range.startMillis)
        assertEquals(millis(dhaka, 2026, 10, 25), range.endMillis)
    }

    @Test fun `end is exclusive so midnight belongs to the next day`() {
        val today = DateRanges.day(millis(dhaka, 2026, 10, 24, 12), dhaka)
        val midnight = millis(dhaka, 2026, 10, 25)
        assertTrue(midnight >= today.endMillis)
        val justBefore = midnight - 1
        assertTrue(justBefore >= today.startMillis && justBefore < today.endMillis)
    }

    @Test fun `a transaction at 11 30 PM Dhaka stays on its local day`() {
        // 23:30 in Dhaka is 17:30 UTC the same day; it must not slip into the next day.
        val late = millis(dhaka, 2026, 10, 24, 23, 30)
        val range = DateRanges.day(late, dhaka)
        assertEquals(millis(dhaka, 2026, 10, 24), range.startMillis)
    }

    @Test fun `month handles different lengths and year end`() {
        val feb = DateRanges.month(millis(dhaka, 2026, 2, 14), dhaka)
        assertEquals(millis(dhaka, 2026, 2, 1), feb.startMillis)
        assertEquals(millis(dhaka, 2026, 3, 1), feb.endMillis)

        val dec = DateRanges.month(millis(dhaka, 2026, 12, 31, 23, 59), dhaka)
        assertEquals(millis(dhaka, 2026, 12, 1), dec.startMillis)
        assertEquals(millis(dhaka, 2027, 1, 1), dec.endMillis)

        val leapFeb = DateRanges.month(millis(dhaka, 2028, 2, 29), dhaka)
        assertEquals(millis(dhaka, 2028, 3, 1), leapFeb.endMillis)
    }

    @Test fun `week is seven days and contains the given moment`() {
        val at = millis(dhaka, 2026, 10, 24, 10)
        val range = DateRanges.week(at, dhaka)
        assertTrue(at >= range.startMillis && at < range.endMillis)
        assertEquals(7L * 24 * 3600 * 1000, range.endMillis - range.startMillis)
    }

    @Test fun `daylight saving days are 23 or 25 hours, not always 24`() {
        // US clocks go forward on 2026-03-08: that local day is only 23 hours long.
        val range = DateRanges.day(millis(newYork, 2026, 3, 8, 12), newYork)
        assertEquals(23L * 3600 * 1000, range.endMillis - range.startMillis)
        assertEquals(millis(newYork, 2026, 3, 9), range.endMillis)
    }

    @Test fun `startOfDayOffset goes back in whole days`() {
        val now = millis(dhaka, 2026, 10, 24, 15)
        assertEquals(millis(dhaka, 2026, 10, 17), DateRanges.startOfDayOffset(now, -7, dhaka))
        assertEquals(millis(dhaka, 2026, 10, 24), DateRanges.startOfDayOffset(now, 0, dhaka))
    }

    @Test fun `ALL matches everything`() {
        assertTrue(0L >= TimeRange.ALL.startMillis && 0L < TimeRange.ALL.endMillis)
        assertTrue(millis(dhaka, 2100, 1, 1) < TimeRange.ALL.endMillis)
    }
}
