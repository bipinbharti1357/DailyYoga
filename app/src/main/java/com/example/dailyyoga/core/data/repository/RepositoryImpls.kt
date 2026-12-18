package com.example.dailyyoga.core.data.repository

import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.data.local.RoutineDao
import com.example.dailyyoga.core.data.local.SessionDao
import com.example.dailyyoga.core.data.local.asEntity
import com.example.dailyyoga.core.data.local.asModel
import com.example.dailyyoga.core.data.preferences.UserPreferencesDataSource
import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.model.ReminderSettings
import com.example.dailyyoga.core.model.Routine
import com.example.dailyyoga.core.model.UserPreferences
import com.example.dailyyoga.core.model.WorkoutSession
import com.example.dailyyoga.domain.model.WeightUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class CatalogExerciseRepository @Inject constructor() : ExerciseRepository {
    override fun observeExercises(): Flow<List<Exercise>> = flowOf(ExerciseCatalog.exercises)
    override fun observeExercise(id: String): Flow<Exercise?> = flowOf(ExerciseCatalog.find(id))
    override suspend fun getExercises(ids: List<String>): List<Exercise> =
        ids.mapNotNull(ExerciseCatalog::find)
}

class OfflineRoutineRepository @Inject constructor(
    private val dao: RoutineDao,
) : RoutineRepository {
    override fun observeRoutines(): Flow<List<Routine>> =
        dao.observeAll().map { list -> list.map { it.asModel() } }

    override fun observeRoutine(id: Long): Flow<Routine?> =
        dao.observeById(id).map { it?.asModel() }

    override suspend fun saveRoutine(routine: Routine): Long {
        val rowId = dao.upsert(routine.asEntity())
        // Upsert returns -1 when an existing row was updated.
        return if (rowId == -1L) routine.id else rowId
    }

    override suspend fun deleteRoutine(id: Long) = dao.deleteById(id)
}

class OfflineSessionRepository @Inject constructor(
    private val dao: SessionDao,
) : SessionRepository {
    override fun observeSessions(): Flow<List<WorkoutSession>> =
        dao.observeAll().map { list -> list.map { it.asModel() } }

    override suspend fun saveSession(session: WorkoutSession): Long = dao.insert(session.asEntity())

    override suspend fun deleteSession(id: Long) = dao.deleteById(id)
}

class DataStoreUserPreferencesRepository @Inject constructor(
    private val dataSource: UserPreferencesDataSource,
) : UserPreferencesRepository {
    override val preferences: Flow<UserPreferences> = dataSource.preferences
    override suspend fun completeOnboarding(dailyGoalMinutes: Int) =
        dataSource.setOnboardingCompleted(dailyGoalMinutes)
    override suspend fun setDailyGoal(minutes: Int) = dataSource.setDailyGoal(minutes)
    override suspend fun setReminder(settings: ReminderSettings) = dataSource.setReminder(settings)
    override suspend fun setWeightUnit(unit: WeightUnit) = dataSource.setWeightUnit(unit)
    override suspend fun setHeight(cm: Double) = dataSource.setHeight(cm)
}
