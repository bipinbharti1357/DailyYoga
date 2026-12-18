package com.example.dailyyoga.presentation.weight.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.dailyyoga.R
import com.example.dailyyoga.domain.model.BmiCategory
import com.example.dailyyoga.domain.model.BmiResult
import com.example.dailyyoga.domain.model.HeightSystem
import com.example.dailyyoga.domain.model.WeightEntry
import com.example.dailyyoga.domain.model.WeightUnit
import com.example.dailyyoga.domain.usecase.HeightInputError
import com.example.dailyyoga.domain.usecase.Heights
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

object BmiTestTags {
    const val CARD = "bmi_card"
    const val VALUE = "bmi_value"
    const val CATEGORY = "bmi_category"
    const val SCALE = "bmi_scale"
    const val EDIT_HEIGHT = "bmi_edit_height"
    const val HEIGHT_CM = "bmi_height_cm"
    const val HEIGHT_FEET = "bmi_height_feet"
    const val HEIGHT_INCHES = "bmi_height_inches"
    const val HEIGHT_SAVE = "bmi_height_save"
}

/** The range drawn on the scale; values outside it are pinned to the ends. */
private const val SCALE_MIN = 15.0
private const val SCALE_MAX = 40.0

/** Fixed category colours so the scale reads the same in light and dark themes. */
private fun BmiCategory.color(): Color = when (this) {
    BmiCategory.UNDERWEIGHT -> Color(0xFF64B5F6)
    BmiCategory.NORMAL -> Color(0xFF66BB6A)
    BmiCategory.OVERWEIGHT -> Color(0xFFFFB74D)
    BmiCategory.OBESE -> Color(0xFFE57373)
}

@Composable
private fun BmiCategory.label(): String = stringResource(
    when (this) {
        BmiCategory.UNDERWEIGHT -> R.string.bmi_category_underweight
        BmiCategory.NORMAL -> R.string.bmi_category_normal
        BmiCategory.OVERWEIGHT -> R.string.bmi_category_overweight
        BmiCategory.OBESE -> R.string.bmi_category_obese
    },
)

@Composable
fun formatHeight(cm: Double, system: HeightSystem, locale: Locale): String = when (system) {
    HeightSystem.METRIC -> stringResource(R.string.bmi_height_cm, String.format(locale, "%.0f", cm))
    HeightSystem.IMPERIAL -> Heights.toFeetInches(cm).let { (ft, inches) -> stringResource(R.string.bmi_height_feet_inches, ft, inches) }
}

/**
 * BMI from the latest weight. Without a height it asks for one; without a weight it says so.
 */
@Composable
fun BmiCard(
    bmi: BmiResult?,
    heightCm: Double?,
    latest: WeightEntry?,
    unit: WeightUnit,
    onEditHeight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val system = HeightSystem.forUnit(unit)
    Card(modifier.fillMaxWidth().testTag(BmiTestTags.CARD)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.bmi_title), style = MaterialTheme.typography.titleMedium)
            when {
                heightCm == null -> {
                    Text(stringResource(R.string.bmi_add_height_message), style = MaterialTheme.typography.bodyMedium)
                    FilledTonalButton(onClick = onEditHeight, modifier = Modifier.testTag(BmiTestTags.EDIT_HEIGHT)) {
                        Text(stringResource(R.string.bmi_add_height))
                    }
                }
                bmi == null || latest == null -> {
                    Text(stringResource(R.string.bmi_needs_weight), style = MaterialTheme.typography.bodyMedium)
                    HeightRow(heightCm, system, locale, onEditHeight)
                }
                else -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            String.format(locale, "%.1f", bmi.value),
                            style = MaterialTheme.typography.displaySmall,
                            modifier = Modifier.testTag(BmiTestTags.VALUE),
                        )
                        Surface(shape = MaterialTheme.shapes.small, color = bmi.category.color().copy(alpha = 0.25f)) {
                            Text(
                                bmi.category.label(),
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp).testTag(BmiTestTags.CATEGORY),
                            )
                        }
                    }
                    BmiScale(bmi, locale)
                    Text(
                        stringResource(
                            R.string.bmi_from_latest,
                            formatWeight(latest.weightKg, unit, locale),
                            unit.symbol(),
                            DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(latest.date),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        stringResource(
                            R.string.bmi_healthy_range,
                            formatWeight(bmi.healthyMinKg, unit, locale),
                            formatWeight(bmi.healthyMaxKg, unit, locale),
                            unit.symbol(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    HeightRow(heightCm, system, locale, onEditHeight)
                    Text(
                        stringResource(R.string.bmi_disclaimer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeightRow(heightCm: Double, system: HeightSystem, locale: Locale, onEditHeight: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.bmi_height_value, formatHeight(heightCm, system, locale)),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = onEditHeight, modifier = Modifier.testTag(BmiTestTags.EDIT_HEIGHT)) {
            Text(stringResource(R.string.bmi_edit_height))
        }
    }
}

/** Coloured category bands from BMI 15 to 40 with a marker at the current value. */
@Composable
private fun BmiScale(bmi: BmiResult, locale: Locale) {
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val markerColor = MaterialTheme.colorScheme.onSurface
    val description = stringResource(R.string.bmi_scale_description, String.format(locale, "%.1f", bmi.value), bmi.category.label())
    Box(Modifier.fillMaxWidth()) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag(BmiTestTags.SCALE)
                .semantics { contentDescription = description },
        ) {
            val barTop = 12.dp.toPx()
            val barHeight = 12.dp.toPx()
            fun x(value: Double) = (((value.coerceIn(SCALE_MIN, SCALE_MAX) - SCALE_MIN) / (SCALE_MAX - SCALE_MIN)) * size.width).toFloat()
            val bounds = BmiCategory.entries.map { it.lowerBound.coerceAtLeast(SCALE_MIN) } + SCALE_MAX
            BmiCategory.entries.forEachIndexed { i, category ->
                val start = x(bounds[i])
                val end = x(bounds[i + 1])
                drawRoundRect(
                    category.color(),
                    topLeft = Offset(start + 1.dp.toPx(), barTop),
                    size = Size(end - start - 2.dp.toPx(), barHeight),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
            }
            listOf(18.5, 25.0, 30.0).forEach { mark ->
                val label = measurer.measure(String.format(locale, if (mark % 1.0 == 0.0) "%.0f" else "%.1f", mark), labelStyle)
                drawText(label, topLeft = Offset(x(mark) - label.size.width / 2f, barTop + barHeight + 4.dp.toPx()))
            }
            // Downward triangle above the bar at the current BMI.
            val mx = x(bmi.value)
            val tri = Path().apply {
                moveTo(mx - 7.dp.toPx(), 0f)
                lineTo(mx + 7.dp.toPx(), 0f)
                lineTo(mx, barTop - 1.dp.toPx())
                close()
            }
            drawPath(tri, markerColor)
            drawLine(markerColor, Offset(mx, barTop), Offset(mx, barTop + barHeight), strokeWidth = 3.dp.toPx())
        }
    }
}

@Composable
fun HeightDialog(
    state: com.example.dailyyoga.presentation.weight.HeightEditorState,
    onCmChange: (String) -> Unit,
    onFeetChange: (String) -> Unit,
    onInchesChange: (String) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val numberKeyboard = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done)
    val done = KeyboardActions(onDone = { onSave() })
    val errorText = when (state.error) {
        HeightInputError.EMPTY -> stringResource(R.string.bmi_height_error_empty)
        HeightInputError.INVALID -> stringResource(R.string.bmi_height_error_invalid)
        HeightInputError.OUT_OF_RANGE -> stringResource(R.string.bmi_height_error_range)
        null -> null
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bmi_height_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.bmi_height_dialog_message), style = MaterialTheme.typography.bodyMedium)
                when (state.system) {
                    HeightSystem.METRIC -> OutlinedTextField(
                        value = state.cm,
                        onValueChange = onCmChange,
                        label = { Text(stringResource(R.string.bmi_height_label)) },
                        suffix = { Text(stringResource(R.string.bmi_unit_cm)) },
                        singleLine = true,
                        isError = errorText != null,
                        keyboardOptions = numberKeyboard,
                        keyboardActions = done,
                        modifier = Modifier.fillMaxWidth().testTag(BmiTestTags.HEIGHT_CM),
                    )
                    HeightSystem.IMPERIAL -> Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = state.feet,
                            onValueChange = onFeetChange,
                            label = { Text(stringResource(R.string.bmi_feet_label)) },
                            suffix = { Text(stringResource(R.string.bmi_unit_ft)) },
                            singleLine = true,
                            isError = errorText != null,
                            keyboardOptions = numberKeyboard.copy(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                            modifier = Modifier.weight(1f).testTag(BmiTestTags.HEIGHT_FEET),
                        )
                        OutlinedTextField(
                            value = state.inches,
                            onValueChange = onInchesChange,
                            label = { Text(stringResource(R.string.bmi_inches_label)) },
                            suffix = { Text(stringResource(R.string.bmi_unit_in)) },
                            singleLine = true,
                            isError = errorText != null,
                            keyboardOptions = numberKeyboard,
                            keyboardActions = done,
                            modifier = Modifier.weight(1f).testTag(BmiTestTags.HEIGHT_INCHES),
                        )
                    }
                }
                if (errorText != null) {
                    Text(errorText, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave, modifier = Modifier.testTag(BmiTestTags.HEIGHT_SAVE)) {
                Text(stringResource(R.string.weight_save))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}
