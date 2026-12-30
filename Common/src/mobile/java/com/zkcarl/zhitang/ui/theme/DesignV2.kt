@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.zkcarl.zhitang.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zkcarl.zhitang.R

/**
 * Design V2 — Atelier (rewrite).
 *
 * Premium clinic: luminous ink surfaces, sapphire interaction, glass-ready
 * overlay steps. Glucose band colours stay in [com.zkcarl.zhitang.GlucoseRangeColors]
 * — never paint hypo/hyper with brand sapphire.
 *
 * 1. Hierarchy from type + surface steps, not loud colour blocks.
 * 2. Cards may lift slightly; floating chrome uses [GlassTokens].
 * 3. Spatial motion may overshoot ([ExpressiveMotion]); effects do not.
 */

/**
 * App look. Only [V3] is active; [V1]/[V2] remain for prefs migration / compile compatibility
 * and resolve to V3 tokens via [DesignV2].
 */
enum class AppStyle { V1, V2, V3, MD, APPLE, LIQUID }

val LocalAppStyle = staticCompositionLocalOf { AppStyle.V3 }

val LocalAppStyleCurrent: AppStyle
    @Composable
    @ReadOnlyComposable
    get() = LocalAppStyle.current

// -----------------------------------------------------------------------------
// Palette — deep ink / luminous stone + sapphire (not purple, not terracotta)
// -----------------------------------------------------------------------------

class AppTokensV2 private constructor() {
    companion object {
        // Dark — gallery ink
        val bgDark = Color(0xFF07080C)
        val surface1Dark = Color(0xFF0E1016)
        val surface2Dark = Color(0xFF161A24)
        val overlayDark = Color(0xFF1E2433)
        val glassDark = Color(0xCC1A2030)
        val hairlineDark = Color(0x28FFFFFF)
        val textPrimaryDark = Color(0xFFF5F7FB)
        val textSecondaryDark = Color(0xFFA7B0C0)
        val textTertiaryDark = Color(0xFF6F788A)
        val accentDark = Color(0xFF7AA2FF)
        val onAccentDark = Color(0xFF061018)
        val accentWashDark = Color(0xFF152038)
        val accentFillLight = Color(0xFF2F6BFF)

        // Light — cool luminous stone (not cream)
        val bgLight = Color(0xFFEEF1F6)
        val surface1Light = Color(0xFFFAFBFD)
        val surface2Light = Color(0xFFE4E9F2)
        val overlayLight = Color(0xFFFFFFFF)
        val glassLight = Color(0xB8F7F9FC)
        val hairlineLight = Color(0x1A0A1220)
        val textPrimaryLight = Color(0xFF0C1018)
        val textSecondaryLight = Color(0xFF4E5668)
        val textTertiaryLight = Color(0xFF7A8496)
        val accentLight = Color(0xFF1A4DE0)
        val onAccentLight = Color(0xFFFFFFFF)
        val accentWashLight = Color(0xFFE4ECFF)

        // Soft luxury tertiary (teal success chrome — not glucose digits)
        val luxTeal = Color(0xFF1FA887)
        val luxTealDark = Color(0xFF3DDBB0)
        val luxTealWash = Color(0xFFE3F6F0)
        val luxTealWashDark = Color(0xFF0F2A24)

        // Clinical status (digits / alerts only)
        val statusLow = Color(0xFF3E63DD)
        val statusLowDark = Color(0xFF7B96F0)
        val statusHigh = Color(0xFFE5484D)
        val statusHighDark = Color(0xFFFF7A7E)
        val statusTarget = Color(0xFF1FA887)
        val statusTargetDark = Color(0xFF3DDBB0)

        val scrimSheet = Color(0x66000000)
        val scrimSheetLight = Color(0x330A1220)
    }
}

class StatusColorsV2 private constructor() {
    companion object {
        val low: Color get() = AppTokensV2.statusLow
        val high: Color get() = AppTokensV2.statusHigh
        val target: Color get() = AppTokensV2.statusTarget
    }
}

// -----------------------------------------------------------------------------
// ColorScheme — richer ladder so glass / paper can stack
// -----------------------------------------------------------------------------

class ColorSchemeV2 private constructor() {
    companion object {
        val dark: ColorScheme = darkColorScheme(
            primary = AppTokensV2.accentDark,
            onPrimary = AppTokensV2.onAccentDark,
            primaryContainer = AppTokensV2.accentWashDark,
            onPrimaryContainer = AppTokensV2.accentDark,
            inversePrimary = AppTokensV2.accentFillLight,
            secondary = AppTokensV2.textSecondaryDark,
            onSecondary = AppTokensV2.bgDark,
            secondaryContainer = AppTokensV2.surface2Dark,
            onSecondaryContainer = AppTokensV2.textPrimaryDark,
            tertiary = AppTokensV2.luxTealDark,
            onTertiary = AppTokensV2.onAccentDark,
            tertiaryContainer = AppTokensV2.luxTealWashDark,
            onTertiaryContainer = AppTokensV2.luxTealDark,
            background = AppTokensV2.bgDark,
            onBackground = AppTokensV2.textPrimaryDark,
            surface = AppTokensV2.bgDark,
            onSurface = AppTokensV2.textPrimaryDark,
            surfaceVariant = AppTokensV2.surface2Dark,
            onSurfaceVariant = AppTokensV2.textSecondaryDark,
            surfaceTint = Color.Transparent,
            inverseSurface = AppTokensV2.textPrimaryDark,
            inverseOnSurface = AppTokensV2.bgDark,
            error = AppTokensV2.statusHighDark,
            onError = AppTokensV2.onAccentDark,
            errorContainer = Color(0xFF3A1C20),
            onErrorContainer = AppTokensV2.statusHighDark,
            outline = AppTokensV2.hairlineDark,
            outlineVariant = Color(0x14FFFFFF),
            scrim = Color(0xFF000000),
            surfaceBright = AppTokensV2.overlayDark,
            surfaceDim = AppTokensV2.bgDark,
            surfaceContainerLowest = AppTokensV2.surface1Dark,
            surfaceContainerLow = AppTokensV2.surface1Dark,
            surfaceContainer = AppTokensV2.surface2Dark,
            surfaceContainerHigh = AppTokensV2.overlayDark,
            surfaceContainerHighest = Color(0xFF262C3C),
        )

        val light: ColorScheme = lightColorScheme(
            primary = AppTokensV2.accentFillLight,
            onPrimary = AppTokensV2.onAccentLight,
            primaryContainer = AppTokensV2.accentWashLight,
            onPrimaryContainer = AppTokensV2.accentLight,
            inversePrimary = AppTokensV2.accentDark,
            secondary = AppTokensV2.textSecondaryLight,
            onSecondary = AppTokensV2.bgLight,
            secondaryContainer = AppTokensV2.surface2Light,
            onSecondaryContainer = AppTokensV2.textPrimaryLight,
            tertiary = AppTokensV2.luxTeal,
            onTertiary = Color(0xFFFFFFFF),
            tertiaryContainer = AppTokensV2.luxTealWash,
            onTertiaryContainer = Color(0xFF0A3D32),
            background = AppTokensV2.bgLight,
            onBackground = AppTokensV2.textPrimaryLight,
            surface = AppTokensV2.bgLight,
            onSurface = AppTokensV2.textPrimaryLight,
            surfaceVariant = AppTokensV2.surface2Light,
            onSurfaceVariant = AppTokensV2.textSecondaryLight,
            surfaceTint = Color.Transparent,
            inverseSurface = AppTokensV2.textPrimaryLight,
            inverseOnSurface = AppTokensV2.bgLight,
            error = AppTokensV2.statusHigh,
            onError = Color(0xFFFFFFFF),
            errorContainer = Color(0xFFFFEBEE),
            onErrorContainer = Color(0xFF5C1A1E),
            outline = AppTokensV2.hairlineLight,
            outlineVariant = Color(0x140A1220),
            scrim = Color(0xFF000000),
            surfaceBright = AppTokensV2.surface1Light,
            surfaceDim = AppTokensV2.surface2Light,
            surfaceContainerLowest = AppTokensV2.overlayLight,
            surfaceContainerLow = AppTokensV2.surface1Light,
            surfaceContainer = AppTokensV2.surface1Light,
            surfaceContainerHigh = AppTokensV2.surface2Light,
            surfaceContainerHighest = Color(0xFFD8DEEA),
        )

        fun scheme(darkTheme: Boolean): ColorScheme = if (darkTheme) dark else light
    }
}

// -----------------------------------------------------------------------------
// Typography — larger hero, tighter display tracking
// -----------------------------------------------------------------------------

private const val TabularFiguresV2 = "tnum, lnum"

private val InterWeightsV2 = intArrayOf(100, 200, 300, 400, 500, 600, 700)

private fun interV2(opsz: Float): FontFamily = try {
    FontFamily(
        InterWeightsV2.map { w ->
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
    android.util.Log.w("DesignV2", "Inter variable fallback", th)
    FontFamily(Font(R.font.inter_var))
}

private val InterDisplayV2 = interV2(36f)
private val InterTextV2 = interV2(18f)

class TypographyV2 private constructor() {
    companion object {
        /** Home glucose hero only. */
        val heroGlucose: TextStyle = TextStyle(
            fontFamily = InterDisplayV2,
            fontWeight = FontWeight.SemiBold,
            fontSize = 64.sp,
            lineHeight = (64f * 1.05f).sp,
            letterSpacing = (-1.6).sp,
            fontFeatureSettings = TabularFiguresV2,
        )

        val display: TextStyle = TextStyle(
            fontFamily = InterDisplayV2,
            fontWeight = FontWeight.Medium,
            fontSize = 36.sp,
            lineHeight = (36f * 1.12f).sp,
            letterSpacing = (-0.6).sp,
            fontFeatureSettings = TabularFiguresV2,
        )

        val title: TextStyle = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            lineHeight = (20f * 1.28f).sp,
            letterSpacing = 0.sp,
        )

        val body: TextStyle = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = (15f * 1.48f).sp,
            letterSpacing = 0.sp,
        )

        val caption: TextStyle = TextStyle(
            fontFamily = InterTextV2,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = (12f * 1.35f).sp,
            letterSpacing = (12f * 0.04f).sp,
            fontFeatureSettings = TabularFiguresV2,
        )

        val material: Typography = Typography(
            displayLarge = heroGlucose,
            displayMedium = display,
            displaySmall = display.copy(fontSize = 28.sp, lineHeight = (28f * 1.14f).sp),
            headlineLarge = title.copy(fontSize = 24.sp, lineHeight = (24f * 1.25f).sp),
            headlineMedium = title,
            headlineSmall = title.copy(fontSize = 18.sp, lineHeight = (18f * 1.28f).sp),
            titleLarge = title,
            titleMedium = body.copy(fontWeight = FontWeight.Medium, fontSize = 15.sp),
            titleSmall = body.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = (14f * 1.35f).sp),
            bodyLarge = body.copy(fontSize = 16.sp, lineHeight = (16f * 1.48f).sp),
            bodyMedium = body,
            bodySmall = caption.copy(letterSpacing = 0.sp, fontFamily = AppUiFontFamily, fontWeight = FontWeight.Normal),
            labelLarge = body.copy(fontWeight = FontWeight.Medium, fontSize = 14.sp),
            labelMedium = caption.copy(letterSpacing = (12f * 0.02f).sp),
            labelSmall = caption,
        )
    }
}

// -----------------------------------------------------------------------------
// Shapes — softer premium radii (still not pills)
// -----------------------------------------------------------------------------

class ShapesV2 private constructor() {
    companion object {
        val control = 12.dp
        val card = 20.dp
        val sheet = 32.dp

        val controlShape = RoundedCornerShape(control)
        val cardShape = RoundedCornerShape(card)
        val sheetShape = RoundedCornerShape(sheet)

        val material: Shapes = Shapes(
            extraSmall = controlShape,
            small = controlShape,
            medium = cardShape,
            large = cardShape,
            extraLarge = sheetShape,
        )
    }
}

class SpaceV2 private constructor() {
    companion object {
        val xs = 4.dp
        val sm = 8.dp
        val gutter = 20.dp
        val section = 36.dp

        val page = gutter
        val row = sm
        val tile = sm
    }
}

class ElevationV2 private constructor() {
    companion object {
        val none: Dp = 0.dp
        /** Soft paper lift — reads as depth without Material mud. */
        val card: Dp = 2.dp
        val sheet: Dp = 12.dp
    }
}

class MotionV2 private constructor() {
    companion object {
        val enterMs = 240
        val layoutMs = 300
        val pressMs = 70
        val heroDigitMs = 420
        val chartCrossfadeMs = 280

        val easing = FastOutSlowInEasing

        fun <T> enter() = tween<T>(durationMillis = enterMs, easing = easing)
        fun <T> layout() = tween<T>(durationMillis = layoutMs, easing = easing)
        fun <T> press() = tween<T>(durationMillis = pressMs, easing = easing)
        fun <T> heroDigit() = tween<T>(durationMillis = heroDigitMs, easing = easing)
        fun <T> chartCrossfade() = tween<T>(durationMillis = chartCrossfadeMs, easing = easing)
    }
}

class ChartV2 private constructor() {
    companion object {
        val lineWidth = 1.75.dp
        val gridAlpha = 0.07f
        val fillTopAlpha = 0.12f
        val fillBottomAlpha = 0f
        val tooltipRadius = 14.dp
    }
}

/**
 * Active theme resolver. [AppStyle.MD] is the Oura-paper look;
 * [AppStyle.APPLE] is the Apple parchment look; [AppStyle.LIQUID] is liquid glass;
 * every other value resolves to V3.
 */
object DesignV2 {
    fun colorScheme(darkTheme: Boolean, style: AppStyle = AppStyle.V3): ColorScheme = when (style) {
        AppStyle.MD -> ColorSchemeMd.scheme(darkTheme)
        AppStyle.APPLE -> ColorSchemeApple.scheme(darkTheme)
        AppStyle.LIQUID -> ColorSchemeLiquid.scheme(darkTheme)
        else -> ColorSchemeV3.scheme(darkTheme)
    }

    fun typography(style: AppStyle = AppStyle.V3): Typography = when (style) {
        AppStyle.MD -> TypographyMd.material
        AppStyle.APPLE -> TypographyApple.material
        AppStyle.LIQUID -> TypographyLiquid
        else -> TypographyV3.material
    }

    fun shapes(style: AppStyle = AppStyle.V3): Shapes = when (style) {
        AppStyle.MD -> ShapesMd.material
        AppStyle.APPLE -> ShapesApple.material
        AppStyle.LIQUID -> ShapesLiquid.material
        else -> ShapesV3.material
    }
}
