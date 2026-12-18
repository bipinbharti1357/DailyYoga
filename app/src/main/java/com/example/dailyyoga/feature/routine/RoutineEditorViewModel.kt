package com.example.dailyyoga.feature.routine

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.core.data.repository.ExerciseRepository
import com.example.dailyyoga.core.data.repository.RoutineRepository
import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.model.Routine
import com.example.dailyyoga.navigation.NO_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import javax.inject.Inject

enum class RoutineValidationError { NAME_REQUIRED, NO_EXERCISES }

@Immutable
data class RoutineEditorUiState(
    val isLoading: Boolean = true,
    val isNew: Boolean = true,
    val name: String = "",
    val selected: List<Exercise> = emptyList(),
    val available: List<Exercise> = emptyList(),
    val validationError: RoutineValidationError? = null,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
) {
    val totalSeconds: Int get() = selected.sumOf { it.durationSeconds }
    val selectedIds: Set<String> get() = selected.mapTo(HashSet()) { it.id }
}

@HiltViewModel
class RoutineEditorViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val routineRepository: RoutineRepository,
    private val exerciseRepository: ExerciseRepository,
    private val clock: Clock,
) : ViewModel() {

    private val routineId: Long = savedStateHandle["routineId"] ?: NO_ID
    private var createdAt: Instant? = null

    private val _uiState = MutableStateFlow(RoutineEditorUiState(isNew = routineId == NO_ID))
    val uiState: StateFlow<RoutineEditorUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            runCatching {
                val exercises = exerciseRepository.observeExercises().first()
                val byId = exercises.associateBy { it.id }
                // Restore in-progress edits after process death before falling back to stored data.
                val savedName: String? = savedStateHandle[KEY_NAME]
                val savedIds: List<String>? = savedStateHandle.get<Array<String>>(KEY_IDS)?.toList()
                val routine = if (routineId != NO_ID) routineRepository.observeRoutine(routineId).first() else null
                createdAt = routine?.createdAt
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        available = exercises,
                        name = savedName ?: routine?.name.orEmpty(),
                        selected = (savedIds ?: routine?.exerciseIds.orEmpty()).mapNotNull(byId::get),
                    )
                }
            }.onFailure { e -> _uiState.update { it.copy(isLoading = false, errorMessage = e.message) } }
        }
    }

    fun onNameChange(name: String) {
        savedStateHandle[KEY_NAME] = name
        _uiState.update {
            it.copy(
                name = name,
                validationError = it.validationError.takeUnless { e -> e == RoutineValidationError.NAME_REQUIRED },
            )
        }
    }

    fun toggleExercise(exercise: Exercise) = updateSelection { selected ->
        if (selected.any { it.id == exercise.id }) selected.filterNot { it.id == exercise.id } else selected + exercise
    }

    fun moveUp(index: Int) = updateSelection { selected ->
        if (index <= 0 || index > selected.lastIndex) selected
        else selected.toMutableList().apply { add(index - 1, removeAt(index)) }
    }

    fun moveDown(index: Int) = updateSelection { selected ->
        if (index < 0 || index >= selected.lastIndex) selected
        else selected.toMutableList().apply { add(index + 1, removeAt(index)) }
    }

    fun save() {
        val state = _uiState.value
        if (state.isSaving) return
        val error = when {
            state.name.isBlank() -> RoutineValidationError.NAME_REQUIRED
            state.selected.isEmpty() -> RoutineValidationError.NO_EXERCISES
            else -> null
        }
        if (error != null) {
            _uiState.update { it.copy(validationError = error) }
            return
        }
        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                routineRepository.saveRoutine(
                    Routine(
                        id = if (routineId == NO_ID) 0 else routineId,
                        name = state.name.trim(),
                        exerciseIds = state.selected.map { it.id },
                        createdAt = createdAt ?: Instant.now(clock),
                    ),
                )
            }
                .onSuccess { _uiState.update { it.copy(isSaving = false, isSaved = true) } }
                .onFailure { e -> _uiState.update { it.copy(isSaving = false, errorMessage = e.message) } }
        }
    }

    private inline fun updateSelection(transform: (List<Exercise>) -> List<Exercise>) {
        _uiState.update { state ->
            val selected = transform(state.selected)
            savedStateHandle[KEY_IDS] = selected.map { it.id }.toTypedArray()
            state.copy(
                selected = selected,
                validationError = state.validationError.takeUnless {
                    it == RoutineValidationError.NO_EXERCISES && selected.isNotEmpty()
                },
            )
        }
    }

    private companion object {
        const val KEY_NAME = "name"
        const val KEY_IDS = "exercise_ids"
    }
}
