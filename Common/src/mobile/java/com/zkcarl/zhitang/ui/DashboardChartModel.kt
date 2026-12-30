package com.zkcarl.zhitang.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.GlucoseRangeColors
import com.zkcarl.zhitang.SensorIdentity
import com.zkcarl.zhitang.ui.util.toSharedGlucosePoint

internal const val PREVIEW_WINDOW_DURATION_MS =
    com.zkcarl.zhitang.chart.DashboardChartViewport.PREVIEW_WINDOW_DURATION_MS
internal val PreviewWindowHeight = 58.dp
internal val PreviewWindowOuterPadding = 12.dp

internal data class ChartRangeThresholds(
    val veryLow: Float,
    val low: Float,
    val high: Float,
    val veryHigh: Float
)

internal data class ChartRangePalette(
    val veryLow: Color,
    val low: Color,
    val inRange: Color,
    val high: Color,
    val veryHigh: Color
)

/**
 * Feeds the dashboard's inputs to the shared builder. The chart's points are in
 * display units with the recorded value already converted alongside; the
 * builder's point type is the shared one, so they are mapped once here, per
 * data change, and never per frame.
 */
internal fun buildDashboardChartModel(
    renderData: List<GlucosePoint>,
    peers: List<PeerSensorChartSeries>,
    primarySerial: String?,
    primaryColorArgb: Int,
    viewMode: Int,
    ownership: com.zkcarl.zhitang.chart.MainSensorOwnership,
    hasCalibration: Boolean,
    hideInitialWhenCalibrated: Boolean,
): com.zkcarl.zhitang.chart.HistoryChartModel {
    fun toShared(point: GlucosePoint) = point.toSharedGlucosePoint()
    val primary = primarySerial?.trim()?.takeIf { it.isNotEmpty() }
        ?: renderData.lastOrNull()?.sensorSerial
        ?: return com.zkcarl.zhitang.chart.HistoryChartModel.EMPTY
    val inputs = ArrayList<com.zkcarl.zhitang.chart.HistoryChartModelBuilder.SeriesInput>(peers.size + 1)
    inputs.add(
        com.zkcarl.zhitang.chart.HistoryChartModelBuilder.SeriesInput(
            sensorId = primary,
            isPrimary = true,
            viewMode = viewMode,
            colorArgb = primaryColorArgb,
            points = renderData.map(::toShared),
        )
    )
    peers.forEach { peer ->
        val peerIsRaw = peer.viewMode == 1 || peer.viewMode == 3
        inputs.add(
            com.zkcarl.zhitang.chart.HistoryChartModelBuilder.SeriesInput(
                sensorId = peer.sensorId,
                isPrimary = false,
                viewMode = peer.viewMode,
                colorArgb = peer.color.toArgb(),
                points = peer.points.map(::toShared),
                hasCalibration = com.zkcarl.zhitang.data.calibration.CalibrationManager.hasActiveCalibration(peerIsRaw, peer.sensorId),
            )
        )
    }
    val calibrators = HashMap<Pair<Boolean, String>, com.zkcarl.zhitang.data.calibration.SeriesCalibrator?>()
    val calibration = com.zkcarl.zhitang.chart.HistoryChartModelBuilder.Calibration { base, timestamp, isRaw, sensorId ->
        val calibrator = calibrators.getOrPut(isRaw to sensorId) {
            if (com.zkcarl.zhitang.data.calibration.CalibrationManager.hasActiveCalibration(isRaw, sensorId)) {
                com.zkcarl.zhitang.data.calibration.CalibrationManager.seriesCalibrator(isRaw, sensorId)
            } else {
                null
            }
        } ?: return@Calibration null
        calibrator.calibrate(base, timestamp)
    }
    return com.zkcarl.zhitang.chart.HistoryChartModelBuilder.build(
        inputs, ownership, calibration,
        hasCalibration = hasCalibration,
        hideInitialWhenCalibrated = hideInitialWhenCalibrated,
    )
}

internal data class PeerSensorChartSeries(
    val sensorId: String,
    val viewMode: Int,
    val color: Color,
    val points: List<GlucosePoint>
)

/** The whole data-to-model pipeline, in one place so it can run on any thread. */
internal fun resolveDashboardChart(inputs: ChartResolutionInputs): ChartResolution {
    val renderData = buildSmoothedChartData(
        inputs.safeData, inputs.graphSmoothingMinutes, inputs.graphCollapseMinutes,
        causal = inputs.graphUseCausal, mgdlPerUnit = inputs.graphMgdlPerUnit,
    )
    val peerChartSeries = inputs.multiSensorDisplay.series.mapNotNull { series ->
        if (series.points.size < 2) return@mapNotNull null
        PeerSensorChartSeries(
            sensorId = series.sensorId,
            viewMode = series.viewMode,
            color = Color(series.colorArgb),
            points = buildSmoothedChartData(
                series.points, inputs.graphSmoothingMinutes, inputs.graphCollapseMinutes,
                causal = inputs.graphUseCausal, mgdlPerUnit = inputs.graphMgdlPerUnit,
            )
        )
    }
    val chartModel = buildDashboardChartModel(
        renderData = renderData,
        peers = peerChartSeries,
        primarySerial = inputs.primarySerial,
        primaryColorArgb = inputs.primaryColorArgb,
        viewMode = inputs.viewMode,
        ownership = inputs.mainSensorOwnership,
        hasCalibration = inputs.hasCalibration,
        hideInitialWhenCalibrated = inputs.hideInitialWhenCalibrated,
    )
    chartModel.series.forEach { it.prepareLookups() }
    return ChartResolution(renderData, peerChartSeries, chartModel, inputs)
}

internal fun chartRangeThresholds(
    isMmol: Boolean,
    targetLow: Float,
    targetHigh: Float,
    veryLowThreshold: Float,
    veryHighThreshold: Float
): ChartRangeThresholds {
    val low = targetLow.takeIf { it.isFinite() && it > 0f } ?: GlucoseRangeColors.defaultLow(isMmol)
    val highCandidate = targetHigh.takeIf { it.isFinite() && it > low } ?: GlucoseRangeColors.defaultHigh(isMmol)
    val high = highCandidate.coerceAtLeast(low + 0.1f)
    val veryLow = (veryLowThreshold.takeIf { it.isFinite() && it > 0f } ?: GlucoseRangeColors.defaultVeryLow(isMmol))
        .coerceAtMost(low - 0.1f)
    val veryHigh = (veryHighThreshold.takeIf { it.isFinite() && it > 0f } ?: GlucoseRangeColors.defaultVeryHigh(isMmol))
        .coerceAtLeast(high + 0.1f)
    return ChartRangeThresholds(
        veryLow = veryLow,
        low = low,
        high = high,
        veryHigh = veryHigh
    )
}

internal fun chartRangePalette(
    isDark: Boolean,
    appChartRangeColors: Boolean,
    primaryColor: Color,
    lowTintBase: Color,
    highTintBase: Color
): ChartRangePalette = ChartRangePalette(
    veryLow = Color(GlucoseRangeColors.veryLow(isDark)),
    low = if (appChartRangeColors) Color(GlucoseRangeColors.low(isDark)) else lowTintBase,
    inRange = if (appChartRangeColors) Color(GlucoseRangeColors.inRange(isDark)) else primaryColor,
    high = if (appChartRangeColors) Color(GlucoseRangeColors.high(isDark)) else highTintBase,
    veryHigh = Color(GlucoseRangeColors.veryHigh(isDark))
)

internal fun primaryTracePalette(
    bandPalette: ChartRangePalette,
    isDark: Boolean,
    pickedColor: Color?,
    identityColor: Color,
    identityTintFraction: Float,
    neutralBase: Color,
    lowTintBase: Color,
    highTintBase: Color
): ChartRangePalette {
    if (pickedColor != null) {
        val base = lerp(
            pickedColor,
            neutralBase,
            com.zkcarl.zhitang.SensorVisuals.PRIMARY_TEXT_BLEND,
        )
        return ChartRangePalette(
            veryLow = lerp(base, Color(GlucoseRangeColors.veryLow(isDark)), 0.58f),
            low = lerp(base, lowTintBase, 0.48f),
            inRange = base,
            high = lerp(base, highTintBase, 0.48f),
            veryHigh = lerp(base, Color(GlucoseRangeColors.veryHigh(isDark)), 0.58f),
        )
    }
    if (identityTintFraction <= 0f) return bandPalette
    fun tinted(color: Color): Color = lerp(color, identityColor, identityTintFraction)
    return ChartRangePalette(
        veryLow = tinted(bandPalette.veryLow),
        low = tinted(bandPalette.low),
        inRange = tinted(bandPalette.inRange),
        high = tinted(bandPalette.high),
        veryHigh = tinted(bandPalette.veryHigh),
    )
}

internal fun buildSmoothedChartData(
    points: List<GlucosePoint>,
    smoothingMinutes: Int,
    collapseMinutes: Int,
    causal: Boolean = false,
    mgdlPerUnit: Float = 1f,
): List<GlucosePoint> {
    if (causal && smoothingMinutes > 0) {
        val shared = points.map { it.toSharedGlucosePoint() }
        var rendered = com.zkcarl.zhitang.DataSmoothing.smoothNativePointsCausal(
            shared, smoothingMinutes, false, mgdlPerUnit,
        )
        if (collapseMinutes > 0) {
            rendered = com.zkcarl.zhitang.DataSmoothing.collapsePointsForDisplay(rendered, collapseMinutes)
        }
        val originalByTime = points.associateBy { it.timestamp }
        return rendered.map { src ->
            val original = originalByTime[src.timestamp]
            if (original != null) {
                original.copy(
                    value = src.value,
                    rawValue = src.rawValue,
                    uncertainty = original.uncertainty?.shifted(src.value - original.value),
                )
            } else {
                GlucosePoint(
                    value = src.value,
                    time = "",
                    timestamp = src.timestamp,
                    rawValue = src.rawValue,
                    sensorSerial = src.sensorSerial,
                )
            }
        }
    }
    return com.zkcarl.zhitang.GlucoseSmoothing.smooth(
        points = points,
        smoothingMinutes = smoothingMinutes,
        collapseMinutes = collapseMinutes,
        timestamp = { it.timestamp },
        value = { it.value },
        rawValue = { it.rawValue },
        sensorSerial = { it.sensorSerial },
        sameSensor = SensorIdentity::matches,
        withValues = { point, auto, raw ->
            point.copy(
                value = auto,
                rawValue = raw,
                uncertainty = point.uncertainty?.shifted(auto - point.value),
            )
        }
    )
}

/** The whole timeline's first and last reading, for a chart handed only a window of it. */
data class ChartDataBounds(val earliestMs: Long, val latestMs: Long)

data class ChartViewportSnapshot(
    val startMillis: Long,
    val endMillis: Long,
    val visiblePoints: List<GlucosePoint>,
    val selectedPoint: GlucosePoint?
)

/**
 * Where the chart draws the tapped time's dot, on screen, for the journal menu to grow from. It
 * follows the dot through scrolling and panning, and keeps its last place once the dot goes,
 * so the menu can close where it was.
 */
@Stable
class ChartActionAnchor {
    var dotOnScreen by mutableStateOf<Offset?>(null)
        internal set
    var ceilingOnScreen by mutableStateOf(0f)
        internal set
    var floorOnScreen by mutableStateOf(0f)
        internal set
    var opensLeft by mutableStateOf(false)
        internal set
    var heldFinger by mutableStateOf<HeldFinger?>(null)
        internal set
}

@Immutable
data class HeldFinger(val onScreen: Offset, val lifted: Boolean)

data class ChartTimelineTapSuggestion(
    val timestamp: Long,
    val suggestedDisplayGlucose: Float? = null,
    val normalizedYFraction: Float? = null,
    val forceMenu: Boolean = false
)

internal fun List<GlucosePoint>.sliceByTimestampRange(startMillis: Long, endMillis: Long): List<GlucosePoint> {
    if (isEmpty()) return emptyList()
    val startIndex = binarySearchBy(startMillis) { it.timestamp }
        .let { if (it >= 0) it else (-it - 1).coerceAtLeast(0) }
    val endInsertionPoint = binarySearchBy(endMillis) { it.timestamp }
        .let { if (it >= 0) it + 1 else (-it - 1) }
        .coerceAtMost(size)
    if (startIndex >= endInsertionPoint) return emptyList()
    return subList(startIndex, endInsertionPoint)
}