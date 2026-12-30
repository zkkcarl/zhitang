package com.zkcarl.zhitang.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.ui.isAppInDarkTheme
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.blur.materials.HazeMaterials
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * Shared Haze capture for V3 scroll-under chrome (main Tab + per-screen TopBar).
 * Null outside a [ProvideChromeHaze] / when style is not V3.
 */
val LocalChromeHaze = staticCompositionLocalOf<HazeState?> { null }

/** Bottom inset so list content clears the overlay Tab bar (0 when not overlaying). */
val LocalMainChromeBottomInset = staticCompositionLocalOf { 0.dp }

/**
 * True while inside an [com.zkcarl.zhitang.ui.components.AppScaffold] that already folded
 * [LocalMainChromeBottomInset] into its content [androidx.compose.foundation.layout.PaddingValues].
 * Floating toolbars should skip a second navigation-bar pad in that case.
 */
val LocalAppScaffoldAppliedChromeBottom = staticCompositionLocalOf { false }

/**
 * Denser frost for pushed / secondary screens (settings children, lists with TopBar).
 * Home chrome (Tab, dashboard tiles) stays on the open default so the field still breathes.
 * [com.zkcarl.zhitang.ui.components.AppScaffold] provides `true`.
 */
val LocalV3GlassElevated = staticCompositionLocalOf { false }

@Composable
fun ProvideChromeHaze(
    enabled: Boolean,
    bottomInset: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    if (!enabled) {
        CompositionLocalProvider(
            LocalChromeHaze provides null,
            LocalMainChromeBottomInset provides bottomInset,
            content = content,
        )
        return
    }
    val state = rememberHazeState()
    CompositionLocalProvider(
        LocalChromeHaze provides state,
        LocalMainChromeBottomInset provides bottomInset,
        content = content,
    )
}

/**
 * Scroll-under chrome material.
 *
 * - Default (home Tab): [HazeMaterials.ultraThin] tint ≈ **0.35** light / **0.55** dark.
 * - Elevated (secondary [LocalV3GlassElevated]): [HazeMaterials.regular] tint ≈ **0.73** /
 *   **0.80** — still glass, but foggy enough that busy list content stays readable.
 */
@Composable
fun rememberV3ChromeBlurStyle(
    elevated: Boolean = LocalV3GlassElevated.current,
): HazeBlurStyle {
    val dark = isAppInDarkTheme()
    val container = lookCanvas()
    val base = if (elevated) {
        HazeMaterials.regular(containerColor = container)
    } else {
        HazeMaterials.ultraThin(containerColor = container)
    }
    val liquid = isAppStyleLiquid()
    return remember(dark, elevated, liquid, base) {
        base.then {
            blurRadius(
                when {
                    liquid && elevated && dark -> 36.dp
                    liquid && elevated -> 40.dp
                    liquid && dark -> 32.dp
                    liquid -> 36.dp
                    elevated && dark -> 28.dp
                    elevated -> 32.dp
                    dark -> 24.dp
                    else -> 28.dp
                },
            )
            noiseFactor(if (dark) 0.08f else 0.05f)
        }
    }
}

/** Mark the scrolling page that chrome should sample. No-op when haze is absent. */
fun Modifier.v3ChromeSource(): Modifier = composed {
    val state = LocalChromeHaze.current ?: return@composed this
    this.hazeSource(state = state)
}

/**
 * True backdrop blur for Tab / TopBar. Falls back to fake frost when Haze
 * state is missing (non-V3 or outside provider). Elevated chrome also lays a light
 * wash under the blur so busy scroll-under content does not punch through.
 */
fun Modifier.v3ChromeBlur(
    shape: Shape = RoundedCornerShape(0.dp),
): Modifier = composed {
    val state = LocalChromeHaze.current
    if (state == null) {
        return@composed this.v3GlassChrome(shape)
    }
    val dark = isAppInDarkTheme()
    val elevated = LocalV3GlassElevated.current
    val style = rememberV3ChromeBlurStyle(elevated = elevated)
    // Under-blur wash so regular tint (~0.73/0.80) still hides busy scroll-under noise.
    // Alpha ≈ 0.22 dark / 0.28 light; home chrome keeps a clear stack.
    val liquid = isAppStyleLiquid()
    val wash = when {
        isQuietLook() && dark -> lookCanvas()
        isQuietLook() -> lookCanvas()
        liquid && elevated && dark -> AppTokensLiquid.surfaceDark
        liquid && elevated -> AppTokensLiquid.surfaceLight
        liquid && dark -> AppTokensLiquid.wellDark
        liquid -> AppTokensLiquid.wellLight
        elevated && dark -> AppTokensV3.surface1Dark.copy(alpha = 0.22f)
        elevated -> AppTokensV3.surface1Light.copy(alpha = 0.72f)
        dark -> null
        else -> AppTokensV3.bgLight.copy(alpha = 0.58f)
    }
    val sheen = when {
        liquid && elevated && dark -> Color(0x77FFFFFF)
        liquid && elevated -> Color(0x66FFFFFF)
        liquid && dark -> Color(0x70FFFFFF)
        liquid -> Color(0x88FFFFFF)
        elevated && dark -> Color(0x55FFFFFF)
        elevated -> Color(0x33FFFFFF)
        dark -> Color(0x48FFFFFF)
        else -> Color(0x22FFFFFF)
    }
    val rim = lookHairline()
    this
        .then(if (wash != null) Modifier.background(wash, shape) else Modifier)
        .hazeBlur(
            input = HazeInput.Backdrop(state),
            style = style,
        )
        .drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to sheen,
                        0.16f to Color.Transparent,
                        1f to Color.Transparent,
                    ),
                ),
            )
        }
        .border(width = if (liquid) 1.dp else 0.5.dp, color = rim, shape = shape)
}
