package com.example.dailyyoga.domain.usecase

import com.example.dailyyoga.core.data.repository.UserPreferencesRepository
import com.example.dailyyoga.domain.model.BmiCategory
import com.example.dailyyoga.domain.model.BmiResult
import com.example.dailyyoga.domain.model.HeightLimits
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlin.math.roundToLong

class ObserveHeightUseCase @Inject constructor(private val preferences: UserPreferencesRepository) {
    /** Height in cm, or null when it hasn't been entered. */
    operator fun invoke(): Flow<Double?> = preferences.preferences.map { it.heightCm }.distinctUntilChanged()
}

class SetHeightUseCase @Inject constructor(private val preferences: UserPreferencesRepository) {
    suspend operator fun invoke(heightCm: Double) {
        require(heightCm in HeightLimits.MIN_CM..HeightLimits.MAX_CM) { "Height out of range: $heightCm" }
        preferences.setHeight((heightCm * 10).roundToLong() / 10.0)
    }
}

object Bmi {
    const val HEALTHY_MIN = 18.5
    const val HEALTHY_MAX = 24.9

    fun calculate(weightKg: Double, heightCm: Double): BmiResult {
        val metres = heightCm / 100
        val squared = metres * metres
        val value = Weights.roundToTenth(weightKg / squared)
        return BmiResult(
            value = value,
            category = BmiCategory.entries.last { value >= it.lowerBound },
            healthyMinKg = HEALTHY_MIN * squared,
            healthyMaxKg = HEALTHY_MAX * squared,
        )
    }
}

enum class HeightInputError { EMPTY, INVALID, OUT_OF_RANGE }

class HeightInputException(val error: HeightInputError) : IllegalArgumentException(error.name)

object Heights {
    const val CM_PER_INCH = 2.54
    private const val INCHES_PER_FOOT = 12

    private val number = Regex("""\d{1,3}([.,]\d)?""")

    /** Parses centimetres, e.g. "170" or "170.5". */
    fun parseCm(text: String): Result<Double> {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return fail(HeightInputError.EMPTY)
        if (!trimmed.matches(number)) return fail(HeightInputError.INVALID)
        return checkRange(trimmed.replace(',', '.').toDouble())
    }

    /** Parses feet and inches, e.g. "5" and "7". Empty inches count as 0; inches must be below 12. */
    fun parseFeetInches(feet: String, inches: String): Result<Double> {
        val f = feet.trim()
        val i = inches.trim().ifEmpty { "0" }
        if (f.isEmpty()) return fail(HeightInputError.EMPTY)
        if (!f.matches(Regex("""\d""")) || !i.matches(number)) return fail(HeightInputError.INVALID)
        val inchValue = i.replace(',', '.').toDouble()
        if (inchValue >= INCHES_PER_FOOT) return fail(HeightInputError.INVALID)
        return checkRange((f.toInt() * INCHES_PER_FOOT + inchValue) * CM_PER_INCH)
    }

    /** Whole feet and inches, rounded to the nearest inch. */
    fun toFeetInches(cm: Double): Pair<Int, Int> {
        val totalInches = (cm / CM_PER_INCH).roundToInt()
        return totalInches / INCHES_PER_FOOT to totalInches % INCHES_PER_FOOT
    }

    private fun checkRange(cm: Double): Result<Double> =
        if (cm < HeightLimits.MIN_CM || cm > HeightLimits.MAX_CM) fail(HeightInputError.OUT_OF_RANGE)
        else Result.success((cm * 10).roundToLong() / 10.0)

    private fun fail(error: HeightInputError) = Result.failure<Double>(HeightInputException(error))
}
