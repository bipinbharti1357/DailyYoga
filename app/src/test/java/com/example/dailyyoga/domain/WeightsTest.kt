package com.example.dailyyoga.domain

import com.example.dailyyoga.domain.model.WeightEntry
import com.example.dailyyoga.domain.model.WeightPeriod
import com.example.dailyyoga.domain.model.WeightUnit
import com.example.dailyyoga.domain.usecase.WeightInputError
import com.example.dailyyoga.domain.usecase.WeightInputException
import com.example.dailyyoga.domain.usecase.Weights
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class WeightsTest {
    private val friday = LocalDate.of(2026, 12, 18)

    private fun error(text: String) = (Weights.parse(text).exceptionOrNull() as WeightInputException).error

    @Test fun parse_acceptsDotAndCommaAndRoundsToTenth() {
        assertEquals(72.5, Weights.parse("72.5").getOrThrow(), 0.0)
        assertEquals(72.5, Weights.parse(" 72,5 ").getOrThrow(), 0.0)
        assertEquals(72.3, Weights.parse("72.26").getOrThrow(), 0.0)
        assertEquals(80.0, Weights.parse("80").getOrThrow(), 0.0)
    }

    @Test fun parse_rejectsEmptyInvalidAndOutOfRange() {
        assertEquals(WeightInputError.EMPTY, error(""))
        assertEquals(WeightInputError.INVALID, error("7a"))
        assertEquals(WeightInputError.INVALID, error("72.5.1"))
        assertEquals(WeightInputError.OUT_OF_RANGE, error("12"))
        assertEquals(WeightInputError.OUT_OF_RANGE, error("301"))
    }

    @Test fun periods_weekStartsMondayAndMonthCoversAllDays() {
        assertEquals(LocalDate.of(2026, 12, 14), Weights.periodStart(WeightPeriod.WEEK, friday))
        assertEquals(LocalDate.of(2026, 12, 20), Weights.periodEnd(WeightPeriod.WEEK, LocalDate.of(2026, 12, 14)))
        assertEquals(LocalDate.of(2026, 12, 1), Weights.periodStart(WeightPeriod.MONTH, friday))
        assertEquals(LocalDate.of(2027, 2, 28), Weights.periodEnd(WeightPeriod.MONTH, LocalDate.of(2027, 2, 1)))
    }

    @Test fun summarize_week_hasSevenDaysWithGapsAndStatistics() {
        val entries = listOf(
            WeightEntry(LocalDate.of(2026, 12, 14), 73.0),
            WeightEntry(LocalDate.of(2026, 12, 16), 72.4),
            WeightEntry(LocalDate.of(2026, 12, 18), 72.6),
            WeightEntry(LocalDate.of(2026, 12, 10), 90.0), // previous week: ignored
        )
        val summary = Weights.summarize(entries, WeightPeriod.WEEK, friday)
        assertEquals(7, summary.points.size)
        assertEquals(listOf(73.0, null, 72.4, null, 72.6, null, null), summary.points.map { it.weightKg })
        assertEquals(3, summary.entryCount)
        assertEquals(72.4, summary.lowest!!, 0.0)
        assertEquals(73.0, summary.highest!!, 0.0)
        assertEquals(72.666, summary.average!!, 0.001)
        assertEquals(-0.4, summary.change!!, 1e-9) // last (72.6) minus first (73.0)
    }

    @Test fun summarize_month_hasOnePointPerDay_andEmptyStatisticsWithoutEntries() {
        val summary = Weights.summarize(emptyList(), WeightPeriod.MONTH, LocalDate.of(2027, 2, 10))
        assertEquals(28, summary.points.size)
        assertEquals(0, summary.entryCount)
        assertNull(summary.average)
        assertNull(summary.change)

        val one = Weights.summarize(listOf(WeightEntry(friday, 70.0)), WeightPeriod.MONTH, friday)
        assertEquals(31, one.points.size)
        assertNull("change needs two entries", one.change)
    }

    @Test fun parse_inPounds_convertsToKgAndChecksPoundLimits() {
        val kg = Weights.parse("160", WeightUnit.LB).getOrThrow()
        assertEquals(72.57, kg, 0.0)
        assertEquals("reads back as the same pounds", 160.0, Weights.roundToTenth(WeightUnit.LB.fromKg(kg)), 0.0)
        assertEquals(45, WeightUnit.LB.min)
        assertEquals(661, WeightUnit.LB.max)
        assertEquals(WeightInputError.OUT_OF_RANGE, (Weights.parse("40", WeightUnit.LB).exceptionOrNull() as WeightInputException).error)
        assertEquals(299.82, Weights.parse("661", WeightUnit.LB).getOrThrow(), 0.0)
    }

    @Test fun everyTenthOfAPoundSurvivesTheRoundTrip() {
        var tenths = 450
        while (tenths <= 6610) {
            val lb = tenths / 10.0
            val kg = Weights.parse(lb.toString(), WeightUnit.LB).getOrThrow()
            assertEquals("$lb lb", lb, Weights.roundToTenth(WeightUnit.LB.fromKg(kg)), 0.0)
            tenths++
        }
    }

    @Test fun defaultUnit_isPoundsOnlyWherePoundsAreTheNorm() {
        assertEquals(WeightUnit.LB, WeightUnit.defaultFor("US"))
        assertEquals(WeightUnit.KG, WeightUnit.defaultFor("IN"))
        assertEquals(WeightUnit.KG, WeightUnit.defaultFor("GB"))
        assertEquals(WeightUnit.KG, WeightUnit.defaultFor(""))
    }
}
