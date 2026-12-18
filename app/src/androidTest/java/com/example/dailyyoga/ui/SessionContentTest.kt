package com.example.dailyyoga.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.feature.session.ActiveSession
import com.example.dailyyoga.feature.session.SessionContent
import com.example.dailyyoga.feature.session.SessionPhase
import com.example.dailyyoga.feature.session.SessionSummary
import com.example.dailyyoga.feature.session.SessionTestTags
import com.example.dailyyoga.feature.session.SessionUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SessionContentTest {
    @get:Rule val composeRule = createComposeRule()

    private val exercises = listOf(ExerciseCatalog.find("tree")!!, ExerciseCatalog.find("corpse")!!)

    private fun setContent(
        state: SessionUiState,
        onTogglePlayPause: () -> Unit = {},
        onNext: () -> Unit = {},
        onFinish: () -> Unit = {},
        onClose: () -> Unit = {},
    ) = composeRule.setContent {
        DailyYogaTheme {
            SessionContent(
                uiState = state, onTogglePlayPause = onTogglePlayPause, onNext = onNext, onPrevious = {},
                onFinish = onFinish, onRetry = {}, onClose = onClose,
            )
        }
    }

    @Test fun overview_beginStartsSession() {
        var toggled = 0
        setContent(SessionUiState.Active(ActiveSession("Daily Flow", exercises)), onTogglePlayPause = { toggled++ })
        composeRule.onNodeWithText("Tree Pose").assertIsDisplayed()
        composeRule.onNodeWithTag(SessionTestTags.PLAY_PAUSE).performClick()
        assertEquals(1, toggled)
    }

    @Test fun activeSession_showsTimerAndNextUp() {
        var skipped = false
        setContent(
            SessionUiState.Active(
                ActiveSession(
                    "Daily Flow", exercises, phase = SessionPhase.HOLD,
                    remainingSeconds = 65, isRunning = true, hasStarted = true,
                ),
            ),
            onNext = { skipped = true },
        )
        composeRule.onNodeWithTag(SessionTestTags.TIMER).assertTextEquals("1:05")
        composeRule.onNodeWithText("Hold the pose").assertIsDisplayed()
        composeRule.onNodeWithText("Next: Corpse Pose").assertIsDisplayed()
        composeRule.onNodeWithTag(SessionTestTags.NEXT).performClick()
        assertTrue(skipped)
    }

    @Test fun closingStartedSession_confirmsBeforeFinishing() {
        var finished = false
        setContent(
            SessionUiState.Active(ActiveSession("Daily Flow", exercises, hasStarted = true)),
            onFinish = { finished = true },
        )
        composeRule.onNodeWithContentDescriptionCompat("Close").performClick()
        composeRule.onNodeWithText("End session?").assertIsDisplayed()
        composeRule.onNodeWithText("End session").performClick()
        assertTrue(finished)
    }

    @Test fun completed_showsSummaryAndDoneCloses() {
        var closed = false
        setContent(
            SessionUiState.Completed(SessionSummary("Daily Flow", 540, 9, 22, saved = true)),
            onClose = { closed = true },
        )
        composeRule.onNodeWithTag(SessionTestTags.SUMMARY).assertIsDisplayed()
        composeRule.onNodeWithText("Session complete").assertIsDisplayed()
        composeRule.onNodeWithText("Done").performClick()
        assertTrue(closed)
    }
}
