package com.zkcarl.zhitang.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.ui.FontScaleCap
import com.zkcarl.zhitang.ui.theme.LocalMainChromeBottomInset
import com.zkcarl.zhitang.ui.theme.SpaceV3
import com.zkcarl.zhitang.ui.util.rememberAdaptiveWindowMetrics

/**
 * Geometry shared by the top-level tabs (Statistics, Sensors, Settings). They have no top
 * app bar — the title scrolls with the page — so this object is what keeps the three pages
 * starting and ending in the same place.
 */
object TabScreenDefaults {
    /** Screen gutter — [SpaceV3.gutter]. */
    @Composable
    fun gutter(): Dp = SpaceV3.gutter

    /** @see gutter — static value for non-composable call sites. */
    val Gutter: Dp = SpaceV3.gutter

    /** Clearance under the last item, so it can scroll clear of the screen edge. */
    val BottomPadding: Dp = 40.dp

    /** Bottom clearance on a tab with a FAB: the 56dp FAB, its 16dp margin, then [BottomPadding]. */
    val BottomPaddingWithFab: Dp = 112.dp

    @Composable
    fun contentPadding(hasFab: Boolean = false): PaddingValues {
        val gutter = gutter()
        return PaddingValues(
            start = gutter,
            end = gutter,
            top = gutter,
            bottom = (if (hasFab) BottomPaddingWithFab else BottomPadding) + LocalMainChromeBottomInset.current,
        )
    }
}

/**
 * The large title at the top of a tab, with optional trailing actions (Statistics' share).
 *
 * The title sits [TabScreenDefaults.gutter] inside the gutter — on the text inset of a card's
 * content rather than on the card's edge, which is where all three tabs have always put it.
 * Compact windows step down from `displaySmall` to `headlineMedium` so the title does not eat
 * a short screen. Type this large gains nothing from the largest text sizes and a long word
 * would break, so the title stops growing at the dense cap, on every tab alike.
 */
@Composable
fun TabScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    /** When set, replaces the default title→content gap (compact 12 / regular 20). */
    bottomSpacing: Dp? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val compact = rememberAdaptiveWindowMetrics().isCompact
    val bottom = bottomSpacing ?: if (compact) SpaceV3.gutter else SpaceV3.section
    val gutter = TabScreenDefaults.gutter()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = gutter, bottom = bottom),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val titleModifier = Modifier.weight(1f)
        FontScaleCap {
            Text(
                text = title,
                style = when {
                    com.zkcarl.zhitang.ui.theme.isAppStyleApple() ->
                        MaterialTheme.typography.displaySmall
                    compact -> MaterialTheme.typography.headlineSmall
                    else -> MaterialTheme.typography.headlineLarge
                },
                color = MaterialTheme.colorScheme.onSurface,
                modifier = titleModifier.semantics { heading() },
            )
        }
        // Actions centre on the title without adding height: a 48dp icon button made the
        // Statistics header taller than the other tabs', so its content started lower.
        Row(
            modifier = Modifier.layout { measurable, constraints ->
                val placeable = measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
                layout(placeable.width, 0) { placeable.place(0, -placeable.height / 2) }
            },
            verticalAlignment = Alignment.CenterVertically,
            content = actions,
        )
    }
}
