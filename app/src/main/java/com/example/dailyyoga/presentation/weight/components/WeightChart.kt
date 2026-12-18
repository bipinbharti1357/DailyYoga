package com.example.dailyyoga.presentation.weight.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.example.dailyyoga.R
import com.example.dailyyoga.domain.model.WeightPeriod
import com.example.dailyyoga.domain.model.WeightSummary
import com.example.dailyyoga.domain.model.WeightUnit
import com.example.dailyyoga.domain.usecase.Weights
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.floor

object WeightChartTestTags {
    const val CHART = "weight_chart"
}

/** Formats a weight given in kg as a number in [unit] with one decimal, e.g. "72.5". */
fun formatWeight(kg: Double, unit: WeightUnit, locale: Locale): String = String.format(locale, "%.1f", unit.fromKg(kg))

/** Formats a change given in kg, with its sign, in [unit], e.g. "+0.4" or "-1.2". */
fun formatWeightChange(kg: Double, unit: WeightUnit, locale: Locale): String {
    val value = Weights.roundToTenth(unit.fromKg(kg))
    return String.format(locale, "%+.1f", if (value == 0.0) 0.0 else value)
}

@Composable
fun WeightUnit.symbol(): String = stringResource(
    when (this) {
        WeightUnit.KG -> R.string.weight_unit_kg
        WeightUnit.LB -> R.string.weight_unit_lb
    },
)

/**
 * Line chart of one week or month: one slot per day, a dot for each logged day, a line joining
 * the logged days, horizontal guides with kg labels and a dashed average line.
 */
@Composable
fun WeightLineChart(
    summary: WeightSummary,
    unit: WeightUnit,
    today: LocalDate,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val lineColor = MaterialTheme.colorScheme.primary
    val todayColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val averageColor = MaterialTheme.colorScheme.secondary
    val description = stringResource(
        R.string.weight_chart_description,
        pluralStringResource(R.plurals.weight_entry_count, summary.entryCount, summary.entryCount),
        summary.lowest?.let { formatWeight(it, unit, locale) } ?: "-",
        summary.highest?.let { formatWeight(it, unit, locale) } ?: "-",
        unit.symbol(),
    )

    // Everything below is in the display unit.
    val values = summary.points.mapNotNull { point -> point.weightKg?.let(unit::fromKg) }
    var low = floor((values.minOrNull() ?: 60.0) - 0.5)
    var high = ceil((values.maxOrNull() ?: 70.0) + 0.5)
    if (high - low < 2) {
        low -= 1
        high += 1
    }
    val guides = listOf(high, (high + low) / 2, low)
    val dayLabels = summary.points.mapIndexed { index, point ->
        when (summary.period) {
            WeightPeriod.WEEK -> point.date.dayOfWeek.getDisplayName(TextStyle.SHORT, locale)
            WeightPeriod.MONTH -> if (index % 7 == 0) point.date.dayOfMonth.toString() else null
        }
    }

    Canvas(
        modifier
            .fillMaxWidth()
            .height(220.dp)
            .testTag(WeightChartTestTags.CHART)
            .semantics { contentDescription = description },
    ) {
        val left = 40.dp.toPx()
        val top = 8.dp.toPx()
        val bottom = size.height - 22.dp.toPx()
        val right = size.width - 4.dp.toPx()
        val slot = (right - left) / summary.points.size
        fun x(index: Int) = left + slot * (index + 0.5f)
        fun y(value: Double) = (bottom - (value - low) / (high - low) * (bottom - top)).toFloat()

        guides.forEach { value ->
            drawLine(gridColor, Offset(left, y(value)), Offset(right, y(value)), strokeWidth = 1.dp.toPx())
            val label = measurer.measure(String.format(locale, "%.1f", value), labelStyle)
            drawText(label, topLeft = Offset(left - label.size.width - 6.dp.toPx(), y(value) - label.size.height / 2f))
        }
        dayLabels.forEachIndexed { index, text ->
            if (text != null) {
                val label = measurer.measure(text, labelStyle)
                drawText(label, topLeft = Offset(x(index) - label.size.width / 2f, bottom + 4.dp.toPx()))
            }
        }
        summary.average?.let(unit::fromKg)?.let { avg ->
            drawLine(
                averageColor, Offset(left, y(avg)), Offset(right, y(avg)),
                strokeWidth = 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f)),
            )
        }

        val logged = summary.points.withIndex().filter { it.value.weightKg != null }
        if (logged.size >= 2) {
            val path = Path()
            logged.forEachIndexed { i, (index, point) ->
                val p = Offset(x(index), y(unit.fromKg(point.weightKg!!)))
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(path, lineColor, style = Stroke(width = 3.dp.toPx()))
        }
        val dotRadius = if (summary.period == WeightPeriod.WEEK) 5.dp.toPx() else 3.5.dp.toPx()
        logged.forEach { (index, point) ->
            val center = Offset(x(index), y(unit.fromKg(point.weightKg!!)))
            drawCircle(if (point.date == today) todayColor else lineColor, dotRadius, center)
        }
    }
}
