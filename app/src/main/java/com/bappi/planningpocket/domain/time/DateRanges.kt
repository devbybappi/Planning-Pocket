package com.bappi.planningpocket.domain.time

import java.util.Calendar
import java.util.TimeZone

/**
 * A half-open time window: startMillis <= time < endMillis (epoch milliseconds, UTC).
 * Half-open means "this month" and "next month" never both claim midnight on the 1st.
 */
data class TimeRange(val startMillis: Long, val endMillis: Long) {
    companion object {
        /** Matches every transaction. */
        val ALL = TimeRange(Long.MIN_VALUE, Long.MAX_VALUE)
    }
}

/**
 * Day / week / month windows in the user's local time zone.
 *
 * Uses java.util.Calendar on purpose: java.time needs extra desugaring setup on API 24-25,
 * and Calendar handles daylight-saving shifts correctly.
 */
object DateRanges {

    fun day(
        atMillis: Long,
        zone: TimeZone = TimeZone.getDefault(),
    ): TimeRange {
        val start = calendarAt(atMillis, zone).apply { startOfDay() }
        val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        return TimeRange(start.timeInMillis, end.timeInMillis)
    }

    /** The week containing [atMillis]. First day of the week follows the device locale. */
    fun week(
        atMillis: Long,
        zone: TimeZone = TimeZone.getDefault(),
    ): TimeRange {
        val start = calendarAt(atMillis, zone).apply {
            startOfDay()
            val diff = (get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + 7) % 7
            add(Calendar.DAY_OF_MONTH, -diff)
        }
        val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 7) }
        return TimeRange(start.timeInMillis, end.timeInMillis)
    }

    fun month(
        atMillis: Long,
        zone: TimeZone = TimeZone.getDefault(),
    ): TimeRange {
        val start = calendarAt(atMillis, zone).apply {
            startOfDay()
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val end = (start.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
        return TimeRange(start.timeInMillis, end.timeInMillis)
    }

    /** Start of the day, [days] days from now's day (negative = past). Handy for "last 7 days". */
    fun startOfDayOffset(
        nowMillis: Long,
        days: Int,
        zone: TimeZone = TimeZone.getDefault(),
    ): Long = calendarAt(nowMillis, zone).apply {
        startOfDay()
        add(Calendar.DAY_OF_MONTH, days)
    }.timeInMillis

    private fun calendarAt(millis: Long, zone: TimeZone): Calendar =
        Calendar.getInstance(zone).apply { timeInMillis = millis }

    private fun Calendar.startOfDay() {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
}
