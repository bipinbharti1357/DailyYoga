package com.example.dailyyoga.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.domain.model.HeightSystem
import com.example.dailyyoga.domain.model.WeightEntry
import com.example.dailyyoga.domain.usecase.Bmi
import com.example.dailyyoga.presentation.weight.HeightEditorState
import com.example.dailyyoga.presentation.weight.components.BmiTestTags
import com.example.dailyyoga.domain.model.WeightPeriod
import com.example.dailyyoga.domain.model.WeightUnit
import com.example.dailyyoga.domain.usecase.WeightInputError
import com.example.dailyyoga.domain.usecase.Weights
import com.example.dailyyoga.presentation.weight.WeightActions
import com.example.dailyyoga.presentation.weight.WeightContent
import com.example.dailyyoga.presentation.weight.WeightFormState
import com.example.dailyyoga.presentation.weight.WeightHistoryItem
import com.example.dailyyoga.presentation.weight.WeightScreenData
import com.example.dailyyoga.presentation.weight.WeightTestTags
import com.example.dailyyoga.presentation.weight.WeightUiState
import com.example.dailyyoga.presentation.weight.components.WeightChartTestTags
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class WeightContentTest {
    @get:Rule val composeRule = createComposeRule()

    private val today = LocalDate.of(2026, 12, 18)
    private val entries = listOf(WeightEntry(today, 72.4), WeightEntry(today.minusDays(2), 73.0))

    private fun data(
        entries: List<WeightEntry>,
        period: WeightPeriod = WeightPeriod.WEEK,
        unit: WeightUnit = WeightUnit.KG,
    ) = WeightScreenData(
        today = today,
        unit = unit,
        latest = entries.firstOrNull(),
        summary = Weights.summarize(entries, period, today),
        canGoForward = false,
        history = entries.mapIndexed { i, e ->
            WeightHistoryItem(e, entries.getOrNull(i + 1)?.let { e.weightKg - it.weightKg })
        },
    )

    private fun setContent(
        state: WeightUiState,
        form: WeightFormState = WeightFormState(date = today),
        actions: WeightActions = WeightActions(),
        heightEditor: HeightEditorState? = null,
    ) = composeRule.setContent {
        DailyYogaTheme { WeightContent(state, form, message = null, actions = actions, heightEditor = heightEditor) }
    }

    @Test fun noEntries_showsFormAndChartHint() {
        setContent(WeightUiState.Success(data(emptyList())))
        composeRule.onNodeWithTag(WeightTestTags.INPUT).assertIsDisplayed()
        composeRule.onNodeWithTag(WeightTestTags.CHART_EMPTY).assertIsDisplayed()
        composeRule.onNodeWithTag(WeightTestTags.NEXT).assertIsNotEnabled()
    }

    @Test fun typingAndSaving_callsActions() {
        var typed = ""
        var saved = false
        setContent(
            WeightUiState.Success(data(emptyList())),
            actions = WeightActions(onWeightInputChange = { typed = it }, onSave = { saved = true }),
        )
        composeRule.onNodeWithTag(WeightTestTags.INPUT).performTextInput("72.5")
        composeRule.onNodeWithTag(WeightTestTags.SAVE).performClick()
        assertEquals("72.5", typed)
        assertEquals(true, saved)
    }

    @Test fun inputError_isShown() {
        setContent(WeightUiState.Success(data(emptyList())), form = WeightFormState(today, input = "500", error = WeightInputError.OUT_OF_RANGE))
        composeRule.onNodeWithText("Enter a weight between 20 and 300 kg.").assertIsDisplayed()
    }

    @Test fun withEntries_showsChartStatsAndHistory_andSwitchesPeriod() {
        var period: WeightPeriod? = null
        setContent(WeightUiState.Success(data(entries)), actions = WeightActions(onSelectPeriod = { period = it }))
        composeRule.onNodeWithTag(WeightTestTags.LIST).performScrollToNode(hasTestTag(WeightChartTestTags.CHART))
        composeRule.onNodeWithTag(WeightChartTestTags.CHART).assertIsDisplayed()
        composeRule.onNodeWithTag(WeightTestTags.PERIOD_TITLE).assertTextContains("14 Dec", substring = true)
        composeRule.onNodeWithTag(WeightTestTags.PERIOD_MONTH).performClick()
        assertEquals(WeightPeriod.MONTH, period)
        composeRule.onNodeWithTag(WeightTestTags.LIST).performScrollToNode(hasTestTag(WeightTestTags.entry(today)))
        composeRule.onNodeWithTag(WeightTestTags.entry(today)).assertIsDisplayed()
    }

    @Test fun deleteEntry_callsAction() {
        var deleted: WeightEntry? = null
        setContent(WeightUiState.Success(data(entries)), actions = WeightActions(onDelete = { deleted = it }))
        composeRule.onNodeWithTag(WeightTestTags.LIST).performScrollToNode(hasTestTag(WeightTestTags.delete(today)))
        composeRule.onNodeWithTag(WeightTestTags.delete(today)).performClick()
        assertEquals(entries.first(), deleted)
    }

    @Test fun pounds_showValuesAndLimitsInPounds_andToggleCallsAction() {
        var selected: WeightUnit? = null
        setContent(
            WeightUiState.Success(data(entries, unit = WeightUnit.LB)),
            form = WeightFormState(today, unit = WeightUnit.LB, input = "40", error = WeightInputError.OUT_OF_RANGE),
            actions = WeightActions(onUnitSelected = { selected = it }),
        )
        composeRule.onNodeWithText("Enter a weight between 45 and 661 lb.").assertIsDisplayed()
        composeRule.onNodeWithText("Current (lb)").assertIsDisplayed()
        composeRule.onNodeWithText("159.6").assertIsDisplayed() // 72.4 kg
        composeRule.onNodeWithTag(WeightTestTags.unit(WeightUnit.KG)).performClick()
        assertEquals(WeightUnit.KG, selected)
    }

    @Test fun bmi_withoutHeight_asksForIt() {
        var editing = false
        setContent(WeightUiState.Success(data(entries)), actions = WeightActions(onEditHeight = { editing = true }))
        composeRule.onNodeWithTag(WeightTestTags.LIST).performScrollToNode(hasTestTag(BmiTestTags.CARD))
        composeRule.onNodeWithText("Add your height to calculate your BMI from your latest weight.").assertIsDisplayed()
        composeRule.onNodeWithTag(BmiTestTags.EDIT_HEIGHT).performClick()
        assertEquals(true, editing)
    }

    @Test fun bmi_withHeight_showsValueCategoryAndHealthyRange() {
        val withBmi = data(entries).copy(heightCm = 175.0, bmi = Bmi.calculate(72.4, 175.0))
        setContent(WeightUiState.Success(withBmi))
        composeRule.onNodeWithTag(WeightTestTags.LIST).performScrollToNode(hasTestTag(BmiTestTags.SCALE))
        composeRule.onNodeWithTag(BmiTestTags.VALUE).assertTextContains("23.6")
        composeRule.onNodeWithTag(BmiTestTags.CATEGORY).assertTextContains("Healthy weight")
        composeRule.onNodeWithText("Healthy weight for your height", substring = true).assertIsDisplayed()
    }

    @Test fun heightDialog_imperial_showsFeetAndInches() {
        setContent(
            WeightUiState.Success(data(entries, unit = WeightUnit.LB)),
            heightEditor = HeightEditorState(HeightSystem.IMPERIAL, feet = "5", inches = "7"),
        )
        composeRule.onNodeWithTag(BmiTestTags.HEIGHT_FEET).assertIsDisplayed()
        composeRule.onNodeWithTag(BmiTestTags.HEIGHT_INCHES).assertIsDisplayed()
    }
}
