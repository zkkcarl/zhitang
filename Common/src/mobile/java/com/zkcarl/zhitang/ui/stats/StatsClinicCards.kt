package com.zkcarl.zhitang.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.data.journal.JournalRepository
import com.zkcarl.zhitang.ui.GlucosePoint
import com.zkcarl.zhitang.ui.theme.AppSpace
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs

@Composable
internal fun WeekCompareCard(
    readings: List<GlucosePoint>,
    targets: StatsTargets,
    unit: GlucoseUnit
) {
    val compare = remember(readings, targets) {
        StatsClinicReports.weekCompare(readings, targets, System.currentTimeMillis())
    }
    ClinicCard(title = stringResource(R.string.stats_week_compare)) {
        if (compare == null) {
            EmptyClinicLine(stringResource(R.string.stats_week_compare_empty))
        } else {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("", modifier = Modifier.weight(1.1f))
                Text(
                    text = stringResource(R.string.stats_week_this),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.9f),
                    textAlign = TextAlign.End
                )
                Text(
                    text = stringResource(R.string.stats_week_last),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.9f),
                    textAlign = TextAlign.End
                )
                Text(
                    text = stringResource(R.string.stats_week_delta),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(0.8f),
                    textAlign = TextAlign.End
                )
            }
            WeekMetricRow(
                label = stringResource(R.string.average_glucose),
                current = formatMgDl(compare.current.averageMgDl, unit),
                previous = formatMgDl(compare.previous.averageMgDl, unit),
                delta = compare.averageDelta,
                betterWhenNegative = true,
                unit = unit,
                asGlucose = true
            )
            WeekMetricRow(
                label = stringResource(R.string.tir),
                current = percent(compare.current.inRangePercent),
                previous = percent(compare.previous.inRangePercent),
                delta = compare.inRangeDelta,
                betterWhenNegative = false
            )
            WeekMetricRow(
                label = stringResource(R.string.stats_time_below),
                current = percent(compare.current.belowRangePercent),
                previous = percent(compare.previous.belowRangePercent),
                delta = compare.belowRangeDelta,
                betterWhenNegative = true
            )
            WeekMetricRow(
                label = stringResource(R.string.stats_time_above),
                current = percent(compare.current.aboveRangePercent),
                previous = percent(compare.previous.aboveRangePercent),
                delta = compare.aboveRangeDelta,
                betterWhenNegative = true
            )
            WeekMetricRow(
                label = stringResource(R.string.cv),
                current = percent(compare.current.cvPercent),
                previous = percent(compare.previous.cvPercent),
                delta = compare.cvDelta,
                betterWhenNegative = true
            )
        }
    }
}

@Composable
internal fun MealPeriodCard(
    readings: List<GlucosePoint>,
    targets: StatsTargets,
    unit: GlucoseUnit
) {
    val periods = remember(readings, targets) {
        StatsClinicReports.mealPeriodTir(readings, targets)
    }
    ClinicCard(title = stringResource(R.string.stats_meal_period)) {
        periods.forEach { period ->
            TirDistributionRow(
                label = stringResource(period.period.labelRes()),
                valueLabel = if (period.readingCount > 0) formatMgDl(period.averageMgDl, unit) else "—",
                tir = period.tir,
                hasData = period.readingCount > 0
            )
            Text(
                text = String.format(
                    Locale.getDefault(),
                    "%02d:00–%02d:00 · %.0f%%",
                    period.startHour,
                    period.endHour,
                    period.tir.inRangePercent
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 84.dp)
            )
        }
    }
}

@Composable
internal fun MealSlotCard(
    readings: List<GlucosePoint>,
    unit: GlucoseUnit,
    activeRange: StatsDateRange?
) {
    val repository = remember { JournalRepository() }
    val entries by repository.observeEntries()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val table = remember(entries, readings, activeRange) {
        val start = activeRange?.startMillis ?: Long.MIN_VALUE
        val end = activeRange?.endMillis ?: Long.MAX_VALUE
        StatsClinicReports.mealTable(
            meals = entries.filter { it.timestamp in start..end },
            readings = readings,
            nowMs = System.currentTimeMillis()
        )
    }
    ClinicCard(title = stringResource(R.string.stats_meal_slot_table)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            HeaderCell(stringResource(R.string.stats_meal_slot), Modifier.weight(1.1f), TextAlign.Start)
            HeaderCell(stringResource(R.string.stats_meal_pre), Modifier.weight(1f))
            HeaderCell(stringResource(R.string.stats_meal_peak), Modifier.weight(1f))
            HeaderCell(stringResource(R.string.stats_meal_2h), Modifier.weight(1f))
        }
        table.forEach { row ->
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.18f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(row.slot.labelRes()) +
                        if (row.mealCount > 0) " · ${row.mealCount}" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1.1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                ValueCell(row.meanStartMgDl, unit, Modifier.weight(1f))
                ValueCell(row.meanPeakMgDl, unit, Modifier.weight(1f))
                ValueCell(row.meanTwoHourMgDl, unit, Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun OverlayDaysCard(
    readings: List<GlucosePoint>,
    targets: StatsTargets,
    unit: GlucoseUnit
) {
    val days = remember(readings) { StatsClinicReports.overlayDays(readings) }
    ClinicCard(title = stringResource(R.string.stats_overlay_days)) {
        if (days.size < 2) {
            EmptyClinicLine(stringResource(R.string.stats_overlay_days_empty))
        } else {
            OverlayChart(
                days = days,
                targets = targets,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            )
            val formatter = remember { DateTimeFormatter.ofPattern("M/d") }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                days.forEachIndexed { index, day ->
                    Text(
                        text = formatter.format(day.date),
                        style = MaterialTheme.typography.labelMedium,
                        color = overlayColor(index)
                    )
                }
            }
            Text(
                text = stringResource(R.string.stats_overlay_days_hint, formatMgDl(targets.lowMgDl, unit), formatMgDl(targets.highMgDl, unit)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun FastingInsulinCard(
    readings: List<GlucosePoint>,
    targets: StatsTargets,
    unit: GlucoseUnit,
    activeRange: StatsDateRange?
) {
    val repository = remember { JournalRepository() }
    val entries by repository.observeEntries()
        .collectAsStateWithLifecycle(initialValue = emptyList())
    val fasting = remember(readings, entries, targets) {
        StatsClinicReports.fasting(readings, entries, targets)
    }
    val insulin = remember(entries, activeRange) {
        StatsClinicReports.insulinDaily(
            entries = entries,
            startMs = activeRange?.startMillis ?: Long.MIN_VALUE,
            endMs = activeRange?.endMillis ?: Long.MAX_VALUE
        )
    }
    ClinicCard(title = stringResource(R.string.stats_fasting_insulin)) {
        if (fasting == null && insulin == null) {
            EmptyClinicLine(stringResource(R.string.stats_fasting_insulin_empty))
        } else {
            fasting?.let {
                SummaryLine(
                    label = stringResource(R.string.stats_fasting_average),
                    value = formatMgDl(it.averageMgDl, unit)
                )
                SummaryLine(
                    label = stringResource(R.string.stats_fasting_in_range),
                    value = percent(it.inRangePercent)
                )
            }
            insulin?.let {
                SummaryLine(
                    label = stringResource(R.string.stats_insulin_daily_mean),
                    value = stringResource(R.string.stats_insulin_units, it.meanDailyUnits)
                )
                Text(
                    text = stringResource(R.string.stats_insulin_logged_days, it.loggedDays, it.totalUnits),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = stringResource(R.string.stats_fasting_insulin_disclaimer),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ClinicCard(
    title: String,
    content: @Composable () -> Unit
) {
    val shape = statsCardShape()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .statsModuleGlass(shape),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = statsModuleContainerColor(MaterialTheme.colorScheme.surfaceContainerLow)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpace.gutter),
            verticalArrangement = Arrangement.spacedBy(AppSpace.tile)
        ) {
            Text(text = title, style = MaterialTheme.typography.titleLarge)
            content()
        }
    }
}

@Composable
private fun WeekMetricRow(
    label: String,
    current: String,
    previous: String,
    delta: Float,
    betterWhenNegative: Boolean,
    unit: GlucoseUnit? = null,
    asGlucose: Boolean = false
) {
    val improved = if (betterWhenNegative) delta < -0.05f else delta > 0.05f
    val worsened = if (betterWhenNegative) delta > 0.05f else delta < -0.05f
    val tone = when {
        improved -> TirInRangeColor
        worsened -> TirHighColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val deltaText = if (asGlucose && unit != null) {
        signedGlucoseDelta(delta, unit)
    } else {
        String.format(Locale.getDefault(), "%+.0f", delta)
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.1f))
        Text(current, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(0.9f), textAlign = TextAlign.End)
        Text(
            text = previous,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.9f),
            textAlign = TextAlign.End
        )
        Text(
            text = deltaText,
            style = MaterialTheme.typography.labelLarge,
            color = tone,
            modifier = Modifier.weight(0.8f),
            textAlign = TextAlign.End
        )
    }
}

@Composable
private fun OverlayChart(
    days: List<OverlayDay>,
    targets: StatsTargets,
    modifier: Modifier = Modifier
) {
    val maxValue = maxOf(targets.highMgDl + 40f, days.flatMap { it.points }.maxOfOrNull { it.second } ?: 180f)
    val minValue = minOf(targets.lowMgDl - 20f, days.flatMap { it.points }.minOfOrNull { it.second } ?: 70f)
        .coerceAtLeast(40f)
    Canvas(modifier = modifier) {
        val span = (maxValue - minValue).coerceAtLeast(1f)
        fun yOf(value: Float) = size.height * (1f - ((value - minValue) / span).coerceIn(0f, 1f))
        val lowY = yOf(targets.lowMgDl)
        val highY = yOf(targets.highMgDl)
        drawRect(
            color = TirInRangeColor.copy(alpha = 0.10f),
            topLeft = Offset(0f, highY),
            size = androidx.compose.ui.geometry.Size(size.width, (lowY - highY).coerceAtLeast(1f))
        )
        days.forEachIndexed { index, day ->
            if (day.points.size < 2) return@forEachIndexed
            val path = Path()
            var previousMinute: Int? = null
            day.points.forEach { (minute, value) ->
                val x = size.width * (minute / (24f * 60f))
                val y = yOf(value)
                val gap = previousMinute?.let { minute - it } ?: 0
                if (previousMinute == null || gap > 20) path.moveTo(x, y) else path.lineTo(x, y)
                previousMinute = minute
            }
            drawPath(
                path = path,
                color = overlayColor(index),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
private fun HeaderCell(text: String, modifier: Modifier, align: TextAlign = TextAlign.End) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier,
        textAlign = align,
        maxLines = 1
    )
}

@Composable
private fun ValueCell(value: Float?, unit: GlucoseUnit, modifier: Modifier) {
    Text(
        text = value?.let { formatMgDl(it, unit) } ?: "—",
        style = MaterialTheme.typography.bodyMedium,
        modifier = modifier,
        textAlign = TextAlign.End
    )
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun EmptyClinicLine(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private fun percent(value: Float): String =
    String.format(Locale.getDefault(), "%.0f%%", value)

private fun overlayColor(index: Int): Color = when (index) {
    0 -> Color(0xFF8FBAFF)
    1 -> Color(0xFF4AE0B8)
    else -> Color(0xFFFFB86B)
}

private fun MealSlot.labelRes(): Int = when (this) {
    MealSlot.BREAKFAST -> R.string.stats_meal_breakfast
    MealSlot.LUNCH -> R.string.stats_meal_lunch
    MealSlot.DINNER -> R.string.stats_meal_dinner
    MealSlot.SNACK -> R.string.stats_meal_snack
}

private fun MealPeriod.labelRes(): Int = when (this) {
    MealPeriod.NIGHT -> R.string.stats_meal_period_night
    MealPeriod.MORNING -> R.string.stats_meal_period_morning
    MealPeriod.MIDDAY -> R.string.stats_meal_period_midday
    MealPeriod.EVENING -> R.string.stats_meal_period_evening
}

internal fun signedGlucoseDelta(deltaMgDl: Float, unit: GlucoseUnit): String {
    val formatted = formatMgDl(abs(deltaMgDl), unit)
    return when {
        deltaMgDl > 0.05f -> "+$formatted"
        deltaMgDl < -0.05f -> "-$formatted"
        else -> formatMgDl(0f, unit)
    }
}
