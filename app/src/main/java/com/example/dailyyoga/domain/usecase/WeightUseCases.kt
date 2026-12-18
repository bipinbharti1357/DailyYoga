package com.example.dailyyoga.domain.usecase

import com.example.dailyyoga.domain.model.WeightChartPoint
import com.example.dailyyoga.domain.model.WeightEntry
import com.example.dailyyoga.domain.model.WeightLimits
import com.example.dailyyoga.domain.model.WeightPeriod
import com.example.dailyyoga.domain.model.WeightSummary
import com.example.dailyyoga.domain.model.WeightUnit
import com.example.dailyyoga.core.data.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.example.dailyyoga.domain.repository.WeightRepository
import kotlinx.coroutines.flow.Flow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject
import kotlin.math.roundToLong

class ObserveWeightEntriesUseCase @Inject constructor(private val repository: WeightRepository) {
    operator fun invoke(): Flow<List<WeightEntry>> = repository.observeEntries()
}

class SaveWeightUseCase @Inject constructor(private val repository: WeightRepository) {
    /**
     * Saves [weightKg] rounded to 0.01 kg. That is finer than the 0.1 shown in either unit, so a
     * value typed in pounds reads back exactly. The value must be within [WeightLimits].
     */
    suspend operator fun invoke(date: LocalDate, weightKg: Double) {
        require(weightKg in WeightLimits.MIN_KG - 0.01..WeightLimits.MAX_KG + 0.01) { "Weight out of range: $weightKg" }
        repository.save(WeightEntry(date, Weights.roundToHundredth(weightKg)))
    }
}

class ObserveWeightUnitUseCase @Inject constructor(private val preferences: UserPreferencesRepository) {
    operator fun invoke(): Flow<WeightUnit> = preferences.preferences.map { it.weightUnit }.distinctUntilChanged()
}

class SetWeightUnitUseCase @Inject constructor(private val preferences: UserPreferencesRepository) {
    suspend operator fun invoke(unit: WeightUnit) = preferences.setWeightUnit(unit)
}

class DeleteWeightUseCase @Inject constructor(private val repository: WeightRepository) {
    suspend operator fun invoke(date: LocalDate) = repository.delete(date)
}

enum class WeightInputError { EMPTY, INVALID, OUT_OF_RANGE }

/** Pure helpers for weight input, periods and statistics. */
object Weights {

    fun roundToTenth(value: Double): Double = (value * 10).roundToLong() / 10.0

    fun roundToHundredth(value: Double): Double = (value * 100).roundToLong() / 100.0

    /**
     * Parses user input such as "72.5" or "72,5", typed in [unit]. Returns the weight in kg
     * (rounded to 0.01 kg) or the reason the input is not valid.
     */
    fun parse(text: String, unit: WeightUnit = WeightUnit.KG): Result<Double> {
        val trimmed = text.trim().replace(',', '.')
        if (trimmed.isEmpty()) return Result.failure(WeightInputException(WeightInputError.EMPTY))
        if (!trimmed.matches(Regex("""\d{1,3}(\.\d{0,2})?"""))) {
            return Result.failure(WeightInputException(WeightInputError.INVALID))
        }
        val value = roundToTenth(trimmed.toDouble())
        if (value < unit.min || value > unit.max) {
            return Result.failure(WeightInputException(WeightInputError.OUT_OF_RANGE))
        }
        return Result.success(roundToHundredth(unit.toKg(value)))
    }

    /** Weeks start on Monday (ISO-8601). */
    fun periodStart(period: WeightPeriod, date: LocalDate): LocalDate = when (period) {
        WeightPeriod.WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        WeightPeriod.MONTH -> date.withDayOfMonth(1)
    }

    fun periodEnd(period: WeightPeriod, start: LocalDate): LocalDate = when (period) {
        WeightPeriod.WEEK -> start.plusDays(6)
        WeightPeriod.MONTH -> start.plusMonths(1).minusDays(1)
    }

    fun shift(period: WeightPeriod, date: LocalDate, by: Long): LocalDate = when (period) {
        WeightPeriod.WEEK -> date.plusWeeks(by)
        WeightPeriod.MONTH -> date.plusMonths(by)
    }

    /** Builds one chart point per day of the period containing [date], plus its statistics. */
    fun summarize(entries: List<WeightEntry>, period: WeightPeriod, date: LocalDate): WeightSummary {
        val start = periodStart(period, date)
        val end = periodEnd(period, start)
        val byDate = entries.associate { it.date to it.weightKg }
        val points = generateSequence(start) { it.plusDays(1) }
            .takeWhile { !it.isAfter(end) }
            .map { WeightChartPoint(it, byDate[it]) }
            .toList()
        val values = points.mapNotNull { it.weightKg }
        return WeightSummary(
            period = period,
            start = start,
            end = end,
            points = points,
            average = values.takeIf { it.isNotEmpty() }?.average(),
            lowest = values.minOrNull(),
            highest = values.maxOrNull(),
            change = if (values.size >= 2) values.last() - values.first() else null,
        )
    }
}

class WeightInputException(val error: WeightInputError) : IllegalArgumentException(error.name)
