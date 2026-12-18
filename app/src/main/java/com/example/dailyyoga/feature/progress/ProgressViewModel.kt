package com.example.dailyyoga.feature.progress

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.core.data.repository.ExerciseRepository
import com.example.dailyyoga.core.data.repository.SessionRepository
import com.example.dailyyoga.core.data.repository.UserPreferencesRepository
import com.example.dailyyoga.core.domain.ProgressCalculator
import com.example.dailyyoga.core.model.ExerciseCategory
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@Immutable
data class DayMinutes(val date: LocalDate, val minutes: Int, val isToday: Boolean)

@Immutable
data class CategoryShare(val category: ExerciseCategory, val count: Int, val fraction: Float)

@Immutable
data class ProgressData(
    val totalSessions: Int,
    val totalMinutes: Int,
    val totalCalories: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val dailyGoalMinutes: Int,
    val goalDaysThisWeek: Int,
    val lastSevenDays: List<DayMinutes>,
    val categoryBreakdown: List<CategoryShare>,
)

sealed interface ProgressUiState {
    data object Loading : ProgressUiState
    data object Empty : ProgressUiState
    data class Success(val data: ProgressData) : ProgressUiState
    data class Error(val message: String?) : ProgressUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ProgressViewModel @Inject constructor(
    sessionRepository: SessionRepository,
    exerciseRepository: ExerciseRepository,
    preferencesRepository: UserPreferencesRepository,
    private val clock: Clock,
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    val uiState: StateFlow<ProgressUiState> = retryTrigger.flatMapLatest {
        combine(
            sessionRepository.observeSessions(),
            exerciseRepository.observeExercises(),
            preferencesRepository.preferences,
        ) { sessions, exercises, prefs ->
            if (sessions.isEmpty()) return@combine ProgressUiState.Empty
            val zone = clock.zone
            val today = LocalDate.now(clock)
            val perDay = ProgressCalculator.secondsPerDay(sessions, zone)
            val lastSeven = ProgressCalculator.lastDays(today, 7).map { date ->
                DayMinutes(date, ProgressCalculator.minutes(perDay[date] ?: 0), date == today)
            }
            val byId = exercises.associateBy { it.id }
            val categoryCounts = sessions
                .flatMap { it.exerciseIds }
                .mapNotNull { byId[it]?.category }
                .groupingBy { it }
                .eachCount()
            val totalCategoryCount = categoryCounts.values.sum().coerceAtLeast(1)

            ProgressUiState.Success(
                ProgressData(
                    totalSessions = sessions.size,
                    totalMinutes = ProgressCalculator.minutes(sessions.sumOf { it.durationSeconds }),
                    totalCalories = sessions.sumOf { it.calories },
                    currentStreak = ProgressCalculator.currentStreak(perDay.keys, today),
                    longestStreak = ProgressCalculator.longestStreak(perDay.keys),
                    dailyGoalMinutes = prefs.dailyGoalMinutes,
                    goalDaysThisWeek = lastSeven.count { it.minutes >= prefs.dailyGoalMinutes },
                    lastSevenDays = lastSeven,
                    categoryBreakdown = categoryCounts.entries
                        .sortedByDescending { it.value }
                        .map { (category, count) -> CategoryShare(category, count, count.toFloat() / totalCategoryCount) },
                ),
            )
        }.catch { emit(ProgressUiState.Error(it.message)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressUiState.Loading)

    fun retry() {
        retryTrigger.value++
    }
}
