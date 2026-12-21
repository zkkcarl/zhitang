@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.zkcarl.zhitang.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.Typography
import com.zkcarl.zhitang.R

// Same IBM Plex Sans Variable the phone UI uses (shared res/font).
// Condensed width for data-dense watch layouts, mirroring the phone's
// DisplayLarge configuration in src/mobile Type.kt.
private fun plexFont(weight: Int, width: Float) = Font(
    R.font.ibm_plex_sans_var,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.width(width),
    ),
)

val PlexRegular = FontFamily(plexFont(400, 90f))
val PlexMedium = FontFamily(plexFont(500, 90f))
val PlexDataCondensed = FontFamily(plexFont(500, 85f))

private val WearUiSans = FontFamily(
    Font(R.font.noto_sans_sc_regular, weight = FontWeight.Normal),
    Font(R.font.noto_sans_sc_regular, weight = FontWeight.Medium),
    Font(R.font.noto_sans_sc_regular, weight = FontWeight.SemiBold),
)

/**
 * Wear Design V3 dark tokens — aligned with phone [AppTokensV3] dark (docs/design/v3-spec.md).
 * Watch is always dark; glucose status colors stay data colors, not theme accents.
 */
private object WearTokensV3 {
    val bg = Color(0xFF07090D)
    val surface1 = Color(0xFF12161E)
    val surface2 = Color(0xFF1A2030)
    val overlay = Color(0xFF242C3C)
    val textPrimary = Color(0xFFF3F6FB)
    val textSecondary = Color(0xFFB4BCCB)
    val accent = Color(0xFF8FBAFF)
    val onAccent = Color(0xFF07090D)
    val accentWash = Color(0xFF122033)
    val secondary = Color(0xFFB4BCCB)
    val error = Color(0xFFFF8588)
    val onError = Color(0xFF690005)
}

private val WearColors = ColorScheme().copy(
    primary = WearTokensV3.accent,
    onPrimary = WearTokensV3.onAccent,
    primaryContainer = WearTokensV3.accentWash,
    onPrimaryContainer = WearTokensV3.textPrimary,
    secondary = WearTokensV3.secondary,
    onSecondary = WearTokensV3.bg,
    secondaryContainer = WearTokensV3.surface2,
    onSecondaryContainer = WearTokensV3.textPrimary,
    tertiary = WearTokensV3.accent,
    onTertiary = WearTokensV3.onAccent,
    background = WearTokensV3.bg,
    onBackground = WearTokensV3.textPrimary,
    onSurface = WearTokensV3.textPrimary,
    onSurfaceVariant = WearTokensV3.textSecondary,
    surfaceContainer = WearTokensV3.surface2,
    surfaceContainerLow = WearTokensV3.surface1,
    surfaceContainerHigh = WearTokensV3.overlay,
    error = WearTokensV3.error,
    onError = WearTokensV3.onError,
)

private fun wearTypography(): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = PlexDataCondensed),
        displayMedium = base.displayMedium.copy(fontFamily = PlexDataCondensed),
        displaySmall = base.displaySmall.copy(fontFamily = PlexDataCondensed),
        titleLarge = base.titleLarge.copy(fontFamily = WearUiSans),
        titleMedium = base.titleMedium.copy(fontFamily = WearUiSans),
        titleSmall = base.titleSmall.copy(fontFamily = WearUiSans),
        bodyLarge = base.bodyLarge.copy(fontFamily = WearUiSans),
        bodyMedium = base.bodyMedium.copy(fontFamily = WearUiSans),
        bodySmall = base.bodySmall.copy(fontFamily = WearUiSans),
        labelLarge = base.labelLarge.copy(fontFamily = WearUiSans),
        labelMedium = base.labelMedium.copy(fontFamily = WearUiSans),
        labelSmall = base.labelSmall.copy(fontFamily = WearUiSans),
    )
}

@Composable
fun WearZhitangTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WearColors,
        typography = wearTypography(),
        content = content,
    )
}
