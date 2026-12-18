package com.example.dailyyoga.domain.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate

/** One body-weight measurement, always stored in kilograms. There is at most one entry per day. */
@Immutable
data class WeightEntry(val date: LocalDate, val weightKg: Double)

enum class WeightPeriod { WEEK, MONTH }

/** One day on the chart; [weightKg] is null when nothing was logged that day. */
@Immutable
data class WeightChartPoint(val date: LocalDate, val weightKg: Double?)

/** Chart data and statistics for one week or month. Statistics are null when the period has no entries. */
@Immutable
data class WeightSummary(
    val period: WeightPeriod,
    val start: LocalDate,
    val end: LocalDate,
    val points: List<WeightChartPoint>,
    val average: Double?,
    val lowest: Double?,
    val highest: Double?,
    /** Last entry minus first entry in the period. Null with fewer than two entries. */
    val change: Double?,
) {
    val entryCount: Int get() = points.count { it.weightKg != null }
}

object WeightLimits {
    const val MIN_KG = 20.0
    const val MAX_KG = 300.0
}

/** Display and input unit. Weights are always stored in kg and converted only for display and input. */
enum class WeightUnit(private val kgPerUnit: Double) {
    KG(1.0),
    LB(0.45359237),
    ;

    fun fromKg(kg: Double): Double = kg / kgPerUnit
    fun toKg(value: Double): Double = value * kgPerUnit

    /** Whole-number limits in this unit that stay inside [WeightLimits] (20-300 kg, 45-661 lb). */
    val min: Int get() = kotlin.math.ceil(fromKg(WeightLimits.MIN_KG)).toInt()
    val max: Int get() = kotlin.math.floor(fromKg(WeightLimits.MAX_KG)).toInt()

    companion object {
        /** Countries that weigh people in pounds by default. */
        private val POUND_COUNTRIES = setOf("US", "LR", "MM")

        fun defaultFor(countryCode: String): WeightUnit = if (countryCode.uppercase() in POUND_COUNTRIES) LB else KG
    }
}
