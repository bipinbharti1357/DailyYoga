package com.example.dailyyoga.presentation.weight

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.domain.model.BmiResult
import com.example.dailyyoga.domain.model.HeightSystem
import com.example.dailyyoga.domain.model.WeightEntry
import com.example.dailyyoga.domain.model.WeightPeriod
import com.example.dailyyoga.domain.model.WeightSummary
import com.example.dailyyoga.domain.model.WeightUnit
import com.example.dailyyoga.domain.usecase.Bmi
import com.example.dailyyoga.domain.usecase.DeleteWeightUseCase
import com.example.dailyyoga.domain.usecase.HeightInputError
import com.example.dailyyoga.domain.usecase.HeightInputException
import com.example.dailyyoga.domain.usecase.Heights
import com.example.dailyyoga.domain.usecase.ObserveHeightUseCase
import com.example.dailyyoga.domain.usecase.ObserveWeightEntriesUseCase
import com.example.dailyyoga.domain.usecase.ObserveWeightUnitUseCase
import com.example.dailyyoga.domain.usecase.SaveWeightUseCase
import com.example.dailyyoga.domain.usecase.SetHeightUseCase
import com.example.dailyyoga.domain.usecase.SetWeightUnitUseCase
import com.example.dailyyoga.domain.usecase.WeightInputError
import com.example.dailyyoga.domain.usecase.WeightInputException
import com.example.dailyyoga.domain.usecase.Weights
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject

/** [changeFromPrevious] is in kg, like [WeightEntry.weightKg]. */
@Immutable
data class WeightHistoryItem(val entry: WeightEntry, val changeFromPrevious: Double?)

@Immutable
data class WeightScreenData(
    val today: LocalDate,
    val unit: WeightUnit,
    val latest: WeightEntry?,
    val summary: WeightSummary,
    val canGoForward: Boolean,
    /** Newest first, with the change from the entry before it. */
    val history: List<WeightHistoryItem>,
    /** Height in cm, or null when it hasn't been entered. */
    val heightCm: Double? = null,
    /** BMI from the latest weight and the height; null when either is missing. */
    val bmi: BmiResult? = null,
) {
    val hasEntries: Boolean get() = latest != null
}

sealed interface WeightUiState {
    data object Loading : WeightUiState
    data class Success(val data: WeightScreenData) : WeightUiState
    data class Error(val message: String?) : WeightUiState
}

/** The "log your weight" form. [isEditing] is true when [date] already has an entry. */
@Immutable
data class WeightFormState(
    val date: LocalDate,
    val unit: WeightUnit = WeightUnit.KG,
    val input: String = "",
    val error: WeightInputError? = null,
    val isEditing: Boolean = false,
)

/** The height dialog. METRIC uses [cm]; IMPERIAL uses [feet] and [inches]. */
@Immutable
data class HeightEditorState(
    val system: HeightSystem,
    val cm: String = "",
    val feet: String = "",
    val inches: String = "",
    val error: HeightInputError? = null,
)

sealed interface WeightMessage {
    data class Saved(val entry: WeightEntry) : WeightMessage
    data class Deleted(val entry: WeightEntry) : WeightMessage
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class WeightViewModel @Inject constructor(
    private val observeEntries: ObserveWeightEntriesUseCase,
    private val saveWeight: SaveWeightUseCase,
    private val deleteWeight: DeleteWeightUseCase,
    observeUnit: ObserveWeightUnitUseCase,
    private val setUnit: SetWeightUnitUseCase,
    private val observeHeight: ObserveHeightUseCase,
    private val setHeight: SetHeightUseCase,
    private val clock: Clock,
) : ViewModel() {

    private val today: LocalDate get() = LocalDate.now(clock)

    private val retryTrigger = MutableStateFlow(0)
    private val period = MutableStateFlow(WeightPeriod.WEEK)

    /** Any date inside the period shown on the chart. */
    private val anchor = MutableStateFlow(today)

    private val entries: Flow<Result<List<WeightEntry>>> = retryTrigger.flatMapLatest {
        observeEntries()
            .map { Result.success(it.sortedByDescending(WeightEntry::date)) }
            .catch { emit(Result.failure(it)) }
    }

    /** The chosen unit; null until the preference has loaded. */
    private val unit = MutableStateFlow<WeightUnit?>(null)

    private val height: Flow<Double?> = observeHeight().catch { emit(null) }

    val uiState: StateFlow<WeightUiState> = combine(
        entries, period, anchor, unit.filterNotNull(), height,
    ) { result, period, anchor, unit, heightCm ->
        result.fold(
            onSuccess = { WeightUiState.Success(buildData(it, period, anchor, unit, heightCm)) },
            onFailure = { WeightUiState.Error(it.message) },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), WeightUiState.Loading)

    private val _form = MutableStateFlow(WeightFormState(date = today))
    val form: StateFlow<WeightFormState> = _form.asStateFlow()

    private val _heightEditor = MutableStateFlow<HeightEditorState?>(null)

    /** Non-null while the height dialog is open. */
    val heightEditor: StateFlow<HeightEditorState?> = _heightEditor.asStateFlow()

    private val _message = MutableStateFlow<WeightMessage?>(null)
    val message: StateFlow<WeightMessage?> = _message.asStateFlow()

    init {
        viewModelScope.launch {
            observeUnit().catch { emit(WeightUnit.KG) }.collect { newUnit ->
                val previous = unit.value
                unit.value = newUnit
                if (previous == null) {
                    // Show today's weight in the form if it has already been logged.
                    loadFormFor(today)
                } else if (previous != newUnit) {
                    // Keep what the user typed, converted to the new unit.
                    _form.update { form ->
                        val kg = Weights.parse(form.input, previous).getOrNull()
                        form.copy(unit = newUnit, input = kg?.let { formatInput(it, newUnit) } ?: form.input, error = null)
                    }
                }
            }
        }
    }

    fun editHeight() {
        val system = HeightSystem.forUnit(unit.value ?: WeightUnit.KG)
        _heightEditor.value = HeightEditorState(system)
        viewModelScope.launch {
            val cm = runCatching { observeHeight().first() }.getOrNull() ?: return@launch
            val (feet, inches) = Heights.toFeetInches(cm)
            _heightEditor.update { editor ->
                if (editor == null || editor.cm.isNotEmpty() || editor.feet.isNotEmpty()) editor
                else editor.copy(cm = formatCm(cm), feet = feet.toString(), inches = inches.toString())
            }
        }
    }

    fun onHeightCmChange(text: String) = _heightEditor.update { it?.copy(cm = text.numeric(5), error = null) }

    fun onHeightFeetChange(text: String) = _heightEditor.update { it?.copy(feet = text.filter(Char::isDigit).take(1), error = null) }

    fun onHeightInchesChange(text: String) = _heightEditor.update { it?.copy(inches = text.numeric(4), error = null) }

    fun saveHeight() {
        val editor = _heightEditor.value ?: return
        val parsed = when (editor.system) {
            HeightSystem.METRIC -> Heights.parseCm(editor.cm)
            HeightSystem.IMPERIAL -> Heights.parseFeetInches(editor.feet, editor.inches)
        }
        parsed.fold(
            onSuccess = { cm ->
                _heightEditor.value = null
                viewModelScope.launch { setHeight(cm) }
            },
            onFailure = { e -> _heightEditor.update { it?.copy(error = (e as HeightInputException).error) } },
        )
    }

    fun dismissHeightEditor() {
        _heightEditor.value = null
    }

    fun onUnitSelected(newUnit: WeightUnit) {
        viewModelScope.launch { setUnit(newUnit) }
    }

    fun onWeightInputChange(text: String) {
        val cleaned = text.filter { it.isDigit() || it == '.' || it == ',' }.take(6)
        _form.update { it.copy(input = cleaned, error = null) }
    }

    fun onDateSelected(date: LocalDate) {
        val day = minOf(date, today)
        anchor.value = day
        loadFormFor(day)
    }

    fun save() {
        val state = _form.value
        Weights.parse(state.input, state.unit).fold(
            onSuccess = { kg ->
                viewModelScope.launch {
                    saveWeight(state.date, kg)
                    _form.update { it.copy(input = formatInput(kg, it.unit), error = null, isEditing = true) }
                    anchor.value = state.date
                    _message.value = WeightMessage.Saved(WeightEntry(state.date, kg))
                }
            },
            onFailure = { e -> _form.update { it.copy(error = (e as WeightInputException).error) } },
        )
    }

    fun delete(entry: WeightEntry) {
        viewModelScope.launch {
            deleteWeight(entry.date)
            if (_form.value.date == entry.date) _form.update { it.copy(input = "", isEditing = false) }
            _message.value = WeightMessage.Deleted(entry)
        }
    }

    fun undoDelete(entry: WeightEntry) {
        viewModelScope.launch {
            saveWeight(entry.date, entry.weightKg)
            if (_form.value.date == entry.date) loadFormFor(entry.date)
        }
    }

    fun messageShown() {
        _message.value = null
    }

    fun selectPeriod(newPeriod: WeightPeriod) {
        period.value = newPeriod
    }

    fun previousPeriod() {
        anchor.update { Weights.shift(period.value, it, -1) }
    }

    fun nextPeriod() {
        val next = Weights.shift(period.value, anchor.value, 1)
        if (!Weights.periodStart(period.value, next).isAfter(today)) anchor.value = minOf(next, today)
    }

    fun retry() {
        retryTrigger.value++
    }

    private fun loadFormFor(date: LocalDate) {
        val unit = unit.value ?: WeightUnit.KG
        _form.value = WeightFormState(date = date, unit = unit)
        viewModelScope.launch {
            val existing = runCatching { observeEntries().first() }.getOrNull()?.firstOrNull { it.date == date }
            _form.update { current ->
                if (current.date != date || existing == null || current.input.isNotEmpty()) current
                else current.copy(input = formatInput(existing.weightKg, current.unit), isEditing = true)
            }
        }
    }

    private fun buildData(
        entries: List<WeightEntry>,
        period: WeightPeriod,
        anchor: LocalDate,
        unit: WeightUnit,
        heightCm: Double?,
    ): WeightScreenData {
        val today = today
        val history = entries.mapIndexed { index, entry ->
            val previous = entries.getOrNull(index + 1)
            WeightHistoryItem(entry, previous?.let { entry.weightKg - it.weightKg })
        }
        val nextStart = Weights.periodStart(period, Weights.shift(period, anchor, 1))
        return WeightScreenData(
            today = today,
            unit = unit,
            latest = entries.firstOrNull(),
            summary = Weights.summarize(entries, period, anchor),
            canGoForward = !nextStart.isAfter(today),
            history = history.take(MAX_HISTORY),
            heightCm = heightCm,
            bmi = entries.firstOrNull()?.let { latest -> heightCm?.let { Bmi.calculate(latest.weightKg, it) } },
        )
    }

    companion object {
        const val MAX_HISTORY = 60

        /** Text for the input field: one decimal in [unit], with a dot so [Weights.parse] reads it back. */
        fun formatInput(kg: Double, unit: WeightUnit): String = String.format(Locale.ROOT, "%.1f", unit.fromKg(kg))

        /** "170" for whole centimetres, otherwise "170.5". */
        fun formatCm(cm: Double): String =
            if (cm % 1.0 == 0.0) cm.toInt().toString() else String.format(Locale.ROOT, "%.1f", cm)

        private fun String.numeric(max: Int) = filter { it.isDigit() || it == '.' || it == ',' }.take(max)
    }
}
