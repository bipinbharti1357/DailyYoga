@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.dailyyoga.presentation.weight

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MonitorWeight
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.core.ui.StatCard
import com.example.dailyyoga.domain.model.WeightEntry
import com.example.dailyyoga.domain.model.WeightPeriod
import com.example.dailyyoga.domain.model.WeightSummary
import com.example.dailyyoga.domain.model.WeightUnit
import com.example.dailyyoga.domain.usecase.Bmi
import com.example.dailyyoga.domain.usecase.WeightInputError
import com.example.dailyyoga.domain.usecase.Weights
import com.example.dailyyoga.presentation.weight.components.BmiCard
import com.example.dailyyoga.presentation.weight.components.HeightDialog
import com.example.dailyyoga.presentation.weight.components.WeightLineChart
import com.example.dailyyoga.presentation.weight.components.formatWeight
import com.example.dailyyoga.presentation.weight.components.formatWeightChange
import com.example.dailyyoga.presentation.weight.components.symbol
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

object WeightTestTags {
    const val LIST = "weight_list"
    const val INPUT = "weight_input"
    const val SAVE = "weight_save"
    const val DATE = "weight_date"
    const val PERIOD_WEEK = "weight_period_week"
    const val PERIOD_MONTH = "weight_period_month"
    const val PERIOD_TITLE = "weight_period_title"
    const val PREVIOUS = "weight_previous"
    const val NEXT = "weight_next"
    const val CHART_EMPTY = "weight_chart_empty"
    fun unit(unit: WeightUnit) = "weight_unit_${unit.name.lowercase()}"
    fun entry(date: LocalDate) = "weight_entry_$date"
    fun delete(date: LocalDate) = "weight_delete_$date"
}

/** All the user actions of the weight screen, so [WeightContent] stays stateless. */
data class WeightActions(
    val onBack: () -> Unit = {},
    val onWeightInputChange: (String) -> Unit = {},
    val onDateSelected: (LocalDate) -> Unit = {},
    val onUnitSelected: (WeightUnit) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: (WeightEntry) -> Unit = {},
    val onUndoDelete: (WeightEntry) -> Unit = {},
    val onMessageShown: () -> Unit = {},
    val onSelectPeriod: (WeightPeriod) -> Unit = {},
    val onPreviousPeriod: () -> Unit = {},
    val onNextPeriod: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onEditHeight: () -> Unit = {},
    val onHeightCmChange: (String) -> Unit = {},
    val onHeightFeetChange: (String) -> Unit = {},
    val onHeightInchesChange: (String) -> Unit = {},
    val onSaveHeight: () -> Unit = {},
    val onDismissHeight: () -> Unit = {},
)

@Composable
fun WeightScreen(
    onBack: () -> Unit,
    viewModel: WeightViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val actions = remember(viewModel, onBack) {
        WeightActions(
            onBack = onBack,
            onWeightInputChange = viewModel::onWeightInputChange,
            onDateSelected = viewModel::onDateSelected,
            onUnitSelected = viewModel::onUnitSelected,
            onSave = viewModel::save,
            onDelete = viewModel::delete,
            onUndoDelete = viewModel::undoDelete,
            onMessageShown = viewModel::messageShown,
            onSelectPeriod = viewModel::selectPeriod,
            onPreviousPeriod = viewModel::previousPeriod,
            onNextPeriod = viewModel::nextPeriod,
            onRetry = viewModel::retry,
            onEditHeight = viewModel::editHeight,
            onHeightCmChange = viewModel::onHeightCmChange,
            onHeightFeetChange = viewModel::onHeightFeetChange,
            onHeightInchesChange = viewModel::onHeightInchesChange,
            onSaveHeight = viewModel::saveHeight,
            onDismissHeight = viewModel::dismissHeightEditor,
        )
    }
    val heightEditor by viewModel.heightEditor.collectAsStateWithLifecycle()
    WeightContent(uiState, form, message, actions, heightEditor = heightEditor)
}

@Composable
fun WeightContent(
    uiState: WeightUiState,
    form: WeightFormState,
    message: WeightMessage?,
    actions: WeightActions,
    modifier: Modifier = Modifier,
    heightEditor: HeightEditorState? = null,
) {
    val locale = LocalConfiguration.current.locales[0]
    heightEditor?.let { editor ->
        HeightDialog(
            state = editor,
            onCmChange = actions.onHeightCmChange,
            onFeetChange = actions.onHeightFeetChange,
            onInchesChange = actions.onHeightInchesChange,
            onSave = actions.onSaveHeight,
            onDismiss = actions.onDismissHeight,
        )
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val today = (uiState as? WeightUiState.Success)?.data?.today ?: form.date
    val savedText = (message as? WeightMessage.Saved)?.let {
        stringResource(R.string.weight_saved, formatWeight(it.entry.weightKg, form.unit, locale), form.unit.symbol(), dayLabel(it.entry.date, today, locale))
    }
    val deletedText = (message as? WeightMessage.Deleted)?.let {
        stringResource(R.string.weight_deleted, dayLabel(it.entry.date, today, locale))
    }
    val undoLabel = stringResource(R.string.weight_undo)
    LaunchedEffect(message) {
        when (message) {
            is WeightMessage.Saved -> snackbarHostState.showSnackbar(savedText!!)
            is WeightMessage.Deleted -> {
                val result = snackbarHostState.showSnackbar(deletedText!!, undoLabel, duration = SnackbarDuration.Long)
                if (result == SnackbarResult.ActionPerformed) actions.onUndoDelete(message.entry)
            }
            null -> return@LaunchedEffect
        }
        actions.onMessageShown()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.weight_title)) },
                navigationIcon = {
                    IconButton(onClick = actions.onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (uiState) {
                WeightUiState.Loading -> LoadingContent()
                is WeightUiState.Error -> ErrorContent(uiState.message, onRetry = actions.onRetry)
                is WeightUiState.Success -> WeightBody(uiState.data, form, actions, locale)
            }
        }
    }
}

@Composable
private fun WeightBody(data: WeightScreenData, form: WeightFormState, actions: WeightActions, locale: Locale) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(WeightTestTags.LIST),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "form") { LogWeightCard(form, data.today, actions, locale) }
        if (data.hasEntries) {
            item(key = "stats") { StatsRow(data, locale) }
        }
        item(key = "chart") { ChartCard(data, actions, locale) }
        item(key = "bmi") { BmiCard(data.bmi, data.heightCm, data.latest, data.unit, onEditHeight = actions.onEditHeight) }
        if (data.history.isNotEmpty()) {
            item(key = "history_header") {
                Text(stringResource(R.string.weight_history), style = MaterialTheme.typography.titleMedium)
            }
            items(data.history, key = { "entry_${it.entry.date}" }) { item ->
                HistoryRow(item, data.unit, data.today, locale, onDelete = { actions.onDelete(item.entry) })
            }
        }
    }
}

@Composable
private fun LogWeightCard(form: WeightFormState, today: LocalDate, actions: WeightActions, locale: Locale) {
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    val dateText = dayLabel(form.date, today, locale)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.weight_log_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                UnitToggle(form.unit, actions.onUnitSelected)
            }
            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.testTag(WeightTestTags.DATE),
            ) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = stringResource(R.string.weight_change_date, dateText))
                Text(dateText, Modifier.padding(start = 8.dp))
            }
            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = form.input,
                    onValueChange = actions.onWeightInputChange,
                    label = { Text(stringResource(R.string.weight_input_label)) },
                    suffix = { Text(form.unit.symbol()) },
                    singleLine = true,
                    isError = form.error != null,
                    supportingText = {
                        when (form.error) {
                            WeightInputError.EMPTY -> Text(stringResource(R.string.weight_error_empty))
                            WeightInputError.INVALID -> Text(stringResource(R.string.weight_error_invalid))
                            WeightInputError.OUT_OF_RANGE -> Text(
                                stringResource(R.string.weight_error_range, form.unit.min, form.unit.max, form.unit.symbol()),
                            )
                            null -> if (form.isEditing) Text(stringResource(R.string.weight_editing_hint))
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { actions.onSave() }),
                    modifier = Modifier.weight(1f).testTag(WeightTestTags.INPUT),
                )
                Button(
                    onClick = actions.onSave,
                    modifier = Modifier.padding(top = 8.dp).testTag(WeightTestTags.SAVE),
                ) {
                    Text(stringResource(if (form.isEditing) R.string.weight_update else R.string.weight_save))
                }
            }
        }
    }
    if (showDatePicker) {
        WeightDatePickerDialog(
            selected = form.date,
            today = today,
            onConfirm = actions.onDateSelected,
            onDismiss = { showDatePicker = false },
        )
    }
}

@Composable
private fun UnitToggle(selected: WeightUnit, onSelect: (WeightUnit) -> Unit) {
    val label = stringResource(R.string.weight_unit_label)
    SingleChoiceSegmentedButtonRow(Modifier.semantics { contentDescription = label }) {
        WeightUnit.entries.forEachIndexed { index, unit ->
            SegmentedButton(
                selected = unit == selected,
                onClick = { onSelect(unit) },
                shape = SegmentedButtonDefaults.itemShape(index, WeightUnit.entries.size),
                icon = {},
                modifier = Modifier.testTag(WeightTestTags.unit(unit)),
            ) {
                Text(unit.symbol())
            }
        }
    }
}

@Composable
private fun StatsRow(data: WeightScreenData, locale: Locale) {
    val summary = data.summary
    val unit = data.unit
    val symbol = unit.symbol()
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        StatCard(
            Icons.Outlined.MonitorWeight,
            data.latest?.let { formatWeight(it.weightKg, unit, locale) } ?: stringResource(R.string.weight_no_change),
            stringResource(R.string.weight_current, symbol),
            Modifier.weight(1f),
        )
        StatCard(
            Icons.Outlined.SwapVert,
            summary.change?.let { formatWeightChange(it, unit, locale) } ?: stringResource(R.string.weight_no_change),
            stringResource(R.string.weight_change, symbol),
            Modifier.weight(1f),
        )
        StatCard(
            Icons.AutoMirrored.Outlined.ShowChart,
            summary.average?.let { formatWeight(it, unit, locale) } ?: stringResource(R.string.weight_no_change),
            stringResource(R.string.weight_average, symbol),
            Modifier.weight(1f),
        )
    }
}

@Composable
private fun ChartCard(data: WeightScreenData, actions: WeightActions, locale: Locale) {
    val summary = data.summary
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                WeightPeriod.entries.forEachIndexed { index, period ->
                    SegmentedButton(
                        selected = summary.period == period,
                        onClick = { actions.onSelectPeriod(period) },
                        shape = SegmentedButtonDefaults.itemShape(index, WeightPeriod.entries.size),
                        modifier = Modifier.testTag(
                            if (period == WeightPeriod.WEEK) WeightTestTags.PERIOD_WEEK else WeightTestTags.PERIOD_MONTH,
                        ),
                    ) {
                        Text(
                            stringResource(
                                if (period == WeightPeriod.WEEK) R.string.weight_period_week else R.string.weight_period_month,
                            ),
                        )
                    }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = actions.onPreviousPeriod, modifier = Modifier.testTag(WeightTestTags.PREVIOUS)) {
                    Icon(Icons.Outlined.ChevronLeft, stringResource(R.string.weight_previous_period))
                }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        periodTitle(summary, locale),
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.testTag(WeightTestTags.PERIOD_TITLE),
                    )
                    Text(
                        pluralStringResource(R.plurals.weight_entry_count, summary.entryCount, summary.entryCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = actions.onNextPeriod,
                    enabled = data.canGoForward,
                    modifier = Modifier.testTag(WeightTestTags.NEXT),
                ) {
                    Icon(Icons.Outlined.ChevronRight, stringResource(R.string.weight_next_period))
                }
            }
            if (summary.entryCount == 0) {
                Text(
                    stringResource(if (data.hasEntries) R.string.weight_chart_empty else R.string.weight_no_entries),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp).testTag(WeightTestTags.CHART_EMPTY),
                )
            } else {
                WeightLineChart(summary, data.unit, data.today)
                Text(
                    stringResource(
                        R.string.weight_range,
                        formatWeight(summary.lowest!!, data.unit, locale),
                        formatWeight(summary.highest!!, data.unit, locale),
                        data.unit.symbol(),
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HistoryRow(item: WeightHistoryItem, unit: WeightUnit, today: LocalDate, locale: Locale, onDelete: () -> Unit) {
    val dateText = dayLabel(item.entry.date, today, locale)
    Column {
        ListItem(
            headlineContent = { Text(stringResource(R.string.weight_value, formatWeight(item.entry.weightKg, unit, locale), unit.symbol())) },
            supportingContent = { Text(dateText) },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    item.changeFromPrevious?.let {
                        Text(
                            formatWeightChange(it, unit, locale),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag(WeightTestTags.delete(item.entry.date))) {
                        Icon(Icons.Outlined.Delete, stringResource(R.string.weight_delete, dateText))
                    }
                }
            },
            modifier = Modifier.testTag(WeightTestTags.entry(item.entry.date)),
        )
        HorizontalDivider()
    }
}

@Composable
private fun WeightDatePickerDialog(
    selected: LocalDate,
    today: LocalDate,
    onConfirm: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val todayMillis = today.toEpochDay() * MILLIS_PER_DAY
    val selectable = remember(today) {
        object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = utcTimeMillis <= todayMillis
            override fun isSelectableYear(year: Int) = year <= today.year
        }
    }
    val state = rememberDatePickerState(
        initialSelectedDateMillis = selected.toEpochDay() * MILLIS_PER_DAY,
        yearRange = (today.year - 10)..today.year,
        selectableDates = selectable,
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onConfirm(LocalDate.ofEpochDay(it / MILLIS_PER_DAY)) }
                onDismiss()
            }) { Text(stringResource(R.string.action_done)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    ) {
        DatePicker(state)
    }
}

private const val MILLIS_PER_DAY = 86_400_000L

@Composable
private fun dayLabel(date: LocalDate, today: LocalDate, locale: Locale): String =
    if (date == today) stringResource(R.string.weight_date_today)
    else DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(date)

private fun periodTitle(summary: WeightSummary, locale: Locale): String = when (summary.period) {
    WeightPeriod.WEEK -> {
        val short = DateTimeFormatter.ofPattern("d MMM", locale)
        val long = DateTimeFormatter.ofPattern("d MMM yyyy", locale)
        "${short.format(summary.start)} – ${long.format(summary.end)}"
    }
    WeightPeriod.MONTH -> DateTimeFormatter.ofPattern("LLLL yyyy", locale).format(summary.start)
}

@Preview(showBackground = true, heightDp = 1100)
@Composable
private fun WeightPreview() = DailyYogaTheme {
    val today = LocalDate.of(2026, 12, 18)
    val entries = listOf(72.8, 72.6, 72.9, 72.4, 72.2, 72.3, 72.0)
        .mapIndexed { i, kg -> WeightEntry(today.minusDays((6 - i).toLong() * 2), kg) }
        .sortedByDescending { it.date }
    val summary = Weights.summarize(entries, WeightPeriod.MONTH, today)
    WeightContent(
        uiState = WeightUiState.Success(
            WeightScreenData(
                today = today,
                unit = WeightUnit.KG,
                latest = entries.first(),
                summary = summary,
                canGoForward = false,
                history = entries.mapIndexed { i, e ->
                    WeightHistoryItem(e, entries.getOrNull(i + 1)?.let { e.weightKg - it.weightKg })
                },
                heightCm = 172.0,
                bmi = Bmi.calculate(entries.first().weightKg, 172.0),
            ),
        ),
        form = WeightFormState(date = today, input = "72.0", isEditing = true),
        message = null,
        actions = WeightActions(),
    )
}
