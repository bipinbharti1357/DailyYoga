@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.dailyyoga.presentation

import androidx.lifecycle.SavedStateHandle
import com.example.dailyyoga.data.local.database.YogaWorkoutSeedData
import com.example.dailyyoga.domain.usecase.GetCategoryExercisesUseCase
import com.example.dailyyoga.domain.usecase.GetYogaCategoriesUseCase
import com.example.dailyyoga.domain.usecase.GetYogaExerciseUseCase
import com.example.dailyyoga.presentation.categories.YogaCategoriesUiState
import com.example.dailyyoga.presentation.categories.YogaCategoriesViewModel
import com.example.dailyyoga.presentation.exercises.ExerciseDetailsUiState
import com.example.dailyyoga.presentation.exercises.ExerciseDetailsViewModel
import com.example.dailyyoga.presentation.exercises.ExerciseListUiState
import com.example.dailyyoga.presentation.exercises.ExerciseListViewModel
import com.example.dailyyoga.testing.FakeYogaWorkoutRepository
import com.example.dailyyoga.testing.MainDispatcherRule
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WorkoutViewModelsTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val repository = FakeYogaWorkoutRepository()

    private fun TestScope.categoriesViewModel() = YogaCategoriesViewModel(GetYogaCategoriesUseCase(repository)).also { vm ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
    }

    private fun TestScope.listViewModel(categoryId: Long) = ExerciseListViewModel(
        SavedStateHandle(mapOf(ExerciseListViewModel.KEY_CATEGORY_ID to categoryId)),
        GetCategoryExercisesUseCase(repository),
    ).also { vm -> backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() } }

    private fun TestScope.detailsViewModel(exerciseId: Long) = ExerciseDetailsViewModel(
        SavedStateHandle(mapOf(ExerciseDetailsViewModel.KEY_EXERCISE_ID to exerciseId)),
        GetYogaExerciseUseCase(repository),
    ).also { vm -> backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() } }

    // ---------------------------------------------------------------- categories

    @Test fun categories_showsEveryCategoryWithItsExerciseCount() = runTest {
        val state = categoriesViewModel().uiState.value as YogaCategoriesUiState.Success
        assertEquals(listOf(5, 5, 5, 9), state.categories.map { it.exerciseCount })
    }

    @Test fun categories_errorThenRetryRecovers() = runTest {
        repository.failWith = IllegalStateException("database unavailable")
        val vm = categoriesViewModel()
        assertEquals(YogaCategoriesUiState.Error("database unavailable"), vm.uiState.value)

        repository.failWith = null
        vm.retry()
        assertTrue(vm.uiState.value is YogaCategoriesUiState.Success)
    }

    @Test fun categories_emptyWhenNothingIsStored() = runTest {
        val empty = FakeYogaWorkoutRepository(categories = emptyList(), exercises = emptyList())
        val vm = YogaCategoriesViewModel(GetYogaCategoriesUseCase(empty))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        assertEquals(YogaCategoriesUiState.Empty, vm.uiState.value)
    }

    // ---------------------------------------------------------------- exercise list

    @Test fun list_showsCategoryExercisesInOrder() = runTest {
        val state = listViewModel(YogaWorkoutSeedData.PUSH_UP_CATEGORY_ID).uiState.value as ExerciseListUiState.Success
        assertEquals("Push-Up Workout", state.category.name)
        assertEquals(listOf(301L, 302L, 303L, 304L, 305L), state.exercises.map { it.id })
    }

    @Test fun list_unknownCategoryIsNotFound() = runTest {
        assertEquals(ExerciseListUiState.NotFound, listViewModel(99).uiState.value)
    }

    @Test fun list_categoryWithoutExercisesIsEmpty() = runTest {
        val vm = listViewModel(YogaWorkoutSeedData.CARDIO_CATEGORY_ID)
        repository.exercises.update { list -> list.filterNot { it.categoryId == YogaWorkoutSeedData.CARDIO_CATEGORY_ID } }
        assertTrue(vm.uiState.value is ExerciseListUiState.Empty)
    }

    @Test fun list_errorIsReported() = runTest {
        repository.failWith = IllegalStateException("boom")
        assertEquals(ExerciseListUiState.Error("boom"), listViewModel(1).uiState.value)
    }

    // ---------------------------------------------------------------- details

    @Test fun details_showsExerciseWithVideoAndImage() = runTest {
        val exercise = (detailsViewModel(201).uiState.value as ExerciseDetailsUiState.Success).exercise
        assertEquals("Jumping Jack", exercise.name)
        assertEquals("https://www.youtube.com/watch?v=uLVt6u15L98", exercise.videoUrl)
        assertEquals("https://img.youtube.com/vi/uLVt6u15L98/hqdefault.jpg", exercise.videoThumbnailUrl)
        assertTrue(exercise.imageUrl.endsWith("/drawable/photo_jumping_jack"))
    }

    @Test fun details_unknownExerciseIsNotFound() = runTest {
        assertEquals(ExerciseDetailsUiState.NotFound, detailsViewModel(12345).uiState.value)
    }
}
