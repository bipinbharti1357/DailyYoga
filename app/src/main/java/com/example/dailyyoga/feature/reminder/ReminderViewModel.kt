package com.example.dailyyoga.feature.reminder

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.core.data.repository.UserPreferencesRepository
import com.example.dailyyoga.core.model.ReminderSettings
import com.example.dailyyoga.core.reminder.ReminderScheduler
import com.example.dailyyoga.feature.onboarding.OnboardingUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import javax.inject.Inject

@Immutable
data class ReminderSettingsData(
    val reminder: ReminderSettings,
    val dailyGoalMinutes: Int,
    val goalOptions: List<Int> = OnboardingUiState.GOAL_OPTIONS,
)

sealed interface ReminderUiState {
    data object Loading : ReminderUiState
    data class Success(val data: ReminderSettingsData, val saveError: String? = null) : ReminderUiState
    data class Error(val message: String?) : ReminderUiState
}

@HiltViewModel
class ReminderViewModel @Inject constructor(
    private val preferencesRepository: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler,
) : ViewModel() {

    private val saveError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ReminderUiState> = combine(
        preferencesRepository.preferences.map { ReminderSettingsData(it.reminder, it.dailyGoalMinutes) },
        saveError,
    ) { data, error -> ReminderUiState.Success(data, error) as ReminderUiState }
        .catch { emit(ReminderUiState.Error(it.message)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReminderUiState.Loading)

    private val current: ReminderSettings?
        get() = (uiState.value as? ReminderUiState.Success)?.data?.reminder

    fun setEnabled(enabled: Boolean) = update { it.copy(enabled = enabled) }

    fun setTime(hour: Int, minute: Int) = update { it.copy(hour = hour, minute = minute) }

    fun toggleDay(day: DayOfWeek) = update {
        it.copy(days = if (day in it.days) it.days - day else it.days + day)
    }

    fun setDailyGoal(minutes: Int) {
        viewModelScope.launch {
            runCatching { preferencesRepository.setDailyGoal(minutes) }
                .onFailure { saveError.value = it.message.orEmpty() }
        }
    }

    fun onErrorShown() {
        saveError.value = null
    }

    private inline fun update(transform: (ReminderSettings) -> ReminderSettings) {
        val settings = transform(current ?: return)
        viewModelScope.launch {
            runCatching {
                preferencesRepository.setReminder(settings)
                reminderScheduler.apply(settings)
            }.onFailure { saveError.value = it.message.orEmpty() }
        }
    }
}
