package com.example.dailyyoga.feature.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.core.data.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

sealed interface SplashUiState {
    data object Loading : SplashUiState
    data class Ready(val destination: StartDestination) : SplashUiState
}

enum class StartDestination { ONBOARDING, DASHBOARD }

@HiltViewModel
class SplashViewModel @Inject constructor(
    preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val minimumDisplay = flow {
        delay(MIN_SPLASH_MS)
        emit(Unit)
    }

    val uiState: StateFlow<SplashUiState> = combine(
        preferencesRepository.preferences.map { it.onboardingCompleted },
        minimumDisplay,
    ) { onboarded, _ ->
        SplashUiState.Ready(if (onboarded) StartDestination.DASHBOARD else StartDestination.ONBOARDING)
    }
        .catch<SplashUiState> { emit(SplashUiState.Ready(StartDestination.ONBOARDING)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SplashUiState.Loading)

    companion object {
        const val MIN_SPLASH_MS = 1_200L
    }
}
