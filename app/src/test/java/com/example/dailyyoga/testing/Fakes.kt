package com.example.dailyyoga.testing

import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.data.repository.ExerciseRepository
import com.example.dailyyoga.core.data.repository.RoutineRepository
import com.example.dailyyoga.core.data.repository.SessionRepository
import com.example.dailyyoga.core.data.repository.UserPreferencesRepository
import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.model.ReminderSettings
import com.example.dailyyoga.core.model.Routine
import com.example.dailyyoga.core.model.UserPreferences
import com.example.dailyyoga.core.model.WorkoutSession
import com.example.dailyyoga.core.reminder.ReminderScheduler
import com.example.dailyyoga.data.local.database.YogaWorkoutSeedData
import com.example.dailyyoga.data.local.entity.YogaCategoryEntity
import com.example.dailyyoga.data.local.entity.YogaCategoryWithCount
import com.example.dailyyoga.data.local.entity.YogaExerciseEntity
import com.example.dailyyoga.data.local.entity.asDomain
import com.example.dailyyoga.domain.repository.YogaWorkoutRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** 2026-12-18T09:00:00Z, a Friday. */
val TEST_NOW: Instant = Instant.parse("2026-12-18T09:00:00Z")
val testClock: Clock = Clock.fixed(TEST_NOW, ZoneOffset.UTC)

class FakeExerciseRepository(
    private val exercises: List<Exercise> = ExerciseCatalog.exercises,
    var failWith: Throwable? = null,
) : ExerciseRepository {
    override fun observeExercises(): Flow<List<Exercise>> = flow {
        failWith?.let { throw it }
        emit(exercises)
    }
    override fun observeExercise(id: String): Flow<Exercise?> = flow { emit(exercises.firstOrNull { it.id == id }) }
    override suspend fun getExercises(ids: List<String>): List<Exercise> =
        ids.mapNotNull { id -> exercises.firstOrNull { it.id == id } }
}

class FakeRoutineRepository(initial: List<Routine> = emptyList()) : RoutineRepository {
    val routines = MutableStateFlow(initial)
    private var nextId = (initial.maxOfOrNull { it.id } ?: 0) + 1

    override fun observeRoutines(): Flow<List<Routine>> = routines
    override fun observeRoutine(id: Long): Flow<Routine?> = routines.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun saveRoutine(routine: Routine): Long {
        val id = if (routine.id == 0L) nextId++ else routine.id
        routines.update { list -> list.filterNot { it.id == id } + routine.copy(id = id) }
        return id
    }
    override suspend fun deleteRoutine(id: Long) = routines.update { list -> list.filterNot { it.id == id } }
}

class FakeSessionRepository(initial: List<WorkoutSession> = emptyList()) : SessionRepository {
    val sessions = MutableStateFlow(initial)
    var failOnSave: Throwable? = null

    override fun observeSessions(): Flow<List<WorkoutSession>> = sessions.map { it.sortedByDescending(WorkoutSession::startedAt) }
    override suspend fun saveSession(session: WorkoutSession): Long {
        failOnSave?.let { throw it }
        val id = (sessions.value.maxOfOrNull { it.id } ?: 0) + 1
        sessions.update { it + session.copy(id = id) }
        return id
    }
    override suspend fun deleteSession(id: Long) = sessions.update { list -> list.filterNot { it.id == id } }
}

class FakeUserPreferencesRepository(initial: UserPreferences = UserPreferences()) : UserPreferencesRepository {
    private val state = MutableStateFlow(initial)
    override val preferences: Flow<UserPreferences> = state
    val current: UserPreferences get() = state.value

    override suspend fun completeOnboarding(dailyGoalMinutes: Int) =
        state.update { it.copy(onboardingCompleted = true, dailyGoalMinutes = dailyGoalMinutes) }
    override suspend fun setDailyGoal(minutes: Int) = state.update { it.copy(dailyGoalMinutes = minutes) }
    override suspend fun setReminder(settings: ReminderSettings) = state.update { it.copy(reminder = settings) }
    override suspend fun setWeightUnit(unit: com.example.dailyyoga.domain.model.WeightUnit) =
        state.update { it.copy(weightUnit = unit) }
    override suspend fun setHeight(cm: Double) = state.update { it.copy(heightCm = cm) }
}

class FakeReminderScheduler : ReminderScheduler {
    val applied = mutableListOf<ReminderSettings>()
    override fun apply(settings: ReminderSettings) {
        applied += settings
    }
}

fun session(
    daysAgo: Long,
    minutes: Int,
    exerciseIds: List<String> = listOf("mountain"),
    id: Long = 0,
) = WorkoutSession(
    id = id,
    title = "Test",
    startedAt = TEST_NOW.minusSeconds(daysAgo * 86_400),
    durationSeconds = minutes * 60,
    exerciseIds = exerciseIds,
    calories = minutes * 3,
)

/** Workout categories backed by the real seed data, mapped exactly as the Room repository maps it. */
class FakeYogaWorkoutRepository(
    categories: List<YogaCategoryEntity> =
        YogaWorkoutSeedData.categories,
    exercises: List<YogaExerciseEntity> =
        YogaWorkoutSeedData.exercises,
    var failWith: Throwable? = null,
) : YogaWorkoutRepository {
    val exercises = MutableStateFlow(exercises.map { it.asDomain() })
    private val categoryEntities = categories

    private fun categoriesNow() = categoryEntities.map { entity ->
        YogaCategoryWithCount(
            entity,
            exercises.value.count { it.categoryId == entity.id },
        ).asDomain()
    }

    private fun <T> guarded(block: () -> Flow<T>): Flow<T> = flow {
        failWith?.let { throw it }
        emitAll(block())
    }

    override fun observeCategories() = guarded { exercises.map { categoriesNow() } }
    override fun observeCategory(categoryId: Long) =
        guarded { exercises.map { categoriesNow().firstOrNull { it.id == categoryId } } }
    override fun observeExercises(categoryId: Long) =
        guarded { exercises.map { list -> list.filter { it.categoryId == categoryId } } }
    override fun observeExercise(exerciseId: Long) =
        guarded { exercises.map { list -> list.firstOrNull { it.id == exerciseId } } }
}

/** In-memory weight log, newest first like the Room DAO. */
class FakeWeightRepository(
    initial: List<com.example.dailyyoga.domain.model.WeightEntry> = emptyList(),
    var failWith: Throwable? = null,
) : com.example.dailyyoga.domain.repository.WeightRepository {
    val entries = MutableStateFlow(initial.sortedByDescending { it.date })

    override fun observeEntries(): Flow<List<com.example.dailyyoga.domain.model.WeightEntry>> = flow {
        failWith?.let { throw it }
        emitAll(entries)
    }

    override suspend fun save(entry: com.example.dailyyoga.domain.model.WeightEntry) {
        entries.update { list -> (list.filterNot { it.date == entry.date } + entry).sortedByDescending { it.date } }
    }

    override suspend fun delete(date: java.time.LocalDate) {
        entries.update { list -> list.filterNot { it.date == date } }
    }
}
