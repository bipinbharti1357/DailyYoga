package com.example.dailyyoga.core.data.repository

import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.model.ReminderSettings
import com.example.dailyyoga.core.model.Routine
import com.example.dailyyoga.core.model.UserPreferences
import com.example.dailyyoga.core.model.WorkoutSession
import com.example.dailyyoga.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow

interface ExerciseRepository {
    fun observeExercises(): Flow<List<Exercise>>
    fun observeExercise(id: String): Flow<Exercise?>
    suspend fun getExercises(ids: List<String>): List<Exercise>
}

interface RoutineRepository {
    fun observeRoutines(): Flow<List<Routine>>
    fun observeRoutine(id: Long): Flow<Routine?>
    suspend fun saveRoutine(routine: Routine): Long
    suspend fun deleteRoutine(id: Long)
}

interface SessionRepository {
    fun observeSessions(): Flow<List<WorkoutSession>>
    suspend fun saveSession(session: WorkoutSession): Long
    suspend fun deleteSession(id: Long)
}

interface UserPreferencesRepository {
    val preferences: Flow<UserPreferences>
    suspend fun completeOnboarding(dailyGoalMinutes: Int)
    suspend fun setDailyGoal(minutes: Int)
    suspend fun setReminder(settings: ReminderSettings)
    suspend fun setWeightUnit(unit: WeightUnit)
    suspend fun setHeight(cm: Double)
}
