package com.zkcarl.zhitang.ui.setup

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.ui.symbols.Symbols
import com.zkcarl.zhitang.ui.theme.ShapesV3
import com.zkcarl.zhitang.ui.theme.v3GroupedCellColor
import com.zkcarl.zhitang.ui.isAppInDarkTheme

/** Corner shared by setup content cards. */
internal val SetupCardShape = RoundedCornerShape(ShapesV3.card)

/**
 * Shared type / option card for setup wizards.
 * Grouped-cell fill, hairline rim, [ShapesV3.card].
 */
@Composable
fun WizardChoiceCard(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    contentPadding: Dp = if (compact) 14.dp else 18.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val dark = isAppInDarkTheme()
    val containerColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary.copy(alpha = if (dark) 0.22f else 0.12f)
            else -> v3GroupedCellColor()
        },
        animationSpec = tween(250),
        label = "wizardChoiceContainer",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else -> com.zkcarl.zhitang.ui.theme.lookHairline()
        },
        animationSpec = tween(250),
        label = "wizardChoiceBorder",
    )
    val checkAlpha by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(180),
        label = "wizardChoiceCheck",
    )
    val shape = RoundedCornerShape(
        if (com.zkcarl.zhitang.ui.theme.isAppStyleMd()) {
            com.zkcarl.zhitang.ui.theme.ShapesMd.card
        } else {
            ShapesV3.card
        }
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        shape = shape,
        color = containerColor,
        border = BorderStroke(0.5.dp, borderColor),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
            Box(
                modifier = Modifier.size(if (compact) 24.dp else 28.dp),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Symbols.CheckFilled,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = checkAlpha),
                    modifier = Modifier.size(if (compact) 20.dp else 24.dp),
                )
            }
        }
    }
}
