package com.example.dailyyoga.core.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ProgressCalculatorTest {
    private val today = LocalDate.of(2026, 12, 18)
    private fun days(vararg ago: Long) = ago.map { today.minusDays(it) }.toSet()

    @Test fun currentStreak_countsConsecutiveDaysEndingToday() =
        assertEquals(3, ProgressCalculator.currentStreak(days(0, 1, 2, 4), today))

    @Test fun currentStreak_staysActiveIfLastPracticeWasYesterday() =
        assertEquals(2, ProgressCalculator.currentStreak(days(1, 2), today))

    @Test fun currentStreak_isZeroAfterMissedDay() =
        assertEquals(0, ProgressCalculator.currentStreak(days(2, 3), today))

    @Test fun longestStreak_findsLongestRun() =
        assertEquals(4, ProgressCalculator.longestStreak(days(0, 1, 5, 6, 7, 8, 10)))

    @Test fun longestStreak_emptyIsZero() =
        assertEquals(0, ProgressCalculator.longestStreak(emptySet()))

    @Test fun lastDays_returnsOldestFirst() {
        val result = ProgressCalculator.lastDays(today, 3)
        assertEquals(listOf(today.minusDays(2), today.minusDays(1), today), result)
    }

    @Test fun minutes_roundsToNearest() {
        assertEquals(0, ProgressCalculator.minutes(29))
        assertEquals(1, ProgressCalculator.minutes(30))
        assertEquals(2, ProgressCalculator.minutes(119))
    }
}
