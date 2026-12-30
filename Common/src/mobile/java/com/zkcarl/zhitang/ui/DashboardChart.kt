package com.zkcarl.zhitang.ui

import com.zkcarl.zhitang.ui.theme.AppRadii
import com.zkcarl.zhitang.ui.theme.ShapesV3
import com.zkcarl.zhitang.ui.theme.paperButtonShapes
import com.zkcarl.zhitang.ui.theme.paperIconButtonShapes
import com.zkcarl.zhitang.ui.theme.rememberV3WindowBackdropBlur
import com.zkcarl.zhitang.ui.theme.v3FloatingGlass
import com.zkcarl.zhitang.ui.theme.v3SheetContainerColor
import com.zkcarl.zhitang.ui.util.paperReveal

import com.zkcarl.zhitang.ui.components.IconButtonTooltip
import com.zkcarl.zhitang.ui.util.toSharedGlucosePoint
import com.zkcarl.zhitang.chart.coerceChartYToDrawableRange
import com.zkcarl.zhitang.chart.firstIndexAfter
import com.zkcarl.zhitang.chart.firstIndexAtOrAfter
import com.zkcarl.zhitang.chart.previewCenterTimeContainingViewport
import com.zkcarl.zhitang.chart.previewCenterTimeForWindowEnd
import androidx.compose.material3.ButtonDefaults
import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.view.HapticFeedbackConstants
import android.os.Vibrator
import android.os.VibrationEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.contentColorFor
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Badge
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import com.zkcarl.zhitang.ui.theme.AppSpace
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.Stable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Job
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.zkcarl.zhitang.GlucoseRangeColors
import com.zkcarl.zhitang.SensorIdentity
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.DataSmoothing
import com.zkcarl.zhitang.data.journal.JournalActiveInsulinSummary
import com.zkcarl.zhitang.data.journal.JournalChartMarker
import com.zkcarl.zhitang.data.journal.JournalCurveEvidence
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.data.prediction.GlucosePredictionPoint
import com.zkcarl.zhitang.data.prediction.GlucosePredictionSeries
import com.zkcarl.zhitang.data.prediction.GlucosePredictionSeriesKind
import com.zkcarl.zhitang.data.prediction.StateDoseHint
import com.zkcarl.zhitang.data.prediction.StateDoseHintKind
import com.zkcarl.zhitang.ui.getDisplayValues
import com.zkcarl.zhitang.ui.journal.journalMarkerAmountText
import com.zkcarl.zhitang.ui.util.ExpressiveMotion
import com.zkcarl.zhitang.GlucoseValueTone
import com.zkcarl.zhitang.ui.util.GlucoseFormatter
import com.zkcarl.zhitang.ui.viewmodel.SensorColors
import java.text.NumberFormat
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt
import com.zkcarl.zhitang.ui.symbols.Symbols

private const val PREVIEW_WINDOW_MODE_EXPANDED_ONLY = 0
private const val PREVIEW_WINDOW_MODE_ALWAYS = 1
private const val PREVIEW_WINDOW_MODE_NEVER = 2
private const val ACTIVE_INSULIN_MAX_WIDTH_FRACTION = 0.46f
private const val ACTIVE_INSULIN_EXPANDED_MAX_WIDTH_FRACTION = 0.58f
// The insulin band's top edge is the main line. A dose's chip connector and each dose's own
// curve are secondary: thin and subdued like the chip's outline, so they never compete with it.
private const val INSULIN_EDGE_ALPHA = 0.6f
private const val INSULIN_EDGE_WIDTH_DP = 1.5f
private const val INSULIN_SECONDARY_LINE_ALPHA = 0.3f
private const val INSULIN_SECONDARY_LINE_WIDTH_DP = 1f
private const val ARTIFACT_NOTICE_PROBABILITY = 0.25f

/** Below this confidence the tooltip says so rather than leaving the wide band unexplained. */
private const val LOW_CONFIDENCE_NOTICE = 0.45f

/** A peer's row in the scrub tooltip: its smoothed point, and what its line drew there when that is not the point's own value. */
private class TooltipPeerRow(
    val viewMode: Int,
    val color: Color,
    val point: GlucosePoint,
    val calibratedValue: Float?,
)

@Composable
fun DashboardChartSection(
    modifier: Modifier,
    glucoseHistory: List<GlucosePoint>,
    multiSensorDisplay: MultiSensorDisplayData = MultiSensorDisplayData.EMPTY,
    primarySensorId: String? = null,
    mainSensorOwnership: com.zkcarl.zhitang.chart.MainSensorOwnership = com.zkcarl.zhitang.chart.MainSensorOwnership.NONE,
    peerPredictionSeries: Map<String, List<GlucosePredictionSeries>> = emptyMap(),
    journalMarkers: List<JournalChartMarker> = emptyList(),
    activeInsulinSummary: JournalActiveInsulinSummary? = null,
    activeCarbsGrams: Float? = null,
    stateDoseHint: StateDoseHint? = null,
    activeInsulinFromRemote: Boolean = false,
    showEiob: Boolean = true,
    appChartRangeColors: Boolean = false,
    predictionPoints: List<GlucosePredictionPoint> = emptyList(),
    predictionSeries: List<GlucosePredictionSeries> = emptyList(),
    graphSmoothingMinutes: Int = 0,
    graphCollapseMinutes: Int = 0,
    previewWindowMode: Int = 0,
    graphLow: Float,
    graphHigh: Float,
    targetLow: Float,
    targetHigh: Float,
    unit: String,
    veryLowThreshold: Float = GlucoseRangeColors.defaultVeryLow(GlucoseFormatter.isMmol(unit)),
    veryHighThreshold: Float = GlucoseRangeColors.defaultVeryHigh(GlucoseFormatter.isMmol(unit)),
    viewMode: Int,
    onTimeRangeSelected: (TimeRange) -> Unit,
    selectedTimeRange: TimeRange,
    isExpanded: Boolean = false,
    expandedProgress: Float = if (isExpanded) 1f else 0f,
    expandedUnderlayBottom: androidx.compose.ui.unit.Dp = 116.dp,
    onToggleExpanded: (() -> Unit)? = null,
    calibrations: List<com.zkcarl.zhitang.data.calibration.CalibrationEntity> = emptyList(),
    onPointClick: ((GlucosePoint) -> Unit)? = null,
    onCalibrationClick: ((com.zkcarl.zhitang.data.calibration.CalibrationEntity) -> Unit)? = null,
    onTimelineTap: ((ChartTimelineTapSuggestion) -> Unit)? = null,
    journalActionTimestamp: Long? = null,
    journalActionDisplayValue: Float? = null,
    journalActionAnchor: ChartActionAnchor? = null,
    onDismissJournalAction: (() -> Unit)? = null,
    onJournalMarkerClick: ((Long) -> Unit)? = null,
    chartBoostProgress: Float = 0f,
    resetToLatestOnResume: Boolean = true,
    onViewportSnapshotChanged: ((ChartViewportSnapshot) -> Unit)? = null,
    dataBounds: ChartDataBounds? = null,
    onVisibleRangeChanged: ((startMs: Long, endMs: Long) -> Unit)? = null,
    /**
     * How far the expanded chart's grid carries on above and below its own bounds, behind
     * whatever the host draws over it. The plot window does not move: no reading is ever
     * placed where a card could cover it. Zero keeps the chart inside its box.
     */
    backdropBleed: androidx.compose.ui.unit.Dp = 0.dp,
    /**
     * The host's side margin. With the backdrop showing, the chart has no visible edge of
     * its own, so its top-end date label lines up with the host's cards instead.
     */
    backdropContentInset: androidx.compose.ui.unit.Dp = 16.dp,
    /**
     * A control on the plot's header line, after the IOB pill (the voice readings switch).
     * Told to be compact when the IOB pill shares the line.
     */
    headerAccessory: (@Composable (compact: Boolean) -> Unit)? = null,
    healthConnectActivity: Boolean = false,
    heartRateView: HeartRateChartView = HeartRateChartView.OFF,
    restingHeartRateEnabled: Boolean = false,
    healthConnectExerciseEntries: List<com.zkcarl.zhitang.data.journal.JournalEntry> = emptyList()
) {
    val hcContext = LocalContext.current
    val resolvedHealthConnectActivity = healthConnectActivity ||
        com.zkcarl.zhitang.HealthConnectActivitySync.isEnabled(hcContext)
    val resolvedHeartRateView = if (heartRateView != HeartRateChartView.OFF) {
        heartRateView
    } else {
        HeartRateChartView.fromStorage(
            hcContext.getSharedPreferences("com.zkcarl.zhitang_preferences", android.content.Context.MODE_PRIVATE)
                .getString("dashboard_chart_heart_rate_view", null)
        )
    }
    val resolvedRestingHeartRate = restingHeartRateEnabled ||
        com.zkcarl.zhitang.HealthConnectActivitySync.isRestingHeartRateEnabled(hcContext)
    val chartContent: @Composable () -> Unit = {
        Column(modifier = Modifier.padding(bottom = 0.dp)) {
             Box(modifier = Modifier.weight(1f)) {
                // Always composed: the grid, the target band and the range picker do not depend on
                // readings, so they stay up while history loads and with no sensor at all. The
                // viewport moves to the live edge when the first data arrives.
                InteractiveGlucoseChart(
                    fullData = glucoseHistory,
                    primarySensorId = primarySensorId,
                    dataBounds = dataBounds,
                    onVisibleRangeChanged = onVisibleRangeChanged,
                    multiSensorDisplay = multiSensorDisplay,
                    mainSensorOwnership = mainSensorOwnership,
                    peerPredictionSeries = peerPredictionSeries,
                    journalMarkers = journalMarkers,
                    activeInsulinSummary = activeInsulinSummary,
                    activeCarbsGrams = activeCarbsGrams,
                    stateDoseHint = stateDoseHint,
                    activeInsulinFromRemote = activeInsulinFromRemote,
                    showEiob = showEiob,
                    appChartRangeColors = appChartRangeColors,
                    predictionPoints = predictionPoints,
                    predictionSeries = predictionSeries,
                    graphSmoothingMinutes = graphSmoothingMinutes,
                    graphCollapseMinutes = graphCollapseMinutes,
                    previewWindowMode = previewWindowMode,
                    graphLow = graphLow,
                    graphHigh = graphHigh,
                    targetLow = targetLow,
                    targetHigh = targetHigh,
                    veryLowThreshold = veryLowThreshold,
                    veryHighThreshold = veryHighThreshold,
                    unit = unit,
                    viewMode = viewMode,
                    calibrations = calibrations,
                    onTimeRangeSelected = onTimeRangeSelected,
                    selectedTimeRange = selectedTimeRange,
                    isExpanded = isExpanded,
                    expandedProgress = expandedProgress,
                    expandedUnderlayBottom = expandedUnderlayBottom,
                    onToggleExpanded = onToggleExpanded,
                    onPointClick = onPointClick,
                    onCalibrationClick = onCalibrationClick,
                    onTimelineTap = onTimelineTap,
                    journalActionTimestamp = journalActionTimestamp,
                    journalActionDisplayValue = journalActionDisplayValue,
                    journalActionAnchor = journalActionAnchor,
                    onDismissJournalAction = onDismissJournalAction,
                    onJournalMarkerClick = onJournalMarkerClick,
                    chartBoostProgress = chartBoostProgress,
                    resetToLatestOnResume = resetToLatestOnResume,
                    onViewportSnapshotChanged = onViewportSnapshotChanged,
                    backdropBleed = backdropBleed,
                    backdropContentInset = backdropContentInset,
                    headerAccessory = headerAccessory,
                    healthConnectActivity = resolvedHealthConnectActivity,
                    heartRateView = resolvedHeartRateView,
                    restingHeartRateEnabled = resolvedRestingHeartRate,
                    healthConnectExerciseEntries = healthConnectExerciseEntries
                )
                }
        }
    }
    val safeExpandedProgress = expandedProgress.coerceIn(0f, 1f)
    // No dead zone: the 6% one meant the colour and the corner radius sat still while
    // the card was already pulling in from the edges, so the shape led the paint.
    val collapseVisualProgress = 1f - safeExpandedProgress
    val containerColor = androidx.compose.ui.graphics.lerp(
        MaterialTheme.colorScheme.background,
        MaterialTheme.colorScheme.surfaceContainerHigh,
        collapseVisualProgress
    )
    val cornerRadius = (16.dp * collapseVisualProgress).coerceAtLeast(0.dp)
    val density = LocalDensity.current
    // The card is painted at its own bounds; only the clip reaches past them, by the
    // backdrop's share of the bleed, so the grid that carries on behind the hero and the
    // readings is let through while expanded and drawn back into the card as it forms.
    val clipShape = with(density) {
        ChartBleedClipShape(
            cornerRadiusPx = cornerRadius.toPx(),
            bleedPx = backdropBleed.toPx() * chartBackdropProgress(safeExpandedProgress)
        )
    }
    Surface(
        modifier = modifier.background(containerColor, RoundedCornerShape(cornerRadius)),
        shape = clipShape,
        color = Color.Transparent,
        contentColor = contentColorFor(containerColor),
        // Deliberately no tonalElevation. Material's Surface only applies it when the
        // colour is exactly colorScheme.surface, so with a lerped colour it switches on
        // and off at whichever endpoint happens to match in the current scheme — a tint
        // that pops at the end of the animation in some themes and never appears in
        // others. surfaceContainerHigh is already the elevated tone, so the lerp alone
        // carries the intent.
        shadowElevation = 0.dp
    ) {
        chartContent()
    }
}

/**
 * How much of the backdrop bleed shows at [expandedProgress]. Squared so the grid outside
 * the card is all but gone by the time the card has visibly formed, instead of hanging off
 * its edges for the whole collapse.
 */
internal fun chartBackdropProgress(expandedProgress: Float): Float {
    val progress = expandedProgress.coerceIn(0f, 1f)
    return progress * progress
}

/** The chart card's clip: its rounded bounds, stretched vertically by [bleedPx]. */
private data class ChartBleedClipShape(
    private val cornerRadiusPx: Float,
    private val bleedPx: Float
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val bounds = Rect(0f, -bleedPx, size.width, size.height + bleedPx)
        return if (cornerRadiusPx <= 0f) {
            Outline.Rectangle(bounds)
        } else {
            Outline.Rounded(RoundRect(bounds, CornerRadius(cornerRadiusPx)))
        }
    }
}

/** Marks the chart's plot area, which is composed whether or not there are readings. */
internal const val GLUCOSE_CHART_PLOT_TAG = "glucose_chart_plot"

/** Collapsed home chart: keep axis labels readable while cutting unused plot inset. */
internal val ChartBottomAxisHeight = 24.dp
internal val ChartYLabelStart = 8.dp
internal val ChartExpandedRightPadding = 8.dp
internal val ChartAxisLabelBaselineInset = 8.dp

@Composable
fun InteractiveGlucoseChart(
    fullData: List<GlucosePoint>,
    multiSensorDisplay: MultiSensorDisplayData = MultiSensorDisplayData.EMPTY,
    primarySensorId: String? = null,
    mainSensorOwnership: com.zkcarl.zhitang.chart.MainSensorOwnership = com.zkcarl.zhitang.chart.MainSensorOwnership.NONE,
    peerPredictionSeries: Map<String, List<GlucosePredictionSeries>> = emptyMap(),
    journalMarkers: List<JournalChartMarker> = emptyList(),
    activeInsulinSummary: JournalActiveInsulinSummary? = null,
    activeCarbsGrams: Float? = null,
    stateDoseHint: StateDoseHint? = null,
    activeInsulinFromRemote: Boolean = false,
    showEiob: Boolean = true,
    appChartRangeColors: Boolean = false,
    predictionPoints: List<GlucosePredictionPoint> = emptyList(),
    predictionSeries: List<GlucosePredictionSeries> = emptyList(),
    graphSmoothingMinutes: Int = 0,
    graphCollapseMinutes: Int = 0,
    previewWindowMode: Int = 0,
    graphLow: Float,
    graphHigh: Float,
    targetLow: Float,
    targetHigh: Float,
    unit: String,
    veryLowThreshold: Float = GlucoseRangeColors.defaultVeryLow(GlucoseFormatter.isMmol(unit)),
    veryHighThreshold: Float = GlucoseRangeColors.defaultVeryHigh(GlucoseFormatter.isMmol(unit)),
    viewMode: Int = 0,
    calibrations: List<com.zkcarl.zhitang.data.calibration.CalibrationEntity> = emptyList(),
    onDateSelected: (Long) -> Unit = {},
    onTimeRangeSelected: ((TimeRange) -> Unit)? = null,
    selectedTimeRange: TimeRange? = null,
    isExpanded: Boolean = false,
    expandedProgress: Float = if (isExpanded) 1f else 0f,
    expandedUnderlayBottom: androidx.compose.ui.unit.Dp = 116.dp,
    onToggleExpanded: (() -> Unit)? = null,
    onPointClick: ((GlucosePoint) -> Unit)? = null,
    onCalibrationClick: ((com.zkcarl.zhitang.data.calibration.CalibrationEntity) -> Unit)? = null,
    onTimelineTap: ((ChartTimelineTapSuggestion) -> Unit)? = null,
    journalActionTimestamp: Long? = null,
    journalActionDisplayValue: Float? = null,
    journalActionAnchor: ChartActionAnchor? = null,
    onDismissJournalAction: (() -> Unit)? = null,
    onJournalMarkerClick: ((Long) -> Unit)? = null,
    chartBoostProgress: Float = 0f,
    resetToLatestOnResume: Boolean = true,
    onViewportSnapshotChanged: ((ChartViewportSnapshot) -> Unit)? = null,
    /**
     * Where the whole timeline begins and ends, when [fullData] is only the
     * stretch of it on screen. Without it the ends of the list are taken to be
     * the ends of the data, which is what every caller that still passes the
     * whole list gets.
     */
    dataBounds: ChartDataBounds? = null,
    /** Reports the viewport as it moves, so the owner of [fullData] can load around it. */
    onVisibleRangeChanged: ((startMs: Long, endMs: Long) -> Unit)? = null,
    /** See [DashboardChartSection]'s parameters of the same names. */
    backdropBleed: androidx.compose.ui.unit.Dp = 0.dp,
    backdropContentInset: androidx.compose.ui.unit.Dp = 16.dp,
    headerAccessory: (@Composable (compact: Boolean) -> Unit)? = null,
    healthConnectActivity: Boolean = false,
    heartRateView: HeartRateChartView = HeartRateChartView.OFF,
    restingHeartRateEnabled: Boolean = false,
    healthConnectExerciseEntries: List<com.zkcarl.zhitang.data.journal.JournalEntry> = emptyList()
) {
    // --- THEME & PAINTS ---
    val isDark = com.zkcarl.zhitang.ui.isAppInDarkTheme()
    // Observe the glucose palette so target band / band tints recompute live
    // when the user switches presets or edits a band colour (no restart).
    val glucosePaletteRevision = GlucosePaletteState.revision
    // User requested stronger dark mode lines ("oddly pale").
    // Standard M3 dark primary is pastel. We use a more saturated blue for data.
    val primaryColor = MaterialTheme.colorScheme.primary
    val cgmLineColor = com.zkcarl.zhitang.ui.chart.ChartLayerStyles
        .of(com.zkcarl.zhitang.ui.chart.ChartLayerKind.CALIBRATED_CGM).color(isDark)
    val mealAssistColor = com.zkcarl.zhitang.ui.chart.ChartLayerStyles
        .of(com.zkcarl.zhitang.ui.chart.ChartLayerKind.MEAL_ASSIST).color(isDark)
    // Axis / secondary marks: full onSurfaceVariant (already AA); avoid crushing alpha on labels.
    val secondaryColor = MaterialTheme.colorScheme.onSurfaceVariant
    val tertiaryColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    val pointColor = MaterialTheme.colorScheme.onSurface
    // Grid stays subordinate to the CGM stroke (HIG charts.md › Axes) but readable enough to estimate.
    val gridColor = MaterialTheme.colorScheme.onSurface.copy(alpha = com.zkcarl.zhitang.ui.theme.ChartV2.gridAlpha)
    // Target band: soft reference only; dark needs less wash so the CGM stroke wins.
    val targetBandColor =
        Color(GlucoseRangeColors.targetBackground(isDark)).copy(alpha = if (isDark) 0.10f else 0.14f)
    val hoverLineColor = MaterialTheme.colorScheme.onSurfaceVariant
    val minMaxLineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f)
    // Axis labels were android.graphics.Color.GRAY and the min/max labels DKGRAY, which is
    // near-invisible on a dark surface. Theme roles instead: quiet for the axis, full
    // contrast for the min/max values that are actually being called out.
    val axisTextColorArgb = MaterialTheme.colorScheme.onSurfaceVariant.toArgb()
    val indicatorTextColorArgb = MaterialTheme.colorScheme.onSurface.toArgb()
    val safeExpandedProgress = expandedProgress.coerceIn(0f, 1f)
    val chartUnderlayBottomDp = expandedUnderlayBottom * safeExpandedProgress
    val chartUnderlayBottomPx = with(LocalDensity.current) { chartUnderlayBottomDp.toPx() }
    val chartUnderlayBottomIntPx = with(LocalDensity.current) { chartUnderlayBottomDp.roundToPx() }
    val previewRevealProgress = when (previewWindowMode) {
        PREVIEW_WINDOW_MODE_ALWAYS -> 1f
        PREVIEW_WINDOW_MODE_NEVER -> 0f
        else -> chartBoostProgress.coerceIn(0f, 1f)
    }
    val previewWindowReservedDp = 72.dp * previewRevealProgress
    val previewWindowReservedPx = with(LocalDensity.current) { previewWindowReservedDp.toPx() }
    val previewWindowReservedIntPx = with(LocalDensity.current) { previewWindowReservedDp.roundToPx() }
    val labelsLiftPx = with(LocalDensity.current) { (4.dp * safeExpandedProgress).toPx() }
    // H5: one grid step under the plot so axis ticks clear the curve without crowding the six cells.
    val chartPlotBottomGapPx = with(LocalDensity.current) { (8.dp * safeExpandedProgress).toPx() }
    val bottomAxisHeightPx = with(LocalDensity.current) { ChartBottomAxisHeight.toPx() }
    // The grid that carries on past the chart's top and bottom edges when expanded. It is
    // drawn at full extent and faded, while the host's clip pulls the extent itself in.
    val backdropBleedPx = with(LocalDensity.current) { backdropBleed.toPx() }
    val backdropAlpha = if (backdropBleedPx > 0f) chartBackdropProgress(safeExpandedProgress) else 0f
    // How far the range picker reaches below the plot, written by the layout below and
    // read only while drawing, so a picker that changes height costs a redraw, not a
    // recomposition.
    val pickerOverhangPx = remember { mutableFloatStateOf(0f) }
    val axisLabelBackgroundColor = androidx.compose.ui.graphics.lerp(
        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
        safeExpandedProgress
    )

    val TirLowColor = Color(GlucoseRangeColors.low(isDark))
    val TirHighColor = Color(GlucoseRangeColors.high(isDark))

    // Using the "High" color for the generic high tint base, and "Low" for low tint base
    // Adjusting alpha for visibility on graph background
    val lowOutOfRangeTintBase = TirLowColor
    val highOutOfRangeTintBase = TirHighColor
    // Resolved once for the trace and the preview strip below it.
    val chartBandPalette = remember(
        isDark,
        appChartRangeColors,
        primaryColor,
        lowOutOfRangeTintBase,
        highOutOfRangeTintBase,
        glucosePaletteRevision
    ) {
        chartRangePalette(
            isDark,
            appChartRangeColors,
            primaryColor,
            lowOutOfRangeTintBase,
            highOutOfRangeTintBase
        )
    }
    // Neutral target for desaturating peer (secondary sensor) traces — theme
    // token so it adapts to light/dark and dynamic color.
    val peerNeutralBase = MaterialTheme.colorScheme.onSurfaceVariant


    val context = LocalContext.current
    val graphUseCausal = remember(context) { com.zkcarl.zhitang.DataSmoothing.useCausalFilter(context) }
    val graphMgdlPerUnit = if (GlucoseFormatter.isMmol(unit)) GlucoseFormatter.MGDL_PER_MMOL else 1f
    // 1. Get Vibrator & Check Capabilities ONCE (Performance)
    val hapticsConfig = remember(context) {
        val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            context.getSystemService(Vibrator::class.java)
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        // Check if the device has an advanced haptic engine (Linear Resonant Actuator)
        // primitive_low_tick is the best proxy for "High Quality Motor"
        val hasCrispHaptics = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            vib?.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK) == true
        } else {
            false
        }

        Triple(vib, hasCrispHaptics, context)
    }

    val (vibrator, hasCrispHaptics, _) = hapticsConfig

    // 2. Throttling State
    // We store the last time we ACTUALLY vibrated to prevent "buzzing"
    var lastHapticExecutionTime by remember { mutableLongStateOf(0L) }


    val view = LocalView.current
    val density = context.resources.displayMetrics.density
    val dashboardPrefs = remember(context) {
        context.getSharedPreferences("com.zkcarl.zhitang_preferences", Context.MODE_PRIVATE)
    }
    var scrubValueLabelOffsetDp by rememberSaveable {
        mutableFloatStateOf(dashboardPrefs.getFloat("dashboard_scrub_value_label_offset_dp", 48f))
    }
    var scrubTimeLabelOffsetDp by rememberSaveable {
        mutableFloatStateOf(dashboardPrefs.getFloat("dashboard_scrub_time_label_offset_dp", 2f))
    }
    var isAdjustingScrubLabel by remember { mutableStateOf(false) }
    
    val graphFont = remember(context) {
        ResourcesCompat.getFont(context, R.font.ibm_plex_sans_var)
    }
    val graphFontBold = remember(graphFont) {
        if (graphFont != null) android.graphics.Typeface.create(graphFont, android.graphics.Typeface.BOLD) else android.graphics.Typeface.DEFAULT_BOLD
    }

    // Paints
    // In sp, so the axis follows the system font size like every other label (it was a fixed
    // 10dp); 11sp is the smallest step of the M3 type scale.
    val axisLabelTextPx = with(LocalDensity.current) { 11.sp.toPx() }
    val axisTextPaint = remember(graphFont, axisLabelTextPx) {
        android.graphics.Paint().apply {
            color = android.graphics.Color.GRAY
            textSize = axisLabelTextPx
            textAlign = android.graphics.Paint.Align.LEFT
            typeface = graphFont
        }
    }
    val xTextPaint = remember(graphFont, axisLabelTextPx) {
        android.graphics.Paint().apply {
            color = android.graphics.Color.GRAY
            textSize = axisLabelTextPx
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = graphFont
        }
    }


    // --- ONE-TIME INIT ---
    // Ensure Fast Random Access for the drawing loop (critical for performance)
    val safeData = remember(fullData) {
        if (fullData is java.util.RandomAccess) fullData else ArrayList(fullData)
    }
    val inputPrimarySerial = fullData.lastOrNull()?.sensorSerial
    val inputPrimaryIdentityColor = remember(inputPrimarySerial) {
        val logical = SensorIdentity.resolveAppSensorId(inputPrimarySerial) ?: inputPrimarySerial
        SensorColors.getColor(logical.orEmpty())
    }
    // A colour the user picked for a sensor replaces the range colouring of its own trace.
    // Automatic (hash-assigned) colours deliberately do not, or every trace would lose the
    // low/high banding by default.
    val calibrationRevision by com.zkcarl.zhitang.data.calibration.CalibrationManager.revision.collectAsStateWithLifecycle()
    val calibrateFromJournal by com.zkcarl.zhitang.data.calibration.CalibrationManager.calibrateFromJournal.collectAsStateWithLifecycle()
    val isRawModeChart = viewMode == 1 || viewMode == 3
    // A fact, not a decision: whether a calibration applies to the primary lane.
    val inputHasCalibration = remember(calibrationRevision, isRawModeChart, inputPrimarySerial) {
        com.zkcarl.zhitang.data.calibration.CalibrationManager.hasActiveCalibration(isRawModeChart, inputPrimarySerial)
    }
    // The preference applies to every calibrated series, including peers when
    // the current primary has no calibration of its own.
    val hideInitialWhenCalibrated by
        com.zkcarl.zhitang.data.calibration.CalibrationManager.hideChartSourceWhenCalibrated.collectAsStateWithLifecycle()

    // The resolved chart. Every decision — the value each point draws, who is
    // main at each minute, which lanes exist, where runs break — is made here,
    // once, by the same builder the notification uses. Everything below paints
    // what this says; nothing below decides.
    //
    // Resolved off the main thread once the chart is up: smoothing and the
    // builder are each a pass over the whole timeline, and the timeline is the
    // whole store. See rememberChartResolution.
    val resolutionInputs = remember(
        safeData, multiSensorDisplay, graphSmoothingMinutes, graphCollapseMinutes,
        mainSensorOwnership, calibrationRevision, viewMode, inputHasCalibration,
        hideInitialWhenCalibrated, inputPrimarySerial, inputPrimaryIdentityColor,
        graphUseCausal, graphMgdlPerUnit,
    ) {
        ChartResolutionInputs(
            safeData = safeData,
            multiSensorDisplay = multiSensorDisplay,
            graphSmoothingMinutes = graphSmoothingMinutes,
            graphCollapseMinutes = graphCollapseMinutes,
            mainSensorOwnership = mainSensorOwnership,
            calibrationRevision = calibrationRevision,
            viewMode = viewMode,
            hasCalibration = inputHasCalibration,
            hideInitialWhenCalibrated = hideInitialWhenCalibrated,
            primarySerial = inputPrimarySerial,
            primaryColorArgb = inputPrimaryIdentityColor.toArgb(),
            graphUseCausal = graphUseCausal,
            graphMgdlPerUnit = graphMgdlPerUnit,
        )
    }
    val resolution = rememberChartResolution(resolutionInputs, ::resolveDashboardChart)
    val renderData = resolution.renderData
    val peerChartSeries = resolution.peerChartSeries
    val chartModel = resolution.chartModel
    val renderedInputs = resolution.inputs ?: resolutionInputs
    val primarySerial = renderedInputs.primarySerial
    val primaryIdentityColor = Color(renderedInputs.primaryColorArgb)
    val primaryPickedColor = com.zkcarl.zhitang.SensorVisuals.colorOverrideArgb(primarySerial)?.let { Color(it) }
    // The five colours the main trace is stroked with, after its sensor's colour
    // is applied. Resolved once so the preview strip under the chart paints the
    // same trace: it used to take the untinted band palette, so a picked colour
    // (or the multi-sensor identity tint) showed on the chart but not in the strip.
    val primaryTracePalette = remember(
        chartBandPalette,
        peerChartSeries.isNotEmpty(),
        primaryIdentityColor,
        primaryPickedColor,
        peerNeutralBase,
        lowOutOfRangeTintBase,
        highOutOfRangeTintBase,
        isDark,
        glucosePaletteRevision
    ) {
        primaryTracePalette(
            bandPalette = chartBandPalette,
            isDark = isDark,
            pickedColor = primaryPickedColor,
            identityColor = primaryIdentityColor,
            // Multi-sensor: the primary trace carries a subtle identity tint so
            // it pairs with its (tinted) values, like the peer traces do.
            identityTintFraction = if (peerChartSeries.isNotEmpty()) 0.22f else 0f,
            neutralBase = peerNeutralBase,
            lowTintBase = lowOutOfRangeTintBase,
            highTintBase = highOutOfRangeTintBase
        )
    }
    val hasCalibration = renderedInputs.hasCalibration
    val renderViewMode = renderedInputs.viewMode
    // Whether a calibration applies to each peer's own lane: the tooltip leads
    // with the calibrated number exactly as it does for the primary.
    val peerHasCalibration = remember(renderedInputs.calibrationRevision, peerChartSeries) {
        peerChartSeries.associate { peer ->
            val peerIsRaw = peer.viewMode == 1 || peer.viewMode == 3
            peer.sensorId to com.zkcarl.zhitang.data.calibration.CalibrationManager.hasActiveCalibration(peerIsRaw, peer.sensorId)
        }
    }
    val interactionData = remember(renderedInputs, renderData) {
        if (renderedInputs.graphSmoothingMinutes > 0 || renderedInputs.graphCollapseMinutes > 0) renderData else renderedInputs.safeData
    }
    val calibrationIsRawMode = renderViewMode == 1 || renderViewMode == 3
    val visibleCalibrations = remember(
        calibrationRevision,
        calibrationIsRawMode,
        primarySerial,
        calibrateFromJournal
    ) {
        if (calibrateFromJournal) {
            emptyList()
        } else {
            com.zkcarl.zhitang.data.calibration.CalibrationManager.getVisibleCalibrations(
                calibrationIsRawMode,
                primarySerial
            )
        }
    }

    // --- FORMATTERS & TOOLS (Hoisted for Performance) ---
    val cal = remember { java.util.Calendar.getInstance() }
    val formatDate = remember { java.text.SimpleDateFormat("EEE dd", java.util.Locale.getDefault()) }

    // Reusable objects to avoid allocation on every frame
    // The ribbon is a display preference, and it is also gated on the data
    // actually carrying intervals: after switching away from Adaptive V2 the
    // stored bands are cleared, so a chart holding a stale list must not keep
    // drawing them. Observe the preference directly so a display-only toggle
    // does not need a data refresh to update the chart and its details.
    val uncertaintyRibbonEnabled = rememberUncertaintyRibbonEnabled()

    val uncertaintyRibbonPaths = remember { GlucoseUncertaintyRibbon.Paths() }
    val uncertaintyRuns = remember(chartModel, uncertaintyRibbonEnabled) {
        if (!uncertaintyRibbonEnabled) emptyList() else chartModel.series.flatMap { series ->
            (series.runs + series.secondaryLanes
                .filter { it.kind == com.zkcarl.zhitang.chart.ChartLaneKind.AUTO }.flatMap { it.runs })
                .map { run -> series to run }
        }
    }
    val scratch = remember { ChartCanvasScratch() }
    val reusablePath = scratch.path
    val reusableDemotedPath = scratch.demotedPath
    val reusablePeerPath = scratch.peerPath
    val reusableRawPath = scratch.rawPath
    val reusableAutoPath = scratch.autoPath
    val reusableFillPath = scratch.fillPath
    val reusablePathMeasure = scratch.pathMeasure
    val reusablePosStart = scratch.posStart
    val reusablePosEnd = scratch.posEnd
    val reusableFillColors = scratch.fillColors
    val reusableDate = remember { java.util.Date() }

    // Hoist intervals array to avoid allocation in Canvas loop
    val gridIntervals = remember {
        longArrayOf(
            5 * 60 * 1000L,      // 5m
            15 * 60 * 1000L,     // 15m
            30 * 60 * 1000L,     // 30m
            60 * 60 * 1000L,     // 1h
            2 * 60 * 60 * 1000L, // 2h
            4 * 60 * 60 * 1000L, // 4h
            8 * 60 * 60 * 1000L, // 8h
            12 * 60 * 60 * 1000L,// 12h
            24 * 60 * 60 * 1000L // 24h
        )
    }

    // Hoisted PathEffects aligned with ChartLayerStyles (colorblind-safe dash recipes).
    val densityPx = LocalDensity.current.density
    val dashEffect = remember(densityPx) {
        com.zkcarl.zhitang.ui.chart.ChartLayerStyles.of(com.zkcarl.zhitang.ui.chart.ChartLayerKind.MEAL_ASSIST)
            .pathEffect(densityPx)
            ?: androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
    }
    val iobDashEffect = remember(densityPx) {
        com.zkcarl.zhitang.ui.chart.ChartLayerStyles.of(com.zkcarl.zhitang.ui.chart.ChartLayerKind.IOB).pathEffect(densityPx)
    }
    val calibratedStrokeStyle = remember {
        com.zkcarl.zhitang.ui.chart.ChartLayerStyles.of(com.zkcarl.zhitang.ui.chart.ChartLayerKind.CALIBRATED_CGM)
    }
    val mealAssistStrokeStyle = remember {
        com.zkcarl.zhitang.ui.chart.ChartLayerStyles.of(com.zkcarl.zhitang.ui.chart.ChartLayerKind.MEAL_ASSIST)
    }

    // Label Cache to avoid SimpleDateFormat overhead during scroll
    // Maps Timestamp -> Formatted String
    val labelCache = remember { mutableMapOf<Long, String>() }
    val axisLabelBounds = remember { android.graphics.Rect() }
    val indicatorLabelBounds = remember { android.graphics.Rect() }

    // --- VIEWPORT STATE ---
    val now = System.currentTimeMillis()
    // The whole timeline's ends. From the bounds when the list is a window of
    // it, from the list when the list is all of it — "latest" must be the store's
    // newest reading either way, or back-to-now and the auto-scroll follow a
    // stale edge.
    val latestDataTimestamp = dataBounds?.latestMs ?: safeData.lastOrNull()?.timestamp ?: 0L
    val earliestDataTimestamp = dataBounds?.earliestMs ?: safeData.firstOrNull()?.timestamp ?: 0L
    val autoFollow = remember { ChartAutoFollowState() }
    val allowAutomaticFollow = autoFollow.observe(primarySensorId ?: primarySerial, latestDataTimestamp)
    // With bounds, the list's size is a matter of what is loaded and must not
    // count as a new series — but its first arrival must, since the effects
    // keyed on this wait for data before they centre the viewport.
    val dataSeriesSignature = remember(earliestDataTimestamp, latestDataTimestamp, dataBounds, safeData.size) {
        if (dataBounds != null) {
            "$earliestDataTimestamp:$latestDataTimestamp:${safeData.isEmpty()}"
        } else {
            "$earliestDataTimestamp:$latestDataTimestamp:${safeData.size}"
        }
    }
    val resolvedPredictionSeries = remember(predictionPoints, predictionSeries) {
        when {
            predictionSeries.isNotEmpty() -> predictionSeries
            predictionPoints.isNotEmpty() -> listOf(
                GlucosePredictionSeries(
                    kind = GlucosePredictionSeriesKind.CALIBRATED,
                    points = predictionPoints
                )
            )
            else -> emptyList()
        }
    }
    val hasPredictionOverlay = resolvedPredictionSeries.any { it.points.size >= 2 }
    val predictionEndTimestamp = resolvedPredictionSeries
        .maxOfOrNull { series -> series.points.lastOrNull()?.timestamp ?: Long.MIN_VALUE }
        ?.takeIf { it != Long.MIN_VALUE }
        ?: 0L
    val latestJournalTimelineTimestamp = remember(journalMarkers) {
        journalMarkers.maxOfOrNull { marker ->
            maxOf(marker.timestamp, marker.activeEndMillis ?: marker.timestamp)
        } ?: 0L
    }
    fun predictionLeadMillis(durationMillis: Long): Long {
        // Leave ~30% of the window after "now" so Jump-to-now keeps the forecast stroke in view.
        return (durationMillis * 0.30f).toLong()
            .coerceIn(25L * 60L * 1000L, 75L * 60L * 1000L)
    }

    var lastAutoScrolledTimestamp by rememberSaveable { mutableLongStateOf(0L) }
    // Jitter fix: Track the auto-scroll job to cancel it on user interaction
    var autoScrollJob by remember { mutableStateOf<Job?>(null) }
    // Destination range stays highlighted while the window morphs, so the chips
    // do not blank out between the old duration and the new one.
    var rangeMorphTargetDuration by remember { mutableStateOf<Long?>(null) }
    val coroutineScope = rememberCoroutineScope()

    // FIX: Single source of truth for duration, initialized from range but independent thereafter.
    // Explicit key "visibleDuration" ensures it's saved/restored correctly across recompositions and navigations.
    // NOTE: Removed 'key' parameter to fix deprecation warning. Relying on default saving.
    // We now manage 'lastAppliedTimeRange' to ensure manual zooms aren't overwritten.
    var visibleDuration by rememberSaveable { 
        mutableLongStateOf((selectedTimeRange?.hours?.toLong() ?: 3L) * 60L * 60L * 1000L) 
    }
    fun liveEndTimeFor(latestTimestamp: Long, durationMillis: Long): Long {
        val nowish = maxOf(latestTimestamp, System.currentTimeMillis())
        if (latestTimestamp <= 0L) return nowish
        if (!hasPredictionOverlay || predictionEndTimestamp <= latestTimestamp) {
            // Still leave a short future breath so "now" isn't glued to the right edge.
            val breath = (durationMillis * 0.12f).toLong()
                .coerceIn(8L * 60L * 1000L, 22L * 60L * 1000L)
            return nowish + breath
        }
        val predictionLead = minOf(
            predictionLeadMillis(durationMillis),
            (predictionEndTimestamp - latestTimestamp).coerceAtLeast(0L)
        )
        return latestTimestamp + predictionLead
    }

    fun liveCenterTimeFor(latestTimestamp: Long, durationMillis: Long): Long {
        return liveEndTimeFor(latestTimestamp, durationMillis) - (durationMillis / 2L)
    }

    fun livePreviewCenterTimeFor(latestTimestamp: Long, durationMillis: Long): Long {
        return previewCenterTimeForWindowEnd(liveEndTimeFor(latestTimestamp, durationMillis))
    }
    
    var preZoomDuration by rememberSaveable { mutableLongStateOf(0L) } // For toggle zoom
    var centerTime by rememberSaveable { mutableLongStateOf(now - visibleDuration / 2) }
    var previewCenterTime by rememberSaveable {
        mutableLongStateOf(livePreviewCenterTimeFor(latestDataTimestamp.takeIf { it > 0L } ?: now, visibleDuration))
    }
    val showActivity = healthConnectActivity
    val stepBuckets = rememberHealthConnectSteps(showActivity, centerTime, visibleDuration)
    val observedExercises = rememberHealthConnectExercises(showActivity)
    val effectiveHeartRateView = heartRateView
    val heartRateBuckets = rememberHealthConnectHeartRate(effectiveHeartRateView.showsTooltip, centerTime, visibleDuration)
    val restingHeartRateSamples = rememberHealthConnectRestingHeartRate(restingHeartRateEnabled)
    val heartRateLineRuns = remember(heartRateBuckets, effectiveHeartRateView) {
        if (effectiveHeartRateView.draws) heartRateRuns(heartRateBuckets) else emptyList()
    }
    val heartRateColor = androidx.compose.ui.graphics.lerp(
        MaterialTheme.colorScheme.tertiary, MaterialTheme.colorScheme.onSurface, 0.15f,
    )
    val ribbonExercises = remember(showActivity, observedExercises, healthConnectExerciseEntries, context) {
        if (showActivity) {
            mergeRibbonExercises(
                observedExercises, healthConnectExerciseEntries,
                context.getString(R.string.activity_ribbon_workout),
            ) { context.getString(R.string.minutes_short_format, it) }
        } else {
            emptyList()
        }
    }
    val activityIntervals = remember(journalMarkers, ribbonExercises) {
        journalMarkers.mapNotNull { marker ->
            marker.activeEndMillis?.let { ActivityRibbonInterval(marker.timestamp, it, marker.loggedActivityIntensity) }
        } + ribbonExercises.filter { it.entryId == null }.map { ActivityRibbonInterval(it.start, it.end) }
    }
    val activityStepRuns = remember(stepBuckets, showActivity) {
        if (showActivity) stepRibbonRuns(stepBuckets) else emptyList()
    }
    val activityColor = com.zkcarl.zhitang.ui.journal.journalTypeColor(JournalEntryType.ACTIVITY)
    val activityTraceColor = androidx.compose.ui.graphics.lerp(
        activityColor, MaterialTheme.colorScheme.onSurface, 0.30f,
    )
    val reusableHeartRateBandPath = remember { Path() }
    val reusableHeartRateLinePath = remember { Path() }

    // Date picker state
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = centerTime,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                // Only allow selecting dates we have data for
                return utcTimeMillis >= earliestDataTimestamp && utcTimeMillis <= now
            }
        }
    )

    // Auto-scroll logic: Only jump if we are explicitly RESUMED (Active)
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember { mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) }

    var isUserInteracting by remember { mutableStateOf(false) }
    val insulinStyle = InsulinChartStyleState.style
    // Each insulin keeps its layer, and the band one scale, whatever part of the journal is on
    // screen, so nothing moves up or down as the chart is panned or zoomed: the band's height
    // is a typical day's peak, and a day that peaks higher stands taller than the band.
    val insulinLayers = remember(journalMarkers) { insulinLayersOf(journalMarkers) }
    val insulinDoses = remember(journalMarkers, insulinLayers) { insulinDosesOf(journalMarkers, insulinLayers) }
    val insulinBandScale by produceState(0f, insulinDoses) {
        value = withContext(Dispatchers.Default) {
            InsulinActivityStack.scaleFor(InsulinActivityStack.typicalDailyPeak(insulinDoses))
        }
    }
    var lastInteractionTimestamp by rememberSaveable { mutableLongStateOf(0L) }
    var suppressDoubleTapUntil by rememberSaveable { mutableLongStateOf(0L) }

    // Limits
    val minDuration = 10L * 60 * 1000
    val maxDuration = remember(earliestDataTimestamp, latestDataTimestamp) {
        val fullSpan = (latestDataTimestamp - earliestDataTimestamp).coerceAtLeast(0L)
        maxOf(72L * 60L * 60L * 1000L, fullSpan + (2L * 60L * 60L * 1000L))
    }
    fun maxAllowedCenterTime(durationMillis: Long): Long {
        val journalAwareEnd = maxOf(System.currentTimeMillis(), latestDataTimestamp, latestJournalTimelineTimestamp)
        return if (hasPredictionOverlay && predictionEndTimestamp > journalAwareEnd) {
            predictionEndTimestamp - durationMillis / 2L
        } else {
            journalAwareEnd + (2L * 60L * 1000L)
        }
    }

    val maxAllowedTime = maxAllowedCenterTime(visibleDuration)

    fun isViewportAtLiveEdge(durationMillis: Long): Boolean {
        val latestOrNow = latestDataTimestamp.takeIf { it > 0L } ?: System.currentTimeMillis()
        val viewportEnd = centerTime + durationMillis / 2L
        val liveEnd = liveEndTimeFor(latestOrNow, durationMillis)
        return abs(viewportEnd - liveEnd) <= 10L * 60L * 1000L
    }

    fun applyTimeRangeDuration(durationMillis: Long) {
        val keepLiveEdge = isViewportAtLiveEdge(visibleDuration)
        val latestOrNow = latestDataTimestamp.takeIf { it > 0L } ?: System.currentTimeMillis()
        val targetCenter = if (keepLiveEdge) {
            liveCenterTimeFor(latestOrNow, durationMillis)
        } else {
            centerTime
        }.coerceAtMost(maxAllowedCenterTime(durationMillis))
        val fromCenter = centerTime
        val fromDuration = visibleDuration
        if (fromCenter == targetCenter && fromDuration == durationMillis) return

        autoScrollJob?.cancel()
        autoScrollJob = null
        rangeMorphTargetDuration = durationMillis
        val job = coroutineScope.launch {
            animateChartViewport(
                fromCenter = fromCenter,
                fromDuration = fromDuration,
                toCenter = targetCenter,
                toDuration = durationMillis,
            ) { frame ->
                centerTime = frame.centerTime
                visibleDuration = frame.duration
            }
            centerTime = targetCenter
            visibleDuration = durationMillis
            previewCenterTime = if (keepLiveEdge) {
                previewCenterTimeForWindowEnd(targetCenter + durationMillis / 2L)
            } else {
                previewCenterTimeContainingViewport(
                    previewCenterTime = previewCenterTime,
                    viewportCenterTime = targetCenter,
                    visibleDuration = durationMillis
                )
            }
        }
        autoScrollJob = job
        job.invokeOnCompletion {
            if (autoScrollJob === job) {
                autoScrollJob = null
                rangeMorphTargetDuration = null
            }
        }
    }

    var lastActiveTime by rememberSaveable { mutableLongStateOf(System.currentTimeMillis()) }
    val currentLatestDataTimestamp by rememberUpdatedState(latestDataTimestamp)
    val currentSelectedTimeRange by rememberUpdatedState(selectedTimeRange)
    val currentResetToLatestOnResume by rememberUpdatedState(resetToLatestOnResume)
    val currentLiveCenter by rememberUpdatedState<(Long, Long) -> Long> { timestamp, duration ->
        liveCenterTimeFor(timestamp, duration)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isResumed = true
                val currentTime = System.currentTimeMillis()
                if (currentResetToLatestOnResume && currentTime - lastActiveTime > 5 * 60 * 1000L) {
                    visibleDuration = (currentSelectedTimeRange?.hours?.toLong() ?: 3L) * 60 * 60 * 1000
                    val latestTimestamp = currentLatestDataTimestamp
                    val targetCenter = if (latestTimestamp > 0L) {
                        liveCenterTimeFor(latestTimestamp, visibleDuration)
                    } else {
                        currentTime - visibleDuration / 2
                    }
                    centerTime = targetCenter
                    previewCenterTime = previewCenterTimeForWindowEnd(targetCenter + visibleDuration / 2L)
                    lastAutoScrolledTimestamp = 0L
                }
            } else if (event == Lifecycle.Event.ON_PAUSE) {
                isResumed = false
                lastActiveTime = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // React to parent range state only when it represents a new range button choice.
    // Range changes alter the visible duration inside the current frame; tapping the
    // already-active range button is the explicit "back to now" action.
    var lastAppliedRangeName by rememberSaveable { mutableStateOf(selectedTimeRange?.name) }

    LaunchedEffect(selectedTimeRange) {
        if (selectedTimeRange != null && selectedTimeRange.name != lastAppliedRangeName) {
            lastAppliedRangeName = selectedTimeRange.name
            val target = selectedTimeRange.hours * 60 * 60 * 1000L
            // The chip already started this morph. Applying it again restarts the spring.
            if (rangeMorphTargetDuration != target) {
                applyTimeRangeDuration(target)
            }
        }
    }

    LaunchedEffect(dataSeriesSignature) {
        if (safeData.isEmpty() || latestDataTimestamp <= 0L) {
            return@LaunchedEffect
        }

        if (lastAutoScrolledTimestamp == 0L) {
            val targetCenter = liveCenterTimeFor(latestDataTimestamp, visibleDuration)
            centerTime = targetCenter
            previewCenterTime = previewCenterTimeForWindowEnd(targetCenter + visibleDuration / 2L)
            lastAutoScrolledTimestamp = latestDataTimestamp
        }
    }

    LaunchedEffect(predictionEndTimestamp, latestDataTimestamp, visibleDuration, autoScrollJob) {
        if (!allowAutomaticFollow || safeData.isEmpty() || latestDataTimestamp <= 0L || !hasPredictionOverlay || isUserInteracting || autoScrollJob != null) {
            return@LaunchedEffect
        }
        val currentEnd = centerTime + visibleDuration / 2
        if (abs(currentEnd - latestDataTimestamp) < 75L * 60L * 1000L) {
            val targetCenter = liveCenterTimeFor(latestDataTimestamp, visibleDuration)
            centerTime = maxOf(centerTime, targetCenter)
            previewCenterTime = previewCenterTimeForWindowEnd(centerTime + visibleDuration / 2L)
        }
    }

    LaunchedEffect(centerTime, visibleDuration, previewWindowMode, latestDataTimestamp, predictionEndTimestamp, isUserInteracting) {
        if (previewWindowMode == PREVIEW_WINDOW_MODE_NEVER) return@LaunchedEffect

        val viewportEnd = centerTime + visibleDuration / 2L
        val liveEnd = liveEndTimeFor(latestDataTimestamp.takeIf { it > 0L } ?: System.currentTimeMillis(), visibleDuration)
        val isLiveViewport = !isUserInteracting && abs(viewportEnd - liveEnd) <= 10L * 60L * 1000L

        previewCenterTime = if (isLiveViewport) {
            previewCenterTimeForWindowEnd(liveEnd)
        } else {
            previewCenterTimeContainingViewport(
                previewCenterTime = previewCenterTime,
                viewportCenterTime = centerTime,
                visibleDuration = visibleDuration
            )
        }
    }

    LaunchedEffect(latestDataTimestamp, isResumed, isUserInteracting, autoScrollJob, lastInteractionTimestamp, allowAutomaticFollow) {
        if (!allowAutomaticFollow) return@LaunchedEffect
        if (latestDataTimestamp > lastAutoScrolledTimestamp) {
            val currentEnd = centerTime + visibleDuration / 2
            val dist = kotlin.math.abs(lastAutoScrolledTimestamp - currentEnd)
            val isMonitoring = lastAutoScrolledTimestamp == 0L || dist < 60 * 60 * 1000

            if (!isResumed) {
                if (isMonitoring) {
                    val targetCenter = liveCenterTimeFor(latestDataTimestamp, visibleDuration)
                    centerTime = maxOf(centerTime, targetCenter)
                    previewCenterTime = previewCenterTimeForWindowEnd(centerTime + visibleDuration / 2L)
                }
                lastAutoScrolledTimestamp = latestDataTimestamp
                return@LaunchedEffect
            }
            if (isUserInteracting || autoScrollJob != null || System.currentTimeMillis() - lastInteractionTimestamp < 1200L) {
                return@LaunchedEffect
            }

            // Keep monitoring users on live data, but preserve viewport when they were browsing history.
            if (isMonitoring) {
                val targetCenter = liveCenterTimeFor(latestDataTimestamp, visibleDuration)
                centerTime = maxOf(centerTime, targetCenter)
                previewCenterTime = previewCenterTimeForWindowEnd(centerTime + visibleDuration / 2L)
            }
            lastAutoScrolledTimestamp = latestDataTimestamp
        }
    }

    // Heartbeat: while the chart is visible, keep the live edge anchored to real time
    // even when no new sample arrives. Without this the viewport silently drifts behind
    // System.currentTimeMillis() (especially with the prediction overlay, whose liveEnd
    // is anchored to latestDataTimestamp + lead, not to wall-clock time).
    // Only advances when the user appears to be monitoring; history browsing and active
    // gestures are preserved. Intentionally lightweight (30s tick).
    LaunchedEffect(isResumed) {
        if (!isResumed) return@LaunchedEffect
        while (true) {
            kotlinx.coroutines.delay(30_000L)
            if (!autoFollow.canFollow(currentLatestDataTimestamp) || isUserInteracting || autoScrollJob != null) continue
            if (System.currentTimeMillis() - lastInteractionTimestamp < 1200L) continue

            val currentEnd = centerTime + visibleDuration / 2
            val dist = kotlin.math.abs(lastAutoScrolledTimestamp - currentEnd)
            val isMonitoring = lastAutoScrolledTimestamp == 0L || dist < 60 * 60 * 1000L
            if (!isMonitoring) continue

            val targetCenter = currentLiveCenter(currentLatestDataTimestamp, visibleDuration)
            // Only advance forward, never rewind (avoids fighting other effects).
            if (targetCenter > centerTime) {
                centerTime = maxOf(centerTime, targetCenter)
                previewCenterTime = previewCenterTimeForWindowEnd(centerTime + visibleDuration / 2L)
            }
        }
    }

    // --- Y-AXIS STATE (Manual Scaling) ---
    val isMmol = if (unit.isNotEmpty()) com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmol(unit) else com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmolApp()
    val rangeThresholds = remember(isMmol, targetLow, targetHigh, veryLowThreshold, veryHighThreshold) {
        chartRangeThresholds(
            isMmol = isMmol,
            targetLow = targetLow,
            targetHigh = targetHigh,
            veryLowThreshold = veryLowThreshold,
            veryHighThreshold = veryHighThreshold
        )
    }
    val fallbackMin = 0f
    val fallbackMax = if (isMmol) 13f else 234f
    val graphRangeDefaults = resolveGraphRangeDefaults(
        requestedLow = graphLow,
        requestedHigh = graphHigh,
        fallbackLow = fallbackMin,
        fallbackHigh = fallbackMax
    )
    val minYAxisSpan = if (isMmol) 6f else 108f

    fun predictionBand(series: GlucosePredictionSeries): com.zkcarl.zhitang.chart.PredictionBand {
        val first = series.points.first()
        val isRawLane = series.kind == GlucosePredictionSeriesKind.RAW ||
            (series.kind == GlucosePredictionSeriesKind.CALIBRATED && (renderViewMode == 1 || renderViewMode == 3))
        val sourceLane = series.kind == GlucosePredictionSeriesKind.AUTO &&
            (hasCalibration || renderViewMode == 3)
        val interval = if (uncertaintyRibbonEnabled) chartModel.primary
            ?.uncertaintyAt(first.timestamp, isRawLane, sourceLane) else null
        return com.zkcarl.zhitang.chart.PredictionBand(first.value, first.confidence, interval, first.timestamp)
    }

    // Zoom is drawn from this animated window. The Y range has to follow the
    // same window, or a range switch snaps the scale before the curve moves.
    val animatedVisibleDuration by animateFloatAsState(
        targetValue = visibleDuration.toFloat(),
        // A range morph already interpolates the window. Snapping the drawn
        // duration keeps that window and the later zoom spring on one value,
        // so the curve does not jump when the morph hands back to the spring.
        animationSpec = if (autoScrollJob != null) {
            snap()
        } else {
            spring<Float>(stiffness = Spring.StiffnessMedium)
        },
        label = "ChartZoomAnimation"
    )
    val plotVisibleDuration = animatedVisibleDuration
    val rangeViewportDuration = plotVisibleDuration.toLong().coerceAtLeast(minDuration)

    val visibleValueRange = remember(
        renderData,
        peerChartSeries,
        resolvedPredictionSeries,
        peerPredictionSeries,
        centerTime,
        rangeViewportDuration,
        renderViewMode,
        hasCalibration,
        hideInitialWhenCalibrated,
        chartModel,
        uncertaintyRibbonEnabled,
        isMmol
    ) {
        val viewportStart = centerTime - rangeViewportDuration / 2L
        val viewportEnd = centerTime + rangeViewportDuration / 2L
        var visibleMin = Float.POSITIVE_INFINITY
        var visibleMax = Float.NEGATIVE_INFINITY

        fun include(value: Float) {
            if (value.isFinite() && value > 0.1f) {
                visibleMin = minOf(visibleMin, value)
                visibleMax = maxOf(visibleMax, value)
            }
        }

        val (modelMin, modelMax) = chartModel.visibleValueRange(viewportStart, viewportEnd, uncertaintyRibbonEnabled)
        modelMin?.let(::include)
        modelMax?.let(::include)

        fun includePredictions(series: List<GlucosePredictionSeries>, drawBands: Boolean = true) {
            series.forEach { prediction ->
                if (prediction.points.isEmpty()) return@forEach
                val band = predictionBand(prediction)
                val main = prediction.kind == GlucosePredictionSeriesKind.CALIBRATED ||
                    (prediction.kind == GlucosePredictionSeriesKind.RAW && (renderViewMode == 1 || renderViewMode == 3)) ||
                    (prediction.kind == GlucosePredictionSeriesKind.AUTO && (renderViewMode == 0 || renderViewMode == 2))
                prediction.points.forEach { point ->
                    if (point.timestamp in viewportStart..viewportEnd) {
                        include(point.value)
                        if (drawBands && (main || band.isAnchored)) {
                            val bounds = band.bounds(point.value, point.confidence, isMmol)
                            include(bounds.lower); include(bounds.upper)
                        }
                    }
                }
            }
        }
        includePredictions(resolvedPredictionSeries)
        peerChartSeries.forEach { peer ->
            includePredictions(peerPredictionSeries[peer.sensorId].orEmpty(), drawBands = false)
        }

        visibleMin.takeIf { it.isFinite() } to visibleMax.takeIf { it.isFinite() }
    }

    // Record the main value for the minutes actually on screen.
    //
    // Keyed on the viewport rather than on the data, and gated on the chart being
    // resumed, because the record's claim is "this was presented" — see
    // PresentedMinuteRecorder for why a query, a prefetch or a point held
    // off-screen does not count. The settle delay is what separates a stretch the
    // user stopped to read from one a fling swept past.
    val presentedRecorderRepository = remember(context) { com.zkcarl.zhitang.data.HistoryRepository(context) }
    val isMmolForRecord = remember(unit) { GlucoseFormatter.isMmol(unit) }
    LaunchedEffect(
        isResumed,
        centerTime,
        visibleDuration,
        renderViewMode,
        chartModel,
        // Separately from the model: a change that redraws nothing leaves an
        // equal model, and a write under the old revision is refused.
        renderedInputs.calibrationRevision,
    ) {
        if (!isResumed || renderData.isEmpty()) return@LaunchedEffect
        kotlinx.coroutines.delay(PresentedMinuteRecorder.SETTLE_MS)

        val viewportStart = centerTime - visibleDuration / 2L
        val viewportEnd = centerTime + visibleDuration / 2L
        val nowMs = System.currentTimeMillis()
        // A minute inside its grace window can still change, so let it be
        // resubmitted; the database decides whether the revision lands.
        PresentedMinuteRecorder.releaseUnsealed(
            nowMs - com.zkcarl.zhitang.data.ReadingDisplay.sealGraceMs()
        )

        val visible = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            chartModel.presentedMainValues(viewportStart, viewportEnd).map { p ->
                com.zkcarl.zhitang.data.HistoryRepository.PresentedMinute(
                    minuteMs = p.minuteMs,
                    displayMgdl = if (isMmolForRecord) GlucoseFormatter.mmolToMg(p.value) else p.value,
                    sensorSerial = p.sensorId,
                    viewMode = p.viewMode,
                )
            }
        }
        PresentedMinuteRecorder.recordVisible(
            presentedRecorderRepository, visible, renderedInputs.calibrationRevision
        )
    }

    // Manual scaling establishes the baseline; visible outliers may temporarily expand it.
    var baselineYMin by rememberSaveable { mutableFloatStateOf(graphRangeDefaults.first) }
    var baselineYMax by rememberSaveable { mutableFloatStateOf(graphRangeDefaults.second) }
    var isYAxisAdjusting by remember { mutableStateOf(false) }

    LaunchedEffect(graphRangeDefaults) {
        baselineYMin = graphRangeDefaults.first
        baselineYMax = graphRangeDefaults.second
    }

    val automaticYRange = remember(
        baselineYMin,
        baselineYMax,
        visibleValueRange,
        isMmol,
        isYAxisAdjusting
    ) {
        if (isYAxisAdjusting) {
            ChartYRange(min = baselineYMin, max = baselineYMax)
        } else {
            autoExpandedChartYRange(
                baselineMin = baselineYMin,
                baselineMax = baselineYMax,
                visibleMin = visibleValueRange.first,
                visibleMax = visibleValueRange.second,
                isMmol = isMmol
            )
        }
    }
    // Pan / fling: snap Y to the live range — springs on every frame fight the gesture.
    val yAxisGestureLive = isUserInteracting ||
        (System.currentTimeMillis() - lastInteractionTimestamp < 1_200L)
    val yRangeAnimationSpec = if (isYAxisAdjusting || yAxisGestureLive) {
        tween<Float>(durationMillis = 0)
    } else if (autoScrollJob != null) {
        // Range morph and jump-to-now already move the window; keep the scale on
        // the same spring so the curve does not rescale after it has arrived.
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        )
    } else {
        spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        )
    }
    val displayYMin by animateFloatAsState(
        targetValue = automaticYRange.min,
        animationSpec = yRangeAnimationSpec,
        label = "ChartYMinAutoRange"
    )
    val displayYMax by animateFloatAsState(
        targetValue = automaticYRange.max,
        animationSpec = yRangeAnimationSpec,
        label = "ChartYMaxAutoRange"
    )
    val renderedYMin = when {
        isYAxisAdjusting -> baselineYMin
        yAxisGestureLive -> automaticYRange.min
        else -> displayYMin
    }
    val renderedYMax = when {
        isYAxisAdjusting -> baselineYMax
        yAxisGestureLive -> automaticYRange.max
        else -> displayYMax
    }

    // --- INTERACTION STATE ---
    var selectedPoint by remember { mutableStateOf<GlucosePoint?>(null) }
    var isScrubbing by remember { mutableStateOf(false) } // Touching the line?
    var lastScrubHapticTimestamp by remember { mutableLongStateOf(Long.MIN_VALUE) }
    var isActiveInsulinExpanded by rememberSaveable { mutableStateOf(false) }
    var pendingTimelineTapJob by remember { mutableStateOf<Job?>(null) }

    fun cancelPendingTimelineTap() {
        pendingTimelineTapJob?.cancel()
        pendingTimelineTapJob = null
    }


    // Auto-dismiss selection if off-screen (User Request)
    LaunchedEffect(centerTime, visibleDuration, selectedPoint) {
        selectedPoint?.let { p ->
            val start = centerTime - visibleDuration / 2
            val end = centerTime + visibleDuration / 2
            // Allow a small buffer so it doesn't flicker on edge
            if (p.timestamp < start || p.timestamp > end) {
                selectedPoint = null
            }
        }
    }

    // Physics / Animation
    val velocityTracker = remember { VelocityTracker() }
    val inertiaAnim = remember { Animatable(0f) }

    fun cancelAutoScroll() {
        autoScrollJob?.cancel()
        autoScrollJob = null
        rangeMorphTargetDuration = null
    }

    fun startAutoScrollTo(targetTime: Long) {
        cancelAutoScroll()
        val maxScroll = 12 * 60 * 60 * 1000L
        val job = coroutineScope.launch {
            val diff = targetTime - centerTime
            var startScroll = centerTime
            if (abs(diff) > maxScroll) {
                startScroll = targetTime - (if (diff > 0) maxScroll else -maxScroll)
                centerTime = startScroll
            }
            animateChartTime(startScroll, targetTime, stiffness = Spring.StiffnessMedium) { centerTime = it }
        }
        autoScrollJob = job
        job.invokeOnCompletion {
            if (autoScrollJob === job) {
                autoScrollJob = null
            }
        }
    }

//    fun performSubtleTick(isFrequent: Boolean = false) {
//        val feedbackType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
//            if (isFrequent) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK else HapticFeedbackConstants.CLOCK_TICK
//        } else {
//            if (isFrequent) HapticFeedbackConstants.NO_HAPTICS else HapticFeedbackConstants.KEYBOARD_TAP
//        }
//        view.performHapticFeedback(feedbackType)
//    }

    fun performSubtleTick(isFrequent: Boolean = false) {
        val now = System.currentTimeMillis()

        // --- SAFEGUARD: DYNAMIC RATE LIMITING ---
        // High-End: 15ms gap (allows ~60 ticks/sec). Feels like "texture".
        // Low-End: 70ms gap (allows ~14 ticks/sec). Ensures motor stops spinning between ticks.
        val minGap = if (hasCrispHaptics) 15L else 70L

        if (now - lastHapticExecutionTime < minGap) {
            return // Skip this tick to save the user's sanity
        }

        lastHapticExecutionTime = now

        // --- EXECUTION ---
        if (hasCrispHaptics && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                // High-End Path: Variable amplitude
                val amplitude = if (isFrequent) 0.2f else 0.5f
                vibrator?.vibrate(
                    VibrationEffect.startComposition()
                        .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, amplitude)
                        .compose()
                )
            } catch (e: Exception) {
                // Fallback safe
            }
        } else {
            // Low-End Path: Standard View Haptics
            // We use KEYBOARD_TAP or VIRTUAL_KEY as they are usually shorter than CLOCK_TICK
            // on older Android versions.
            val feedbackConstant = if (isFrequent) {
                // On old phones, TEXT_HANDLE_MOVE is often the quietest standard constant
                HapticFeedbackConstants.TEXT_HANDLE_MOVE
            } else {
                HapticFeedbackConstants.KEYBOARD_TAP
            }
            view.performHapticFeedback(feedbackConstant)
        }
    }

    fun markProgrammaticViewportChange(now: Long = System.currentTimeMillis()) {
        lastInteractionTimestamp = now
        suppressDoubleTapUntil = now + 450L
    }

    // Zooms in on a stretch of time, for a pile of journal chips too crowded to spread apart at
    // the current zoom: closer in, its chips have room.
    fun zoomChartOnto(startMillis: Long, endMillis: Long) {
        val duration = ((endMillis - startMillis) * 3L)
            .coerceIn(minDuration, (visibleDuration / 2L).coerceAtLeast(minDuration))
        val center = ((startMillis + endMillis) / 2L).coerceAtMost(maxAllowedCenterTime(duration))
        preZoomDuration = 0L
        visibleDuration = duration
        centerTime = center
        previewCenterTime = previewCenterTimeContainingViewport(
            previewCenterTime = previewCenterTime,
            viewportCenterTime = center,
            visibleDuration = duration
        )
        markProgrammaticViewportChange()
    }

    // --- DATA CAPTURE FOR GESTURES ---
    // Use rememberUpdatedState to ensure the running gesture coroutine always sees the latest data
    val currentSafeData by rememberUpdatedState(safeData)
    val currentInteractionData by rememberUpdatedState(interactionData)
    val currentViewMode by rememberUpdatedState(renderViewMode)
    val currentChartModel by rememberUpdatedState(chartModel)
    val currentRenderedYMin by rememberUpdatedState(renderedYMin)
    val currentRenderedYMax by rememberUpdatedState(renderedYMax)
    // The pointerInput lambda below is keyed on previewWindowReservedIntPx and otherwise
    // long-lived, so it would otherwise capture these as stale snapshots — when the
    // prediction horizon, zoom level, or expansion progress change, gesture clamping
    // (maxAllowedTime) and useful-width math would keep using the values from the
    // composition that started the gesture coroutine. With predictive simulation enabled
    // that desynced clamp pulls centerTime back to the old bound after zoom or back-to-now.
    val currentMaxAllowedTime by rememberUpdatedState(maxAllowedTime)
    val currentHasPredictionOverlay by rememberUpdatedState(hasPredictionOverlay)
    val currentSafeExpandedProgress by rememberUpdatedState(safeExpandedProgress)

    fun panViewportByPixels(deltaX: Float, widthPx: Float) {
        if (!deltaX.isFinite() || widthPx <= 0f) return
        val timePerPixel = visibleDuration.toFloat() / widthPx
        val timeDelta = -(deltaX * timePerPixel).toLong()
        centerTime = (centerTime + timeDelta).coerceAtMost(currentMaxAllowedTime)
    }

    // --- DATA HELPER (Fixed Interpolation) ---
    fun getPointAt(timeAtTapRaw: Double): GlucosePoint? {
        val data = currentInteractionData
        val minuteInMillis = 60000.0
        val snappedTime = (kotlin.math.round(timeAtTapRaw / minuteInMillis) * minuteInMillis).toLong()

        // Manual Binary Search (Zero-Allocation)
        var low = 0
        var high = data.size - 1
        var idx = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            val midVal = data[mid].timestamp
            if (midVal < snappedTime) low = mid + 1
            else if (midVal > snappedTime) high = mid - 1
            else { idx = mid; break }
        }
        
        if (idx >= 0) return data[idx]

        // Find closest neighbor
        val insPoint = low

        if (insPoint >= data.size) return data.lastOrNull()
        if (insPoint <= 0) return data.firstOrNull()

        val p1 = data[insPoint - 1]
        val p2 = data[insPoint]
        return if (kotlin.math.abs(p1.timestamp - snappedTime) < kotlin.math.abs(p2.timestamp - snappedTime)) p1 else p2
    }

    fun getSourcePointAt(timestamp: Long): GlucosePoint? {
        val data = currentSafeData
        if (data.isEmpty()) return null
        val index = data.binarySearchBy(timestamp) { it.timestamp }
        if (index >= 0) {
            return data[index]
        }
        val insertionPoint = -index - 1
        if (insertionPoint >= data.size) return data.lastOrNull()
        if (insertionPoint <= 0) return data.firstOrNull()
        val before = data[insertionPoint - 1]
        val after = data[insertionPoint]
        return if (kotlin.math.abs(before.timestamp - timestamp) <= kotlin.math.abs(after.timestamp - timestamp)) {
            before
        } else {
            after
        }
    }

    // Cheap and unconditional: the owner of the data sizes what it loads by this.
    LaunchedEffect(centerTime, visibleDuration, onVisibleRangeChanged) {
        onVisibleRangeChanged?.invoke(centerTime - visibleDuration / 2, centerTime + visibleDuration / 2)
    }

    LaunchedEffect(interactionData, centerTime, visibleDuration, selectedPoint, onViewportSnapshotChanged) {
        val callback = onViewportSnapshotChanged ?: return@LaunchedEffect
        val viewportStart = centerTime - visibleDuration / 2
        val viewportEnd = centerTime + visibleDuration / 2
        val visiblePoints = interactionData
            .sliceByTimestampRange(viewportStart, viewportEnd)
            .mapNotNull { renderPoint -> getSourcePointAt(renderPoint.timestamp) }
            .distinctBy { it.timestamp }
        callback(
            ChartViewportSnapshot(
                startMillis = viewportStart,
                endMillis = viewportEnd,
                visiblePoints = visiblePoints,
                selectedPoint = selectedPoint?.let { getSourcePointAt(it.timestamp) ?: it }
            )
        )
    }

    fun performScrubHaptic(point: GlucosePoint?) {
        if (point == null) return
        if (point.timestamp != lastScrubHapticTimestamp) {
            performSubtleTick(isFrequent = true)
            lastScrubHapticTimestamp = point.timestamp
        }
    }

    val activeJournalMarkerPointers = remember { mutableSetOf<PointerId>() }
    // A chip in the overlap group spread open by a tap; any touch on the chart outside the
    // chips settles it back.
    var expandedJournalChipId by remember { mutableStateOf<Long?>(null) }




    // Where the gesture surface sits on screen, to hand the held finger to the journal menu.
    var gestureSurfaceOnScreen by remember { mutableStateOf(Offset.Zero) }
    // How far the range picker reaches up into the plot when expanded, to sit close to the
    // axis labels. Laid out rather than offset: an offset only moved the picker's paint,
    // and left the space it was measured into as a hole underneath it.
    // Above a shown preview strip it reaches 4 dp further: the drag handle's slot over the
    // picker is empty until the chart is pulled taller, and with that slot counted the strip
    // stood 16 dp off the picker while the picker stands 12 dp off the stats below it.
    val previewOverHiddenHandle = previewRevealProgress * (1f - chartBoostProgress.coerceIn(0f, 1f))
    val pickerLift = chartUnderlayBottomDp + (8.dp * safeExpandedProgress) +
        (4.dp * safeExpandedProgress * previewOverHiddenHandle)
    val gestureEnv = remember {
        InteractiveGlucoseChartGestureEnv().also {
            it.activeJournalMarkerPointers = activeJournalMarkerPointers
        }
    }
    SideEffect {
        gestureEnv.onDismissJournalAction = onDismissJournalAction
        gestureEnv.onTimelineTap = onTimelineTap
        gestureEnv.journalActionAnchor = journalActionAnchor
        gestureEnv.coroutineScope = coroutineScope
        gestureEnv.inertiaAnim = inertiaAnim
        gestureEnv.velocityTracker = velocityTracker
        gestureEnv.readCenterTime = { centerTime }
        gestureEnv.writeCenterTime = { centerTime = it }
        gestureEnv.readPreviewCenterTime = { previewCenterTime }
        gestureEnv.writePreviewCenterTime = { previewCenterTime = it }
        gestureEnv.readVisibleDuration = { visibleDuration }
        gestureEnv.writeVisibleDuration = { visibleDuration = it }
        gestureEnv.readPreZoomDuration = { preZoomDuration }
        gestureEnv.writePreZoomDuration = { preZoomDuration = it }
        gestureEnv.readIsUserInteracting = { isUserInteracting }
        gestureEnv.writeIsUserInteracting = { isUserInteracting = it }
        gestureEnv.readIsYAxisAdjusting = { isYAxisAdjusting }
        gestureEnv.writeIsYAxisAdjusting = { isYAxisAdjusting = it }
        gestureEnv.readIsScrubbing = { isScrubbing }
        gestureEnv.writeIsScrubbing = { isScrubbing = it }
        gestureEnv.readIsAdjustingScrubLabel = { isAdjustingScrubLabel }
        gestureEnv.writeLastInteractionTimestamp = { lastInteractionTimestamp = it }
        gestureEnv.readSuppressDoubleTapUntil = { suppressDoubleTapUntil }
        gestureEnv.readPreviewRevealProgress = { previewRevealProgress }
        gestureEnv.readCurrentMaxAllowedTime = { currentMaxAllowedTime }
        gestureEnv.readCurrentHasPredictionOverlay = { currentHasPredictionOverlay }
        gestureEnv.readCurrentSafeExpandedProgress = { currentSafeExpandedProgress }
        gestureEnv.readCurrentViewMode = { currentViewMode }
        gestureEnv.readCurrentChartModel = { currentChartModel }
        gestureEnv.readCurrentRenderedYMin = { currentRenderedYMin }
        gestureEnv.readCurrentRenderedYMax = { currentRenderedYMax }
        gestureEnv.readCurrentSafeData = { currentSafeData }
        gestureEnv.readGestureSurfaceOnScreen = { gestureSurfaceOnScreen }
        gestureEnv.readSelectedPoint = { selectedPoint }
        gestureEnv.writeSelectedPoint = { selectedPoint = it }
        gestureEnv.writeExpandedJournalChipId = { expandedJournalChipId = it }
        gestureEnv.readBaselineYMin = { baselineYMin }
        gestureEnv.writeBaselineYMin = { baselineYMin = it }
        gestureEnv.readBaselineYMax = { baselineYMax }
        gestureEnv.writeBaselineYMax = { baselineYMax = it }
        gestureEnv.readPendingTimelineTapJob = { pendingTimelineTapJob }
        gestureEnv.writePendingTimelineTapJob = { pendingTimelineTapJob = it }
        gestureEnv.cancelAutoScroll = ::cancelAutoScroll
        gestureEnv.markProgrammaticViewportChange = ::markProgrammaticViewportChange
        gestureEnv.performSubtleTick = ::performSubtleTick
        gestureEnv.cancelPendingTimelineTap = ::cancelPendingTimelineTap
        gestureEnv.getPointAt = ::getPointAt
        gestureEnv.performScrubHaptic = ::performScrubHaptic
        gestureEnv.panViewportByPixels = ::panViewportByPixels
        gestureEnv.chartUnderlayBottomPx = chartUnderlayBottomPx
        gestureEnv.previewWindowReservedPx = previewWindowReservedPx
        gestureEnv.chartPlotBottomGapPx = chartPlotBottomGapPx
        gestureEnv.minDuration = minDuration
        gestureEnv.maxDuration = maxDuration
        gestureEnv.minYAxisSpan = minYAxisSpan
    }
    var plotWidthPx by remember { mutableIntStateOf(1) }
    var plotHeightPx by remember { mutableIntStateOf(1) }
    val plotMaxWidth = plotWidthPx.coerceAtLeast(1)
    val plotMaxHeight = plotHeightPx.coerceAtLeast(1)
    val plotMaxWidthDp = with(LocalDensity.current) { plotMaxWidth.toDp() }
    Layout(
        modifier = Modifier.fillMaxSize(),
        content = {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxSize()
                .testTag(GLUCOSE_CHART_PLOT_TAG)
                .onSizeChanged {
                    plotWidthPx = it.width.coerceAtLeast(1)
                    plotHeightPx = it.height.coerceAtLeast(1)
                }
                .onGloballyPositioned { gestureSurfaceOnScreen = it.positionOnScreen() }
                .interactiveGlucoseChartPointerInput(previewWindowReservedIntPx, gestureEnv)
        ) {
            android.os.Trace.beginSection("DashboardPlot.compose")
            // Zoom animation is owned by the chart viewport above, so the Y
            // range and the curve share one window.
            // The zoom the journal's marks are laid out for. It follows the chart's own 350 ms
            // after a zoom settles, so a pinch doesn't relayout them on every frame.
            var journalChipLayoutZoom by remember { mutableLongStateOf(visibleDuration) }
            LaunchedEffect(visibleDuration) {
                kotlinx.coroutines.delay(350L)
                journalChipLayoutZoom = visibleDuration
            }
            // Carbs sit on the curve at the time they were eaten, so their label hangs a fixed
            // height above the glucose rather than at a height that stands for the amount.
            fun journalTraceValue(marker: JournalChartMarker): Float? {
                if (marker.type != JournalEntryType.CARBS) return null
                return chartModel.primary
                    ?.lineValueNear(marker.timestamp, JOURNAL_TRACE_MAX_GAP_MILLIS)
                    ?.takeIf { it.isFinite() && it > 0.1f }
            }
            val journalActionIndicatorProgress by animateFloatAsState(
                targetValue = if (journalActionTimestamp != null && selectedPoint == null) 1f else 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "JournalActionIndicatorProgress"
            )

            // Calculate gradient brush logic outside Canvas (Optimized)
            // Pre-calculate stops based on Y position (requires mapping High/Low to Y)
            val heightPx = plotMaxHeight.toFloat()
            val chartHeightPx = (heightPx - chartUnderlayBottomPx - previewWindowReservedPx - bottomAxisHeightPx - chartPlotBottomGapPx).coerceAtLeast(1f)
            
            val ySpanForGradient = renderedYMax - renderedYMin
            fun thresholdY(value: Float): Float {
                return if (ySpanForGradient > 0.001f) {
                    (chartHeightPx * (1f - (value - renderedYMin) / ySpanForGradient)).coerceIn(-2000f, chartHeightPx + 2000f)
                } else {
                    0f
                }
            }

            val limitYVeryHigh = thresholdY(rangeThresholds.veryHigh)
            val limitYHigh = thresholdY(rangeThresholds.high)
            val limitYLow = thresholdY(rangeThresholds.low)
            val limitYVeryLow = thresholdY(rangeThresholds.veryLow)

            val gradientBrush = remember(
                limitYVeryHigh,
                limitYHigh,
                limitYLow,
                limitYVeryLow,
                chartHeightPx,
                primaryTracePalette,
            ) {
                if (chartHeightPx <= 0f) {
                    Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
                } else {
                    // Stop geometry lives in GlucoseChartBands so the watch's
                    // curve bands on the same lines this one does.
                    val stops = GlucoseChartBands.verticalStops(
                        veryHigh = primaryTracePalette.veryHigh,
                        high = primaryTracePalette.high,
                        inRange = primaryTracePalette.inRange,
                        low = primaryTracePalette.low,
                        veryLow = primaryTracePalette.veryLow,
                        yVeryHigh = limitYVeryHigh,
                        yHigh = limitYHigh,
                        yLow = limitYLow,
                        yVeryLow = limitYVeryLow,
                        chartHeightPx = chartHeightPx
                    )

                    Brush.verticalGradient(
                        *stops.toTypedArray(),
                        startY = 0f,
                        endY = chartHeightPx
                    )
                }
            }
            val peerBrushes = remember(
                peerChartSeries,
                limitYVeryHigh,
                limitYHigh,
                limitYLow,
                limitYVeryLow,
                chartHeightPx,
                highOutOfRangeTintBase,
                lowOutOfRangeTintBase,
                peerNeutralBase,
                glucosePaletteRevision
            ) {
                if (chartHeightPx <= 0f) {
                    emptyMap()
                } else {
                    val veryHighTint = Color(GlucoseRangeColors.veryHigh(isDark))
                    val veryLowTint = Color(GlucoseRangeColors.veryLow(isDark))
                    val fadePx = 18f
                    peerChartSeries.associate { series ->
                        // Tone down the coloring (desaturate toward the neutral
                        // theme token) while keeping the trace clearly visible.
                        val base = androidx.compose.ui.graphics.lerp(series.color, peerNeutralBase, 0.46f)
                        val normal = base.copy(alpha = 0.76f)
                        val high = androidx.compose.ui.graphics.lerp(base, highOutOfRangeTintBase, 0.48f).copy(alpha = 0.72f)
                        val veryHigh = androidx.compose.ui.graphics.lerp(base, veryHighTint, 0.58f).copy(alpha = 0.74f)
                        val low = androidx.compose.ui.graphics.lerp(base, lowOutOfRangeTintBase, 0.48f).copy(alpha = 0.72f)
                        val veryLow = androidx.compose.ui.graphics.lerp(base, veryLowTint, 0.58f).copy(alpha = 0.74f)
                        val stops = mutableListOf<Pair<Float, Color>>()

                        fun addStop(y: Float, color: Color) {
                            stops += (y / chartHeightPx).coerceIn(0f, 1f) to color
                        }

                        addStop(0f, veryHigh)
                        addStop(limitYVeryHigh, veryHigh)
                        addStop(limitYHigh, high)
                        addStop(limitYHigh + fadePx, normal)
                        addStop(limitYLow - fadePx, normal)
                        addStop(limitYLow, low)
                        addStop(limitYVeryLow, veryLow)
                        addStop(chartHeightPx, veryLow)

                        series.sensorId to Brush.verticalGradient(
                            *stops.sortedBy { it.first }.toTypedArray(),
                            startY = 0f,
                            endY = chartHeightPx
                        )
                    }
                }
            }

            // No offscreen ModulateAlpha layer: the plot is opaque; an extra
            // compositing pass was paying GPU every frame for no visual gain.
            Canvas(
                modifier = Modifier.fillMaxSize()
            ) {
                android.os.Trace.beginSection("DashboardPlot.draw")
                try {
                val width = size.width
                val rightPaddingPx = if (hasPredictionOverlay) 0f else (ChartExpandedRightPadding.toPx() * safeExpandedProgress)
                val dataWidth = (width - rightPaddingPx).coerceAtLeast(1f)
                val contentHeight = (size.height - chartUnderlayBottomPx - previewWindowReservedPx).coerceAtLeast(1f)
                val bottomAxisHeight = ChartBottomAxisHeight.toPx()
                val chartHeight = (contentHeight - bottomAxisHeight - chartPlotBottomGapPx).coerceAtLeast(1f)
                if (labelCache.size > 200) labelCache.clear()

                // Viewport Logic (STABLE)
                // Use animated duration for smooth zoom, but ensure logic matches
                val animDur = plotVisibleDuration.coerceAtLeast(minDuration.toFloat())
                val currentDur = animDur.toLong()
                
                // Calculate Viewport
                val viewportStart = centerTime - currentDur / 2
                val viewportEnd = centerTime + currentDur / 2
                
                // Data Access (Strict Guards)
                // 2. SEARCH RANGE (With ample padding to prevent popping)
                val padding = currentDur / 2 // 50% padding on each side
                val searchStart = viewportStart - padding
                val searchEnd = viewportEnd + padding

                // 3. BINARY SEARCH (Standard Library)
                // binarySearchBy returns: index if found, or -(insertion point) - 1
                // Calculate visible range indices with padding for connecting lines
                // startIdx: Include point just BEFORE viewport start
                val startIdx = renderData.binarySearchBy(searchStart) { it.timestamp }
                    .let { if (it < 0) -it - 2 else it } // if not found, insertion point - 1
                    .coerceIn(0, renderData.size)
                
                // endIdx: Include point just AFTER viewport end (for exclusive loop)
                val endIdx = renderData.binarySearchBy(searchEnd) { it.timestamp }
                    .let { if (it < 0) -it else it + 1 } // if not found, insertion point + 1
                    .coerceIn(startIdx, renderData.size)

                // 4. COORDINATE MAPPING (Inline for performance)
                // Maps timestamp to X relative to CURRENT viewport
                fun timeToX(t: Long): Float {
                    return ((t - viewportStart).toFloat() / animDur) * width
                }
                fun timeToDataX(t: Long): Float {
                    return ((t - viewportStart).toFloat() / animDur) * dataWidth
                }

                // Maps Value to Y (Inverted: High value = Low Y)
                // Hoist state reads for performance loop
                val cYMin = renderedYMin
                val cYMax = renderedYMax
                val cYRange = cYMax - cYMin
                
                fun valToY(v: Float): Float {
                    if (cYRange < 0.001f) return chartHeight / 2 // Prevent div/0
                    val y = chartHeight - ((v - cYMin) / cYRange) * chartHeight
                    return y.coerceIn(-2000f, chartHeight + 2000f) // Clamp for safety against huge values
                }
                fun yToVal(y: Float): Float {
                    if (cYRange < 0.001f) return cYMin
                    val normalized = 1f - (y / chartHeight).coerceIn(0f, 1f)
                    return (normalized * cYRange) + cYMin
                }

                // Min/max of the visible series, found before the axis is drawn: the min/max
                // labels sit in the axis label column, and an axis label at nearly the same
                // height ("3,8" over "4") has to step aside rather than print underneath.
                var minPoint: GlucosePoint? = null
                var maxPoint: GlucosePoint? = null
                var minVal = Float.MAX_VALUE
                var maxVal = Float.MIN_VALUE
                if (endIdx > startIdx) {
                    // Single fast pass for min/max
                    for (i in startIdx until endIdx) {
                        val p = renderData[i]
                        // Determine value based on mode commonality
                        // If showing Raw (Mode 1) or Raw-Primary (Mode 3), prioritize Raw
                        val useRaw = renderViewMode == 1 || renderViewMode == 3
                        val v = if (hasCalibration && hideInitialWhenCalibrated) {
                            chartModel.primary?.valueAt(p.timestamp) ?: Float.NaN
                        } else {
                            if (useRaw) p.rawValue else p.value
                        }

                        if (v.isNaN() || v < 0.1f) continue

                        if (v < minVal) { minVal = v; minPoint = p }
                        if (v > maxVal) { maxVal = v; maxPoint = p }
                    }
                }
                val hasMaxIndicator = maxPoint != null
                val hasMinIndicator = minPoint != null && minVal != maxVal
                val indicatorLabelYs = buildList {
                    if (hasMaxIndicator) add(valToY(maxVal))
                    if (hasMinIndicator) add(valToY(minVal))
                }

                // --- 0. BACKDROP ---
                // Past the top and bottom edges the grid carries on, unlabelled, behind the
                // cards the dashboard lays over the chart. Nothing is added between the plot
                // and the bottom of the range picker: the axis labels and the picker own it.
                val drawBackdrop = backdropAlpha > 0f
                val backdropTop = -backdropBleedPx
                val backdropBottomStart = size.height + pickerOverhangPx.floatValue
                val backdropBottom = backdropBottomStart + backdropBleedPx
                val backdropGridColor = gridColor.copy(alpha = gridColor.alpha * backdropAlpha)
                // Moment / time / date spines stay inside the plot. Extending them into the
                // vertical backdrop bleed used to paint a hard black line up the left gutter
                // behind the hero (and down through the stats). Horizontal backdrop grid is
                // enough to carry the expanded-chart continuity.
                val edgeGuardPx = 2f * density
                fun drawMomentLine(
                    color: Color,
                    x: Float,
                    strokeWidth: Float,
                    pathEffect: androidx.compose.ui.graphics.PathEffect? = null
                ) {
                    if (x < edgeGuardPx || x > width - edgeGuardPx) return
                    drawLine(color, Offset(x, 0f), Offset(x, chartHeight), strokeWidth, pathEffect = pathEffect)
                }

                drawActivityRibbon(
                    activityStepRuns, activityIntervals, viewportStart, viewportEnd,
                    dataWidth, chartHeight, activityTraceColor, ::timeToDataX,
                )
                when (effectiveHeartRateView) {
                    HeartRateChartView.LINE -> drawHeartRate(
                        heartRateLineRuns, 0f, chartHeight, viewportStart, viewportEnd,
                        dataWidth, heartRateColor, ::timeToDataX, dashed = true,
                        reusableBandPath = reusableHeartRateBandPath,
                        reusableLinePath = reusableHeartRateLinePath,
                    )
                    HeartRateChartView.STRIP -> heartRateStripBounds(chartHeight, density)?.let { strip ->
                        drawHeartRate(
                            heartRateLineRuns, strip.start, strip.endInclusive - strip.start,
                            viewportStart, viewportEnd, dataWidth, heartRateColor, ::timeToDataX,
                            reusableBandPath = reusableHeartRateBandPath,
                            reusableLinePath = reusableHeartRateLinePath,
                        )
                    }
                    else -> Unit
                }
                if (restingHeartRateEnabled && restingHeartRateSamples.isNotEmpty()) {
                    val restingBounds = if (effectiveHeartRateView == HeartRateChartView.STRIP) {
                        heartRateStripBounds(chartHeight, density)
                    } else {
                        null
                    }
                    val rTop = restingBounds?.start ?: 0f
                    val rHeight = restingBounds?.let { it.endInclusive - it.start } ?: chartHeight
                    drawRestingHeartRateMarkers(
                        restingHeartRateSamples, rTop, rHeight, viewportStart, viewportEnd,
                        dataWidth, heartRateColor, ::timeToDataX,
                        reusableDiamondPath = reusableHeartRateLinePath,
                    )
                }

                // --- 1. DRAW Y-AXIS GRID ---
                val yStep = if (cYRange < 25) 2f else 50f
                var yVal = (kotlin.math.ceil(cYMin / yStep) * yStep).toInt() // integer steps
                if (drawBackdrop && cYRange >= 0.001f) {
                    val stepPx = yStep * chartHeight / cYRange
                    // Unclamped on purpose: valToY pins far values, and these are all far.
                    val anchorY = chartHeight - ((yVal - cYMin) / cYRange) * chartHeight
                    // A grid denser than this is a scale being dragged, not one to extend.
                    // The loops end on comparisons, which a NaN would never satisfy.
                    if (stepPx >= 8f * density && anchorY.isFinite() && backdropBottom.isFinite()) {
                        var step = kotlin.math.ceil((backdropTop - anchorY) / stepPx)
                        while (true) {
                            val y = anchorY + step * stepPx
                            if (y >= 0f) break
                            drawLine(backdropGridColor, Offset(0f, y), Offset(width, y), 1f)
                            step += 1f
                        }
                        step = kotlin.math.floor((backdropBottomStart - anchorY) / stepPx) + 1f
                        while (true) {
                            val y = anchorY + step * stepPx
                            if (y > backdropBottom) break
                            drawLine(backdropGridColor, Offset(0f, y), Offset(width, y), 1f)
                            step += 1f
                        }
                    }
                }
                
                while (yVal < cYMax) {
                    val y = valToY(yVal.toFloat())
                    if (y in 0f..chartHeight) {
                        drawLine(gridColor, Offset(0f, y), Offset(width, y), 1f)
                        // Text - Vertically centered with grid line, 4dp left padding
                        val labelText = yVal.toString()
                        axisTextPaint.color = axisTextColorArgb
                        axisTextPaint.getTextBounds(labelText, 0, labelText.length, axisLabelBounds)
                        val labelClearance = axisLabelBounds.height() + 8f * density
                        if (indicatorLabelYs.any { abs(it - y) < labelClearance }) {
                            yVal += yStep.toInt()
                            continue
                        }
                        val centeredY = y + (axisLabelBounds.height() / 2f)
                        val labelPadding = ChartYLabelStart.toPx()
                        val textWidth = axisTextPaint.measureText(labelText)
                        val backgroundPadH = 8f * density
                        val backgroundPadV = 3f * density
                        drawRoundRect(
                            color = axisLabelBackgroundColor,
                            topLeft = Offset(
                                x = labelPadding - backgroundPadH,
                                y = centeredY - axisLabelBounds.height() - backgroundPadV
                            ),
                            size = androidx.compose.ui.geometry.Size(
                                width = textWidth + (backgroundPadH * 2f),
                                height = axisLabelBounds.height().toFloat() + (backgroundPadV * 2f)
                            ),
                            cornerRadius = CornerRadius(8f * density, 8f * density)
                        )
                        drawContext.canvas.nativeCanvas.drawText(
                            labelText, labelPadding, centeredY, axisTextPaint
                        )
                    }
                    yVal += yStep.toInt()
                }

                // --- 2. DRAW X-AXIS GRID ---
                xTextPaint.color = axisTextColorArgb
                // Intervals: 5m, 15m, 30m, 1h, 2h, 4h, 8h, 12h, 24h
                // Prefer sparse whole-hour ticks (~168px) over dense labels.
                val pxPerMs = width / animDur
                val minMs = (168f / pxPerMs).toLong()
                val gridInterval = gridIntervals.firstOrNull { it >= minMs } ?: gridIntervals.last()

                // Align t to timezone day boundary
                val tzOffset = java.util.TimeZone.getDefault().getOffset(viewportStart).toLong()
                
                // Start drawing from just before viewport to cover edge
                var tGrid = ((viewportStart + tzOffset) / gridInterval) * gridInterval - tzOffset
                if (tGrid < viewportStart) tGrid += gridInterval

                // Limit loop to prevent freeze if interval is tiny (sanity check)
                val loopLimit = viewportEnd + gridInterval
                
                // Safety: Don't draw if interval is dangerously small 
                 if (gridInterval > 1000L) {
                    while (tGrid <= loopLimit) {
                        val x = timeToX(tGrid)
                        if (x > -50f && x < width + 50f) {
                            cal.timeInMillis = tGrid
                            val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
                            val m = cal.get(java.util.Calendar.MINUTE)
                            val isMidnight = h == 0 && m == 0
                            
                            if (isMidnight) {
                                // Date line — plot only; no bleed extension (left-edge black line).
                                if (x >= edgeGuardPx && x <= width - edgeGuardPx) {
                                    drawLine(gridColor.copy(alpha=0.8f), Offset(x, 0f), Offset(x, chartHeight), 3f)
                                }
                                val dateLabel = labelCache.getOrPut(tGrid) {
                                    reusableDate.time = tGrid
                                    formatDate.format(reusableDate)
                                }
                                xTextPaint.typeface = graphFontBold
                                val halfDateLabel = xTextPaint.measureText(dateLabel) / 2f
                                if (x - halfDateLabel >= 0f && x + halfDateLabel <= width) {
                                    drawContext.canvas.nativeCanvas.drawText(
                                        dateLabel, x, contentHeight - labelsLiftPx - ChartAxisLabelBaselineInset.toPx(), xTextPaint
                                    )
                                }
                                xTextPaint.typeface = graphFont
                            } else {
                                // Time line — plot only; no bleed extension.
                                if (x >= edgeGuardPx && x <= width - edgeGuardPx) {
                                    drawLine(gridColor, Offset(x, 0f), Offset(x, chartHeight), 1f)
                                }
                                val timeLabel = labelCache.getOrPut(tGrid) {
                                    val hh = if (h < 10) "0$h" else h.toString()
                                    val mm = if (m < 10) "0$m" else m.toString()
                                    "$hh:$mm"
                                }
                                // A label centred on a line near either edge would be cut in half
                                // (":15", "19:"); keep the line, drop the half-label.
                                val halfLabel = xTextPaint.measureText(timeLabel) / 2f
                                if (x - halfLabel >= 0f && x + halfLabel <= width) {
                                    drawContext.canvas.nativeCanvas.drawText(timeLabel, x, contentHeight - labelsLiftPx - ChartAxisLabelBaselineInset.toPx(), xTextPaint)
                                }
                            }
                        }
                        tGrid += gridInterval
                    }
                }

                // Sensor intervals belong to Auto, including a secondary Auto
                // lane in Raw+Auto. The model has already shifted their bounds.
                if (uncertaintyRibbonEnabled) {
                    uncertaintyRuns.forEach { (series, run) ->
                        val color = if (series.isPrimary) primaryColor else Color(series.colorArgb)
                        val from = (run.points.firstIndexAtOrAfter(viewportStart) - 1).coerceAtLeast(0)
                        val to = (run.points.firstIndexAfter(viewportEnd) + 1).coerceAtMost(run.points.size)
                        with(GlucoseUncertaintyRibbon) {
                            drawUncertaintyRibbon(
                                renderData = run.points, startIndex = from, endIndex = to,
                                viewportStartMs = viewportStart, timeScale = dataWidth / animDur,
                                chartHeight = chartHeight, yMin = cYMin,
                                yScale = if (cYRange < 0.001f) 0f else chartHeight / cYRange,
                                gapThresholdMs = ChartGap.THRESHOLD_MS, color = color,
                                paths = uncertaintyRibbonPaths,
                            )
                        }
                    }
                }

                // --- PEER LINES (from the resolved model) ---
                if (chartModel.peers.isNotEmpty()) {
                    val peerStroke = calibratedStrokeStyle.strokeWidth.toPx()
                    val mainStroke = calibratedStrokeStyle.strokeWidth.toPx()
                    val cullMargin = ChartGap.THRESHOLD_MS
                    for (series in chartModel.peers) {
                        val color = Color(series.colorArgb)
                        val brush = peerBrushes[series.sensorId]
                        // The peer's other lane first, under its main run: the
                        // same subtle treatment, a touch fainter and thinner so
                        // the two lanes of one sensor still read as one sensor.
                        for (lane in series.secondaryLanes) {
                            if (lane.kind == com.zkcarl.zhitang.chart.ChartLaneKind.CALIBRATION_PREVIEW) continue
                            for (run in lane.runs) {
                                reusablePeerPath.rewind()
                                var first = true
                                var hasPath = false
                                val points = run.points
                                val fromIndex = points.firstIndexAtOrAfter(searchStart - cullMargin)
                                val toIndex = points.firstIndexAfter(searchEnd + cullMargin)
                                for (index in fromIndex until toIndex) {
                                    val point = points[index]
                                    val px = timeToDataX(point.timestamp)
                                    val py = valToY(point.value)
                                    if (!px.isFinite() || !py.isFinite()) { first = true; continue }
                                    if (first) { reusablePeerPath.moveTo(px, py); first = false } else reusablePeerPath.lineTo(px, py)
                                    hasPath = true
                                }
                                if (!hasPath) continue
                                val style = Stroke(width = peerStroke * 0.84f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                if (brush != null) {
                                    drawPath(path = reusablePeerPath, brush = brush, alpha = 0.68f, style = style)
                                } else {
                                    drawPath(
                                        path = reusablePeerPath,
                                        color = androidx.compose.ui.graphics.lerp(color, peerNeutralBase, 0.46f).copy(alpha = 0.5f * 0.68f),
                                        style = style
                                    )
                                }
                            }
                        }
                        for (run in series.runs) {
                            reusablePeerPath.rewind()
                            scratch.peerRun.reset()
                            var hasPath = false
                            var first = true
                            val points = run.points
                            val fromIndex = points.firstIndexAtOrAfter(searchStart - cullMargin)
                            val toIndex = points.firstIndexAfter(searchEnd + cullMargin)
                            for (index in fromIndex until toIndex) {
                                val point = points[index]
                                val px = timeToDataX(point.timestamp)
                                val py = valToY(point.value)
                                if (!px.isFinite() || !py.isFinite()) { first = true; continue }
                                if (first) { reusablePeerPath.moveTo(px, py); scratch.peerRun.begin(px, py); first = false }
                                else { reusablePeerPath.lineTo(px, py); scratch.peerRun.extend() }
                                hasPath = true
                            }
                            if (!hasPath) continue
                            scratch.peerRun.flush()
                            if (run.look == com.zkcarl.zhitang.chart.ChartLook.MAIN) {
                                // The main look, exactly as the primary line gets it.
                                val style = Stroke(width = mainStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                drawPath(path = reusablePeerPath, brush = gradientBrush, style = style)
                                scratch.peerRun.isolatedPoints.forEach { dot -> drawCircle(color = primaryColor, radius = mainStroke / 2f, center = dot) }
                            } else {
                                val alpha = 0.88f
                                val style = Stroke(width = peerStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                val dotColor = androidx.compose.ui.graphics.lerp(color, peerNeutralBase, 0.46f).copy(alpha = 0.5f * alpha)
                                scratch.peerRun.isolatedPoints.forEach { dot -> drawCircle(color = dotColor, radius = peerStroke / 2f, center = dot) }
                                if (brush != null) {
                                    drawPath(path = reusablePeerPath, brush = brush, alpha = alpha, style = style)
                                } else {
                                    drawPath(path = reusablePeerPath, color = dotColor, style = style)
                                }
                            }
                        }
                    }
                }

                // --- 3. DATA LINES (from the resolved model) ---
                //
                // Nothing here resolves a value or decides a look. The model's
                // runs already carry both; this maps them to pixels and strokes.
                run {
                    val primarySeries = chartModel.primary ?: return@run
                    if (primarySeries.isEmpty) return@run
                    val strokeCap = StrokeCap.Round
                    val strokeJoin = StrokeJoin.Round
                    val timeScale = dataWidth / animDur
                    val yScale = if (cYRange < 0.001f) 0f else chartHeight / cYRange
                    val cullMargin = ChartGap.THRESHOLD_MS

                    val mainStroke = calibratedStrokeStyle.strokeWidth.toPx()
                    val laneStroke = calibratedStrokeStyle.strokeWidth.toPx()
                    val doTintMain = false
                    // Lane colours: the other signal beside the main line. The
                    // theme greys when the primary is the only sensor and has no
                    // picked colour — as before — and otherwise the same greys
                    // nudged toward the sensor's own colour, so a sensor's lanes
                    // read as that sensor's without competing with its main
                    // line. A tinted lane reads louder than a grey one, so it
                    // gets a touch less alpha. The tertiary lane is the fainter
                    // of the two either way.
                    val laneIdentity = primaryPickedColor
                        ?: primaryIdentityColor.takeIf { chartModel.peers.isNotEmpty() }
                    fun laneColor(tertiary: Boolean): Color {
                        val grey = if (tertiary) tertiaryColor else secondaryColor
                        if (laneIdentity == null) return grey
                        return androidx.compose.ui.graphics.lerp(
                            grey,
                            laneIdentity,
                            com.zkcarl.zhitang.SensorVisuals.LANE_IDENTITY_TINT,
                        ).copy(alpha = if (tertiary) 0.4f else 0.62f)
                    }
                    val rawLaneColor = laneColor(tertiary = hasCalibration && renderViewMode == 2)
                    val autoLaneColor = laneColor(tertiary = hasCalibration && renderViewMode == 3)
                    // The primary drawn where it is not main: its own identity
                    // colour, thin, faded — the same treatment a peer gets.
                    val demotedColor = androidx.compose.ui.graphics.lerp(
                        Color(primarySeries.colorArgb),
                        peerNeutralBase,
                        0.46f
                    ).copy(alpha = 0.44f)

                    fun addRun(path: Path, run: com.zkcarl.zhitang.chart.ChartRun, lineRun: ChartLineRun) {
                        var first = true
                        var lastX = -10000f
                        var lastY = -10000f
                        // A run covers the whole timeline; only the stretch under the
                        // viewport is walked. Points inside a run ascend in time, so
                        // the window is two binary searches rather than a test per
                        // point per frame over every reading ever stored.
                        val points = run.points
                        val cullStart = viewportStart - cullMargin
                        val cullEnd = viewportEnd + cullMargin
                        val fromIndex = points.firstIndexAtOrAfter(cullStart)
                        val toIndex = points.firstIndexAfter(cullEnd)
                        for (index in fromIndex until toIndex) {
                            val point = points[index]
                            val px = (point.timestamp - viewportStart) * timeScale
                            val py = (chartHeight - ((point.value - cYMin) * yScale)).coerceIn(-2000f, chartHeight + 2000f)
                            if (!px.isFinite() || !py.isFinite()) { first = true; continue }
                            // Decimation: nothing to see between two points that
                            // land on the same pixel.
                            if (!first && kotlin.math.abs(px - lastX) < 0.8f && kotlin.math.abs(py - lastY) < 1.0f) continue
                            if (first) {
                                path.moveTo(px, py); lineRun.begin(px, py); first = false
                            } else {
                                path.lineTo(px, py); lineRun.extend()
                            }
                            lastX = px; lastY = py
                        }
                    }
                    fun drawIsolated(run: ChartLineRun, color: Color, strokeWidth: Float) {
                        run.isolatedPoints.forEach { point -> drawCircle(color = color, radius = strokeWidth / 2f, center = point) }
                    }

                    // Secondary lanes first, under everything.
                    for (lane in primarySeries.secondaryLanes) {
                        val path = when (lane.kind) {
                            com.zkcarl.zhitang.chart.ChartLaneKind.RAW -> reusableRawPath
                            com.zkcarl.zhitang.chart.ChartLaneKind.AUTO -> reusableAutoPath
                            com.zkcarl.zhitang.chart.ChartLaneKind.CALIBRATION_PREVIEW -> reusableDemotedPath
                        }
                        path.rewind()
                        scratch.laneRun.reset()
                        lane.runs.forEach { addRun(path, it, scratch.laneRun) }
                        scratch.laneRun.flush()
                        when (lane.kind) {
                            com.zkcarl.zhitang.chart.ChartLaneKind.CALIBRATION_PREVIEW -> {
                                // A question, not a record: faint and thin, so
                                // it can never read as the value.
                                val previewColor = primaryColor.copy(alpha = 0.45f)
                                val previewStroke = 1.dp.toPx()
                                drawPath(path, previewColor, style = Stroke(width = previewStroke, cap = strokeCap, join = strokeJoin))
                                drawIsolated(scratch.laneRun, previewColor, previewStroke)
                            }
                            else -> {
                                val color = if (lane.kind == com.zkcarl.zhitang.chart.ChartLaneKind.RAW) rawLaneColor else autoLaneColor
                                drawPath(path, color, style = Stroke(width = laneStroke, cap = strokeCap, join = strokeJoin))
                                drawIsolated(scratch.laneRun, color, laneStroke)
                            }
                        }
                    }

                    // Then the primary where it is not main, then where it is.
                    reusableDemotedPath.rewind()
                    reusablePath.rewind()
                    scratch.demotedRun.reset()
                    scratch.mainRun.reset()
                    for (run in primarySeries.runs) {
                        if (run.look == com.zkcarl.zhitang.chart.ChartLook.MAIN) addRun(reusablePath, run, scratch.mainRun)
                        else addRun(reusableDemotedPath, run, scratch.demotedRun)
                    }
                    scratch.demotedRun.flush()
                    scratch.mainRun.flush()
                    drawPath(reusableDemotedPath, demotedColor, style = Stroke(width = laneStroke, cap = strokeCap, join = strokeJoin))
                    drawIsolated(scratch.demotedRun, demotedColor, laneStroke)
                    // Design V2: under-curve fill 8% → 0 (only allowed gradient).
                    // Reuse Path/PathMeasure/color list — animated zoom used to allocate these every frame.
                    run {
                        val androidPath = reusablePath.asAndroidPath()
                        if (!androidPath.isEmpty) {
                            reusablePathMeasure.setPath(androidPath, false)
                            if (reusablePathMeasure.length > 1f) {
                                reusablePathMeasure.getPosTan(0f, reusablePosStart, null)
                                reusablePathMeasure.getPosTan(reusablePathMeasure.length, reusablePosEnd, null)
                                reusableFillPath.rewind()
                                reusableFillPath.addPath(reusablePath)
                                reusableFillPath.lineTo(reusablePosEnd[0], chartHeight)
                                reusableFillPath.lineTo(reusablePosStart[0], chartHeight)
                                reusableFillPath.close()
                                val fillTop = cgmLineColor.copy(alpha = com.zkcarl.zhitang.ui.theme.ChartV2.fillTopAlpha)
                                val fillBottom = cgmLineColor.copy(alpha = com.zkcarl.zhitang.ui.theme.ChartV2.fillBottomAlpha)
                                reusableFillColors.clear()
                                reusableFillColors.add(fillTop)
                                reusableFillColors.add(fillBottom)
                                drawPath(
                                    path = reusableFillPath,
                                    brush = Brush.verticalGradient(
                                        colors = reusableFillColors,
                                        startY = minOf(reusablePosStart[1], reusablePosEnd[1]).coerceAtLeast(0f),
                                        endY = chartHeight,
                                    ),
                                )
                            }
                        }
                    }
                    if (doTintMain) {
                        drawPath(reusablePath, brush = gradientBrush, style = Stroke(width = mainStroke, cap = strokeCap, join = strokeJoin))
                    } else {
                        drawPath(reusablePath, cgmLineColor, style = Stroke(width = mainStroke, cap = strokeCap, join = strokeJoin))
                    }
                    drawIsolated(scratch.mainRun, cgmLineColor, mainStroke)
                }

                fun addSmoothedPredictionOffsets(path: Path, samples: List<Offset>, moveToFirst: Boolean) {
                    if (samples.isEmpty()) return
                    val first = samples.first()
                    if (moveToFirst) {
                        path.moveTo(first.x, first.y)
                    } else {
                        path.lineTo(first.x, first.y)
                    }
                    if (samples.size == 1) return
                    if (samples.size == 2) {
                        val last = samples.last()
                        path.lineTo(last.x, last.y)
                        return
                    }
                    for (index in 1 until samples.lastIndex) {
                        val current = samples[index]
                        val next = samples[index + 1]
                        val midX = (current.x + next.x) * 0.5f
                        val midY = (current.y + next.y) * 0.5f
                        path.quadraticTo(current.x, current.y, midX, midY)
                    }
                    val last = samples.last()
                    path.lineTo(last.x, last.y)
                }

                val predictionRawColor = when {
                    hasCalibration && renderViewMode == 2 -> tertiaryColor
                    hasCalibration || renderViewMode == 2 -> secondaryColor
                    else -> primaryColor
                }
                val predictionAutoColor = when {
                    hasCalibration && renderViewMode == 3 -> tertiaryColor
                    hasCalibration || renderViewMode == 3 -> secondaryColor
                    else -> primaryColor
                }

                resolvedPredictionSeries.forEach { series ->
                    val validPredictionPoints = series.points.filter { point ->
                            point.value.isFinite() &&
                            point.value > 0.1f
                    }
                    val firstVisiblePredictionIndex = validPredictionPoints.indexOfFirst { it.timestamp >= viewportStart }
                    val lastVisiblePredictionIndex = validPredictionPoints.indexOfLast { it.timestamp <= viewportEnd }
                    if (firstVisiblePredictionIndex == -1 || lastVisiblePredictionIndex == -1) return@forEach
                    val predictionStartIndex = (firstVisiblePredictionIndex - 1).coerceAtLeast(0)
                    val predictionEndIndex = (lastVisiblePredictionIndex + 1).coerceAtMost(validPredictionPoints.lastIndex)
                    val visiblePredictionPoints = validPredictionPoints.subList(
                        predictionStartIndex,
                        predictionEndIndex + 1
                    )
                    if (visiblePredictionPoints.size < 2) return@forEach

                    val predictionTint = mealAssistColor
                    val isPrimaryPrediction = series.kind == GlucosePredictionSeriesKind.CALIBRATED ||
                        (series.kind == GlucosePredictionSeriesKind.RAW && (renderViewMode == 1 || renderViewMode == 3)) ||
                        (series.kind == GlucosePredictionSeriesKind.AUTO && (renderViewMode == 0 || renderViewMode == 2))

                    scratch.lineSamples.clear()
                    for (point in visiblePredictionPoints) {
                        val x = timeToDataX(point.timestamp)
                        val y = valToY(point.value)
                        if (x.isFinite() && y.isFinite()) scratch.lineSamples.add(Offset(x, y))
                    }
                    if (scratch.lineSamples.size < 2) return@forEach

                    val band = predictionBand(series)
                    scratch.upperSamples.clear()
                    for (point in visiblePredictionPoints) {
                        val x = timeToDataX(point.timestamp)
                        val y = valToY(band.bounds(point.value, point.confidence, isMmol).upper)
                        if (x.isFinite() && y.isFinite()) scratch.upperSamples.add(Offset(x, y))
                    }
                    scratch.lowerSamples.clear()
                    for (point in visiblePredictionPoints.asReversed()) {
                        val x = timeToDataX(point.timestamp)
                        val y = valToY(band.bounds(point.value, point.confidence, isMmol).lower)
                        if (x.isFinite() && y.isFinite()) scratch.lowerSamples.add(Offset(x, y))
                    }
                    if ((isPrimaryPrediction || band.isAnchored) && scratch.upperSamples.size >= 2 && scratch.lowerSamples.size >= 2) {
                        scratch.predictionBandPath.rewind()
                        addSmoothedPredictionOffsets(scratch.predictionBandPath, scratch.upperSamples, moveToFirst = true)
                        addSmoothedPredictionOffsets(scratch.predictionBandPath, scratch.lowerSamples, moveToFirst = false)
                        scratch.predictionBandPath.close()
                        if (band.isAnchored) {
                            drawPath(scratch.predictionBandPath, Brush.horizontalGradient(
                                colors = listOf(predictionTint.copy(alpha = com.zkcarl.zhitang.chart.UncertaintyBands.FILL_ALPHA),
                                    predictionTint.copy(alpha = com.zkcarl.zhitang.chart.UncertaintyBands.FORECAST_ALPHA)),
                                startX = timeToDataX(series.points.first().timestamp),
                                endX = timeToDataX(series.points.first().timestamp + com.zkcarl.zhitang.chart.UncertaintyBands.FORECAST_FADE_MS),
                            ))
                        } else drawPath(scratch.predictionBandPath, predictionTint.copy(alpha = com.zkcarl.zhitang.chart.UncertaintyBands.FORECAST_ALPHA))
                    }
                    scratch.predictionLinePath.rewind()
                    addSmoothedPredictionOffsets(scratch.predictionLinePath, scratch.lineSamples, moveToFirst = true)
                    val startX = scratch.lineSamples.first().x
                    val endX = scratch.lineSamples.last().x.takeIf { abs(it - startX) > 1f } ?: (startX + 1f)
                    val startAlpha = if (isPrimaryPrediction) 0.58f else 0.34f
                    val midAlpha = if (isPrimaryPrediction) 0.38f else 0.24f
                    drawPath(
                        path = scratch.predictionLinePath,
                        brush = Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0f to predictionTint.copy(alpha = startAlpha),
                                0.55f to predictionTint.copy(alpha = midAlpha),
                                1f to predictionTint.copy(alpha = 0.04f)
                            ),
                            startX = startX,
                            endX = endX
                        ),
                        style = Stroke(
                            width = mealAssistStrokeStyle.strokeWidth.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = dashEffect
                        )
                    )
                }

                // --- 3b. PEER PREDICTION LINES ---
                // Extend the simulation to every peer line too (dashed, in the
                // peer's desaturated identity color, no uncertainty band).
                if (peerPredictionSeries.isNotEmpty() && peerChartSeries.isNotEmpty()) {
                    peerChartSeries.forEach { peer ->
                        val peerSeriesList = peerPredictionSeries[peer.sensorId] ?: return@forEach
                        val peerPredColor = androidx.compose.ui.graphics.lerp(peer.color, peerNeutralBase, 0.46f)
                        peerSeriesList.forEach predict@{ series ->
                            val valid = series.points.filter { it.value.isFinite() && it.value > 0.1f }
                            val firstVis = valid.indexOfFirst { it.timestamp >= viewportStart }
                            val lastVis = valid.indexOfLast { it.timestamp <= viewportEnd }
                            if (firstVis == -1 || lastVis == -1) return@predict
                            val s = (firstVis - 1).coerceAtLeast(0)
                            val e = (lastVis + 1).coerceAtMost(valid.lastIndex)
                            val vis = valid.subList(s, e + 1)
                            if (vis.size < 2) return@predict
                            scratch.peerSamples.clear()
                            for (p in vis) {
                                val x = timeToDataX(p.timestamp)
                                val y = valToY(p.value)
                                if (x.isFinite() && y.isFinite()) scratch.peerSamples.add(Offset(x, y))
                            }
                            if (scratch.peerSamples.size < 2) return@predict
                            scratch.peerPredictionPath.rewind()
                            addSmoothedPredictionOffsets(scratch.peerPredictionPath, scratch.peerSamples, moveToFirst = true)
                            val startX = scratch.peerSamples.first().x
                            val endX = scratch.peerSamples.last().x.takeIf { abs(it - startX) > 1f } ?: (startX + 1f)
                            drawPath(
                                path = scratch.peerPredictionPath,
                                brush = Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0f to peerPredColor.copy(alpha = 0.30f),
                                        0.55f to peerPredColor.copy(alpha = 0.20f),
                                        1f to peerPredColor.copy(alpha = 0.04f)
                                    ),
                                    startX = startX,
                                    endX = endX
                                ),
                                style = Stroke(
                                    width = mealAssistStrokeStyle.strokeWidth.toPx() * 0.85f,
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round,
                                    pathEffect = dashEffect
                                )
                            )
                        }
                    }
                }

                // --- 4. MIN/MAX INDICATORS (Restored & Optimized) ---
                if (endIdx > startIdx) {
                    // Helper to draw
                    fun drawIndicator(point: GlucosePoint, valToDraw: Float) {
                        val y = valToY(valToDraw)
                        val x = timeToDataX(point.timestamp)

                        if (y.isFinite() && x.isFinite() && y in 0f..chartHeight && x in 0f..width) {
                            val label = com.zkcarl.zhitang.ui.util.GlucoseFormatter.format(valToDraw, isMmol)

                            // Text - Vertically centered with guide line, 4dp left padding
                            axisTextPaint.getTextBounds(label, 0, label.length, indicatorLabelBounds)
                            val centeredY = y + (indicatorLabelBounds.height() / 2f)
                            val indicatorPadding = ChartYLabelStart.toPx()
                            val textWidth = axisTextPaint.measureText(label)

                            drawContext.canvas.nativeCanvas.drawText(
                                label, indicatorPadding, centeredY,
                                axisTextPaint.apply { color = indicatorTextColorArgb }
                            )
                            // Guide line - starts after text
                            val lineStartX = indicatorPadding + textWidth + 8f * density
                            drawLine(
                                color = minMaxLineColor,
                                start = Offset(lineStartX, y),
                                end = Offset(x, y),
                                strokeWidth = 1f,
                                pathEffect = dashEffect
                            )
                            // Restore paint color (axisTextPaint is shared)
                            axisTextPaint.color = axisTextColorArgb
                        }
                    }

                    maxPoint?.let { drawIndicator(it, maxVal) }
                    if (hasMinIndicator) minPoint?.let { drawIndicator(it, minVal) }
                }

                // --- 5. TARGET RANGE ---
                val yHigh = valToY(targetHigh)
                val yLow = valToY(targetLow)
                // Only draw if valid
                if (yHigh.isFinite() && yLow.isFinite()) {
                    drawRect(targetBandColor, topLeft = Offset(0f, yHigh), size = Size(width, yLow - yHigh))
                }

                // --- 6. CALIBRATION MARKERS ---
                // Draw permanent vertical lines for calibration points in visible range (respects mode)
                visibleCalibrations.forEach { cal ->
                    if (cal.timestamp !in viewportStart..viewportEnd) return@forEach
                    val calX = timeToDataX(cal.timestamp)
                    if (calX in 0f..width) {
                        drawMomentLine(
                            color = primaryColor.copy(alpha = 0.4f),
                            x = calX,
                            strokeWidth = 1.5.dp.toPx()
                        )
                    }
                }

                // Drawn before the other journal marks, and whether or not a dose's entry is
                // in view: a curve's trail runs on past the end its entry reports.
                if (insulinStyle != InsulinChartStyle.SEPARATE) {
                    // Insulin as one stacked band along the bottom: how fast it is acting, in
                    // units an hour. Each insulin is its own layer in its own colour, the
                    // longest-acting at the bottom, so overlapping doses add up instead of
                    // drawing across each other and mixing their colours.
                    val doses = insulinDoses.filter { dose ->
                        dose.timestamp <= viewportStart + currentDur && dose.endMillis + dose.trailMillis >= viewportStart
                    }
                    if (doses.isNotEmpty()) {
                        val layerTints = insulinLayers.keys.map { Color(it.second) }
                        val bandHeight = insulinBandHeightFor(chartHeight)
                        val sampleTimes = InsulinActivityStack.sampleTimes(
                            doses,
                            viewportStart,
                            viewportStart + currentDur,
                            stepMillis = (2.dp.toPx() / dataWidth * animDur).toLong()
                        )
                        val sampleCount = sampleTimes.size
                        val sampleXs = FloatArray(sampleCount) { index ->
                            ((sampleTimes[index] - viewportStart).toFloat() / animDur * dataWidth).coerceIn(0f, dataWidth)
                        }
                        val fadePx = 24.dp.toPx()
                        val band = InsulinActivityStack.stack(doses, layerTints.size, sampleTimes)
                        val scale = insulinBandScale.takeIf { it > 0f }
                            ?: InsulinActivityStack.scaleFor(band.tops.last().maxOrNull() ?: 0f)
                        fun rateToY(rate: Float): Float = insulinRateToY(rate, scale, chartHeight, bandHeight)
                        fun timeToX(time: Long): Float = (time - viewportStart).toFloat() / animDur * dataWidth

                        // As the per-dose curves were: a light fill and a soft edge that fade
                        // in and out where an insulin starts and stops acting, but not at the
                        // chart's edges, where it carries on out of view.
                        fun fadingBrush(
                            tint: Color,
                            alpha: Float,
                            first: Int,
                            last: Int,
                            fadeOut: Boolean = last < sampleCount - 1
                        ): Brush {
                            val startX = sampleXs[first]
                            val endX = sampleXs[last].coerceAtLeast(startX + 1f)
                            val fade = (fadePx / (endX - startX)).coerceAtMost(0.3f)
                            val solid = tint.copy(alpha = tint.alpha * alpha)
                            val clear = tint.copy(alpha = 0f)
                            val stops = buildList {
                                if (first > 0) {
                                    add(0f to clear)
                                    add(fade to solid)
                                } else {
                                    add(0f to solid)
                                }
                                if (fadeOut) {
                                    add(1f - fade to solid)
                                    add(1f to clear)
                                } else {
                                    add(1f to solid)
                                }
                            }
                            return Brush.horizontalGradient(*stops.toTypedArray(), startX = startX, endX = endX)
                        }

                        // The runs of samples where [adds] holds, each widened by a sample
                        // so it rises from and falls back to the layer below.
                        fun runs(adds: (Int) -> Boolean): List<IntRange> = buildList {
                            var first = -1
                            for (i in 0..sampleCount) {
                                val on = i < sampleCount && adds(i)
                                if (on && first < 0) first = i
                                if (!on && first >= 0) {
                                    add((first - 1).coerceAtLeast(0)..i.coerceAtMost(sampleCount - 1))
                                    first = -1
                                }
                            }
                        }

                        fun Path.line(range: IntRange, value: (Int) -> Float) {
                            moveTo(sampleXs[range.first], rateToY(value(range.first)))
                            for (i in range.first + 1..range.last) lineTo(sampleXs[i], rateToY(value(i)))
                        }

                        fun Path.band(range: IntRange, top: (Int) -> Float, bottom: (Int) -> Float) {
                            line(range, top)
                            for (i in range.last downTo range.first) lineTo(sampleXs[i], rateToY(bottom(i)))
                            close()
                        }

                        // Where a curve's source stopped observing while it still acted, the
                        // fill carries on as a trail that eases out and fades, behind the fills
                        // and without an edge: the data ends there, the insulin needn't. Not
                        // part of any total or the scale.
                        layerTints.forEachIndexed { layer, tint ->
                            val upper = band.tops[layer]
                            val trailing = band.trailing[layer]
                            runs { trailing[it] > 0.0001f }.forEach { range ->
                                // The fade spans the trails themselves, on screen or not, so a
                                // trail keeps its strength as it pans and doesn't seem to end at
                                // the chart's edge.
                                val from = sampleTimes[range.first]
                                val to = sampleTimes[range.last]
                                val trails = doses.filter { dose ->
                                    dose.layer == layer && dose.trailMillis > 0L &&
                                        dose.endMillis <= to && dose.endMillis + dose.trailMillis >= from
                                }
                                val startX = timeToX(trails.minOfOrNull { it.endMillis } ?: from)
                                val endX = timeToX(trails.maxOfOrNull { it.endMillis + it.trailMillis } ?: to)
                                scratch.insulinFillPath.rewind()
                                scratch.insulinFillPath.band(range, { upper[it] + trailing[it] }, { upper[it] })
                                drawPath(
                                    scratch.insulinFillPath,
                                    Brush.horizontalGradient(
                                        0f to tint.copy(alpha = tint.alpha * 0.18f),
                                        1f to tint.copy(alpha = 0f),
                                        startX = startX,
                                        endX = endX.coerceAtLeast(startX + 1f)
                                    )
                                )
                            }
                        }
                        // Collect edge geometry after fills so edges stay crisp on top.
                        // Paths are rebuilt into scratch buffers and drawn immediately —
                        // storing one shared Path across runs would overwrite earlier edges.
                        val edgeStroke = Stroke(width = INSULIN_EDGE_WIDTH_DP.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        layerTints.forEachIndexed { layer, tint ->
                            val upper = band.tops[layer]
                            val lower = band.tops.getOrNull(layer - 1)
                            val trailing = band.trailing[layer]
                            fun below(i: Int): Float = lower?.get(i) ?: 0f
                            fun adds(i: Int): Boolean = upper[i] - below(i) > 0.0001f
                            runs(::adds).forEach { range ->
                                // A fill whose data stops into a trail runs straight on into it.
                                val intoTrail = trailing[range.last] > 0.0001f
                                scratch.insulinFillPath.rewind()
                                scratch.insulinFillPath.band(range, { upper[it] }, ::below)
                                drawPath(
                                    scratch.insulinFillPath,
                                    fadingBrush(tint, 0.18f, range.first, range.last, fadeOut = range.last < sampleCount - 1 && !intoTrail)
                                )
                            }
                        }
                        // Edges over every fill, so each insulin's top stays crisp under the
                        // one stacked on it.
                        layerTints.forEachIndexed { layer, tint ->
                            val upper = band.tops[layer]
                            val lower = band.tops.getOrNull(layer - 1)
                            fun below(i: Int): Float = lower?.get(i) ?: 0f
                            fun adds(i: Int): Boolean = upper[i] - below(i) > 0.0001f
                            runs(::adds).forEach { range ->
                                scratch.insulinEdgePath.rewind()
                                scratch.insulinEdgePath.line(range) { upper[it] }
                                drawPath(
                                    scratch.insulinEdgePath,
                                    fadingBrush(tint, INSULIN_EDGE_ALPHA, range.first, range.last),
                                    style = edgeStroke,
                                )
                            }
                        }
                        // Each dose on its own, as a light line from zero, over the band it
                        // adds to.
                        if (insulinStyle == InsulinChartStyle.STACKED_WITH_DOSES) {
                            val doseStroke = Stroke(width = INSULIN_SECONDARY_LINE_WIDTH_DP.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                            fun firstSampleFrom(time: Long): Int {
                                var low = 0
                                var high = sampleCount
                                while (low < high) {
                                    val middle = (low + high) ushr 1
                                    if (sampleTimes[middle] < time) low = middle + 1 else high = middle
                                }
                                return low
                            }
                            doses.forEach { dose ->
                                val until = InsulinActivityStack.countsUntil(dose, doses)
                                // From the sample before it starts to the one after it stops, so
                                // the line rises from zero and falls back to it.
                                val first = (firstSampleFrom(dose.timestamp) - 1).coerceAtLeast(0)
                                val last = firstSampleFrom(until + 1).coerceAtMost(sampleCount - 1)
                                if (last <= first) return@forEach
                                fun own(i: Int): Float =
                                    if (sampleTimes[i] in dose.timestamp..until) InsulinActivityStack.rate(dose, sampleTimes[i]) else 0f
                                scratch.insulinDosePath.rewind()
                                scratch.insulinDosePath.line(first..last, ::own)
                                drawPath(
                                    scratch.insulinDosePath,
                                    fadingBrush(layerTints[dose.layer], INSULIN_SECONDARY_LINE_ALPHA, first, last),
                                    style = doseStroke
                                )
                            }
                        }
                    }
                }

                val visibleJournalMarkers = journalMarkers.filter { marker ->
                    val bandStart = marker.activeStartMillis ?: marker.timestamp
                    val bandEnd = marker.activeEndMillis ?: marker.timestamp
                    bandEnd >= viewportStart && bandStart <= viewportEnd
                }
                if (visibleJournalMarkers.isNotEmpty()) {
                    val visibleInsulinMarkers = visibleJournalMarkers.filter { it.type == JournalEntryType.INSULIN }
                    val visibleTempBasalMarkers = visibleJournalMarkers.filter { it.type == JournalEntryType.TEMP_BASAL }
                    val visibleEventMarkers = visibleJournalMarkers.filter {
                        it.type != JournalEntryType.INSULIN && it.type != JournalEntryType.TEMP_BASAL
                    }

                    if (visibleTempBasalMarkers.isNotEmpty()) {
                        // AAPS temp basal as "icicles": bars hung from the top edge, length
                        // proportional to the delivered rate in U/h; a 0 U/h segment draws nothing.
                        val maxRate = visibleTempBasalMarkers
                            .mapNotNull { it.amount }
                            .filter { it > 0f }
                            .maxOrNull()
                            ?.coerceAtLeast(1f)
                            ?: 1f
                        val maxBarHeight = chartHeight * 0.32f
                        val minBarWidth = 1.5.dp.toPx()
                        // xDrip style: a see-through fill so the curve stays readable under
                        // it, edged by a solid step line along the bar's sides and bottom.
                        val edgeWidth = 1.5.dp.toPx()
                        // activeEndMillis is already cut at the replacing temp basal's start
                        // (tempBasalEndsMillis), so the window filter above never resurrects
                        // a replaced segment.
                        visibleTempBasalMarkers.forEach { marker ->
                            val rate = marker.amount ?: 0f
                            if (rate <= 0f) return@forEach
                            val start = marker.activeStartMillis ?: marker.timestamp
                            val end = marker.activeEndMillis ?: return@forEach
                            if (end <= start) return@forEach
                            val startX = timeToDataX(start).coerceIn(0f, dataWidth)
                            val endX = timeToDataX(end).coerceIn(0f, dataWidth)
                            if (endX <= 0f || startX >= dataWidth) return@forEach
                            val left = minOf(startX, endX)
                            val right = maxOf(startX, endX)
                            val barHit = (rate / maxRate).coerceIn(0f, 1f)
                            val barHeight = (barHit * maxBarHeight).coerceAtLeast(2.dp.toPx())
                            val barRight = left + (right - left).coerceAtLeast(minBarWidth)
                            val tint = Color(marker.accentColor)
                            drawRect(
                                color = tint.copy(alpha = 0.22f),
                                topLeft = Offset(left, 0f),
                                size = Size(barRight - left, barHeight)
                            )
                            val edge = tint.copy(alpha = 0.9f)
                            drawLine(edge, Offset(left, 0f), Offset(left, barHeight), edgeWidth)
                            drawLine(edge, Offset(left, barHeight), Offset(barRight, barHeight), edgeWidth)
                            drawLine(edge, Offset(barRight, barHeight), Offset(barRight, 0f), edgeWidth)
                        }
                    }

                    if (insulinStyle == InsulinChartStyle.SEPARATE && visibleInsulinMarkers.isNotEmpty()) {
                        // Each dose's own curve, sized by its dose, as before the band.
                        val strokeWidth = 1.8.dp.toPx()
                        val offscreenPaddingPx = 32.dp.toPx()
                        val curveBottomInset = 0.5.dp.toPx()
                        val curveReferenceY = chartHeight - curveBottomInset

                        visibleInsulinMarkers.forEach { marker ->
                            val tint = Color(marker.accentColor)
                            val startTime = marker.timestamp
                            val endTime = marker.activeEndMillis ?: marker.timestamp
                            val curveHeight = insulinSeparateCurveHeight(marker.amount, chartHeight)
                            val curveBaseY = curveReferenceY.coerceAtLeast(curveHeight + 1.dp.toPx())
                            val markerX = timeToDataX(marker.timestamp)

                            if (marker.curvePoints.isNotEmpty() && endTime > startTime) {
                                val fillPath = scratch.insulinSeparateFillPath.also { it.rewind() }
                                val curveStartX = timeToDataX(startTime).coerceIn(-offscreenPaddingPx, dataWidth + offscreenPaddingPx)
                                val curveEndX = timeToDataX(endTime).coerceIn(-offscreenPaddingPx, dataWidth + offscreenPaddingPx)
                                val resolvedCurveEndX = if (abs(curveEndX - curveStartX) < 1f) {
                                    curveStartX + 1f
                                } else {
                                    curveEndX
                                }
                                val fillBrush = Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0f to tint.copy(alpha = 0f),
                                        0.18f to tint.copy(alpha = tint.alpha * 0.18f),
                                        0.82f to tint.copy(alpha = tint.alpha * 0.15f),
                                        1f to tint.copy(alpha = 0f)
                                    ),
                                    startX = curveStartX,
                                    endX = resolvedCurveEndX
                                )
                                val curveSamples = buildList {
                                    add(Triple(curveStartX, curveBaseY, 0f))
                                    marker.curvePoints.forEach { point ->
                                        val pointTime = marker.timestamp + (point.minute * 60_000L)
                                        val x = timeToDataX(pointTime).coerceIn(-offscreenPaddingPx, dataWidth + offscreenPaddingPx)
                                        val activity = point.activity.coerceIn(0f, 1f)
                                        val y = curveBaseY - (activity * curveHeight)
                                        add(Triple(x, y, activity))
                                    }
                                    add(Triple(resolvedCurveEndX, curveBaseY, 0f))
                                }.sortedBy { it.first }

                                fun Path.addSmoothedCurve(
                                    samples: List<Triple<Float, Float, Float>>,
                                    moveToFirst: Boolean
                                ) {
                                    if (samples.isEmpty()) return
                                    val first = samples.first()
                                    if (moveToFirst) {
                                        moveTo(first.first, first.second)
                                    } else {
                                        lineTo(first.first, first.second)
                                    }
                                    if (samples.size == 1) return
                                    if (samples.size == 2) {
                                        val last = samples.last()
                                        lineTo(last.first, last.second)
                                        return
                                    }
                                    for (index in 1 until samples.lastIndex) {
                                        val current = samples[index]
                                        val next = samples[index + 1]
                                        val midX = (current.first + next.first) * 0.5f
                                        val midY = (current.second + next.second) * 0.5f
                                        quadraticTo(current.first, current.second, midX, midY)
                                    }
                                    val last = samples.last()
                                    lineTo(last.first, last.second)
                                }

                                fillPath.moveTo(curveSamples.first().first, curveBaseY)
                                fillPath.addSmoothedCurve(curveSamples, moveToFirst = false)
                                fillPath.lineTo(resolvedCurveEndX, curveBaseY)
                                fillPath.close()
                                val strokePath = scratch.insulinSeparateStrokePath.also { it.rewind() }
                                strokePath.addSmoothedCurve(curveSamples, moveToFirst = true)
                                val strokeBrush = Brush.horizontalGradient(
                                    colorStops = arrayOf(
                                        0f to tint.copy(alpha = 0f),
                                        0.16f to tint.copy(alpha = tint.alpha * 0.34f),
                                        0.5f to tint.copy(alpha = tint.alpha * 0.62f),
                                        0.84f to tint.copy(alpha = tint.alpha * 0.28f),
                                        1f to tint.copy(alpha = 0f)
                                    ),
                                    startX = curveStartX,
                                    endX = resolvedCurveEndX
                                )
                                drawLine(
                                    color = tint.copy(alpha = tint.alpha * 0.08f),
                                    start = Offset(curveStartX, curveBaseY),
                                    end = Offset(resolvedCurveEndX, curveBaseY),
                                    strokeWidth = 0.8.dp.toPx()
                                )
                                drawPath(fillPath, fillBrush)
                                drawPath(
                                    path = strokePath,
                                    brush = strokeBrush,
                                    style = Stroke(
                                        width = strokeWidth,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            } else if (markerX in 0f..dataWidth) {
                                drawCircle(
                                    color = tint.copy(alpha = tint.alpha * 0.72f),
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(markerX, curveBaseY)
                                )
                            }
                        }
                    }

                    if (insulinStyle != InsulinChartStyle.SEPARATE) {
                        // Dose without a curve: thin vertical stem — not a fat dot.
                        visibleInsulinMarkers.forEach { marker ->
                            if (marker.curvePoints.size >= 2) return@forEach
                            val markerX = timeToDataX(marker.timestamp)
                            if (markerX !in 0f..dataWidth) return@forEach
                            val tint = Color(marker.accentColor)
                            val baseY = chartHeight - 2.dp.toPx()
                            drawLine(
                                color = tint.copy(alpha = 0.55f),
                                start = Offset(markerX, baseY - 10.dp.toPx()),
                                end = Offset(markerX, baseY),
                                strokeWidth = 1.25.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                    }

                    if (visibleEventMarkers.isNotEmpty()) {
                        val eventRailY = coerceChartYToDrawableRange(
                            chartHeight - 10.dp.toPx(),
                            chartHeight,
                            8.dp.toPx()
                        )
                        val markerEdgeInset = 6.dp.toPx()
                        visibleEventMarkers.forEach { marker ->
                            val markerX = timeToDataX(marker.timestamp)
                            if (markerX !in 0f..dataWidth) return@forEach
                            val tint = Color(marker.accentColor)
                            val markerY = (marker.chartGlucoseValue ?: journalTraceValue(marker))
                                ?.let(::valToY)
                                ?.takeIf { it.isFinite() }
                                ?.let { coerceChartYToDrawableRange(it, chartHeight, markerEdgeInset) }
                                ?: marker.chartYFraction
                                    ?.let { fraction -> chartHeight - (fraction.coerceIn(0f, 1f) * chartHeight) }
                                    ?.takeIf { it.isFinite() }
                                    ?.let { coerceChartYToDrawableRange(it, chartHeight, markerEdgeInset) }
                                ?: eventRailY
                            // Light stem; glyph stays tiny so chips carry the label.
                            drawLine(
                                color = tint.copy(alpha = 0.28f),
                                start = Offset(markerX, (markerY - 14.dp.toPx()).coerceAtLeast(0f)),
                                end = Offset(markerX, markerY),
                                strokeWidth = 1.dp.toPx(),
                            )
                            if (marker.type == JournalEntryType.ACTIVITY && marker.durationMinutes != null) {
                                val endX = timeToDataX(marker.timestamp + marker.durationMinutes.coerceAtLeast(1) * 60_000L)
                                    .coerceIn(0f, dataWidth)
                                drawLine(
                                    color = tint.copy(alpha = 0.18f),
                                    start = Offset(markerX, markerY),
                                    end = Offset(endX, markerY),
                                    strokeWidth = 1.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            when (marker.type) {
                                JournalEntryType.FINGERSTICK -> {
                                    // Tiny cross for fingerstick / calibration.
                                    val arm = 3.2.dp.toPx()
                                    drawLine(
                                        color = tint.copy(alpha = 0.9f),
                                        start = Offset(markerX - arm, markerY),
                                        end = Offset(markerX + arm, markerY),
                                        strokeWidth = 1.15.dp.toPx(),
                                        cap = StrokeCap.Round,
                                    )
                                    drawLine(
                                        color = tint.copy(alpha = 0.9f),
                                        start = Offset(markerX, markerY - arm),
                                        end = Offset(markerX, markerY + arm),
                                        strokeWidth = 1.15.dp.toPx(),
                                        cap = StrokeCap.Round,
                                    )
                                }
                                JournalEntryType.CARBS -> {
                                    val s = 3.4.dp.toPx()
                                    scratch.trianglePath.rewind()
                                    scratch.trianglePath.moveTo(markerX, markerY - s)
                                    scratch.trianglePath.lineTo(markerX + s * 0.9f, markerY + s * 0.7f)
                                    scratch.trianglePath.lineTo(markerX - s * 0.9f, markerY + s * 0.7f)
                                    scratch.trianglePath.close()
                                    drawPath(scratch.trianglePath, tint.copy(alpha = 0.88f))
                                }
                                else -> {
                                    drawCircle(
                                        color = tint.copy(alpha = 0.85f),
                                        radius = 2.4.dp.toPx(),
                                        center = Offset(markerX, markerY)
                                    )
                                }
                            }
                        }
                    }
                }

                if (journalActionTimestamp != null && selectedPoint == null && journalActionTimestamp in viewportStart..viewportEnd) {
                    val actionX = timeToDataX(journalActionTimestamp)
                    if (actionX in 0f..width) {
                        val actionEdgeInset = 12.dp.toPx()
                        val actionMarkerY = journalActionDisplayValue
                            ?.let(::valToY)
                            ?.takeIf { it.isFinite() }
                            ?.let { coerceChartYToDrawableRange(it, chartHeight, actionEdgeInset) }
                            ?: coerceChartYToDrawableRange(chartHeight - actionEdgeInset, chartHeight, actionEdgeInset)
                        drawMomentLine(
                            color = primaryColor.copy(alpha = 0.22f + (0.14f * journalActionIndicatorProgress)),
                            x = actionX,
                            strokeWidth = 1.5.dp.toPx(),
                            pathEffect = dashEffect
                        )
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.18f * journalActionIndicatorProgress),
                            radius = (10.dp.toPx() * (0.72f + (0.28f * journalActionIndicatorProgress))),
                            center = Offset(actionX, actionMarkerY)
                        )
                        drawCircle(
                            color = primaryColor.copy(alpha = 0.96f),
                            radius = 4.5.dp.toPx(),
                            center = Offset(actionX, actionMarkerY)
                        )
                    }
                }

                // --- 7. CURSOR ---
                val cursorX = selectedPoint?.let { timeToDataX(it.timestamp) }
                if (cursorX != null && cursorX in 0f..width) {
                    drawMomentLine(hoverLineColor, cursorX, 2.dp.toPx())

                    selectedPoint?.let { p ->
                        val dotRadius = 4.dp.toPx()
                        // Every dot is read from the resolved model — the same points the
                        // lines were stroked from — so a dot cannot sit on a line that was
                        // not drawn: an uncalibrated source, an unsmoothed peer, a lane the
                        // "hide source values" setting removed.
                        fun dot(value: Float, color: Color, radius: Float) {
                            if (!value.isFinite() || value <= 0.1f) return
                            val py = valToY(value)
                            if (py.isFinite()) drawCircle(color, radius, Offset(cursorX, py))
                        }
                        chartModel.primary?.cursorAt(p.timestamp)?.let { cursor ->
                            cursor.lanes.forEach { lane -> dot(lane.value, secondaryColor, dotRadius) }
                            cursor.line?.let { line ->
                                val color = if (line.look == com.zkcarl.zhitang.chart.ChartLook.MAIN) primaryColor else secondaryColor
                                dot(line.value, color, dotRadius)
                            }
                        }
                        for (series in chartModel.peers) {
                            val cursor = series.cursorAt(p.timestamp) ?: continue
                            val peerColor = Color(series.colorArgb)
                            cursor.lanes.forEach { lane -> dot(lane.value, peerColor.copy(alpha = 0.32f), dotRadius * 0.7f) }
                            cursor.line?.let { line ->
                                if (line.look == com.zkcarl.zhitang.chart.ChartLook.MAIN) {
                                    dot(line.value, primaryColor, dotRadius)
                                } else {
                                    dot(line.value, peerColor.copy(alpha = 0.46f), dotRadius * 0.75f)
                                }
                            }
                        }
                    }
                }
                } finally { android.os.Trace.endSection() }
            }

            // --- INFO CARD ---
            val overlayRightPaddingPx = if (hasPredictionOverlay) {
                0f
            } else {
                with(LocalDensity.current) { ChartExpandedRightPadding.toPx() } * safeExpandedProgress
            }
            val overlayDataWidthPx = (plotMaxWidth.toFloat() - overlayRightPaddingPx).coerceAtLeast(1f)
            val overlayDuration = plotVisibleDuration.coerceAtLeast(minDuration.toFloat())
            val overlayDurationMillis = overlayDuration.toLong()
            val overlayViewportStart = centerTime - overlayDurationMillis / 2
            val overlayViewportEnd = centerTime + overlayDurationMillis / 2
            val journalChipMinTopPx = with(LocalDensity.current) { 8.dp.toPx() }
            val journalActionChipYOffsetPx = with(LocalDensity.current) { (chartHeightPx - 34.dp.toPx()).coerceAtLeast(12.dp.toPx()) }
            val journalActionDotInsetPx = with(LocalDensity.current) { 12.dp.toPx() }
            val overlayValueToY: (Float) -> Float = { value ->
                val range = (renderedYMax - renderedYMin).takeIf { it > 0.001f } ?: 1f
                (chartHeightPx - ((value - renderedYMin) / range) * chartHeightPx).coerceIn(0f, chartHeightPx)
            }
            fun markerOverlayY(marker: JournalChartMarker): Float? {
                return (marker.chartGlucoseValue ?: journalTraceValue(marker))
                    ?.let(overlayValueToY)
                    ?.takeIf { it.isFinite() }
                    ?: marker.chartYFraction
                        ?.let { fraction -> chartHeightPx - (fraction.coerceIn(0f, 1f) * chartHeightPx) }
                        ?.takeIf { it.isFinite() }
                        ?.coerceIn(0f, chartHeightPx)
            }
            val fingerstickLiftPx = with(LocalDensity.current) { 48.dp.toPx() }
            val journalChipSideOffsetPx = with(LocalDensity.current) { 10.dp.toPx() }
            val eventBaseTopPx = (chartHeightPx - with(LocalDensity.current) { 44.dp.toPx() }).coerceAtLeast(journalChipMinTopPx)
            val eventRailOverlayY = (chartHeightPx - with(LocalDensity.current) { 10.dp.toPx() })
                .coerceAtLeast(with(LocalDensity.current) { 8.dp.toPx() })
            val insulinLabelGapPx = with(LocalDensity.current) { 34.dp.toPx() }
            val insulinBandHeightPx = with(LocalDensity.current) { insulinBandHeightFor(chartHeightPx) }
            val journalCurveDensity = LocalDensity.current
            fun insulinCurveHeightFor(amount: Float?): Float =
                with(journalCurveDensity) { insulinSeparateCurveHeight(amount, chartHeightPx) }
            val journalChipMaxTopPx = (chartHeightPx - with(LocalDensity.current) { 34.dp.toPx() }).coerceAtLeast(journalChipMinTopPx)
            val connectorStrokePx = with(LocalDensity.current) { INSULIN_SECONDARY_LINE_WIDTH_DP.dp.toPx() }
            val connectorUnderlapPx = with(LocalDensity.current) { 8.dp.toPx() }
            val insulinConnectorY = chartHeightPx - with(LocalDensity.current) { 1.dp.toPx() }

            // Chip geometry, measured rather than assumed: the label pill, and the touch-sized
            // box it is centred in.
            val journalChipTextStyle = MaterialTheme.typography.labelSmall
            val journalChipTextMeasurer = rememberTextMeasurer()
            val journalChipDensity = LocalDensity.current
            val journalChipWidthCache = remember(journalChipTextStyle, journalChipDensity) {
                object : LinkedHashMap<String, Float>(1024, 0.75f, true) {
                    override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Float>): Boolean = size > 1024
                }
            }
            fun journalChipTextWidth(text: String): Float = journalChipWidthCache.getOrPut(text) {
                journalChipTextMeasurer.measure(text, style = journalChipTextStyle, maxLines = 1).size.width.toFloat()
            }
            val journalChipPillHeightPx = remember(journalChipTextStyle, journalChipDensity) {
                journalChipTextMeasurer.measure("0", style = journalChipTextStyle, maxLines = 1).size.height +
                    with(journalChipDensity) { 6.dp.toPx() }
            }
            val journalChipTouchPx = with(LocalDensity.current) { 48.dp.toPx() }
            val journalChipPillInsetYPx = ((journalChipTouchPx - journalChipPillHeightPx) / 2f).coerceAtLeast(0f)
            // padStart + icon + gap + padEnd — keep in sync with JournalMarkerChip.
            val journalChipChromePx = with(LocalDensity.current) { (6.dp + 10.dp + 4.dp + 6.dp).toPx() }
            val journalChipMaxTextPx = with(LocalDensity.current) { 80.dp.toPx() }
            val journalChipGapPx = with(LocalDensity.current) { 4.dp.toPx() }
            val journalChipNudgePx = with(LocalDensity.current) { 12.dp.toPx() }
            val journalChipDotClearPx = with(LocalDensity.current) { 5.dp.toPx() }
            val journalChipLayoutSpec = JournalChipLayout.Spec(
                chipHeight = journalChipPillHeightPx,
                sideOffset = journalChipSideOffsetPx,
                rowStep = journalChipPillHeightPx + journalChipGapPx,
                nudgeStep = journalChipNudgePx,
                gap = journalChipGapPx,
                minX = 0f,
                maxX = overlayDataWidthPx,
                minTop = journalChipMinTopPx + journalChipPillInsetYPx,
                maxTop = journalChipMaxTopPx + journalChipPillInsetYPx,
                peek = with(LocalDensity.current) { 12.dp.toPx() },
                repeatReach = journalChipChromePx + journalChipMaxTextPx
            )

            // Entries just past either edge keep their chips, so a chip glides off the screen
            // with the chart instead of vanishing the moment its entry's time leaves the view.
            val journalChipReachPx = journalChipSideOffsetPx + journalChipChromePx + journalChipMaxTextPx +
                journalChipLayoutSpec.maxNudge * journalChipNudgePx
            val journalChipReachMillis = (journalChipReachPx * overlayDuration / overlayDataWidthPx).toLong()
            // Temp basal is drawn only as its icicle: AAPS sets one every few minutes, and a
            // chip for each would bury the curve.
            val chipMarkers = journalMarkers
                .filter { marker ->
                    marker.type != JournalEntryType.TEMP_BASAL &&
                        marker.timestamp in (overlayViewportStart - journalChipReachMillis)..(overlayViewportEnd + journalChipReachMillis)
                }
                .sortedWith(compareBy({ it.timestamp }, { it.entryId }))
            val chipAnchorXs = chipMarkers.map { marker ->
                overlayDataWidthPx * ((marker.timestamp - overlayViewportStart).toFloat() / overlayDuration)
            }
            fun journalChipBaseTop(marker: JournalChartMarker): Float = when (marker.type) {
                JournalEntryType.FINGERSTICK ->
                    ((marker.chartGlucoseValue?.let(overlayValueToY) ?: eventBaseTopPx) - fingerstickLiftPx)
                        .coerceIn(journalChipMinTopPx, journalChipMaxTopPx)
                JournalEntryType.INSULIN ->
                    (chartHeightPx - insulinLabelGapPx - if (insulinStyle == InsulinChartStyle.SEPARATE) {
                        insulinCurveHeightFor(marker.amount)
                    } else {
                        insulinBandHeightPx
                    }).coerceAtLeast(journalChipMinTopPx)
                else ->
                    ((markerOverlayY(marker) ?: eventBaseTopPx) - fingerstickLiftPx)
                        .coerceIn(journalChipMinTopPx, journalChipMaxTopPx)
            }

            // Each chip takes the cheapest free spot near its entry: its own height to the right
            // first, then the other side, a row up or down, or nudged further out. A chip keeps
            // last frame's spot while it stays free, so panning never reshuffles them. Those
            // spots are forgotten once a zoom settles, so the layout then tidies up for the
            // new scale in one animated step.
            val journalChipLastSlots = remember(journalChipLayoutZoom) { HashMap<Long, JournalChipSlot>() }
            // Which chip's pile each chip joined, so fronts and layers hold still from frame to frame.
            val journalChipLastTucks = remember(journalChipLayoutZoom) { HashMap<Long, Long>() }
            // How wide each pile front's total was last frame, so it is laid out with room for it.
            val journalChipLastTotalWidths = remember(journalChipLayoutZoom) { HashMap<Long, Float>() }
            val chipLabels = chipMarkers.map { marker -> marker.detailText.ifBlank { marker.title.take(10) } }
            val chipWidths = chipLabels.map { label ->
                // A pixel of slack so a chip laid out at its measured width never ellipsizes.
                journalChipChromePx + journalChipTextWidth(label).coerceAtMost(journalChipMaxTextPx) + 1f
            }
            // Compact overlapping preferred label rectangles before the solver spreads them
            // across the curve. Keep the ordinary icon chips and their existing totals,
            // counts and tap-to-spread interaction; there is no separate rail or dot legend.
            val densityEntries = remember(
                journalMarkers, journalChipTextStyle, journalChipDensity, renderedYMin, renderedYMax, chartModel, insulinStyle
            ) {
                journalMarkers
                    .filter { it.type != JournalEntryType.TEMP_BASAL }
                    .sortedWith(compareBy({ it.timestamp }, { it.entryId }))
            }
            val densityLeaderCache = remember(
                journalChipLayoutZoom, overlayDataWidthPx, journalChipPillHeightPx, journalChipGapPx,
                journalChipTextStyle, journalChipDensity, renderedYMin, renderedYMax, chartModel, insulinStyle
            ) {
                JournalChipDensity.LeaderCache(
                    journalChipLayoutZoom, overlayDataWidthPx, journalChipPillHeightPx, journalChipGapPx
                )
            }
            val densityPileOfEntry = remember(
                densityEntries, densityLeaderCache, overlayViewportStart, overlayViewportEnd, journalChipReachMillis
            ) {
                fun densityEntry(marker: JournalChartMarker): JournalChipDensity.Entry {
                    val label = marker.detailText.ifBlank { marker.title.take(10) }
                    val mergeKey = when {
                        marker.amount == null || !marker.amount.isFinite() -> null
                        marker.type == JournalEntryType.CARBS || marker.type == JournalEntryType.INSULIN -> journalChipKind(marker)
                        else -> null
                    }
                    return JournalChipDensity.Entry(
                        marker.timestamp,
                        journalChipChromePx + journalChipTextWidth(label).coerceAtMost(journalChipMaxTextPx) + 1f,
                        mergeKey,
                        journalChipBaseTop(marker) + journalChipPillInsetYPx
                    )
                }
                val timestamps = LongArray(densityEntries.size) { densityEntries[it].timestamp }
                val maxChipWidth = journalChipChromePx + journalChipMaxTextPx + 1f
                val maxFoldMillis = if (overlayDataWidthPx > 0f && journalChipLayoutZoom > 0L) {
                    ((maxChipWidth + journalChipGapPx) * journalChipLayoutZoom / overlayDataWidthPx)
                        .toLong()
                        .coerceAtLeast(1L)
                } else {
                    1L
                }
                val slice = JournalChipDensity.windowSliceRange(
                    timestamps,
                    overlayViewportStart - journalChipReachMillis,
                    overlayViewportEnd + journalChipReachMillis,
                    maxFoldMillis,
                )
                densityLeaderCache.resolve(
                    slice,
                    { densityEntries[it].entryId },
                    { densityEntry(densityEntries[it]) },
                )
            }
            // Entries showing the same thing closer together than a few dp can't be told apart on
            // screen, as with a loop's equal doses on a wide zoom; the later ones fold behind the
            // first instead of each claiming a spot. Different values fold only in the dense
            // additive piles above. The steps are fixed in time, so panning never regroups them,
            // except that an entry still on screen never folds into one that has left it.
            val journalChipFoldMillis = (with(LocalDensity.current) { 4.dp.toPx() } * journalChipLayoutZoom / overlayDataWidthPx.coerceAtLeast(1f))
                .toLong()
                .coerceAtLeast(1L)
            val chipFoldInto = arrayOfNulls<Int>(chipMarkers.size)
            run {
                val firstInStep = HashMap<Triple<Any, String, Long>, Int>()
                chipMarkers.forEachIndexed { index, marker ->
                    val step = Triple(journalChipKind(marker), chipLabels[index], Math.floorDiv(marker.timestamp, journalChipFoldMillis))
                    val first = firstInStep[step]
                    if (first == null || (chipAnchorXs[first] < 0f && chipAnchorXs[index] >= 0f)) {
                        firstInStep[step] = index
                    } else {
                        chipFoldInto[index] = first
                    }
                }
            }
            // Rebase a pile onto its first on-screen member when its original leader leaves
            // the viewport, so visible totals never hide behind an off-screen chip.
            JournalChipDensity.foldInViewport(
                chipMarkers.map { densityPileOfEntry[it.entryId] ?: it.entryId }, chipAnchorXs, chipFoldInto
            )
            val chipIndexOfEntry = HashMap<Long, Int>(chipMarkers.size * 2)
            chipMarkers.forEachIndexed { index, marker -> chipIndexOfEntry[marker.entryId] = index }
            val chipPlacements = JournalChipLayout.place(
                chipMarkers.mapIndexed { index, marker ->
                    JournalChipRequest(
                        anchorX = chipAnchorXs[index],
                        baseTop = journalChipBaseTop(marker) + journalChipPillInsetYPx,
                        width = maxOf(chipWidths[index], journalChipLastTotalWidths[marker.entryId] ?: 0f),
                        previous = journalChipLastSlots[marker.entryId],
                        // Chips showing the same thing may tuck behind one another.
                        stackKey = journalChipKind(marker) to chipLabels[index],
                        foldInto = chipFoldInto[index],
                        previousTuck = journalChipLastTucks[marker.entryId]
                            ?.let(chipIndexOfEntry::get)
                            ?.let(::JournalChipTuck),
                        // Keep each insulin, carbs and notes in separate piles.
                        kind = journalChipKind(marker)
                    )
                },
                journalChipLayoutSpec,
                // Chips keep off the entries' own dots, so none hides a marker.
                obstacles = chipMarkers.indices.mapNotNull { index ->
                    val marker = chipMarkers[index]
                    if (marker.type == JournalEntryType.INSULIN) return@mapNotNull null
                    val dotY = markerOverlayY(marker) ?: eventRailOverlayY
                    val x = chipAnchorXs[index]
                    JournalChipBox(x - journalChipDotClearPx, dotY - journalChipDotClearPx, x + journalChipDotClearPx, dotY + journalChipDotClearPx)
                }
            )
            if (journalChipLastSlots.size + journalChipLastTucks.size > chipMarkers.size * 2 + 64) {
                journalChipLastSlots.clear()
                journalChipLastTucks.clear()
            }
            chipMarkers.forEachIndexed { index, marker ->
                val placement = chipPlacements[index]
                val tuck = placement.tuck
                when {
                    placement.folded -> Unit
                    tuck != null -> {
                        journalChipLastTucks[marker.entryId] = chipMarkers[tuck.front].entryId
                        journalChipLastSlots.remove(marker.entryId)
                    }
                    else -> {
                        journalChipLastSlots[marker.entryId] = placement.slot
                        journalChipLastTucks.remove(marker.entryId)
                    }
                }
            }
            val chipBoxes = chipPlacements.map { it.box }

            // Where chips pile up, a repeat behind its twin or a chip with no free spot, the
            // pile's front shows how many chips it holds. The pile spreads apart while tapped or
            // hovered, each chip the way it already peeks out.
            val chipGroups = JournalChipLayout.piles(
                chipPlacements,
                minOverlapX = with(LocalDensity.current) { 12.dp.toPx() },
                minOverlapY = with(LocalDensity.current) { 8.dp.toPx() }
            )
            val chipGroupOf = HashMap<Long, IntArray>()
            chipGroups.forEach { group -> group.forEach { chipGroupOf[chipMarkers[it].entryId] = group } }

            // Hover opens a group like a tap does; a short grace keeps it open while the
            // pointer crosses from one chip to the next.
            var hoveredJournalChipId by remember { mutableStateOf<Long?>(null) }
            var hoverOpenJournalChipId by remember { mutableStateOf<Long?>(null) }
            LaunchedEffect(hoveredJournalChipId) {
                val hovered = hoveredJournalChipId
                if (hovered != null) {
                    hoverOpenJournalChipId = hovered
                } else {
                    kotlinx.coroutines.delay(160L)
                    hoverOpenJournalChipId = null
                }
            }
            // A hovered pile opens even while another is open from a tap; leaving it falls back
            // to the tapped one.
            val openChipPile = (hoverOpenJournalChipId?.let(chipGroupOf::get) ?: expandedJournalChipId?.let(chipGroupOf::get))
            // Only the top of a huge pile spreads; the rest stay counted on its front.
            val journalChipMaxSpread = 24
            fun spreadablePart(group: IntArray) = if (group.size > journalChipMaxSpread) group.copyOf(journalChipMaxSpread) else group
            val openChipGroup = openChipPile?.let(::spreadablePart)
            val journalChipSpreadRadiusPx = with(LocalDensity.current) { 160.dp.toPx() }
            // A peek only shows the way a chip will go, so it looks for room close by and more
            // coarsely: it is worked out for every pile on every frame, and a full chart has
            // none to find.
            val journalChipPeekRadiusPx = with(LocalDensity.current) { 96.dp.toPx() }
            val journalChipPeekStepPx = with(LocalDensity.current) { 8.dp.toPx() }
            // Where each chip went the last time its pile spread, peeking or open, so a pile
            // spreads the same way from frame to frame while that room stays clear.
            val journalChipLastShifts = remember(journalChipLayoutZoom) { HashMap<Long, FloatArray>() }
            if (journalChipLastShifts.size > chipMarkers.size * 2 + 64) journalChipLastShifts.clear()
            fun spreadOf(group: IntArray, keep: Boolean = false, peeking: Boolean = false): JournalChipSpread {
                val members = spreadablePart(group)
                // A pile whose entries have all left the screen keeps peeking as it rides off.
                val offScreen = peeking && members.all { chipAnchorXs[it] !in 0f..overlayDataWidthPx }
                val spread = JournalChipLayout.spread(
                    boxes = chipBoxes,
                    members = members,
                    minX = if (offScreen) -overlayDataWidthPx else 0f,
                    maxX = if (offScreen) overlayDataWidthPx * 2f else overlayDataWidthPx,
                    minTop = journalChipLayoutSpec.minTop,
                    maxTop = journalChipLayoutSpec.maxTop,
                    gapPx = journalChipGapPx,
                    ringStepPx = if (peeking) journalChipPeekStepPx else journalChipGapPx,
                    maxRadiusPx = if (peeking) journalChipPeekRadiusPx else journalChipSpreadRadiusPx,
                    preferred = Array(members.size) { journalChipLastShifts[chipMarkers[members[it]].entryId] }
                )
                if (keep) {
                    members.forEachIndexed { slot, index ->
                        val id = chipMarkers[index].entryId
                        if (spread.stuck[slot]) journalChipLastShifts.remove(id) else journalChipLastShifts[id] = spread.shifts[slot]
                    }
                }
                return spread
            }
            // A pile too crowded to spread out here zooms in on its entries instead, while the
            // chart can still zoom; there they have room.
            val canZoomOntoChips = visibleDuration > minDuration
            fun zoomOntoPile(group: IntArray) {
                zoomChartOnto(
                    group.minOf { chipMarkers[it].timestamp },
                    group.maxOf { chipMarkers[it].timestamp }
                )
            }
            val chipSpreads = Array(chipMarkers.size) { Offset.Zero }
            // How many chips of the open pile found no clear spot, or were past the top of it,
            // so its front still counts them.
            var openChipGroupStuck = 0
            if (openChipPile != null && openChipGroup != null) {
                val spread = spreadOf(openChipPile, keep = true)
                openChipGroupStuck = spread.stuckCount + (openChipPile.size - openChipGroup.size)
                openChipGroup.forEachIndexed { slot, index ->
                    chipSpreads[index] = Offset(spread.shifts[slot][0], spread.shifts[slot][1])
                }
            }

            // While a pile is closed, the chips behind its front peek out dimmed, part of the way
            // toward where they go when it opens, so the pile shows which way it will spread.
            // A folded chip can't be told apart from its front, so it stays wholly behind.
            val compactChipFronts = chipGroups.filter { group -> group.any { chipPlacements[it].folded } }
                .mapTo(HashSet()) { it[0] }
            val chipPeeks = JournalChipLayout.peeks(
                chipBoxes,
                chipGroups.filter { openChipGroup == null || it[0] != openChipGroup[0] },
                journalChipLayoutSpec.visibleLayers,
                journalChipLayoutSpec.peek,
                // A compact total is one label. Do not rebuild a fan of dose labels behind it.
                mayPeek = { index ->
                    !chipPlacements[index].folded && chipPlacements[index].front !in compactChipFronts
                }
            ) { spreadOf(it, keep = true, peeking = true) }
            val chipPilePosition = IntArray(chipMarkers.size)
            chipGroups.forEach { group -> group.forEachIndexed { position, index -> chipPilePosition[index] = position } }

            // A closed pile of one insulin's doses, or of carbs, shows their total on its front
            // beside the count, so 2 U and 2 U read "4 U ×2". The front is laid out at last
            // frame's total width; a total wider than that, new this frame, grows away from the
            // entry, staying on the chart, until the next frame makes room for it.
            fun pileTotal(group: IntArray): String? {
                val lead = chipMarkers[group[0]]
                if (lead.type != JournalEntryType.INSULIN && lead.type != JournalEntryType.CARBS) return null
                var total = 0.0
                for (index in group) {
                    val marker = chipMarkers[index]
                    if (marker.type != lead.type) return null
                    if (lead.type == JournalEntryType.INSULIN && (marker.title != lead.title || marker.accentColor != lead.accentColor)) return null
                    total += marker.amount ?: return null
                }
                return journalMarkerAmountText(lead.type, total.toFloat())
            }
            val chipShownLabels = chipLabels.toTypedArray()
            val chipShownWidths = FloatArray(chipMarkers.size) { chipBoxes[it].right - chipBoxes[it].left }
            val chipShownLefts = FloatArray(chipMarkers.size) { chipBoxes[it].left }
            val chipTotalWidths = HashMap<Long, Float>()
            chipGroups.forEach { group ->
                val front = group[0]
                val total = pileTotal(group) ?: return@forEach
                val width = journalChipChromePx + journalChipTextWidth(total).coerceAtMost(journalChipMaxTextPx) + 1f
                chipTotalWidths[chipMarkers[front].entryId] = width
                // Open, the front shows its own value again, in the room kept for the total.
                if (openChipGroup?.contains(front) == true) return@forEach
                val laidOut = chipShownWidths[front]
                var left = chipShownLefts[front]
                if (width > laidOut && chipPlacements[front].slot.side < 0) left -= width - laidOut
                val shown = maxOf(width, laidOut)
                if (chipAnchorXs[front] in 0f..overlayDataWidthPx) left = left.coerceIn(0f, (overlayDataWidthPx - shown).coerceAtLeast(0f))
                chipShownLabels[front] = total
                chipShownWidths[front] = shown
                chipShownLefts[front] = left
            }
            journalChipLastTotalWidths.clear()
            journalChipLastTotalWidths.putAll(chipTotalWidths)

            // Every chip rests in the chart's own frame: x relative to its entry, so panning
            // moves it with the chart at once.
            val chipTargets = chipMarkers.indices.map { index ->
                val peek = chipPeeks[index]?.takeIf { openChipGroup?.contains(index) != true }
                Offset(chipShownLefts[index] - chipAnchorXs[index], chipBoxes[index].top) + chipSpreads[index] +
                    (peek?.let { Offset(it[0], it[1]) } ?: Offset.Zero)
            }
            // A chip springs only when it is given a new spot: another slot or layer, or another
            // way to peek or spread. The chart rescaling under it, or a pan's rounding, moves
            // the spot itself, and the chip follows that exactly instead of chasing it.
            val chipSpots = chipMarkers.indices.map { index ->
                val placement = chipPlacements[index]
                val shift = chipTargets[index] - Offset(chipShownLefts[index] - chipAnchorXs[index], chipBoxes[index].top)
                JournalChipSpot(placement.slot, chipMarkers[placement.front].entryId, placement.depth, shift.x.roundToInt(), shift.y.roundToInt())
            }
            // A chip that was not on the chart last frame starts at its resting spot rather than
            // flying in from wherever it was when it left.
            val chipMotion = remember { HashMap<Long, JournalChipMotion>() }
            val chipShownLastFrame = remember { HashSet<Long>() }
            val chipMotions = chipMarkers.mapIndexed { index, marker ->
                if (marker.entryId !in chipShownLastFrame) chipMotion.remove(marker.entryId)
                chipMotion.getOrPut(marker.entryId) { JournalChipMotion(chipSpots[index], chipTargets[index]) }
                    .also { it.moveTo(chipSpots[index], chipTargets[index]) }
            }
            chipShownLastFrame.clear()
            chipMarkers.mapTo(chipShownLastFrame) { it.entryId }
            chipMotion.keys.retainAll(chipShownLastFrame)
            // A chip wholly hidden behind its pile's front shows only as the front's
            // count, so it is left out until its pile opens; one still springing back after its
            // pile closes stays until it lands. Any chip that still shows is always there.
            val chipComposed = BooleanArray(chipMarkers.size) { index ->
                chipPilePosition[index] == 0 || chipPeeks[index] != null ||
                    openChipGroup?.contains(index) == true ||
                    !chipMotions[index].isSettled
            }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex(1.35f)
            ) {
                // The insulin band's outline at each insulin chip's dose, so its line can stop
                // there and drop straight down through the band to where the dose starts.
                val bandTopAt = HashMap<Long, Float>()
                if (insulinStyle != InsulinChartStyle.SEPARATE && insulinBandScale > 0f) {
                    val doseTimes = chipMarkers.filterIndexed { index, marker ->
                        chipComposed[index] && marker.type == JournalEntryType.INSULIN
                    }.map { it.timestamp }.distinct().sorted()
                    if (doseTimes.isNotEmpty()) {
                        val nearby = insulinDoses.filter { dose ->
                            dose.timestamp <= doseTimes.last() && dose.endMillis + dose.trailMillis >= doseTimes.first()
                        }
                        val outline = InsulinActivityStack.outline(nearby, insulinLayers.size, doseTimes.toLongArray())
                        doseTimes.forEachIndexed { i, time ->
                            bandTopAt[time] = insulinRateToY(outline[i], insulinBandScale, chartHeightPx, insulinBandHeightPx)
                        }
                    }
                }
                chipMarkers.forEachIndexed { index, marker ->
                    if (!chipComposed[index]) return@forEachIndexed
                    val anchorX = chipAnchorXs[index]
                    val position = chipMotions[index].position
                    val chipLeft = anchorX + position.x
                    val chipRight = chipLeft + chipShownWidths[index]
                    val sourceY = when (marker.type) {
                        JournalEntryType.FINGERSTICK -> marker.chartGlucoseValue
                            ?.let(overlayValueToY)
                            ?.takeIf { it.isFinite() }
                            ?: eventRailOverlayY
                        JournalEntryType.INSULIN -> insulinConnectorY
                        else -> markerOverlayY(marker) ?: eventRailOverlayY
                    }
                    // The line tucks under the chip's near edge, whichever side of its entry
                    // the chip is on right now.
                    val edgeX = if (chipLeft + chipShownWidths[index] / 2f >= anchorX) {
                        chipLeft + connectorUnderlapPx
                    } else {
                        chipRight - connectorUnderlapPx
                    }
                    val connectorColor = Color(marker.accentColor).copy(alpha = INSULIN_SECONDARY_LINE_ALPHA)
                    val chipY = (position.y + journalChipPillHeightPx / 2f).coerceIn(0f, chartHeightPx)
                    val anchorY = sourceY.coerceIn(0f, chartHeightPx)
                    val bandTop = bandTopAt[marker.timestamp]?.takeIf { marker.type == JournalEntryType.INSULIN }
                    if (bandTop != null && bandTop < anchorY - connectorStrokePx && chipY < bandTop) {
                        // To the band's top at the dose's time, then straight down through the
                        // band, so the line marks where in the insulin the dose starts.
                        drawLine(
                            color = connectorColor,
                            start = Offset(anchorX, bandTop),
                            end = Offset(edgeX, chipY),
                            strokeWidth = connectorStrokePx,
                            cap = StrokeCap.Round
                        )
                        drawLine(
                            color = connectorColor,
                            start = Offset(anchorX, bandTop),
                            end = Offset(anchorX, anchorY),
                            strokeWidth = connectorStrokePx,
                            cap = StrokeCap.Round
                        )
                    } else {
                        drawLine(
                            color = connectorColor,
                            start = Offset(anchorX, anchorY),
                            end = Offset(edgeX, chipY),
                            strokeWidth = connectorStrokePx,
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            chipMarkers.forEachIndexed { index, marker ->
                if (!chipComposed[index]) return@forEachIndexed
                val anchorX = chipAnchorXs[index]
                val motion = chipMotions[index]
                val spot = chipSpots[index]
                val inOpenGroup = openChipGroup?.contains(index) == true
                val group = chipGroupOf[marker.entryId]
                val placement = chipPlacements[index]
                // The front of a closed pile counts the chips it hides, itself included; those
                // it hides are left to it for screen readers until the pile opens. Open, it
                // still counts any that found no room to spread into.
                val isPileFront = group != null && group[0] == index
                val stackCount = when {
                    !isPileFront -> 0
                    !inOpenGroup -> group!!.size
                    openChipGroupStuck > 0 -> openChipGroupStuck + 1
                    else -> 0
                }
                val hiddenInPile = group != null && group[0] != index && !inOpenGroup
                val widthPx = chipShownWidths[index]
                val touchInsetX = ((journalChipTouchPx - widthPx) / 2f).coerceAtLeast(0f)
                key(marker.entryId) {
                    // Pan/fling: snap chip lag — springing every frame fights the gesture.
                    LaunchedEffect(spot, isUserInteracting) {
                        motion.settle(animated = !isUserInteracting)
                    }
                    JournalMarkerChip(
                        marker = marker,
                        label = chipShownLabels[index],
                        activePointerIds = activeJournalMarkerPointers,
                        widthPx = widthPx,
                        stackCount = stackCount,
                        dimmed = hiddenInPile,
                        hiddenFromAccessibility = hiddenInPile,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            // Each layer of a pile sits under the one above it, and a front with
                            // a count over its neighbours so the count stays clear. An open
                            // group, and any chip on its way to a new spot of its own, rides
                            // above the rest; a chip springing back into its pile stays under.
                            .zIndex(
                                if (inOpenGroup || (!hiddenInPile && !motion.isSettled)) {
                                    1.7f
                                } else {
                                    1.6f - placement.depth.coerceAtMost(50) * 0.001f + if (stackCount > 0) 0.0005f else 0f
                                }
                            )
                            .offset {
                                val position = motion.position
                                androidx.compose.ui.unit.IntOffset(
                                    x = (anchorX + position.x - touchInsetX).roundToInt(),
                                    y = (position.y - journalChipPillInsetYPx).roundToInt()
                                )
                            },
                        onHoverChange = { hovering ->
                            if (hovering) {
                                hoveredJournalChipId = marker.entryId
                            } else if (hoveredJournalChipId == marker.entryId) {
                                hoveredJournalChipId = null
                            }
                        },
                        onClick = {
                            val stuck = when {
                                group == null -> 0
                                inOpenGroup -> openChipGroupStuck
                                else -> spreadOf(group).stuckCount + (group.size - spreadablePart(group).size)
                            }
                            if (group != null && stuck > 0 && canZoomOntoChips && (!inOpenGroup || isPileFront)) {
                                expandedJournalChipId = marker.entryId
                                zoomOntoPile(group)
                            } else if (group != null && !inOpenGroup) {
                                expandedJournalChipId = marker.entryId
                            } else {
                                expandedJournalChipId = null
                                onJournalMarkerClick?.invoke(marker.entryId)
                            }
                        }
                    )
                }
            }

            journalActionTimestamp
                ?.takeIf { selectedPoint == null && it in overlayViewportStart..overlayViewportEnd }
                ?.let { actionTimestamp ->
                    val xFraction = (actionTimestamp - overlayViewportStart).toFloat() / overlayDuration
                    val actionX = (overlayDataWidthPx * xFraction).coerceIn(0f, overlayDataWidthPx)
                    journalActionAnchor?.let { anchor ->
                        // Where the canvas draws the dot.
                        val actionY = journalActionDisplayValue
                            ?.let(overlayValueToY)
                            ?.takeIf { it.isFinite() }
                            ?.let { coerceChartYToDrawableRange(it, chartHeightPx, journalActionDotInsetPx) }
                            ?: coerceChartYToDrawableRange(chartHeightPx - journalActionDotInsetPx, chartHeightPx, journalActionDotInsetPx)
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset { androidx.compose.ui.unit.IntOffset(actionX.roundToInt(), actionY.roundToInt()) }
                                .size(0.dp)
                                .onGloballyPositioned { coordinates ->
                                    val dot = coordinates.positionOnScreen()
                                    anchor.dotOnScreen = dot
                                    anchor.ceilingOnScreen = dot.y - actionY
                                    anchor.floorOnScreen = dot.y + journalActionChipYOffsetPx - actionY
                                    anchor.opensLeft = xFraction > 0.56f
                                }
                        )
                    }
                    val journalTimeShape = RoundedCornerShape(ShapesV3.control)
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .zIndex(1.45f)
                            .offset {
                                androidx.compose.ui.unit.IntOffset(
                                    x = actionX.toInt(),
                                    y = journalActionChipYOffsetPx.toInt()
                                )
                            }
                            .graphicsLayer { translationX = -size.width / 2f }
                            .v3FloatingGlass(journalTimeShape),
                        shape = journalTimeShape,
                        color = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp,
                        shadowElevation = 0.dp
                    ) {
                        // ui-guardrails: allow-begin offgrid_spacing - the journal time pill, sized with the journal chips beside it
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // ui-guardrails: allow-end
                            Icon(
                                imageVector = Symbols.AccessTime,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                                    .format(java.util.Date(actionTimestamp)),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

            // --- DATE HEADER OVERLAY ---
            // Show only if NOT today AND not "recent" (to avoid showing date when day just started)
            val now = System.currentTimeMillis()
            // Bucketed to a local day so panning within one day neither reformats the label
            // nor restarts the transition below — centerTime itself changes every frame.
            val headerDay = localDayIndex(centerTime)
            val isToday = headerDay == localDayIndex(now)
            val isRecent = abs(now - centerTime) < 4 * 60 * 60 * 1000L // 4 Hour buffer for "just started" days
            val showHeaderDate = !isToday && !isRecent
            val headerDate = remember(headerDay) {
                val locale = java.util.Locale.getDefault()
                // Force month→day→weekday for Chinese; ICU best-pattern still yields
                // 「星期四, 3 十二月」 which reads backwards for this product.
                val pattern = if (locale.language == "zh") "M月d日EEEE" else {
                    android.text.format.DateFormat.getBestDateTimePattern(locale, "MMMMdEEEE")
                }
                java.text.SimpleDateFormat(pattern, locale).format(java.util.Date(centerTime))
            }

            val dateTextBaselinePx = chartHeaderTextBaseline(headerDate, backdropAlpha)
            var headerDateWidthPx by remember { mutableIntStateOf(0) }
            val headerDateEndInset = androidx.compose.ui.unit.lerp(8.dp, backdropContentInset, backdropAlpha)

            val activeInsulinPillShown =
                activeInsulinSummary != null || activeCarbsGrams != null || stateDoseHint != null
            var activeInsulinPillWidthPx by remember { mutableIntStateOf(0) }
            if (activeInsulinPillShown) {
                val summary = activeInsulinSummary
                val unitsLabel = { units: Float ->
                    if (units % 1f < 0.05f) {
                        units.roundToInt().toString()
                    } else {
                        String.format(java.util.Locale.getDefault(), "%.1f", units)
                    }
                }
                val iobValue = summary?.let { stringResource(R.string.unit_insulin_value, unitsLabel(it.iobUnits)) }
                val eiobValue = summary?.let { stringResource(R.string.unit_insulin_value, unitsLabel(it.eiobUnits)) }
                val totalUnitsLabel = summary?.let { unitsLabel(it.totalUnits) }
                val remainingLabel = formatRemainingDuration(
                    LocalContext.current,
                    summary?.activeUntil?.minus(System.currentTimeMillis())
                )
                val doseHintAmount = remember(stateDoseHint?.kind, stateDoseHint?.amount) {
                    stateDoseHint?.let { hint ->
                        NumberFormat.getNumberInstance().apply {
                            minimumFractionDigits =
                                if (hint.kind == StateDoseHintKind.INSULIN) 1 else 0
                            maximumFractionDigits = minimumFractionDigits
                            isGroupingUsed = false
                        }.format(hint.amount)
                    }
                }
                val doseHintTargetLabel = stateDoseHint?.let { hint ->
                    if (isMmol) {
                        stringResource(
                            R.string.predictive_dose_target_value_mmol,
                            GlucoseFormatter.mgToMmol(hint.targetMgDl)
                        )
                    } else {
                        stringResource(R.string.predictive_dose_target_value_mgdl, hint.targetMgDl)
                    }
                }
                // Collapsed shows the bare amount and, where there is one, when the state it
                // is about arrives — a number with no time reads as "do this now", which is
                // only true of the insulin case. Expanded has room to name both.
                val doseHintLabel = if (stateDoseHint != null && doseHintAmount != null) {
                    val minutesAhead = stateDoseHint.minutesAhead?.takeIf { it > 0 }
                    when (stateDoseHint.kind) {
                        StateDoseHintKind.CARBS -> if (!isActiveInsulinExpanded) {
                            val amount = stringResource(R.string.unit_carbs_value, doseHintAmount)
                            if (minutesAhead != null) {
                                stringResource(R.string.dashboard_dose_hint_short_in, amount, minutesAhead)
                            } else {
                                stringResource(R.string.dashboard_dose_hint_short, amount)
                            }
                        } else if (minutesAhead != null && doseHintTargetLabel != null) {
                            stringResource(
                                R.string.dashboard_dose_hint_carbs_in,
                                doseHintAmount,
                                doseHintTargetLabel,
                                minutesAhead
                            )
                        } else if (doseHintTargetLabel != null) {
                            stringResource(
                                R.string.dashboard_dose_hint_carbs_below,
                                doseHintAmount,
                                doseHintTargetLabel
                            )
                        } else {
                            stringResource(R.string.dashboard_dose_hint_carbs, doseHintAmount)
                        }
                        StateDoseHintKind.INSULIN -> if (summary == null || isActiveInsulinExpanded) {
                            stringResource(R.string.dashboard_dose_hint_insulin, doseHintAmount)
                        } else {
                            stringResource(
                                R.string.dashboard_dose_hint_short,
                                stringResource(R.string.unit_insulin_value, doseHintAmount)
                            )
                        }
                    }
                } else null
                val activeInsulinShape = RoundedCornerShape(ShapesV3.card)
                // Collapsed stays under half the chart so it never reaches the date chip;
                // expanded is allowed a little more room but still stops short of it.
                val activeInsulinMaxWidth = plotMaxWidthDp * if (isActiveInsulinExpanded) {
                    ACTIVE_INSULIN_EXPANDED_MAX_WIDTH_FRACTION
                } else {
                    ACTIVE_INSULIN_MAX_WIDTH_FRACTION
                }
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 8.dp)
                        .chartHeaderBaseline(dateTextBaselinePx.roundToInt())
                        .widthIn(max = activeInsulinMaxWidth)
                        .onSizeChanged { activeInsulinPillWidthPx = it.width }
                        .zIndex(1.6f)
                        .v3FloatingGlass(activeInsulinShape)
                        .clickable(enabled = summary != null || activeCarbsGrams != null) { isActiveInsulinExpanded = !isActiveInsulinExpanded },
                    shape = activeInsulinShape,
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier
                            .animateContentSize(animationSpec = activeInsulinMotionSpec())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Expanding spells the abbreviations out in place instead of
                        // repeating the same two numbers in a second block below.
                        if (iobValue != null) {
                            if (isActiveInsulinExpanded) {
                                Text(
                                    text = stringResource(R.string.dashboard_iob_full, iobValue),
                                    style = MaterialTheme.typography.labelLargeEmphasized
                                )
                                if (showEiob && eiobValue != null) {
                                    Text(
                                        text = stringResource(R.string.dashboard_eiob_full, eiobValue),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Text(
                                        text = stringResource(R.string.dashboard_iob_short, iobValue),
                                        style = MaterialTheme.typography.labelLargeEmphasized,
                                        maxLines = 1
                                    )
                                    if (showEiob && eiobValue != null) {
                                        Text(
                                            text = stringResource(R.string.dashboard_eiob_short, eiobValue),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                        activeCarbsGrams?.let { grams ->
                            val carbsValue = stringResource(R.string.unit_carbs_value, unitsLabel(grams))
                            Text(
                                text = if (isActiveInsulinExpanded) {
                                    stringResource(R.string.dashboard_cob_full, carbsValue)
                                } else {
                                    stringResource(R.string.journal_cob_value, carbsValue)
                                },
                                style = MaterialTheme.typography.labelLargeEmphasized
                            )
                        }
                        // The hint, or — collapsed and with nothing to suggest — how long the
                        // insulin still runs. Not both on one collapsed line: the hint already
                        // carries its own time, and the card is under half the chart wide.
                        // Expanded states the end time in full below either way.
                        if (doseHintLabel != null) {
                            Text(
                                text = doseHintLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = if (isActiveInsulinExpanded) 2 else 1
                            )
                        } else if (remainingLabel != null && !isActiveInsulinExpanded) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Symbols.AccessTime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = remainingLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                        if (isActiveInsulinExpanded && summary != null && totalUnitsLabel != null) {
                            Text(
                                text = stringResource(
                                    R.string.journal_active_insulin_summary,
                                    summary.activeEntryCount,
                                    totalUnitsLabel,
                                    summary.weightedActivityPercent
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            summary.activeUntil?.let { activeUntil ->
                                Text(
                                    text = stringResource(
                                        R.string.journal_active_insulin_until,
                                        java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT)
                                            .format(java.util.Date(activeUntil))
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (activeInsulinFromRemote) {
                                Text(
                                    text = stringResource(R.string.journal_iob_source_remote),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Header-line control (voice readings): after the IOB pill, on the date chip's
            // line and height, so it overlays the plot instead of pushing it down.
            headerAccessory?.let { accessory ->
                val headerDensity = LocalDensity.current
                val afterPill = if (activeInsulinPillShown && activeInsulinPillWidthPx > 0) {
                    with(headerDensity) { activeInsulinPillWidthPx.toDp() } + 8.dp
                } else {
                    0.dp
                }
                val beforeDate = if (showHeaderDate) {
                    with(headerDensity) { headerDateWidthPx.toDp() } + headerDateEndInset + 8.dp
                } else {
                    0.dp
                }
                // Sharing the line, it shrinks to its glyph; it steps aside only when even
                // that would touch the date (a past day with an IOB pill on a narrow screen).
                val compact = activeInsulinPillShown || showHeaderDate
                if (plotMaxWidthDp - 8.dp - afterPill - beforeDate >= 40.dp) Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(
                            start = 8.dp + afterPill,
                            top = androidx.compose.ui.unit.lerp(8.dp, 0.dp, backdropAlpha)
                        )
                        .zIndex(1.6f)
                ) {
                    accessory(compact)
                }
            }

            selectedPoint?.let { point ->
                // Calculate X position to follow cursor
                val xFraction = (point.timestamp - overlayViewportStart).toFloat() / overlayDuration
                // Clamp horizontal position to keep card on screen (assuming approx card width ~120dp)
                // We use specific offsets in standard DP
                val cardXOffset = (overlayDataWidthPx * xFraction).coerceIn(0f, overlayDataWidthPx)

                // Resolve Colors matching Graph Lines

                // --- COLORS & STYLING ---
                // MATCH GRAPH COLORS EXACTLY
                val textPrimaryColor = MaterialTheme.colorScheme.primary
                val textSecondaryColor = MaterialTheme.colorScheme.onSurfaceVariant

                // Capture Theme Colors outside non-composable builder
                val onSurfaceVariantColor = MaterialTheme.colorScheme.onSurfaceVariant

                // User Feedback: "same color as graph bg" -> Use distinct colors.
                // Info Card: Standard SurfaceContainer (Distinct from base Surface)
                // --- COLORS & STYLING ---
                // MATCH "Current Status Card" (Top Card, lines 500-503) EXACTLY
                // Top Card uses: colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                // Default Card Shape is usually Medium (12.dp) in M3.

                // G6 paper bubble: white/surface sheet, traffic colour on the number.
                val statusCardColor = MaterialTheme.colorScheme.surface
                val statusContentColor = MaterialTheme.colorScheme.onSurface
                val cardShape = RoundedCornerShape(ShapesV3.control)

                // AXIS TEXT MATCHING — same 11sp floor as the chart axis paint (H5).
                val axisFontSize = 11.sp

                // Compute calibrated value for tooltip
                val isRawModeTT = renderViewMode == 1 || renderViewMode == 3
                val calibratedValueTT = chartModel.primary?.valueAt(point.timestamp)
                    ?.takeIf { it.isFinite() && it > 0.1f }
                    ?.takeIf { hasCalibration || it != (if (isRawModeTT) point.rawValue else point.value) }
                val dvs = getDisplayValues(point, renderViewMode, unit, calibratedValueTT)
                val isMmolBubble = GlucoseFormatter.isMmol(unit)
                // Thresholds come from the same snapshot the hero/six-tile use
                // (via chart params), not a second Natives read that can disagree.
                val bubbleValueColor = Color(
                    GlucoseValueTone.valueColorArgb(
                        dvs.primaryValue,
                        com.zkcarl.zhitang.ui.isAppInDarkTheme(),
                        isMmolBubble,
                        targetLow,
                        targetHigh,
                        veryLowThreshold,
                        veryHighThreshold,
                        statusContentColor.toArgb(),
                    )
                )
                val bubbleAge = android.text.format.DateUtils.getRelativeTimeSpanString(
                    point.timestamp,
                    System.currentTimeMillis(),
                    android.text.format.DateUtils.MINUTE_IN_MILLIS,
                ).toString()
                // Peer rows read what the peer's line drew — calibrated, smoothed,
                // recorded — not the sensor's own point from before any of that.
                val tooltipPeerRows = chartModel.peers.mapNotNull { series ->
                    val cursor = series.cursorAt(point.timestamp) ?: return@mapNotNull null
                    val source = peerChartSeries.firstOrNull { it.sensorId == series.sensorId }
                        ?.points
                        ?.let { com.zkcarl.zhitang.chart.nearestInMinuteOf(it, point.timestamp) { p -> p.timestamp } }
                        ?: return@mapNotNull null
                    val peerIsRaw = series.viewMode == 1 || series.viewMode == 3
                    val calibrated = cursor.line?.value
                        ?.takeIf { it.isFinite() && it > 0.1f }
                        ?.takeIf {
                            peerHasCalibration[series.sensorId] == true ||
                                it != (if (peerIsRaw) source.rawValue else source.value)
                        }
                    TooltipPeerRow(series.viewMode, Color(series.colorArgb), source, calibrated)
                }

                // --- 1. INFO CARD (Top) ---
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .zIndex(2f) // Above calibration tooltips
                        // 1. Move to Cursor X, Fixed Y
                        .offset {
                            androidx.compose.ui.unit.IntOffset(
                                x = cardXOffset.toInt(),
                                y = scrubValueLabelOffsetDp.dp.roundToPx()
                            )
                        }
                        // 2. Center
                        .graphicsLayer { translationX = -size.width / 2f }
                        .graphicsLayer {
                            // Quiet appear: no bounce; opacity settles with finger scrub.
                            alpha = 0.96f
                        }
                        .widthIn(min = 48.dp)
                        .v3FloatingGlass(cardShape)
                        .pointerInput(overlayDataWidthPx, visibleDuration) {
                            detectDragGestures(
                                onDragStart = {
                                    cancelAutoScroll()
                                    isUserInteracting = true
                                    markProgrammaticViewportChange()
                                },
                                onDragEnd = {
                                    isUserInteracting = false
                                    lastInteractionTimestamp = System.currentTimeMillis()
                                },
                                onDragCancel = {
                                    isUserInteracting = false
                                    lastInteractionTimestamp = System.currentTimeMillis()
                                }
                            ) { change, dragAmount ->
                                if (abs(dragAmount.x) >= abs(dragAmount.y)) {
                                    change.consume()
                                    panViewportByPixels(dragAmount.x, overlayDataWidthPx)
                                }
                            }
                        }
                        .pointerInput(plotMaxHeight) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { isAdjustingScrubLabel = true },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val minOffset = 8f
                                    val effectiveHeight =
                                        (plotMaxHeight - chartUnderlayBottomIntPx - previewWindowReservedIntPx).coerceAtLeast(
                                            56.dp.roundToPx()
                                        )
                                    val maxOffset =
                                        ((effectiveHeight - 56.dp.roundToPx()) / density).coerceAtLeast(
                                            minOffset
                                        )
                                    scrubValueLabelOffsetDp =
                                        (scrubValueLabelOffsetDp + dragAmount.y / density).coerceIn(
                                            minOffset,
                                            maxOffset
                                        )
                                },
                                onDragEnd = {
                                    isAdjustingScrubLabel = false
                                    dashboardPrefs.edit()
                                        .putFloat(
                                            "dashboard_scrub_value_label_offset_dp",
                                            scrubValueLabelOffsetDp
                                        )
                                        .apply()
                                },
                                onDragCancel = { isAdjustingScrubLabel = false }
                            )
                        }
                        .clickable { onPointClick?.invoke(getSourcePointAt(point.timestamp) ?: point) },
                    shape = cardShape,
                    color = Color.Transparent,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = null,
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = AppSpace.gutter, vertical = AppSpace.sm),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Paper bubble: traffic colour on the reading; peers keep identity tint.
                        val primaryTooltipColor = if (tooltipPeerRows.isNotEmpty()) {
                            androidx.compose.ui.graphics.lerp(
                                bubbleValueColor,
                                primaryIdentityColor,
                                com.zkcarl.zhitang.SensorVisuals.PRIMARY_TEXT_BLEND
                            )
                        } else {
                            bubbleValueColor
                        }
                        val tooltipMeta = MaterialTheme.colorScheme.onSurfaceVariant
                        val tooltipValueWeight = MaterialTheme.typography.titleMediumEmphasized.fontWeight
                        val styledText = androidx.compose.ui.text.buildAnnotatedString {
                            // Primary Value
                            withStyle(SpanStyle(color = primaryTooltipColor, fontWeight = tooltipValueWeight)) {
                                append(dvs.primaryStr)
                            }

                            // Separator & Secondary — full onSurfaceVariant (AA), no alpha crush.
                            dvs.secondaryStr?.let { sec ->
                                withStyle(SpanStyle(color = tooltipMeta)) {
                                    append(" · ")
                                }
                                withStyle(SpanStyle(color = tooltipMeta, fontWeight = tooltipValueWeight)) {
                                    append(sec)
                                }
                            }

                            // Tertiary (when 3 values exist)
                            dvs.tertiaryStr?.let { ter ->
                                withStyle(SpanStyle(color = tooltipMeta)) {
                                    append(" · ")
                                }
                                withStyle(SpanStyle(color = tooltipMeta)) {
                                    append(ter)
                                }
                            }
                        }

                        Text(
                            text = styledText,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = bubbleAge,
                            style = MaterialTheme.typography.labelMedium,
                            color = tooltipMeta,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        // Uncertainty, when the estimator that produced this
                        // point actually reported it. The range is stated as a
                        // range; the artifact line is phrased as a possibility,
                        // because an elevated posterior probability is not the
                        // same as an artifact having occurred.
                        // Gated on the same preference as the ribbon, not just
                        // on the point carrying an interval. Stored bands outlive
                        // a switch away from Adaptive V2, so without this the
                        // range kept appearing here for a model that never
                        // produced one.
                        point.uncertainty
                            ?.takeIf { it.isUsable && uncertaintyRibbonEnabled }
                            ?.let { uncertainty ->
                            val isMmolTooltip = GlucoseFormatter.isMmol(unit)
                            Text(
                                text = stringResource(
                                    R.string.glucose_likely_range_value,
                                    GlucoseFormatter.format(uncertainty.lower, isMmolTooltip),
                                    GlucoseFormatter.format(uncertainty.upper, isMmolTooltip),
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = tooltipMeta,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            val statusRes = when {
                                (uncertainty.artifactProbability ?: 0f) >= ARTIFACT_NOTICE_PROBABILITY ->
                                    R.string.glucose_possible_artifact
                                (uncertainty.confidence ?: 1f) <= LOW_CONFIDENCE_NOTICE ->
                                    R.string.glucose_uncertainty_elevated
                                else -> null
                            }
                            statusRes?.let {
                                Text(
                                    text = stringResource(it),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tooltipMeta,
                                )
                            }
                        }
                        tooltipPeerRows.forEach { peer ->
                            val peerTextColor = androidx.compose.ui.graphics.lerp(
                                statusContentColor,
                                peer.color,
                                com.zkcarl.zhitang.SensorVisuals.PEER_TEXT_BLEND
                            )
                            val peerDvs = getDisplayValues(peer.point, peer.viewMode, unit, peer.calibratedValue)
                            Text(
                                modifier = Modifier.padding(top = 4.dp),
                                text = buildGlucoseString(
                                    peerDvs,
                                    peerTextColor,
                                    tooltipMeta,
                                    tooltipMeta,
                                    false,
                                    "",
                                    tooltipMeta
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum, lnum")
                            )
                        }
                    }
                }

                // --- 2. TIME CHIP (Bottom) - Text centered on same line as X-axis labels ---
                // Height: 32dp, Corner: 8dp, Padding: horizontal 8dp
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .zIndex(2f) // Above calibration tooltips
                        .offset {
                            androidx.compose.ui.unit.IntOffset(
                                x = cardXOffset.toInt(),
                                y = scrubTimeLabelOffsetDp.dp.roundToPx() - (chartUnderlayBottomIntPx + previewWindowReservedIntPx + labelsLiftPx.toInt()) // Keep chip aligned with visible x-axis band
                            )
                        }
                        .graphicsLayer { translationX = -size.width / 2f }
                        .pointerInput(overlayDataWidthPx, visibleDuration) {
                            detectDragGestures(
                                onDragStart = {
                                    cancelAutoScroll()
                                    isUserInteracting = true
                                    markProgrammaticViewportChange()
                                },
                                onDragEnd = {
                                    isUserInteracting = false
                                    lastInteractionTimestamp = System.currentTimeMillis()
                                },
                                onDragCancel = {
                                    isUserInteracting = false
                                    lastInteractionTimestamp = System.currentTimeMillis()
                                }
                            ) { change, dragAmount ->
                                if (abs(dragAmount.x) >= abs(dragAmount.y)) {
                                    change.consume()
                                    panViewportByPixels(dragAmount.x, overlayDataWidthPx)
                                }
                            }
                        }
                        .pointerInput(plotMaxHeight) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { isAdjustingScrubLabel = true },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val effectiveHeight =
                                        (plotMaxHeight - chartUnderlayBottomIntPx - previewWindowReservedIntPx).coerceAtLeast(
                                            40.dp.roundToPx()
                                        )
                                    val minOffset =
                                        -((effectiveHeight - 40.dp.roundToPx()) / density)
                                    val maxOffset = 16f
                                    scrubTimeLabelOffsetDp =
                                        (scrubTimeLabelOffsetDp + dragAmount.y / density).coerceIn(
                                            minOffset,
                                            maxOffset
                                        )
                                },
                                onDragEnd = {
                                    isAdjustingScrubLabel = false
                                    dashboardPrefs.edit()
                                        .putFloat(
                                            "dashboard_scrub_time_label_offset_dp",
                                            scrubTimeLabelOffsetDp
                                        )
                                        .apply()
                                },
                                onDragCancel = { isAdjustingScrubLabel = false }
                            )
                        }
                        .height(32.dp)
                        .v3FloatingGlass(cardShape)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = point.time,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            // Brace removed here to keep subsequent elements inside BoxWithConstraints

            // --- CALIBRATION TOOLTIPS ---
            // Show permanent tooltips for calibration points in visible range (respects mode)
            // Keep the timestamp glyph on the same baseline as the Canvas-drawn x-axis labels.
            // The old implementation positioned the whole chip from the bottom of the chart and
            // compensated with a guessed dp lift, so the chip's internal Text baseline drifted.
            val chartTimeLabelBaselinePx = (
                plotMaxHeight.toFloat() -
                    chartUnderlayBottomPx -
                    previewWindowReservedPx -
                    labelsLiftPx -
                    28f
                ).coerceAtLeast(0f)
            val calibrationTimestampTextMeasurer = rememberTextMeasurer()
            val calibrationTimestampTextStyle = MaterialTheme.typography.labelSmall
            val calibrationTimestampChipHeightPx = with(LocalDensity.current) { 24.dp.toPx() }
            val viewportStartTooltip = overlayViewportStart
            val viewportEndTooltip = overlayViewportEnd
            val visibleCalibrationsTooltip = visibleCalibrations.filter {
                it.timestamp in viewportStartTooltip..viewportEndTooltip
            }

            val calibrationLabelLocale = java.util.Locale.getDefault()
            val calibrationLabelTimeZone = java.util.TimeZone.getDefault()
            visibleCalibrationsTooltip.forEach { cal ->
                val calXFraction = (cal.timestamp - viewportStartTooltip).toFloat() / overlayDuration
                val calXOffset = (overlayDataWidthPx * calXFraction).coerceIn(0f, overlayDataWidthPx)
                // Collapse/scroll changes pixel positions every frame, not these labels.
                val calTimeStr = remember(cal.timestamp, calibrationLabelLocale, calibrationLabelTimeZone) {
                    java.text.SimpleDateFormat("HH:mm", calibrationLabelLocale).apply {
                        timeZone = calibrationLabelTimeZone
                    }.format(java.util.Date(cal.timestamp))
                }
                val calValueStr = remember(cal.userValue, unit, calibrationLabelLocale) {
                    val isMmolCal = unit.contains("mmol", true)
                    val pattern = if (isMmolCal) {
                        com.zkcarl.zhitang.ui.util.GlucoseFormatter.mmolFormatPattern()
                    } else {
                        "%.0f"
                    }
                    String.format(calibrationLabelLocale, pattern, cal.userValue)
                }
                val calibrationTimestampTextLayout = remember(
                    calTimeStr,
                    calibrationTimestampTextStyle
                ) {
                    calibrationTimestampTextMeasurer.measure(
                        text = calTimeStr,
                        style = calibrationTimestampTextStyle,
                        maxLines = 1,
                        softWrap = false
                    )
                }
                val calibrationTimestampTextBaselineOffsetPx =
                    (calibrationTimestampChipHeightPx - calibrationTimestampTextLayout.size.height) / 2f +
                        calibrationTimestampTextLayout.firstBaseline
                val calibrationTimestampChipTopPx =
                    chartTimeLabelBaselinePx - calibrationTimestampTextBaselineOffsetPx

                val valueTextLayout = calibrationTimestampTextMeasurer.measure(
                    text = calValueStr,
                    style = MaterialTheme.typography.labelMediumEmphasized,
                    maxLines = 1,
                    softWrap = false
                )
                val valueTextBaselineOffsetPx = with(LocalDensity.current) {
                    4.dp.roundToPx() +
                        (maxOf(12.dp.roundToPx(), valueTextLayout.size.height) - valueTextLayout.size.height) / 2
                } + valueTextLayout.firstBaseline

                // Top: Value chip with waterdrop icon (clickable to edit)
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .zIndex(1f) // Below scrubbing tooltip
                        .offset {
                            androidx.compose.ui.unit.IntOffset(
                                x = calXOffset.toInt(),
                                y = (dateTextBaselinePx - valueTextBaselineOffsetPx).roundToInt().coerceAtLeast(0)
                            )
                        }
                        .graphicsLayer { translationX = -size.width / 2f }
                        .clip(RoundedCornerShape(AppRadii.control))
                        .clickable {
                            // Open CalibrationBottomSheet to edit this calibration
                            onCalibrationClick?.invoke(cal)
                        },
                    shape = RoundedCornerShape(AppRadii.control),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Symbols.WaterDrop,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = calValueStr,
                            style = MaterialTheme.typography.labelMediumEmphasized
                        )
                    }
                }

                // Bottom: Time chip
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .zIndex(1f) // Below scrubbing tooltip
                        .offset {
                            androidx.compose.ui.unit.IntOffset(
                                x = calXOffset.toInt(),
                                y = calibrationTimestampChipTopPx.roundToInt()
                            )
                        }
                        .graphicsLayer { translationX = -size.width / 2f }
                        .height(24.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f),
                            RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = calTimeStr,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }


            androidx.compose.animation.AnimatedVisibility(
                visible = showHeaderDate,
                // Grows out of its own top-right corner, where it is anchored, so it reads
                // as the chart putting the label up rather than a rectangle materialising.
                enter = fadeIn(ExpressiveMotion.defaultEffects()) + scaleIn(
                    animationSpec = ExpressiveMotion.defaultSpatial(),
                    initialScale = 0.96f,
                    transformOrigin = TransformOrigin(1f, 0f)
                ),
                exit = fadeOut(ExpressiveMotion.fastEffects()) + scaleOut(
                    animationSpec = ExpressiveMotion.fastSpatial(),
                    targetScale = 0.96f,
                    transformOrigin = TransformOrigin(1f, 0f)
                ),
                // Inside a card it keeps its 16 dp from the card's corner. Full-bleed there
                // is no corner to keep off: it sits at the top of the plot, the list's
                // spacing below the hero row, and ends on the same line as the cards.
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(
                        top = androidx.compose.ui.unit.lerp(8.dp, 0.dp, backdropAlpha),
                        end = headerDateEndInset
                    )
            ) {
                val headerDateShape = RoundedCornerShape(ShapesV3.control)
                Box(
                    modifier = Modifier
                        .height(32.dp)
                        .onSizeChanged { headerDateWidthPx = it.width }
                        .v3FloatingGlass(headerDateShape)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Crossing midnight slides the new date in from the side the pan came
                    // from, so the label moves with the finger instead of blinking. The
                    // pill itself is outside this, so only the text travels; SizeTransform
                    // still morphs its width as the day names change length.
                    AnimatedContent(
                        targetState = headerDay to headerDate,
                        transitionSpec = {
                            val backwards = targetState.first < initialState.first
                            val entryEdge = if (backwards) -1 else 1
                            val enter = slideInHorizontally(ExpressiveMotion.defaultSpatial()) {
                                entryEdge * it / 2
                            } + fadeIn(ExpressiveMotion.defaultEffects())
                            val exit = slideOutHorizontally(ExpressiveMotion.defaultSpatial()) {
                                -entryEdge * it / 2
                            } + fadeOut(ExpressiveMotion.fastEffects())
                            enter togetherWith exit using SizeTransform(clip = false) { _, _ ->
                                ExpressiveMotion.defaultSpatial()
                            }
                        },
                        label = "chartDateHeader"
                    ) { (_, label) ->
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Overlay "回到现在" when the viewport leaves the live edge (pinch/pan review).
            val overlayJumpVisible = !isViewportAtLiveEdge(visibleDuration)
            androidx.compose.animation.AnimatedVisibility(
                visible = overlayJumpVisible,
                enter = androidx.compose.animation.fadeIn() + androidx.compose.animation.scaleIn(),
                exit = androidx.compose.animation.fadeOut() + androidx.compose.animation.scaleOut(),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                com.zkcarl.zhitang.ui.chart.JumpToNowChip(
                    visible = true,
                    onClick = {
                        val latestOrNow = latestDataTimestamp.takeIf { it > 0L } ?: System.currentTimeMillis()
                        val targetTime = liveCenterTimeFor(latestOrNow, visibleDuration)
                        coroutineScope.launch {
                            val maxScroll = 12L * 60L * 60L * 1000L
                            var startScroll = centerTime
                            val diff = targetTime - centerTime
                            if (abs(diff) > maxScroll) {
                                startScroll = targetTime - (if (diff > 0) maxScroll else -maxScroll)
                                centerTime = startScroll
                            }
                            animateChartTime(startScroll, targetTime, stiffness = Spring.StiffnessMedium) { centerTime = it }
                            previewCenterTime = previewCenterTimeForWindowEnd(targetTime + visibleDuration / 2L)
                        }
                    },
                )
            }

            val showPreviewWindow = previewWindowMode == PREVIEW_WINDOW_MODE_ALWAYS ||
                (previewWindowMode == PREVIEW_WINDOW_MODE_EXPANDED_ONLY && chartBoostProgress > 0.02f)

            androidx.compose.animation.AnimatedVisibility(
                visible = showPreviewWindow,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 12.dp, vertical = 12.dp)
                    .graphicsLayer {
                        alpha = previewRevealProgress
                        translationY = (1f - previewRevealProgress) * 18.dp.toPx()
                    }
            ) {
                PreviewWindowNavigator(
                    modifier = Modifier.fillMaxWidth(),
                    renderData = renderData,
                    chartModel = chartModel,
                    previewCenterTime = previewCenterTime,
                    viewMode = renderViewMode,
                    rangeThresholds = rangeThresholds,
                    rangePalette = primaryTracePalette,
                    isMmol = isMmol,
                    currentCenterTime = centerTime,
                    currentVisibleDuration = visibleDuration
                )
            }
            android.os.Trace.endSection()
        }

        // --- ZOOM BUTTONS (Expressive Connected Group) ---
        // --- ZOOM BUTTONS (M3 Expressive: Text + Pill Selection) ---
        // Refined based on user feedback:
        // 1. Alignment: Centered Horizontally (Arrangement) and Vertically.
        // 2. Spacing: Top 16dp, Bottom reduced to 4dp (tighter).
        val configuration = LocalConfiguration.current
        val density = LocalDensity.current
        val items = TimeRange.values()
        val now = System.currentTimeMillis()
        val targetTime = liveCenterTimeFor(latestDataTimestamp.takeIf { it > 0L } ?: now, visibleDuration)
        val isAtNow = abs(centerTime - targetTime) < 60 * 60 * 1000 // 1 hour threshold (Old behavior)
        val showBackToNow = !isAtNow
        val isScrolledRight = centerTime > targetTime
        // Responsive Breakpoints (Using user's original exact constraints)
        val baseInset = (8f * safeExpandedProgress).dp
        val baseInnerPadding = (8f * safeExpandedProgress).dp // Symmetrical now, more breathing room
        val baseVerticalPadding = 8.dp
        val baseOuterButtonWidth = 40.dp // Wider pill to match the taller 40dp height
        val baseOuterButtonHeight = 32.dp // Bumped up from 36dp
        val baseOuterIconSize = 22.dp // Bumped up from 20dp
        val baseBackIconSize = 26.dp
        val baseRangeHeight = 32.dp // Bumped up from 36dp
        val baseRangeHorizontalPadding = 12.dp // Looser horizontal padding around text, active one reduced down below
        val baseRangeClockGap = 4.dp // Comfortable gap between clock icon and text
        val baseRangeClockSize = 16.dp // Bumped up from 16dp
        val baseOuterButtonGap = 6.dp // Keep outer gap wide
        val baseInterItemSpacing = 2.dp // Consistent 1dp everywhere for ranges
        val baseLabelStyle = MaterialTheme.typography.labelLarge // Richer, chunkier font (16sp) to match bigger layout

        val rangeLabels = items.map { stringResource(it.labelResId, it.labelAmount) }
        val rangeTextMeasurer = rememberTextMeasurer()
        // Reserve the bold width for every label so changing selection cannot resize the picker.
        val selectedLabelStyle = MaterialTheme.typography.labelLargeEmphasized
        val rangeLabelsWidth = remember(rangeLabels, selectedLabelStyle, rangeTextMeasurer, density) {
            with(density) {
                rangeLabels.sumOf { label ->
                    rangeTextMeasurer.measure(
                        text = label,
                        style = selectedLabelStyle,
                        softWrap = false,
                        maxLines = 1
                    ).size.width
                }.toDp()
            }
        }

        // Two-phase dynamic shrink: measure the ideal pill width against the available
        // screen width. Phase 1 reduces inter-item spacing. Phase 2 scales everything.
        // Picker container with optional drag handle for chart expansion gesture
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = 8.dp * safeExpandedProgress)
                    .width(32.dp)
                    .height(4.dp * safeExpandedProgress)
                    .graphicsLayer { alpha = chartBoostProgress }
                    .background(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        shape = CircleShape
                    )
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = baseInset),
                contentAlignment = Alignment.Center
            ) {
            // Measure translated labels at the current font scale before sizing the picker.
            val rangesWidth = baseRangeHorizontalPadding * 2 * items.size + rangeLabelsWidth +
                (baseRangeClockSize + baseRangeClockGap) // selected item's icon
            val rangeGapsWidth = baseInterItemSpacing * (items.size - 1)
            // Always reserve space for the Back-to-Now button so the entire UI doesn't visually resize/jump
            val expandControlWidth = if (onToggleExpanded != null) {
                baseOuterButtonGap + baseOuterButtonWidth
            } else {
                0.dp
            }
            val fixedWidth = (baseInnerPadding * 2) +
                baseOuterButtonWidth + baseOuterButtonGap + // date button + gap
                expandControlWidth + // optional chart expand/collapse
                baseOuterButtonGap + baseOuterButtonWidth // gap + back-to-now button
            val idealWidth = fixedWidth + rangesWidth + rangeGapsWidth + 16.dp // tighter safety margin
            val available = maxWidth
            val rangeSpacing = baseInterItemSpacing

            // Fully dynamic sizing: smoothly stretches between 0.75x (smallest screens) to 1.25x (largest screens)
            val uniformScale = if (idealWidth > 0.dp) {
                (available / idealWidth).coerceIn(0.55f, 1f)
            } else 1f

            val safeUniformScale = uniformScale.takeIf { it.isFinite() && it > 0f } ?: 1f

            fun scaled(dp: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp {
                val scaled = dp * safeUniformScale
                return if (scaled.value.isFinite()) {
                    scaled.coerceAtLeast(0.dp)
                } else {
                    dp.coerceAtLeast(0.dp)
                }
            }


            // Button gaps: always consistent (never conditional on adjacent selection)
            val buttonGap = scaled(baseOuterButtonGap)

            // Quiet segmented control: selected = ink weight + soft wash, not a filled tray.
            val inactiveChipColor = Color.Transparent
            val activeChipColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            val trayColor = MaterialTheme.colorScheme.surfaceContainerLowest
                .copy(alpha = 0.92f * safeExpandedProgress)

            Row(
                modifier = Modifier
                    .widthIn(max = maxWidth) // Hard cap: NEVER overflow the container
                    .wrapContentWidth()
                    .background(
                        color = trayColor,
                        shape = RoundedCornerShape(scaled(AppRadii.control))
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(
                            alpha = 0.45f * safeExpandedProgress,
                        ),
                        shape = RoundedCornerShape(scaled(AppRadii.control)),
                    )
                    .padding(
                        horizontal = scaled(baseInnerPadding),
                        vertical = scaled(baseVerticalPadding)
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Fixed Left: Date Picker Button
                Box(
                    modifier = Modifier
                        .requiredSize(width = scaled(baseOuterButtonWidth), height = scaled(baseOuterButtonHeight))
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                        .clickable { showDatePicker = true },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Symbols.DateRange,
                        contentDescription = stringResource(R.string.chart_jump_to_date),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.requiredSize(scaled(baseOuterIconSize))
                    )
                }

                // Explicit expand/collapse — pull-to-zoom is not the only entry.
                if (onToggleExpanded != null) {
                    Spacer(Modifier.width(buttonGap))
                    val chartBoosted = chartBoostProgress > 0.5f
                    Box(
                        modifier = Modifier
                            .requiredSize(
                                width = scaled(baseOuterButtonWidth),
                                height = scaled(baseOuterButtonHeight),
                            )
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                            .clickable(onClick = onToggleExpanded),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (chartBoosted) {
                                Symbols.CloseFullscreenFilled
                            } else {
                                Symbols.OpenInFullFilled
                            },
                            contentDescription = stringResource(
                                if (chartBoosted) R.string.chart_collapse else R.string.chart_expand
                            ),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.requiredSize(scaled(baseOuterIconSize))
                        )
                    }
                }

                // Consistent gap after date picker / expand control
                Spacer(Modifier.width(buttonGap))

                // Time Ranges — connected group style
                items.forEachIndexed { index, range ->
                    // Collapsible gap between range chips (not before the first one)
                    if (index > 0) {
                        Spacer(Modifier.width(scaled(rangeSpacing)))
                    }

                    val rangeDur = range.hours * 60 * 60 * 1000L
                    val isSel = rangeMorphTargetDuration == rangeDur ||
                        abs(visibleDuration - rangeDur) < 1000

                    val colorSpec = com.zkcarl.zhitang.ui.theme.MotionV2.chartCrossfade<Color>()

                    val containerColor by animateColorAsState(
                        targetValue = if (isSel) activeChipColor else inactiveChipColor,
                        animationSpec = colorSpec,
                        label = "ButtonContainerColor"
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSel) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        animationSpec = colorSpec,
                        label = "ButtonContentColor"
                    )

                    // H6: no spin / bounce — selection is colour + shape only.
                    val iconRotation = 0f

                    // Match ConnectedButtonGroup shape morphing
                    val fullRadiusPercent = 50
                    val smallRadiusPercent = 16
                    
                    val targetTopStart = if (isSel || index == 0) fullRadiusPercent else smallRadiusPercent
                    val targetBottomStart = if (isSel || index == 0) fullRadiusPercent else smallRadiusPercent
                    val targetTopEnd = if (isSel || index == items.lastIndex) fullRadiusPercent else smallRadiusPercent
                    val targetBottomEnd = if (isSel || index == items.lastIndex) fullRadiusPercent else smallRadiusPercent
                    val topStart by animateIntAsState(targetTopStart, animationSpec = spring(stiffness = Spring.StiffnessMediumLow), label = "topStart")
                    val bottomStart by animateIntAsState(targetBottomStart, animationSpec = spring(stiffness = Spring.StiffnessMediumLow), label = "bottomStart")
                    val topEnd by animateIntAsState(targetTopEnd, animationSpec = spring(stiffness = Spring.StiffnessMediumLow), label = "topEnd")
                    val bottomEnd by animateIntAsState(targetBottomEnd, animationSpec = spring(stiffness = Spring.StiffnessMediumLow), label = "bottomEnd")

                    val chipShape = RoundedCornerShape(
                        topStartPercent = topStart,
                        topEndPercent = topEnd,
                        bottomEndPercent = bottomEnd,
                        bottomStartPercent = bottomStart
                    )

                    Box(
                        modifier = Modifier
                            .height(scaled(baseRangeHeight))
                            .clip(chipShape)
                            .background(containerColor)
                            .clickable {
                                val now = System.currentTimeMillis()
                                performSubtleTick()
                                markProgrammaticViewportChange(now)
                                cancelAutoScroll()

                                if (isSel) {
                                    startAutoScrollTo(
                                        liveCenterTimeFor(
                                            latestDataTimestamp.takeIf { it > 0L } ?: now,
                                            visibleDuration
                                        )
                                    )
                                } else {
                                    applyTimeRangeDuration(rangeDur)
                                    onTimeRangeSelected?.invoke(range)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(
                                horizontal = scaled(if (isSel) 8.dp else baseRangeHorizontalPadding)
                            )
                        ) {
                            if (isSel) {
                                Icon(
                                    imageVector = Symbols.AccessTime,
                                    contentDescription = null,
                                    tint = contentColor,
                                    modifier = Modifier
                                        .padding(end = scaled(baseRangeClockGap))
                                        .requiredSize(scaled(baseRangeClockSize))
                                        .graphicsLayer { rotationZ = iconRotation }
                                )
                            }

                            Text(
                                text = stringResource(range.labelResId, range.labelAmount),
                                style = if (isSel) selectedLabelStyle else baseLabelStyle,
                                // The picker changes scale throughout collapse. Keep glyph
                                // layout stable; scale the layer and its occupied bounds instead.
                                modifier = Modifier.layout { measurable, constraints ->
                                    val label = measurable.measure(Constraints())
                                    val width = (label.width * safeUniformScale).roundToInt()
                                        .coerceIn(constraints.minWidth, constraints.maxWidth)
                                    val height = (label.height * safeUniformScale).roundToInt()
                                        .coerceIn(constraints.minHeight, constraints.maxHeight)
                                    layout(width, height) {
                                        label.placeWithLayer(0, 0) {
                                            scaleX = safeUniformScale
                                            scaleY = safeUniformScale
                                            transformOrigin = TransformOrigin(0f, 0f)
                                        }
                                    }
                                },
                                color = contentColor,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Fixed Right: Back to Now Button (Slides in cleanly)
                AnimatedVisibility(
                    visible = showBackToNow,
                    enter = fadeIn() + expandHorizontally(expandFrom = Alignment.Start) + scaleIn(),
                    exit = fadeOut() + shrinkHorizontally(shrinkTowards = Alignment.Start) + scaleOut()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Consistent gap before back-to-now
                        Spacer(Modifier.width(buttonGap))

                        Box(
                            modifier = Modifier
                                .requiredSize(width = scaled(baseOuterButtonWidth), height = scaled(baseOuterButtonHeight))
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                .clickable {
                                    performSubtleTick()
                                    markProgrammaticViewportChange()
                                    startAutoScrollTo(targetTime)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isScrolledRight) Symbols.FirstPageFilled else Symbols.LastPageFilled,
                                contentDescription = stringResource(R.string.chart_back_to_now),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.requiredSize(scaled(baseBackIconSize))
                            )
                        }
                    }
                }
            }
            }
        }
        }
    ) { measurables, constraints ->
        val picker = measurables[1].measure(constraints.copy(minHeight = 0))
        val liftPx = pickerLift.roundToPx()
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else picker.height
        val plotHeight = (height - picker.height + liftPx).coerceAtLeast(0)
        val plot = measurables[0].measure(constraints.copy(minHeight = plotHeight, maxHeight = plotHeight))
        pickerOverhangPx.floatValue = (picker.height - liftPx).toFloat()
        layout(constraints.maxWidth, height) {
            plot.place(0, 0)
            picker.place(0, plotHeight - liftPx, zIndex = 1f)
        }
    }

    // Date Picker Dialog
    if (showDatePicker) {
        val dialogColors = DatePickerDefaults.colors(
            containerColor = v3SheetContainerColor(),
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            modifier = Modifier.paperReveal(),
            tonalElevation = 0.dp,
            colors = dialogColors,
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDate ->
                            // Jump to selected date
                            performSubtleTick()
                            markProgrammaticViewportChange()
                            cancelAutoScroll()
                            centerTime = selectedDate + (12 * 60 * 60 * 1000) // Center on noon of selected day
                        }
                        showDatePicker = false
                    },
                    shapes = paperButtonShapes(),
                    contentPadding = ButtonDefaults.TextButtonContentPadding
                ) {
                    Text(stringResource(R.string.go))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }, shapes = paperButtonShapes(), contentPadding = ButtonDefaults.TextButtonContentPadding) {
                    Text(stringResource(R.string.cancel))
                }
            }
        ) {
            rememberV3WindowBackdropBlur()
            DatePicker(
                state = datePickerState,
                // Clear so the dialog frost is not painted twice.
                colors = dialogColors.copy(containerColor = Color.Transparent),
            )
        }
    }
}

/** Which spot a journal chip rests in: its slot or pile layer, and how far it peeks or spreads from it. */
private data class JournalChipSpot(val slot: JournalChipSlot, val front: Long, val depth: Int, val shiftX: Int, val shiftY: Int)

/**
 * One journal chip's motion. The chip follows its resting spot exactly as the chart pans and
 * rescales under it; only when given a new [JournalChipSpot] does it spring there, from wherever
 * it was.
 */
private class JournalChipMotion(private var spot: JournalChipSpot, private var target: Offset) {
    // How far the chip still is from its spot, springing to nothing.
    private val lag = Animatable(Offset.Zero, Offset.VectorConverter)
    // The jump a new spot made, until [settle] hands it to [lag].
    private var jump = Offset.Zero

    val position: Offset get() = target + lag.value + jump

    val isSettled: Boolean get() = jump == Offset.Zero && !lag.isRunning

    fun moveTo(spot: JournalChipSpot, target: Offset) {
        if (spot != this.spot) {
            jump += this.target - target
            this.spot = spot
        }
        this.target = target
    }

    suspend fun settle(animated: Boolean = true) {
        if (jump != Offset.Zero) {
            val from = lag.value + jump
            jump = Offset.Zero
            lag.snapTo(from)
        }
        if (lag.value == Offset.Zero) return
        if (animated) {
            lag.animateTo(Offset.Zero, ExpressiveMotion.defaultSpatial())
        } else {
            lag.snapTo(Offset.Zero)
        }
    }
}

/**
 * Countdown next to the clock glyph on the active-insulin chip. Rendered as "2 h 40 min"
 * rather than "02:40" so it cannot be mistaken for a wall-clock time.
 */
private fun formatRemainingDuration(context: android.content.Context, remainingMillis: Long?): String? {
    if (remainingMillis == null || remainingMillis <= 0L) return null
    val totalMinutes = (remainingMillis / 60_000L).toInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return when {
        hours == 0 -> context.getString(R.string.stats_duration_minutes, minutes)
        minutes == 0 -> context.getString(R.string.stats_duration_hours, hours)
        else -> context.getString(R.string.stats_duration_hours_minutes, hours, minutes)
    }
}

/** Shared spring for the active-insulin chip's size and corner morph, so they move as one. */
private fun <T> activeInsulinMotionSpec() = ExpressiveMotion.defaultSpatial<T>()

/**
 * Which local calendar day a timestamp falls in, as a day number.
 *
 * Cheap enough to call on every pan frame, unlike the `SimpleDateFormat` comparison it
 * replaced. The DST-shortened day is off by an hour at its boundary, which is invisible
 * for a header label.
 */
private fun localDayIndex(millis: Long): Long {
    val zone = java.util.TimeZone.getDefault()
    return Math.floorDiv(millis + zone.getOffset(millis), 86_400_000L)
}

private fun resolveGraphRangeDefaults(
    requestedLow: Float,
    requestedHigh: Float,
    fallbackLow: Float,
    fallbackHigh: Float
): Pair<Float, Float> {
    val safeLow = requestedLow.takeIf { it.isFinite() && it >= 0f } ?: fallbackLow
    val safeHigh = requestedHigh.takeIf { it.isFinite() && it > safeLow + 0.1f } ?: fallbackHigh
    return if (safeHigh > safeLow + 0.1f) {
        safeLow to safeHigh
    } else {
        fallbackLow to fallbackHigh
    }
}
