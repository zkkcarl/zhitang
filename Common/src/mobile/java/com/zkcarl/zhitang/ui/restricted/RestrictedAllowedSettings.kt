package com.zkcarl.zhitang.ui.restricted

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.ui.theme.ShapesV3
import com.zkcarl.zhitang.ui.theme.v3LightCardLift
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.RestrictedModeConfig
import com.zkcarl.zhitang.ui.SettingsHomeCatalog
import com.zkcarl.zhitang.ui.SettingsHomeRowSpec
import com.zkcarl.zhitang.ui.SettingsSearchTone
import com.zkcarl.zhitang.ui.components.CardPosition
import com.zkcarl.zhitang.ui.components.settingsRowGroupArrangement
import com.zkcarl.zhitang.ui.components.SettingsItem

/**
 * The settings under the switch to full mode on the restricted Settings tab.
 * Row membership comes from [SettingsHomeCatalog] so full-mode and restricted stay aligned.
 */
@Composable
internal fun RestrictedAllowedSettings(
    config: RestrictedModeConfig,
    themeIcon: ImageVector,
    themeLabel: String,
    appStyleLabel: String,
    languageLabel: String,
    alertsEnabled: Boolean,
    floatingAllowed: Boolean,
    lockScreenEnabled: Boolean,
    onTheme: () -> Unit,
    onAppStyle: () -> Unit,
    onLanguage: () -> Unit,
    onOpen: (route: String) -> Unit,
) {
    val rows = SettingsHomeCatalog.restrictedRows(config).map { spec ->
        RestrictedRow(
            spec = spec,
            title = stringResource(spec.title),
            subtitle = restrictedSubtitle(
                spec = spec,
                themeLabel = themeLabel,
                appStyleLabel = appStyleLabel,
                languageLabel = languageLabel,
                alertsEnabled = alertsEnabled,
                floatingAllowed = floatingAllowed,
                lockScreenEnabled = lockScreenEnabled,
            ),
            icon = if (spec.id == "theme") themeIcon else spec.icon,
            tint = toneColor(spec.tone),
            onClick = {
                when (spec.id) {
                    "theme" -> onTheme()
                    "app_style" -> onAppStyle()
                    "language" -> onLanguage()
                    else -> spec.route?.let(onOpen)
                }
            },
        )
    }

    val groupShape = RoundedCornerShape(
        if (com.zkcarl.zhitang.ui.theme.isAppStyleMd()) {
            com.zkcarl.zhitang.ui.theme.ShapesMd.card
        } else {
            ShapesV3.card
        }
    )
    Column(
        modifier = Modifier
            .v3LightCardLift(groupShape)
            .clip(groupShape),
        verticalArrangement = settingsRowGroupArrangement(),
    ) {
        rows.forEachIndexed { index, row ->
            SettingsItem(
                title = row.title,
                subtitle = row.subtitle,
                icon = row.icon,
                iconTint = row.tint,
                position = when (index) {
                    0 -> CardPosition.TOP
                    rows.lastIndex -> CardPosition.BOTTOM
                    else -> CardPosition.MIDDLE
                },
                onClick = row.onClick,
            )
        }
    }
}

private data class RestrictedRow(
    val spec: SettingsHomeRowSpec,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val onClick: () -> Unit,
)

@Composable
private fun restrictedSubtitle(
    spec: SettingsHomeRowSpec,
    themeLabel: String,
    appStyleLabel: String,
    languageLabel: String,
    alertsEnabled: Boolean,
    floatingAllowed: Boolean,
    lockScreenEnabled: Boolean,
): String = when (spec.id) {
    "theme" -> themeLabel
    "app_style" -> appStyleLabel
    "language" -> languageLabel
    "alerts" -> stringResource(
        if (alertsEnabled) R.string.settings_alerts_desc else R.string.settings_alerts_off_desc
    )
    "voice" -> stringResource(R.string.speakglucose) + " • " + stringResource(R.string.speakalarms)
    "floating" -> stringResource(
        if (floatingAllowed) R.string.settings_floating_desc
        else R.string.settings_floating_permission_desc
    )
    "lock_screen" -> stringResource(
        if (lockScreenEnabled) R.string.settings_lock_screen_desc
        else R.string.settings_lock_screen_off_desc
    )
    else -> spec.staticSubtitle?.let { stringResource(it) }.orEmpty()
}

@Composable
private fun toneColor(tone: SettingsSearchTone): Color = when (tone) {
    SettingsSearchTone.PRIMARY -> MaterialTheme.colorScheme.primary
    SettingsSearchTone.SECONDARY -> MaterialTheme.colorScheme.secondary
    SettingsSearchTone.TERTIARY -> MaterialTheme.colorScheme.tertiary
    SettingsSearchTone.NEUTRAL -> MaterialTheme.colorScheme.onSurfaceVariant
    SettingsSearchTone.ERROR -> MaterialTheme.colorScheme.error
}
