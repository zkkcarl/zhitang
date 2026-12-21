package com.zkcarl.zhitang.ui.stats

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.data.journal.JournalEntry
import com.zkcarl.zhitang.ui.GlucosePoint
import java.io.File
import java.io.FileOutputStream

/**
 * Current statistics window as one tall PNG for WeChat.
 * Footer states the image is not a dosing instruction.
 */
object StatsClinicLongImage {
    private const val WIDTH = 1080

    fun share(
        context: Context,
        readings: List<GlucosePoint>,
        meals: List<JournalEntry>,
        targets: StatsTargets,
        unit: GlucoseUnit,
        rangeLabel: String
    ) {
        val bitmap = render(context, readings, meals, targets, unit, rangeLabel)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        dir.listFiles { file -> file.name.startsWith("zhitang-report-") }?.forEach { it.delete() }
        val file = File(dir, "zhitang-report-${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        bitmap.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        context.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                context.getString(R.string.stats_share_long_image)
            )
        )
    }

    private fun render(
        context: Context,
        readings: List<GlucosePoint>,
        meals: List<JournalEntry>,
        targets: StatsTargets,
        unit: GlucoseUnit,
        rangeLabel: String
    ): Bitmap {
        val week = StatsClinicReports.weekCompare(readings, targets, System.currentTimeMillis())
        val periods = StatsClinicReports.mealPeriodTir(readings, targets)
        val slots = StatsClinicReports.mealTable(meals, readings, System.currentTimeMillis())
        val fasting = StatsClinicReports.fasting(readings, meals, targets)
        val insulin = StatsClinicReports.insulinDaily(
            meals,
            readings.minOfOrNull { it.timestamp } ?: 0L,
            readings.maxOfOrNull { it.timestamp } ?: Long.MAX_VALUE
        )
        val values = readings.map { it.value }
        val tir = StatsAnalytics.timeInRange(values, targets)
        val average = if (values.isEmpty()) 0f else values.average().toFloat()

        val lines = ArrayList<String>()
        lines += context.getString(R.string.statistics_title)
        lines += rangeLabel
        lines += ""
        lines += "${context.getString(R.string.average_glucose)}  ${formatMgDl(average, unit)}"
        lines += "${context.getString(R.string.tir)}  ${"%.0f".format(tir.inRangePercent)}%"
        lines += "${context.getString(R.string.stats_time_below)}  ${"%.0f".format(tir.belowRangePercent)}%"
        lines += "${context.getString(R.string.stats_time_above)}  ${"%.0f".format(tir.aboveRangePercent)}%"
        lines += ""
        lines += context.getString(R.string.stats_week_compare)
        if (week == null) {
            lines += context.getString(R.string.stats_week_compare_empty)
        } else {
            lines += "${context.getString(R.string.average_glucose)}  ${formatMgDl(week.current.averageMgDl, unit)}  (${signed(week.averageDelta, unit, glucose = true)})"
            lines += "${context.getString(R.string.tir)}  ${"%.0f".format(week.current.inRangePercent)}%  (${"%+.0f".format(week.inRangeDelta)})"
            lines += "${context.getString(R.string.cv)}  ${"%.0f".format(week.current.cvPercent)}%  (${"%+.0f".format(week.cvDelta)})"
        }
        lines += ""
        lines += context.getString(R.string.stats_meal_period)
        periods.forEach { period ->
            val label = context.getString(period.period.labelResForImage())
            lines += "$label  ${"%.0f".format(period.tir.inRangePercent)}%  ${formatMgDl(period.averageMgDl, unit)}"
        }
        lines += ""
        lines += context.getString(R.string.stats_meal_slot_table)
        slots.forEach { slot ->
            val label = context.getString(slot.slot.labelResForImage())
            val pre = slot.meanStartMgDl?.let { formatMgDl(it, unit) } ?: "—"
            val peak = slot.meanPeakMgDl?.let { formatMgDl(it, unit) } ?: "—"
            val two = slot.meanTwoHourMgDl?.let { formatMgDl(it, unit) } ?: "—"
            lines += "$label  $pre / $peak / $two"
        }
        fasting?.let {
            lines += ""
            lines += "${context.getString(R.string.stats_fasting_average)}  ${formatMgDl(it.averageMgDl, unit)}"
        }
        insulin?.let {
            lines += "${context.getString(R.string.stats_insulin_daily_mean)}  ${"%.1f".format(it.meanDailyUnits)} U"
        }
        lines += ""
        lines += context.getString(R.string.stats_long_image_footer)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1C1C1E.toInt()
            textSize = 52f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF1C1C1E.toInt()
            textSize = 34f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF5C6370.toInt()
            textSize = 28f
        }
        val lineHeight = 52
        val height = 80 + lines.size * lineHeight + 80
        val bitmap = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xFFF7F6F3.toInt())
        var y = 88f
        lines.forEachIndexed { index, line ->
            val paint = when {
                index == 0 -> titlePaint
                index == lines.lastIndex -> footerPaint
                else -> bodyPaint
            }
            canvas.drawText(line, 64f, y, paint)
            y += lineHeight
        }
        return bitmap
    }

    private fun signed(delta: Float, unit: GlucoseUnit, glucose: Boolean): String {
        if (!glucose) return "%+.0f".format(delta)
        val text = formatMgDl(kotlin.math.abs(delta), unit)
        return if (delta >= 0f) "+$text" else "-$text"
    }

    private fun MealPeriod.labelResForImage(): Int = when (this) {
        MealPeriod.NIGHT -> R.string.stats_meal_period_night
        MealPeriod.MORNING -> R.string.stats_meal_period_morning
        MealPeriod.MIDDAY -> R.string.stats_meal_period_midday
        MealPeriod.EVENING -> R.string.stats_meal_period_evening
    }

    private fun MealSlot.labelResForImage(): Int = when (this) {
        MealSlot.BREAKFAST -> R.string.stats_meal_breakfast
        MealSlot.LUNCH -> R.string.stats_meal_lunch
        MealSlot.DINNER -> R.string.stats_meal_dinner
        MealSlot.SNACK -> R.string.stats_meal_snack
    }
}
