@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.zkcarl.zhitang.ui

import com.zkcarl.zhitang.ui.theme.textPrimary
import com.zkcarl.zhitang.ui.theme.textSecondary
import com.zkcarl.zhitang.ui.theme.textTertiary

import android.view.HapticFeedbackConstants
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.zkcarl.zhitang.ui.theme.AppElevation
import com.zkcarl.zhitang.ui.theme.AppSpace
import com.zkcarl.zhitang.ui.theme.ShapesV3
import com.zkcarl.zhitang.ui.theme.appleReadingTile
import com.zkcarl.zhitang.ui.theme.v3GlassChrome
import com.zkcarl.zhitang.ui.util.softPress
import com.zkcarl.zhitang.ui.util.toSharedGlucosePoint
import com.zkcarl.zhitang.ui.theme.displayLargeExpressive
import com.zkcarl.zhitang.ui.theme.glucoseValue
import com.zkcarl.zhitang.ui.theme.labelSmallPrim
import com.zkcarl.zhitang.ui.theme.labelLargeExpressive
import com.zkcarl.zhitang.ui.theme.metricValue
import com.zkcarl.zhitang.ui.theme.trendCaption
import com.zkcarl.zhitang.ui.components.CompactSheetDragHandle
import com.zkcarl.zhitang.ui.components.StableModalBottomSheet
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zkcarl.zhitang.ui.theme.displayLargeExpressive
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandVertically
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.draw.rotate as modifierRotate
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.SensorIdentity
import com.zkcarl.zhitang.Applic
import com.zkcarl.zhitang.CurrentDisplaySource
import com.zkcarl.zhitang.DisplayDataState
import androidx.compose.ui.graphics.toArgb
import com.zkcarl.zhitang.GlucoseRangeColors

import com.zkcarl.zhitang.data.GlucoseUiSnapshotStore
import com.zkcarl.zhitang.logic.TrendEngine
import com.zkcarl.zhitang.ui.util.AdaptiveContentWidthClass
import com.zkcarl.zhitang.ui.util.adaptiveContentWidthClass
import com.zkcarl.zhitang.ui.util.rememberAdaptiveWindowMetrics
import com.zkcarl.zhitang.ui.symbols.Symbols

private fun fallbackLowThreshold(isMmol: Boolean): Float = GlucoseRangeColors.defaultLow(isMmol)

private fun fallbackHighThreshold(isMmol: Boolean): Float = GlucoseRangeColors.defaultHigh(isMmol)

private fun fallbackVeryLowThreshold(isMmol: Boolean): Float = GlucoseRangeColors.defaultVeryLow(isMmol)

private fun fallbackVeryHighThreshold(isMmol: Boolean): Float = GlucoseRangeColors.defaultVeryHigh(isMmol)

// The band/severity maths lives in com.zkcarl.zhitang.GlucoseValueTone so the watch
// paints from the same computation instead of its own approximation.
private const val CalibrationDeleteSwipeThresholdFraction = 0.4f
/** Hero trend reads 25 minutes; keep a small margin past that window. */
private const val HERO_TREND_TAIL_MS = 30L * 60L * 1000L

@Composable
fun DashboardCombinedHeader(

    currentGlucose: String,
    currentRate: Float,
    viewMode: Int,
    latestPoint: GlucosePoint?,
    sensorName: String,
    daysRemaining: String,
    sensorStatus: String,
    activeSensors: List<String> = emptyList(),
    sensorProgress: Float = 0f,
    sensorHoursRemaining: Long = 999L,
    currentDay: Int = 0,
    history: List<GlucosePoint> = emptyList(),
    calibratedValue: Float? = null,
    currentSnapshot: CurrentDisplaySource.Snapshot? = null,
    dataState: DisplayDataState.Status? = null,
    isMmol: Boolean,
    targetLow: Float = fallbackLowThreshold(isMmol),
    targetHigh: Float = fallbackHighThreshold(isMmol),
    veryLowThreshold: Float = fallbackVeryLowThreshold(isMmol),
    veryHighThreshold: Float = fallbackVeryHighThreshold(isMmol),
    valueRangeColorsEnabled: Boolean = false,
    arrowForecastColorsEnabled: Boolean = false,
    showDelta: Boolean = false,
    showReadingAge: Boolean = false,
    deltaIntervalMinutes: Int = com.zkcarl.zhitang.GlucoseDelta.DEFAULT_INTERVAL_MINUTES,
    peerReadings: List<PeerCurrentReading> = emptyList(),
    onPeerReadingClick: (String) -> Unit = {},
    onHeroClick: () -> Unit = {},
    /** Optional share action exposed from the long-press 「最后三帧」 sheet. */
    onShareReading: (() -> Unit)? = null,
    onAddSensorClick: () -> Unit = {},
    // Tapping the sensor card (name, lifetime, status) opens the Sensor tab.
    onSensorCardClick: () -> Unit = {},
    // The alarm quiet window: 0 = none, and then nothing is drawn. A running one
    // shows as a chip with its end time; tapping it opens the quiet-window screen.
    quietWindowUntilMs: Long = 0L,
    onQuietWindowClick: () -> Unit = {},
    modifier: Modifier = Modifier,
    /** Home tiles replace the sensor panel with IOB; the Sensors tab still has the panel. */
    showSensorPanel: Boolean = true,
    /**
     * Portrait spotlight: glucose alone as primary visual (large figure + trend caption).
     * Sensor panel stacks under the reading instead of sharing a equal-height tile row.
     */
    spotlight: Boolean = false,
) {
    // Determine Colors based on logic
    // Glucose: primary tonal surface with a very light range tint when fresh data is out of range.
    // Transparent fill — fake glass is drawn on the card modifier (portrait + landscape).
    val glucoseBaseContainerColor = Color.Transparent
    val glucoseContentColor = MaterialTheme.colorScheme.onSurface

    // Sensor: Surface Variant (Tonal) vs Tertiary Container (Expiring)
    // FIX: Replaced fragile string matching (failed in Dutch, false positive in English for "1 days in use")
    // with robust progress-based logic. >90% progress (approx <1.4 days left) triggers Expiring state.
    val isExpiring = sensorProgress > 0.90f
    // FIX: User reported "Silly" contrast in Dark Mode with surfaceVariant (too bright/green).
    // Switched to primaryContainer to match the Glucose Card (Left) for a cohesive dark look.
    // The darker variant is the 40% tone over the screen background, flattened: see-through,
    // it let the chart's grid show through the card once the chart runs behind the header.
    val sensorContainerColor = if (isExpiring) {
        // Quiet warn wash — expiry cue without a saturated green tray.
        com.zkcarl.zhitang.ui.theme.AppTokens.warnWash.let { wash ->
            if (com.zkcarl.zhitang.ui.isAppInDarkTheme()) com.zkcarl.zhitang.ui.theme.AppTokens.warnWashDark else wash
        }
    } else {
        Color.Transparent
    }
    val sensorContentColor = if (isExpiring) {
        if (com.zkcarl.zhitang.ui.isAppInDarkTheme()) {
            com.zkcarl.zhitang.ui.theme.AppTokens.warnDark
        } else {
            com.zkcarl.zhitang.ui.theme.AppTokens.warn
        }
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    // The arrow and Δ describe the shown value, so they end at its reading. With Fewer
    // readings on the current value, that is the last completed interval's reading, older
    // than the newest stored one; readings after it must not move the arrow or the Δ.
    val movementHistory = remember(history, currentSnapshot?.timeMillis) {
        val shownAt = currentSnapshot?.timeMillis
        val shown = if (shownAt == null || (history.lastOrNull()?.timestamp ?: Long.MIN_VALUE) <= shownAt) {
            history
        } else {
            history.filter { it.timestamp <= shownAt }
        }
        // Trend only reads the last 25 minutes. Keep a short tail so the hero
        // does not copy the whole chart history on every reading.
        val newest = shown.lastOrNull()?.timestamp
        if (newest == null) shown else shown.dropWhile { it.timestamp < newest - HERO_TREND_TAIL_MS }
    }
    // Advanced Trend: noise/confidence still come from the hero's measured window,
    // but the glyph velocity must be the coherent GlucoseUiSnapshot / CDS rate so
    // the hero, floating overlay, notification and home-screen widgets cannot
    // disagree at the ±0.5 flat dead-zone edge.
    val trendResult = remember(movementHistory, latestPoint, currentSnapshot, viewMode, isMmol) {
        val fromHistory = when {
            movementHistory.isNotEmpty() -> {
                val nativeList = movementHistory.map {
                    com.zkcarl.zhitang.GlucosePoint(it.timestamp, it.value, it.rawValue)
                }
                val trendPoints = com.zkcarl.zhitang.DisplayTrendSource.resolveTrendPoints(
                    nativeList, currentSnapshot, null
                )
                com.zkcarl.zhitang.logic.TrendEngine.calculateTrend(
                    trendPoints,
                    useRaw = (viewMode == 1 || viewMode == 3),
                    isMmol = isMmol,
                )
            }
            latestPoint != null -> {
                val nativeList = listOf(
                    com.zkcarl.zhitang.GlucosePoint(
                        latestPoint.timestamp, latestPoint.value, latestPoint.rawValue
                    )
                )
                com.zkcarl.zhitang.logic.TrendEngine.calculateTrend(
                    nativeList,
                    useRaw = (viewMode == 1 || viewMode == 3),
                    isMmol = isMmol,
                )
            }
            else -> com.zkcarl.zhitang.logic.TrendEngine.TrendResult(
                com.zkcarl.zhitang.logic.TrendEngine.TrendState.Unknown, 0f, 0f, 0f, 0f
            )
        }
        val snapRate = currentSnapshot?.rate?.takeIf { it.isFinite() }
        if (snapRate != null) {
            fromHistory.copy(
                state = com.zkcarl.zhitang.logic.TrendEngine.stateFor(snapRate),
                velocity = snapRate,
            )
        } else {
            fromHistory
        }
    }
    // Signed change over the selected interval — a raw
    // number to sanity-check the estimated arrow against. Same computation as
    // the per-row deltas in the readings list, anchored at the newest point.
    val heroDeltaText = if (showDelta) {
        remember(history, currentSnapshot, latestPoint, sensorName, isMmol, deltaIntervalMinutes, viewMode) {
            val shownAt = currentSnapshot?.timeMillis ?: latestPoint?.timestamp ?: return@remember null
            val sensorId = currentSnapshot?.sensorId?.takeIf { it.isNotBlank() } ?: sensorName
            com.zkcarl.zhitang.DisplayDeltaSource.format(
                enabled = true,
                history = history.map { it.toSharedGlucosePoint() },
                sensorId = sensorId,
                shownAt = shownAt,
                viewMode = viewMode,
                isMmol = isMmol,
                intervalMinutes = deltaIntervalMinutes,
                now = System.currentTimeMillis(),
                maxAgeMillis = com.zkcarl.zhitang.Notify.glucosetimeout,
            ).ifBlank { null }
        }
    } else {
        null
    }
    val adaptiveMetrics = rememberAdaptiveWindowMetrics()
    val isLandscape = adaptiveMetrics.isLandscape
    // Spotlight uses the same paper radius as other cards — oversized hero radius felt promotional.
    // Glass chrome is applied on the hero/sensor modifiers.
    val paperShape = RoundedCornerShape(
        if (spotlight && com.zkcarl.zhitang.ui.theme.isAppStyleApple()) {
            com.zkcarl.zhitang.ui.theme.ShapesApple.tile
        } else {
            com.zkcarl.zhitang.ui.theme.lookCardRadius()
        }
    )

    // 1. Resolve Values from the coherent glucose UI snapshot (unit / thresholds /
    // reading bump the same revision). Fallback only when the caller omitted it.
    val glucoseUiSnapshot by GlucoseUiSnapshotStore.snapshot.collectAsStateWithLifecycle()
    val refreshRevision = glucoseUiSnapshot.revision
    val resolvedCurrentSnapshot = currentSnapshot ?: glucoseUiSnapshot.current
    val sensorPresent = sensorName.isNotBlank() || activeSensors.isNotEmpty() ||
        glucoseUiSnapshot.connectionAlive
    val sensorDisplayName = remember(refreshRevision, sensorName) {
        com.zkcarl.zhitang.drivers.ManagedSensorRuntime.resolveUiSnapshot(sensorName)
            ?.displayName
            ?.takeIf { it.isNotBlank() }
            ?: sensorName
    }
    val cloneTransport = remember(refreshRevision, sensorName) {
        com.zkcarl.zhitang.CloneTransportPresentation.sensorTransport(
            com.zkcarl.zhitang.CloneSensorRegistry.liveTransportForSensor(sensorName),
        )
    }
    val isCloneSource = remember(refreshRevision, sensorName) {
        com.zkcarl.zhitang.CloneSensorRegistry.isCloneSensor(sensorName)
    }
    val resolvedDataState = dataState ?: remember(
        resolvedCurrentSnapshot?.timeMillis,
        latestPoint?.timestamp,
        sensorPresent
    ) {
        DisplayDataState.resolve(
            sensorPresent = sensorPresent,
            currentTimestampMillis = resolvedCurrentSnapshot?.timeMillis ?: 0L,
            latestHistoryTimestampMillis = latestPoint?.timestamp ?: 0L
        )
    }
    val statusCopy = rememberDashboardDataStatusText(
        dataState = resolvedDataState,
        sensorStatus = sensorStatus
    )
    val isFreshData = resolvedDataState.isFresh
    // Keep the last figure even when stale: blanking the hero made a 5-minute gap
    // look like "no value" while the readings list still showed the newest sample.
    val dvs = remember(resolvedCurrentSnapshot, latestPoint, viewMode, calibratedValue) {
        resolvedCurrentSnapshot?.displayValues ?: latestPoint?.let {
            getDisplayValues(it, viewMode, "", calibratedValue)
        }
    }

    // Age chip only while fresh — past the display timeout the status line below
    // already names how long we have been without a new sample.
    val primaryReadingMillis = if (isFreshData) {
        resolvedCurrentSnapshot?.timeMillis?.takeIf { it > 0L }
            ?: latestPoint?.timestamp?.takeIf { it > 0L }
    } else {
        null
    }
    // Freshness dot uses wall-clock sample time even when stale, so the tile
    // shows "getting old" without putting sensor leftover / link / warm-up copy
    // on the six-tile glucose cell.
    val freshnessReadingMillis = resolvedCurrentSnapshot?.timeMillis?.takeIf { it > 0L }
        ?: latestPoint?.timestamp?.takeIf { it > 0L }
    val freshnessDotColor = rememberGlucoseFreshnessDotColor(
        readingMillis = freshnessReadingMillis,
        dark = com.zkcarl.zhitang.ui.isAppInDarkTheme(),
    )
    var showLastFramesSheet by remember { mutableStateOf(false) }
    val lastFrameRows = remember(history, latestPoint, sensorName, showLastFramesSheet) {
        if (!showLastFramesSheet) emptyList()
        else glucoseLastFrameRows(
            context = Applic.app,
            history = history,
            latestPoint = latestPoint,
            preferredSensorId = sensorName,
        )
    }

    val primaryText = dvs?.primaryStr ?: currentGlucose
    // The newest point's credible interval, when the active estimator reports
    // one. Rendered as a quiet second line under the value rather than a badge:
    // it is context for the number above it, not a separate fact.
    val uncertaintyEnabled = rememberUncertaintyRibbonEnabled()
    val currentRangeText = remember(history, latestPoint, sensorName, resolvedCurrentSnapshot, isMmol, viewMode, isFreshData, uncertaintyEnabled) {
        heroUncertaintyText(
            history, latestPoint, sensorName, resolvedCurrentSnapshot?.sensorId,
            resolvedCurrentSnapshot?.timeMillis ?: latestPoint?.timestamp ?: 0L,
            viewMode, isMmol, isFreshData, uncertaintyEnabled
        )
    }
    val observedMain = dvs?.takeIf {
        val owner = resolvedCurrentSnapshot?.sensorId ?: latestPoint?.sensorSerial
        owner != null && com.zkcarl.zhitang.SensorIdentity.matches(owner, sensorName)
    }?.let { values ->
        primaryReadingMillis?.let { at ->
            PeerCurrentReading(sensorName, values.primaryStr, values.secondaryStr,
                resolvedCurrentSnapshot?.rate ?: currentRate, at)
        }
    }
    val heroPeerReadings = rememberHeroPeerReadings(observedMain, peerReadings, isMmol)
    val selectedPeerReadings = heroPeerReadings.filter { peer ->
        !com.zkcarl.zhitang.SensorIdentity.matches(peer.sensorId, sensorName) &&
            activeSensors.any { com.zkcarl.zhitang.SensorIdentity.matches(it, peer.sensorId) } &&
            DisplayDataState.resolve(true, peer.timeMillis, 0L).isFresh
    }
    val secondaryPeer = SecondarySensorDisplay.peerForHero(dvs, sensorName, selectedPeerReadings)
    val remainingPeers = selectedPeerReadings.filterNot { it == secondaryPeer }
    val secondaryText = dvs?.secondaryStr
    val tertiaryText = dvs?.tertiaryStr
    val hasSecondary = secondaryText != null
    val hasTertiary = tertiaryText != null
    val hasThreeValues = hasSecondary && hasTertiary
    val isDark = com.zkcarl.zhitang.ui.isAppInDarkTheme()
    // Optional GDH-style traffic coloring of the value itself: green in
    // target range, yellow up to the alarm bounds, red beyond.
    // Spotlight keeps in-range ink neutral — only out-of-range shouts.
    val primaryValueForColor = dvs?.primaryValue ?: Float.NaN
    val fallbackArgb = glucoseContentColor.toArgb()
    val trafficValueColor = remember(
        primaryValueForColor, isDark, isMmol, targetLow, targetHigh,
        veryLowThreshold, veryHighThreshold, fallbackArgb
    ) {
        Color(
            GlucoseRangeColors.trafficColorForValue(
                primaryValueForColor,
                targetLow,
                targetHigh,
                veryLowThreshold,
                veryHighThreshold,
                isDark,
                isMmol,
                fallbackArgb
            )
        )
    }
    val inTarget = primaryValueForColor.isFinite() &&
        primaryValueForColor >= targetLow &&
        primaryValueForColor <= targetHigh
    val heroValueColor = when {
        !valueRangeColorsEnabled || !isFreshData -> glucoseContentColor
        spotlight && inTarget -> glucoseContentColor
        else -> trafficValueColor
    }
    // Arrow: optionally colored by the 30-minute linear forecast (the value
    // says where you are, the arrow where you're heading). isFreshData uses
    // the display timeout, which is too lenient for a forecast: after a
    // reconnect gap the trend only describes the pre-gap drop, so the
    // classifier additionally caps the data age.
    val heroArrowColor = com.zkcarl.zhitang.ui.theme.AppTokens.trendColor(
        trendResult.state,
        dark = com.zkcarl.zhitang.ui.isAppInDarkTheme(),
    )
    val heroReading = HeroReading(
        primaryText = primaryText,
        secondaryText = secondaryText,
        tertiaryText = tertiaryText,
        deltaText = heroDeltaText,
        rangeText = currentRangeText,
        unitLabel = if (isMmol) "mmol/L" else "mg/dL",
        trend = trendResult,
        valueColor = heroValueColor,
        arrowColor = heroArrowColor,
        contentColor = glucoseContentColor,
        freshnessColor = freshnessDotColor,
    )
    val heroPeers = HeroPeers(
        mainSensorId = sensorName,
        paired = secondaryPeer,
        others = remainingPeers,
        selectedSensorIds = activeSensors,
        uncertaintyEnabled = uncertaintyEnabled,
        onPeerClick = onPeerReadingClick
    )

    // With no sensor there is no sensor card, so nothing can name or count down a removed
    // one, and the reading card takes the sensor card's outer corners too.
    val showSensorCard = showSensorPanel && statusCopy?.isNoSensor != true
    val heroShape = paperShape
    val sensorShape = paperShape

    // Priority: the status when it matters, else the lifetime ("1 / 14").
    val lifecycleShown = sensorHoursRemaining in 0L..24L || daysRemaining.isNotEmpty()
    val heroOwnsAwaitingStatus = resolvedDataState.isAwaitingData && statusCopy != null && lifecycleShown
    val sensorPanelStatus = sensorStatus.takeIf {
        shouldShowDashboardSensorStatus(
            isCloneSource = isCloneSource,
            isFreshData = isFreshData,
            sensorStatus = sensorStatus,
            heroOwnsAwaitingStatus = heroOwnsAwaitingStatus,
        )
    }

    // The header knows its width before it composes: every size-dependent choice below is
    // made for the width the cards really get, in the same pass, not a frame later.
    var sensorPanelCrowded by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val rowWidthPx = constraints.maxWidth
        val stacked = isLandscape
        val heroShareWidthPx = if (stacked || !showSensorCard) {
            rowWidthPx
        } else {
            heroSensorBaseSplit(rowWidthPx - with(LocalDensity.current) { HeroSensorGap.roundToPx() }).first
        }
        val heroLayout = resolveHeroLayout(
            widthPx = heroShareWidthPx,
            isCompactWindow = adaptiveMetrics.isCompact,
            isLandscape = isLandscape,
            reading = heroReading,
            peers = heroPeers,
            // Status-only layout only when there is no figure left; otherwise the last
            // reading keeps the spotlight size and the status sits as a caption under it.
            hasStatus = statusCopy != null && (
                statusCopy.isNoSensor ||
                    heroReading.primaryText.isBlank() ||
                    heroReading.primaryText == "—" ||
                    heroReading.primaryText == "-"
                ),
            sensorPanelCrowded = sensorPanelCrowded,
            spotlight = spotlight,
        )

        val heroCard: @Composable (Modifier) -> Unit = { cardModifier ->
            DashboardHeroCard(
                layout = heroLayout,
                reading = heroReading,
                peers = heroPeers,
                statusCopy = statusCopy,
                isLandscape = isLandscape,
                widthPx = heroShareWidthPx,
                containerColor = glucoseBaseContainerColor,
                shape = heroShape,
                onClick = onHeroClick,
                onLongClick = { showLastFramesSheet = true },
                onAddSensorClick = onAddSensorClick,
                modifier = cardModifier.then(
                    if (com.zkcarl.zhitang.ui.theme.isAppStyleApple()) {
                        Modifier.appleReadingTile(heroShape)
                    } else {
                        Modifier.v3GlassChrome(heroShape)
                    }
                ),
                elevation = 0.dp,
            )
        }
        if (showLastFramesSheet) {
            GlucoseLastFramesBottomSheet(
                frames = lastFrameRows,
                onDismiss = { showLastFramesSheet = false },
                onShareReading = onShareReading,
            )
        }
        val sensorPanel: @Composable (Modifier) -> Unit = { panelModifier ->
            DashboardSensorPanel(
                displayName = sensorDisplayName,
                isCloneSource = isCloneSource,
                cloneTransport = cloneTransport,
                activeSensors = activeSensors,
                statusText = sensorPanelStatus,
                daysText = daysRemaining,
                hoursRemaining = sensorHoursRemaining,
                currentDay = currentDay,
                progress = sensorProgress,
                noiseLevel = trendResult.noiseLevel,
                readingMillis = if (showReadingAge) primaryReadingMillis else null,
                quietWindowUntilMs = quietWindowUntilMs,
                containerColor = sensorContainerColor,
                contentColor = sensorContentColor,
                shape = sensorShape,
                onClick = onSensorCardClick,
                onQuietWindowClick = onQuietWindowClick,
                modifier = panelModifier.then(
                    if (com.zkcarl.zhitang.ui.theme.isAppStyleApple()) {
                        Modifier.appleReadingTile(sensorShape)
                    } else {
                        Modifier.v3GlassChrome(sensorShape)
                    }
                ),
            )
        }

        if (stacked || spotlight) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(if (spotlight) AppSpace.row else AppSpace.tile)
            ) {
                heroCard(Modifier.fillMaxWidth())
                if (showSensorCard) {
                    sensorPanel(Modifier.fillMaxWidth())
                }
            }
        } else {
            HeroSensorSplit(
                heroNeedPx = heroLayout.contentNeedPx,
                heroRoomyNeedPx = heroLayout.roomyContentNeedPx,
                onPanelCrowded = { sensorPanelCrowded = it },
                modifier = Modifier.fillMaxWidth().fillMaxHeight()
            ) {
                heroCard(Modifier.fillMaxSize())
                if (showSensorCard) {
                    sensorPanel(Modifier.fillMaxSize())
                }
            }
        }
    }
}

/** What the reading card says, resolved once by the header. */
private class HeroReading(
    val primaryText: String,
    val secondaryText: String?,
    val tertiaryText: String?,
    val deltaText: String?,
    val rangeText: String?,
    val unitLabel: String,
    val trend: TrendEngine.TrendResult,
    val valueColor: Color,
    val arrowColor: Color,
    val contentColor: Color,
    val freshnessColor: Color? = null,
) {
    val hasThreeValues: Boolean get() = secondaryText != null && tertiaryText != null
    val isSingleValue: Boolean get() = secondaryText == null && tertiaryText == null
}

/** The other selected sensors' readings shown inside the reading card. */
private class HeroPeers(
    val mainSensorId: String,
    /** The peer drawn beside the main reading at nearly its size. */
    val paired: PeerCurrentReading?,
    /** The rest, as a strip of chips under the reading. */
    val others: List<PeerCurrentReading>,
    val selectedSensorIds: List<String>,
    val uncertaintyEnabled: Boolean,
    val onPeerClick: (String) -> Unit
) {
    val any: Boolean get() = paired != null || others.isNotEmpty()
}

/**
 * Every size the reading card's content uses, chosen for one card width: paddings, type
 * styles, the arrow, where the delta goes — and [contentNeedPx], what all of it adds up to.
 */
private class HeroLayout(
    val startPadding: Dp,
    val endPadding: Dp,
    val verticalPadding: Dp,
    /** The single-reading card height, which every other arrangement is pinned to. */
    val contentMinHeight: Dp,
    val trendIconSize: Dp,
    val clusterGap: Dp,
    val primaryStyle: TextStyle,
    val secondaryInlineStyle: TextStyle,
    val secondaryStackStyle: TextStyle,
    val tertiaryStackStyle: TextStyle,
    val statusTitleStyle: TextStyle,
    /**
     * A lone value with room beside it carries the delta there; otherwise, or when the
     * sensor panel needs that room, the delta sits under the arrow.
     */
    val deltaBesideValue: Boolean,
    /**
     * The card width its content takes at full size, or null when the card has no width
     * to spare: a status line that wraps, peers that scale to fill, a value already
     * shrunk to fit. See [sensorPanelWidth].
     */
    val contentNeedPx: Int?,
    /** [contentNeedPx] with the delta beside the value, when the card would put it there. */
    val roomyContentNeedPx: Int?,
    /** Portrait home tiles share height with IOB and need the pair centred as one line. */
    val homeTiles: Boolean = false,
    /** Spotlight hero: show trend caption under the value row. */
    val spotlight: Boolean = false,
) {
    val contentPadding: PaddingValues
        get() = PaddingValues(start = startPadding, top = verticalPadding, end = endPadding, bottom = verticalPadding)
}

@Composable
private fun resolveHeroLayout(
    widthPx: Int,
    isCompactWindow: Boolean,
    isLandscape: Boolean,
    reading: HeroReading,
    peers: HeroPeers,
    hasStatus: Boolean,
    sensorPanelCrowded: Boolean,
    spotlight: Boolean = false,
): HeroLayout {
    val density = LocalDensity.current
    val typography = MaterialTheme.typography
    val textMeasurer = rememberTextMeasurer()
    val widthClass = if (isCompactWindow && !isLandscape) {
        // A short window can still be wide. Width alone would select the largest
        // display type and make the header dominate the viewport.
        AdaptiveContentWidthClass.Compact
    } else {
        adaptiveContentWidthClass(
            width = with(density) { widthPx.toDp() },
            compactMax = 220.dp,
            mediumMax = 280.dp
        )
    }
    // Spotlight owns the primary visual; do not squash into the old equal-height tile.
    val homeTiles = !isLandscape && !spotlight
    val compact = homeTiles || (!spotlight && widthClass == AdaptiveContentWidthClass.Compact)
    val startPadding = when {
        isLandscape -> AppSpace.gutter
        spotlight -> AppSpace.gutter
        homeTiles -> AppSpace.sm
        compact -> AppSpace.gutter
        widthClass == AdaptiveContentWidthClass.Medium -> AppSpace.gutter
        else -> AppSpace.section
    }
    val endPadding = when {
        spotlight -> AppSpace.sm
        homeTiles -> AppSpace.sm
        compact -> AppSpace.sm
        else -> AppSpace.gutter
    }
    // Peers without a paired one shrink the main reading to leave the chip strip its row.
    val peerScale = if (peers.paired == null && peers.any) 0.74f else 1f
    // Single-sensor padding defines the card height. With peers the inner padding is
    // smaller, so the scaled value + chip cluster fills the SAME pinned height.
    val singleVerticalPadding = when {
        spotlight -> AppSpace.sm
        homeTiles -> AppSpace.xs
        compact -> AppSpace.sm
        else -> AppSpace.sm
    }
    val verticalPadding = if (peers.any && !spotlight) AppSpace.xs else singleVerticalPadding
    val fullPrimaryStyle = when {
        // Only the home spotlight hero may use 60sp.
        spotlight -> typography.glucoseValue
        homeTiles -> typography.displayMedium.centerInHomeTile()
        compact -> typography.displayMedium
        else -> typography.displayMedium
    }.copy(fontFeatureSettings = "tnum, lnum")
    val measuredContentMinHeight = remember(fullPrimaryStyle, density, singleVerticalPadding, spotlight) {
        with(density) {
            textMeasurer.measure("0,0", style = fullPrimaryStyle, maxLines = 1).size.height.toDp()
        } + singleVerticalPadding * 2 + if (spotlight) 4.dp else 0.dp
    }
    // Portrait home tiles share a fixed height with the IOB/food cards below.
    val contentMinHeight = if (homeTiles) DashboardHomeTileMinHeight else measuredContentMinHeight
    val trendIconSize = when {
        spotlight -> 22.dp
        homeTiles -> 18.dp
        widthClass == AdaptiveContentWidthClass.Compact -> 30.dp
        widthClass == AdaptiveContentWidthClass.Medium -> 38.dp
        else -> 42.dp
    } * peerScale
    val clusterGap = if (spotlight) 8.dp else if (compact) 8.dp else 12.dp
    val primaryStyle = fullPrimaryStyle.scaleForHero(peerScale)
    val secondaryInlineStyle = when {
        // Spotlight pair: support stays one step under the primary, not a tiny caption.
        spotlight -> typography.titleLarge
        homeTiles -> typography.metricValue.centerInHomeTile()
        widthClass == AdaptiveContentWidthClass.Compact -> typography.headlineSmall
        widthClass == AdaptiveContentWidthClass.Medium -> typography.headlineMedium
        else -> typography.headlineLarge
    }.copy(fontFeatureSettings = "tnum, lnum").scaleForHero(peerScale)
    val secondaryStackStyle = when (widthClass) {
        AdaptiveContentWidthClass.Compact -> typography.titleLarge.copy(letterSpacing = 0.18.sp, lineHeight = 24.sp)
        AdaptiveContentWidthClass.Medium -> typography.headlineMedium.copy(letterSpacing = 0.10.sp, lineHeight = 34.sp)
        AdaptiveContentWidthClass.Expanded -> typography.headlineLarge.copy(letterSpacing = 0.06.sp, lineHeight = 40.sp)
    }.copy(fontFeatureSettings = "tnum, lnum").scaleForHero(peerScale)
    val tertiaryStackStyle = when (widthClass) {
        AdaptiveContentWidthClass.Compact -> typography.titleSmall.copy(letterSpacing = 0.22.sp, lineHeight = 18.sp)
        AdaptiveContentWidthClass.Medium -> typography.titleMedium.copy(letterSpacing = 0.16.sp, lineHeight = 24.sp)
        AdaptiveContentWidthClass.Expanded -> typography.titleLarge.copy(letterSpacing = 0.10.sp, lineHeight = 30.sp)
    }.copy(fontFeatureSettings = "tnum, lnum").scaleForHero(peerScale)
    val statusTitleStyle = when (widthClass) {
        AdaptiveContentWidthClass.Compact -> typography.titleMedium
        AdaptiveContentWidthClass.Medium -> typography.titleLarge
        AdaptiveContentWidthClass.Expanded -> typography.headlineSmall
    }.copy(fontFeatureSettings = "tnum, lnum")

    val besideValueDeltaStyle = typography.bodyLarge.copy(fontFeatureSettings = "tnum, lnum")
    val underArrowDeltaStyle = typography.bodySmall.copy(fontFeatureSettings = "tnum, lnum")
    // Only the single-value layout places the delta beside the value, and only when the
    // whole line fits. Two and three values keep it beneath the trend arrow.
    val deltaFitsBesideValue = reading.isSingleValue && reading.deltaText?.let { delta ->
        val primaryWidth = textMeasurer.measure(reading.primaryText, style = primaryStyle, maxLines = 1).size.width
        val deltaWidth = textMeasurer.measure(delta, style = besideValueDeltaStyle, maxLines = 1).size.width
        val chromeWidth = with(density) {
            (startPadding + endPadding + clusterGap + trendIconSize + HeroDeltaBesideValueGap).roundToPx()
        }
        primaryWidth + deltaWidth + chromeWidth <= widthPx
    } == true

    val pairDotGap = HeroSeparatorDot.gap(secondaryInlineStyle)
    val pairDotDiameter = HeroSeparatorDot.diameter(secondaryInlineStyle)
    val stackDotGap = HeroSeparatorDot.gap(secondaryStackStyle)
    val stackDotDiameter = HeroSeparatorDot.diameter(secondaryStackStyle)
    val givesWidth = !hasStatus && !isLandscape && !peers.any
    fun contentNeedPx(deltaBeside: Boolean): Int? = with(density) {
        val delta = reading.deltaText.takeUnless { it.isNullOrEmpty() }
        val clusterWidth = heroValueClusterWidthPx(
            textMeasurer = textMeasurer,
            density = density,
            primaryText = reading.primaryText,
            secondaryText = reading.secondaryText,
            tertiaryText = reading.tertiaryText,
            primaryStyle = primaryStyle,
            secondaryInlineStyle = secondaryInlineStyle,
            secondaryStackStyle = secondaryStackStyle,
            tertiaryStackStyle = tertiaryStackStyle,
            pairDotGap = pairDotGap,
            pairDotDiameter = pairDotDiameter,
            stackDotGap = stackDotGap,
            stackDotDiameter = stackDotDiameter,
            deltaText = delta.takeIf { deltaBeside },
            pairDeltaStyle = underArrowDeltaStyle,
            loneDeltaStyle = besideValueDeltaStyle
        )
        val underArrowDeltaWidth = if (delta != null && !deltaBeside) {
            textMeasurer.measure(delta, style = underArrowDeltaStyle, maxLines = 1).size.width
        } else {
            0
        }
        // One dp over the sum: the pieces round to whole pixels one by one.
        val need = startPadding.roundToPx() + clusterWidth + clusterGap.roundToPx() +
            maxOf(trendIconSize.roundToPx(), underArrowDeltaWidth) + endPadding.roundToPx() + 1.dp.roundToPx()
        need.takeIf { it <= widthPx }
    }
    val deltaBesideValue = deltaFitsBesideValue && !(givesWidth && sensorPanelCrowded)

    return HeroLayout(
        startPadding = startPadding,
        endPadding = endPadding,
        verticalPadding = verticalPadding,
        contentMinHeight = contentMinHeight,
        trendIconSize = trendIconSize,
        clusterGap = clusterGap,
        primaryStyle = primaryStyle,
        secondaryInlineStyle = secondaryInlineStyle,
        secondaryStackStyle = secondaryStackStyle,
        tertiaryStackStyle = tertiaryStackStyle,
        statusTitleStyle = statusTitleStyle,
        deltaBesideValue = deltaBesideValue,
        contentNeedPx = if (givesWidth) contentNeedPx(deltaBesideValue) else null,
        roomyContentNeedPx = if (givesWidth && deltaFitsBesideValue) contentNeedPx(deltaBeside = true) else null,
        homeTiles = homeTiles,
        spotlight = spotlight,
    )
}

/** Space between a lone value and the delta beside it. */
private val HeroDeltaBesideValueGap = 16.dp

/** The reading card: the value with its arrow, or the state there is no value for. */
@Composable
private fun DashboardHeroCard(
    layout: HeroLayout,
    reading: HeroReading,
    peers: HeroPeers,
    statusCopy: DashboardDataStatusText?,
    isLandscape: Boolean,
    widthPx: Int,
    containerColor: Color,
    shape: androidx.compose.ui.graphics.Shape,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    onAddSensorClick: () -> Unit,
    modifier: Modifier = Modifier,
    elevation: androidx.compose.ui.unit.Dp = AppElevation.none,
) {
    val colors = CardDefaults.cardColors(containerColor = containerColor, contentColor = reading.contentColor)
    val elevationSpec = CardDefaults.cardElevation(defaultElevation = elevation)
    // Spotlight wraps content height — fillMaxSize left a tall empty card.
    val contentModifier = if (layout.spotlight) Modifier.fillMaxWidth() else Modifier.fillMaxSize()
    val hasRetainedReading = reading.primaryText.isNotBlank() &&
        reading.primaryText != "—" &&
        reading.primaryText != "-"
    when {
        statusCopy != null && statusCopy.isNoSensor -> Card(
            modifier = modifier.heightIn(min = if (isLandscape) 96.dp else layout.contentMinHeight),
            colors = colors,
            elevation = elevationSpec,
            shape = shape,
        ) {
            HeroNoSensorContent(
                statusCopy.title, layout, reading.contentColor, isLandscape, widthPx, onAddSensorClick, contentModifier
            )
        }

        // Stale / waiting with no figure left to show.
        statusCopy != null && !hasRetainedReading -> Card(
            modifier = modifier.heightIn(min = if (isLandscape) 96.dp else layout.contentMinHeight),
            colors = colors,
            elevation = elevationSpec,
            shape = shape,
        ) {
            HeroStatusContent(statusCopy, layout, reading.contentColor, contentModifier)
        }

        else -> {
            val pressSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
            Card(
            modifier = modifier
                .then(Modifier.softPress(interactionSource = pressSource))
                .combinedClickable(
                    interactionSource = pressSource,
                    indication = null,
                    onClick = onClick,
                    onLongClick = onLongClick,
                ),
            colors = colors,
            elevation = elevationSpec,
            shape = shape,
        ) {
            Column(
                modifier = contentModifier,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    when {
                        peers.paired != null -> HeroPairedContent(layout, reading, peers, peers.paired)
                        isLandscape -> HeroStackedReadingContent(layout, reading, peers)
                        layout.spotlight -> SpotlightHeroReadingContent(layout, reading, peers)
                        else -> HeroReadingContent(layout, reading, peers)
                    }
                }
                if (statusCopy != null) {
                    HeroStatusCaption(
                        statusCopy = statusCopy,
                        contentColor = reading.contentColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                start = layout.contentPadding.calculateStartPadding(LayoutDirection.Ltr),
                                end = layout.contentPadding.calculateEndPadding(LayoutDirection.Ltr),
                                bottom = layout.contentPadding.calculateBottomPadding()
                            )
                    )
                }
            }
        }
        }
    }
}

/** Compact stale / waiting line under a retained last reading. */
@Composable
private fun HeroStatusCaption(
    statusCopy: DashboardDataStatusText,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = statusCopy.title,
            style = MaterialTheme.typography.labelMedium,
            color = textSecondary(),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        DataStatusPulse(color = contentColor, subdued = statusCopy.isStale)
    }
}

@Composable
private fun HeroNoSensorContent(
    title: String,
    layout: HeroLayout,
    contentColor: Color,
    isLandscape: Boolean,
    widthPx: Int,
    onAddSensorClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    // Beside the button only while the title still fits in its two lines: a long
    // translation at a large font size would otherwise be cut off mid-word.
    val addSensorLabel = stringResource(R.string.add_sensor)
    val buttonLabelStyle = MaterialTheme.typography.labelLarge
    val titleBesideButtonFits = !isLandscape && with(density) {
        val buttonWidth = textMeasurer.measure(addSensorLabel, style = buttonLabelStyle, maxLines = 1)
            .size.width + ButtonDefaults.ContentPadding.calculateStartPadding(LayoutDirection.Ltr).roundToPx() * 2
        val chromeWidth = (layout.startPadding + layout.endPadding + 12.dp).roundToPx()
        val titleWidth = widthPx - buttonWidth - chromeWidth
        titleWidth > 0 && !textMeasurer.measure(
            title,
            style = layout.statusTitleStyle,
            maxLines = 2,
            constraints = Constraints(maxWidth = titleWidth)
        ).hasVisualOverflow
    }
    NoSensorHeroContent(
        title = title,
        titleStyle = layout.statusTitleStyle,
        contentColor = contentColor,
        stacked = !titleBesideButtonFits,
        onAddSensorClick = onAddSensorClick,
        modifier = modifier.padding(layout.contentPadding)
    )
}

/** Stale or awaiting data: the state in words, and a pulse to say the app is still listening. */
@Composable
private fun HeroStatusContent(
    statusCopy: DashboardDataStatusText,
    layout: HeroLayout,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.padding(layout.contentPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = statusCopy.title,
            style = layout.statusTitleStyle,
            color = contentColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Start
        )

        Spacer(modifier = Modifier.width(layout.clusterGap))

        DataStatusPulse(
            color = contentColor,
            subdued = statusCopy.isStale
        )
    }
}

/** Two sensors side by side, fitted into the single-reading card height. */
@Composable
private fun HeroPairedContent(
    layout: HeroLayout,
    reading: HeroReading,
    peers: HeroPeers,
    paired: PeerCurrentReading,
    modifier: Modifier = Modifier
) {
    // Portrait spotlight wraps the reading. fillMaxSize takes the bounded
    // home column's full height, so the chart and readings get none.
    val pairedModifier = if (layout.spotlight) {
        modifier.fillMaxWidth()
    } else {
        modifier.fillMaxSize().heightIn(min = layout.contentMinHeight)
    }
    Column(
        modifier = pairedModifier.padding(layout.contentPadding),
        verticalArrangement = if (layout.spotlight) Arrangement.Top else Arrangement.Center
    ) {
        DashboardHeroSensorPair(
            primarySensorId = peers.mainSensorId,
            uncertaintyEnabled = peers.uncertaintyEnabled,
            contentHeight = layout.contentMinHeight - layout.verticalPadding * 2,
            primaryText = reading.primaryText,
            primaryStyle = layout.primaryStyle,
            primarySecondaryText = listOfNotNull(reading.secondaryText, reading.tertiaryText).joinToString(" · ").ifEmpty { null },
            primarySecondaryStyle = layout.secondaryInlineStyle,
            primaryColor = reading.valueColor,
            primaryRangeText = reading.rangeText,
            primaryTrend = reading.trend,
            primaryArrowColor = reading.arrowColor,
            primaryDeltaText = reading.deltaText,
            primaryFreshnessColor = reading.freshnessColor,
            peer = paired,
            peerStyle = layout.secondaryInlineStyle,
            selectedSensorIds = peers.selectedSensorIds,
            contentColor = reading.contentColor,
            onPeerClick = peers.onPeerClick
        )
        HeroOtherPeers(peers, reading.contentColor)
    }
}

/** The reading in the narrow side pane: values on the first line, supporting ones below. */
@Composable
private fun HeroStackedReadingContent(
    layout: HeroLayout,
    reading: HeroReading,
    peers: HeroPeers,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(layout.contentPadding),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
                if (reading.isSingleValue || reading.hasThreeValues) {
                    DashboardHeroPrimaryText(
                        value = reading.primaryText,
                        style = layout.primaryStyle,
                        color = reading.valueColor,
                        deltaText = reading.deltaText.takeIf { layout.deltaBesideValue },
                        deltaColor = reading.contentColor,
                        freshnessColor = reading.freshnessColor,
                    )
                } else {
                    HeroValueCluster(layout, reading, deltaText = null)
                }
                // Only when the estimator actually reports a range, and deliberately
                // quiet: low contrast, label type, no label word. The number above
                // stays the thing you read.
                reading.rangeText?.let { range ->
                    Text(
                        text = range,
                        style = MaterialTheme.typography.labelMedium
                            .copy(fontFeatureSettings = "tnum, lnum"),
                        color = textTertiary(),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            HeroTrendWithDelta(
                trendResult = reading.trend,
                arrowColor = reading.arrowColor,
                deltaText = reading.deltaText.takeUnless { layout.deltaBesideValue },
                contentColor = reading.contentColor,
                iconSize = layout.trendIconSize
            )
        }

        if (reading.hasThreeValues) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = reading.secondaryText ?: "",
                    style = layout.secondaryStackStyle,
                    color = textPrimary(),
                    softWrap = false,
                    maxLines = 1
                )
                Text(
                    text = "·",
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum, lnum"),
                    color = textTertiary(),
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                Text(
                    text = reading.tertiaryText ?: "",
                    style = layout.tertiaryStackStyle,
                    color = textSecondary(),
                    softWrap = false,
                    maxLines = 1
                )
            }
        }

        HeroOtherPeers(peers, reading.contentColor)
    }
}

/**
 * Spotlight home hero: value · unit · arrow on the left; trend words + Δ on the right
 * so the card stays one short row instead of stacking a second line.
 */
@Composable
private fun SpotlightHeroReadingContent(
    layout: HeroLayout,
    reading: HeroReading,
    peers: HeroPeers,
    modifier: Modifier = Modifier,
) {
    val caption = trendCaptionZh(reading.trend.state)
    val delta = reading.deltaText?.takeIf { it.isNotEmpty() }
    val apple = com.zkcarl.zhitang.ui.theme.isAppStyleApple()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(layout.contentPadding)
            .padding(vertical = if (apple) 20.dp else 0.dp),
        verticalArrangement = Arrangement.spacedBy(if (apple) 8.dp else 2.dp),
        horizontalAlignment = if (apple) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        if (apple) {
            Text(
                text = reading.unitLabel,
                style = MaterialTheme.typography.labelMedium,
                color = textTertiary(),
                maxLines = 1,
            )
        }
        Row(
            modifier = if (apple) Modifier else Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(layout.clusterGap),
        ) {
            HeroValueCluster(
                layout = layout,
                reading = reading,
                deltaText = null,
            )
            if (!apple) {
                Text(
                    text = reading.unitLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = textTertiary(),
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }
            com.zkcarl.zhitang.ui.components.TrendIndicator(
                trendResult = reading.trend,
                modifier = Modifier
                    .padding(bottom = 3.dp)
                    .size(layout.trendIconSize),
                color = reading.arrowColor,
            )
            if (!apple) {
                Spacer(modifier = Modifier.weight(1f))
                if (caption.isNotEmpty() || delta != null) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(bottom = 3.dp),
                    ) {
                        if (caption.isNotEmpty()) {
                            Text(
                                text = caption,
                                style = MaterialTheme.typography.trendCaption,
                                color = textTertiary(),
                                maxLines = 1,
                            )
                        }
                        if (delta != null) {
                            Text(
                                text = delta,
                                style = MaterialTheme.typography.trendCaption.copy(fontFeatureSettings = "tnum, lnum"),
                                color = textTertiary(),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        if (apple && (caption.isNotEmpty() || delta != null)) {
            Text(
                text = listOfNotNull(caption.takeIf { it.isNotEmpty() }, delta).joinToString("  "),
                style = MaterialTheme.typography.bodyLarge,
                color = textSecondary(),
                maxLines = 1,
            )
        }
        reading.rangeText?.let { range ->
            Text(
                text = range,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum, lnum"),
                color = textTertiary(),
                maxLines = 1,
                softWrap = false,
            )
        }
        HeroOtherPeers(peers, reading.contentColor)
    }
}

/** The reading beside the sensor panel: the value cluster, then the arrow. */
@Composable
private fun HeroReadingContent(
    layout: HeroLayout,
    reading: HeroReading,
    peers: HeroPeers,
    modifier: Modifier = Modifier
) {
    val clusterAndArrow: @Composable (Modifier) -> Unit = { rowModifier ->
        Row(
            modifier = rowModifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(layout.clusterGap)
        ) {
            HeroValueCluster(
                layout = layout,
                reading = reading,
                deltaText = reading.deltaText.takeIf { layout.deltaBesideValue }
            )

            HeroTrendWithDelta(
                trendResult = reading.trend,
                arrowColor = reading.arrowColor,
                deltaText = reading.deltaText.takeUnless { layout.deltaBesideValue },
                contentColor = reading.contentColor,
                iconSize = layout.trendIconSize
            )
        }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .heightIn(min = layout.contentMinHeight)
            .padding(layout.contentPadding),
        verticalArrangement = Arrangement.Center
    ) {
        clusterAndArrow(Modifier.fillMaxWidth())
        HeroOtherPeers(peers, reading.contentColor)
    }
}

/** Short trend phrasing for the spotlight hero — direction only, not marketing copy. */
internal fun trendCaptionZh(state: com.zkcarl.zhitang.logic.TrendEngine.TrendState): String = when (state) {
    com.zkcarl.zhitang.logic.TrendEngine.TrendState.DoubleUp -> "快速上升"
    com.zkcarl.zhitang.logic.TrendEngine.TrendState.SingleUp -> "上升"
    com.zkcarl.zhitang.logic.TrendEngine.TrendState.FortyFiveUp -> "缓慢上升"
    com.zkcarl.zhitang.logic.TrendEngine.TrendState.Flat -> "稳定"
    com.zkcarl.zhitang.logic.TrendEngine.TrendState.FortyFiveDown -> "缓慢下降"
    com.zkcarl.zhitang.logic.TrendEngine.TrendState.SingleDown -> "下降"
    com.zkcarl.zhitang.logic.TrendEngine.TrendState.DoubleDown -> "快速下降"
    com.zkcarl.zhitang.logic.TrendEngine.TrendState.Unknown -> ""
}

@Composable
private fun HeroValueCluster(
    layout: HeroLayout,
    reading: HeroReading,
    deltaText: String?,
    modifier: Modifier = Modifier
) {
    DashboardHeroValueCluster(
        modifier = modifier,
        primaryText = reading.primaryText,
        secondaryText = reading.secondaryText,
        tertiaryText = reading.tertiaryText,
        primaryStyle = layout.primaryStyle,
        secondaryInlineStyle = layout.secondaryInlineStyle,
        secondaryStackStyle = layout.secondaryStackStyle,
        tertiaryStackStyle = layout.tertiaryStackStyle,
        contentColor = reading.contentColor,
        primaryColor = reading.valueColor,
        deltaText = deltaText,
        freshnessColor = reading.freshnessColor,
    )
}

@Composable
private fun HeroOtherPeers(peers: HeroPeers, contentColor: Color) {
    if (peers.others.isNotEmpty()) {
        DashboardHeroPeerStrip(
            peerReadings = peers.others,
            selectedSensorIds = peers.selectedSensorIds,
            contentColor = contentColor,
            onPeerClick = peers.onPeerClick,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/** What the reading card holds with nothing connected: the state, and the way out of it. */
@Composable
private fun NoSensorHeroContent(
    title: String,
    titleStyle: TextStyle,
    contentColor: Color,
    stacked: Boolean,
    onAddSensorClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val titleText: @Composable (Modifier) -> Unit = { textModifier ->
        Text(
            text = title,
            style = titleStyle,
            color = contentColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = textModifier,
            textAlign = TextAlign.Start
        )
    }
    val addButton: @Composable () -> Unit = {
        Button(onClick = onAddSensorClick, shapes = ButtonDefaults.shapes()) {
            Text(stringResource(R.string.add_sensor), maxLines = 1)
        }
    }
    if (stacked) {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
        ) {
            titleText(Modifier)
            addButton()
        }
    } else {
        Row(
            modifier = modifier,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            titleText(Modifier.weight(1f))
            addButton()
        }
    }
}

@Composable
private fun HeroTrendWithDelta(
    trendResult: com.zkcarl.zhitang.logic.TrendEngine.TrendResult,
    arrowColor: Color,
    deltaText: String?,
    contentColor: Color,
    iconSize: androidx.compose.ui.unit.Dp
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        com.zkcarl.zhitang.ui.components.TrendIndicator(
            trendResult = trendResult,
            modifier = Modifier.size(iconSize),
            color = arrowColor
        )
        if (!deltaText.isNullOrEmpty()) {
            HeroDeltaText(deltaText, contentColor)
        }
    }
}

private data class HeroPairTextMetrics(
    val valueWidth: Int,
    val mainHeight: Int,
    val peerHeight: Int,
    val deltaWidth: Int,
    val rangeHeight: Int
)

private data class HeroSensorPairFrame(
    val sensorId: String,
    val primary: String,
    val secondary: String?,
    val range: String?,
    val trend: com.zkcarl.zhitang.logic.TrendEngine.TrendResult,
    val delta: String?,
    val primaryColor: Color,
    val arrowColor: Color,
    val peer: PeerCurrentReading
)

/** Fit both sensor groups into the single-reading card footprint, including its range. */
@Composable
internal fun DashboardHeroSensorPair(
    primaryText: String,
    primaryStyle: TextStyle,
    primarySecondaryText: String? = null,
    primarySecondaryStyle: TextStyle = primaryStyle,
    primaryColor: Color,
    primaryRangeText: String?,
    primaryTrend: com.zkcarl.zhitang.logic.TrendEngine.TrendResult,
    primaryArrowColor: Color,
    primaryDeltaText: String?,
    peer: PeerCurrentReading,
    peerStyle: TextStyle,
    selectedSensorIds: List<String>,
    contentColor: Color,
    onPeerClick: (String) -> Unit,
    primarySensorId: String = "main",
    contentHeight: Dp = 72.dp,
    uncertaintyEnabled: Boolean = true,
    primaryFreshnessColor: Color? = null,
) {
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    var availableWidthPx by remember { mutableStateOf(0) }
    val showUncertainty by rememberUpdatedState(uncertaintyEnabled)
    val frame = HeroSensorPairFrame(primarySensorId, primaryText, primarySecondaryText, primaryRangeText,
        primaryTrend, primaryDeltaText, primaryColor, primaryArrowColor, peer)
    // A regular, bounded layout supports the portrait header's intrinsic query.
    // Sensor changes animate one immutable frame, including its own uncertainty.
    androidx.compose.animation.AnimatedContent(
        targetState = frame,
        contentKey = { it.sensorId },
        modifier = Modifier.fillMaxWidth().height(contentHeight).onSizeChanged { availableWidthPx = it.width },
        transitionSpec = {
            (fadeIn(tween(220)) + androidx.compose.animation.slideInHorizontally(tween(220)) { it / 8 })
                .togetherWith(fadeOut(tween(140)) + androidx.compose.animation.slideOutHorizontally(tween(220)) { -it / 8 })
                .using(androidx.compose.animation.SizeTransform(clip = true))
        },
        label = "HeroSensorSelection"
    ) { shown ->
        val range = shown.range.takeIf { showUncertainty }
        val rangeStyle = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum, lnum")
        val support = shown.secondary?.let { " · $it" }
        val peerSupport = shown.peer.secondaryStr?.let { " · $it" }
        val peerSupportStyle = peerStyle.scaleForHero(0.72f)
        // Corner and value animations must not repeatedly measure unchanged glyphs.
        val deltaStyle = MaterialTheme.typography.bodySmall
        val measured = remember(shown.primary, support, shown.peer.primaryStr, peerSupport, shown.delta,
            range, primaryStyle, primarySecondaryStyle, peerStyle, rangeStyle, deltaStyle, textMeasurer) {
            fun measure(text: String?, style: TextStyle) = text?.let {
                textMeasurer.measure(it, style = style, maxLines = 1).size
            } ?: androidx.compose.ui.unit.IntSize.Zero
            val main = measure(shown.primary, primaryStyle)
            val extra = measure(support, primarySecondaryStyle)
            val peerValue = measure(shown.peer.primaryStr, peerStyle)
            val peerExtra = measure(peerSupport, peerSupportStyle)
            HeroPairTextMetrics(main.width + extra.width + peerValue.width + peerExtra.width,
                main.height, peerValue.height,
                measure(shown.delta, deltaStyle).width,
                measure(range, rangeStyle).height)
        }
        val chromeWidth = with(density) { (32.dp + 24.dp + 8.dp + 8.dp + 4.dp).toPx() }
        val insets = with(density) { 16.dp.toPx() }
        val rangeHeight = if (range == null) 0f else measured.rangeHeight + with(density) { 4.dp.toPx() }
        // Keep breathing room around the group while preserving a 48dp peer target.
        val verticalInset = if (contentHeight >= 64.dp) 8.dp else 4.dp
        val availableHeight = with(density) { (contentHeight - verticalInset * 2).toPx() }
        val widthScale = if (availableWidthPx > 0) {
            ((availableWidthPx - insets - measured.deltaWidth).coerceAtLeast(0f) /
                (measured.valueWidth + chromeWidth).coerceAtLeast(1f))
        } else 1f
        // Scaled font padding is rounded independently by Text; leave one grid
        // unit of slack so large-font glyphs cannot clip inside the fixed slot.
        val glyphSlack = with(density) { 4.dp.toPx() }
        val heightScale = minOf(
            (availableHeight - rangeHeight - glyphSlack) / measured.mainHeight.coerceAtLeast(1),
            (availableHeight - with(density) { 8.dp.toPx() } - glyphSlack) / measured.peerHeight.coerceAtLeast(1)
        )
        val scale = minOf(widthScale, heightScale, 1f).coerceAtLeast(0.1f)
        val identityColors = remember(selectedSensorIds) { com.zkcarl.zhitang.SensorVisuals.distinctColorArgbMap(selectedSensorIds) }
        val identityColor = Color(identityColors.entries.firstOrNull {
            com.zkcarl.zhitang.SensorIdentity.matches(it.key, shown.peer.sensorId)
        }?.value ?: com.zkcarl.zhitang.SensorVisuals.colorArgb(shown.peer.sensorId))
        val peerColor = lerpColor(contentColor, identityColor, com.zkcarl.zhitang.SensorVisuals.PEER_TEXT_BLEND)
        val peerTrend = com.zkcarl.zhitang.logic.TrendEngine.TrendResult(
            com.zkcarl.zhitang.logic.TrendEngine.TrendState.Unknown,
            shown.peer.rate.takeIf { it.isFinite() } ?: 0f, 0f, 1f)
        Row(Modifier.fillMaxSize().padding(vertical = verticalInset), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DashboardHeroPrimaryText(
                            value = shown.primary,
                            style = primaryStyle.scaleForHero(scale),
                            color = shown.primaryColor,
                            freshnessColor = primaryFreshnessColor,
                        )
                        support?.let {
                            Text(it, style = primarySecondaryStyle.scaleForHero(scale), color = textSecondary(), maxLines = 1, softWrap = false)
                        }
                    }
                    // Optical scaling follows the reading cluster; touch padding stays fixed.
                    Spacer(Modifier.width(8.dp * scale))
                    HeroTrendWithDelta(shown.trend, shown.arrowColor, shown.delta, contentColor, 32.dp * scale)
                }
                range?.let {
                    Text(it, style = rangeStyle, color = textSecondary(),
                        modifier = Modifier.padding(top = 4.dp), maxLines = 1, softWrap = false)
                }
            }
            Spacer(Modifier.width(8.dp * scale))
            Row(
                Modifier.clip(RoundedCornerShape(50)).background(identityColor.copy(alpha = 0.14f))
                    .clickable(role = Role.Button) { onPeerClick(shown.peer.sensorId) }
                    .semantics { contentDescription = shown.peer.sensorId }
                    .heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                androidx.compose.animation.AnimatedContent(targetState = shown.peer.primaryStr,
                    transitionSpec = { (fadeIn(tween(180)) + androidx.compose.animation.slideInVertically { -it / 3 })
                        .togetherWith(fadeOut(tween(120)) + androidx.compose.animation.slideOutVertically { it / 3 }) },
                    label = "HeroPeerValue") { value ->
                    Text(value, style = peerStyle.scaleForHero(scale), color = peerColor, maxLines = 1, softWrap = false)
                }
                peerSupport?.let {
                    Text(it, style = peerSupportStyle.scaleForHero(scale), color = textSecondary(), maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.width(4.dp * scale))
                com.zkcarl.zhitang.ui.components.TrendIndicator(peerTrend, Modifier.size(24.dp * scale), peerColor)
            }
        }
    }
}

/**
 * Compact per-peer value chips inside the hero card. Each chip shows the
 * peer sensor's current value (and secondary lane when present) with its
 * subtle identity tint plus a small trend arrow; tapping promotes the peer
 * to the primary display sensor.
 */
@Composable
private fun DashboardHeroPeerStrip(
    peerReadings: List<PeerCurrentReading>,
    selectedSensorIds: List<String>,
    contentColor: Color,
    onPeerClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    valueStyle: TextStyle? = null,
    stackSecondary: Boolean = false,
    iconSize: androidx.compose.ui.unit.Dp = 12.dp,
    minChipHeight: androidx.compose.ui.unit.Dp = 0.dp
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        val selectedColors = remember(selectedSensorIds, peerReadings) {
            com.zkcarl.zhitang.SensorVisuals.distinctColorArgbMap(
                selectedSensorIds.ifEmpty { peerReadings.map { it.sensorId } }
            )
        }
        peerReadings.forEach { peer ->
            val identityColor = Color(
                selectedColors.entries.firstOrNull { (selected, _) ->
                    com.zkcarl.zhitang.SensorIdentity.matches(selected, peer.sensorId)
                }?.value ?: com.zkcarl.zhitang.SensorVisuals.colorArgb(peer.sensorId)
            )
            val textColor = lerpColor(contentColor, identityColor, com.zkcarl.zhitang.SensorVisuals.PEER_TEXT_BLEND)
            val velocity = if (peer.rate.isFinite()) peer.rate else 0f
            val peerTrend = remember(peer.sensorId, velocity) {
                com.zkcarl.zhitang.logic.TrendEngine.TrendResult(
                    state = com.zkcarl.zhitang.logic.TrendEngine.TrendState.Unknown,
                    velocity = velocity,
                    acceleration = 0f,
                    confidence = 1f
                )
            }
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(identityColor.copy(alpha = 0.14f))
                    .clickable(role = Role.Button) { onPeerClick(peer.sensorId) }
                    .semantics { contentDescription = peer.sensorId }
                    .heightIn(min = minChipHeight)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = peer.primaryStr,
                        style = valueStyle ?: MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum, lnum"),
                        color = textColor,
                        softWrap = false,
                        maxLines = 1
                    )
                    if (stackSecondary) {
                        peer.secondaryStr?.let { secondary ->
                            Text(
                                text = secondary,
                                style = (valueStyle ?: MaterialTheme.typography.titleSmall).scaleForHero(0.72f),
                                color = textSecondary(),
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (!stackSecondary) {
                    peer.secondaryStr?.let { secondary ->
                        Text(
                            text = " · $secondary",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum, lnum"),
                            color = textSecondary(),
                            softWrap = false,
                            maxLines = 1
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
                com.zkcarl.zhitang.ui.components.TrendIndicator(
                    trendResult = peerTrend,
                    color = textColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

private enum class DashboardHeroValueLayoutMode {
    PrimaryOnly,
    InlinePair,
    InlineStack
}

private fun TextStyle.scaleForHero(factor: Float): TextStyle = copy(
    fontSize = if (fontSize != TextUnit.Unspecified) fontSize * factor else fontSize,
    lineHeight = if (lineHeight != TextUnit.Unspecified) lineHeight * factor else lineHeight
)

/** Tight line box so a 64.dp home tile can centre digits, including a calibrated pair. */
private fun TextStyle.centerInHomeTile(): TextStyle = copy(
    lineHeight = fontSize,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)

private fun fitHeroScale(availableWidthPx: Int, requiredWidthPx: Int, minScale: Float = 0.72f): Float {
    if (availableWidthPx <= 0 || requiredWidthPx <= 0 || requiredWidthPx <= availableWidthPx) return 1f
    return (availableWidthPx.toFloat() / requiredWidthPx.toFloat()).coerceIn(minScale, 1f)
}

/**
 * The width the hero's values take on one line at full size: the lone value with the delta
 * beside it, the value and its supporting one, or the value and the stacked pair. The
 * cluster scales to fit against this, and the header counts the card's spare width from it.
 */
private fun heroValueClusterWidthPx(
    textMeasurer: androidx.compose.ui.text.TextMeasurer,
    density: androidx.compose.ui.unit.Density,
    primaryText: String,
    secondaryText: String?,
    tertiaryText: String?,
    primaryStyle: TextStyle,
    secondaryInlineStyle: TextStyle,
    secondaryStackStyle: TextStyle,
    tertiaryStackStyle: TextStyle,
    pairDotGap: Dp,
    pairDotDiameter: Dp,
    stackDotGap: Dp,
    stackDotDiameter: Dp,
    deltaText: String?,
    pairDeltaStyle: TextStyle,
    loneDeltaStyle: TextStyle
): Int = with(density) {
    fun width(text: String, style: TextStyle) = textMeasurer.measure(text, style = style, maxLines = 1).size.width
    val primaryWidth = width(primaryText, primaryStyle)
    // Reserve room for the baseline freshness indicator so mmol/mgdL large type
    // does not clip against the trend cluster.
    val freshnessWidth = (GlucoseFreshnessDotGap + GlucoseFreshnessDotSize).roundToPx()
    val pairText = secondaryText ?: tertiaryText
    val hasDelta = !deltaText.isNullOrEmpty()
    when {
        secondaryText != null && tertiaryText != null ->
            primaryWidth + freshnessWidth + (stackDotGap + stackDotDiameter + stackDotGap).roundToPx() +
                maxOf(width(secondaryText, secondaryStackStyle), width(tertiaryText, tertiaryStackStyle))

        pairText != null -> {
            // The dot gaps are independent of the delta inset; the two lines share
            // width, not spacing.
            val supportWidth = (pairDotDiameter + pairDotGap).roundToPx() + width(pairText, secondaryInlineStyle)
            primaryWidth + freshnessWidth + maxOf(
                supportWidth + pairDotGap.roundToPx(),
                if (hasDelta) width(deltaText.orEmpty(), pairDeltaStyle) + 16.dp.roundToPx() else 0
            )
        }

        hasDelta -> primaryWidth + freshnessWidth + HeroDeltaBesideValueGap.roundToPx() + width(deltaText.orEmpty(), loneDeltaStyle)
        else -> primaryWidth + freshnessWidth
    }
}

@Composable
private fun DashboardHeroValueCluster(
    primaryText: String,
    secondaryText: String?,
    tertiaryText: String?,
    primaryStyle: TextStyle,
    secondaryInlineStyle: TextStyle,
    secondaryStackStyle: TextStyle,
    tertiaryStackStyle: TextStyle,
    contentColor: Color,
    modifier: Modifier = Modifier,
    primaryColor: Color = contentColor,
    deltaText: String? = null,
    freshnessColor: Color? = null,
) {
    val hasSecondary = secondaryText != null
    val hasTertiary = tertiaryText != null
    val hasThreeValues = hasSecondary && hasTertiary
    val pairText = secondaryText ?: tertiaryText
    val inlinePairColor = if (hasSecondary) {
        contentColor.copy(alpha = 0.80f)
    } else {
        contentColor.copy(alpha = 0.60f)
    }
    val pairDotGap = HeroSeparatorDot.gap(secondaryInlineStyle)
    val stackDotGap = HeroSeparatorDot.gap(secondaryStackStyle)
    val pairDotDiameter = HeroSeparatorDot.diameter(secondaryInlineStyle)
    val stackDotDiameter = HeroSeparatorDot.diameter(secondaryStackStyle)
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val pairDeltaStyle = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum, lnum")
    val loneDeltaStyle = MaterialTheme.typography.bodyLarge.copy(fontFeatureSettings = "tnum, lnum")
    var availableWidthPx by remember { mutableStateOf(0) }

    Box(
        modifier = modifier.onSizeChanged { availableWidthPx = it.width },
        contentAlignment = Alignment.CenterStart
    ) {
        val layoutMode = when {
            hasThreeValues -> DashboardHeroValueLayoutMode.InlineStack
            pairText != null -> DashboardHeroValueLayoutMode.InlinePair
            else -> DashboardHeroValueLayoutMode.PrimaryOnly
        }
        // Two and three values shrink together to stay on the line; a lone value never
        // shrinks, its delta moves under the arrow instead.
        val fitScale = if (layoutMode == DashboardHeroValueLayoutMode.PrimaryOnly) {
            1f
        } else {
            fitHeroScale(
                availableWidthPx,
                heroValueClusterWidthPx(
                    textMeasurer = textMeasurer,
                    density = density,
                    primaryText = primaryText,
                    secondaryText = secondaryText,
                    tertiaryText = tertiaryText,
                    primaryStyle = primaryStyle,
                    secondaryInlineStyle = secondaryInlineStyle,
                    secondaryStackStyle = secondaryStackStyle,
                    tertiaryStackStyle = tertiaryStackStyle,
                    pairDotGap = pairDotGap,
                    pairDotDiameter = pairDotDiameter,
                    stackDotGap = stackDotGap,
                    stackDotDiameter = stackDotDiameter,
                    deltaText = deltaText,
                    pairDeltaStyle = pairDeltaStyle,
                    loneDeltaStyle = loneDeltaStyle
                )
            )
        }
        val pairScale = fitScale
        val stackScale = fitScale

        when (layoutMode) {
            DashboardHeroValueLayoutMode.PrimaryOnly -> {
                DashboardHeroPrimaryText(
                    value = primaryText,
                    style = primaryStyle,
                    color = primaryColor,
                    deltaText = deltaText,
                    deltaColor = contentColor,
                    freshnessColor = freshnessColor,
                )
            }

            DashboardHeroValueLayoutMode.InlinePair -> {
                val scaledPrimaryStyle = primaryStyle.scaleForHero(pairScale)
                val scaledPairStyle = secondaryInlineStyle.scaleForHero(pairScale)
                DashboardHeroPairText(
                    primary = primaryText,
                    secondary = pairText.orEmpty(),
                    primaryStyle = scaledPrimaryStyle,
                    secondaryStyle = scaledPairStyle,
                    primaryColor = primaryColor,
                    secondaryColor = inlinePairColor,
                    contentColor = contentColor,
                    deltaText = deltaText,
                    deltaStyle = MaterialTheme.typography.bodySmall.scaleForHero(pairScale),
                    beforeDot = pairDotGap * pairScale,
                    afterDot = pairDotGap * pairScale,
                    beforeDelta = 16.dp * pairScale,
                    freshnessColor = freshnessColor,
                )
            }

            DashboardHeroValueLayoutMode.InlineStack -> {
                val scaledPrimaryStyle = primaryStyle.scaleForHero(stackScale)
                val scaledSecondaryStyle = secondaryStackStyle.scaleForHero(stackScale)
                val scaledTertiaryStyle = tertiaryStackStyle.scaleForHero(stackScale)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DashboardHeroPrimaryText(
                        value = primaryText,
                        style = scaledPrimaryStyle,
                        color = primaryColor,
                        freshnessColor = freshnessColor,
                    )

                    Spacer(modifier = Modifier.width(stackDotGap * stackScale))

                    HeroSeparatorDot.Dot(stackDotDiameter * stackScale, contentColor.copy(alpha = 0.72f))

                    Spacer(modifier = Modifier.width(stackDotGap * stackScale))

                    Column(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = secondaryText.orEmpty(),
                            style = scaledSecondaryStyle,
                            color = textPrimary(),
                            textAlign = TextAlign.Start,
                            softWrap = false,
                            maxLines = 1
                        )
                        Text(
                            text = tertiaryText.orEmpty(),
                            style = scaledTertiaryStyle,
                            color = textSecondary(),
                            textAlign = TextAlign.Start,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CustomCalendarIcon(
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    currentDay: Int = 0
) {
    // 2. Prominent "Day Change" Flip (Triggered by currentDay)
    // 0 -> -25 -> 0 (Big Nod)
    val prominentFlip = remember { androidx.compose.animation.core.Animatable(0f) }
    
    androidx.compose.runtime.LaunchedEffect(currentDay) {
        if (currentDay > 0) { // Don't animate on initial 0
             prominentFlip.animateTo(
                 targetValue = -25f,
                 animationSpec = tween(300, easing = androidx.compose.animation.core.EaseOutBack)
             )
             prominentFlip.animateTo(
                 targetValue = 0f,
                 animationSpec = tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing)
             )
        }
    }

    androidx.compose.foundation.Canvas(modifier = modifier) {
        // Read while drawing: a flip redraws the glyph and recomposes nothing.
        val totalRotation = prominentFlip.value
        val w = size.width
        val h = size.height
        // Refine stroke: 1.5dp might be too thick for 13dp size. Let's try 1.25dp visual weight equivalence.
        // Actually, user said minimalist style. 1.2dp is fine.
        
        // 1. Body
        val cornerRadius = 2.dp.toPx()
        
        drawRoundRect(
            color = color,
            topLeft = androidx.compose.ui.geometry.Offset(0f, h * 0.25f),
            size = androidx.compose.ui.geometry.Size(w, h * 0.75f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius),
            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.2.dp.toPx())
        )
        
        // "Substance in the middle": Draw 2 small horizontal lines (rows)
        // Positioned in the center of the body area.
        val bodyTop = h * 0.25f
        val bodyHeight = h * 0.75f
        val row1Y = bodyTop + (bodyHeight * 0.4f)
        val row2Y = bodyTop + (bodyHeight * 0.7f)
        val margin = w * 0.25f
        val lineWidth = w * 0.5f // Centered line
        
        drawLine(
            color = color.copy(alpha = 0.5f), // Fainter lines
            start = androidx.compose.ui.geometry.Offset(margin, row1Y),
            end = androidx.compose.ui.geometry.Offset(margin + lineWidth, row1Y),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
             color = color.copy(alpha = 0.5f),
             start = androidx.compose.ui.geometry.Offset(margin, row2Y),
             end = androidx.compose.ui.geometry.Offset(margin + lineWidth, row2Y),
             strokeWidth = 1.dp.toPx()
        )

        // 2. Header (Top Binding Bar) with "Page Flip" Rotation
        rotate(degrees = totalRotation, pivot = androidx.compose.ui.geometry.Offset(w / 2, 0f)) {
            // Filled Header
            drawRoundRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(0f, 0f),
                size = androidx.compose.ui.geometry.Size(w, h * 0.25f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cornerRadius, cornerRadius),
                style = androidx.compose.ui.graphics.drawscope.Fill
            )
            
            // Rings (Cutouts)
            val ringX1 = w * 0.25f
            val ringX2 = w * 0.75f
            val ringH = h * 0.3f
            
            drawLine(
                color = androidx.compose.ui.graphics.Color.Transparent,
                start = androidx.compose.ui.geometry.Offset(ringX1, 0f),
                end = androidx.compose.ui.geometry.Offset(ringX1, ringH),
                strokeWidth = 1.dp.toPx(),
                blendMode = androidx.compose.ui.graphics.BlendMode.Clear 
            )
             drawLine(
                color = androidx.compose.ui.graphics.Color.Transparent, 
                start = androidx.compose.ui.geometry.Offset(ringX2, 0f),
                end = androidx.compose.ui.geometry.Offset(ringX2, ringH),
                strokeWidth = 1.dp.toPx(),
                blendMode = androidx.compose.ui.graphics.BlendMode.Clear
            )
        }
    }
}

@Composable
internal fun AnimatedHourglassIcon(
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    cycleDuration: Int = 10000
) {
    val infiniteTransition = rememberInfiniteTransition(label = "HourglassFlip")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 180f,
        animationSpec = infiniteRepeatable(
            animation = androidx.compose.animation.core.keyframes {
                durationMillis = cycleDuration
                0f at 0
                180f at (cycleDuration * 0.4f).toInt() using androidx.compose.animation.core.EaseInOut
                180f at cycleDuration
            }
        ),
        label = "HourglassRotation"
    )

    Icon(
        imageVector = Symbols.HourglassEmptyFilled,
        contentDescription = null,
        tint = color,
        modifier = modifier.modifierRotate(rotation)
    )
}




@Composable
fun RecentReadingsCard(
    recentReadings: List<GlucosePoint>,
    unit: String,
    viewMode: Int,
    footerLabel: String,
    onViewHistory: (() -> Unit)? = null,
    // Rows above the readings, in the same card. With no readings they are the whole list.
    leadingRows: (@Composable () -> Unit)? = null,
    content: @Composable (Int, GlucosePoint) -> Unit // Rendering the row with Index
) {
    if (recentReadings.isNotEmpty() || leadingRows != null) {
        // This is a snapshot of recent history, including readings received
        // while hidden. Keep one stable subtree per reading: entrance wrappers
        // replayed missed rows and were removed on the very next recomposition.
        // Uniform ShapesV3.card + fake glass.
        val shape = RoundedCornerShape(ShapesV3.card)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .v3GlassChrome(shape, sheenOverContent = false),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = shape,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Column {
                leadingRows?.invoke()
                recentReadings.forEachIndexed { index, item ->
                    key(item.sensorSerial, item.timestamp) {
                        content(index, item)
                    }
                }
                if (onViewHistory != null) {
                    // Spacing instead of a full-width divider — paper modules separate by gap.
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onViewHistory() }
                            .padding(horizontal = AppSpace.row, vertical = AppSpace.tile),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Symbols.MoreHorizFilled,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(AppSpace.tile))
                        Text(
                            text = footerLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/**
 * Swipeable row using Material 3 SwipeToDismissBox
 * - Swipe LEFT to DELETE (red background, trash icon)
 * - Swipe RIGHT to DISABLE/ENABLE
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun SwipeableDeleteRow(
    onDelete: () -> Unit,
    onDisable: () -> Unit,
    isDisabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    var deleteArmHapticSent by remember(isDisabled) { mutableStateOf(false) }
    var rowWidthPx by remember(isDisabled) { mutableStateOf(0) }
    // confirmValueChange is asked again while the swiped row settles, so one swipe used to
    // delete (and announce it) several times. A row is deleted once.
    var deleteSent by remember { mutableStateOf(false) }

    // Key on isDisabled so state resets when toggled
    val dismissState = key(isDisabled) {
        androidx.compose.material3.rememberSwipeToDismissBoxState(
            // Require a more deliberate swipe before destructive actions fire.
            positionalThreshold = { it * CalibrationDeleteSwipeThresholdFraction },
            confirmValueChange = { dismissValue ->
                when (dismissValue) {
                    androidx.compose.material3.SwipeToDismissBoxValue.EndToStart -> {
                        if (!deleteSent) {
                            deleteSent = true
                            onDelete()
                        }
                        true
                    }
                    androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd -> {
                        onDisable()
                        false
                    }
                    androidx.compose.material3.SwipeToDismissBoxValue.Settled -> false
                }
            }
        )
    }

    val currentOffset = runCatching { dismissState.requireOffset() }.getOrDefault(0f)
    val deleteArmed =
        rowWidthPx > 0 &&
            dismissState.dismissDirection == androidx.compose.material3.SwipeToDismissBoxValue.EndToStart &&
            -currentOffset >= rowWidthPx * CalibrationDeleteSwipeThresholdFraction

    LaunchedEffect(deleteArmed) {
        if (deleteArmed) {
            if (!deleteArmHapticSent) {
                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                deleteArmHapticSent = true
            }
        } else {
            deleteArmHapticSent = false
        }
    }
    
    androidx.compose.material3.SwipeToDismissBox(
        state = dismissState,
        modifier = modifier.onSizeChanged { rowWidthPx = it.width },
        enableDismissFromStartToEnd = true,
        enableDismissFromEndToStart = true,
        backgroundContent = {
            val direction = dismissState.dismissDirection
            val color = when (direction) {
                androidx.compose.material3.SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.error
                androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd -> if (isDisabled) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary
                else -> androidx.compose.ui.graphics.Color.Transparent
            }
            val alignment = when (direction) {
                androidx.compose.material3.SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                else -> Alignment.Center
            }
            val icon = when (direction) {
                androidx.compose.material3.SwipeToDismissBoxValue.EndToStart -> Symbols.DeleteFilled
                androidx.compose.material3.SwipeToDismissBoxValue.StartToEnd -> if (isDisabled) Symbols.CheckFilled else Symbols.CloseFilled
                else -> Symbols.DeleteFilled
            }
            
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color)
                    .padding(horizontal = 24.dp),
                contentAlignment = alignment
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = androidx.compose.ui.graphics.Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        content = {
            Box(modifier = Modifier.clickable(onClick = onClick)) {
                content()
            }
        }
    )
}

/**
 * Calibrations Card - Displays calibration list on dashboard with enable toggle and Calibrate button.
 * Only shown when calibrations exist. M3 Compliant: tap-to-edit, swipe-to-delete with undo.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CalibrationsCard(
    viewMode: Int,
    isMmol: Boolean,
    sensorId: String,
    showEmptyAction: Boolean = true,
    onAddCalibration: () -> Unit,
    onEditCalibration: (com.zkcarl.zhitang.data.calibration.CalibrationEntity) -> Unit,
    onViewHistory: () -> Unit
) {
    val isRawMode = viewMode == 1 || viewMode == 3
    
    // Collect calibrations and enable state
    val allCalibrations by com.zkcarl.zhitang.data.calibration.CalibrationManager.getCalibrationsFlow()?.collectAsStateWithLifecycle(initialValue = com.zkcarl.zhitang.data.calibration.CalibrationManager.getCachedCalibrations())
        ?: androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.zkcarl.zhitang.data.calibration.CalibrationManager.getCachedCalibrations()) }
    val currentSensor = SensorIdentity.resolveAppSensorId(sensorId) ?: sensorId
    val calibrations = allCalibrations.filter {
        currentSensor.isNotBlank() &&
            it.isRawMode == isRawMode &&
            com.zkcarl.zhitang.data.calibration.CalibrationManager.calibrationMatchesSensor(it.sensorId, currentSensor)
    }
    
    val calibrationRevision by com.zkcarl.zhitang.data.calibration.CalibrationManager.revision.collectAsStateWithLifecycle()
    val isCalibrationEnabled = remember(isRawMode, currentSensor, calibrationRevision) {
        com.zkcarl.zhitang.data.calibration.CalibrationManager.isEnabledForMode(isRawMode, currentSensor)
    }
    
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val dateFormatter = androidx.compose.runtime.remember { java.text.SimpleDateFormat("MMM d, HH:mm", java.util.Locale.getDefault()) }
    val format = if (isMmol) {
        com.zkcarl.zhitang.ui.util.GlucoseFormatter.mmolFormatPattern()
    } else {
        "%.0f"
    }
    
    // Pending delete for undo
    var pendingDelete by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.zkcarl.zhitang.data.calibration.CalibrationEntity?>(null) }
    var showClearConfirmation by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    
    // Local disabled state (until DB field added) - tracks disabled calibration IDs
    // Track items being deleted for animation
    val animatingOutIds = remember { mutableStateListOf<Int>() }
    // Track items being restored for animation
    val animatingInIds = remember { mutableStateListOf<Int>() }
    
    // EMPTY STATE: No card shown at all - just the button floating (Full Width, Tonal)
    if (calibrations.isEmpty()) {
        if (!showEmptyAction || !isCalibrationEnabled) {
            return
        }
        androidx.compose.material3.FilledTonalButton(
            onClick = onAddCalibration,
            enabled = isCalibrationEnabled,
            modifier = Modifier.fillMaxWidth(),
            shapes = com.zkcarl.zhitang.ui.theme.paperButtonShapes(),
            contentPadding = androidx.compose.material3.ButtonDefaults.ContentPadding,
//            elevation = androidx.compose.material3.ButtonDefaults.filledTonalButtonElevation(defaultElevation = 2.dp)
        ) {
            Icon(
                imageVector = Symbols.WaterDropFilled,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.calibrate_action),
                style = MaterialTheme.typography.titleMedium
            )
        }
        return
    }
    
    // POPULATED STATE: Card with button at top, switch, list — same paper plane as the page.
    val shape = RoundedCornerShape(ShapesV3.card)
    Card(
        modifier = Modifier.fillMaxWidth().v3GlassChrome(shape),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = shape,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            DashboardCalibrationActions(
                isCalibrationEnabled = isCalibrationEnabled,
                onClear = { showClearConfirmation = true },
                onAddCalibration = onAddCalibration
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            
            // Compact Enable Switch Row - clickable entire row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { 
                        com.zkcarl.zhitang.data.calibration.CalibrationManager.setEnabledForMode(isRawMode, !isCalibrationEnabled, currentSensor)
                    }
                    .padding(horizontal = AppSpace.gutter, vertical = AppSpace.row),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.enable_calibration),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        stringResource(R.string.adjust_sensor_readings),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                
                androidx.compose.material3.Switch(
                    checked = isCalibrationEnabled,
                    onCheckedChange = { enabled ->
                        com.zkcarl.zhitang.data.calibration.CalibrationManager.setEnabledForMode(isRawMode, enabled, currentSensor)
                    },
                    thumbContent = if (isCalibrationEnabled) {
                        {
                            Icon(
                                imageVector = Symbols.CheckFilled,
                                contentDescription = null,
                                modifier = Modifier.size(androidx.compose.material3.SwitchDefaults.IconSize),
                            )
                        }
                    } else null
                )
            }
            
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            
            // Calibration List (Gmail-style swipe-to-delete)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = if (isCalibrationEnabled) 1f else 0.38f }
                    .animateContentSize() // Animate height changes (e.g. deletion)
            ) {
                // Limit to 8 items for dashboard
                val visibleCalibrations = calibrations.take(8)
                
                visibleCalibrations.forEachIndexed { index: Int, cal: com.zkcarl.zhitang.data.calibration.CalibrationEntity ->
                    key(cal.id) {
                        val visibleState = remember {
                            MutableTransitionState(!animatingInIds.contains(cal.id))
                        }
                        visibleState.targetState = cal.id !in animatingOutIds

                        AnimatedVisibility(
                            visibleState = visibleState,
                            exit = shrinkVertically() + fadeOut(),
                            enter = expandVertically() + fadeIn()
                        ) {
                            val sensorValue = if (isRawMode) cal.sensorValueRaw else cal.sensorValue
                        
                        Column {
                            // Track if this calibration is disabled (Persistent)
                            val isRowDisabled = !cal.isEnabled
                            
                            // Gmail-style swipeable row
                            SwipeableDeleteRow(
                                 onDelete = {
                                     if (cal.id !in animatingOutIds) {
                                         // Trigger animation first
                                         animatingOutIds.add(cal.id)

                                         scope.launch {
                                             delay(300) // Wait for animation
                                             com.zkcarl.zhitang.data.calibration.CalibrationManager.deleteCalibration(cal)
                                             animatingOutIds.removeAll { it == cal.id } // Cleanup

                                             UndoSnackbar.show(Applic.app.getString(R.string.calibration_deleted)) {
                                                 animatingInIds.add(cal.id)
                                                 com.zkcarl.zhitang.data.calibration.CalibrationManager.restoreCalibration(cal)
                                                 delay(300)
                                                 animatingInIds.removeAll { it == cal.id }
                                             }
                                         }
                                     }
                                 },
                                onDisable = {
                                    // Persistent Update: Toggle enabled state in DB
                                    scope.launch {
                                        com.zkcarl.zhitang.data.calibration.CalibrationManager.updateCalibration(cal.copy(isEnabled = !cal.isEnabled))
                                    }
                                },
                                isDisabled = isRowDisabled,
                                onClick = {
                                    if (isCalibrationEnabled) {
                                        onEditCalibration(cal)
                                    }
                                }
                        ) {
                                DashboardCalibrationRowContent(
                                    timestamp = dateFormatter.format(java.util.Date(cal.timestamp)),
                                    values = "${String.format(java.util.Locale.getDefault(), format, sensorValue)} → ${String.format(java.util.Locale.getDefault(), format, cal.userValue)}",
                                    isDisabled = isRowDisabled
                                )
                            }
                            
                            if (index < visibleCalibrations.size - 1) {
                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                                )
                            }
                        }
                    }
                }
                }
                }

                // Footer: If more than 8 items, show "Previous calibrations" button
                if (calibrations.isNotEmpty()) {
                    androidx.compose.material3.FilledTonalButton(
                        onClick = onViewHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        shapes = com.zkcarl.zhitang.ui.theme.paperButtonShapes(),
                        contentPadding = androidx.compose.material3.ButtonDefaults.ContentPadding,
                        colors = androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    ) {
                        Icon(
                            imageVector = Symbols.HistoryFilled,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.previous_calibrations))
                    }
                }
            }
        }
    
    // Clear Options Bottom Sheet
    if (showClearConfirmation) {
        DashboardClearOptionsBottomSheet(
            onDismiss = { showClearConfirmation = false },
            onClearDisabled = {
                scope.launch {
                    val disabled = calibrations.filter { !it.isEnabled }
                    com.zkcarl.zhitang.data.calibration.CalibrationManager.deleteCalibrations(disabled)
                    UndoSnackbar.notice(Applic.app.getString(R.string.disabled_calibrations_cleared, disabled.size))
                }
                showClearConfirmation = false
            },
            onClearAll = {
                scope.launch {
                    val backup = calibrations
                    com.zkcarl.zhitang.data.calibration.CalibrationManager.deleteCalibrations(backup)
                    UndoSnackbar.show(Applic.app.getString(R.string.all_calibrations_cleared)) {
                        com.zkcarl.zhitang.data.calibration.CalibrationManager.restoreAll(backup)
                    }
                }
                showClearConfirmation = false
            },
            disabledCount = calibrations.count { !it.isEnabled },
            totalCount = calibrations.size
        )
    }
}



/**
 * Animated Signal Quality Indicator using xDrip-style noise (Poly Fit Error Variance).
 * Shows actual noise value - calculated via 2nd-degree polynomial regression.
 */
@Composable
fun SignalQualityIndicator(
    noiseLevel: Float, // Error Variance from Poly Fit
    modifier: Modifier = Modifier,
    iconSize: Dp = SensorPanelIconSize,
    iconGap: Dp = SensorPanelIconGap
) {
    // Color thresholds (Standard xDrip 0-200+ scale)
    // <10: Clean (Green), 10-25: Light (Lt Green), 25-60: Medium (Amber), >60: Heavy (Red)
    val color = when {
        noiseLevel < 10f -> StatusPalette.noiseClean
        noiseLevel < 25f -> StatusPalette.noiseLight
        noiseLevel < 60f -> StatusPalette.noiseMedium
        else -> StatusPalette.noiseHeavy
    }
    
    // Pulse for medium noise and up, shake for heavy. Both are created only once their
    // threshold is crossed (a clean signal, the common case, runs no animation at all), and
    // both are read inside graphicsLayer so a frame redraws the glyph instead of recomposing.
    val pulses = noiseLevel >= 25f
    val shakes = noiseLevel >= 60f

    val pulseScale = if (pulses) {
        rememberInfiniteTransition(label = "signalPulse").animateFloat(
            initialValue = 1f,
            targetValue = 1.15f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 600, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulseScale"
        )
    } else {
        null
    }

    // Heavy noise shakes in short bursts — about half a second, then a few seconds of rest —
    // rather than continuously: enough to catch the eye, without a glyph that never stops
    // moving on the screen people look at most.
    val shakeRotation = remember { Animatable(0f) }
    LaunchedEffect(shakes) {
        if (!shakes) {
            shakeRotation.snapTo(0f)
            return@LaunchedEffect
        }
        while (true) {
            repeat(SIGNAL_SHAKE_SWINGS) { swing ->
                shakeRotation.animateTo(
                    targetValue = if (swing % 2 == 0) SIGNAL_SHAKE_DEGREES else -SIGNAL_SHAKE_DEGREES,
                    animationSpec = tween(durationMillis = SIGNAL_SHAKE_SWING_MS, easing = LinearEasing)
                )
            }
            shakeRotation.animateTo(0f, tween(durationMillis = SIGNAL_SHAKE_SWING_MS, easing = LinearEasing))
            delay(SIGNAL_SHAKE_REST_MS)
        }
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Start
    ) {
        // Animated Icon
        Icon(
            imageVector = Symbols.GraphicEqFilled,
            contentDescription = null,
            tint = color,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    val scale = pulseScale?.value ?: 1f
                    scaleX = scale
                    scaleY = scale
                    rotationZ = shakeRotation.value
                }
        )
        
        Spacer(modifier = Modifier.width(iconGap))
        
        // Raw noise value (xDrip-style, 1 decimal)
        Text(
            text = String.format(java.util.Locale.getDefault(), "%.1f", noiseLevel),
            style = MaterialTheme.typography.labelSmall,
            color = textPrimary()
        )
    }
}


/**
 * The sensor panel's top row: [SignalQualityIndicator] at the start, the live reading-age
 * counter at the end.
 *
 * The two don't always fit side by side — a large font scale or a narrow card (small dpi,
 * a wide "308,0" noise value) runs them into each other, and a plain `Row` then clips the
 * counter to "1n". The counter is what the row is there to say, so it is measured first
 * and always placed whole. The indicator is never squeezed either (squeezing would wrap its
 * text); when there is no room it slides *under* the counter, fading out over
 * [SIGNAL_AGE_FADE_WIDTH] before the counter starts. When both fit, nothing is drawn extra.
 */
@Composable
internal fun SignalQualityAndReadingAgeRow(
    noiseLevel: Float,
    readingMillis: Long?,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val gapPx = with(density) { SIGNAL_AGE_GAP.roundToPx() }
    val fadeWidthPx = with(density) { SIGNAL_AGE_FADE_WIDTH.toPx() }
    // How many px of the indicator (measured from the counter's edge, gap included) the
    // counter covers; 0 when both fit. Written in measure, read only in draw, so a change
    // costs a redraw and never a recomposition.
    var overlapPx by remember { mutableIntStateOf(0) }

    // The counter's widest everyday form, so the row asks its card for the same width at
    // "9s", "10s" and "1m" and the card's edge does not follow the clock.
    val counterStyle = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum, lnum")
    val textMeasurer = rememberTextMeasurer()
    val widestSeconds = stringResource(R.string.sensor_reading_age_seconds, 88)
    val widestMinutes = stringResource(R.string.sensor_reading_age_minutes, 88)
    val reservedCounterPx = remember(counterStyle, widestSeconds, widestMinutes, density) {
        maxOf(
            textMeasurer.measure(widestSeconds, style = counterStyle, maxLines = 1).size.width,
            textMeasurer.measure(widestMinutes, style = counterStyle, maxLines = 1).size.width
        ) + with(density) { SIGNAL_AGE_CLOCK_SIZE.roundToPx() + SIGNAL_AGE_CLOCK_GAP.roundToPx() }
    }
    val hasNoise = noiseLevel > 0f
    val hasCounter = readingMillis != null
    val policy = remember(gapPx, reservedCounterPx, hasNoise, hasCounter) {
        object : androidx.compose.ui.layout.MeasurePolicy {
            override fun androidx.compose.ui.layout.MeasureScope.measure(
                measurables: List<androidx.compose.ui.layout.Measurable>,
                constraints: Constraints
            ): androidx.compose.ui.layout.MeasureResult {
                val loose = constraints.copy(minWidth = 0, minHeight = 0)
                val counter = if (hasCounter) measurables.last().measure(loose) else null
                // Unbounded: the indicator keeps its natural width and overflows under the
                // counter rather than wrapping its text.
                val noise = if (hasNoise) measurables.first().measure(loose.copy(maxWidth = Constraints.Infinity)) else null
                val counterWidth = counter?.width ?: 0
                val noiseWidth = noise?.width ?: 0
                val width = if (constraints.hasBoundedWidth) {
                    constraints.maxWidth
                } else {
                    (noiseWidth + gapPx + counterWidth).coerceAtLeast(constraints.minWidth)
                }
                val height = maxOf(noise?.height ?: 0, counter?.height ?: 0, constraints.minHeight)
                val counterX = width - counterWidth
                overlapPx = if (noise != null && counter != null) {
                    (noiseWidth + gapPx - counterX).coerceAtLeast(0)
                } else {
                    0
                }
                return layout(width, height) {
                    noise?.placeRelative(0, (height - noise.height) / 2)
                    counter?.placeRelative(counterX, (height - counter.height) / 2, zIndex = 1f)
                }
            }

            override fun androidx.compose.ui.layout.IntrinsicMeasureScope.maxIntrinsicWidth(
                measurables: List<androidx.compose.ui.layout.IntrinsicMeasurable>,
                height: Int
            ): Int {
                val noiseWidth = if (hasNoise) measurables.first().maxIntrinsicWidth(height) else 0
                val counterWidth = if (hasCounter) {
                    maxOf(measurables.last().maxIntrinsicWidth(height), reservedCounterPx)
                } else {
                    0
                }
                return noiseWidth + counterWidth + if (hasNoise && hasCounter) gapPx else 0
            }
        }
    }

    Layout(
        modifier = modifier,
        measurePolicy = policy,
        content = {
            if (noiseLevel > 0f) {
                SignalQualityIndicator(
                    noiseLevel = noiseLevel,
                    modifier = Modifier
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            val overlap = overlapPx
                            if (overlap > 0) {
                                // Keep the indicator up to the fade, then let it dissolve
                                // under the counter instead of ending in text on text.
                                val (keepX, goneX) = if (layoutDirection == LayoutDirection.Rtl) {
                                    (overlap + fadeWidthPx) to overlap.toFloat()
                                } else {
                                    (size.width - overlap - fadeWidthPx) to (size.width - overlap)
                                }
                                drawRect(
                                    brush = Brush.horizontalGradient(
                                        colors = listOf(Color.Black, Color.Transparent),
                                        startX = keepX,
                                        endX = goneX
                                    ),
                                    blendMode = BlendMode.DstIn
                                )
                            }
                        }
                )
            }
            if (readingMillis != null) {
                com.zkcarl.zhitang.ui.util.SensorReadingAgeLabel(
                    readingMillis = readingMillis,
                    // Match the lifetime calendar's tint.
                    iconTint = contentColor.copy(alpha = 0.6f),
                    textColor = contentColor.copy(alpha = 0.75f),
                    iconSize = SIGNAL_AGE_CLOCK_SIZE,
                    iconGap = SIGNAL_AGE_CLOCK_GAP
                )
            }
        }
    )
}

private val SIGNAL_AGE_CLOCK_SIZE = 12.dp
private val SIGNAL_AGE_CLOCK_GAP = 4.dp

private const val SIGNAL_SHAKE_DEGREES = 8f
private const val SIGNAL_SHAKE_SWING_MS = 80
// Five swings and the return, 80ms each: a half-second burst, then the rest.
private const val SIGNAL_SHAKE_SWINGS = 5
private const val SIGNAL_SHAKE_REST_MS = 4_000L

/** Breathing room the indicator wants before the counter; less than this counts as a collision. */
private val SIGNAL_AGE_GAP = 8.dp
/** How long the indicator's tail takes to dissolve under the counter. */
private val SIGNAL_AGE_FADE_WIDTH = 16.dp

/**
 * Bottom sheet for clear options in Dashboard
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun DashboardClearOptionsBottomSheet(
    onDismiss: () -> Unit,
    onClearDisabled: () -> Unit,
    onClearAll: () -> Unit,
    disabledCount: Int,
    totalCount: Int
) {
    val sheetState = androidx.compose.material3.rememberModalBottomSheetState()
    
    StableModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = { CompactSheetDragHandle() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp) // Extra padding for nav bar
                .padding(bottom = 24.dp)
        ) {
            Text(stringResource(R.string.clear_calibrations_title), style = MaterialTheme.typography.headlineSmallEmphasized,)
            Spacer(modifier = Modifier.height(8.dp))
            Text(stringResource(R.string.choose_what_to_clear), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(24.dp))
            
            if (disabledCount > 0) {
                androidx.compose.material3.Surface(onClick = onClearDisabled, shape = RoundedCornerShape(ShapesV3.control), color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Symbols.CloseFilled, null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(stringResource(R.string.clear_disabled_only), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.disabled_count, disabledCount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            
            androidx.compose.material3.Surface(onClick = onClearAll, shape = RoundedCornerShape(ShapesV3.control), color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f), modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Symbols.DeleteFilled, null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.clear), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                        Text(stringResource(R.string.calibrations_count, totalCount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(16.dp))
            androidx.compose.material3.TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth(), shapes = androidx.compose.material3.ButtonDefaults.shapes(), contentPadding = androidx.compose.material3.ButtonDefaults.TextButtonContentPadding) { Text(stringResource(R.string.cancel)) }
        }
    }
}

/**
 * The quiet-window chip in the dashboard header: the end time on a tertiary
 * pill, drawn only while a window runs. One tap opens the quiet-window screen.
 */
@Composable
internal fun QuietWindowHeaderChip(
    untilMs: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(ShapesV3.control))
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .clickable(onClick = onClick)
            .padding(horizontal = AppSpace.tile, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Symbols.DoNotDisturbOnFilled,
            contentDescription = stringResource(R.string.quiet_window_title),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = stringResource(
                R.string.quiet_window_chip,
                android.text.format.DateFormat.getTimeFormat(context).format(java.util.Date(untilMs))
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
