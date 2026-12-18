@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.dailyyoga.feature

import androidx.lifecycle.SavedStateHandle
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.model.Difficulty
import com.example.dailyyoga.core.model.ExerciseCategory
import com.example.dailyyoga.feature.library.LibraryResults
import com.example.dailyyoga.feature.library.LibraryViewModel
import com.example.dailyyoga.testing.FakeExerciseRepository
import com.example.dailyyoga.testing.MainDispatcherRule
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class LibraryViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @Test fun showsAllExercisesInitially() = runTest {
        val vm = LibraryViewModel(SavedStateHandle(), FakeExerciseRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        val results = vm.uiState.value.results as LibraryResults.Success
        assertEquals(ExerciseCatalog.exercises.size, results.exercises.size)
    }

    @Test fun searchMatchesEnglishAndSanskritNames() = runTest {
        val vm = LibraryViewModel(SavedStateHandle(), FakeExerciseRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }

        vm.onQueryChange("warrior")
        assertEquals(
            listOf("warrior_one", "warrior_two"),
            (vm.uiState.value.results as LibraryResults.Success).exercises.map { it.id },
        )
        vm.onQueryChange("balasana")
        assertEquals(
            listOf("childs_pose"),
            (vm.uiState.value.results as LibraryResults.Success).exercises.map { it.id },
        )
    }

    @Test fun categoryAndDifficultyFiltersCombineAndToggle() = runTest {
        val vm = LibraryViewModel(SavedStateHandle(), FakeExerciseRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }

        vm.onCategorySelected(ExerciseCategory.BALANCE)
        vm.onDifficultySelected(Difficulty.ADVANCED)
        assertEquals(
            listOf("eagle"),
            (vm.uiState.value.results as LibraryResults.Success).exercises.map { it.id },
        )
        vm.onCategorySelected(ExerciseCategory.BALANCE) // tap again to clear
        assertNull(vm.uiState.value.selectedCategory)
    }

    @Test fun noMatchesIsEmptyState() = runTest {
        val vm = LibraryViewModel(SavedStateHandle(), FakeExerciseRepository())
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        vm.onQueryChange("zzz")
        assertEquals(LibraryResults.Empty, vm.uiState.value.results)
        vm.clearFilters()
        assertTrue(vm.uiState.value.results is LibraryResults.Success)
    }

    @Test fun repositoryFailureIsErrorState() = runTest {
        val vm = LibraryViewModel(SavedStateHandle(), FakeExerciseRepository(failWith = RuntimeException("boom")))
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        assertEquals(LibraryResults.Error("boom"), vm.uiState.value.results)
    }
}
