package com.example.dailyyoga.presentation.categories

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.ui.EmptyContent
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.domain.model.BundledImage
import com.example.dailyyoga.domain.model.YogaCategory
import com.example.dailyyoga.presentation.exercises.components.ExerciseImage

object YogaCategoriesTestTags {
    const val GRID = "categories_grid"
    fun card(id: Long) = "category_card_$id"
    fun explore(id: Long) = "category_explore_$id"
}

@Composable
fun YogaCategoriesScreen(
    onBack: () -> Unit,
    onOpenCategory: (Long) -> Unit,
    viewModel: YogaCategoriesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    YogaCategoriesContent(
        uiState = uiState,
        onBack = onBack,
        onOpenCategory = onOpenCategory,
        onRetry = viewModel::retry,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YogaCategoriesContent(
    uiState: YogaCategoriesUiState,
    onBack: () -> Unit,
    onOpenCategory: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.workouts_title)) },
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
                YogaCategoriesUiState.Loading -> LoadingContent()
                is YogaCategoriesUiState.Error -> ErrorContent(uiState.message, onRetry = onRetry)
                YogaCategoriesUiState.Empty -> EmptyContent(
                    icon = Icons.Outlined.FitnessCenter,
                    title = stringResource(R.string.workouts_empty_title),
                    message = stringResource(R.string.workouts_empty_message),
                )
                is YogaCategoriesUiState.Success -> LazyVerticalGrid(
                    // One column on phones in portrait; two or more side by side in landscape and on tablets.
                    columns = GridCells.Adaptive(minSize = 300.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.testTag(YogaCategoriesTestTags.GRID),
                ) {
                    items(uiState.categories, key = { it.id }) { category ->
                        CategoryCard(category, onExplore = { onOpenCategory(category.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryCard(category: YogaCategory, onExplore: () -> Unit, modifier: Modifier = Modifier) {
    Card(onClick = onExplore, modifier = modifier.testTag(YogaCategoriesTestTags.card(category.id))) {
        ExerciseImage(
            imageUrl = category.imageUrl,
            contentDescription = category.name,
            aspectRatio = 16f / 9f,
            modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp),
        )
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(category.name, style = MaterialTheme.typography.titleLarge)
            Text(
                pluralStringResource(R.plurals.exercise_count, category.exerciseCount, category.exerciseCount),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                category.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(Modifier.align(Alignment.End)) {
                Button(onClick = onExplore, modifier = Modifier.testTag(YogaCategoriesTestTags.explore(category.id))) {
                    Text(stringResource(R.string.workouts_explore))
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun YogaCategoriesPreview() {
    DailyYogaTheme {
        YogaCategoriesContent(
            uiState = YogaCategoriesUiState.Success(
                listOf(
                    YogaCategory(1, "Yoga with Stick", "Mobility with a stick.", BundledImage.uri("category_yoga_with_stick"), 5),
                    YogaCategory(2, "Cardio / Jumping Jack", "Raise your heart rate.", BundledImage.uri("category_cardio_jumping_jack"), 5),
                ),
            ),
            onBack = {}, onOpenCategory = {}, onRetry = {},
        )
    }
}
