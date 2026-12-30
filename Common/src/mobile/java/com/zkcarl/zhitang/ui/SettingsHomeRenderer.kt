package com.zkcarl.zhitang.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.ui.components.CardPosition
import com.zkcarl.zhitang.ui.components.SettingsItem
import com.zkcarl.zhitang.ui.components.SettingsNavSwitchItem
import com.zkcarl.zhitang.ui.theme.ShapesV3
import com.zkcarl.zhitang.ui.theme.SpaceV3
import com.zkcarl.zhitang.ui.theme.v3LightCardLift

/** Runtime wiring for a catalog row: subtitle, switch, and clicks. */
internal sealed interface SettingsHomeBinding {
    val subtitle: String
    val iconOverride: ImageVector? get() = null
    val iconTintOverride: Color? get() = null

    data class Nav(
        override val subtitle: String,
        override val iconOverride: ImageVector? = null,
        override val iconTintOverride: Color? = null,
        val onClick: () -> Unit,
    ) : SettingsHomeBinding

    data class NavSwitch(
        override val subtitle: String,
        val checked: Boolean,
        val onCheckedChange: (Boolean) -> Unit,
        override val iconOverride: ImageVector? = null,
        override val iconTintOverride: Color? = null,
        val onClick: () -> Unit,
    ) : SettingsHomeBinding
}

/**
 * Renders one Settings-home section from [SettingsHomeCatalog] plus [bindings].
 * Rows without a binding are skipped (so unfinished ids do not crash the tab).
 */
internal fun LazyListScope.settingsHomeSection(
    section: SettingsHomeSection,
    bindings: Map<String, SettingsHomeBinding>,
    showOttai: Boolean = false,
) {
    val specs = SettingsHomeCatalog.homeRows(section, showOttai)
        .filter { bindings.containsKey(it.id) }
    if (specs.isEmpty()) return

    // MORE is a single destination row (data management); no section header above it.
    if (section != SettingsHomeSection.MORE) {
        item(key = "${section.name.lowercase()}_label") {
            PaperSectionLabel(
                stringResource(SettingsHomeCatalog.sectionLabel(section)),
                topPadding = SpaceV3.section,
            )
        }
    }
    item(key = "${section.name.lowercase()}_group") {
        val defaultTint = sectionTone(section)
        // MORE has no section label — without top pad it kisses the previous group's
        // bottom radii and leaves grey "ear" crescents at the sides.
        val topPad = if (section == SettingsHomeSection.MORE) SpaceV3.section else 0.dp
        val groupShape = RoundedCornerShape(
            com.zkcarl.zhitang.ui.theme.lookGroupedRadius()
        )
        Column(
            modifier = Modifier
                .padding(top = topPad)
                .v3LightCardLift(groupShape)
                .clip(groupShape),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            specs.forEachIndexed { index, spec ->
                val binding = bindings.getValue(spec.id)
                val position = cardPosition(index, specs.size)
                val icon = binding.iconOverride ?: spec.icon
                val tint = binding.iconTintOverride ?: defaultTint
                when (binding) {
                    is SettingsHomeBinding.Nav -> SettingsItem(
                        title = stringResource(spec.title),
                        subtitle = binding.subtitle,
                        icon = icon,
                        iconTint = tint,
                        position = position,
                        onClick = binding.onClick,
                    )
                    is SettingsHomeBinding.NavSwitch -> SettingsNavSwitchItem(
                        title = stringResource(spec.title),
                        subtitle = binding.subtitle,
                        checked = binding.checked,
                        onCheckedChange = binding.onCheckedChange,
                        onClick = binding.onClick,
                        icon = icon,
                        iconTint = tint,
                        position = position,
                    )
                }
            }
        }
    }
}

internal fun SettingsHomeCatalog.sectionLabel(section: SettingsHomeSection): Int =
    sectionPath(section).first()

@Composable
private fun sectionTone(section: SettingsHomeSection): Color {
    if (com.zkcarl.zhitang.ui.theme.isAppStyleApple()) {
        return MaterialTheme.colorScheme.primary
    }
    return when (section) {
        SettingsHomeSection.GENERAL,
        SettingsHomeSection.CORE,
        SettingsHomeSection.DEVICES -> MaterialTheme.colorScheme.primary
        SettingsHomeSection.DISPLAY -> MaterialTheme.colorScheme.secondary
        SettingsHomeSection.SHARING -> MaterialTheme.colorScheme.tertiary
        SettingsHomeSection.MORE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}

private fun cardPosition(index: Int, size: Int): CardPosition = when {
    size <= 1 -> CardPosition.SINGLE
    index == 0 -> CardPosition.TOP
    index == size - 1 -> CardPosition.BOTTOM
    else -> CardPosition.MIDDLE
}
