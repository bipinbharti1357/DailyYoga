@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.dailyyoga.feature

import androidx.lifecycle.SavedStateHandle
import com.example.dailyyoga.feature.onboarding.OnboardingViewModel
import com.example.dailyyoga.feature.reminder.ReminderUiState
import com.example.dailyyoga.feature.reminder.ReminderViewModel
import com.example.dailyyoga.feature.splash.SplashUiState
import com.example.dailyyoga.feature.splash.SplashViewModel
import com.example.dailyyoga.feature.splash.StartDestination
import com.example.dailyyoga.testing.FakeReminderScheduler
import com.example.dailyyoga.testing.FakeUserPreferencesRepository
import com.example.dailyyoga.testing.MainDispatcherRule
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.DayOfWeek

class OnboardingAndReminderViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    @Test fun splash_routesToOnboardingThenDashboardAfterCompletion() = runTest {
        val prefs = FakeUserPreferencesRepository()
        val splash = SplashViewModel(prefs)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { splash.uiState.collect() }
        assertEquals(SplashUiState.Loading, splash.uiState.value)
        advanceTimeBy(SplashViewModel.MIN_SPLASH_MS + 1)
        assertEquals(SplashUiState.Ready(StartDestination.ONBOARDING), splash.uiState.value)

        val onboarding = OnboardingViewModel(SavedStateHandle(), prefs)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { onboarding.uiState.collect() }
        onboarding.selectGoal(30)
        onboarding.completeOnboarding()
        assertTrue(onboarding.uiState.value.isCompleted)
        assertEquals(30, prefs.current.dailyGoalMinutes)
        assertEquals(SplashUiState.Ready(StartDestination.DASHBOARD), splash.uiState.value)
    }

    @Test fun reminder_changesArePersistedAndScheduled() = runTest {
        val prefs = FakeUserPreferencesRepository()
        val scheduler = FakeReminderScheduler()
        val vm = ReminderViewModel(prefs, scheduler)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() }
        assertTrue(vm.uiState.value is ReminderUiState.Success)

        vm.setEnabled(true)
        vm.setTime(18, 45)
        vm.toggleDay(DayOfWeek.SUNDAY)

        val reminder = prefs.current.reminder
        assertTrue(reminder.enabled)
        assertEquals(18, reminder.hour)
        assertEquals(45, reminder.minute)
        assertTrue(DayOfWeek.SUNDAY !in reminder.days)
        assertEquals(reminder, scheduler.applied.last())
        assertEquals(3, scheduler.applied.size)
    }
}
