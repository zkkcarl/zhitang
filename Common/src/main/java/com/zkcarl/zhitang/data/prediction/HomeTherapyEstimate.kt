package com.zkcarl.zhitang.data.prediction

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Home-screen snapshot of the recent carb ratio, insulin sensitivity and basal rate.
 *
 * Carb ratio and sensitivity come from [PredictionModelEstimator] (bolus + meals,
 * TDD rules, and glucose response when that fit is available). Basal rate is the
 * saved pump profile when one exists; otherwise the median long-acting daily
 * dose spread across 24 hours. Values here are estimates, not a prescription.
 */
data class HomeTherapyEstimate(
    val carbRatioGramsPerUnit: Float? = null,
    val insulinSensitivityMgDlPerUnit: Float? = null,
    val basalUnitsPerHour: Float? = null,
    val basalDailyUnits: Float? = null,
    val bolusDailyUnits: Float? = null,
    val daysUsed: Int = 0,
    val mealPairs: Int = 0,
    val carbRatioFromGlucose: Boolean = false,
    val carbRatioFromMeals: Boolean = false,
    val sensitivityFromGlucose: Boolean = false,
    val basalFromProfile: Boolean = false,
) {
    val hasAnyValue: Boolean
        get() = carbRatioGramsPerUnit != null ||
            insulinSensitivityMgDlPerUnit != null ||
            basalUnitsPerHour != null

    /** What the expanded panel still cannot show. Basal alone is not "no estimate yet". */
    val missingEstimate: MissingEstimate
        get() = when {
            carbRatioGramsPerUnit == null &&
                insulinSensitivityMgDlPerUnit == null &&
                basalUnitsPerHour == null -> MissingEstimate.EVERYTHING
            carbRatioGramsPerUnit == null &&
                insulinSensitivityMgDlPerUnit == null -> MissingEstimate.RATIOS
            carbRatioGramsPerUnit == null -> MissingEstimate.CARB
            insulinSensitivityMgDlPerUnit == null -> MissingEstimate.SENSITIVITY
            else -> MissingEstimate.NONE
        }

    enum class MissingEstimate {
        NONE,
        EVERYTHING,
        RATIOS,
        CARB,
        SENSITIVITY,
    }

    companion object {
        fun from(
            result: PredictionModelEstimator.Result,
            minuteOfDay: Int,
            basalProfile: BasalProfile?,
        ): HomeTherapyEstimate {
            val ready = result as? PredictionModelEstimator.Result.Ready
            val block = ready?.let { currentBlock(it.blocks, minuteOfDay) }
            val glucoseOnly = ready != null && ready.daysUsed <= 0
            val carbRatio = block?.carbRatioGramsPerUnit?.takeIf {
                !glucoseOnly || block.carbRatioFromGlucose
            }
            val sensitivity = block?.insulinSensitivityMgDlPerUnit?.takeIf {
                !glucoseOnly || block.sensitivityFromGlucose
            }
            val profileRate = basalProfile?.rateAtMinute(minuteOfDay)
                ?.takeIf { it.isFinite() && it > 0f }
            val profileDaily = basalProfile?.dailyTotalUnits()
                ?.takeIf { it.isFinite() && it > 0f }
            val estimatedDaily = ready?.basalTddUnits?.takeIf { it.isFinite() && it > 0.05f }
            val basalDaily = profileDaily ?: estimatedDaily
            val basalHourly = when {
                profileRate != null -> profileRate
                basalDaily != null -> roundRate(basalDaily / 24f)
                else -> null
            }
            return HomeTherapyEstimate(
                carbRatioGramsPerUnit = carbRatio,
                insulinSensitivityMgDlPerUnit = sensitivity,
                basalUnitsPerHour = basalHourly,
                basalDailyUnits = basalDaily,
                bolusDailyUnits = ready?.bolusTddUnits?.takeIf { it.isFinite() && it > 0.05f },
                daysUsed = ready?.daysUsed ?: 0,
                mealPairs = ready?.mealPairs ?: 0,
                carbRatioFromGlucose = block?.carbRatioFromGlucose == true && carbRatio != null,
                carbRatioFromMeals = block?.carbRatioFromMeals == true && carbRatio != null,
                sensitivityFromGlucose = block?.sensitivityFromGlucose == true && sensitivity != null,
                basalFromProfile = profileRate != null || profileDaily != null,
            )
        }

        /**
         * Glucose-response samples land on a 15-minute grid. A newer reading inside
         * the same bucket does not need another 14-day query and fit.
         */
        const val GLUCOSE_FIT_BUCKET_MS =
            PredictionCoefficientFitter.SAMPLE_STEP_MINUTES * 60_000L

        fun glucoseFitBucket(latestMillis: Long): Long =
            if (latestMillis <= 0L) 0L else latestMillis / GLUCOSE_FIT_BUCKET_MS

        fun needsFullRecompute(
            hasCachedResult: Boolean,
            inputsChanged: Boolean,
            cachedHistorySize: Int,
            previousGlucoseBucket: Long,
            glucoseBucket: Long,
        ): Boolean {
            if (!hasCachedResult || inputsChanged) return true
            if (cachedHistorySize < 12) return true
            return glucoseBucket != previousGlucoseBucket
        }

        fun minuteOfDay(
            nowMillis: Long,
            timeZone: TimeZone = TimeZone.getDefault(),
        ): Int {
            val calendar = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
            return calendar.get(Calendar.HOUR_OF_DAY) * PredictionModelProfile.MINUTES_PER_HOUR +
                calendar.get(Calendar.MINUTE)
        }

        private fun currentBlock(
            blocks: List<PredictionModelEstimator.SuggestedBlock>,
            minuteOfDay: Int,
        ): PredictionModelEstimator.SuggestedBlock? {
            if (blocks.isEmpty()) return null
            val minute = minuteOfDay.coerceIn(0, PredictionModelProfile.LAST_MINUTE_OF_DAY)
            return blocks.lastOrNull { minute in it.startMinuteOfDay..it.endMinuteOfDay }
                ?: blocks.first()
        }

        private fun roundRate(value: Float): Float =
            (value * 100f).roundToInt() / 100f
    }
}
