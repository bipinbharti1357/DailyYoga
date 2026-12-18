package com.example.dailyyoga.feature.routine

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import com.example.dailyyoga.core.domain.RoutineSummary
import com.example.dailyyoga.core.ui.EmptyContent
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.core.ui.formatDuration

object RoutinesTestTags {
    const val CREATE = "routines_create"
}

@Composable
fun RoutinesScreen(
    onCreateRoutine: () -> Unit,
    onEditRoutine: (Long) -> Unit,
    onStartRoutine: (Long) -> Unit,
    viewModel: RoutinesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val errorText = stringResource(R.string.error_generic)

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it.ifBlank { errorText })
            viewModel.onMessageShown()
        }
    }

    RoutinesContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onCreateRoutine = onCreateRoutine,
        onEditRoutine = onEditRoutine,
        onStartRoutine = onStartRoutine,
        onDeleteRoutine = viewModel::deleteRoutine,
        onRetry = viewModel::retry,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutinesContent(
    uiState: RoutinesUiState,
    onCreateRoutine: () -> Unit,
    onEditRoutine: (Long) -> Unit,
    onStartRoutine: (Long) -> Unit,
    onDeleteRoutine: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    var pendingDelete by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_routines)) }) },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onCreateRoutine,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.routines_create)) },
                modifier = Modifier.testTag(RoutinesTestTags.CREATE),
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (uiState) {
                RoutinesUiState.Loading -> LoadingContent()
                is RoutinesUiState.Error -> ErrorContent(uiState.message, onRetry = onRetry)
                RoutinesUiState.Empty -> EmptyContent(
                    icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                    title = stringResource(R.string.routines_empty_title),
                    message = stringResource(R.string.routines_empty_message),
                )
                is RoutinesUiState.Success -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(uiState.routines, key = { it.id }) { routine ->
                        RoutineCard(
                            routine = routine,
                            onClick = { onEditRoutine(routine.id) },
                            onStart = { onStartRoutine(routine.id) },
                            onDelete = { pendingDelete = routine.id },
                        )
                    }
                }
            }
        }
    }

    pendingDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.routines_delete_title)) },
            text = { Text(stringResource(R.string.routines_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteRoutine(id)
                    pendingDelete = null
                }) { Text(stringResource(R.string.action_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }
}

@Composable
private fun RoutineCard(
    routine: RoutineSummary,
    onClick: () -> Unit,
    onStart: () -> Unit,
    onDelete: () -> Unit,
) {
    OutlinedCard(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        ListItem(
            headlineContent = { Text(routine.name) },
            supportingContent = {
                Text(stringResource(R.string.routine_summary, pluralStringResource(R.plurals.pose_count, routine.exerciseCount, routine.exerciseCount), formatDuration(routine.durationSeconds)))
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Outlined.Delete, stringResource(R.string.action_delete))
                    }
                    FilledTonalIconButton(onClick = onStart, enabled = routine.exerciseCount > 0) {
                        Icon(Icons.Filled.PlayArrow, stringResource(R.string.action_start))
                    }
                }
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun RoutinesPreview() = DailyYogaTheme {
    RoutinesContent(
        uiState = RoutinesUiState.Success(
            listOf(RoutineSummary(1, "Morning Wake-up", 6, 420), RoutineSummary(2, "Evening Wind-down", 4, 300)),
        ),
        onCreateRoutine = {}, onEditRoutine = {}, onStartRoutine = {}, onDeleteRoutine = {}, onRetry = {},
    )
}
