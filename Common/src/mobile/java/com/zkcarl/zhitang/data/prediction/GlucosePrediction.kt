package com.zkcarl.zhitang.data.prediction

import com.zkcarl.zhitang.data.journal.JournalDosePresetPolicy
import com.zkcarl.zhitang.data.journal.JournalEntry
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.data.journal.JournalInsulinPreset
import com.zkcarl.zhitang.data.journal.JournalIntensity
import com.zkcarl.zhitang.data.journal.JournalCurvePoint
import com.zkcarl.zhitang.data.journal.builtInJournalCurve
import com.zkcarl.zhitang.data.journal.JournalBuiltInCurveProfile
import com.zkcarl.zhitang.data.journal.tempBasalRateSegments
import com.zkcarl.zhitang.ui.GlucosePoint
import com.zkcarl.zhitang.ui.util.GlucoseFormatter
import java.util.TimeZone

// GlucosePredictionPoint / GlucosePredictionSeries[Kind] now live beside the
// kernel in src/main so the watch can name them too.

data class PredictiveSimulationSettings(
    val enabled: Boolean,
    val trendMomentumEnabled: Boolean,
    val horizonMinutes: Int = 120,
    val stepMinutes: Int = 5,
    val carbRatioGramsPerUnit: Float = 10f,
    val insulinSensitivityMgDlPerUnit: Float = 54f,
    val carbAbsorptionGramsPerHour: Float = 35f,
    val foodMacrosEnabled: Boolean = false,
    val modelProfile: PredictionModelProfile? = null,
    val profileTimeZone: TimeZone = TimeZone.getDefault(),
    /**
     * Draw the adaptive forecast ([AdaptiveGlucoseForecast]) instead of the standard one.
     * Off by default for the chart. Forecast alerts still read the model when it can answer;
     * dose hints stay with the standard forecast.
     */
    val adaptive: Boolean = false,
    /** When false, carb rise uses the single-phase linear absorption fallback. */
    val biphasicMealAssist: Boolean = true,
    /** Scheduled basal U/h; null/unconfigured → temp basal treated as absolute excess. */
    val basalProfile: BasalProfile? = null,
    val basalProfileConfigured: Boolean = false,
    /** Rapid PD curve for basal microboluses; null → aspart built-in. */
    val basalPdCurve: List<com.zkcarl.zhitang.data.journal.JournalCurvePoint>? = null,
) {
    fun modelParametersAt(timestamp: Long): PredictionModelParameters {
        return modelProfile?.parametersAt(timestamp, profileTimeZone)
            ?: PredictionModelParameters(
                carbRatioGramsPerUnit = carbRatioGramsPerUnit,
                insulinSensitivityMgDlPerUnit = insulinSensitivityMgDlPerUnit,
                carbAbsorptionGramsPerHour = carbAbsorptionGramsPerHour
            )
    }
}

fun buildGlucosePrediction(
    history: List<GlucosePoint>,
    journalEntries: List<JournalEntry>,
    insulinPresetsById: Map<Long, JournalInsulinPreset>,
    unit: String,
    targetLow: Float,
    targetHigh: Float,
    settings: PredictiveSimulationSettings
): List<GlucosePredictionPoint> {
    if (!settings.enabled || history.size < 2) return emptyList()

    val baseline = history.asReversed().firstOrNull { it.value.isFinite() && it.value > 0.1f } ?: return emptyList()
    val baselineTime = baseline.timestamp
    if (baselineTime <= 0L) return emptyList()

    val isMmol = GlucoseFormatter.isMmol(unit)
    val horizonMinutes = settings.horizonMinutes.coerceIn(30, 360)
    val windowStart = baselineTime - 36L * 60L * 60L * 1000L
    val windowEnd = baselineTime + horizonMinutes * 60_000L
    val relevantEntries = journalEntries.filter { entry ->
        entry.timestamp in windowStart..windowEnd
    }
    val tempBasalSegments = tempBasalRateSegments(relevantEntries)
    val basalCurve = settings.basalPdCurve?.takeIf { it.size >= 2 }
        ?: builtInJournalCurve(JournalBuiltInCurveProfile.ASPART)
    val basalLookbackMs = BasalPdCurve.lookbackMs(basalCurve)

    fun journalDeltaAt(timestamp: Long): Float {
        val entryDelta = relevantEntries.sumOf { entry ->
            if (entry.type == JournalEntryType.TEMP_BASAL) return@sumOf 0.0
            val profile = settings.modelParametersAt(entry.timestamp)
            entry.projectedDisplayDelta(
                atMillis = timestamp,
                baselineMillis = baselineTime,
                sensitivityDisplay = GlucoseFormatter.displayFromMgDl(
                    profile.insulinSensitivityMgDlPerUnit,
                    isMmol
                ),
                carbRatioGramsPerUnit = profile.carbRatioGramsPerUnit.coerceAtLeast(1f),
                carbAbsorptionGramsPerHour = profile.carbAbsorptionGramsPerHour.coerceIn(
                    PredictionModelProfile.CARB_ABSORPTION_MIN,
                    PredictionModelProfile.CARB_ABSORPTION_MAX
                ),
                foodMacrosEnabled = settings.foodMacrosEnabled,
                insulinPresetsById = insulinPresetsById,
                biphasicMealAssist = settings.biphasicMealAssist,
            ).toDouble()
        }.toFloat()
        val sensitivityAtBaseline = GlucoseFormatter.displayFromMgDl(
            settings.modelParametersAt(baselineTime).insulinSensitivityMgDlPerUnit,
            isMmol
        )
        val basalDelta = BasalIobMath.predictionDeltaDisplay(
            baselineMillis = baselineTime,
            atMillis = timestamp,
            sensitivityDisplay = sensitivityAtBaseline,
            profile = settings.basalProfile,
            profileConfigured = settings.basalProfileConfigured,
            segments = tempBasalSegments,
            curvePoints = basalCurve,
            timeZone = settings.profileTimeZone,
            lookbackMs = basalLookbackMs,
        )
        return entryDelta + basalDelta
    }

    // The forward simulation is shared with the watch; only the treatment
    // model above is phone-specific, because only the phone holds the rich
    // journal it reads.
    return GlucosePredictionKernel.simulate(
        history = history.map { GlucosePredictionKernel.Sample(it.timestamp, it.value) },
        isMmol = isMmol,
        trendMomentumEnabled = settings.trendMomentumEnabled,
        horizonMinutes = settings.horizonMinutes,
        stepMinutes = settings.stepMinutes,
        targetLow = targetLow,
        targetHigh = targetHigh,
        journalDeltaAt = ::journalDeltaAt
    )
}

private fun JournalEntry.projectedDisplayDelta(
    atMillis: Long,
    baselineMillis: Long,
    sensitivityDisplay: Float,
    carbRatioGramsPerUnit: Float,
    carbAbsorptionGramsPerHour: Float,
    foodMacrosEnabled: Boolean,
    insulinPresetsById: Map<Long, JournalInsulinPreset>,
    biphasicMealAssist: Boolean = true,
): Float {
    return when (type) {
        JournalEntryType.CARBS -> {
            val grams = amount?.takeIf { it > 0f } ?: return 0f
            val ratio = carbRatioGramsPerUnit.coerceAtLeast(1f)
            val kind = resolveMealKind(
                grams = grams,
                proteinGrams = proteinGrams,
                fatGrams = fatGrams,
                durationMinutes = durationMinutes,
                note = note,
            )
            val absorptionMinutes = durationMinutes
                ?.coerceIn(15, 480)
                ?.toFloat()
                ?: kind.fastPhaseMinutes.toFloat().coerceIn(30f, 360f)
                    .coerceAtLeast(grams / carbAbsorptionGramsPerHour * 60f)
            if (biphasicMealAssist) {
                // Macros feed the fat/protein tail when the journal records them; tags /
                // duration still choose the absorption template without macros.
                val plan = com.zkcarl.zhitang.data.meal.BiphasicAbsorption.plan(
                    carbsGrams = grams,
                    proteinGrams = if (foodMacrosEnabled) proteinGrams else null,
                    fatGrams = if (foodMacrosEnabled) fatGrams else null,
                    kind = kind,
                )
                // Prefer biphasic absorbed-grams delta (IC × ISF): accounts for meal shape,
                // logged macros, and absorption length in one path.
                val elapsedAt = ((atMillis - timestamp) / 60_000f).coerceAtLeast(0f)
                val elapsedBase = ((baselineMillis - timestamp) / 60_000f).coerceAtLeast(0f)
                val absorbedDelta = com.zkcarl.zhitang.data.meal.BiphasicAbsorption.absorbedGrams(plan, elapsedAt) -
                    com.zkcarl.zhitang.data.meal.BiphasicAbsorption.absorbedGrams(plan, elapsedBase)
                if (absorbedDelta != 0f) {
                    return (absorbedDelta / ratio) * sensitivityDisplay
                }
            }
            // Single-phase estimate (lab switch off, or biphasic plan not yet absorbing).
            val totalRise = (grams / ratio) * sensitivityDisplay
            totalRise * (
                mealProgress(timestamp, absorptionMinutes, atMillis) -
                    mealProgress(timestamp, absorptionMinutes, baselineMillis)
                )
        }
        JournalEntryType.INSULIN -> {
            val units = amount?.takeIf { it > 0f } ?: return 0f
            val preset = insulinPresetId?.let(insulinPresetsById::get)
            // No preset → allow (legacy rows); with preset, AAPS-style bolus IOB gate.
            if (preset != null && !JournalDosePresetPolicy.participatesInBolusIob(preset)) return 0f
            val snapshot = com.zkcarl.zhitang.data.journal.parseJournalCurve(insulinCurveJsonSnapshot)
            val points = when {
                snapshot.size >= 2 -> snapshot
                preset != null && preset.curvePoints.size >= 2 -> preset.curvePoints
                else -> builtInJournalCurve(JournalBuiltInCurveProfile.ASPART)
            }
            if (points.size < 2) return 0f
            val futureAction = cumulativeCurveFraction(points, timestamp, atMillis)
            val baselineAction = cumulativeCurveFraction(points, timestamp, baselineMillis)
            -(units * sensitivityDisplay * (futureAction - baselineAction))
        }
        JournalEntryType.TEMP_BASAL -> {
            // Handled once via BasalIobMath in buildGlucosePrediction (profile deviation
            // or absolute temp when no basal profile is configured).
            0f
        }
        JournalEntryType.ACTIVITY -> {
            val duration = (durationMinutes ?: 30).coerceIn(5, 240).toFloat()
            val intensityFactor = when (intensity) {
                JournalIntensity.LIGHT -> 0.35f
                JournalIntensity.MODERATE -> 0.65f
                JournalIntensity.INTENSE -> 1f
                null -> 0.5f
            }
            val oneHourDrop = sensitivityDisplay * 0.22f * intensityFactor
            -oneHourDrop * (duration / 60f) * (
                linearProgress(timestamp, duration, atMillis) -
                    linearProgress(timestamp, duration, baselineMillis)
                )
        }
        JournalEntryType.FINGERSTICK,
        JournalEntryType.NOTE,
        JournalEntryType.BLOOD_PRESSURE -> 0f
    }
}

private fun resolveMealKind(
    grams: Float,
    proteinGrams: Float?,
    fatGrams: Float?,
    durationMinutes: Int?,
    note: String?,
): com.zkcarl.zhitang.data.meal.MealTemplateKind {
    val tags = com.zkcarl.zhitang.data.meal.MealStructuredTag.parse(note)
    if (com.zkcarl.zhitang.data.meal.MealStructuredTag.HIGH_FAT in tags) {
        return com.zkcarl.zhitang.data.meal.MealTemplateKind.HIGH_FAT_SLOW
    }
    durationMinutes?.let { minutes ->
        when {
            minutes <= 75 -> return com.zkcarl.zhitang.data.meal.MealTemplateKind.FAST_CARB
            minutes >= 180 -> return com.zkcarl.zhitang.data.meal.MealTemplateKind.HIGH_FAT_SLOW
            else -> Unit
        }
    }
    return com.zkcarl.zhitang.data.meal.MealTemplateKind.infer(grams, proteinGrams, fatGrams)
}

private fun linearProgress(startMillis: Long, durationMinutes: Float, atMillis: Long): Float {
    if (atMillis <= startMillis) return 0f
    val elapsedMinutes = (atMillis - startMillis) / 60_000f
    return (elapsedMinutes / durationMinutes.coerceAtLeast(1f)).coerceIn(0f, 1f)
}

private fun mealProgress(startMillis: Long, durationMinutes: Float, atMillis: Long): Float {
    val x = linearProgress(startMillis, durationMinutes, atMillis)
    return x * x * (3f - 2f * x)
}

private fun cumulativeCurveFraction(points: List<JournalCurvePoint>, doseTimestamp: Long, atMillis: Long): Float {
    if (points.size < 2 || atMillis <= doseTimestamp) return 0f
    val elapsedMinutes = ((atMillis - doseTimestamp) / 60_000f).coerceAtLeast(0f)
    val total = integrateCurve(points, points.last().minute.toFloat())
    if (total <= 0.0001f) return 0f
    return (integrateCurve(points, elapsedMinutes) / total).coerceIn(0f, 1f)
}

private fun integrateCurve(points: List<JournalCurvePoint>, upToMinute: Float): Float {
    if (points.size < 2 || upToMinute <= points.first().minute) return 0f
    var area = 0f
    for (index in 0 until points.lastIndex) {
        val start = points[index]
        val end = points[index + 1]
        if (upToMinute <= start.minute) break
        val segmentEndMinute = minOf(upToMinute, end.minute.toFloat())
        val segmentWidth = segmentEndMinute - start.minute
        if (segmentWidth <= 0f) continue
        val fullWidth = (end.minute - start.minute).coerceAtLeast(1).toFloat()
        val endFraction = ((segmentEndMinute - start.minute) / fullWidth).coerceIn(0f, 1f)
        val segmentEndActivity = start.activity + ((end.activity - start.activity) * endFraction)
        area += ((start.activity + segmentEndActivity) * 0.5f) * segmentWidth
        if (upToMinute <= end.minute) break
    }
    return area
}
