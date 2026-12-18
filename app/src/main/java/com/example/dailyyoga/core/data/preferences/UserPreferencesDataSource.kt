package com.example.dailyyoga.core.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.example.dailyyoga.core.model.ReminderSettings
import com.example.dailyyoga.core.model.UserPreferences
import com.example.dailyyoga.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.DayOfWeek
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesDataSource @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val preferences: Flow<UserPreferences> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { prefs ->
            val defaults = ReminderSettings()
            UserPreferences(
                onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
                dailyGoalMinutes = prefs[Keys.DAILY_GOAL] ?: UserPreferences.DEFAULT_DAILY_GOAL_MINUTES,
                reminder = ReminderSettings(
                    enabled = prefs[Keys.REMINDER_ENABLED] ?: defaults.enabled,
                    hour = prefs[Keys.REMINDER_HOUR] ?: defaults.hour,
                    minute = prefs[Keys.REMINDER_MINUTE] ?: defaults.minute,
                    days = prefs[Keys.REMINDER_DAYS]
                        ?.mapNotNull { name -> DayOfWeek.entries.firstOrNull { it.name == name } }
                        ?.toSet()
                        ?: defaults.days,
                ),
                weightUnit = prefs[Keys.WEIGHT_UNIT]
                    ?.let { name -> WeightUnit.entries.firstOrNull { it.name == name } }
                    ?: WeightUnit.defaultFor(Locale.getDefault().country),
                heightCm = prefs[Keys.HEIGHT_CM],
            )
        }

    suspend fun setOnboardingCompleted(dailyGoalMinutes: Int) {
        dataStore.edit {
            it[Keys.ONBOARDING_COMPLETED] = true
            it[Keys.DAILY_GOAL] = dailyGoalMinutes
        }
    }

    suspend fun setDailyGoal(minutes: Int) {
        dataStore.edit { it[Keys.DAILY_GOAL] = minutes }
    }

    suspend fun setReminder(settings: ReminderSettings) {
        dataStore.edit {
            it[Keys.REMINDER_ENABLED] = settings.enabled
            it[Keys.REMINDER_HOUR] = settings.hour
            it[Keys.REMINDER_MINUTE] = settings.minute
            it[Keys.REMINDER_DAYS] = settings.days.map(DayOfWeek::name).toSet()
        }
    }

    suspend fun setWeightUnit(unit: WeightUnit) {
        dataStore.edit { it[Keys.WEIGHT_UNIT] = unit.name }
    }

    suspend fun setHeight(cm: Double) {
        dataStore.edit { it[Keys.HEIGHT_CM] = cm }
    }

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val DAILY_GOAL = intPreferencesKey("daily_goal_minutes")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val REMINDER_DAYS = stringSetPreferencesKey("reminder_days")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val HEIGHT_CM = doublePreferencesKey("height_cm")
    }
}
