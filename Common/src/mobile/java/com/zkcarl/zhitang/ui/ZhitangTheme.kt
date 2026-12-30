@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.zkcarl.zhitang.ui

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.zkcarl.zhitang.DashboardChartColors
import com.zkcarl.zhitang.ui.theme.AppStyle
import com.zkcarl.zhitang.ui.theme.DesignV2
import com.zkcarl.zhitang.ui.theme.LocalAppStyle

/**
 * Whether the app is drawing dark, after the in-app Theme setting is applied. Null outside
 * [ZhitangTheme] (the floating overlay and other windows of their own), where the system
 * setting is the only one that applies.
 */
private val LocalAppDarkTheme = staticCompositionLocalOf<Boolean?> { null }

/**
 * Use this, not `isSystemInDarkTheme()`, for anything drawn inside the app: the Theme setting
 * can force light or dark against the system, and glucose colours picked for the wrong one
 * land on the wrong surface.
 */
@Composable
@ReadOnlyComposable
fun isAppInDarkTheme(): Boolean = LocalAppDarkTheme.current ?: isSystemInDarkTheme()

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun ZhitangTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    appStyle: AppStyle = AppStyle.V3,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    com.zkcarl.zhitang.ui.theme.AppLookRuntime.style = appStyle
    val colorScheme = DesignV2.colorScheme(darkTheme, appStyle)
    val shapes = DesignV2.shapes(appStyle)
    val typography = DesignV2.typography(appStyle)

    val view = LocalView.current
    SideEffect {
        DashboardChartColors.update(
            darkTheme = darkTheme,
            primary = colorScheme.primary.toArgb(),
            onSurfaceVariant = colorScheme.onSurfaceVariant.toArgb()
        )
    }
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    // Expressive motion scheme: stock chips/buttons morph with overshoot;
    // custom paths use ExpressiveMotion (spatial may bounce, effects do not).
    CompositionLocalProvider(LocalAppStyle provides appStyle) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = shapes,
            typography = typography,
        ) {
            // Display size (density) may grow at most 10% past the device's native density, so an
            // extreme Display Size setting cannot break M3 layouts. Font size is not capped here:
            // text follows the system setting, and the few surfaces too dense to reflow — the
            // dashboard header and chart, sensor cards, Statistics, tab titles, navigation labels — cap
            // themselves with [FontScaleCap].
            val currentDensity = LocalDensity.current
            val nativeDensity = android.util.DisplayMetrics.DENSITY_DEVICE_STABLE / 160f
            val maxDensity = nativeDensity * 1.1f
            val clampedDensity = Density(
                density = currentDensity.density.coerceAtMost(maxDensity),
                fontScale = currentDensity.fontScale
            )
            CompositionLocalProvider(
                LocalDensity provides clampedDensity,
                LocalAppDarkTheme provides darkTheme,
            ) {
                content()
            }
        }
    }
}

/**
 * The largest font scale a data-dense surface follows. Body text — settings, lists, dialogs,
 * explanations — reflows and follows the system setting all the way. A glucose hero, a chart
 * axis, a row of stat tiles or a navigation label sits in a fixed-width slot instead, and past
 * about 1.3x it truncates into something nobody can read. Android 14's non-linear font scaling
 * makes the same trade: large text grows less than small text.
 */
const val DENSE_FONT_SCALE_CAP = 1.3f

/** Caps the font scale of [content] at [max]; see [DENSE_FONT_SCALE_CAP]. */
@Composable
fun FontScaleCap(max: Float = DENSE_FONT_SCALE_CAP, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    // Always provided, even when nothing is capped, so crossing the cap does not change the
    // shape of the composition and throw away the content's state.
    CompositionLocalProvider(LocalDensity provides density.withFontScaleAtMost(max), content = content)
}

internal fun Density.withFontScaleAtMost(max: Float): Density =
    if (fontScale <= max) this else Density(density, max)

/**
 * This size as it is at the default font size, when the system's text is larger than that. The
 * floor for text that must stay on one line: enlarged text gives its extra size back before it
 * loses its end, and never becomes smaller than it is without any enlargement.
 */
fun TextUnit.withoutEnlargement(density: Density): TextUnit =
    if (!isSp || density.fontScale <= 1f) this else with(density) { value.dp.toSp() }

fun TextStyle.withoutEnlargement(density: Density): TextStyle = copy(
    fontSize = fontSize.withoutEnlargement(density),
    lineHeight = lineHeight.withoutEnlargement(density),
    letterSpacing = letterSpacing.withoutEnlargement(density)
)
