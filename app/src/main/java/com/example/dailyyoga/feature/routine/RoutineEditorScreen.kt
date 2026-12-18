package com.example.dailyyoga.feature.routine

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.ui.ExerciseListItem
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.core.ui.formatDuration

object RoutineEditorTestTags {
    const val NAME = "routine_editor_name"
    const val SAVE = "routine_editor_save"
}

@Composable
fun RoutineEditorScreen(
    onBack: () -> Unit,
    viewModel: RoutineEditorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnBack by rememberUpdatedState(onBack)
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) currentOnBack()
    }
    RoutineEditorContent(
        uiState = uiState,
        onBack = onBack,
        onNameChange = viewModel::onNameChange,
        onToggleExercise = viewModel::toggleExercise,
        onMoveUp = viewModel::moveUp,
        onMoveDown = viewModel::moveDown,
        onSave = viewModel::save,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorContent(
    uiState: RoutineEditorUiState,
    onBack: () -> Unit,
    onNameChange: (String) -> Unit,
    onToggleExercise: (Exercise) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (uiState.isNew) R.string.routine_editor_new else R.string.routine_editor_edit))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
                actions = {
                    TextButton(
                        onClick = onSave,
                        enabled = !uiState.isSaving && !uiState.isLoading,
                        modifier = Modifier.testTag(RoutineEditorTestTags.SAVE),
                    ) { Text(stringResource(R.string.action_save)) }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (uiState.isLoading) {
                LoadingContent()
            } else {
                EditorBody(uiState, onNameChange, onToggleExercise, onMoveUp, onMoveDown)
            }
        }
    }
}

@Composable
private fun EditorBody(
    uiState: RoutineEditorUiState,
    onNameChange: (String) -> Unit,
    onToggleExercise: (Exercise) -> Unit,
    onMoveUp: (Int) -> Unit,
    onMoveDown: (Int) -> Unit,
) {
    val selectedIds = uiState.selectedIds
    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "name") {
            OutlinedTextField(
                value = uiState.name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.routine_editor_name)) },
                isError = uiState.validationError == RoutineValidationError.NAME_REQUIRED,
                supportingText = if (uiState.validationError == RoutineValidationError.NAME_REQUIRED) {
                    { Text(stringResource(R.string.routine_editor_name_required)) }
                } else {
                    null
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(RoutineEditorTestTags.NAME),
            )
        }
        uiState.errorMessage?.let { message ->
            item(key = "error") {
                Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
        item(key = "selected_header") {
            SectionTitle(
                stringResource(
                    R.string.routine_editor_selected,
                    uiState.selected.size,
                    formatDuration(uiState.totalSeconds),
                ),
            )
        }
        if (uiState.selected.isEmpty()) {
            item(key = "selected_empty") {
                Text(
                    stringResource(R.string.routine_editor_no_exercises),
                    color = if (uiState.validationError == RoutineValidationError.NO_EXERCISES) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        itemsIndexed(uiState.selected, key = { _, e -> "selected_${e.id}" }) { index, exercise ->
            ListItem(
                headlineContent = { Text("${index + 1}. ${exercise.name}") },
                supportingContent = { Text(formatDuration(exercise.durationSeconds)) },
                trailingContent = {
                    Row {
                        IconButton(onClick = { onMoveUp(index) }, enabled = index > 0) {
                            Icon(Icons.Outlined.KeyboardArrowUp, stringResource(R.string.action_move_up))
                        }
                        IconButton(onClick = { onMoveDown(index) }, enabled = index < uiState.selected.lastIndex) {
                            Icon(Icons.Outlined.KeyboardArrowDown, stringResource(R.string.action_move_down))
                        }
                        IconButton(onClick = { onToggleExercise(exercise) }) {
                            Icon(Icons.Outlined.RemoveCircleOutline, stringResource(R.string.action_remove))
                        }
                    }
                },
            )
        }
        item(key = "available_header") {
            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            SectionTitle(stringResource(R.string.routine_editor_add_exercises))
        }
        items(uiState.available, key = { "available_${it.id}" }) { exercise ->
            val checked = exercise.id in selectedIds
            ExerciseListItem(
                exercise = exercise,
                modifier = Modifier.clickable { onToggleExercise(exercise) },
                trailing = { Checkbox(checked = checked, onCheckedChange = { onToggleExercise(exercise) }) },
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

@Preview(showBackground = true)
@Composable
private fun RoutineEditorPreview() = DailyYogaTheme {
    RoutineEditorContent(
        uiState = RoutineEditorUiState(
            isLoading = false,
            name = "Morning Wake-up",
            selected = ExerciseCatalog.exercises.take(2),
            available = ExerciseCatalog.exercises,
        ),
        onBack = {}, onNameChange = {}, onToggleExercise = {}, onMoveUp = {}, onMoveDown = {}, onSave = {},
    )
}
