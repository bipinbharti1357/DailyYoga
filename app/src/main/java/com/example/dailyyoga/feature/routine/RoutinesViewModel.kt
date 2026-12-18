package com.example.dailyyoga.feature.routine

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.core.data.repository.ExerciseRepository
import com.example.dailyyoga.core.data.repository.RoutineRepository
import com.example.dailyyoga.core.domain.RoutineSummary
import com.example.dailyyoga.core.domain.summarize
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
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface RoutinesUiState {
    data object Loading : RoutinesUiState
    data object Empty : RoutinesUiState
    data class Success(val routines: List<RoutineSummary>) : RoutinesUiState
    data class Error(val message: String?) : RoutinesUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class RoutinesViewModel @Inject constructor(
    private val routineRepository: RoutineRepository,
    private val exerciseRepository: ExerciseRepository,
) : ViewModel() {

    private val retryTrigger = MutableStateFlow(0)

    private val _message = MutableStateFlow<String?>(null)
    /** Transient error message to show in a snackbar. */
    val message: StateFlow<String?> = _message.asStateFlow()

    val uiState: StateFlow<RoutinesUiState> = retryTrigger.flatMapLatest {
        combine(routineRepository.observeRoutines(), exerciseRepository.observeExercises()) { routines, exercises ->
            val byId = exercises.associateBy { it.id }
            if (routines.isEmpty()) RoutinesUiState.Empty
            else RoutinesUiState.Success(routines.map { it.summarize(byId) })
        }.catch { emit(RoutinesUiState.Error(it.message)) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RoutinesUiState.Loading)

    fun deleteRoutine(id: Long) {
        viewModelScope.launch {
            runCatching { routineRepository.deleteRoutine(id) }
                .onFailure { _message.value = it.message ?: "" }
        }
    }

    fun onMessageShown() {
        _message.value = null
    }

    fun retry() {
        retryTrigger.value++
    }
}
