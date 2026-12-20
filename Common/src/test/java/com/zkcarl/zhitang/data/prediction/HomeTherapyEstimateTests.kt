package com.zkcarl.zhitang.data.prediction

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeTherapyEstimateTests {
    private val block = PredictionModelEstimator.SuggestedBlock(
        startMinuteOfDay = 0,
        endMinuteOfDay = PredictionModelProfile.LAST_MINUTE_OF_DAY,
        carbRatioGramsPerUnit = 10f,
        insulinSensitivityMgDlPerUnit = 36f,
        carbAbsorptionGramsPerHour = null,
        mealPairCount = 4,
    )

    @Test
    fun mealEstimateShowsRatioSensitivityAndLongActingBasalRate() {
        val ready = PredictionModelEstimator.Result.Ready(
            tddUnits = 50f,
            daysUsed = 5,
            mealPairs = 4,
            blocks = listOf(block),
            bolusTddUnits = 20f,
            basalTddUnits = 30f,
        )
        val estimate = HomeTherapyEstimate.from(ready, minuteOfDay = 8 * 60, basalProfile = null)
        assertEquals(10f, estimate.carbRatioGramsPerUnit!!, 0f)
        assertEquals(36f, estimate.insulinSensitivityMgDlPerUnit!!, 0f)
        assertEquals(30f, estimate.basalDailyUnits!!, 0.01f)
        assertEquals(1.25f, estimate.basalUnitsPerHour!!, 0.01f)
        assertTrue(estimate.carbRatioFromMeals)
        assertFalse(estimate.basalFromProfile)
    }

    @Test
    fun savedPumpProfileWinsOverLongActingBasalEstimate() {
        val ready = PredictionModelEstimator.Result.Ready(
            tddUnits = 50f,
            daysUsed = 5,
            mealPairs = 0,
            blocks = listOf(block.copy(mealPairCount = 0)),
            bolusTddUnits = 20f,
            basalTddUnits = 30f,
        )
        val profile = BasalProfile.single(0.8f)
        val estimate = HomeTherapyEstimate.from(ready, minuteOfDay = 90, basalProfile = profile)
        assertEquals(0.8f, estimate.basalUnitsPerHour!!, 0.001f)
        assertEquals(19.2f, estimate.basalDailyUnits!!, 0.05f)
        assertTrue(estimate.basalFromProfile)
        assertFalse(estimate.carbRatioFromMeals)
    }

    @Test
    fun glucoseOnlyFitDoesNotPresentUnchangedProfileAsAnEstimate() {
        val glucoseBlock = block.copy(
            mealPairCount = 0,
            carbRatioFromGlucose = false,
            sensitivityFromGlucose = true,
        )
        val ready = PredictionModelEstimator.Result.Ready(
            tddUnits = 0f,
            daysUsed = 0,
            mealPairs = 0,
            blocks = listOf(glucoseBlock),
        )
        val estimate = HomeTherapyEstimate.from(
            ready,
            minuteOfDay = 0,
            basalProfile = null,
        )
        assertNull(estimate.carbRatioGramsPerUnit)
        assertEquals(36f, estimate.insulinSensitivityMgDlPerUnit!!, 0f)
        assertTrue(estimate.sensitivityFromGlucose)
        assertNull(estimate.basalUnitsPerHour)
    }

    @Test
    fun notEnoughInsulinStillShowsSavedBasalProfile() {
        val estimate = HomeTherapyEstimate.from(
            PredictionModelEstimator.Result.NotEnoughInsulin,
            minuteOfDay = 0,
            basalProfile = BasalProfile.single(1f),
        )
        assertNull(estimate.carbRatioGramsPerUnit)
        assertNull(estimate.insulinSensitivityMgDlPerUnit)
        assertEquals(1f, estimate.basalUnitsPerHour!!, 0f)
        assertTrue(estimate.basalFromProfile)
        assertTrue(estimate.hasAnyValue)
        assertEquals(HomeTherapyEstimate.MissingEstimate.RATIOS, estimate.missingEstimate)
    }

    @Test
    fun sameFifteenMinuteBucketReusesTheCachedGlucoseFit() {
        val start = (1_700_000_000_000L / HomeTherapyEstimate.GLUCOSE_FIT_BUCKET_MS) *
            HomeTherapyEstimate.GLUCOSE_FIT_BUCKET_MS
        val bucket = HomeTherapyEstimate.glucoseFitBucket(start)
        assertEquals(bucket, HomeTherapyEstimate.glucoseFitBucket(start + 14 * 60_000L))
        assertEquals(
            bucket + 1,
            HomeTherapyEstimate.glucoseFitBucket(start + 15 * 60_000L),
        )
        assertFalse(
            HomeTherapyEstimate.needsFullRecompute(
                hasCachedResult = true,
                inputsChanged = false,
                cachedHistorySize = 48,
                previousGlucoseBucket = bucket,
                glucoseBucket = bucket,
            ),
        )
        assertTrue(
            HomeTherapyEstimate.needsFullRecompute(
                hasCachedResult = true,
                inputsChanged = false,
                cachedHistorySize = 48,
                previousGlucoseBucket = bucket,
                glucoseBucket = bucket + 1,
            ),
        )
        assertTrue(
            HomeTherapyEstimate.needsFullRecompute(
                hasCachedResult = true,
                inputsChanged = true,
                cachedHistorySize = 48,
                previousGlucoseBucket = bucket,
                glucoseBucket = bucket,
            ),
        )
        assertTrue(
            HomeTherapyEstimate.needsFullRecompute(
                hasCachedResult = false,
                inputsChanged = false,
                cachedHistorySize = 48,
                previousGlucoseBucket = bucket,
                glucoseBucket = bucket,
            ),
        )
        assertTrue(
            HomeTherapyEstimate.needsFullRecompute(
                hasCachedResult = true,
                inputsChanged = false,
                cachedHistorySize = 11,
                previousGlucoseBucket = bucket,
                glucoseBucket = bucket,
            ),
        )
    }

    @Test
    fun emptyEstimateReportsEverythingMissing() {
        assertEquals(
            HomeTherapyEstimate.MissingEstimate.EVERYTHING,
            HomeTherapyEstimate().missingEstimate,
        )
    }

    @Test
    fun missingCarbOrSensitivityIsNamedSeparately() {
        val ready = PredictionModelEstimator.Result.Ready(
            tddUnits = 50f,
            daysUsed = 5,
            mealPairs = 4,
            blocks = listOf(block),
            bolusTddUnits = 20f,
            basalTddUnits = 30f,
        )
        val complete = HomeTherapyEstimate.from(ready, minuteOfDay = 8 * 60, basalProfile = null)
        assertEquals(HomeTherapyEstimate.MissingEstimate.NONE, complete.missingEstimate)
        assertEquals(
            HomeTherapyEstimate.MissingEstimate.CARB,
            complete.copy(carbRatioGramsPerUnit = null).missingEstimate,
        )
        assertEquals(
            HomeTherapyEstimate.MissingEstimate.SENSITIVITY,
            complete.copy(insulinSensitivityMgDlPerUnit = null).missingEstimate,
        )
    }
}
