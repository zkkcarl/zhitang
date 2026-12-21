package com.zkcarl.zhitang.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import com.zkcarl.zhitang.logic.TrendEngine

/**
 * 浅灰画布 + 白卡片：页面、分组、选中态走中性墨色，血糖高低仍用状态色。
 *
 * Contrast (WCAG AA): small text ≥4.5:1 against page/card; status hues used as
 * labels/icons also meet ≥4.5:1 on light paper.
 */
object AppTokens {
    // Cool gray page, white cards, near-black titles — the grouped-list look.
    val pageLight = Color(0xFFF2F2F7)
    val cardLight = Color(0xFFFFFFFF)
    val textPrimaryLight = Color(0xFF111111)
    val textSecondaryLight = Color(0xFF6C6C70)
    val textTertiaryLight = Color(0xFF8E8E93)
    val strokeLight = Color(0xFFE5E5EA)
    val inkLight = Color(0xFF1C1C1E)
    val chipLight = Color(0xFFE8E8ED)

    val pageDark = Color(0xFF07090D)
    val cardDark = Color(0xFF12161E)
    val textPrimaryDark = Color(0xFFF3F6FB)
    val textSecondaryDark = Color(0xFFB4BCCB)
    val textTertiaryDark = Color(0xFF7E8898)
    val strokeDark = Color(0xFF2A3140)
    val inkDark = Color(0xFFF3F6FB)
    val chipDark = Color(0xFF1A2030)

    // Status — glucose / alert data only. Light pressed / dark lifted (MUTED pair).
    val high = AppTokensV2.statusHigh
    val highDark = AppTokensV2.statusHighDark
    val low = AppTokensV2.statusLow
    val lowDark = AppTokensV2.statusLowDark
    val target = AppTokensV2.statusTarget
    val targetDark = AppTokensV2.statusTargetDark

    val iob = Color(0xFF3A3A3C)
    val iobWash = Color(0xFFF2F2F7)
    val iobWashDark = Color(0xFF12161E)
    val cob = Color(0xFF3A3A3C)
    val cobWash = Color(0xFFF2F2F7)
    val cobWashDark = Color(0xFF12161E)
    val alertWash = Color(0xFFF6EEEE)
    val alertWashDark = Color(0xFF2A1C20)

    val cgmLineLight = Color(0xFF1C1C1E)
    val cgmLineDark = Color(0xFFF3F6FB)
    val mealAssist = Color(0xFF8A7348)
    /** Colorblind-safer meal-assist amber (distinct from high red and target green). */
    val prediction = mealAssist
    val predictionDark = Color(0xFFCDB88A)
    val cobLine = Color(0xFF3D7A5A)
    val cobLineDark = Color(0xFF8FBEA8)
    val iobLine = Color(0xFF3A3A3C)
    val iobLineDark = Color(0xFFAEAEB2)
    val rawCgm = Color(0xFF8E8E93)
    val rawCgmDark = Color(0xFFAEAEB2)
    val calibratedCgm = cgmLineLight

    val warn = Color(0xFF8A6E3E)
    val warnDark = Color(0xFFC8AE78)
    val warnWash = Color(0xFFF4F1EA)
    val warnWashDark = Color(0xFF2A2620)
    val urgent = high
    val urgentWash = alertWash
    val urgentWashDark = alertWashDark

    val trendFlat = Color(0xFF8E8E93)
    val trendFlatDark = Color(0xFFAEAEB2)
    val trendSlowUp = Color(0xFFA8884A)
    val trendSlowUpDark = Color(0xFFC8AE78)
    val trendFastUp = high
    val trendDown = low
    val trendFastDown = Color(0xFF6A5A7A)
    val trendFastDownDark = Color(0xFFA898B8)

    val metricAccent = inkLight
    val metricAccentDark = inkDark
    val metricCard = cardLight
    val metricCardDark = cardDark
    val metricWell = chipLight
    val metricWellDark = chipDark
    val metricIcon = textSecondaryLight
    val metricIconDark = textSecondaryDark

    fun trendColor(state: TrendEngine.TrendState, dark: Boolean = false): Color = when (state) {
        TrendEngine.TrendState.Flat, TrendEngine.TrendState.Unknown ->
            if (dark) trendFlatDark else trendFlat
        TrendEngine.TrendState.FortyFiveUp ->
            if (dark) trendSlowUpDark else trendSlowUp
        TrendEngine.TrendState.SingleUp, TrendEngine.TrendState.DoubleUp ->
            if (dark) highDark else trendFastUp
        // Down = shape only. Never brand blue / hypo blue — that diluted "falling"
        // into the same hue as primary buttons and low-glucose chrome.
        TrendEngine.TrendState.FortyFiveDown,
        TrendEngine.TrendState.SingleDown,
        TrendEngine.TrendState.DoubleDown ->
            if (dark) textSecondaryDark else textSecondaryLight
    }
}

internal val ClinicLightColorScheme = lightColorScheme(
    primary = AppTokens.inkLight,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = AppTokens.chipLight,
    onPrimaryContainer = AppTokens.inkLight,
    inversePrimary = AppTokens.inkDark,
    secondary = AppTokens.textSecondaryLight,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = AppTokens.chipLight,
    onSecondaryContainer = AppTokens.textPrimaryLight,
    tertiary = AppTokens.target,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8F0EB),
    onTertiaryContainer = Color(0xFF1E3A2E),
    background = AppTokens.pageLight,
    onBackground = AppTokens.textPrimaryLight,
    surface = AppTokens.pageLight,
    onSurface = AppTokens.textPrimaryLight,
    surfaceVariant = AppTokens.chipLight,
    onSurfaceVariant = AppTokens.textSecondaryLight,
    surfaceTint = Color.Transparent,
    inverseSurface = AppTokens.inkLight,
    inverseOnSurface = Color(0xFFFFFFFF),
    error = AppTokens.high,
    onError = Color(0xFFFFFFFF),
    errorContainer = AppTokens.alertWash,
    onErrorContainer = Color(0xFF5C2A2C),
    outline = AppTokens.strokeLight,
    outlineVariant = AppTokens.strokeLight,
    scrim = Color(0xFF000000),
    surfaceBright = AppTokens.cardLight,
    surfaceContainerLowest = AppTokens.cardLight,
    surfaceContainerLow = AppTokens.cardLight,
    surfaceContainer = AppTokens.cardLight,
    surfaceContainerHigh = AppTokens.cardLight,
    surfaceContainerHighest = AppTokens.chipLight,
    surfaceDim = Color(0xFFE5E5EA),
)

internal val ClinicDarkColorScheme = darkColorScheme(
    primary = AppTokens.inkDark,
    onPrimary = AppTokens.inkLight,
    primaryContainer = AppTokens.chipDark,
    onPrimaryContainer = AppTokens.inkDark,
    inversePrimary = AppTokens.inkLight,
    secondary = AppTokens.textSecondaryDark,
    onSecondary = AppTokens.inkLight,
    secondaryContainer = AppTokens.chipDark,
    onSecondaryContainer = AppTokens.textPrimaryDark,
    tertiary = AppTokens.targetDark,
    onTertiary = Color(0xFF0E1814),
    tertiaryContainer = Color(0xFF24352C),
    onTertiaryContainer = Color(0xFFC8E0D4),
    background = AppTokens.pageDark,
    onBackground = AppTokens.textPrimaryDark,
    surface = AppTokens.pageDark,
    onSurface = AppTokens.textPrimaryDark,
    surfaceVariant = AppTokens.chipDark,
    onSurfaceVariant = AppTokens.textSecondaryDark,
    surfaceTint = Color.Transparent,
    inverseSurface = AppTokens.inkDark,
    inverseOnSurface = AppTokens.inkLight,
    error = AppTokens.highDark,
    onError = Color(0xFF2A1214),
    errorContainer = AppTokens.alertWashDark,
    onErrorContainer = Color(0xFFF0D8D8),
    outline = AppTokens.strokeDark,
    outlineVariant = AppTokens.strokeDark,
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3A3A3C),
    surfaceContainerLowest = AppTokens.cardDark,
    surfaceContainerLow = AppTokens.cardDark,
    surfaceContainer = AppTokens.cardDark,
    surfaceContainerHigh = AppTokens.cardDark,
    surfaceContainerHighest = AppTokens.chipDark,
    surfaceDim = AppTokens.pageDark,
)
