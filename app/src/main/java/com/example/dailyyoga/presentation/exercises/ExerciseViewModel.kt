package com.example.dailyyoga.presentation.exercises

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.domain.model.YogaCategory
import com.example.dailyyoga.domain.model.YogaExercise
import com.example.dailyyoga.domain.usecase.GetCategoryExercisesUseCase
import com.example.dailyyoga.domain.usecase.GetYogaExerciseUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

// ------------------------------------------------------------------ Exercise list

sealed interface ExerciseListUiState {
    data object Loading : ExerciseListUiState
    data object NotFound : ExerciseListUiState
    data class Empty(val category: YogaCategory) : ExerciseListUiState
    data class Success(val category: YogaCategory, val exercises: List<YogaExercise>) : ExerciseListUiState
    data class Error(val message: String?) : ExerciseListUiState
}

/** Exercises of one category. The category ID comes from [com.example.dailyyoga.navigation.CategoryExercisesRoute]. */
@HiltViewModel
class ExerciseListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getCategoryExercises: GetCategoryExercisesUseCase,
) : ViewModel() {

    val categoryId: Long = checkNotNull(savedStateHandle[KEY_CATEGORY_ID]) { "categoryId argument missing" }

    private val retryTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ExerciseListUiState> = retryTrigger
        .flatMapLatest {
            getCategoryExercises(categoryId)
                .map<_, ExerciseListUiState> { result ->
                    when {
                        result == null -> ExerciseListUiState.NotFound
                        result.exercises.isEmpty() -> ExerciseListUiState.Empty(result.category)
                        else -> ExerciseListUiState.Success(result.category, result.exercises)
                    }
                }
                .onStart { emit(ExerciseListUiState.Loading) }
                .catch { emit(ExerciseListUiState.Error(it.message)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseListUiState.Loading)

    fun retry() {
        retryTrigger.value++
    }

    companion object {
        const val KEY_CATEGORY_ID = "categoryId"
    }
}

// ------------------------------------------------------------------ Exercise details

sealed interface ExerciseDetailsUiState {
    data object Loading : ExerciseDetailsUiState
    data object NotFound : ExerciseDetailsUiState
    data class Success(val exercise: YogaExercise) : ExerciseDetailsUiState
    data class Error(val message: String?) : ExerciseDetailsUiState
}

/** One exercise. The exercise ID comes from [com.example.dailyyoga.navigation.WorkoutExerciseRoute]. */
@HiltViewModel
class ExerciseDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    getExercise: GetYogaExerciseUseCase,
) : ViewModel() {

    val exerciseId: Long = checkNotNull(savedStateHandle[KEY_EXERCISE_ID]) { "exerciseId argument missing" }

    private val retryTrigger = MutableStateFlow(0)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<ExerciseDetailsUiState> = retryTrigger
        .flatMapLatest {
            getExercise(exerciseId)
                .map<_, ExerciseDetailsUiState> { exercise ->
                    if (exercise == null) ExerciseDetailsUiState.NotFound else ExerciseDetailsUiState.Success(exercise)
                }
                .onStart { emit(ExerciseDetailsUiState.Loading) }
                .catch { emit(ExerciseDetailsUiState.Error(it.message)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ExerciseDetailsUiState.Loading)

    fun retry() {
        retryTrigger.value++
    }

    companion object {
        const val KEY_EXERCISE_ID = "exerciseId"
    }
}
