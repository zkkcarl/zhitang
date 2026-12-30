package com.zkcarl.zhitang.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.zkcarl.zhitang.ui.isAppInDarkTheme
import com.zkcarl.zhitang.ui.symbols.Symbols
import com.zkcarl.zhitang.ui.util.softPress

/**
 * Shared Switch: checkmark when on, semantic track/thumb so off-state clears
 * contrast on both light and dark paper (HIG toggles / accessibility.md).
 *
 * @param interactionSource Pass the one of a row that toggles this switch, so pressing the row
 * shows on the switch.
 */
@Composable
fun StyledSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null
) {
    val scheme = MaterialTheme.colorScheme
    val dark = isAppInDarkTheme()
    val source = interactionSource ?: remember { MutableInteractionSource() }
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier.softPress(enabled = enabled, interactionSource = source),
        enabled = enabled,
        interactionSource = source,
        colors = SwitchDefaults.colors(
            checkedThumbColor = scheme.onPrimary,
            checkedTrackColor = scheme.primary,
            checkedIconColor = scheme.primary,
            uncheckedThumbColor = if (dark) scheme.outline else Color.White,
            uncheckedTrackColor = if (dark) scheme.surfaceContainerHighest else scheme.surfaceVariant,
            uncheckedBorderColor = if (dark) scheme.outline else scheme.outline.copy(alpha = 0.55f),
        ),
        thumbContent = if (checked) {
            {
                Icon(
                    imageVector = Symbols.CheckFilled,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize)
                )
            }
        } else null
    )
}
