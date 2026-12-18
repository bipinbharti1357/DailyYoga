package com.example.dailyyoga.feature.reminder

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.model.ReminderSettings
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.LoadingContent
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

object ReminderTestTags {
    const val SWITCH = "reminder_switch"
    const val TIME = "reminder_time"
}

@Composable
fun ReminderScreen(
    onBack: () -> Unit,
    viewModel: ReminderViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val permissionDeniedText = stringResource(R.string.reminder_permission_denied)
    val errorText = stringResource(R.string.error_generic)
    var showPermissionDenied by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.setEnabled(true) else showPermissionDenied = true
    }

    LaunchedEffect(showPermissionDenied) {
        if (showPermissionDenied) {
            snackbarHostState.showSnackbar(permissionDeniedText)
            showPermissionDenied = false
        }
    }
    val saveError = (uiState as? ReminderUiState.Success)?.saveError
    LaunchedEffect(saveError) {
        if (saveError != null) {
            snackbarHostState.showSnackbar(saveError.ifBlank { errorText })
            viewModel.onErrorShown()
        }
    }

    ReminderContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBack = onBack,
        onEnabledChange = { enabled ->
            val needsPermission = enabled &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            if (needsPermission) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                viewModel.setEnabled(enabled)
            }
        },
        onTimeChange = viewModel::setTime,
        onToggleDay = viewModel::toggleDay,
        onGoalChange = viewModel::setDailyGoal,
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderContent(
    uiState: ReminderUiState,
    onBack: () -> Unit,
    onEnabledChange: (Boolean) -> Unit,
    onTimeChange: (hour: Int, minute: Int) -> Unit,
    onToggleDay: (DayOfWeek) -> Unit,
    onGoalChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    var showTimePicker by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_reminders)) },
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
                ReminderUiState.Loading -> LoadingContent()
                is ReminderUiState.Error -> ErrorContent(uiState.message)
                is ReminderUiState.Success -> {
                    val reminder = uiState.data.reminder
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Card(Modifier.fillMaxWidth()) {
                            ListItem(
                                headlineContent = { Text(stringResource(R.string.reminder_enable)) },
                                supportingContent = { Text(stringResource(R.string.reminder_enable_description)) },
                                trailingContent = {
                                    Switch(
                                        checked = reminder.enabled,
                                        onCheckedChange = onEnabledChange,
                                        modifier = Modifier.testTag(ReminderTestTags.SWITCH),
                                    )
                                },
                            )
                            ListItem(
                                modifier = Modifier
                                    .clickable(enabled = reminder.enabled) { showTimePicker = true }
                                    .testTag(ReminderTestTags.TIME),
                                leadingContent = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
                                headlineContent = { Text(stringResource(R.string.reminder_time)) },
                                trailingContent = {
                                    Text(
                                        formatTime(reminder.hour, reminder.minute),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (reminder.enabled) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                        },
                                    )
                                },
                            )
                        }
                        Text(stringResource(R.string.reminder_days), style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DayOfWeek.entries.forEach { day ->
                                FilterChip(
                                    selected = day in reminder.days,
                                    enabled = reminder.enabled,
                                    onClick = { onToggleDay(day) },
                                    label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                                )
                            }
                        }
                        if (reminder.enabled && reminder.days.isEmpty()) {
                            Text(
                                stringResource(R.string.reminder_no_days),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Text(stringResource(R.string.reminder_daily_goal), style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            uiState.data.goalOptions.forEach { minutes ->
                                FilterChip(
                                    selected = minutes == uiState.data.dailyGoalMinutes,
                                    onClick = { onGoalChange(minutes) },
                                    label = { Text(stringResource(R.string.minutes_short, minutes)) },
                                )
                            }
                        }
                    }
                    if (showTimePicker) {
                        TimePickerDialog(
                            initialHour = reminder.hour,
                            initialMinute = reminder.minute,
                            onDismiss = { showTimePicker = false },
                            onConfirm = { h, m ->
                                showTimePicker = false
                                onTimeChange(h, m)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun formatTime(hour: Int, minute: Int): String {
    val formatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    return LocalTime.of(hour, minute).format(formatter)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int) -> Unit,
) {
    val context = LocalContext.current
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = DateFormat.is24HourFormat(context),
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reminder_time)) },
        text = { TimePicker(state = state) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour, state.minute) }) { Text(stringResource(R.string.action_ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Preview(showBackground = true)
@Composable
private fun ReminderPreview() = DailyYogaTheme {
    ReminderContent(
        uiState = ReminderUiState.Success(ReminderSettingsData(ReminderSettings(enabled = true), 15)),
        onBack = {}, onEnabledChange = {}, onTimeChange = { _, _ -> }, onToggleDay = {}, onGoalChange = {},
    )
}
