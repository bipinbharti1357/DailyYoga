package com.example.dailyyoga.feature.onboarding

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.core.data.repository.UserPreferencesRepository
import com.example.dailyyoga.core.model.UserPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@Immutable
data class OnboardingUiState(
    val goalOptions: List<Int> = GOAL_OPTIONS,
    val selectedGoalMinutes: Int = UserPreferences.DEFAULT_DAILY_GOAL_MINUTES,
    val isSaving: Boolean = false,
    val isCompleted: Boolean = false,
    val errorMessage: String? = null,
) {
    companion object {
        val GOAL_OPTIONS = listOf(5, 10, 15, 20, 30, 45)
    }
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val selectedGoal = savedStateHandle.getStateFlow(KEY_GOAL, UserPreferences.DEFAULT_DAILY_GOAL_MINUTES)
    private val progress = MutableStateFlow(OnboardingUiState())

    val uiState: StateFlow<OnboardingUiState> = combine(selectedGoal, progress) { goal, state ->
        state.copy(selectedGoalMinutes = goal)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OnboardingUiState())

    fun selectGoal(minutes: Int) {
        savedStateHandle[KEY_GOAL] = minutes
    }

    fun completeOnboarding() {
        if (progress.value.isSaving) return
        progress.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching { preferencesRepository.completeOnboarding(selectedGoal.value) }
                .onSuccess { progress.update { it.copy(isSaving = false, isCompleted = true) } }
                .onFailure { e -> progress.update { it.copy(isSaving = false, errorMessage = e.message) } }
        }
    }

    private companion object {
        const val KEY_GOAL = "goal"
    }
}
