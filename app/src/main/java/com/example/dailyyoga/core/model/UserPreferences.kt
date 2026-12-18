package com.example.dailyyoga.core.model

import androidx.compose.runtime.Immutable
import com.example.dailyyoga.domain.model.WeightUnit
import java.time.DayOfWeek

@Immutable
data class ReminderSettings(
    val enabled: Boolean = false,
    val hour: Int = 7,
    val minute: Int = 0,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
)

@Immutable
data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val dailyGoalMinutes: Int = DEFAULT_DAILY_GOAL_MINUTES,
    val reminder: ReminderSettings = ReminderSettings(),
    val weightUnit: WeightUnit = WeightUnit.KG,
    /** Height in cm for BMI, or null when it hasn't been entered. */
    val heightCm: Double? = null,
) {
    companion object {
        const val DEFAULT_DAILY_GOAL_MINUTES = 15
    }
}
