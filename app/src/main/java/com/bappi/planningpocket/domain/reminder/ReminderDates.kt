package com.bappi.planningpocket.domain.reminder

import java.util.Calendar
import java.util.TimeZone

object ReminderDates {
    val rules = listOf("NONE", "DAILY", "WEEKLY")
    // Calendar arithmetic preserves the local wall-clock hour across daylight-saving changes.
    fun next(scheduledAt: Long, rule: String, now: Long, zone: TimeZone = TimeZone.getDefault()): Long? {
        require(rule in rules)
        if (rule == "NONE") return null
        val calendar = Calendar.getInstance(zone).apply { timeInMillis = scheduledAt }
        val step = if (rule == "DAILY") 1 else 7
        // Skip old occurrences without replaying every missed notification.
        val elapsedDays = ((now - scheduledAt).coerceAtLeast(0) / 86_400_000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        calendar.add(Calendar.DAY_OF_YEAR, (elapsedDays / step) * step)
        while (calendar.timeInMillis <= now) calendar.add(Calendar.DAY_OF_YEAR, step)
        return calendar.timeInMillis
    }
}
