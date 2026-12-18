package com.example.dailyyoga.feature.library

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.core.data.repository.ExerciseRepository
import com.example.dailyyoga.core.model.Difficulty
import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.model.ExerciseCategory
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
import javax.inject.Inject

sealed interface LibraryResults {
    data object Loading : LibraryResults
    data object Empty : LibraryResults
    data class Success(val exercises: List<Exercise>) : LibraryResults
    data class Error(val message: String?) : LibraryResults
}

@Immutable
data class LibraryUiState(
    val query: String = "",
    val selectedCategory: ExerciseCategory? = null,
    val selectedDifficulty: Difficulty? = null,
    val categories: List<ExerciseCategory> = ExerciseCategory.poseCategories,
    val results: LibraryResults = LibraryResults.Loading,
)

private sealed interface Source {
    data object Loading : Source
    data class Loaded(val exercises: List<Exercise>) : Source
    data class Failed(val message: String?) : Source
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val exerciseRepository: ExerciseRepository,
) : ViewModel() {

    private val query = savedStateHandle.getStateFlow(KEY_QUERY, "")
    private val category = savedStateHandle.getStateFlow<String?>(KEY_CATEGORY, null)
    private val difficulty = savedStateHandle.getStateFlow<String?>(KEY_DIFFICULTY, null)
    private val retryTrigger = MutableStateFlow(0)

    private val source = retryTrigger.flatMapLatest {
        exerciseRepository.observeExercises()
            .map<List<Exercise>, Source> { Source.Loaded(it) }
            .onStart { emit(Source.Loading) }
            .catch { emit(Source.Failed(it.message)) }
    }

    val uiState: StateFlow<LibraryUiState> = combine(source, query, category, difficulty) { src, q, c, d ->
        val selectedCategory = c?.let(ExerciseCategory::valueOf)
        val selectedDifficulty = d?.let(Difficulty::valueOf)
        LibraryUiState(
            query = q,
            selectedCategory = selectedCategory,
            selectedDifficulty = selectedDifficulty,
            results = when (src) {
                Source.Loading -> LibraryResults.Loading
                is Source.Failed -> LibraryResults.Error(src.message)
                is Source.Loaded -> filter(src.exercises, q, selectedCategory, selectedDifficulty)
                    .let { if (it.isEmpty()) LibraryResults.Empty else LibraryResults.Success(it) }
            },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryUiState())

    fun onQueryChange(value: String) {
        savedStateHandle[KEY_QUERY] = value
    }

    fun onCategorySelected(value: ExerciseCategory?) {
        savedStateHandle[KEY_CATEGORY] = value?.takeUnless { it == uiState.value.selectedCategory }?.name
    }

    fun onDifficultySelected(value: Difficulty?) {
        savedStateHandle[KEY_DIFFICULTY] = value?.takeUnless { it == uiState.value.selectedDifficulty }?.name
    }

    fun clearFilters() {
        savedStateHandle[KEY_QUERY] = ""
        savedStateHandle[KEY_CATEGORY] = null
        savedStateHandle[KEY_DIFFICULTY] = null
    }

    fun retry() {
        retryTrigger.value++
    }

    companion object {
        private const val KEY_QUERY = "query"
        private const val KEY_CATEGORY = "category"
        private const val KEY_DIFFICULTY = "difficulty"

        fun filter(
            exercises: List<Exercise>,
            query: String,
            category: ExerciseCategory?,
            difficulty: Difficulty?,
        ): List<Exercise> {
            val q = query.trim()
            return exercises.filter { exercise ->
                (category == null || exercise.category == category) &&
                    (difficulty == null || exercise.difficulty == difficulty) &&
                    (q.isEmpty() || exercise.name.contains(q, ignoreCase = true) ||
                        exercise.sanskritName.contains(q, ignoreCase = true))
            }
        }
    }
}
