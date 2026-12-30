@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package com.zkcarl.zhitang.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.ui.isAppInDarkTheme

/**
 * Liquid glass look: translucent panes, specular rims, atmospheric canvas.
 * V3 light cards are opaque white; this look keeps the fill see-through so the field reads as glass.
 */
fun isAppStyleLiquid(): Boolean = AppLookRuntime.style == AppStyle.LIQUID

fun isGlassLook(): Boolean = !isQuietLook()

/** Page fill: liquid leaves the atmospheric canvas visible; other looks stay opaque. */
fun lookPageFill(fallback: Color): Color =
    if (isAppStyleLiquid()) Color.Transparent else fallback

object AppTokensLiquid {
    val canvasLight = Color(0xFFD4E0F0)
    val canvasDark = Color(0xFF05070C)
    val fieldLightA = Color(0xFFB9D4F5)
    val fieldLightB = Color(0xFFE8D7F2)
    val fieldLightC = Color(0xFFC9E8E2)
    val fieldDarkA = Color(0xFF163056)
    val fieldDarkB = Color(0xFF2A1840)
    val fieldDarkC = Color(0xFF0E2A28)

    val surfaceLight = Color(0x99FFFFFF)
    val surfaceDark = Color(0x66202838)
    val wellLight = Color(0x66FFFFFF)
    val wellDark = Color(0x4D1A2436)
    val overlayLight = Color(0xB8FFFFFF)
    val overlayDark = Color(0x80243048)

    val inkLight = Color(0xFF101826)
    val inkDark = Color(0xFFF4F7FC)
    val stoneLight = Color(0xFF3D4C63)
    val stoneDark = Color(0xFFB7C3D6)
    val ashLight = Color(0xFF5C6B80)
    val ashDark = Color(0xFF8B97AA)

    val actionLight = Color(0xFF2F6BFF)
    val actionDark = Color(0xFF9EC4FF)
    val onAction = Color(0xFFFFFFFF)
    val actionWashLight = Color(0x663D7EFF)
    val actionWashDark = Color(0x403D7EFF)

    val hairlineLight = Color(0xCCFFFFFF)
    val hairlineDark = Color(0x73FFFFFF)
    val errorLight = Color(0xFFC93A3F)
    val errorDark = Color(0xFFFF8588)
}

object ColorSchemeLiquid {
    val dark: ColorScheme = darkColorScheme(
        primary = AppTokensLiquid.actionDark,
        onPrimary = AppTokensLiquid.canvasDark,
        primaryContainer = AppTokensLiquid.actionWashDark,
        onPrimaryContainer = AppTokensLiquid.actionDark,
        inversePrimary = AppTokensLiquid.actionLight,
        secondary = AppTokensLiquid.stoneDark,
        onSecondary = AppTokensLiquid.canvasDark,
        secondaryContainer = AppTokensLiquid.wellDark,
        onSecondaryContainer = AppTokensLiquid.inkDark,
        tertiary = AppTokensV3.statusTargetDark,
        onTertiary = AppTokensLiquid.canvasDark,
        tertiaryContainer = Color(0xFF1A2A22),
        onTertiaryContainer = AppTokensV3.statusTargetDark,
        background = AppTokensLiquid.canvasDark,
        onBackground = AppTokensLiquid.inkDark,
        surface = AppTokensLiquid.canvasDark,
        onSurface = AppTokensLiquid.inkDark,
        surfaceVariant = AppTokensLiquid.wellDark,
        onSurfaceVariant = AppTokensLiquid.stoneDark,
        surfaceTint = Color.Transparent,
        inverseSurface = AppTokensLiquid.inkDark,
        inverseOnSurface = AppTokensLiquid.canvasDark,
        error = AppTokensLiquid.errorDark,
        onError = AppTokensLiquid.canvasDark,
        errorContainer = Color(0xFF3A1C18),
        onErrorContainer = AppTokensLiquid.errorDark,
        outline = AppTokensLiquid.hairlineDark,
        outlineVariant = Color(0x33FFFFFF),
        scrim = Color(0xFF000000),
        surfaceBright = AppTokensLiquid.overlayDark,
        surfaceDim = AppTokensLiquid.canvasDark,
        surfaceContainerLowest = AppTokensLiquid.surfaceDark,
        surfaceContainerLow = AppTokensLiquid.surfaceDark,
        surfaceContainer = AppTokensLiquid.wellDark,
        surfaceContainerHigh = AppTokensLiquid.overlayDark,
        surfaceContainerHighest = Color(0x66323B4C),
    )

    val light: ColorScheme = lightColorScheme(
        primary = AppTokensLiquid.actionLight,
        onPrimary = AppTokensLiquid.onAction,
        primaryContainer = Color(0xFFD6E4FF),
        onPrimaryContainer = Color(0xFF163A8A),
        inversePrimary = AppTokensLiquid.actionDark,
        secondary = AppTokensLiquid.stoneLight,
        onSecondary = AppTokensLiquid.onAction,
        secondaryContainer = AppTokensLiquid.wellLight,
        onSecondaryContainer = AppTokensLiquid.inkLight,
        tertiary = AppTokensV3.statusTarget,
        onTertiary = AppTokensLiquid.onAction,
        tertiaryContainer = Color(0xFFE3F6F0),
        onTertiaryContainer = Color(0xFF0A3D32),
        background = AppTokensLiquid.canvasLight,
        onBackground = AppTokensLiquid.inkLight,
        surface = AppTokensLiquid.canvasLight,
        onSurface = AppTokensLiquid.inkLight,
        surfaceVariant = AppTokensLiquid.wellLight,
        onSurfaceVariant = AppTokensLiquid.stoneLight,
        surfaceTint = Color.Transparent,
        inverseSurface = AppTokensLiquid.inkLight,
        inverseOnSurface = AppTokensLiquid.canvasLight,
        error = AppTokensLiquid.errorLight,
        onError = AppTokensLiquid.onAction,
        errorContainer = Color(0xFFFFEBEE),
        onErrorContainer = Color(0xFF5C1A1E),
        outline = Color(0x66FFFFFF),
        outlineVariant = Color(0x33FFFFFF),
        scrim = Color(0xFF000000),
        surfaceBright = AppTokensLiquid.overlayLight,
        surfaceDim = AppTokensLiquid.wellLight,
        surfaceContainerLowest = AppTokensLiquid.overlayLight,
        surfaceContainerLow = AppTokensLiquid.surfaceLight,
        surfaceContainer = AppTokensLiquid.surfaceLight,
        surfaceContainerHigh = AppTokensLiquid.wellLight,
        surfaceContainerHighest = Color(0x80FFFFFF),
    )

    fun scheme(darkTheme: Boolean): ColorScheme = if (darkTheme) dark else light
}

object ShapesLiquid {
    val control = 999.dp
    val card = 28.dp
    val sheet = 36.dp

    val material: Shapes = Shapes(
        extraSmall = RoundedCornerShape(12.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(card),
        large = RoundedCornerShape(card),
        extraLarge = RoundedCornerShape(sheet),
    )
}

val TypographyLiquid: Typography = TypographyV3.material

/** Soft colour field so translucent panes have something to refract. */
fun Modifier.liquidAtmosphere(): Modifier = composed {
    if (!isAppStyleLiquid()) return@composed this
    val dark = isAppInDarkTheme()
    val a = if (dark) AppTokensLiquid.fieldDarkA else AppTokensLiquid.fieldLightA
    val b = if (dark) AppTokensLiquid.fieldDarkB else AppTokensLiquid.fieldLightB
    val c = if (dark) AppTokensLiquid.fieldDarkC else AppTokensLiquid.fieldLightC
    val base = if (dark) AppTokensLiquid.canvasDark else AppTokensLiquid.canvasLight
    this
        .background(base)
        .drawBehind {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(a.copy(alpha = if (dark) 0.55f else 0.70f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.08f),
                    radius = size.minDimension * 0.95f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(b.copy(alpha = if (dark) 0.42f else 0.55f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.22f),
                    radius = size.minDimension * 0.85f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(c.copy(alpha = if (dark) 0.38f else 0.48f), Color.Transparent),
                    center = Offset(size.width * 0.45f, size.height * 0.88f),
                    radius = size.minDimension * 0.90f,
                ),
            )
        }
}
