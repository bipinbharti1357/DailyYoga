package com.example.dailyyoga.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.ui.StateTestTags
import com.example.dailyyoga.data.local.database.YogaWorkoutSeedData
import com.example.dailyyoga.data.local.entity.YogaCategoryWithCount
import com.example.dailyyoga.data.local.entity.asDomain
import com.example.dailyyoga.presentation.categories.YogaCategoriesContent
import com.example.dailyyoga.presentation.categories.YogaCategoriesTestTags
import com.example.dailyyoga.presentation.categories.YogaCategoriesUiState
import com.example.dailyyoga.presentation.exercises.ExerciseDetailsContent
import com.example.dailyyoga.presentation.exercises.ExerciseDetailsTestTags
import com.example.dailyyoga.presentation.exercises.ExerciseDetailsUiState
import com.example.dailyyoga.presentation.exercises.ExerciseListContent
import com.example.dailyyoga.presentation.exercises.ExerciseListTestTags
import com.example.dailyyoga.presentation.exercises.ExerciseListUiState
import com.example.dailyyoga.presentation.exercises.components.ExerciseCardTestTags
import com.example.dailyyoga.presentation.exercises.components.ExerciseImageTestTags
import com.example.dailyyoga.presentation.exercises.components.VideoTestTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class WorkoutCategoriesContentTest {
    @get:Rule val composeRule = createComposeRule()

    private val exercises = YogaWorkoutSeedData.exercises.map { it.asDomain() }
    private val categories = YogaWorkoutSeedData.categories.map { category ->
        YogaCategoryWithCount(category, exercises.count { it.categoryId == category.id }).asDomain()
    }

    @Test fun categories_showsAllThreeAndExploreOpensCategory() {
        var opened: Long? = null
        composeRule.setContent {
            DailyYogaTheme {
                YogaCategoriesContent(
                    uiState = YogaCategoriesUiState.Success(categories),
                    onBack = {}, onOpenCategory = { opened = it }, onRetry = {},
                )
            }
        }
        categories.forEach { category ->
            composeRule.onNodeWithTag(YogaCategoriesTestTags.GRID)
                .performScrollToNode(hasTestTag(YogaCategoriesTestTags.card(category.id)))
            composeRule.onNodeWithText(category.name).assertIsDisplayed()
        }
        composeRule.onNodeWithTag(YogaCategoriesTestTags.explore(3)).performClick()
        assertEquals(3L, opened)
    }

    @Test fun categories_errorStateOffersRetry() {
        var retried = false
        composeRule.setContent {
            DailyYogaTheme {
                YogaCategoriesContent(
                    uiState = YogaCategoriesUiState.Error(null),
                    onBack = {}, onOpenCategory = {}, onRetry = { retried = true },
                )
            }
        }
        composeRule.onNodeWithTag(StateTestTags.ERROR).assertIsDisplayed()
        composeRule.onNodeWithText("Try again").performClick()
        assertTrue(retried)
    }

    @Test fun exerciseList_viewDetailsOpensExercise() {
        var opened: Long? = null
        val cardio = categories.first { it.id == YogaWorkoutSeedData.CARDIO_CATEGORY_ID }
        composeRule.setContent {
            DailyYogaTheme {
                ExerciseListContent(
                    uiState = ExerciseListUiState.Success(cardio, exercises.filter { it.categoryId == cardio.id }),
                    onBack = {}, onOpenExercise = { opened = it }, onRetry = {},
                )
            }
        }
        composeRule.onNodeWithTag(ExerciseListTestTags.GRID)
            .performScrollToNode(hasTestTag(ExerciseCardTestTags.viewDetails(205)))
        composeRule.onNodeWithText("Star Jump").assertIsDisplayed()
        composeRule.onNodeWithTag(ExerciseCardTestTags.viewDetails(205)).performClick()
        assertEquals(205L, opened)
    }

    @Test fun details_showsInstructionsSafetyAndActions() {
        var video: String? = null
        var started: Long? = null
        val pushUp = exercises.first { it.id == 301L }
        composeRule.setContent {
            DailyYogaTheme {
                ExerciseDetailsContent(
                    uiState = ExerciseDetailsUiState.Success(pushUp),
                    onBack = {}, onWatchVideo = { video = it }, onStartExercise = { started = it }, onRetry = {},
                )
            }
        }
        composeRule.onNodeWithTag(ExerciseImageTestTags.CREDIT).assertIsDisplayed()
        composeRule.onNodeWithTag(ExerciseDetailsTestTags.INSTRUCTIONS).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(pushUp.instructions.first()).assertIsDisplayed()
        composeRule.onNodeWithTag(ExerciseDetailsTestTags.SAFETY).performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag(VideoTestTags.WATCH_VIDEO).performClick()
        assertEquals(pushUp.videoUrl, video)
        composeRule.onNodeWithTag(ExerciseDetailsTestTags.START).performClick()
        assertEquals(301L, started)
    }
}
