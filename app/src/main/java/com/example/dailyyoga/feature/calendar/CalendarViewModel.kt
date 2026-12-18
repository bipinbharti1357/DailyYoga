package com.example.dailyyoga.feature.calendar

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.core.data.repository.SessionRepository
import com.example.dailyyoga.core.domain.ProgressCalculator
import com.example.dailyyoga.core.model.WorkoutSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

@Immutable
data class CalendarDay(
    val date: LocalDate,
    val minutes: Int,
    val isToday: Boolean,
    val isSelected: Boolean,
    val isFuture: Boolean,
) {
    val practiced: Boolean get() = minutes > 0
}

@Immutable
data class CalendarUiState(
    val month: YearMonth,
    /** Number of empty cells before the first day, for a Monday-first grid. */
    val leadingBlanks: Int = 0,
    val days: List<CalendarDay> = emptyList(),
    val selectedDate: LocalDate? = null,
    val selectedSessions: List<WorkoutSession> = emptyList(),
    val practiceDaysInMonth: Int = 0,
    val minutesInMonth: Int = 0,
    val canGoNext: Boolean = false,
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
)

private sealed interface SessionsResult {
    data object Loading : SessionsResult
    data class Loaded(val sessions: List<WorkoutSession>) : SessionsResult
    data class Failed(val message: String?) : SessionsResult
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class CalendarViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    sessionRepository: SessionRepository,
    private val clock: Clock,
) : ViewModel() {

    private val today: LocalDate get() = LocalDate.now(clock)

    private val month = savedStateHandle.getStateFlow(KEY_MONTH, YearMonth.now(clock).toString())
    private val selected = savedStateHandle.getStateFlow(KEY_SELECTED, LocalDate.now(clock).toString())
    private val retryTrigger = MutableStateFlow(0)

    private val sessions = retryTrigger.flatMapLatest {
        sessionRepository.observeSessions()
            .map<List<WorkoutSession>, SessionsResult> { SessionsResult.Loaded(it) }
            .onStart { emit(SessionsResult.Loading) }
            .catch { emit(SessionsResult.Failed(it.message)) }
    }

    val uiState: StateFlow<CalendarUiState> = combine(sessions, month, selected) { result, monthText, selectedText ->
        val yearMonth = YearMonth.parse(monthText)
        val selectedDate = LocalDate.parse(selectedText)
        val base = CalendarUiState(
            month = yearMonth,
            leadingBlanks = yearMonth.atDay(1).dayOfWeek.value - DayOfWeek.MONDAY.value,
            selectedDate = selectedDate,
            canGoNext = yearMonth < YearMonth.from(today),
        )
        when (result) {
            SessionsResult.Loading -> base.copy(isLoading = true)
            is SessionsResult.Failed -> base.copy(isLoading = false, errorMessage = result.message)
            is SessionsResult.Loaded -> {
                val zone = clock.zone
                val perDay = ProgressCalculator.secondsPerDay(result.sessions, zone)
                val days = (1..yearMonth.lengthOfMonth()).map { dayOfMonth ->
                    val date = yearMonth.atDay(dayOfMonth)
                    CalendarDay(
                        date = date,
                        minutes = ProgressCalculator.minutes(perDay[date] ?: 0),
                        isToday = date == today,
                        isSelected = date == selectedDate,
                        isFuture = date.isAfter(today),
                    )
                }
                base.copy(
                    isLoading = false,
                    days = days,
                    selectedSessions = result.sessions
                        .filter { it.startedAt.atZone(zone).toLocalDate() == selectedDate }
                        .sortedBy { it.startedAt },
                    practiceDaysInMonth = days.count { it.practiced },
                    minutesInMonth = days.sumOf { it.minutes },
                )
            }
        }
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        CalendarUiState(month = YearMonth.now(clock)),
    )

    fun previousMonth() {
        savedStateHandle[KEY_MONTH] = YearMonth.parse(month.value).minusMonths(1).toString()
    }

    fun nextMonth() {
        val next = YearMonth.parse(month.value).plusMonths(1)
        if (next <= YearMonth.from(today)) savedStateHandle[KEY_MONTH] = next.toString()
    }

    fun selectDate(date: LocalDate) {
        savedStateHandle[KEY_SELECTED] = date.toString()
    }

    fun retry() {
        retryTrigger.value++
    }

    private companion object {
        const val KEY_MONTH = "month"
        const val KEY_SELECTED = "selected"
    }
}
