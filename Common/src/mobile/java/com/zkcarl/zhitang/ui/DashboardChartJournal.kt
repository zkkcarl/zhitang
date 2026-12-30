package com.zkcarl.zhitang.ui

import com.zkcarl.zhitang.ui.theme.textTertiary

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Badge
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.data.journal.JournalChartMarker
import com.zkcarl.zhitang.data.journal.JournalCurveEvidence
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.ui.theme.AppRadii
import com.zkcarl.zhitang.ui.util.ExpressiveMotion
import com.zkcarl.zhitang.ui.symbols.Symbols
import kotlin.math.ln

/** How much taller than the band a day that peaks above the typical one may stand. */
private const val INSULIN_BAND_OVERFLOW = 1.6f

@Composable
internal fun JournalMarkerChip(
    marker: JournalChartMarker,
    label: String,
    activePointerIds: MutableSet<PointerId>,
    widthPx: Float,
    modifier: Modifier = Modifier,
    stackCount: Int = 0,
    dimmed: Boolean = false,
    hiddenFromAccessibility: Boolean = false,
    onHoverChange: (Boolean) -> Unit = {},
    onClick: () -> Unit
) {
    val tint = Color(marker.accentColor)
    // The input handler is keyed on this callback; a stable one keeps it from restarting
    // whenever the chip recomposes while a group moves.
    val currentOnClick by rememberUpdatedState(onClick)
    val activate = remember { { currentOnClick() } }
    val hoverSource = remember { MutableInteractionSource() }
    val hovered by hoverSource.collectIsHoveredAsState()
    val currentOnHoverChange by rememberUpdatedState(onHoverChange)
    LaunchedEffect(hovered) { currentOnHoverChange(hovered) }
    DisposableEffect(Unit) { onDispose { currentOnHoverChange(false) } }
    // The chart lays chips out at their measured width, so the chip takes exactly that width.
    val widthDp = with(LocalDensity.current) { widthPx.toDp() }
    val countDescription = if (stackCount > 1) {
        pluralStringResource(R.plurals.journal_chart_marker_count_description, stackCount, stackCount)
    } else {
        null
    }
    // A chip peeking out from behind its pile's front is toned down, so the front reads first.
    val dim by animateFloatAsState(if (dimmed) 1f else 0f, ExpressiveMotion.defaultEffects(), label = "JournalChipDim")
    Box(
        modifier = modifier
            .journalMarkerInput(activePointerIds, activate)
            .hoverable(hoverSource)
            .then(if (hiddenFromAccessibility) Modifier.semantics { hideFromAccessibility() } else Modifier)
    ) {
        // ui-guardrails: allow-begin offgrid_spacing, offscale_radius - journal chip metrics as tuned in #572; the chart's chip layout measures them
        Surface(
            modifier = Modifier.width(widthDp),
            shape = RoundedCornerShape(AppRadii.control),
            // Quiet paper chip: surface over coloured wash, thin tint edge.
            color = androidx.compose.ui.graphics.lerp(
                MaterialTheme.colorScheme.surface,
                MaterialTheme.colorScheme.surfaceContainerLow,
                dim
            ),
            border = BorderStroke(1.dp, tint.copy(alpha = 0.10f * (1f - dim * 0.7f))),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier
                    .padding(horizontal = 5.dp, vertical = 2.dp)
                    .graphicsLayer { alpha = 1f - dim * 0.6f },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = when (marker.type) {
                        JournalEntryType.INSULIN -> Symbols.Vaccines
                        JournalEntryType.CARBS -> Symbols.Restaurant
                        JournalEntryType.FINGERSTICK -> Symbols.Bloodtype
                        JournalEntryType.ACTIVITY -> Symbols.DirectionsRun
                        JournalEntryType.NOTE -> Symbols.LabelFilled
                        JournalEntryType.TEMP_BASAL -> Symbols.Vaccines
                        JournalEntryType.BLOOD_PRESSURE -> Symbols.SpeedFilled
                    },
                    contentDescription = null,
                    tint = tint.copy(alpha = 0.78f),
                    modifier = Modifier.size(10.dp)
                )
                Spacer(modifier = Modifier.width(3.dp))
                // ui-guardrails: allow-end
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = textTertiary(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 72.dp)
                )
            }
        }
        // Sits on the pill's corner rather than inside it, so a count coming and going never
        // changes the chip's width or moves its neighbours.
        if (countDescription != null) {
            Badge(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
                    .clearAndSetSemantics { contentDescription = countDescription },
                containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Text(text = stringResource(R.string.journal_chart_marker_count, stackCount))
            }
        }
    }
}

/** Where [rate] units an hour sits on the chart, the band's height standing for [scale]. */
internal fun insulinRateToY(rate: Float, scale: Float, chartHeight: Float, bandHeight: Float): Float =
    chartHeight - (rate / scale).coerceIn(0f, INSULIN_BAND_OVERFLOW) * bandHeight

/** Each insulin's layer in the band, by name and colour: the longest-acting at the bottom. */
internal fun insulinLayersOf(markers: List<JournalChartMarker>): Map<Pair<String, Int>, Int> =
    markers.filter { it.type == JournalEntryType.INSULIN }
        .groupBy { it.title to it.accentColor }
        .entries
        .sortedByDescending { (_, doses) -> doses.maxOf { it.curvePoints.lastOrNull()?.minute ?: 0 } }
        .withIndex()
        .associate { (index, entry) -> entry.key to index }

/** Every insulin dose with a curve, in its layer. */
internal fun insulinDosesOf(
    markers: List<JournalChartMarker>,
    layers: Map<Pair<String, Int>, Int>
): List<InsulinActivityStack.Dose> = markers.mapNotNull { marker ->
    if (marker.type != JournalEntryType.INSULIN || marker.curvePoints.size < 2) return@mapNotNull null
    InsulinActivityStack.Dose(
        timestamp = marker.timestamp,
        units = marker.amount ?: 0f,
        points = marker.curvePoints,
        layer = layers[marker.title to marker.accentColor] ?: return@mapNotNull null,
        steadyState = marker.curveEvidence == JournalCurveEvidence.SOURCE_STEADY_STATE
    )
}

/** The insulin band's full height: a fifth of the chart, kept between 40 and 88 dp. */
internal fun Density.insulinBandHeightFor(chartHeightPx: Float): Float =
    (chartHeightPx * 0.2f).coerceIn(40.dp.toPx(), 88.dp.toPx())

/** The separate dose curve's height, shared by its drawing and label anchor. */
internal fun Density.insulinSeparateCurveHeight(amount: Float?, chartHeight: Float): Float {
    val base = (chartHeight * 0.018f).coerceIn(5.dp.toPx(), 12.dp.toPx())
    val extra = (chartHeight * 0.20f).coerceIn(72.dp.toPx(), 156.dp.toPx())
    val doseUnits = (amount ?: 0.5f).coerceAtLeast(0.05f)
    val amountFactor = (ln(1f + doseUnits) / ln(1f + 18f)).coerceIn(0.08f, 1f)
    return base + extra * amountFactor
}

private fun Modifier.journalMarkerInput(
    activePointerIds: MutableSet<PointerId>,
    activateMarker: () -> Unit
): Modifier = this
    .minimumInteractiveComponentSize()
    .semantics(mergeDescendants = true) {
        role = Role.Button
        onClick(action = {
            activateMarker()
            true
        })
    }
    .pointerInput(activePointerIds, activateMarker) {
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial
            )
            val gate = JournalMarkerGestureGate(viewConfiguration.touchSlop)
            activePointerIds.add(down.id)
            try {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Main)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null) {
                        gate.cancel()
                        break
                    }
                    gate.observe(
                        displacementX = change.position.x - down.position.x,
                        displacementY = change.position.y - down.position.y,
                        pointerCount = event.changes.size
                    )
                    if (!change.pressed) {
                        if (gate.shouldClick(change.changedToUp())) {
                            change.consume()
                            activateMarker()
                        }
                        break
                    }
                }
            } finally {
                activePointerIds.remove(down.id)
            }
        }
    }
