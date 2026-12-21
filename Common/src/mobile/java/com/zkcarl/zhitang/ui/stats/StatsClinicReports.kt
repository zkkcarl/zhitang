package com.zkcarl.zhitang.ui.stats

import com.zkcarl.zhitang.data.journal.JournalEntry
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.data.journal.MealHorizonReview
import com.zkcarl.zhitang.data.meal.MealStructuredTag
import com.zkcarl.zhitang.ui.GlucosePoint
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Clinic-style cuts the statistics screen was missing: meal slots, meal-period
 * time in range, this week against last week, fasting readings, logged insulin,
 * and a three-day overlay. Inputs are mg/dL. Nothing here suggests a dose.
 */
enum class MealSlot {
    BREAKFAST,
    LUNCH,
    DINNER,
    SNACK
}

enum class MealPeriod {
    NIGHT,
    MORNING,
    MIDDAY,
    EVENING
}

data class MealSlotSummary(
    val slot: MealSlot,
    val mealCount: Int,
    val meanStartMgDl: Float?,
    val meanPeakMgDl: Float?,
    val meanTwoHourMgDl: Float?,
    val meanExcursionMgDl: Float?
)

data class MealPeriodTir(
    val period: MealPeriod,
    val startHour: Int,
    val endHour: Int,
    val tir: TimeInRangeBreakdown,
    val averageMgDl: Float,
    val readingCount: Int
)

data class WeekWindowScalars(
    val readingCount: Int,
    val averageMgDl: Float,
    val inRangePercent: Float,
    val belowRangePercent: Float,
    val aboveRangePercent: Float,
    val cvPercent: Float
)

data class WeekCompare(
    val current: WeekWindowScalars,
    val previous: WeekWindowScalars
) {
    val averageDelta: Float get() = current.averageMgDl - previous.averageMgDl
    val inRangeDelta: Float get() = current.inRangePercent - previous.inRangePercent
    val belowRangeDelta: Float get() = current.belowRangePercent - previous.belowRangePercent
    val aboveRangeDelta: Float get() = current.aboveRangePercent - previous.aboveRangePercent
    val cvDelta: Float get() = current.cvPercent - previous.cvPercent
}

data class FastingSummary(
    val readingCount: Int,
    val averageMgDl: Float,
    val inRangePercent: Float
)

data class InsulinDaySummary(
    val loggedDays: Int,
    val totalUnits: Float,
    val meanDailyUnits: Float
)

data class OverlayDay(
    val date: LocalDate,
    val points: List<Pair<Int, Float>>
)

object StatsClinicReports {

    private const val FASTING_START_HOUR = 5
    private const val FASTING_END_HOUR = 8
    private const val FASTING_MEAL_LOOKBACK_MS = 3L * 60L * 60L * 1000L
    private const val WEEK_MS = 7L * 24L * 60L * 60L * 1000L

    fun mealSlot(hour: Int, tags: Set<MealStructuredTag> = emptySet()): MealSlot = when {
        MealStructuredTag.LATE_NIGHT in tags -> MealSlot.SNACK
        hour in 6..10 -> MealSlot.BREAKFAST
        hour in 11..16 -> MealSlot.LUNCH
        hour in 17..20 -> MealSlot.DINNER
        else -> MealSlot.SNACK
    }

    fun mealPeriod(hour: Int): MealPeriod = when (hour) {
        in 0..5 -> MealPeriod.NIGHT
        in 6..10 -> MealPeriod.MORNING
        in 11..16 -> MealPeriod.MIDDAY
        else -> MealPeriod.EVENING
    }

    fun mealTable(
        meals: List<JournalEntry>,
        readings: List<GlucosePoint>,
        nowMs: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<MealSlotSummary> {
        val carbs = meals.filter { it.type == JournalEntryType.CARBS }
        return MealSlot.entries.map { slot ->
            val reviews = carbs.mapNotNull { entry ->
                val hour = Instant.ofEpochMilli(entry.timestamp).atZone(zone).hour
                val tags = MealStructuredTag.parse(entry.note)
                if (mealSlot(hour, tags) != slot) return@mapNotNull null
                MealHorizonReview.fromHistory(
                    mealAtMs = entry.timestamp,
                    history = readings,
                    isMmol = false,
                    nowMs = nowMs,
                    historyInDisplayUnit = false,
                    carbsGrams = entry.amount
                )
            }
            MealSlotSummary(
                slot = slot,
                mealCount = reviews.size,
                meanStartMgDl = reviews.map { it.startMgdl }.averageOrNull(),
                meanPeakMgDl = reviews.mapNotNull { it.peakMgdl }.averageOrNull(),
                meanTwoHourMgDl = reviews.mapNotNull { it.glucoseAtHours(2) }.averageOrNull(),
                meanExcursionMgDl = reviews.mapNotNull { review ->
                    val twoHour = review.glucoseAtHours(2) ?: return@mapNotNull null
                    twoHour - review.startMgdl
                }.averageOrNull()
            )
        }
    }

    fun mealPeriodTir(
        history: List<GlucosePoint>,
        targets: StatsTargets,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<MealPeriodTir> {
        val buckets = MealPeriod.entries.associateWith { ArrayList<Float>() }
        history.forEach { point ->
            val hour = Instant.ofEpochMilli(point.timestamp).atZone(zone).hour
            buckets.getValue(mealPeriod(hour)).add(point.value)
        }
        return listOf(
            MealPeriod.NIGHT to (0 to 6),
            MealPeriod.MORNING to (6 to 11),
            MealPeriod.MIDDAY to (11 to 17),
            MealPeriod.EVENING to (17 to 24)
        ).map { (period, hours) ->
            val values = buckets.getValue(period)
            MealPeriodTir(
                period = period,
                startHour = hours.first,
                endHour = hours.second,
                tir = StatsAnalytics.timeInRange(values, targets),
                averageMgDl = values.averageOrNull() ?: 0f,
                readingCount = values.size
            )
        }
    }

    fun weekCompare(
        history: List<GlucosePoint>,
        targets: StatsTargets,
        nowMs: Long
    ): WeekCompare? {
        val current = windowScalars(history, targets, nowMs - WEEK_MS, nowMs)
        val previous = windowScalars(history, targets, nowMs - 2 * WEEK_MS, nowMs - WEEK_MS)
        if (current.readingCount == 0 || previous.readingCount == 0) return null
        return WeekCompare(current, previous)
    }

    fun fasting(
        history: List<GlucosePoint>,
        meals: List<JournalEntry>,
        targets: StatsTargets,
        zone: ZoneId = ZoneId.systemDefault()
    ): FastingSummary? {
        val carbTimes = meals.filter { it.type == JournalEntryType.CARBS }.map { it.timestamp }
        val values = history.mapNotNull { point ->
            val hour = Instant.ofEpochMilli(point.timestamp).atZone(zone).hour
            if (hour !in FASTING_START_HOUR until FASTING_END_HOUR) return@mapNotNull null
            val ateRecently = carbTimes.any { mealAt ->
                mealAt in (point.timestamp - FASTING_MEAL_LOOKBACK_MS)..point.timestamp
            }
            if (ateRecently) null else point.value
        }
        if (values.isEmpty()) return null
        return FastingSummary(
            readingCount = values.size,
            averageMgDl = values.average().toFloat(),
            inRangePercent = StatsAnalytics.timeInRange(values, targets).inRangePercent
        )
    }

    fun insulinDaily(
        entries: List<JournalEntry>,
        startMs: Long,
        endMs: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): InsulinDaySummary? {
        val byDay = LinkedHashMap<LocalDate, Float>()
        entries.forEach { entry ->
            if (entry.type != JournalEntryType.INSULIN) return@forEach
            if (entry.timestamp !in startMs..endMs) return@forEach
            val amount = entry.amount ?: return@forEach
            if (!amount.isFinite() || amount <= 0f) return@forEach
            val date = Instant.ofEpochMilli(entry.timestamp).atZone(zone).toLocalDate()
            byDay[date] = (byDay[date] ?: 0f) + amount
        }
        if (byDay.isEmpty()) return null
        val total = byDay.values.sum()
        return InsulinDaySummary(
            loggedDays = byDay.size,
            totalUnits = total,
            meanDailyUnits = total / byDay.size
        )
    }

    fun overlayDays(
        history: List<GlucosePoint>,
        dayCount: Int = 3,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<OverlayDay> {
        if (history.isEmpty() || dayCount <= 0) return emptyList()
        val byDate = LinkedHashMap<LocalDate, MutableList<Pair<Int, Float>>>()
        history.forEach { point ->
            if (!point.value.isFinite() || point.value <= 0f) return@forEach
            val zoned = Instant.ofEpochMilli(point.timestamp).atZone(zone)
            val minute = zoned.hour * 60 + zoned.minute
            byDate.getOrPut(zoned.toLocalDate()) { ArrayList() }.add(minute to point.value)
        }
        return byDate.entries
            .sortedBy { it.key }
            .takeLast(dayCount)
            .map { OverlayDay(it.key, it.value.sortedBy { point -> point.first }) }
    }

    fun dayMealsAndInsulin(
        entries: List<JournalEntry>,
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): Pair<List<JournalEntry>, List<JournalEntry>> {
        val ofDay = entries.filter {
            Instant.ofEpochMilli(it.timestamp).atZone(zone).toLocalDate() == date
        }
        return ofDay.filter { it.type == JournalEntryType.CARBS } to
            ofDay.filter { it.type == JournalEntryType.INSULIN }
    }

    private fun windowScalars(
        history: List<GlucosePoint>,
        targets: StatsTargets,
        startMs: Long,
        endMs: Long
    ): WeekWindowScalars {
        val values = history.mapNotNull { point ->
            if (point.timestamp in startMs until endMs && point.value.isFinite() && point.value > 0f) {
                point.value
            } else {
                null
            }
        }
        if (values.isEmpty()) {
            return WeekWindowScalars(0, 0f, 0f, 0f, 0f, 0f)
        }
        val tir = StatsAnalytics.timeInRange(values, targets)
        val average = values.average().toFloat()
        val variance = values.fold(0.0) { acc, value ->
            val delta = value - average
            acc + delta * delta
        } / values.size
        val cv = if (average > 0f) (kotlin.math.sqrt(variance).toFloat() / average) * 100f else 0f
        return WeekWindowScalars(
            readingCount = values.size,
            averageMgDl = average,
            inRangePercent = tir.inRangePercent,
            belowRangePercent = tir.belowRangePercent,
            aboveRangePercent = tir.aboveRangePercent,
            cvPercent = cv
        )
    }

    private fun List<Float>.averageOrNull(): Float? =
        if (isEmpty()) null else average().toFloat()
}
