package com.example.dailyyoga.feature.dashboard

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.data.repository.ExerciseRepository
import com.example.dailyyoga.core.data.repository.RoutineRepository
import com.example.dailyyoga.core.data.repository.SessionRepository
import com.example.dailyyoga.core.data.repository.UserPreferencesRepository
import com.example.dailyyoga.core.domain.ProgressCalculator
import com.example.dailyyoga.core.domain.RoutineSummary
import com.example.dailyyoga.core.domain.summarize
import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.model.WorkoutSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

enum class Greeting { MORNING, AFTERNOON, EVENING }

@Immutable
data class DashboardData(
    val greeting: Greeting,
    val todayMinutes: Int,
    val dailyGoalMinutes: Int,
    val currentStreak: Int,
    val weekSessions: Int,
    val weekMinutes: Int,
    val dailyFlowExerciseCount: Int,
    val dailyFlowDurationSeconds: Int,
    val routines: List<RoutineSummary>,
    val featuredExercises: List<Exercise>,
    val lastSession: WorkoutSession?,
) {
    val goalProgress: Float
        get() = if (dailyGoalMinutes <= 0) 0f else (todayMinutes.toFloat() / dailyGoalMinutes).coerceIn(0f, 1f)
}

sealed interface DashboardUiState {
    data object Loading : DashboardUiState
    data class Success(val data: DashboardData) : DashboardUiState
    data class Error(val message: String?) : DashboardUiState
}

/** One-off navigation requested by the dashboard, consumed by the UI. */
sealed interface DashboardNavigation {
    /** Start the default Daily Flow session. */
    data object StartDailyFlow : DashboardNavigation
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val exerciseRepository: ExerciseRepository,
    private val routineRepository: RoutineRepository,
    private val sessionRepository: SessionRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    private val _navigation = MutableStateFlow<DashboardNavigation?>(null)
    val navigation: StateFlow<DashboardNavigation?> = _navigation.asStateFlow()

    val uiState: StateFlow<DashboardUiState> = retryTrigger
        .flatMapLatest {
            combine(
                exerciseRepository.observeExercises(),
                routineRepository.observeRoutines(),
                sessionRepository.observeSessions(),
                preferencesRepository.preferences,
            ) { exercises, routines, sessions, prefs ->
                val zone = clock.zone
                val today = LocalDate.now(clock)
                val exercisesById = exercises.associateBy { it.id }
                val perDay = ProgressCalculator.secondsPerDay(sessions, zone)
                val week = ProgressCalculator.lastDays(today, 7)
                val dailyFlow = ExerciseCatalog.dailyFlowIds.mapNotNull(exercisesById::get)

                DashboardUiState.Success(
                    DashboardData(
                        greeting = greetingFor(LocalTime.now(clock)),
                        todayMinutes = ProgressCalculator.minutes(perDay[today] ?: 0),
                        dailyGoalMinutes = prefs.dailyGoalMinutes,
                        currentStreak = ProgressCalculator.currentStreak(perDay.keys, today),
                        weekSessions = sessions.count { it.startedAt.atZone(zone).toLocalDate() in week },
                        weekMinutes = ProgressCalculator.minutes(week.sumOf { perDay[it] ?: 0 }),
                        dailyFlowExerciseCount = dailyFlow.size,
                        dailyFlowDurationSeconds = dailyFlow.sumOf { it.durationSeconds },
                        routines = routines.take(3).map { it.summarize(exercisesById) },
                        featuredExercises = featured(exercises, today),
                        lastSession = sessions.firstOrNull(),
                    ),
                ) as DashboardUiState
            }.catch { emit(DashboardUiState.Error(it.message)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState.Loading)

    fun startYoga() {
        _navigation.value = DashboardNavigation.StartDailyFlow
    }

    fun onNavigationHandled() {
        _navigation.value = null
    }

    fun retry() {
        retryTrigger.value++
    }

    private fun greetingFor(time: LocalTime): Greeting = when (time.hour) {
        in 5..11 -> Greeting.MORNING
        in 12..16 -> Greeting.AFTERNOON
        else -> Greeting.EVENING
    }

    /** Rotates a set of featured exercises daily. */
    private fun featured(exercises: List<Exercise>, today: LocalDate): List<Exercise> {
        if (exercises.isEmpty()) return emptyList()
        val start = today.dayOfYear % exercises.size
        return List(minOf(FEATURED_COUNT, exercises.size)) { exercises[(start + it) % exercises.size] }
    }

    private companion object {
        const val FEATURED_COUNT = 4
    }
}
