package com.example.dailyyoga.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.domain.RoutineSummary
import com.example.dailyyoga.core.ui.StateTestTags
import com.example.dailyyoga.feature.dashboard.DashboardContent
import com.example.dailyyoga.feature.dashboard.DashboardData
import com.example.dailyyoga.feature.dashboard.DashboardTestTags
import com.example.dailyyoga.feature.dashboard.DashboardUiState
import com.example.dailyyoga.feature.dashboard.Greeting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DashboardContentTest {
    @get:Rule val composeRule = createComposeRule()

    private val data = DashboardData(
        greeting = Greeting.EVENING,
        todayMinutes = 9,
        dailyGoalMinutes = 15,
        currentStreak = 4,
        weekSessions = 5,
        weekMinutes = 62,
        dailyFlowExerciseCount = 9,
        dailyFlowDurationSeconds = 540,
        routines = listOf(RoutineSummary(3, "Morning Stretch", 5, 300)),
        featuredExercises = ExerciseCatalog.exercises.take(2),
        lastSession = null,
    )

    private fun setContent(
        state: DashboardUiState,
        onStartYoga: () -> Unit = {},
        onRetry: () -> Unit = {},
        onStartRoutine: (Long) -> Unit = {},
        onOpenCategories: () -> Unit = {},
        onOpenWeight: () -> Unit = {},
    ) = composeRule.setContent {
        DailyYogaTheme {
            DashboardContent(
                uiState = state, onStartYoga = onStartYoga, onRetry = onRetry, onStartRoutine = onStartRoutine,
                onOpenExercise = {}, onOpenRoutines = {}, onOpenHistory = {}, onOpenCalendar = {}, onOpenReminders = {}, onOpenCategories = onOpenCategories,
                onOpenWeight = onOpenWeight,
            )
        }
    }

    @Test fun loadingState_showsProgress() {
        setContent(DashboardUiState.Loading)
        composeRule.onNodeWithTag(StateTestTags.LOADING).assertIsDisplayed()
    }

    @Test fun errorState_retryInvokesCallback() {
        var retried = false
        setContent(DashboardUiState.Error("offline"), onRetry = { retried = true })
        composeRule.onNodeWithTag(StateTestTags.ERROR).assertIsDisplayed()
        composeRule.onNodeWithText("offline").assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        assertTrue(retried)
    }

    @Test fun successState_showsStatsAndStartsYoga() {
        var started = false
        setContent(DashboardUiState.Success(data), onStartYoga = { started = true })
        composeRule.onNodeWithText("Good evening").assertIsDisplayed()
        composeRule.onNodeWithText("9/15").assertIsDisplayed()
        composeRule.onNodeWithTag(DashboardTestTags.LIST).performScrollToNode(hasText("Morning Stretch"))
        composeRule.onNodeWithText("Morning Stretch").assertIsDisplayed()
        composeRule.onNodeWithTag(DashboardTestTags.START_YOGA).performClick()
        assertTrue(started)
    }

    @Test fun routineStartButton_passesRoutineId() {
        var startedId = -1L
        setContent(DashboardUiState.Success(data), onStartRoutine = { startedId = it })
        composeRule.onNodeWithTag(DashboardTestTags.LIST).performScrollToNode(hasText("Morning Stretch"))
        composeRule.onNodeWithText("Morning Stretch").assertIsDisplayed()
        composeRule.onNodeWithContentDescriptionCompat("Start").performClick()
        assertEquals(3L, startedId)
    }

    @Test fun exploreWorkouts_opensCategories() {
        var opened = false
        setContent(DashboardUiState.Success(data), onOpenCategories = { opened = true })
        composeRule.onNodeWithTag(DashboardTestTags.LIST)
            .performScrollToNode(hasTestTag(DashboardTestTags.EXPLORE_WORKOUTS))
        composeRule.onNodeWithTag(DashboardTestTags.EXPLORE_WORKOUTS).performClick()
        assertTrue(opened)
    }

    @Test fun weightTracker_opensWeightScreen() {
        var opened = false
        setContent(DashboardUiState.Success(data), onOpenWeight = { opened = true })
        composeRule.onNodeWithTag(DashboardTestTags.LIST)
            .performScrollToNode(hasTestTag(DashboardTestTags.OPEN_WEIGHT))
        composeRule.onNodeWithTag(DashboardTestTags.OPEN_WEIGHT).performClick()
        assertTrue(opened)
    }
}
