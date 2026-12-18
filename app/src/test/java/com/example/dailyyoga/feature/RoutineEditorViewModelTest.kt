@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.dailyyoga.feature

import androidx.lifecycle.SavedStateHandle
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.model.Routine
import com.example.dailyyoga.feature.routine.RoutineEditorViewModel
import com.example.dailyyoga.feature.routine.RoutineValidationError
import com.example.dailyyoga.testing.FakeExerciseRepository
import com.example.dailyyoga.testing.FakeRoutineRepository
import com.example.dailyyoga.testing.MainDispatcherRule
import com.example.dailyyoga.testing.TEST_NOW
import com.example.dailyyoga.testing.testClock
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class RoutineEditorViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val repository = FakeRoutineRepository()
    private fun exercise(id: String) = ExerciseCatalog.find(id)!!
    private fun viewModel(args: Map<String, Any?> = emptyMap()) =
        RoutineEditorViewModel(SavedStateHandle(args), repository, FakeExerciseRepository(), testClock)

    @Test fun save_requiresNameAndExercises() = runTest {
        val vm = viewModel()
        vm.save()
        assertEquals(RoutineValidationError.NAME_REQUIRED, vm.uiState.value.validationError)

        vm.onNameChange("Morning")
        vm.save()
        assertEquals(RoutineValidationError.NO_EXERCISES, vm.uiState.value.validationError)

        vm.toggleExercise(exercise("tree"))
        assertEquals(null, vm.uiState.value.validationError)
        assertFalse(vm.uiState.value.isSaved)
        assertTrue(repository.routines.value.isEmpty())
    }

    @Test fun save_persistsTrimmedNameAndOrderedExercises() = runTest {
        val vm = viewModel()
        vm.onNameChange("  Morning  ")
        vm.toggleExercise(exercise("tree"))
        vm.toggleExercise(exercise("cobra"))
        vm.toggleExercise(exercise("corpse"))
        vm.moveUp(2)
        vm.save()

        assertTrue(vm.uiState.value.isSaved)
        val saved = repository.routines.value.single()
        assertEquals("Morning", saved.name)
        assertEquals(listOf("tree", "corpse", "cobra"), saved.exerciseIds)
        assertEquals(TEST_NOW, saved.createdAt)
    }

    @Test fun editing_loadsExistingRoutineAndUpdatesIt() = runTest {
        repository.saveRoutine(Routine(0, "Evening", listOf("childs_pose"), TEST_NOW.minusSeconds(100)))
        val id = repository.routines.value.single().id
        val vm = viewModel(mapOf("routineId" to id))

        assertFalse(vm.uiState.value.isNew)
        assertEquals("Evening", vm.uiState.value.name)
        assertEquals(listOf("childs_pose"), vm.uiState.value.selected.map { it.id })

        vm.toggleExercise(exercise("childs_pose"))
        vm.toggleExercise(exercise("corpse"))
        vm.save()

        val saved = repository.routines.value.single()
        assertEquals(id, saved.id)
        assertEquals(listOf("corpse"), saved.exerciseIds)
        assertEquals(TEST_NOW.minusSeconds(100), saved.createdAt)
    }
}
