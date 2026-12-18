package com.example.dailyyoga.core.domain

import com.example.dailyyoga.core.model.WorkoutSession
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pure functions that derive progress statistics from workout history.
 */
object ProgressCalculator {

    fun practiceDates(sessions: List<WorkoutSession>, zone: ZoneId): Set<LocalDate> =
        sessions.mapTo(HashSet()) { it.startedAt.atZone(zone).toLocalDate() }

    /** Seconds practiced per local date. */
    fun secondsPerDay(sessions: List<WorkoutSession>, zone: ZoneId): Map<LocalDate, Int> =
        sessions.groupBy { it.startedAt.atZone(zone).toLocalDate() }
            .mapValues { (_, daySessions) -> daySessions.sumOf { it.durationSeconds } }

    /**
     * Number of consecutive practice days ending today. If there is no practice today yet,
     * a streak ending yesterday is still considered active.
     */
    fun currentStreak(dates: Set<LocalDate>, today: LocalDate): Int {
        var day = if (today in dates) today else today.minusDays(1)
        var streak = 0
        while (day in dates) {
            streak++
            day = day.minusDays(1)
        }
        return streak
    }

    fun longestStreak(dates: Set<LocalDate>): Int {
        var longest = 0
        for (date in dates) {
            if (date.minusDays(1) in dates) continue // not the start of a run
            var length = 1
            var next = date.plusDays(1)
            while (next in dates) {
                length++
                next = next.plusDays(1)
            }
            longest = maxOf(longest, length)
        }
        return longest
    }

    /** The [count] days ending at [today], oldest first. */
    fun lastDays(today: LocalDate, count: Int): List<LocalDate> =
        (count - 1 downTo 0).map { today.minusDays(it.toLong()) }

    fun minutes(seconds: Int): Int = (seconds + 30) / 60
}
