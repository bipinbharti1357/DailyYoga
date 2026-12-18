@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.dailyyoga.feature

import androidx.lifecycle.SavedStateHandle
import com.example.dailyyoga.core.model.ExerciseCategory
import com.example.dailyyoga.core.model.Routine
import com.example.dailyyoga.feature.session.SessionPhase
import com.example.dailyyoga.feature.session.SessionUiState
import com.example.dailyyoga.feature.session.SessionViewModel
import com.example.dailyyoga.testing.FakeExerciseRepository
import com.example.dailyyoga.testing.FakeRoutineRepository
import com.example.dailyyoga.testing.FakeSessionRepository
import com.example.dailyyoga.testing.FakeYogaWorkoutRepository
import com.example.dailyyoga.domain.usecase.GetYogaExerciseUseCase
import com.example.dailyyoga.testing.MainDispatcherRule
import com.example.dailyyoga.testing.TEST_NOW
import com.example.dailyyoga.testing.testClock
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class SessionViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private val sessions = FakeSessionRepository()
    private val routines = FakeRoutineRepository(
        listOf(Routine(7, "Evening", listOf("childs_pose", "corpse"), TEST_NOW)),
    )

    private fun viewModel(args: Map<String, Any?>) = SessionViewModel(
        SavedStateHandle(args), FakeExerciseRepository(), routines, sessions,
        GetYogaExerciseUseCase(FakeYogaWorkoutRepository()), testClock,
    )

    private fun SessionViewModel.active() = (uiState.value as SessionUiState.Active).session

    @Test fun dailyFlow_loadsDefaultExercisesWithoutStarting() {
        val vm = viewModel(emptyMap())
        val session = vm.active()
        assertEquals(SessionViewModel.DAILY_FLOW_TITLE, session.title)
        assertEquals(9, session.exercises.size)
        assertFalse(session.hasStarted)
    }

    @Test fun workoutExercise_loadsSingleExerciseFromCategories() {
        val vm = viewModel(mapOf("workoutExerciseId" to 201L))
        val session = vm.active()
        assertEquals("Jumping Jack", session.title)
        assertEquals(listOf("workout:201"), session.exercises.map { it.id })
        assertEquals(ExerciseCategory.WORKOUT, session.currentExercise.category)
        assertEquals(45, session.currentExercise.durationSeconds)
    }

    @Test fun unknownWorkoutExercise_isEmpty() {
        val vm = viewModel(mapOf("workoutExerciseId" to 999L))
        assertEquals(SessionUiState.Empty, vm.uiState.value)
    }

    @Test fun routine_loadsRoutineExercisesInOrder() {
        val vm = viewModel(mapOf("routineId" to 7L))
        assertEquals(listOf("childs_pose", "corpse"), vm.active().exercises.map { it.id })
        assertEquals("Evening", vm.active().title)
    }

    @Test fun missingRoutine_isEmpty() {
        val vm = viewModel(mapOf("routineId" to 99L))
        assertEquals(SessionUiState.Empty, vm.uiState.value)
    }

    @Test fun timer_runsGetReadyThenHoldThenCompletesAndSaves() = runTest {
        val vm = viewModel(mapOf("exerciseId" to "mountain")) // 45 s, 2.5 kcal/min
        vm.togglePlayPause()

        advanceTimeBy(SessionViewModel.GET_READY_SECONDS * 1_000L + 1)
        assertEquals(SessionPhase.HOLD, vm.active().phase)
        assertEquals(45, vm.active().remainingSeconds)

        advanceTimeBy(10_000)
        assertEquals(35, vm.active().remainingSeconds)
        assertEquals(10, vm.active().elapsedSeconds)

        advanceTimeBy(35_000)
        val completed = vm.uiState.value as SessionUiState.Completed
        assertEquals(45, completed.summary.durationSeconds)
        assertEquals(1, completed.summary.exercisesPracticed)
        assertEquals(2, completed.summary.calories)
        assertTrue(completed.summary.saved)

        val saved = sessions.sessions.value.single()
        assertEquals(45, saved.durationSeconds)
        assertEquals(listOf("mountain"), saved.exerciseIds)
    }

    @Test fun pause_stopsTheTimer() = runTest {
        val vm = viewModel(mapOf("exerciseId" to "mountain"))
        vm.togglePlayPause()
        advanceTimeBy(2_001)
        vm.togglePlayPause()
        val remaining = vm.active().remainingSeconds
        advanceTimeBy(10_000)
        assertEquals(remaining, vm.active().remainingSeconds)
        assertFalse(vm.active().isRunning)
    }

    @Test fun skipNext_movesToNextExerciseAndPreviousGoesBack() {
        val vm = viewModel(mapOf("routineId" to 7L))
        vm.skipToNext()
        assertEquals(1, vm.active().currentIndex)
        assertEquals(SessionPhase.GET_READY, vm.active().phase)
        vm.skipToPrevious()
        assertEquals(0, vm.active().currentIndex)
    }

    @Test fun finishWithoutPractice_doesNotSave() {
        val vm = viewModel(mapOf("routineId" to 7L))
        vm.finish()
        val completed = vm.uiState.value as SessionUiState.Completed
        assertFalse(completed.summary.saved)
        assertTrue(sessions.sessions.value.isEmpty())
    }

    @Test fun saveFailure_isReported() = runTest {
        sessions.failOnSave = IllegalStateException("disk full")
        val vm = viewModel(mapOf("exerciseId" to "mountain"))
        vm.togglePlayPause()
        advanceTimeBy(10_001)
        vm.finish()
        val summary = (vm.uiState.value as SessionUiState.Completed).summary
        assertFalse(summary.saved)
        assertEquals("disk full", summary.saveError)
    }
}
