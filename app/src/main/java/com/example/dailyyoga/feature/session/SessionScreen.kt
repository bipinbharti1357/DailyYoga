package com.example.dailyyoga.feature.session

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.PlaylistRemove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.ui.EmptyContent
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.ExerciseListItem
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.core.ui.formatClock
import com.example.dailyyoga.core.ui.formatDuration
import com.example.dailyyoga.core.ui.icon

object SessionTestTags {
    const val PLAY_PAUSE = "session_play_pause"
    const val NEXT = "session_next"
    const val TIMER = "session_timer"
    const val SUMMARY = "session_summary"
}

@Composable
fun SessionScreen(
    onClose: () -> Unit,
    viewModel: SessionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    SessionContent(
        uiState = uiState,
        onTogglePlayPause = viewModel::togglePlayPause,
        onNext = viewModel::skipToNext,
        onPrevious = viewModel::skipToPrevious,
        onFinish = viewModel::finish,
        onRetry = viewModel::load,
        onClose = onClose,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionContent(
    uiState: SessionUiState,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onFinish: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showExitDialog by rememberSaveable { mutableStateOf(false) }
    val inProgress = (uiState as? SessionUiState.Active)?.session?.hasStarted == true

    BackHandler(enabled = inProgress) { showExitDialog = true }

    if (uiState is SessionUiState.Active && uiState.session.isRunning) {
        KeepScreenOn()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text((uiState as? SessionUiState.Active)?.session?.title.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = { if (inProgress) showExitDialog = true else onClose() }) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.action_close))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (uiState) {
                SessionUiState.Loading -> LoadingContent()
                is SessionUiState.Error -> ErrorContent(uiState.message, onRetry = onRetry)
                SessionUiState.Empty -> EmptyContent(
                    icon = Icons.Outlined.PlaylistRemove,
                    title = stringResource(R.string.session_empty_title),
                    message = stringResource(R.string.session_empty_message),
                    actionLabel = stringResource(R.string.action_back),
                    onAction = onClose,
                )
                is SessionUiState.Active -> if (uiState.session.hasStarted) {
                    ActiveSessionBody(uiState.session, onTogglePlayPause, onNext, onPrevious)
                } else {
                    SessionOverview(uiState.session, onStart = onTogglePlayPause)
                }
                is SessionUiState.Completed -> SessionSummaryBody(uiState.summary, onDone = onClose)
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text(stringResource(R.string.session_exit_title)) },
            text = { Text(stringResource(R.string.session_exit_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onFinish()
                }) { Text(stringResource(R.string.session_exit_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) { Text(stringResource(R.string.session_keep_going)) }
            },
        )
    }
}

@Composable
private fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}

@Composable
private fun SessionOverview(session: ActiveSession, onStart: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Text(
            stringResource(R.string.session_overview, pluralStringResource(R.plurals.pose_count, session.exercises.size, session.exercises.size), formatDuration(session.totalSeconds)),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(16.dp),
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            session.exercises.forEach { ExerciseListItem(it) }
        }
        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(SessionTestTags.PLAY_PAUSE),
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Text(stringResource(R.string.session_begin), Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun ActiveSessionBody(
    session: ActiveSession,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
) {
    val exercise = session.currentExercise
    val animatedProgress by animateFloatAsState(session.phaseProgress, label = "phaseProgress")

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        LinearProgressIndicator(
            progress = { (session.currentIndex + 1f) / session.exercises.size },
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            stringResource(R.string.session_position, session.currentIndex + 1, session.exercises.size),
            style = MaterialTheme.typography.labelLarge,
        )
        Text(
            stringResource(
                if (session.phase == SessionPhase.GET_READY) R.string.session_get_ready else R.string.session_hold,
            ),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier.size(240.dp),
                strokeWidth = 12.dp,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(exercise.category.icon, null, Modifier.size(56.dp), tint = MaterialTheme.colorScheme.primary)
                Text(
                    formatClock(session.remainingSeconds),
                    style = MaterialTheme.typography.displayMedium,
                    modifier = Modifier.testTag(SessionTestTags.TIMER),
                )
            }
        }
        Text(exercise.name, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(
            exercise.steps.firstOrNull().orEmpty(),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        session.nextExercise?.let {
            Text(
                stringResource(R.string.session_next_up, it.name),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrevious, enabled = !session.isFirst) {
                Icon(Icons.Filled.SkipPrevious, stringResource(R.string.session_previous))
            }
            FilledIconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.size(72.dp).testTag(SessionTestTags.PLAY_PAUSE),
                colors = IconButtonDefaults.filledIconButtonColors(),
            ) {
                Icon(
                    if (session.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    stringResource(if (session.isRunning) R.string.session_pause else R.string.session_resume),
                    Modifier.size(36.dp),
                )
            }
            IconButton(onClick = onNext, modifier = Modifier.testTag(SessionTestTags.NEXT)) {
                Icon(Icons.Filled.SkipNext, stringResource(R.string.session_next))
            }
        }
    }
}

@Composable
private fun SessionSummaryBody(summary: SessionSummary, onDone: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp).testTag(SessionTestTags.SUMMARY),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Icon(Icons.Outlined.EmojiEvents, null, Modifier.size(96.dp), tint = MaterialTheme.colorScheme.tertiary)
        Text(stringResource(R.string.session_complete_title), style = MaterialTheme.typography.headlineMedium)
        Text(summary.title, style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(
                R.string.session_complete_stats,
                formatDuration(summary.durationSeconds),
                pluralStringResource(R.plurals.pose_count, summary.exercisesPracticed, summary.exercisesPracticed),
                summary.calories,
            ),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
        when {
            summary.saveError != null -> Text(
                stringResource(R.string.session_save_failed),
                color = MaterialTheme.colorScheme.error,
            )
            !summary.saved -> Text(
                stringResource(R.string.session_not_saved),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Button(onClick = onDone) { Text(stringResource(R.string.action_done)) }
    }
}

@Preview(showBackground = true)
@Composable
private fun ActiveSessionPreview() = DailyYogaTheme {
    SessionContent(
        uiState = SessionUiState.Active(
            ActiveSession(
                title = "Daily Flow",
                exercises = ExerciseCatalog.exercises.take(3),
                phase = SessionPhase.HOLD,
                remainingSeconds = 32,
                isRunning = true,
                hasStarted = true,
            ),
        ),
        onTogglePlayPause = {}, onNext = {}, onPrevious = {}, onFinish = {}, onRetry = {}, onClose = {},
    )
}
