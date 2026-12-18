package com.example.dailyyoga.feature.history

import androidx.compose.runtime.Immutable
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
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

@Immutable
data class HistoryGroup(
    val date: LocalDate,
    val totalMinutes: Int,
    val sessions: List<WorkoutSession>,
)

sealed interface HistoryUiState {
    data object Loading : HistoryUiState
    data object Empty : HistoryUiState
    data class Success(val groups: List<HistoryGroup>, val totalSessions: Int) : HistoryUiState
    data class Error(val message: String?) : HistoryUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val clock: Clock,
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<HistoryUiState> = retryTrigger.flatMapLatest {
        sessionRepository.observeSessions()
            .map { sessions ->
                if (sessions.isEmpty()) {
                    HistoryUiState.Empty
                } else {
                    val groups = sessions
                        .groupBy { it.startedAt.atZone(clock.zone).toLocalDate() }
                        .map { (date, daySessions) ->
                            HistoryGroup(
                                date = date,
                                totalMinutes = ProgressCalculator.minutes(daySessions.sumOf { it.durationSeconds }),
                                sessions = daySessions.sortedByDescending { it.startedAt },
                            )
                        }
                        .sortedByDescending { it.date }
                    HistoryUiState.Success(groups, sessions.size)
                }
            }
            .catch { emit(HistoryUiState.Error(it.message)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HistoryUiState.Loading)

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            runCatching { sessionRepository.deleteSession(id) }.onFailure { _message.value = it.message ?: "" }
        }
    }

    fun onMessageShown() {
        _message.value = null
    }

    fun retry() {
        retryTrigger.value++
    }
}
