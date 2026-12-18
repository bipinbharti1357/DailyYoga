package com.example.dailyyoga.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.ui.StateTestTags
import com.example.dailyyoga.feature.history.HistoryContent
import com.example.dailyyoga.feature.history.HistoryUiState
import com.example.dailyyoga.feature.progress.ProgressContent
import com.example.dailyyoga.feature.progress.ProgressUiState
import com.example.dailyyoga.feature.routine.RoutineEditorContent
import com.example.dailyyoga.feature.routine.RoutineEditorTestTags
import com.example.dailyyoga.feature.routine.RoutineEditorUiState
import com.example.dailyyoga.feature.routine.RoutineValidationError
import com.example.dailyyoga.feature.routine.RoutinesContent
import com.example.dailyyoga.feature.routine.RoutinesTestTags
import com.example.dailyyoga.feature.routine.RoutinesUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoutineAndStatesContentTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun routineEditor_forwardsInputAndShowsValidation() {
        var name = ""
        var saved = false
        composeRule.setContent {
            DailyYogaTheme {
                RoutineEditorContent(
                    uiState = RoutineEditorUiState(
                        isLoading = false,
                        available = ExerciseCatalog.exercises.take(3),
                        validationError = RoutineValidationError.NAME_REQUIRED,
                    ),
                    onBack = {}, onNameChange = { name = it }, onToggleExercise = {},
                    onMoveUp = {}, onMoveDown = {}, onSave = { saved = true },
                )
            }
        }
        composeRule.onNodeWithText("Please enter a name").assertIsDisplayed()
        composeRule.onNodeWithTag(RoutineEditorTestTags.NAME).performTextInput("Calm")
        composeRule.onNodeWithTag(RoutineEditorTestTags.SAVE).performClick()
        assertEquals("Calm", name)
        assertTrue(saved)
    }

    @Test fun routines_emptyStateWithCreateAction() {
        var created = false
        composeRule.setContent {
            DailyYogaTheme {
                RoutinesContent(
                    uiState = RoutinesUiState.Empty,
                    onCreateRoutine = { created = true }, onEditRoutine = {}, onStartRoutine = {},
                    onDeleteRoutine = {}, onRetry = {},
                )
            }
        }
        composeRule.onNodeWithText("No routines yet").assertIsDisplayed()
        composeRule.onNodeWithTag(RoutinesTestTags.CREATE).performClick()
        assertTrue(created)
    }

    @Test fun progress_emptyState() {
        composeRule.setContent {
            DailyYogaTheme { ProgressContent(ProgressUiState.Empty, onOpenHistory = {}, onOpenCalendar = {}, onOpenWeight = {}, onRetry = {}) }
        }
        composeRule.onNodeWithTag(StateTestTags.EMPTY).assertIsDisplayed()
        composeRule.onNodeWithText("No progress yet").assertIsDisplayed()
    }

    @Test fun history_errorState() {
        composeRule.setContent {
            DailyYogaTheme {
                HistoryContent(HistoryUiState.Error(null), onBack = {}, onDeleteSession = {}, onRetry = {})
            }
        }
        composeRule.onNodeWithTag(StateTestTags.ERROR).assertIsDisplayed()
    }
}
