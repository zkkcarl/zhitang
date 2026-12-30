@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.zkcarl.zhitang.ui.theme

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.ui.isAppInDarkTheme

/**
 * Design V3 — glass feel (see docs/design/v3-spec.md).
 *
 * Sole app look as of 1.2.75+; [AppStyle.V2] is retired and no longer selectable.
 */

// -----------------------------------------------------------------------------
// Palette — page field + glass chrome (status colours for digits only)
// -----------------------------------------------------------------------------

object AppTokensV3 {
    // Night field — deeper canvas, stepped elevation, cooler ice accent.
    val bgDark = Color(0xFF07090D)
    val bgLight = Color(0xFFF6F8FB)
    val surface1Dark = Color(0xFF12161E)
    val surface1Light = Color(0xFFFFFFFF)
    val surface2Dark = Color(0xFF1A2030)
    val surface2Light = Color(0xFFEEF2F6)
    val overlayDark = Color(0xFF242C3C)
    val overlayLight = Color(0xFFFFFFFF)

    val textPrimaryDark = Color(0xFFF3F6FB)
    val textPrimaryLight = Color(0xFF1B2430)
    val textSecondaryDark = Color(0xFFB4BCCB)
    val textSecondaryLight = Color(0xFF5B6778)
    val textTertiaryDark = Color(0xFF8A93A3)
    val textTertiaryLight = Color(0xFF6B7280)

    // One accent — light uses a low-saturation blue so chrome stays quiet.
    val accentDark = Color(0xFF8FBAFF)
    val accentLight = Color(0xFF4E73A8)
    val onAccent = Color(0xFFFFFFFF)
    val accentWashDark = Color(0xFF122033)
    val accentWashLight = Color(0xFFE7EEF6)

    // Status — digits / chart only
    val statusLow = Color(0xFF3E63DD)
    val statusLowDark = Color(0xFF8AA4F5)
    val statusHigh = Color(0xFFC93A3F)
    val statusHighDark = Color(0xFFFF8588)
    val statusTarget = Color(0xFF0E7C63)
    val statusTargetDark = Color(0xFF4AE0B8)

    val hairlineDark = Color(0x3DFFFFFF)
    val hairlineLight = Color(0x1A2E4058)
    val scrim = Color(0x66000000)
}

object ColorSchemeV3 {
    val dark: ColorScheme = darkColorScheme(
        primary = AppTokensV3.accentDark,
        onPrimary = AppTokensV3.bgDark,
        primaryContainer = AppTokensV3.accentWashDark,
        onPrimaryContainer = AppTokensV3.accentDark,
        inversePrimary = AppTokensV3.accentLight,
        secondary = AppTokensV3.textSecondaryDark,
        onSecondary = AppTokensV3.bgDark,
        secondaryContainer = AppTokensV3.surface2Dark,
        onSecondaryContainer = AppTokensV3.textPrimaryDark,
        tertiary = AppTokensV3.statusTargetDark,
        onTertiary = AppTokensV3.bgDark,
        tertiaryContainer = Color(0xFF102820),
        onTertiaryContainer = AppTokensV3.statusTargetDark,
        background = AppTokensV3.bgDark,
        onBackground = AppTokensV3.textPrimaryDark,
        surface = AppTokensV3.bgDark,
        onSurface = AppTokensV3.textPrimaryDark,
        surfaceVariant = AppTokensV3.surface2Dark,
        onSurfaceVariant = AppTokensV3.textSecondaryDark,
        surfaceTint = Color.Transparent,
        inverseSurface = AppTokensV3.textPrimaryDark,
        inverseOnSurface = AppTokensV3.bgDark,
        error = AppTokensV3.statusHighDark,
        onError = AppTokensV3.bgDark,
        errorContainer = Color(0xFF3A1A1E),
        onErrorContainer = AppTokensV3.statusHighDark,
        outline = AppTokensV3.hairlineDark,
        outlineVariant = Color(0x18FFFFFF),
        scrim = Color(0xFF000000),
        surfaceBright = AppTokensV3.overlayDark,
        surfaceDim = AppTokensV3.bgDark,
        surfaceContainerLowest = AppTokensV3.surface1Dark,
        surfaceContainerLow = AppTokensV3.surface1Dark,
        surfaceContainer = AppTokensV3.surface2Dark,
        surfaceContainerHigh = AppTokensV3.overlayDark,
        surfaceContainerHighest = Color(0xFF323B4C),
    )

    val light: ColorScheme = lightColorScheme(
        primary = AppTokensV3.accentLight,
        onPrimary = AppTokensV3.onAccent,
        primaryContainer = AppTokensV3.accentWashLight,
        onPrimaryContainer = Color(0xFF34557E),
        inversePrimary = AppTokensV3.accentDark,
        secondary = AppTokensV3.textSecondaryLight,
        onSecondary = AppTokensV3.bgLight,
        secondaryContainer = AppTokensV3.surface2Light,
        onSecondaryContainer = AppTokensV3.textPrimaryLight,
        tertiary = AppTokensV3.statusTarget,
        onTertiary = AppTokensV3.onAccent,
        tertiaryContainer = Color(0xFFE3F6F0),
        onTertiaryContainer = Color(0xFF0A3D32),
        background = AppTokensV3.bgLight,
        onBackground = AppTokensV3.textPrimaryLight,
        surface = AppTokensV3.bgLight,
        onSurface = AppTokensV3.textPrimaryLight,
        surfaceVariant = AppTokensV3.surface2Light,
        onSurfaceVariant = AppTokensV3.textSecondaryLight,
        surfaceTint = Color.Transparent,
        inverseSurface = AppTokensV3.textPrimaryLight,
        inverseOnSurface = AppTokensV3.bgLight,
        error = AppTokensV3.statusHigh,
        onError = AppTokensV3.onAccent,
        errorContainer = Color(0xFFFFEBEE),
        onErrorContainer = Color(0xFF5C1A1E),
        outline = AppTokensV3.hairlineLight,
        outlineVariant = Color(0x143C3C43),
        scrim = Color(0xFF000000),
        surfaceBright = AppTokensV3.surface1Light,
        surfaceDim = AppTokensV3.surface2Light,
        surfaceContainerLowest = AppTokensV3.overlayLight,
        surfaceContainerLow = AppTokensV3.surface1Light,
        surfaceContainer = AppTokensV3.surface1Light,
        surfaceContainerHigh = AppTokensV3.surface2Light,
        surfaceContainerHighest = Color(0xFFE2E8F0),
    )

    fun scheme(darkTheme: Boolean): ColorScheme = if (darkTheme) dark else light
}

// -----------------------------------------------------------------------------
// Type — 44 / 34 / 28 / 22 / 17 / 15 / 13 / 11 (no CJK negative tracking)
// -----------------------------------------------------------------------------

private const val Tabular = "tnum, lnum"
private val InterWeights = intArrayOf(100, 200, 300, 400, 500, 600, 700)

private fun interV3(opsz: Float): FontFamily = try {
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
    android.util.Log.w("DesignV3", "Inter fallback", th)
    FontFamily(Font(R.font.inter_var))
}

private val InterDisplay = interV3(36f)
private val InterText = interV3(18f)

object TypographyV3 {
    val hero: TextStyle = TextStyle(
        fontFamily = InterDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 60.sp,
        lineHeight = (60f * 1.05f).sp,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = Tabular,
    )

    val material: Typography = Typography(
        displayLarge = hero,
        displayMedium = TextStyle(
            fontFamily = InterDisplay,
            fontWeight = FontWeight.Bold,
            fontSize = 34.sp,
            lineHeight = (34f * 1.12f).sp,
            letterSpacing = 0.sp,
            fontFeatureSettings = Tabular,
        ),
        displaySmall = TextStyle(
            fontFamily = InterDisplay,
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            lineHeight = (28f * 1.14f).sp,
            fontFeatureSettings = Tabular,
        ),
        headlineLarge = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = (22f * 1.27f).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = (17f * 1.29f).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = (17f * 1.29f).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 17.sp,
            lineHeight = (17f * 1.29f).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = (15f * 1.33f).sp,
        ),
        titleSmall = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = (13f * 1.38f).sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            lineHeight = (17f * 1.29f).sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = (15f * 1.33f).sp,
        ),
        bodySmall = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = (13f * 1.38f).sp,
        ),
        labelLarge = TextStyle(
            fontFamily = AppUiFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = (15f * 1.33f).sp,
        ),
        labelMedium = TextStyle(
            fontFamily = InterText,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = (13f * 1.38f).sp,
            fontFeatureSettings = Tabular,
        ),
        labelSmall = TextStyle(
            fontFamily = InterText,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 13.sp,
            fontFeatureSettings = Tabular,
        ),
    )
}

// -----------------------------------------------------------------------------
// Shapes / space / motion — only four radii
// -----------------------------------------------------------------------------

object ShapesV3 {
    val control = 12.dp
    val card = 20.dp
    val sheet = 32.dp

    val material: Shapes = Shapes(
        extraSmall = RoundedCornerShape(control),
        small = RoundedCornerShape(control),
        medium = RoundedCornerShape(card),
        large = RoundedCornerShape(card),
        extraLarge = RoundedCornerShape(sheet),
    )
}

object SpaceV3 {
    val xs = 4.dp
    val sm = 8.dp
    val gutter = 20.dp
    val section = 32.dp
    val cardPad = 16.dp
}

object MotionV3 {
    fun <T> spatial(): SpringSpec<T> =
        spring(dampingRatio = 0.82f, stiffness = 340f)

    /** Sheet / dialog present — slightly softer than page spatial (spec 0.78–0.86). */
    fun <T> sheetPresent(): SpringSpec<T> =
        spring(dampingRatio = 0.80f, stiffness = 300f)

    fun <T> press(): SpringSpec<T> =
        spring(dampingRatio = 0.86f, stiffness = 420f)

    fun <T> playful(): SpringSpec<T> =
        spring(dampingRatio = 0.76f, stiffness = 280f)

    val digitCrossfadeMs = 400
    val pressScale = 0.95f
}

object ElevationV3 {
    val none: Dp = 0.dp
}

/**
 * Soft lift for light paper cards. Dark theme stays flat.
 * Place before clip so the shadow is not cut off.
 */
fun Modifier.v3LightCardLift(shape: Shape): Modifier = composed {
    if (isAppInDarkTheme() || isAppStyleApple() || isAppStyleLiquid()) this
    else this.shadow(
        elevation = if (isAppStyleMd()) 3.dp else 6.dp,
        shape = shape,
        clip = false,
        ambientColor = if (isAppStyleMd()) Color(0x141C1B1A) else Color(0x141B2430),
        spotColor = if (isAppStyleMd()) Color(0x144A4741) else Color(0x143E5470),
    )
}

/**
 * Floating journal / overlay pills — denser rim + brighter sheen so they read as
 * glass over a busy chart (Popup cannot share the page Haze source).
 */
fun Modifier.v3FloatingGlass(
    shape: Shape = RoundedCornerShape(ShapesV3.card),
): Modifier = composed {
    val dark = isAppInDarkTheme()
    val quiet = isQuietLook()
    val liquid = isAppStyleLiquid()
    val fill = when {
        quiet -> lookSurface(dark)
        liquid && dark -> AppTokensLiquid.overlayDark
        liquid -> AppTokensLiquid.overlayLight
        dark -> AppTokensV3.surface2Dark.copy(alpha = 0.80f)
        else -> AppTokensV3.surface1Light
    }
    val sheen = when {
        quiet -> Color.Transparent
        liquid && dark -> Color(0x88FFFFFF)
        liquid -> Color(0x99FFFFFF)
        dark -> Color(0x66FFFFFF)
        else -> Color(0x33FFFFFF)
    }
    val rim = when {
        quiet && isAppStyleApple() && dark -> AppTokensApple.hairlineDark
        quiet && isAppStyleApple() -> AppTokensApple.hairlineLight
        quiet && dark -> AppTokensMd.hairlineDark
        quiet -> AppTokensMd.hairlineLight
        liquid && dark -> AppTokensLiquid.hairlineDark
        liquid -> AppTokensLiquid.hairlineLight
        dark -> Color(0x73FFFFFF)
        else -> AppTokensV3.hairlineLight
    }
    this
        .v3LightCardLift(shape)
        .clip(shape)
        .background(fill, shape)
        .then(
            if (quiet) {
                Modifier
            } else {
                Modifier.drawWithContent {
                    drawContent()
                    drawRect(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0f to sheen,
                                0.22f to Color.Transparent,
                                1f to Color.Transparent,
                            ),
                        ),
                    )
                }
            },
        )
        .border(width = 1.dp, color = rim, shape = shape)
}

/**
 * Card / tile frost — thin fill + strong top sheen. Scroll chrome uses
 * [v3ChromeBlur] (Haze) instead; sheets/dialogs use [rememberV3WindowBackdropBlur].
 *
 * When [LocalV3GlassElevated] is true (pushed [com.zkcarl.zhitang.ui.components.AppScaffold]
 * screens), fill alpha rises from ~0.72/0.70 to ~0.88/0.90 so busy backdrops stay readable
 * without going fully solid.
 */
fun Modifier.v3GlassChrome(
    shape: Shape = RoundedCornerShape(0.dp),
    // Recent readings paint opaque row fills. A sheen drawn after the rows
    // washes the top row's time and values; leave that sheen under the rows.
    sheenOverContent: Boolean = true,
): Modifier = composed {
    val dark = isAppInDarkTheme()
    val elevated = LocalV3GlassElevated.current
    val quiet = isQuietLook()
    val liquid = isAppStyleLiquid()
    val wash = when {
        quiet -> Color.Transparent
        liquid && elevated && dark -> Color(0x33101828)
        liquid && elevated -> Color(0x33FFFFFF)
        liquid && dark -> Color(0x22101828)
        liquid -> Color(0x28FFFFFF)
        elevated && dark -> AppTokensV3.bgDark.copy(alpha = 0.30f)
        elevated -> Color(0x22FFFFFF)
        dark -> AppTokensV3.bgDark.copy(alpha = 0.19f)
        else -> Color(0x14FFFFFF)
    }
    // Light cards sit opaque white with a soft lift; dark cards keep frost.
    // Liquid keeps both themes see-through so the colour field refracts through the pane.
    val fillSolid = when {
        quiet -> lookSurface(dark)
        liquid && elevated && dark -> AppTokensLiquid.overlayDark
        liquid && elevated -> AppTokensLiquid.overlayLight
        liquid -> lookSurface(dark)
        elevated && dark -> AppTokensV3.surface1Dark.copy(alpha = 0.88f)
        elevated -> AppTokensV3.surface1Light
        dark -> AppTokensV3.surface1Dark.copy(alpha = 0.72f)
        else -> AppTokensV3.surface1Light
    }
    val sheen = when {
        quiet -> Color.Transparent
        liquid && elevated && dark -> Color(0x77FFFFFF)
        liquid && elevated -> Color(0x66FFFFFF)
        liquid && dark -> Color(0x80FFFFFF)
        liquid -> Color(0xB3FFFFFF)
        elevated && dark -> Color(0x55FFFFFF)
        elevated -> Color(0x28FFFFFF)
        dark -> Color(0x66FFFFFF)
        else -> Color(0x22FFFFFF)
    }
    val rim = when {
        quiet && isAppStyleApple() && dark -> AppTokensApple.hairlineDark
        quiet && isAppStyleApple() -> AppTokensApple.hairlineLight
        quiet && dark -> AppTokensMd.hairlineDark
        quiet -> AppTokensMd.hairlineLight
        liquid && dark -> AppTokensLiquid.hairlineDark
        liquid -> AppTokensLiquid.hairlineLight
        dark -> Color(0x55FFFFFF)
        else -> AppTokensV3.hairlineLight
    }
    val sheenBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to sheen,
            0.08f to wash,
            0.42f to Color.Transparent,
            1f to Color.Transparent,
        ),
    )
    val frosted = this
        .v3LightCardLift(shape)
        .clip(shape)
        .background(fillSolid, shape)
    val withSheen = if (sheenOverContent) {
        frosted.drawWithContent {
            drawContent()
            drawRect(brush = sheenBrush)
        }
    } else {
        frosted.drawBehind {
            drawRect(brush = sheenBrush)
        }
    }
    withSheen.border(width = if (liquid) 1.dp else 0.5.dp, color = rim, shape = shape)
}

@Composable
@ReadOnlyComposable
fun isAppStyleV3(): Boolean =
    LocalAppStyle.current != AppStyle.MD &&
        LocalAppStyle.current != AppStyle.APPLE &&
        LocalAppStyle.current != AppStyle.LIQUID

/** Text color roles. Text must use one of these three levels; never apply alpha to text. */
@Composable
@ReadOnlyComposable
fun textPrimary(): Color = lookInk(isAppInDarkTheme())

@Composable
@ReadOnlyComposable
fun textSecondary(): Color = lookStone(isAppInDarkTheme())

@Composable
@ReadOnlyComposable
fun textTertiary(): Color {
    val dark = isAppInDarkTheme()
    return when {
        isAppStyleLiquid() -> if (dark) AppTokensLiquid.ashDark else AppTokensLiquid.ashLight
        isAppStyleApple() -> if (dark) AppTokensApple.ashDark else AppTokensApple.ashLight
        isAppStyleMd() -> if (dark) AppTokensMd.ashDark else AppTokensMd.ashLight
        else -> if (dark) AppTokensV3.textTertiaryDark else AppTokensV3.textTertiaryLight
    }
}

/** Grouped-list cell fill (secondarySystemGroupedBackground analogue). */
@Composable
@ReadOnlyComposable
fun v3GroupedCellColor(): Color = lookSurface()

/**
 * Modal sheet / dialog fill. When window backdrop blur is available (API 31+),
 * stay more open so the system blur reads through; otherwise keep near-opaque frost.
 */
@Composable
@ReadOnlyComposable
fun v3SheetContainerColor(): Color {
    val dark = isAppInDarkTheme()
    if (isQuietLook()) {
        return lookSurface(dark)
    }
    val open = supportsWindowBackdropBlur()
    if (isAppStyleLiquid()) {
        return when {
            dark && open -> AppTokensLiquid.overlayDark
            dark -> AppTokensLiquid.surfaceDark
            open -> AppTokensLiquid.overlayLight
            else -> Color(0xD9FFFFFF)
        }
    }
    return when {
        dark && open -> AppTokensV3.surface1Dark.copy(alpha = 0.72f)
        dark -> AppTokensV3.surface1Dark.copy(alpha = 0.95f)
        open -> Color(0xB8FFFFFF)
        else -> Color(0xF2FFFFFF)
    }
}

@Composable
@ReadOnlyComposable
fun v3SheetScrimColor(): Color = AppTokensV3.scrim

/**
 * Soft chart frost — top sheen + bottom fade over an already-drawn plot.
 * Not backdrop blur; one draw pass, no new objects in the draw lambda beyond the brush.
 */
fun Modifier.v3ChartFrostOverlay(): Modifier = composed {
    val dark = isAppInDarkTheme()
    if (isQuietLook()) return@composed this
    // Tighter bands — keep the plot middle clean; frost only kisses the edges.
    val topSheen = if (dark) Color(0x18FFFFFF) else Color(0x22FFFFFF)
    val bottomWash = if (dark) AppTokensV3.bgDark.copy(alpha = 0.30f) else Color(0x22F6F8FB)
    this.drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0f to topSheen,
                    0.08f to Color.Transparent,
                    0.90f to Color.Transparent,
                    1f to bottomWash,
                ),
            ),
        )
    }
}
