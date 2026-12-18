package com.example.dailyyoga.feature.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.model.Difficulty
import com.example.dailyyoga.core.model.ExerciseCategory
import com.example.dailyyoga.core.ui.EmptyContent
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.ExerciseListItem
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.core.ui.labelRes

object LibraryTestTags {
    const val SEARCH = "library_search"
    const val LIST = "library_list"
    const val WORKOUTS = "library_workouts"
}

@Composable
fun LibraryScreen(
    onOpenExercise: (String) -> Unit,
    onOpenCategories: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LibraryContent(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onCategorySelected = viewModel::onCategorySelected,
        onDifficultySelected = viewModel::onDifficultySelected,
        onClearFilters = viewModel::clearFilters,
        onRetry = viewModel::retry,
        onOpenExercise = onOpenExercise,
        onOpenCategories = onOpenCategories,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryContent(
    uiState: LibraryUiState,
    onQueryChange: (String) -> Unit,
    onCategorySelected: (ExerciseCategory?) -> Unit,
    onDifficultySelected: (Difficulty?) -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onOpenExercise: (String) -> Unit,
    onOpenCategories: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_library)) },
                actions = {
                    IconButton(onClick = onOpenCategories, modifier = Modifier.testTag(LibraryTestTags.WORKOUTS)) {
                        Icon(Icons.Outlined.FitnessCenter, stringResource(R.string.workouts_title))
                    }
                },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag(LibraryTestTags.SEARCH),
                placeholder = { Text(stringResource(R.string.library_search_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.query.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Outlined.Clear, stringResource(R.string.action_clear))
                        }
                    }
                },
                singleLine = true,
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(uiState.categories, key = { it.name }) { category ->
                    FilterChip(
                        selected = category == uiState.selectedCategory,
                        onClick = { onCategorySelected(category) },
                        label = { Text(stringResource(category.labelRes)) },
                    )
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(Difficulty.entries, key = { it.name }) { difficulty ->
                    FilterChip(
                        selected = difficulty == uiState.selectedDifficulty,
                        onClick = { onDifficultySelected(difficulty) },
                        label = { Text(stringResource(difficulty.labelRes)) },
                    )
                }
            }
            Box(Modifier.weight(1f)) {
                when (val results = uiState.results) {
                    LibraryResults.Loading -> LoadingContent()
                    is LibraryResults.Error -> ErrorContent(results.message, onRetry = onRetry)
                    LibraryResults.Empty -> EmptyContent(
                        icon = Icons.Outlined.SearchOff,
                        title = stringResource(R.string.library_empty_title),
                        message = stringResource(R.string.library_empty_message),
                        actionLabel = stringResource(R.string.action_clear_filters),
                        onAction = onClearFilters,
                    )
                    is LibraryResults.Success -> LazyColumn(
                        modifier = Modifier.fillMaxSize().testTag(LibraryTestTags.LIST),
                        contentPadding = PaddingValues(vertical = 8.dp),
                    ) {
                        items(results.exercises, key = { it.id }) { exercise ->
                            ExerciseListItem(
                                exercise = exercise,
                                modifier = Modifier.clickable { onOpenExercise(exercise.id) },
                            )
                            HorizontalDivider(Modifier.padding(horizontal = 16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LibraryPreview() = DailyYogaTheme {
    LibraryContent(
        uiState = LibraryUiState(results = LibraryResults.Success(ExerciseCatalog.exercises)),
        onQueryChange = {}, onCategorySelected = {}, onDifficultySelected = {},
        onClearFilters = {}, onRetry = {}, onOpenExercise = {}, onOpenCategories = {},
    )
}
