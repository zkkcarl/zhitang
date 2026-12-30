@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.zkcarl.zhitang.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zkcarl.zhitang.ui.isAppInDarkTheme

/**
 * Parallel look adapted from docs/design/awesome-design-md Oura DESIGN.md.
 * Warm paper canvas, stone neutrals, one action blue. Glucose status colours stay clinical.
 */
object AppLookRuntime {
    @Volatile
    var style: AppStyle = AppStyle.V3
}

fun isAppStyleMd(): Boolean = AppLookRuntime.style == AppStyle.MD

object AppTokensMd {
    val canvasLight = Color(0xFFF7F1E8)
    val canvasDark = Color(0xFF19191C)
    val surfaceLight = Color(0xFFFFFFFF)
    val surfaceDark = Color(0xFF242220)
    val wellLight = Color(0xFFECECEC)
    val wellDark = Color(0xFF2E2B28)
    val overlayLight = Color(0xFFFFFFFF)
    val overlayDark = Color(0xFF2A2724)

    val inkLight = Color(0xFF1C1B1A)
    val inkDark = Color(0xFFF7F1E8)
    val stoneLight = Color(0xFF4A4741)
    val stoneDark = Color(0xFFCCCAC7)
    val ashLight = Color(0xFF838280)
    val ashDark = Color(0xFFA8A5A0)

    val actionLight = Color(0xFF2A72DE)
    val actionDark = Color(0xFF6EA0F0)
    val onAction = Color(0xFFFFFFFF)
    val actionWashLight = Color(0xFFE4EEFB)
    val actionWashDark = Color(0xFF1A2C48)

    val hairlineLight = Color(0xFFE1DCD3)
    val hairlineDark = Color(0xFF3A3632)
    val errorLight = Color(0xFFE33A22)
    val errorDark = Color(0xFFFF8A78)
    val scrim = Color(0x66000000)

    val gold = Color(0xFFAF751B)
    val clay = Color(0xFF6B443D)
    val olive = Color(0xFF5C6F5D)
}

object ColorSchemeMd {
    val dark: ColorScheme = darkColorScheme(
        primary = AppTokensMd.actionDark,
        onPrimary = AppTokensMd.canvasDark,
        primaryContainer = AppTokensMd.actionWashDark,
        onPrimaryContainer = AppTokensMd.actionDark,
        inversePrimary = AppTokensMd.actionLight,
        secondary = AppTokensMd.stoneDark,
        onSecondary = AppTokensMd.canvasDark,
        secondaryContainer = AppTokensMd.wellDark,
        onSecondaryContainer = AppTokensMd.inkDark,
        tertiary = AppTokensV3.statusTargetDark,
        onTertiary = AppTokensMd.canvasDark,
        tertiaryContainer = Color(0xFF1A2A22),
        onTertiaryContainer = AppTokensV3.statusTargetDark,
        background = AppTokensMd.canvasDark,
        onBackground = AppTokensMd.inkDark,
        surface = AppTokensMd.canvasDark,
        onSurface = AppTokensMd.inkDark,
        surfaceVariant = AppTokensMd.wellDark,
        onSurfaceVariant = AppTokensMd.stoneDark,
        surfaceTint = Color.Transparent,
        inverseSurface = AppTokensMd.inkDark,
        inverseOnSurface = AppTokensMd.canvasDark,
        error = AppTokensMd.errorDark,
        onError = AppTokensMd.canvasDark,
        errorContainer = Color(0xFF3A1C18),
        onErrorContainer = AppTokensMd.errorDark,
        outline = AppTokensMd.hairlineDark,
        outlineVariant = Color(0xFF3A3632),
        scrim = Color(0xFF000000),
        surfaceBright = AppTokensMd.overlayDark,
        surfaceDim = AppTokensMd.canvasDark,
        surfaceContainerLowest = AppTokensMd.surfaceDark,
        surfaceContainerLow = AppTokensMd.surfaceDark,
        surfaceContainer = AppTokensMd.wellDark,
        surfaceContainerHigh = AppTokensMd.overlayDark,
        surfaceContainerHighest = Color(0xFF3A3632),
    )

    val light: ColorScheme = lightColorScheme(
        primary = AppTokensMd.actionLight,
        onPrimary = AppTokensMd.onAction,
        primaryContainer = AppTokensMd.actionWashLight,
        onPrimaryContainer = Color(0xFF1A4F9C),
        inversePrimary = AppTokensMd.actionDark,
        secondary = AppTokensMd.stoneLight,
        onSecondary = AppTokensMd.canvasLight,
        secondaryContainer = AppTokensMd.wellLight,
        onSecondaryContainer = AppTokensMd.inkLight,
        tertiary = AppTokensV3.statusTarget,
        onTertiary = AppTokensMd.onAction,
        tertiaryContainer = Color(0xFFE3F0E6),
        onTertiaryContainer = Color(0xFF224228),
        background = AppTokensMd.canvasLight,
        onBackground = AppTokensMd.inkLight,
        surface = AppTokensMd.canvasLight,
        onSurface = AppTokensMd.inkLight,
        surfaceVariant = AppTokensMd.wellLight,
        onSurfaceVariant = AppTokensMd.stoneLight,
        surfaceTint = Color.Transparent,
        inverseSurface = AppTokensMd.inkLight,
        inverseOnSurface = AppTokensMd.canvasLight,
        error = AppTokensMd.errorLight,
        onError = AppTokensMd.onAction,
        errorContainer = Color(0xFFFDECEA),
        onErrorContainer = Color(0xFF6B1C12),
        outline = AppTokensMd.hairlineLight,
        outlineVariant = AppTokensMd.hairlineLight,
        scrim = Color(0xFF000000),
        surfaceBright = AppTokensMd.surfaceLight,
        surfaceDim = AppTokensMd.wellLight,
        surfaceContainerLowest = AppTokensMd.overlayLight,
        surfaceContainerLow = AppTokensMd.surfaceLight,
        surfaceContainer = AppTokensMd.surfaceLight,
        surfaceContainerHigh = AppTokensMd.wellLight,
        surfaceContainerHighest = Color(0xFFE1DCD3),
    )

    fun scheme(darkTheme: Boolean): ColorScheme = if (darkTheme) dark else light
}

private const val Tabular = "tnum, lnum"
private val DisplaySerif = FontFamily.Serif

object TypographyMd {
    val hero: TextStyle = TextStyle(
        fontFamily = DisplaySerif,
        fontWeight = FontWeight.Light,
        fontSize = 60.sp,
        lineHeight = 64.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = Tabular,
    )

    val material: Typography = Typography(
        displayLarge = hero,
        displayMedium = TextStyle(
            fontFamily = DisplaySerif,
            fontWeight = FontWeight.Light,
            fontSize = 40.sp,
            lineHeight = 46.sp,
            fontFeatureSettings = Tabular,
        ),
        displaySmall = TextStyle(
            fontFamily = DisplaySerif,
            fontWeight = FontWeight.Light,
            fontSize = 32.sp,
            lineHeight = 38.sp,
            fontFeatureSettings = Tabular,
        ),
        headlineLarge = TextStyle(
            fontFamily = DisplaySerif,
            fontWeight = FontWeight.Normal,
            fontSize = 28.sp,
            lineHeight = 34.sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp,
            lineHeight = 22.sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp,
            lineHeight = 22.sp,
        ),
        titleLarge = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp,
            lineHeight = 22.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = 24.sp,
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
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp,
            lineHeight = 20.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontFeatureSettings = Tabular,
        ),
        labelSmall = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontFeatureSettings = Tabular,
        ),
    )
}

object ShapesMd {
    val control = 999.dp
    val card = 24.dp
    val sheet = 32.dp

    val material: Shapes = Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(12.dp),
        medium = RoundedCornerShape(card),
        large = RoundedCornerShape(card),
        extraLarge = RoundedCornerShape(sheet),
    )
}

@Composable
@ReadOnlyComposable
fun lookCanvas(): Color {
    val dark = isAppInDarkTheme()
    return when {
        isAppStyleLiquid() -> if (dark) AppTokensLiquid.canvasDark else AppTokensLiquid.canvasLight
        isAppStyleApple() -> if (dark) AppTokensApple.canvasDark else AppTokensApple.canvasLight
        isAppStyleMd() -> if (dark) AppTokensMd.canvasDark else AppTokensMd.canvasLight
        else -> if (dark) AppTokensV3.bgDark else AppTokensV3.bgLight
    }
}

@Composable
@ReadOnlyComposable
fun lookSurface(): Color {
    val dark = isAppInDarkTheme()
    return lookSurface(dark)
}

@Composable
@ReadOnlyComposable
fun lookHairline(): Color {
    val dark = isAppInDarkTheme()
    return when {
        isAppStyleLiquid() -> if (dark) AppTokensLiquid.hairlineDark else AppTokensLiquid.hairlineLight
        isAppStyleApple() -> if (dark) AppTokensApple.hairlineDark else AppTokensApple.hairlineLight
        isAppStyleMd() -> if (dark) AppTokensMd.hairlineDark else AppTokensMd.hairlineLight
        else -> if (dark) AppTokensV3.hairlineDark else AppTokensV3.hairlineLight
    }
}

fun lookSurface(dark: Boolean): Color = when {
    isAppStyleLiquid() -> if (dark) AppTokensLiquid.surfaceDark else AppTokensLiquid.surfaceLight
    isAppStyleApple() -> if (dark) AppTokensApple.surfaceDark else AppTokensApple.surfaceLight
    isAppStyleMd() -> if (dark) AppTokensMd.surfaceDark else AppTokensMd.surfaceLight
    else -> if (dark) AppTokensV3.surface1Dark else AppTokensV3.surface1Light
}

fun lookWell(dark: Boolean): Color = when {
    isAppStyleLiquid() -> if (dark) AppTokensLiquid.wellDark else AppTokensLiquid.wellLight
    isAppStyleApple() -> if (dark) AppTokensApple.wellDark else AppTokensApple.wellLight
    isAppStyleMd() -> if (dark) AppTokensMd.wellDark else AppTokensMd.wellLight
    else -> if (dark) AppTokensV3.surface2Dark else AppTokensV3.surface2Light
}

fun lookInk(dark: Boolean): Color = when {
    isAppStyleLiquid() -> if (dark) AppTokensLiquid.inkDark else AppTokensLiquid.inkLight
    isAppStyleApple() -> if (dark) AppTokensApple.inkDark else AppTokensApple.inkLight
    isAppStyleMd() -> if (dark) AppTokensMd.inkDark else AppTokensMd.inkLight
    else -> if (dark) AppTokensV3.textPrimaryDark else AppTokensV3.textPrimaryLight
}

fun lookStone(dark: Boolean): Color = when {
    isAppStyleLiquid() -> if (dark) AppTokensLiquid.stoneDark else AppTokensLiquid.stoneLight
    isAppStyleApple() -> if (dark) AppTokensApple.stoneDark else AppTokensApple.stoneLight
    isAppStyleMd() -> if (dark) AppTokensMd.stoneDark else AppTokensMd.stoneLight
    else -> if (dark) AppTokensV3.textSecondaryDark else AppTokensV3.textSecondaryLight
}

fun lookCardRadius(): androidx.compose.ui.unit.Dp = when {
    isAppStyleLiquid() -> ShapesLiquid.card
    isAppStyleApple() -> ShapesApple.card
    isAppStyleMd() -> ShapesMd.card
    else -> ShapesV3.card
}

fun lookGroupedRadius(): androidx.compose.ui.unit.Dp = when {
    isAppStyleLiquid() -> ShapesLiquid.card
    isAppStyleApple() -> ShapesApple.grouped
    isAppStyleMd() -> ShapesMd.card
    else -> ShapesV3.card
}

fun lookSheetRadius(): androidx.compose.ui.unit.Dp = when {
    isAppStyleLiquid() -> ShapesLiquid.sheet
    isAppStyleApple() -> ShapesApple.sheet
    isAppStyleMd() -> ShapesMd.sheet
    else -> ShapesV3.sheet
}
