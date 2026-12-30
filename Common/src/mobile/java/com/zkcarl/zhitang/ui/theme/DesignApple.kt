@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.zkcarl.zhitang.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.ui.isAppInDarkTheme

/**
 * Parallel look adapted from docs/design/awesome-design-md Apple DESIGN.md.
 * Parchment canvas, one Action Blue, full-bleed reading tile. Glucose status colours stay clinical.
 */
fun isAppStyleApple(): Boolean = AppLookRuntime.style == AppStyle.APPLE

fun isQuietLook(): Boolean = isAppStyleMd() || isAppStyleApple()

object AppTokensApple {
    val canvasLight = Color(0xFFF5F5F7)
    val canvasDark = Color(0xFF000000)
    val surfaceLight = Color(0xFFFFFFFF)
    val surfaceDark = Color(0xFF1C1C1E)
    val wellLight = Color(0xFFE8E8ED)
    val wellDark = Color(0xFF2C2C2E)
    val tileDark = Color(0xFF272729)
    val overlayLight = Color(0xFFFAFAFC)
    val overlayDark = Color(0xFF2A2A2C)

    val inkLight = Color(0xFF1D1D1F)
    val inkDark = Color(0xFFFFFFFF)
    val stoneLight = Color(0xFF333333)
    val stoneDark = Color(0xFFCCCCCC)
    val ashLight = Color(0xFF7A7A7A)
    val ashDark = Color(0xFF8E8E93)

    val actionLight = Color(0xFF0066CC)
    val actionDark = Color(0xFF2997FF)
    val onAction = Color(0xFFFFFFFF)
    val actionWashLight = Color(0xFFE8F1FA)
    val actionWashDark = Color(0xFF0A2540)

    val hairlineLight = Color(0xFFE0E0E0)
    val hairlineDark = Color(0xFF3A3A3C)
    val errorLight = Color(0xFFC93A3F)
    val errorDark = Color(0xFFFF8588)
    val scrim = Color(0x66000000)
}

object ColorSchemeApple {
    val dark: ColorScheme = darkColorScheme(
        primary = AppTokensApple.actionDark,
        onPrimary = AppTokensApple.canvasDark,
        primaryContainer = AppTokensApple.actionWashDark,
        onPrimaryContainer = AppTokensApple.actionDark,
        inversePrimary = AppTokensApple.actionLight,
        secondary = AppTokensApple.stoneDark,
        onSecondary = AppTokensApple.canvasDark,
        secondaryContainer = AppTokensApple.wellDark,
        onSecondaryContainer = AppTokensApple.inkDark,
        tertiary = AppTokensV3.statusTargetDark,
        onTertiary = AppTokensApple.canvasDark,
        tertiaryContainer = Color(0xFF1A2A22),
        onTertiaryContainer = AppTokensV3.statusTargetDark,
        background = AppTokensApple.canvasDark,
        onBackground = AppTokensApple.inkDark,
        surface = AppTokensApple.canvasDark,
        onSurface = AppTokensApple.inkDark,
        surfaceVariant = AppTokensApple.wellDark,
        onSurfaceVariant = AppTokensApple.stoneDark,
        surfaceTint = Color.Transparent,
        inverseSurface = AppTokensApple.inkDark,
        inverseOnSurface = AppTokensApple.canvasDark,
        error = AppTokensApple.errorDark,
        onError = AppTokensApple.canvasDark,
        errorContainer = Color(0xFF3A1C18),
        onErrorContainer = AppTokensApple.errorDark,
        outline = AppTokensApple.hairlineDark,
        outlineVariant = AppTokensApple.hairlineDark,
        scrim = Color(0xFF000000),
        surfaceBright = AppTokensApple.overlayDark,
        surfaceDim = AppTokensApple.canvasDark,
        surfaceContainerLowest = AppTokensApple.surfaceDark,
        surfaceContainerLow = AppTokensApple.surfaceDark,
        surfaceContainer = AppTokensApple.wellDark,
        surfaceContainerHigh = AppTokensApple.overlayDark,
        surfaceContainerHighest = Color(0xFF3A3A3C),
    )

    val light: ColorScheme = lightColorScheme(
        primary = AppTokensApple.actionLight,
        onPrimary = AppTokensApple.onAction,
        primaryContainer = AppTokensApple.actionWashLight,
        onPrimaryContainer = Color(0xFF004080),
        inversePrimary = AppTokensApple.actionDark,
        secondary = AppTokensApple.stoneLight,
        onSecondary = AppTokensApple.surfaceLight,
        secondaryContainer = AppTokensApple.wellLight,
        onSecondaryContainer = AppTokensApple.inkLight,
        tertiary = AppTokensV3.statusTarget,
        onTertiary = AppTokensApple.onAction,
        tertiaryContainer = Color(0xFFE3F0E6),
        onTertiaryContainer = Color(0xFF224228),
        background = AppTokensApple.canvasLight,
        onBackground = AppTokensApple.inkLight,
        surface = AppTokensApple.canvasLight,
        onSurface = AppTokensApple.inkLight,
        surfaceVariant = AppTokensApple.wellLight,
        onSurfaceVariant = AppTokensApple.stoneLight,
        surfaceTint = Color.Transparent,
        inverseSurface = AppTokensApple.inkLight,
        inverseOnSurface = AppTokensApple.canvasLight,
        error = AppTokensApple.errorLight,
        onError = AppTokensApple.onAction,
        errorContainer = Color(0xFFFDECEA),
        onErrorContainer = Color(0xFF6B1C12),
        outline = AppTokensApple.hairlineLight,
        outlineVariant = AppTokensApple.hairlineLight,
        scrim = Color(0xFF000000),
        surfaceBright = AppTokensApple.surfaceLight,
        surfaceDim = AppTokensApple.wellLight,
        surfaceContainerLowest = AppTokensApple.overlayLight,
        surfaceContainerLow = AppTokensApple.surfaceLight,
        surfaceContainer = AppTokensApple.surfaceLight,
        surfaceContainerHigh = AppTokensApple.wellLight,
        surfaceContainerHighest = Color(0xFFD2D2D7),
    )

    fun scheme(darkTheme: Boolean): ColorScheme = if (darkTheme) dark else light
}

private const val Tabular = "tnum, lnum"
private val InterWeights = intArrayOf(300, 400, 600, 700)

private fun interApple(opsz: Float): FontFamily = try {
    FontFamily(
        InterWeights.map { w ->
            Font(
                R.font.inter_var,
                weight = FontWeight(w),
                variationSettings = FontVariation.Settings(
                    FontVariation.weight(w),
                    FontVariation.Setting("opsz", opsz),
                ),
            )
        },
    )
} catch (th: Throwable) {
    android.util.Log.w("DesignApple", "Inter fallback", th)
    FontFamily(Font(R.font.inter_var))
}

private val InterDisplay = interApple(32f)
private val InterText = interApple(18f)

object TypographyApple {
    val hero: TextStyle = TextStyle(
        fontFamily = InterDisplay,
        fontWeight = FontWeight.SemiBold,
        fontSize = 56.sp,
        lineHeight = 60.sp,
        letterSpacing = (-0.28).sp,
        fontFeatureSettings = Tabular,
    )

    val material: Typography = Typography(
        displayLarge = hero,
        displayMedium = TextStyle(
            fontFamily = InterDisplay,
            fontWeight = FontWeight.SemiBold,
            fontSize = 40.sp,
            lineHeight = 44.sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = Tabular,
        ),
        displaySmall = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 34.sp,
            lineHeight = 41.sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            lineHeight = 34.sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 21.sp,
            lineHeight = 25.sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 22.sp,
        ),
        titleLarge = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = 22.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 25.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = InterText,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 22.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            fontFeatureSettings = Tabular,
        ),
        labelSmall = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontFeatureSettings = Tabular,
        ),
    )
}

object ShapesApple {
    val control = 999.dp
    val card = 18.dp
    val grouped = 12.dp
    val sheet = 18.dp
    val tile = 0.dp

    val material: Shapes = Shapes(
        extraSmall = RoundedCornerShape(5.dp),
        small = RoundedCornerShape(8.dp),
        medium = RoundedCornerShape(grouped),
        large = RoundedCornerShape(card),
        extraLarge = RoundedCornerShape(sheet),
    )
}

/** White / near-black reading tile. Hairline only — no glass, no card shadow. */
fun Modifier.appleReadingTile(shape: androidx.compose.ui.graphics.Shape): Modifier = composed {
    val dark = isAppInDarkTheme()
    val fill = if (dark) AppTokensApple.surfaceDark else AppTokensApple.surfaceLight
    val rim = if (dark) AppTokensApple.hairlineDark else AppTokensApple.hairlineLight
    this
        .clip(shape)
        .background(fill, shape)
        .border(width = 0.5.dp, color = rim, shape = shape)
}
