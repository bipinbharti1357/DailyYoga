package com.example.dailyyoga.core.domain

import java.time.DayOfWeek
import java.time.ZonedDateTime

object ReminderTimeCalculator {

    /**
     * Next moment strictly after [now] that falls on one of [days] at [hour]:[minute],
     * or null if no day is selected.
     */
    fun nextTrigger(now: ZonedDateTime, hour: Int, minute: Int, days: Set<DayOfWeek>): ZonedDateTime? {
        if (days.isEmpty()) return null
        val todayAtTime = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        for (offset in 0L..7L) {
            val candidate = todayAtTime.plusDays(offset)
            if (candidate.isAfter(now) && candidate.dayOfWeek in days) return candidate
        }
        return null
    }
}
