package com.example.dailyyoga.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.model.ExerciseCategory
import com.example.dailyyoga.core.ui.StateTestTags
import com.example.dailyyoga.feature.library.LibraryContent
import com.example.dailyyoga.feature.library.LibraryResults
import com.example.dailyyoga.feature.library.LibraryTestTags
import com.example.dailyyoga.feature.library.LibraryUiState
import com.example.dailyyoga.feature.library.LibraryViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LibraryContentTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun typingFiltersList_andTappingOpensExercise() {
        var opened: String? = null
        composeRule.setContent {
            // Mirror the ViewModel's unidirectional flow with local state.
            var query by remember { mutableStateOf("") }
            val filtered = LibraryViewModel.filter(ExerciseCatalog.exercises, query, null, null)
            DailyYogaTheme {
                LibraryContent(
                    uiState = LibraryUiState(query = query, results = LibraryResults.Success(filtered)),
                    onQueryChange = { query = it },
                    onCategorySelected = {}, onDifficultySelected = {}, onClearFilters = {}, onRetry = {},
                    onOpenExercise = { opened = it }, onOpenCategories = {},
                )
            }
        }
        composeRule.onNodeWithTag(LibraryTestTags.SEARCH).performTextInput("tree")
        composeRule.onNodeWithText("Tree Pose").assertIsDisplayed().performClick()
        assertEquals("tree", opened)
    }

    @Test fun emptyState_clearFiltersInvokesCallback() {
        var cleared = false
        composeRule.setContent {
            DailyYogaTheme {
                LibraryContent(
                    uiState = LibraryUiState(query = "zzz", results = LibraryResults.Empty),
                    onQueryChange = {}, onCategorySelected = {}, onDifficultySelected = {},
                    onClearFilters = { cleared = true }, onRetry = {}, onOpenExercise = {}, onOpenCategories = {},
                )
            }
        }
        composeRule.onNodeWithTag(StateTestTags.EMPTY).assertIsDisplayed()
        composeRule.onNodeWithText("Clear filters").performClick()
        assertTrue(cleared)
    }

    @Test fun categoryChip_reportsSelection() {
        var selected: ExerciseCategory? = null
        composeRule.setContent {
            DailyYogaTheme {
                LibraryContent(
                    uiState = LibraryUiState(results = LibraryResults.Loading),
                    onQueryChange = {}, onCategorySelected = { selected = it }, onDifficultySelected = {},
                    onClearFilters = {}, onRetry = {}, onOpenExercise = {}, onOpenCategories = {},
                )
            }
        }
        composeRule.onNodeWithTag(StateTestTags.LOADING).assertIsDisplayed()
        composeRule.onNodeWithText("Standing").performClick()
        assertEquals(ExerciseCategory.STANDING, selected)
    }
}
