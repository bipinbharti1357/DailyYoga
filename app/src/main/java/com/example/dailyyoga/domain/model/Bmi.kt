package com.example.dailyyoga.domain.model

import androidx.compose.runtime.Immutable

/** WHO adult BMI categories. [lowerBound] is the lowest BMI (rounded to 0.1) in the category. */
enum class BmiCategory(val lowerBound: Double) {
    UNDERWEIGHT(0.0),
    NORMAL(18.5),
    OVERWEIGHT(25.0),
    OBESE(30.0),
}

/**
 * Body mass index for one weight and height. [value] is rounded to 0.1, and [category] is
 * based on that rounded value. [healthyMinKg]..[healthyMaxKg] is the weight range that gives a
 * BMI of 18.5 to 24.9 at this height.
 */
@Immutable
data class BmiResult(
    val value: Double,
    val category: BmiCategory,
    val healthyMinKg: Double,
    val healthyMaxKg: Double,
)

object HeightLimits {
    const val MIN_CM = 50.0
    const val MAX_CM = 250.0
}

/** How height is entered and shown: centimetres, or feet and inches (used together with pounds). */
enum class HeightSystem {
    METRIC,
    IMPERIAL,
    ;

    companion object {
        fun forUnit(unit: WeightUnit): HeightSystem = if (unit == WeightUnit.LB) IMPERIAL else METRIC
    }
}
