package com.zkcarl.zhitang.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.ui.isAppInDarkTheme
import com.zkcarl.zhitang.ui.theme.AppSpace
import com.zkcarl.zhitang.ui.theme.ShapesV3
import com.zkcarl.zhitang.ui.theme.SpaceV3
import com.zkcarl.zhitang.ui.theme.v3GroupedCellColor

/** Quiet hairline — separates modules from the page without a hard Material outline. */
@Composable
fun paperEdgeBorder(): BorderStroke =
    BorderStroke(
        AppSpace.stroke,
        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.42f),
    )

/** Visual weight for paper modules — hierarchy without stacking identical boxes. */
enum class PaperWeight {
    /** Current glucose / status — soft lift. */
    Hero,
    /** Chart / time-series — primary content frame. */
    Trend,
    /** IOB / COB / TIR / sensor chips — quieter. */
    Metric,
    /** Event / meal logs — flattest. */
    Log,
}

/**
 * Paper module: grouped cell fill, [ShapesV3.card].
 * Light theme lifts cards with a soft shadow; dark theme stays flat.
 * Hero/Trend/Metric/Log share the same glass-ready tray; weight only nudges padding.
 */
@Composable
fun PaperSurface(
    modifier: Modifier = Modifier,
    weight: PaperWeight = PaperWeight.Trend,
    shape: Shape? = null,
    elevation: Dp? = null,
    contentPadding: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val resolvedShape = shape ?: RoundedCornerShape(
        if (com.zkcarl.zhitang.ui.theme.isAppStyleMd()) {
            com.zkcarl.zhitang.ui.theme.ShapesMd.card
        } else {
            ShapesV3.card
        }
    )
    val resolvedElevation = elevation ?: when {
        isAppInDarkTheme() -> 0.dp
        com.zkcarl.zhitang.ui.theme.isAppStyleMd() -> 3.dp
        else -> 6.dp
    }
    val resolvedPad = contentPadding ?: SpaceV3.cardPad
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = resolvedShape,
        colors = CardDefaults.cardColors(containerColor = v3GroupedCellColor()),
        border = null,
        elevation = CardDefaults.cardElevation(defaultElevation = resolvedElevation),
    ) {
        Column(Modifier.padding(resolvedPad), content = content)
    }
}
