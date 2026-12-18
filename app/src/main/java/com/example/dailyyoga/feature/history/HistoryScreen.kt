package com.example.dailyyoga.feature.history

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.model.WorkoutSession
import com.example.dailyyoga.core.ui.EmptyContent
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.core.ui.formatDuration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val fallback = stringResource(R.string.error_generic)
    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it.ifBlank { fallback })
            viewModel.onMessageShown()
        }
    }
    HistoryContent(
        uiState = uiState,
        onBack = onBack,
        onDeleteSession = viewModel::deleteSession,
        onRetry = viewModel::retry,
        snackbarHostState = snackbarHostState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryContent(
    uiState: HistoryUiState,
    onBack: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    var pendingDelete by rememberSaveable { mutableStateOf<Long?>(null) }
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL) }
    val timeFormatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val zone = remember { ZoneId.systemDefault() }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_history)) },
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
                HistoryUiState.Loading -> LoadingContent()
                is HistoryUiState.Error -> ErrorContent(uiState.message, onRetry = onRetry)
                HistoryUiState.Empty -> EmptyContent(
                    icon = Icons.Outlined.History,
                    title = stringResource(R.string.history_empty_title),
                    message = stringResource(R.string.history_empty_message),
                )
                is HistoryUiState.Success -> LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                    uiState.groups.forEach { group ->
                        item(key = "header_${group.date}") {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    group.date.format(dateFormatter),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    stringResource(R.string.minutes_short, group.totalMinutes),
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                        items(group.sessions, key = { it.id }) { session ->
                            SessionRow(
                                session = session,
                                time = session.startedAt.atZone(zone).format(timeFormatter),
                                onDelete = { pendingDelete = session.id },
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { id ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.history_delete_title)) },
            text = { Text(stringResource(R.string.history_delete_message)) },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteSession(id)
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
fun SessionRow(session: WorkoutSession, time: String, onDelete: (() -> Unit)? = null) {
    ListItem(
        headlineContent = { Text(session.title) },
        supportingContent = {
            Text(
                stringResource(
                    R.string.history_session_details,
                    time,
                    formatDuration(session.durationSeconds),
                    pluralStringResource(R.plurals.pose_count, session.exerciseIds.size, session.exerciseIds.size),
                    session.calories,
                ),
            )
        },
        trailingContent = onDelete?.let {
            {
                IconButton(onClick = it) { Icon(Icons.Outlined.Delete, stringResource(R.string.action_delete)) }
            }
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun HistoryPreview() = DailyYogaTheme {
    val session = WorkoutSession(1, "Daily Flow", Instant.now(), 540, listOf("tree", "corpse"), 22)
    HistoryContent(
        uiState = HistoryUiState.Success(listOf(HistoryGroup(LocalDate.now(), 9, listOf(session))), 1),
        onBack = {}, onDeleteSession = {}, onRetry = {},
    )
}
