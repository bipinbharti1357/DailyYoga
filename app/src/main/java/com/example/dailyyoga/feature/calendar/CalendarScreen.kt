package com.example.dailyyoga.feature.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.feature.history.SessionRow
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

object CalendarTestTags {
    const val PREVIOUS = "calendar_previous"
    const val NEXT = "calendar_next"
    fun day(date: LocalDate) = "calendar_day_$date"
}

@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    CalendarContent(
        uiState = uiState,
        onPreviousMonth = viewModel::previousMonth,
        onNextMonth = viewModel::nextMonth,
        onSelectDate = viewModel::selectDate,
        onRetry = viewModel::retry,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarContent(
    uiState: CalendarUiState,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val monthFormatter = remember { DateTimeFormatter.ofPattern("LLLL yyyy") }
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG) }
    val timeFormatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val zone = remember { ZoneId.systemDefault() }

    Scaffold(
        modifier = modifier,
        topBar = { TopAppBar(title = { Text(stringResource(R.string.nav_calendar)) }) },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                uiState.errorMessage != null -> ErrorContent(uiState.errorMessage, onRetry = onRetry)
                uiState.isLoading -> LoadingContent()
                else -> LazyColumn(Modifier.fillMaxSize()) {
                    item(key = "header") {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconButton(onClick = onPreviousMonth, modifier = Modifier.testTag(CalendarTestTags.PREVIOUS)) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.calendar_previous_month))
                            }
                            Text(
                                uiState.month.format(monthFormatter),
                                style = MaterialTheme.typography.titleLarge,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = onNextMonth,
                                enabled = uiState.canGoNext,
                                modifier = Modifier.testTag(CalendarTestTags.NEXT),
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(R.string.calendar_next_month))
                            }
                        }
                        Text(
                            stringResource(
                                R.string.calendar_month_summary,
                                pluralStringResource(R.plurals.practice_day_count, uiState.practiceDaysInMonth, uiState.practiceDaysInMonth),
                                uiState.minutesInMonth,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    item(key = "grid") {
                        MonthGrid(uiState, onSelectDate, Modifier.padding(16.dp))
                    }
                    item(key = "selected_header") {
                        HorizontalDivider()
                        Text(
                            uiState.selectedDate?.format(dateFormatter).orEmpty(),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    if (uiState.selectedSessions.isEmpty()) {
                        item(key = "selected_empty") {
                            Text(
                                stringResource(R.string.calendar_no_sessions),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    } else {
                        items(uiState.selectedSessions, key = { it.id }) { session ->
                            SessionRow(session, session.startedAt.atZone(zone).format(timeFormatter))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(uiState: CalendarUiState, onSelectDate: (LocalDate) -> Unit, modifier: Modifier = Modifier) {
    val cells: List<CalendarDay?> = remember(uiState.leadingBlanks, uiState.days) {
        val raw = List(uiState.leadingBlanks) { null } + uiState.days
        raw + List((7 - raw.size % 7) % 7) { null }
    }
    Card(modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth()) {
                DayOfWeek.entries.forEach { day ->
                    Text(
                        day.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEach { day ->
                        Box(Modifier.weight(1f).aspectRatio(1f).padding(2.dp), contentAlignment = Alignment.Center) {
                            if (day != null) DayCell(day, onClick = { onSelectDate(day.date) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: CalendarDay, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val background = when {
        day.practiced -> colors.primary
        else -> Color.Transparent
    }
    val content = when {
        day.practiced -> colors.onPrimary
        day.isFuture -> colors.onSurface.copy(alpha = 0.38f)
        else -> colors.onSurface
    }
    val practicedLabel = if (day.practiced) stringResource(R.string.calendar_day_practiced, day.minutes) else ""
    Box(
        Modifier
            .fillMaxSize()
            .clip(CircleShape)
            .background(background)
            .then(
                when {
                    day.isSelected -> Modifier.border(2.dp, colors.tertiary, CircleShape)
                    day.isToday -> Modifier.border(1.dp, colors.primary, CircleShape)
                    else -> Modifier
                },
            )
            .clickable(enabled = !day.isFuture, role = Role.Button, onClick = onClick)
            .semantics {
                selected = day.isSelected
                if (practicedLabel.isNotEmpty()) contentDescription = "${day.date.dayOfMonth}, $practicedLabel"
            }
            .testTag(CalendarTestTags.day(day.date)),
        contentAlignment = Alignment.Center,
    ) {
        Text("${day.date.dayOfMonth}", color = content, style = MaterialTheme.typography.bodyMedium)
    }
}

@Preview(showBackground = true)
@Composable
private fun CalendarPreview() = DailyYogaTheme {
    val month = YearMonth.of(2026, 12)
    CalendarContent(
        uiState = CalendarUiState(
            month = month,
            leadingBlanks = 1,
            days = (1..31).map {
                val date = month.atDay(it)
                CalendarDay(date, if (it % 3 == 0) 15 else 0, it == 18, it == 18, it > 18)
            },
            selectedDate = month.atDay(18),
            isLoading = false,
        ),
        onPreviousMonth = {}, onNextMonth = {}, onSelectDate = {}, onRetry = {},
    )
}
