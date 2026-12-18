@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.dailyyoga.feature

import com.example.dailyyoga.core.model.UserPreferences
import com.example.dailyyoga.feature.dashboard.DashboardNavigation
import com.example.dailyyoga.feature.dashboard.DashboardUiState
import com.example.dailyyoga.feature.dashboard.DashboardViewModel
import com.example.dailyyoga.feature.dashboard.Greeting
import com.example.dailyyoga.testing.FakeExerciseRepository
import com.example.dailyyoga.testing.FakeRoutineRepository
import com.example.dailyyoga.testing.FakeSessionRepository
import com.example.dailyyoga.testing.FakeUserPreferencesRepository
import com.example.dailyyoga.testing.MainDispatcherRule
import com.example.dailyyoga.testing.session
import com.example.dailyyoga.testing.testClock
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class DashboardViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    private fun viewModel(sessions: FakeSessionRepository) = DashboardViewModel(
        FakeExerciseRepository(),
        FakeRoutineRepository(),
        sessions,
        FakeUserPreferencesRepository(UserPreferences(onboardingCompleted = true, dailyGoalMinutes = 20)),
        testClock,
    )

    @Test fun computesTodayStreakAndWeeklyStats() = runTest {
        val sessions = FakeSessionRepository(
            listOf(session(0, 10), session(0, 5), session(1, 15), session(2, 20), session(10, 30)),
        )
        val vm = viewModel(sessions)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }

        val data = (vm.uiState.value as DashboardUiState.Success).data
        assertEquals(Greeting.MORNING, data.greeting)
        assertEquals(15, data.todayMinutes)
        assertEquals(20, data.dailyGoalMinutes)
        assertEquals(0.75f, data.goalProgress)
        assertEquals(3, data.currentStreak)
        assertEquals(4, data.weekSessions)
        assertEquals(50, data.weekMinutes)
    }

    @Test fun updatesWhenNewSessionIsSaved() = runTest {
        val sessions = FakeSessionRepository()
        val vm = viewModel(sessions)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        assertEquals(0, (vm.uiState.value as DashboardUiState.Success).data.todayMinutes)

        sessions.saveSession(session(0, 12))
        assertEquals(12, (vm.uiState.value as DashboardUiState.Success).data.todayMinutes)
    }

    @Test fun startYoga_emitsNavigationUntilHandled() {
        val vm = viewModel(FakeSessionRepository())
        vm.startYoga()
        assertEquals(DashboardNavigation.StartDailyFlow, vm.navigation.value)
        vm.onNavigationHandled()
        assertNull(vm.navigation.value)
    }
}
