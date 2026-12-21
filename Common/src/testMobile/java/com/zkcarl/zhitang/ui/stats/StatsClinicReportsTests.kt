package com.zkcarl.zhitang.ui.stats

import com.zkcarl.zhitang.data.journal.JournalEntry
import com.zkcarl.zhitang.data.journal.JournalEntrySource
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.ui.GlucosePoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class StatsClinicReportsTests {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val targets = StatsTargets()

    private fun at(dateTime: LocalDateTime): Long =
        dateTime.atZone(zone).toInstant().toEpochMilli()

    private fun point(dateTime: LocalDateTime, value: Float) =
        GlucosePoint(value = value, time = "", timestamp = at(dateTime))

    private fun meal(dateTime: LocalDateTime, grams: Float, note: String? = null) = JournalEntry(
        id = at(dateTime),
        timestamp = at(dateTime),
        sensorSerial = null,
        type = JournalEntryType.CARBS,
        title = "meal",
        note = note,
        amount = grams,
        glucoseValueMgDl = null,
        durationMinutes = null,
        intensity = null,
        insulinPresetId = null,
        foodId = null,
        proteinGrams = null,
        fatGrams = null,
        source = JournalEntrySource.MANUAL,
        sourceRecordId = null,
        createdAt = at(dateTime),
        updatedAt = at(dateTime)
    )

    private fun insulin(dateTime: LocalDateTime, units: Float) = meal(dateTime, units).copy(
        type = JournalEntryType.INSULIN,
        title = "insulin",
        amount = units
    )

    @Test
    fun mealSlotsFollowClockAndLateNightTag() {
        assertEquals(MealSlot.BREAKFAST, StatsClinicReports.mealSlot(7))
        assertEquals(MealSlot.LUNCH, StatsClinicReports.mealSlot(12))
        assertEquals(MealSlot.DINNER, StatsClinicReports.mealSlot(19))
        assertEquals(MealSlot.SNACK, StatsClinicReports.mealSlot(21))
        assertEquals(MealSlot.SNACK, StatsClinicReports.mealSlot(23))
        assertEquals(
            MealSlot.SNACK,
            StatsClinicReports.mealSlot(19, setOf(com.zkcarl.zhitang.data.meal.MealStructuredTag.LATE_NIGHT))
        )
    }

    @Test
    fun mealPeriodCutsMatchTheClinicHours() {
        assertEquals(MealPeriod.NIGHT, StatsClinicReports.mealPeriod(0))
        assertEquals(MealPeriod.MORNING, StatsClinicReports.mealPeriod(6))
        assertEquals(MealPeriod.MIDDAY, StatsClinicReports.mealPeriod(11))
        assertEquals(MealPeriod.EVENING, StatsClinicReports.mealPeriod(17))
        assertEquals(MealPeriod.EVENING, StatsClinicReports.mealPeriod(23))
    }

    @Test
    fun mealTableAveragesBreakfastStartAndPeak() {
        val day = LocalDateTime.of(2026, 12, 10, 0, 0)
        val readings = (0 until 72).map { index ->
            val minute = index * 10
            val value = when {
                minute < 8 * 60 -> 110f
                minute < 9 * 60 -> 110f + (minute - 8 * 60)
                else -> 150f
            }
            point(day.plusMinutes(minute.toLong()), value)
        }
        val table = StatsClinicReports.mealTable(
            meals = listOf(meal(day.withHour(8), 40f)),
            readings = readings,
            nowMs = at(day.withHour(14)),
            zone = zone
        )
        val breakfast = table.first { it.slot == MealSlot.BREAKFAST }
        assertEquals(1, breakfast.mealCount)
        assertNotNull(breakfast.meanStartMgDl)
        assertTrue(breakfast.meanPeakMgDl!! >= breakfast.meanStartMgDl!!)
        assertEquals(0, table.first { it.slot == MealSlot.LUNCH }.mealCount)
    }

    @Test
    fun weekCompareNeedsBothWindows() {
        val end = LocalDateTime.of(2026, 12, 21, 12, 0)
        val history = (0 until 14 * 24).map { hour ->
            point(end.minusHours(hour.toLong()), if (hour < 24 * 7) 120f else 160f)
        }
        val compare = StatsClinicReports.weekCompare(history, targets, at(end))
        assertNotNull(compare)
        assertTrue(compare!!.current.averageMgDl < compare.previous.averageMgDl)
        assertNull(StatsClinicReports.weekCompare(history.take(10), targets, at(end)))
    }

    @Test
    fun fastingIgnoresReadingsAfterARecentMeal() {
        val morning = LocalDateTime.of(2026, 12, 12, 6, 30)
        val history = listOf(
            point(morning, 108f),
            point(morning.plusHours(1), 112f)
        )
        val open = StatsClinicReports.fasting(history, emptyList(), targets, zone)
        assertNotNull(open)
        assertEquals(2, open!!.readingCount)
        val afterMeal = StatsClinicReports.fasting(
            history,
            listOf(meal(morning.minusHours(1), 30f)),
            targets,
            zone
        )
        assertNull(afterMeal)
    }

    @Test
    fun insulinDailyAveragesOnlyLoggedDays() {
        val start = at(LocalDateTime.of(2026, 12, 10, 0, 0))
        val end = at(LocalDateTime.of(2026, 12, 12, 23, 0))
        val summary = StatsClinicReports.insulinDaily(
            entries = listOf(
                insulin(LocalDateTime.of(2026, 12, 10, 8, 0), 4f),
                insulin(LocalDateTime.of(2026, 12, 10, 18, 0), 6f),
                insulin(LocalDateTime.of(2026, 12, 12, 8, 0), 5f)
            ),
            startMs = start,
            endMs = end,
            zone = zone
        )
        assertNotNull(summary)
        assertEquals(2, summary!!.loggedDays)
        assertEquals(15f, summary.totalUnits, 0.01f)
        assertEquals(7.5f, summary.meanDailyUnits, 0.01f)
    }

    @Test
    fun overlayKeepsTheLastThreeDaysOnAClock() {
        val history = (0 until 5).flatMap { day ->
            listOf(
                point(LocalDateTime.of(2026, 12, 10 + day, 8, 0), 100f + day),
                point(LocalDateTime.of(2026, 12, 10 + day, 12, 0), 140f + day)
            )
        }
        val overlay = StatsClinicReports.overlayDays(history, dayCount = 3, zone = zone)
        assertEquals(3, overlay.size)
        assertEquals(8 * 60, overlay.first().points.first().first)
        assertEquals(java.time.LocalDate.of(2026, 12, 14), overlay.last().date)
    }

    @Test
    fun daySheetKeepsOnlyThatDateMealsAndInsulin() {
        val date = java.time.LocalDate.of(2026, 12, 12)
        val (meals, doses) = StatsClinicReports.dayMealsAndInsulin(
            entries = listOf(
                meal(LocalDateTime.of(2026, 12, 12, 8, 0), 40f),
                meal(LocalDateTime.of(2026, 12, 11, 8, 0), 30f),
                insulin(LocalDateTime.of(2026, 12, 12, 7, 30), 4f)
            ),
            date = date,
            zone = zone
        )
        assertEquals(1, meals.size)
        assertEquals(1, doses.size)
    }
}
