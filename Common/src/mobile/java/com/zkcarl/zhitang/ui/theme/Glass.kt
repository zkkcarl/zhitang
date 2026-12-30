package com.zkcarl.zhitang.ui.theme

import android.os.Build
import android.view.View
import android.view.Window
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.zkcarl.zhitang.ui.isAppInDarkTheme

/**
 * Atelier glass — floating overlays only (sheets, 落版, FAB menus).
 * Dark fill tracks V3 night surfaces so dialogs match the remade palette.
 */
object GlassTokens {
    data class Recipe(
        val fill: Color,
        val sheenTop: Color,
        val sheenBottom: Color,
        val rim: Color,
        val blurRadiusPx: Int,
        val dimAmount: Float,
    )

    @Composable
    @ReadOnlyComposable
    fun recipe(dark: Boolean = isAppInDarkTheme()): Recipe =
        if (isQuietLook()) {
            Recipe(
                fill = lookSurface(dark),
                sheenTop = Color.Transparent,
                sheenBottom = Color.Transparent,
                rim = when {
                    isAppStyleApple() && dark -> AppTokensApple.hairlineDark
                    isAppStyleApple() -> AppTokensApple.hairlineLight
                    dark -> AppTokensMd.hairlineDark
                    else -> AppTokensMd.hairlineLight
                },
                blurRadiusPx = 0,
                dimAmount = 0.40f,
            )
        } else if (isAppStyleLiquid() && dark) {
            Recipe(
                fill = AppTokensLiquid.overlayDark,
                sheenTop = Color(0x88FFFFFF),
                sheenBottom = Color(0x14FFFFFF),
                rim = AppTokensLiquid.hairlineDark,
                blurRadiusPx = 52,
                dimAmount = 0.36f,
            )
        } else if (isAppStyleLiquid()) {
            Recipe(
                fill = AppTokensLiquid.overlayLight,
                sheenTop = Color(0xCCFFFFFF),
                sheenBottom = Color(0x33FFFFFF),
                rim = AppTokensLiquid.hairlineLight,
                blurRadiusPx = 56,
                dimAmount = 0.22f,
            )
        } else if (dark) {
            Recipe(
                fill = AppTokensV3.surface2Dark.copy(alpha = 0.80f),
                sheenTop = Color(0x66FFFFFF),
                sheenBottom = Color(0x00FFFFFF),
                rim = Color(0x73FFFFFF),
                blurRadiusPx = 42,
                dimAmount = 0.48f,
            )
        } else {
            Recipe(
                fill = AppTokensV2.glassLight,
                sheenTop = Color(0xB3FFFFFF),
                sheenBottom = Color(0x22FFFFFF),
                rim = Color(0xF2FFFFFF),
                blurRadiusPx = 48,
                dimAmount = 0.32f,
            )
        }
}

fun Modifier.glassPanel(
    shape: Shape = RoundedCornerShape(AppRadii.sheet),
    recipe: GlassTokens.Recipe? = null,
): Modifier = composed {
    val tones = recipe ?: GlassTokens.recipe()
    this
        .clip(shape)
        .background(tones.fill, shape)
        .drawWithContent {
            drawContent()
            drawRect(
                brush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0f to tones.sheenTop,
                        0.38f to tones.sheenBottom,
                        1f to Color.Transparent,
                    ),
                ),
            )
        }
        .border(width = 1.dp, color = tones.rim, shape = shape)
}

@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(AppRadii.sheet),
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier = modifier.glassPanel(shape = shape),
        content = content,
    )
}

@Composable
@ReadOnlyComposable
fun glassContainerColor(): Color = GlassTokens.recipe().fill

@Composable
@ReadOnlyComposable
fun glassScrimColor(): Color =
    if (isAppInDarkTheme()) AppTokensV2.scrimSheet else AppTokensV2.scrimSheetLight

/** True when this process can ask a dialog window to blur content behind it (API 31+). */
fun supportsWindowBackdropBlur(): Boolean =
    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * System backdrop blur on the dialog / sheet window (API 31+).
 * Blurs whatever sits behind that window — the live app surface for modal sheets.
 * No-ops below S or when the host is not a dialog window; callers keep a translucent fill.
 */
@Composable
fun rememberWindowBackdropBlur(
    enabled: Boolean = true,
    blurRadiusPx: Int? = null,
    dimAmount: Float? = null,
) {
    val recipe = GlassTokens.recipe()
    val radius = blurRadiusPx ?: recipe.blurRadiusPx
    val dim = dimAmount ?: recipe.dimAmount
    val view = LocalView.current
    DisposableEffect(enabled, radius, dim, view) {
        if (!enabled || !supportsWindowBackdropBlur()) {
            return@DisposableEffect onDispose { }
        }
        val window = findDialogWindow(view) ?: return@DisposableEffect onDispose { }
        try {
            window.setBackgroundBlurRadius(radius.coerceIn(0, 80))
            window.setDimAmount(dim.coerceIn(0f, 1f))
        } catch (_: Throwable) {
        }
        onDispose {
            try {
                window.setBackgroundBlurRadius(0)
            } catch (_: Throwable) {
            }
        }
    }
}

@Composable
fun rememberDialogGlassBlur(enabled: Boolean = true) {
    rememberWindowBackdropBlur(enabled = enabled)
}

/** V3 sheet / choice dialog — slightly stronger blur, lighter dim so frost shows through. */
@Composable
fun rememberV3WindowBackdropBlur(enabled: Boolean = true) {
    val dark = isAppInDarkTheme()
    rememberWindowBackdropBlur(
        enabled = enabled && !isQuietLook(),
        blurRadiusPx = if (dark) 36 else 40,
        dimAmount = if (dark) 0.28f else 0.18f,
    )
}

private fun findDialogWindow(view: View): Window? {
    var current: Any? = view.parent
    while (current != null) {
        when (current) {
            is DialogWindowProvider -> return current.window
            is View -> current = current.parent
            else -> break
        }
    }
    return null
}
