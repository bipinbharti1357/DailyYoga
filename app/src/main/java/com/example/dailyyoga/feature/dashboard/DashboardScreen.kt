package com.example.dailyyoga.feature.dashboard

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.domain.RoutineSummary
import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.ui.CategoryIcon
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.core.ui.StatCard
import com.example.dailyyoga.core.ui.formatDuration

object DashboardTestTags {
    const val START_YOGA = "dashboard_start_yoga"
    const val GOAL_PROGRESS = "dashboard_goal_progress"
    const val EXPLORE_WORKOUTS = "dashboard_explore_workouts"
    const val OPEN_WEIGHT = "dashboard_open_weight"
    const val LIST = "dashboard_list"
}

@Composable
fun DashboardScreen(
    onStartDailyFlow: () -> Unit,
    onStartRoutine: (Long) -> Unit,
    onOpenExercise: (String) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenWeight: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navigation by viewModel.navigation.collectAsStateWithLifecycle()
    val currentOnStartDailyFlow by rememberUpdatedState(onStartDailyFlow)

    LaunchedEffect(navigation) {
        when (navigation) {
            DashboardNavigation.StartDailyFlow -> currentOnStartDailyFlow()
            null -> return@LaunchedEffect
        }
        viewModel.onNavigationHandled()
    }

    DashboardContent(
        uiState = uiState,
        onStartYoga = viewModel::startYoga,
        onRetry = viewModel::retry,
        onStartRoutine = onStartRoutine,
        onOpenExercise = onOpenExercise,
        onOpenRoutines = onOpenRoutines,
        onOpenHistory = onOpenHistory,
        onOpenCalendar = onOpenCalendar,
        onOpenReminders = onOpenReminders,
        onOpenCategories = onOpenCategories,
        onOpenWeight = onOpenWeight,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(
    uiState: DashboardUiState,
    onStartYoga: () -> Unit,
    onRetry: () -> Unit,
    onStartRoutine: (Long) -> Unit,
    onOpenExercise: (String) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenWeight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Outlined.History, stringResource(R.string.nav_history))
                    }
                    IconButton(onClick = onOpenReminders) {
                        Icon(Icons.Outlined.NotificationsActive, stringResource(R.string.nav_reminders))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (uiState) {
                DashboardUiState.Loading -> LoadingContent()
                is DashboardUiState.Error -> ErrorContent(uiState.message, onRetry = onRetry)
                is DashboardUiState.Success -> DashboardBody(
                    data = uiState.data,
                    onStartYoga = onStartYoga,
                    onStartRoutine = onStartRoutine,
                    onOpenExercise = onOpenExercise,
                    onOpenRoutines = onOpenRoutines,
                    onOpenCalendar = onOpenCalendar,
                    onOpenCategories = onOpenCategories,
                    onOpenWeight = onOpenWeight,
                )
            }
        }
    }
}

@Composable
private fun DashboardBody(
    data: DashboardData,
    onStartYoga: () -> Unit,
    onStartRoutine: (Long) -> Unit,
    onOpenExercise: (String) -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenWeight: () -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.testTag(DashboardTestTags.LIST),
    ) {
        item(key = "greeting") {
            Text(
                stringResource(
                    when (data.greeting) {
                        Greeting.MORNING -> R.string.greeting_morning
                        Greeting.AFTERNOON -> R.string.greeting_afternoon
                        Greeting.EVENING -> R.string.greeting_evening
                    },
                ),
                style = MaterialTheme.typography.headlineSmall,
            )
        }
        item(key = "goal") { GoalCard(data, onStartYoga) }
        item(key = "stats") {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(
                    Icons.Outlined.LocalFireDepartment,
                    data.currentStreak.toString(),
                    stringResource(R.string.stat_day_streak),
                    Modifier.weight(1f),
                )
                StatCard(
                    Icons.Outlined.Timer,
                    data.weekMinutes.toString(),
                    stringResource(R.string.stat_minutes_this_week),
                    Modifier.weight(1f).clickable(onClick = onOpenCalendar),
                )
                StatCard(
                    Icons.Outlined.CalendarMonth,
                    data.weekSessions.toString(),
                    stringResource(R.string.stat_sessions_this_week),
                    Modifier.weight(1f).clickable(onClick = onOpenCalendar),
                )
            }
        }
        item(key = "workouts") { WorkoutCategoriesCard(onOpenCategories) }
        item(key = "weight") { WeightTrackerCard(onOpenWeight) }
        item(key = "routines_header") {
            SectionHeader(stringResource(R.string.dashboard_your_routines), onOpenRoutines)
        }
        if (data.routines.isEmpty()) {
            item(key = "routines_empty") {
                OutlinedCard(Modifier.fillMaxWidth().clickable(onClick = onOpenRoutines)) {
                    Text(
                        stringResource(R.string.dashboard_no_routines),
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(data.routines, key = { "routine_${it.id}" }) { routine ->
                RoutineRow(routine, onStart = { onStartRoutine(routine.id) })
            }
        }
        item(key = "featured_header") {
            Text(stringResource(R.string.dashboard_featured), style = MaterialTheme.typography.titleMedium)
        }
        item(key = "featured") {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(data.featuredExercises, key = { it.id }) { exercise ->
                    FeaturedExerciseCard(exercise, onClick = { onOpenExercise(exercise.id) })
                }
            }
        }
    }
}

@Composable
private fun WorkoutCategoriesCard(onExplore: () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth().clickable(onClick = onExplore)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.FitnessCenter,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Column(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.workouts_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.workouts_dashboard_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(onClick = onExplore, modifier = Modifier.testTag(DashboardTestTags.EXPLORE_WORKOUTS)) {
                Text(stringResource(R.string.workouts_explore))
            }
        }
    }
}

@Composable
private fun WeightTrackerCard(onOpen: () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth().clickable(onClick = onOpen)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Outlined.MonitorWeight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Column(Modifier.weight(1f).padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.weight_dashboard_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.weight_dashboard_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(onClick = onOpen, modifier = Modifier.testTag(DashboardTestTags.OPEN_WEIGHT)) {
                Text(stringResource(R.string.weight_dashboard_action))
            }
        }
    }
}

@Composable
private fun GoalCard(data: DashboardData, onStartYoga: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(R.string.dashboard_daily_flow), style = MaterialTheme.typography.titleLarge)
                Text(
                    stringResource(
                        R.string.dashboard_daily_flow_summary,
                        pluralStringResource(R.plurals.pose_count, data.dailyFlowExerciseCount, data.dailyFlowExerciseCount),
                        formatDuration(data.dailyFlowDurationSeconds),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Button(onClick = onStartYoga, modifier = Modifier.testTag(DashboardTestTags.START_YOGA)) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Text(stringResource(R.string.dashboard_start_yoga), Modifier.padding(start = 8.dp))
                }
            }
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    progress = { data.goalProgress },
                    modifier = Modifier.size(96.dp).testTag(DashboardTestTags.GOAL_PROGRESS),
                    strokeWidth = 8.dp,
                    trackColor = MaterialTheme.colorScheme.surface,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${data.todayMinutes}/${data.dailyGoalMinutes}", style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.unit_min), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, onSeeAll: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onSeeAll) {
            Text(stringResource(R.string.action_see_all))
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, Modifier.padding(start = 4.dp).size(18.dp))
        }
    }
}

@Composable
private fun RoutineRow(routine: RoutineSummary, onStart: () -> Unit) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        ListItem(
            headlineContent = { Text(routine.name) },
            supportingContent = {
                Text(
                    stringResource(
                        R.string.routine_summary,
                        pluralStringResource(R.plurals.pose_count, routine.exerciseCount, routine.exerciseCount),
                        formatDuration(routine.durationSeconds),
                    ),
                )
            },
            trailingContent = {
                IconButton(onClick = onStart, enabled = routine.exerciseCount > 0) {
                    Icon(Icons.Filled.PlayArrow, stringResource(R.string.action_start))
                }
            },
        )
    }
}

@Composable
private fun FeaturedExerciseCard(exercise: Exercise, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.width(160.dp)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CategoryIcon(exercise.category)
            Text(exercise.name, style = MaterialTheme.typography.titleSmall, maxLines = 2)
            Text(
                formatDuration(exercise.durationSeconds),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DashboardPreview() = DailyYogaTheme {
    DashboardContent(
        uiState = DashboardUiState.Success(
            DashboardData(
                greeting = Greeting.MORNING,
                todayMinutes = 9,
                dailyGoalMinutes = 15,
                currentStreak = 4,
                weekSessions = 5,
                weekMinutes = 62,
                dailyFlowExerciseCount = 9,
                dailyFlowDurationSeconds = 540,
                routines = listOf(RoutineSummary(1, "Morning Stretch", 5, 300)),
                featuredExercises = ExerciseCatalog.exercises.take(4),
                lastSession = null,
            ),
        ),
        onStartYoga = {}, onRetry = {}, onStartRoutine = {}, onOpenExercise = {},
        onOpenRoutines = {}, onOpenHistory = {}, onOpenCalendar = {}, onOpenReminders = {}, onOpenCategories = {}, onOpenWeight = {},
    )
}
