package com.example.dailyyoga.presentation.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.model.Difficulty
import com.example.dailyyoga.core.ui.EmptyContent
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.domain.model.BundledImage
import com.example.dailyyoga.domain.model.YogaCategory
import com.example.dailyyoga.domain.model.YogaExercise
import com.example.dailyyoga.presentation.exercises.components.ExerciseCard

object ExerciseListTestTags {
    const val GRID = "exercise_grid"
}

@Composable
fun ExerciseListScreen(
    onBack: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    viewModel: ExerciseListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExerciseListContent(
        uiState = uiState,
        onBack = onBack,
        onOpenExercise = onOpenExercise,
        onRetry = viewModel::retry,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseListContent(
    uiState: ExerciseListUiState,
    onBack: () -> Unit,
    onOpenExercise: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val title = when (uiState) {
        is ExerciseListUiState.Success -> uiState.category.name
        is ExerciseListUiState.Empty -> uiState.category.name
        else -> ""
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (uiState) {
                ExerciseListUiState.Loading -> LoadingContent()
                is ExerciseListUiState.Error -> ErrorContent(uiState.message, onRetry = onRetry)
                ExerciseListUiState.NotFound -> EmptyContent(
                    icon = Icons.Outlined.SearchOff,
                    title = stringResource(R.string.workouts_category_not_found_title),
                    message = stringResource(R.string.workouts_category_not_found_message),
                    actionLabel = stringResource(R.string.action_back),
                    onAction = onBack,
                )
                is ExerciseListUiState.Empty -> EmptyContent(
                    icon = Icons.Outlined.FitnessCenter,
                    title = stringResource(R.string.workouts_category_empty_title),
                    message = stringResource(R.string.workouts_category_empty_message),
                )
                is ExerciseListUiState.Success -> ExerciseGrid(uiState.category, uiState.exercises, onOpenExercise)
            }
        }
    }
}

@Composable
private fun ExerciseGrid(
    category: YogaCategory,
    exercises: List<YogaExercise>,
    onOpenExercise: (Long) -> Unit,
) {
    LazyVerticalGrid(
        // Two columns on a phone in portrait, more in landscape or on larger screens.
        columns = GridCells.Adaptive(minSize = 168.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.testTag(ExerciseListTestTags.GRID),
    ) {
        item(key = "description", span = { GridItemSpan(maxLineSpan) }) {
            Text(
                category.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        items(exercises, key = { it.id }) { exercise ->
            ExerciseCard(exercise, onViewDetails = { onOpenExercise(exercise.id) })
        }
    }
}

@Preview(showBackground = true, widthDp = 400)
@Composable
private fun ExerciseListPreview() {
    val category = YogaCategory(2, "Cardio / Jumping Jack", "Raise your heart rate.", BundledImage.uri("category_cardio_jumping_jack"), 2)
    fun exercise(id: Long, name: String, image: String) = YogaExercise(
        id = id, categoryId = 2, name = name, description = "", imageUrl = BundledImage.uri(image),
        videoUrl = "https://www.youtube.com/watch?v=uLVt6u15L98", difficulty = Difficulty.BEGINNER,
        durationSeconds = 45, recommendedRepetitions = 30, benefits = emptyList(), instructions = emptyList(),
        safetyTips = emptyList(), approxCaloriesPerMinute = 8.0,
    )
    DailyYogaTheme {
        ExerciseListContent(
            uiState = ExerciseListUiState.Success(
                category,
                listOf(exercise(201, "Jumping Jack", "photo_jumping_jack"), exercise(202, "Cross Jack", "workout_cross_jack")),
            ),
            onBack = {}, onOpenExercise = {}, onRetry = {},
        )
    }
}
