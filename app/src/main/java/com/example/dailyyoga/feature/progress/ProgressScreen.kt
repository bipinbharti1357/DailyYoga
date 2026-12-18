package com.example.dailyyoga.feature.progress

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Whatshot
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.model.ExerciseCategory
import com.example.dailyyoga.core.ui.EmptyContent
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.core.ui.StatCard
import com.example.dailyyoga.core.ui.labelRes
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

object ProgressTestTags {
    const val WEEK_CHART = "progress_week_chart"
    const val WEIGHT = "progress_weight"
}

@Composable
fun ProgressScreen(
    onOpenHistory: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeight: () -> Unit,
    viewModel: ProgressViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ProgressContent(uiState, onOpenHistory, onOpenCalendar, onOpenWeight, onRetry = viewModel::retry)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProgressContent(
    uiState: ProgressUiState,
    onOpenHistory: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenWeight: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_progress)) },
                actions = {
                    IconButton(onClick = onOpenWeight, modifier = Modifier.testTag(ProgressTestTags.WEIGHT)) {
                        Icon(Icons.Outlined.MonitorWeight, stringResource(R.string.weight_open))
                    }
                    IconButton(onClick = onOpenCalendar) {
                        Icon(Icons.Outlined.CalendarMonth, stringResource(R.string.nav_calendar))
                    }
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Outlined.History, stringResource(R.string.nav_history))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (uiState) {
                ProgressUiState.Loading -> LoadingContent()
                is ProgressUiState.Error -> ErrorContent(uiState.message, onRetry = onRetry)
                ProgressUiState.Empty -> EmptyContent(
                    icon = Icons.Outlined.Insights,
                    title = stringResource(R.string.progress_empty_title),
                    message = stringResource(R.string.progress_empty_message),
                )
                is ProgressUiState.Success -> ProgressBody(uiState.data)
            }
        }
    }
}

@Composable
private fun ProgressBody(data: ProgressData) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(Icons.Outlined.LocalFireDepartment, "${data.currentStreak}", stringResource(R.string.stat_day_streak), Modifier.weight(1f))
            StatCard(Icons.Outlined.EmojiEvents, "${data.longestStreak}", stringResource(R.string.stat_best_streak), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(Icons.Outlined.Insights, "${data.totalSessions}", stringResource(R.string.stat_sessions), Modifier.weight(1f))
            StatCard(Icons.Outlined.Timer, "${data.totalMinutes}", stringResource(R.string.stat_minutes), Modifier.weight(1f))
            StatCard(Icons.Outlined.Whatshot, "${data.totalCalories}", stringResource(R.string.stat_calories), Modifier.weight(1f))
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.progress_last_seven_days), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.progress_goal_days, data.goalDaysThisWeek, data.dailyGoalMinutes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                WeeklyBarChart(data.lastSevenDays, data.dailyGoalMinutes)
            }
        }
        if (data.categoryBreakdown.isNotEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.progress_focus_areas), style = MaterialTheme.typography.titleMedium)
                    data.categoryBreakdown.forEach { CategoryRow(it) }
                }
            }
        }
    }
}

@Composable
private fun WeeklyBarChart(days: List<DayMinutes>, goalMinutes: Int) {
    val barColor = MaterialTheme.colorScheme.primary
    val todayColor = MaterialTheme.colorScheme.tertiary
    val goalColor = MaterialTheme.colorScheme.outline
    val maxValue = maxOf(goalMinutes, days.maxOfOrNull { it.minutes } ?: 0, 1)
    val description = stringResource(R.string.progress_chart_description)

    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            days.forEach { day ->
                Text(
                    "${day.minutes}",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.width(32.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(140.dp)
                .testTag(ProgressTestTags.WEEK_CHART)
                .semantics { contentDescription = description },
        ) {
            val slot = size.width / days.size
            val barWidth = slot * 0.5f
            days.forEachIndexed { index, day ->
                val barHeight = size.height * day.minutes / maxValue
                drawRoundRect(
                    color = if (day.isToday) todayColor else barColor,
                    topLeft = Offset(slot * index + (slot - barWidth) / 2, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8.dp.toPx()),
                )
            }
            val goalY = size.height - size.height * goalMinutes / maxValue
            drawLine(
                color = goalColor,
                start = Offset(0f, goalY),
                end = Offset(size.width, goalY),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 12f)),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            days.forEach { day ->
                Text(
                    day.date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.width(32.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun CategoryRow(share: CategoryShare) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(share.category.labelRes), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            Text("${(share.fraction * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
        }
        LinearProgressIndicator(progress = { share.fraction }, modifier = Modifier.fillMaxWidth())
    }
}

@Preview(showBackground = true)
@Composable
private fun ProgressPreview() = DailyYogaTheme {
    val today = LocalDate.of(2026, 12, 18)
    ProgressContent(
        uiState = ProgressUiState.Success(
            ProgressData(
                totalSessions = 24, totalMinutes = 360, totalCalories = 940,
                currentStreak = 5, longestStreak = 12, dailyGoalMinutes = 15, goalDaysThisWeek = 4,
                lastSevenDays = (6 downTo 0).map { DayMinutes(today.minusDays(it.toLong()), listOf(10, 20, 0, 15, 18, 25, 9)[it], it == 0) },
                categoryBreakdown = listOf(
                    CategoryShare(ExerciseCategory.STANDING, 12, 0.5f),
                    CategoryShare(ExerciseCategory.RELAXATION, 6, 0.25f),
                    CategoryShare(ExerciseCategory.BREATHING, 6, 0.25f),
                ),
            ),
        ),
        onOpenHistory = {}, onOpenCalendar = {}, onOpenWeight = {}, onRetry = {},
    )
}
