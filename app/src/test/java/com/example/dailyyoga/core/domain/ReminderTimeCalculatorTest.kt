package com.example.dailyyoga.core.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneOffset
import java.time.ZonedDateTime

class ReminderTimeCalculatorTest {
    // Friday 18 Dec 2026, 09:00
    private val now = ZonedDateTime.of(2026, 12, 18, 9, 0, 0, 0, ZoneOffset.UTC)

    @Test fun laterToday_whenTimeNotYetPassed() {
        val next = ReminderTimeCalculator.nextTrigger(now, 18, 30, DayOfWeek.entries.toSet())
        assertEquals(now.withHour(18).withMinute(30), next)
    }

    @Test fun tomorrow_whenTimeAlreadyPassed() {
        val next = ReminderTimeCalculator.nextTrigger(now, 7, 0, DayOfWeek.entries.toSet())
        assertEquals(now.plusDays(1).withHour(7), next)
    }

    @Test fun skipsToNextSelectedDay() {
        val next = ReminderTimeCalculator.nextTrigger(now, 7, 0, setOf(DayOfWeek.MONDAY))
        assertEquals(ZonedDateTime.of(2026, 12, 21, 7, 0, 0, 0, ZoneOffset.UTC), next)
    }

    @Test fun sameDayNextWeek_whenOnlyTodaySelectedAndTimePassed() {
        val next = ReminderTimeCalculator.nextTrigger(now, 8, 0, setOf(DayOfWeek.FRIDAY))
        assertEquals(now.plusDays(7).withHour(8), next)
    }

    @Test fun nullWhenNoDays() = assertNull(ReminderTimeCalculator.nextTrigger(now, 7, 0, emptySet()))
}
