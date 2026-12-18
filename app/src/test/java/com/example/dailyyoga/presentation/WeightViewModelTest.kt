@file:OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)

package com.example.dailyyoga.presentation

import com.example.dailyyoga.domain.model.WeightEntry
import com.example.dailyyoga.core.model.UserPreferences
import com.example.dailyyoga.domain.model.WeightPeriod
import com.example.dailyyoga.domain.model.WeightUnit
import com.example.dailyyoga.domain.usecase.DeleteWeightUseCase
import com.example.dailyyoga.domain.model.HeightSystem
import com.example.dailyyoga.domain.usecase.HeightInputError
import com.example.dailyyoga.domain.usecase.ObserveHeightUseCase
import com.example.dailyyoga.domain.usecase.ObserveWeightEntriesUseCase
import com.example.dailyyoga.domain.usecase.SetHeightUseCase
import com.example.dailyyoga.domain.usecase.ObserveWeightUnitUseCase
import com.example.dailyyoga.domain.usecase.SetWeightUnitUseCase
import com.example.dailyyoga.domain.usecase.SaveWeightUseCase
import com.example.dailyyoga.domain.usecase.WeightInputError
import com.example.dailyyoga.presentation.weight.WeightMessage
import com.example.dailyyoga.presentation.weight.WeightUiState
import com.example.dailyyoga.presentation.weight.WeightViewModel
import com.example.dailyyoga.testing.FakeUserPreferencesRepository
import com.example.dailyyoga.testing.FakeWeightRepository
import com.example.dailyyoga.testing.MainDispatcherRule
import com.example.dailyyoga.testing.testClock
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class WeightViewModelTest {
    @get:Rule val mainRule = MainDispatcherRule()

    /** testClock is Friday 2026-12-18. */
    private val today = LocalDate.of(2026, 12, 18)

    private fun TestScope.viewModel(
        repository: FakeWeightRepository,
        preferences: FakeUserPreferencesRepository = FakeUserPreferencesRepository(),
    ) = WeightViewModel(
        ObserveWeightEntriesUseCase(repository),
        SaveWeightUseCase(repository),
        DeleteWeightUseCase(repository),
        ObserveWeightUnitUseCase(preferences),
        SetWeightUnitUseCase(preferences),
        ObserveHeightUseCase(preferences),
        SetHeightUseCase(preferences),
        testClock,
    ).also { vm -> backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect() } }

    private fun WeightViewModel.data() = (uiState.value as WeightUiState.Success).data

    @Test fun noEntries_showsEmptyWeekAndBlankForm() = runTest {
        val vm = viewModel(FakeWeightRepository())
        val data = vm.data()
        assertFalse(data.hasEntries)
        assertEquals(WeightPeriod.WEEK, data.summary.period)
        assertEquals(LocalDate.of(2026, 12, 14), data.summary.start)
        assertEquals(0, data.summary.entryCount)
        assertFalse("can't go past the current week", data.canGoForward)
        assertEquals(today, vm.form.value.date)
        assertEquals("", vm.form.value.input)
    }

    @Test fun save_validatesInput() = runTest {
        val repository = FakeWeightRepository()
        val vm = viewModel(repository)
        vm.save()
        assertEquals(WeightInputError.EMPTY, vm.form.value.error)
        vm.onWeightInputChange("500")
        vm.save()
        assertEquals(WeightInputError.OUT_OF_RANGE, vm.form.value.error)
        assertTrue(repository.entries.value.isEmpty())
        vm.onWeightInputChange("72")
        assertNull("typing clears the error", vm.form.value.error)
    }

    @Test fun save_storesTodaysWeightAndUpdatesChartAndStats() = runTest {
        val repository = FakeWeightRepository(listOf(WeightEntry(today.minusDays(2), 73.0)))
        val vm = viewModel(repository)
        vm.onWeightInputChange("72,4")
        vm.save()

        assertEquals(listOf(WeightEntry(today, 72.4), WeightEntry(today.minusDays(2), 73.0)), repository.entries.value)
        assertEquals(WeightMessage.Saved(WeightEntry(today, 72.4)), vm.message.value)
        assertTrue(vm.form.value.isEditing)
        val data = vm.data()
        assertEquals(WeightEntry(today, 72.4), data.latest)
        assertEquals(-0.6, data.summary.change!!, 1e-9)
        assertEquals(-0.6, data.history.first().changeFromPrevious!!, 1e-9)
        assertNull(data.history.last().changeFromPrevious)
    }

    @Test fun savingTheSameDayAgainReplacesIt() = runTest {
        val repository = FakeWeightRepository(listOf(WeightEntry(today, 72.0)))
        val vm = viewModel(repository)
        assertEquals("today's weight is pre-filled", "72.0", vm.form.value.input)
        assertTrue(vm.form.value.isEditing)
        vm.onWeightInputChange("71.8")
        vm.save()
        assertEquals(listOf(WeightEntry(today, 71.8)), repository.entries.value)
    }

    @Test fun pickingAPastDateLoadsItsEntryAndShowsItsPeriod() = runTest {
        val lastMonth = LocalDate.of(2026, 11, 20)
        val vm = viewModel(FakeWeightRepository(listOf(WeightEntry(lastMonth, 74.2))))
        vm.onDateSelected(lastMonth)
        assertEquals(lastMonth, vm.form.value.date)
        assertEquals("74.2", vm.form.value.input)
        assertEquals(LocalDate.of(2026, 11, 16), vm.data().summary.start)
        assertTrue(vm.data().canGoForward)

        vm.onDateSelected(today.plusDays(3))
        assertEquals("future dates are capped at today", today, vm.form.value.date)
    }

    @Test fun periodSwitchAndNavigation() = runTest {
        val vm = viewModel(FakeWeightRepository(listOf(WeightEntry(LocalDate.of(2026, 11, 3), 75.0))))
        vm.selectPeriod(WeightPeriod.MONTH)
        assertEquals(LocalDate.of(2026, 12, 1), vm.data().summary.start)
        assertEquals(31, vm.data().summary.points.size)

        vm.nextPeriod() // already at the current month
        assertEquals(LocalDate.of(2026, 12, 1), vm.data().summary.start)

        vm.previousPeriod()
        assertEquals(LocalDate.of(2026, 11, 1), vm.data().summary.start)
        assertEquals(1, vm.data().summary.entryCount)
        assertTrue(vm.data().canGoForward)
        vm.nextPeriod()
        assertEquals(LocalDate.of(2026, 12, 1), vm.data().summary.start)
    }

    @Test fun deleteAndUndo() = runTest {
        val entry = WeightEntry(today.minusDays(1), 72.0)
        val repository = FakeWeightRepository(listOf(entry))
        val vm = viewModel(repository)
        vm.delete(entry)
        assertTrue(repository.entries.value.isEmpty())
        assertEquals(WeightMessage.Deleted(entry), vm.message.value)
        vm.messageShown()
        assertNull(vm.message.value)
        vm.undoDelete(entry)
        assertEquals(listOf(entry), repository.entries.value)
    }

    @Test fun error_thenRetry() = runTest {
        val repository = FakeWeightRepository(failWith = IllegalStateException("disk full"))
        val vm = viewModel(repository)
        assertEquals(WeightUiState.Error("disk full"), vm.uiState.value)
        repository.failWith = null
        vm.retry()
        assertTrue(vm.uiState.value is WeightUiState.Success)
    }

    @Test fun pounds_inputIsConvertedAndStoredInKg() = runTest {
        val repository = FakeWeightRepository()
        val preferences = FakeUserPreferencesRepository(UserPreferences(weightUnit = WeightUnit.LB))
        val vm = viewModel(repository, preferences)
        assertEquals(WeightUnit.LB, vm.form.value.unit)
        assertEquals(WeightUnit.LB, vm.data().unit)
        vm.onWeightInputChange("160")
        vm.save()
        assertEquals(listOf(WeightEntry(today, 72.57)), repository.entries.value)
        assertEquals("160.0", vm.form.value.input)

        vm.onWeightInputChange("40")
        vm.save()
        assertEquals("below 45 lb", WeightInputError.OUT_OF_RANGE, vm.form.value.error)
    }

    @Test fun switchingUnit_savesPreferenceAndConvertsTypedValue() = runTest {
        val preferences = FakeUserPreferencesRepository()
        val vm = viewModel(FakeWeightRepository(), preferences)
        vm.onWeightInputChange("72.5")
        vm.onUnitSelected(WeightUnit.LB)
        assertEquals(WeightUnit.LB, preferences.current.weightUnit)
        assertEquals(WeightUnit.LB, vm.form.value.unit)
        assertEquals("159.8", vm.form.value.input)
        vm.onUnitSelected(WeightUnit.KG)
        assertEquals("72.5", vm.form.value.input)
    }

    @Test fun existingEntryIsPrefilledInTheChosenUnit() = runTest {
        val preferences = FakeUserPreferencesRepository(UserPreferences(weightUnit = WeightUnit.LB))
        val vm = viewModel(FakeWeightRepository(listOf(WeightEntry(today, 72.57))), preferences)
        assertEquals("160.0", vm.form.value.input)
    }

    @Test fun bmi_needsHeightAndAWeight() = runTest {
        val preferences = FakeUserPreferencesRepository()
        val repository = FakeWeightRepository()
        val vm = viewModel(repository, preferences)
        assertNull(vm.data().bmi)

        preferences.setHeight(175.0)
        assertEquals(175.0, vm.data().heightCm!!, 0.0)
        assertNull("no weight yet", vm.data().bmi)

        repository.save(WeightEntry(today.minusDays(3), 80.0))
        repository.save(WeightEntry(today, 70.0))
        assertEquals("uses the latest weight", 22.9, vm.data().bmi!!.value, 0.0)
    }

    @Test fun heightEditor_metric_validatesAndSaves() = runTest {
        val preferences = FakeUserPreferencesRepository()
        val vm = viewModel(FakeWeightRepository(), preferences)
        vm.editHeight()
        assertEquals(HeightSystem.METRIC, vm.heightEditor.value!!.system)
        vm.onHeightCmChange("30")
        vm.saveHeight()
        assertEquals(HeightInputError.OUT_OF_RANGE, vm.heightEditor.value!!.error)
        vm.onHeightCmChange("172")
        vm.saveHeight()
        assertNull("dialog closes", vm.heightEditor.value)
        assertEquals(172.0, preferences.current.heightCm!!, 0.0)

        vm.editHeight()
        assertEquals("pre-filled with the saved height", "172", vm.heightEditor.value!!.cm)
        vm.dismissHeightEditor()
        assertNull(vm.heightEditor.value)
    }

    @Test fun heightEditor_imperialWhenUsingPounds() = runTest {
        val preferences = FakeUserPreferencesRepository(UserPreferences(weightUnit = WeightUnit.LB, heightCm = 170.2))
        val vm = viewModel(FakeWeightRepository(), preferences)
        vm.editHeight()
        val editor = vm.heightEditor.value!!
        assertEquals(HeightSystem.IMPERIAL, editor.system)
        assertEquals("5", editor.feet)
        assertEquals("7", editor.inches)
        vm.onHeightFeetChange("6")
        vm.onHeightInchesChange("0")
        vm.saveHeight()
        assertEquals(182.9, preferences.current.heightCm!!, 0.0)
    }
}
