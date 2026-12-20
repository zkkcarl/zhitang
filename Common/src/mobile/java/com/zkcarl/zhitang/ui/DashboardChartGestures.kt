package com.zkcarl.zhitang.ui

import androidx.compose.runtime.Stable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

@Stable
internal class InteractiveGlucoseChartGestureEnv {
    var onDismissJournalAction: (() -> Unit)? = null
    var onTimelineTap: ((ChartTimelineTapSuggestion) -> Unit)? = null
    var journalActionAnchor: ChartActionAnchor? = null
    var activeJournalMarkerPointers: MutableSet<PointerId> = mutableSetOf()
    var coroutineScope: CoroutineScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main)
    var inertiaAnim: Animatable<Float, androidx.compose.animation.core.AnimationVector1D> = Animatable(0f)
    var velocityTracker: VelocityTracker = VelocityTracker()

    var readCenterTime: () -> Long = { 0L }
    var writeCenterTime: (Long) -> Unit = {}
    var centerTime: Long
        get() = readCenterTime()
        set(value) = writeCenterTime(value)

    var readPreviewCenterTime: () -> Long = { 0L }
    var writePreviewCenterTime: (Long) -> Unit = {}
    var previewCenterTime: Long
        get() = readPreviewCenterTime()
        set(value) = writePreviewCenterTime(value)

    var readVisibleDuration: () -> Long = { 0L }
    var writeVisibleDuration: (Long) -> Unit = {}
    var visibleDuration: Long
        get() = readVisibleDuration()
        set(value) = writeVisibleDuration(value)

    var readPreZoomDuration: () -> Long = { 0L }
    var writePreZoomDuration: (Long) -> Unit = {}
    var preZoomDuration: Long
        get() = readPreZoomDuration()
        set(value) = writePreZoomDuration(value)

    var readIsUserInteracting: () -> Boolean = { false }
    var writeIsUserInteracting: (Boolean) -> Unit = {}
    var isUserInteracting: Boolean
        get() = readIsUserInteracting()
        set(value) = writeIsUserInteracting(value)

    var readIsYAxisAdjusting: () -> Boolean = { false }
    var writeIsYAxisAdjusting: (Boolean) -> Unit = {}
    var isYAxisAdjusting: Boolean
        get() = readIsYAxisAdjusting()
        set(value) = writeIsYAxisAdjusting(value)

    var readIsScrubbing: () -> Boolean = { false }
    var writeIsScrubbing: (Boolean) -> Unit = {}
    var isScrubbing: Boolean
        get() = readIsScrubbing()
        set(value) = writeIsScrubbing(value)

    var readIsAdjustingScrubLabel: () -> Boolean = { false }
    val isAdjustingScrubLabel: Boolean get() = readIsAdjustingScrubLabel()

    var writeLastInteractionTimestamp: (Long) -> Unit = {}

    var readSuppressDoubleTapUntil: () -> Long = { 0L }
    val suppressDoubleTapUntil: Long get() = readSuppressDoubleTapUntil()

    var readPreviewRevealProgress: () -> Float = { 0f }
    val previewRevealProgress: Float get() = readPreviewRevealProgress()

    var readCurrentMaxAllowedTime: () -> Long = { Long.MAX_VALUE }
    val currentMaxAllowedTime: Long get() = readCurrentMaxAllowedTime()

    var readCurrentHasPredictionOverlay: () -> Boolean = { false }
    val currentHasPredictionOverlay: Boolean get() = readCurrentHasPredictionOverlay()

    var readCurrentSafeExpandedProgress: () -> Float = { 0f }
    val currentSafeExpandedProgress: Float get() = readCurrentSafeExpandedProgress()

    var readCurrentViewMode: () -> Int = { 0 }
    val currentViewMode: Int get() = readCurrentViewMode()

    var readCurrentChartModel: () -> com.zkcarl.zhitang.chart.HistoryChartModel = { com.zkcarl.zhitang.chart.HistoryChartModel.EMPTY }
    val currentChartModel get() = readCurrentChartModel()

    var readCurrentRenderedYMin: () -> Float = { 0f }
    val currentRenderedYMin: Float get() = readCurrentRenderedYMin()

    var readCurrentRenderedYMax: () -> Float = { 0f }
    val currentRenderedYMax: Float get() = readCurrentRenderedYMax()

    var readCurrentSafeData: () -> List<GlucosePoint> = { emptyList() }
    val currentSafeData: List<GlucosePoint> get() = readCurrentSafeData()

    var readGestureSurfaceOnScreen: () -> Offset = { Offset.Zero }
    val gestureSurfaceOnScreen: Offset get() = readGestureSurfaceOnScreen()

    var readSelectedPoint: () -> GlucosePoint? = { null }
    var writeSelectedPoint: (GlucosePoint?) -> Unit = {}
    var selectedPoint: GlucosePoint?
        get() = readSelectedPoint()
        set(value) = writeSelectedPoint(value)

    var writeExpandedJournalChipId: (Long?) -> Unit = {}
    var expandedJournalChipId: Long?
        get() = null
        set(value) = writeExpandedJournalChipId(value)

    var readBaselineYMin: () -> Float = { 0f }
    var writeBaselineYMin: (Float) -> Unit = {}
    var baselineYMin: Float
        get() = readBaselineYMin()
        set(value) = writeBaselineYMin(value)

    var readBaselineYMax: () -> Float = { 0f }
    var writeBaselineYMax: (Float) -> Unit = {}
    var baselineYMax: Float
        get() = readBaselineYMax()
        set(value) = writeBaselineYMax(value)

    var readPendingTimelineTapJob: () -> Job? = { null }
    var writePendingTimelineTapJob: (Job?) -> Unit = {}
    var pendingTimelineTapJob: Job?
        get() = readPendingTimelineTapJob()
        set(value) = writePendingTimelineTapJob(value)

    var cancelAutoScroll: () -> Unit = {}
    var markProgrammaticViewportChange: () -> Unit = {}
    var performSubtleTick: (Boolean) -> Unit = {}
    var cancelPendingTimelineTap: () -> Unit = {}
    var getPointAt: (Double) -> GlucosePoint? = { null }
    var performScrubHaptic: (GlucosePoint?) -> Unit = {}
    var panViewportByPixels: (Float, Float) -> Unit = { _, _ -> }

    var chartUnderlayBottomPx: Float = 0f
    var previewWindowReservedPx: Float = 0f
    var chartPlotBottomGapPx: Float = 0f
    var minDuration: Long = 0L
    var maxDuration: Long = Long.MAX_VALUE
    var minYAxisSpan: Float = 0f
}

internal suspend fun androidx.compose.ui.input.pointer.PointerInputScope.interactiveGlucoseChartGestures(
    env: InteractiveGlucoseChartGestureEnv,
) {    // Manual Gesture Handler for:
    // 1. Pan / Inertia
    // 2. Pinch Zoom
    // 3. One-Finger Zoom (Double-Tap + Drag)
    // 4. Tap to Select
    
    var lastGestureWasTap = false
    var lastTapTime = 0L
    var lastTapPos = Offset.Zero
    
    awaitEachGesture {
        var dismissedJournalActionForGesture = false
        fun dismissJournalActionIfNeeded() {
            if (!dismissedJournalActionForGesture) {
                env.onDismissJournalAction?.invoke()
                dismissedJournalActionForGesture = true
            }
        }
        env.isUserInteracting = true
        env.isYAxisAdjusting = false
        try {
            // FIX: Use requireUnconsumed = true (default) to respect z-order.
            // This prevents the chart from hijacking touches meant for the floating buttons.
            val down = awaitFirstDown()
            val startedOnJournalMarker = down.id in env.activeJournalMarkerPointers
            if (!startedOnJournalMarker) env.expandedJournalChipId = null
            val gestureStartTime = System.currentTimeMillis()
            env.writeLastInteractionTimestamp(gestureStartTime)
            env.cancelAutoScroll()
            val previewIsVisible = env.previewRevealProgress > 0.02f
            val previewHorizontalPaddingPx = PreviewWindowOuterPadding.toPx()
            val previewVerticalPaddingPx = PreviewWindowOuterPadding.toPx()
            val previewHeightPx = PreviewWindowHeight.toPx()
            val previewTop =
                size.height.toFloat() - previewVerticalPaddingPx - previewHeightPx
            val previewBottom = size.height.toFloat() - previewVerticalPaddingPx
            val previewLeft = previewHorizontalPaddingPx
            val previewRight =
                size.width.toFloat() - previewHorizontalPaddingPx
            val isPreviewTouch = previewIsVisible &&
                down.position.x in previewLeft..previewRight &&
                down.position.y in previewTop..previewBottom
            if (isPreviewTouch) {
                dismissJournalActionIfNeeded()
                val previewSafeWidth =
                    (previewRight - previewLeft).coerceAtLeast(1f)
                val previewDuration = PREVIEW_WINDOW_DURATION_MS
                val previewHalfDuration = previewDuration / 2
                val gestureStartCenter = env.centerTime
                val gestureStartPreviewCenter = env.previewCenterTime
                val gesturePreviewStart = gestureStartPreviewCenter - previewHalfDuration
                val downLocalX =
                    (down.position.x - previewLeft).coerceIn(0f, previewSafeWidth)
    
                fun adjustedPreviewCenter(
                    targetCenter: Long,
                    basePreviewCenter: Long
                ): Long {
                    if (env.visibleDuration >= previewDuration) {
                        return targetCenter
                    }
    
                    val basePreviewStart = basePreviewCenter - previewHalfDuration
                    val basePreviewEnd = basePreviewCenter + previewHalfDuration
                    val targetStart = targetCenter - env.visibleDuration / 2
                    val targetEnd = targetCenter + env.visibleDuration / 2
                    return when {
                        targetStart < basePreviewStart -> targetStart + previewHalfDuration
                        targetEnd > basePreviewEnd -> targetEnd - previewHalfDuration
                        else -> basePreviewCenter
                    }
                }
    
                fun updatePreviewViewport(localX: Float) {
                    val fraction = (localX / previewSafeWidth).coerceIn(0f, 1f)
                    val targetCenter =
                        (gesturePreviewStart + (previewDuration * fraction)).toLong()
                    val maxAllowed = env.currentMaxAllowedTime
                    env.centerTime = targetCenter.coerceAtMost(maxAllowed)
                    env.previewCenterTime = adjustedPreviewCenter(
                        env.centerTime,
                        gestureStartPreviewCenter
                    ).coerceAtMost(maxAllowed)
                }
    
                val windowStartTime = gestureStartCenter - env.visibleDuration / 2
                val windowEndTime = gestureStartCenter + env.visibleDuration / 2
                val windowLeft =
                    (((windowStartTime - gesturePreviewStart).toFloat() / previewDuration.toFloat()) * previewSafeWidth)
                        .coerceIn(0f, previewSafeWidth)
                val windowRight =
                    (((windowEndTime - gesturePreviewStart).toFloat() / previewDuration.toFloat()) * previewSafeWidth)
                        .coerceIn(0f, previewSafeWidth)
                val minimumWindowWidthPx = 12.dp.toPx()
                val effectiveWindowRight = maxOf(windowRight, windowLeft + minimumWindowWidthPx)
                val draggingWindow = downLocalX in windowLeft..effectiveWindowRight
    
                down.consume()
                env.markProgrammaticViewportChange()
                env.performSubtleTick(true)
    
                if (!draggingWindow) {
                    updatePreviewViewport(downLocalX)
                }
    
                while (true) {
                    val previewEvent = awaitPointerEvent()
                    val previewChange = previewEvent.changes.firstOrNull() ?: break
                    if (!previewChange.pressed) break
                    val localX =
                        (previewChange.position.x - previewLeft).coerceIn(
                            0f,
                            previewSafeWidth
                        )
                    if (draggingWindow) {
                        val totalDeltaX = localX - downLocalX
                        val totalDeltaMs =
                            ((totalDeltaX / previewSafeWidth) * previewDuration.toFloat()).toLong()
                        val maxAllowed = env.currentMaxAllowedTime
                        env.centerTime =
                            (gestureStartCenter + totalDeltaMs).coerceAtMost(
                                maxAllowed
                            )
                        env.previewCenterTime = adjustedPreviewCenter(
                            env.centerTime,
                            gestureStartPreviewCenter
                        ).coerceAtMost(maxAllowed)
                    } else {
                        updatePreviewViewport(localX)
                    }
                    previewEvent.changes.forEach { it.consume() }
                }
                return@awaitEachGesture
            }
            if (env.isAdjustingScrubLabel) {
                down.consume()
                while (true) {
                    val holdEvent = awaitPointerEvent()
                    holdEvent.changes.forEach { it.consume() }
                    if (holdEvent.changes.any { it.changedToUp() }) break
                }
                return@awaitEachGesture
            }
    
            // STRICT DOUBLE TAP DETECTION
            // Only trigger if:
            // 1. Previous gesture was a tap (not a scroll)
            // 2. Short duration since then (<300ms)
            // 3. Close spatial proximity (<100px)
            val isDoubleTapStart = !startedOnJournalMarker &&
                    gestureStartTime >= env.suppressDoubleTapUntil &&
                    lastGestureWasTap &&
                    (gestureStartTime - lastTapTime < 300) &&
                    (down.position - lastTapPos).getDistance() < 100.dp.toPx()
    
            if (isDoubleTapStart) {
                env.cancelPendingTimelineTap()
            }
    
            var isOneFingerZoom = isDoubleTapStart
    
            // Kill inertia
            env.coroutineScope.launch { env.inertiaAnim.snapTo(0f) }
            env.velocityTracker.resetTracking()
    
            // --- HIT TEST (Hit Logic reused) ---
            val width = size.width.toFloat()
            val rightPaddingPx = if (env.currentHasPredictionOverlay) 0f else (ChartExpandedRightPadding.toPx() * env.currentSafeExpandedProgress)
            val usefulWidth = (width - rightPaddingPx).coerceAtLeast(1f)
            val contentHeight =
                (size.height.toFloat() - env.chartUnderlayBottomPx - env.previewWindowReservedPx).coerceAtLeast(1f)
            val chartHeight =
                (contentHeight - ChartBottomAxisHeight.toPx() - env.chartPlotBottomGapPx).coerceAtLeast(
                    1f
                )
            val downDuration = env.visibleDuration
            val downCenterTime = env.centerTime
            val viewportStart = downCenterTime - downDuration / 2
            val downX = down.position.x.coerceIn(0f, usefulWidth)
            val timeAtTouch =
                viewportStart + ((downX / usefulWidth).toDouble() * downDuration)
            val pointAtTouch = env.getPointAt(timeAtTouch)
            var touchThreshold = 32.dp.toPx()
            fun buildTimelineTapSuggestion(position: Offset, forceMenu: Boolean): ChartTimelineTapSuggestion? {
                if (position.y > chartHeight) return null
                val clampedX = position.x.coerceIn(0f, usefulWidth)
                val tapTime = viewportStart + ((clampedX / usefulWidth).toDouble() * downDuration)
                val normalizedY = 1f - (position.y / chartHeight).coerceIn(0f, 1f)
                val suggestedValue = if (env.currentRenderedYMax - env.currentRenderedYMin < 0.001f) {
                    env.currentRenderedYMin
                } else {
                    (normalizedY * (env.currentRenderedYMax - env.currentRenderedYMin)) + env.currentRenderedYMin
                }
                return ChartTimelineTapSuggestion(
                    timestamp = tapTime.toLong(),
                    suggestedDisplayGlucose = suggestedValue,
                    normalizedYFraction = normalizedY.coerceIn(0f, 1f),
                    forceMenu = forceMenu
                )
            }
    
            var latestTouchPosition = down.position
            var longPressTriggered = false
            var change = down
            var totalDragDistance = 0f
            var accumulatedPanX = 0f
            var accumulatedPanY = 0f
            var lockedPanAxis = 0 // 0 undecided, 1 horizontal, 2 vertical
            var yGestureStartMin = 0f
            var yGestureStartMax = 0f
            var yGestureAdjustsMax = false
            var lastPointerCount = 1
            val timelineTapHandler = env.onTimelineTap
            val longPressJob = if (
                timelineTapHandler != null && !isDoubleTapStart && !startedOnJournalMarker
            ) {
                env.coroutineScope.launch {
                    kotlinx.coroutines.delay(viewConfiguration.longPressTimeoutMillis.toLong())
                    if (!longPressTriggered && totalDragDistance < viewConfiguration.touchSlop) {
                        buildTimelineTapSuggestion(latestTouchPosition, forceMenu = true)?.let { suggestion ->
                            dismissJournalActionIfNeeded()
                            env.cancelPendingTimelineTap()
                            env.selectedPoint = null
                            timelineTapHandler.invoke(suggestion)
                            longPressTriggered = true
                            env.journalActionAnchor?.heldFinger =
                                HeldFinger(env.gestureSurfaceOnScreen + latestTouchPosition, lifted = false)
                        }
                    }
                }
            } else {
                null
            }
    
            // Only allow scrubbing if purely single tap start (not double tap sequence)
            env.isScrubbing = if (
                !startedOnJournalMarker && pointAtTouch != null && !isOneFingerZoom
            ) {
                val timeDiff = timeAtTouch - pointAtTouch.timestamp
                if (timeDiff > 15 * 60 * 1000) false else {
                    // When calibration is on and is primary, use calibrated value for touch target
                    val isRawMode = env.currentViewMode == 1 || env.currentViewMode == 3
                    // The touch target is the main line, which is the model's.
                    val v = env.currentChartModel.primary?.valueAt(pointAtTouch.timestamp)
                        ?: if (isRawMode) pointAtTouch.rawValue else pointAtTouch.value
                    val liveYMin = env.currentRenderedYMin
                    val liveYMax = env.currentRenderedYMax
                    val dataY =
                        chartHeight - ((v - liveYMin) / (liveYMax - liveYMin)) * chartHeight
                    abs(down.position.y - dataY) < touchThreshold
                }
            } else {
                false
            }
    
            if (env.isScrubbing) {
                dismissJournalActionIfNeeded()
                env.selectedPoint = pointAtTouch
                env.performScrubHaptic(pointAtTouch)
            }
    
            while (true) {
                val event = awaitPointerEvent()
                val pointerCount = event.changes.count { it.pressed }
                val newChange = event.changes.firstOrNull { it.pressed }
                    ?: event.changes.firstOrNull() ?: break
                latestTouchPosition = newChange.position
                if (longPressTriggered) {
                    env.journalActionAnchor?.heldFinger = HeldFinger(
                        env.gestureSurfaceOnScreen + newChange.position,
                        lifted = pointerCount == 0 || newChange.changedToUp()
                    )
                }
                if (pointerCount == 0 || newChange.changedToUp()) break
                if (pointerCount != lastPointerCount) {
                    longPressJob?.cancel()
                    lockedPanAxis = 0
                    accumulatedPanX = 0f
                    accumulatedPanY = 0f
                    env.isYAxisAdjusting = false
                    totalDragDistance = maxOf(totalDragDistance, viewConfiguration.touchSlop)
                    change = newChange
                    lastPointerCount = pointerCount
                    env.velocityTracker.resetTracking()
                    continue
                }
                if (env.isAdjustingScrubLabel) {
                    longPressJob?.cancel()
                    event.changes.forEach { it.consume() }
                    change = newChange
                    continue
                }
                if (longPressTriggered) {
                    event.changes.forEach { it.consume() }
                    change = newChange
                    continue
                }
    
                env.velocityTracker.addPointerInputChange(newChange)
                if (pointerCount > 1) {
                    longPressJob?.cancel()
                    isOneFingerZoom = false
                }
    
                if (isOneFingerZoom && pointerCount == 1) {
                    longPressJob?.cancel()
                    // ONE FINGER ZOOM MODE (Double-Tap-Drag)
                    val panY = newChange.position.y - change.position.y
    
                    // Only apply zoom if there's meaningful vertical movement
                    if (abs(panY) > 2f) {
                        dismissJournalActionIfNeeded()
                        // EXPONENTIAL ZOOM (Smoother feel)
                        // panY > 0 (Down) -> Zoom IN (Duration shrinks)
                        // Form: newDur = oldDur * exp(-panY * sensitivity)
                        val zoomSensitivity =
                            3f / contentHeight // Adjust constant for speed
                        val zoomFactor = kotlin.math.exp(-panY * zoomSensitivity)
    
                        val newDuration = (env.visibleDuration * zoomFactor).toLong()
                        env.visibleDuration =
                            newDuration.coerceIn(env.minDuration, env.maxDuration)
                        totalDragDistance += abs(panY) // Mark as dragged, not tap
                    }
                    newChange.consume()
    
                } else if (pointerCount > 1) {
                    longPressJob?.cancel()
                    dismissJournalActionIfNeeded()
                    // 2-FINGER ZOOM
                    totalDragDistance += viewConfiguration.touchSlop
                    val zoomChange = event.calculateZoom()
                    if (zoomChange != 1f) {
                        val effectiveZoom = 1f + (zoomChange - 1f) * 2.0f
                        val newDuration = (env.visibleDuration / effectiveZoom).toLong()
                        env.visibleDuration =
                            newDuration.coerceIn(env.minDuration, env.maxDuration)
                    }
                    event.changes.forEach { it.consume() }
                } else {
                    // 1-FINGER PAN / SCRUB
                    if (env.isScrubbing) {
                        val scrubDx = newChange.position.x - change.position.x
                        val scrubDy = newChange.position.y - change.position.y
                        totalDragDistance += kotlin.math.sqrt(scrubDx * scrubDx + scrubDy * scrubDy)
                        if (totalDragDistance > viewConfiguration.touchSlop) {
                            longPressJob?.cancel()
                        }
                        val clampedX =
                            newChange.position.x.coerceIn(0f, usefulWidth)
                        val currentFrac = (clampedX / usefulWidth).toDouble()
                        val currentViewportStart = env.centerTime - env.visibleDuration / 2
                        val currentTime =
                            currentViewportStart + (currentFrac * env.visibleDuration)
                        val updatedPoint = env.getPointAt(currentTime)
                        env.selectedPoint = updatedPoint
                        env.performScrubHaptic(updatedPoint)
                    } else {
                        val panX = newChange.position.x - change.position.x
                        val panY = newChange.position.y - change.position.y
                        val dragDist = kotlin.math.sqrt(panX * panX + panY * panY)
                        totalDragDistance += dragDist
                        accumulatedPanX += panX
                        accumulatedPanY += panY
    
                        val displacement = kotlin.math.sqrt(
                            accumulatedPanX * accumulatedPanX + accumulatedPanY * accumulatedPanY
                        )
                        if (displacement > viewConfiguration.touchSlop) {
                            longPressJob?.cancel()
                            dismissJournalActionIfNeeded()
                            if (lockedPanAxis == 0) {
                                lockedPanAxis = if (abs(accumulatedPanX) > abs(accumulatedPanY)) 1 else 2
                                if (lockedPanAxis == 2) {
                                    yGestureStartMin = env.currentRenderedYMin
                                    yGestureStartMax = env.currentRenderedYMax
                                    yGestureAdjustsMax = newChange.position.y < contentHeight / 2f
                                    env.baselineYMin = yGestureStartMin
                                    env.baselineYMax = yGestureStartMax
                                    env.isYAxisAdjusting = true
                                }
                            }
                        }
    
                        if (lockedPanAxis == 1) {
                            // Horizontal pan
                            env.panViewportByPixels(panX, usefulWidth)
                        } else if (lockedPanAxis == 2 && abs(accumulatedPanY) > 30f) {
                            // Vertical scale
                            val manualRange = manuallyAdjustedChartYRange(
                                startMin = yGestureStartMin,
                                startMax = yGestureStartMax,
                                totalDragY = accumulatedPanY,
                                chartHeight = contentHeight,
                                adjustsMax = yGestureAdjustsMax,
                                minimumSpan = env.minYAxisSpan
                            )
                            env.baselineYMin = manualRange.min
                            env.baselineYMax = manualRange.max
                        }
                    }
                    newChange.consume()
                }
                change = newChange
                lastPointerCount = pointerCount
            }
    
            // ON UP
            val wasTap = !startedOnJournalMarker &&
                totalDragDistance < viewConfiguration.touchSlop
            longPressJob?.cancel()
            lastGestureWasTap = wasTap && !isOneFingerZoom && !env.isScrubbing && !longPressTriggered
    
            if (wasTap) {
                lastTapTime = System.currentTimeMillis()
                lastTapPos = change.position
            }
    
            if (!env.isScrubbing) {
                if (wasTap && !longPressTriggered) {
                    // TAP DETECTED
                    if (isOneFingerZoom) {
                        env.cancelPendingTimelineTap()
                        // DOUBLE TAP TOGGLE ZOOM
                        if (env.preZoomDuration > 0) {
                            env.visibleDuration = env.preZoomDuration
                            env.preZoomDuration = 0L
                        } else {
                            env.preZoomDuration = env.visibleDuration
                            env.visibleDuration = (env.visibleDuration / 2f).toLong()
                                .coerceIn(env.minDuration, env.maxDuration)
                        }
                    } else {
                        // SINGLE TAP (Selection)
                        val isFutureTap = pointAtTouch != null &&
                                pointAtTouch.timestamp == env.currentSafeData.lastOrNull()?.timestamp &&
                                timeAtTouch > pointAtTouch.timestamp
    
                        val timelineTap = env.onTimelineTap
                        if (isFutureTap && timelineTap != null) {
                            buildTimelineTapSuggestion(down.position, forceMenu = false)?.let { suggestion ->
                                env.cancelPendingTimelineTap()
                                env.selectedPoint = null
                                env.pendingTimelineTapJob = env.coroutineScope.launch {
                                    kotlinx.coroutines.delay(280L)
                                    timelineTap.invoke(
                                        suggestion.copy(
                                            timestamp = suggestion.timestamp.coerceAtMost(
                                                System.currentTimeMillis()
                                            )
                                        )
                                    )
                                }
                            }
                        } else if (isFutureTap) {
                            dismissJournalActionIfNeeded()
                            env.selectedPoint = pointAtTouch
                        } else {
                            if (env.selectedPoint != null) {
                                env.cancelPendingTimelineTap()
                                env.selectedPoint = null
                            } else {
                                buildTimelineTapSuggestion(down.position, forceMenu = false)?.let { suggestion ->
                                    env.cancelPendingTimelineTap()
                                    env.pendingTimelineTapJob = env.coroutineScope.launch {
                                        kotlinx.coroutines.delay(280L)
                                        env.onTimelineTap?.invoke(suggestion)
                                    }
                                }
                            }
                        }
                    }
                } else if (!isOneFingerZoom && lockedPanAxis != 2) {
                    // FLING - simple defaults
                    val velocity = env.velocityTracker.calculateVelocity()
                    val vx = velocity.x
                    if (abs(vx) > 1000f) { // High threshold - ignore small movements
                        // Velocity-dependent boost: fast swipes get more acceleration
                        val boost =
                            if (abs(vx) > 3000f) 2f else if (abs(vx) > 2000f) 1.5f else 1f
                        env.coroutineScope.launch {
                            var lastVal = 0f
                            env.inertiaAnim.snapTo(0f)
                            env.inertiaAnim.animateDecay(
                                initialVelocity = -vx * boost,
                                animationSpec = exponentialDecay(frictionMultiplier = 2.0f) // Higher friction = stops faster
                            ) {
                                val delta = this.value - lastVal
                                val rightPaddingPx =
                                    if (env.currentHasPredictionOverlay) 0f else (ChartExpandedRightPadding.toPx() * env.currentSafeExpandedProgress)
                                val usefulWidth =
                                    (size.width.toFloat() - rightPaddingPx).coerceAtLeast(
                                        1f
                                    )
                                val tPerPix =
                                    env.visibleDuration.toFloat() / usefulWidth
                                env.centerTime =
                                    (env.centerTime + (delta * tPerPix).toLong()).coerceAtMost(
                                        env.currentMaxAllowedTime
                                    )
                                lastVal = this.value
                            }
                        }
                    }
                }
            }
        } finally {
            // A lift is kept for the menu to pick on); anything else is a cancel.
            val journalAnchor = env.journalActionAnchor
            if (journalAnchor?.heldFinger?.lifted == false) {
                journalAnchor.heldFinger = null
            }
            env.isYAxisAdjusting = false
            env.isUserInteracting = false
            env.writeLastInteractionTimestamp(System.currentTimeMillis())
        }
    }
}

internal fun Modifier.interactiveGlucoseChartPointerInput(
    previewWindowReservedIntPx: Int,
    env: InteractiveGlucoseChartGestureEnv,
): Modifier = pointerInput(previewWindowReservedIntPx) {
    interactiveGlucoseChartGestures(env)
}

