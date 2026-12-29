@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
package com.zkcarl.zhitang.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontVariation
import com.zkcarl.zhitang.R

// ============================================================================
//  COMPREHENSIVE FONT CONFIGURATION (PER-STYLE CONTROL)
//  Latin / numbers / Cyrillic: Inter Variable.
//  Han: Noto Sans SC Regular/Medium, so Chinese does not fall back to 宋体/黑体.
// ============================================================================

val MainFontFile = R.font.inter_var
private val CjkRegularFile = R.font.noto_sans_sc_regular
private val CjkMediumFile = R.font.noto_sans_sc_medium
// Regular for body, real Medium for emphasis. Heavier weights map to Medium to avoid
// synthetic bold, which looks puffy and grey-edged for CJK glyphs.

// Optical size (opsz): Inter 14–32. Larger for data figures.
const val OpszDisplay = 32f
const val OpszText = 18f
const val WidthStandard = 100f
const val WidthSemiCondensed = 100f
const val WidthCondensed = 100f

// OPTICAL SIZE (opsz):
// IBM Plex Sans Variable does NOT support Optical Size.
// This axis has been removed.

// ============================================================================
//  GUIDELINES & EXAMPLES
// ============================================================================
/*
 *  CONFIGURATION: INTER
 *  - Weight 100–900, optical size 14–32.
 *  - Data figures use opsz 32 and tnum.
 */

// ----------------------------------------------------------------------------
//  1. DISPLAY STYLES (Huge numbers, Hero screens)
// ----------------------------------------------------------------------------

// Display Large (Main Glucose Value)
const val DisplayLarge_Weight = 600
const val DisplayLarge_Width  = WidthCondensed
const val DisplayLarge_Space  = -0.55

// Display Medium
const val DisplayMedium_Weight = 400
const val DisplayMedium_Width  = WidthStandard
const val DisplayMedium_Space  = 0.0

// Display Small
const val DisplaySmall_Weight = 400
const val DisplaySmall_Width  = WidthStandard
const val DisplaySmall_Space  = 0.0

// ----------------------------------------------------------------------------
//  2. HEADLINE STYLES (Section headers, Top App Bars)
// ----------------------------------------------------------------------------

// Headline Large
const val HeadlineLarge_Weight = 500
const val HeadlineLarge_Width  = WidthStandard
const val HeadlineLarge_Space  = (-0.2)

// Headline Medium
const val HeadlineMedium_Weight = 500
const val HeadlineMedium_Width  = WidthStandard
const val HeadlineMedium_Space  = (-0.15)

// Headline Small
const val HeadlineSmall_Weight = 500
const val HeadlineSmall_Width  = WidthStandard
const val HeadlineSmall_Space  = (-0.1)

// ----------------------------------------------------------------------------
//  3. TITLE STYLES (Card titles, Dialog titles, Lists)
// ----------------------------------------------------------------------------

// Title Large (Page Headers)
const val TitleLarge_Weight = 500
const val TitleLarge_Width  = WidthCondensed
const val TitleLarge_Space  = 0.25

// Title Medium (List Items, Settings)
const val TitleMedium_Weight = 500
const val TitleMedium_Width  = WidthStandard
const val TitleMedium_Space  = 0.15

// Title Small
const val TitleSmall_Weight = 500 // Medium (Distinction)
const val TitleSmall_Width  = WidthStandard
const val TitleSmall_Space  = 0.1

// ----------------------------------------------------------------------------
//  4. BODY STYLES (Paragraphs, Long text)
// ----------------------------------------------------------------------------

// Body Large
const val BodyLarge_Weight = 400
const val BodyLarge_Width  = WidthStandard
const val BodyLarge_Space  = 0.5

// Body Medium (Standard Settings Description)
const val BodyMedium_Weight = 400 // Regular (Restored from 300 to match user needs)
const val BodyMedium_Width  = WidthStandard
const val BodyMedium_Space  = 0.25

// Body Small
const val BodySmall_Weight = 400
const val BodySmall_Width  = WidthStandard
const val BodySmall_Space  = 0.4

// ----------------------------------------------------------------------------
//  5. LABEL STYLES (Buttons, Tags, Captions)
// ----------------------------------------------------------------------------

// Label Large (Buttons)
const val LabelLarge_Weight = 500
const val LabelLarge_Width  = WidthStandard
const val LabelLarge_Space  = 0.1

// Label Medium
const val LabelMedium_Weight = 500
const val LabelMedium_Width  = WidthStandard
const val LabelMedium_Space  = 0.5

// Label Small (Captions)
const val LabelSmall_Weight = 400
const val LabelSmall_Width  = WidthStandard
const val LabelSmall_Space  = 0.5


// ============================================================================
//  INTERNAL FACTORY
// ============================================================================

/**
 * One FontFamily per width, holding a real instance of the variable font at every weight the
 * app asks for.
 *
 * Each style used to get a family with a single Font pinned to its own weight. Compose picks a
 * font by `fontWeight`, so any `fontWeight =` override on top of a style then found no match:
 * Medium quietly rendered as the style's own weight, and SemiBold/Bold fell back to a
 * synthesised faux-bold of it. With every weight registered, an override selects the matching
 * instance of the variable font instead.
 */
private val InterWeights = intArrayOf(100, 200, 300, 400, 500, 600, 700)

private val interFamilies = HashMap<Float, FontFamily>()

private fun interSans(opsz: Float): FontFamily =
    interFamilies.getOrPut(opsz) {
        try {
            FontFamily(
                InterWeights.map { w ->
                    Font(
                        MainFontFile,
                        weight = FontWeight(w),
                        variationSettings = FontVariation.Settings(
                            FontVariation.weight(w),
                            FontVariation.Setting("opsz", opsz)
                        )
                    )
                }
            )
        } catch (th: Throwable) {
            android.util.Log.w("AppTypography", "Variable font fallback activated", th)
            FontFamily(Font(MainFontFile))
        }
    }

/** UI copy: Noto Sans SC. Missing Latin/digits fall back to the system gothic, not 宋体. */
val AppUiFontFamily: FontFamily = FontFamily(
    Font(CjkRegularFile, weight = FontWeight.W100),
    Font(CjkRegularFile, weight = FontWeight.W200),
    Font(CjkRegularFile, weight = FontWeight.W300),
    Font(CjkRegularFile, weight = FontWeight.W400),
    Font(CjkMediumFile, weight = FontWeight.W500),
    Font(CjkMediumFile, weight = FontWeight.W600),
    Font(CjkMediumFile, weight = FontWeight.W700),
)

// ============================================================================
//  TYPOGRAPHY DEFINITION
// ============================================================================

/** Tabular lining figures — digit columns share one width. */
private const val TabularFigures = "tnum, lnum"

private val BaseTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = interSans(OpszDisplay),
        fontWeight = FontWeight(DisplayLarge_Weight),
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = DisplayLarge_Space.sp
    ),
    displayMedium = TextStyle(
        fontFamily = interSans(OpszDisplay),
        fontWeight = FontWeight(DisplayMedium_Weight),
        fontSize = 45.sp,
        lineHeight = 52.sp,
        letterSpacing = DisplayMedium_Space.sp
    ),
    displaySmall = TextStyle(
        fontFamily = interSans(OpszDisplay),
        fontWeight = FontWeight(DisplaySmall_Weight),
        fontSize = 36.sp,
        lineHeight = 44.sp,
        letterSpacing = DisplaySmall_Space.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight(HeadlineLarge_Weight),
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = HeadlineLarge_Space.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight(HeadlineMedium_Weight),
        fontSize = 28.sp,
        lineHeight = 36.sp,
        letterSpacing = HeadlineMedium_Space.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight(HeadlineSmall_Weight),
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = HeadlineSmall_Space.sp
    ),
    titleLarge = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight(TitleLarge_Weight),
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = TitleLarge_Space.sp
    ),
    titleMedium = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight(TitleMedium_Weight),
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = TitleMedium_Space.sp
    ),
    titleSmall = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight(TitleSmall_Weight),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = TitleSmall_Space.sp,
        fontFeatureSettings = TabularFigures
    ),
    bodyLarge = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight(BodyLarge_Weight),
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = BodyLarge_Space.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight(BodyMedium_Weight),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = BodyMedium_Space.sp
    ),
    bodySmall = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight(BodySmall_Weight),
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = BodySmall_Space.sp,
        fontFeatureSettings = TabularFigures
    ),
    labelLarge = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight(LabelLarge_Weight),
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = LabelLarge_Space.sp,
        fontFeatureSettings = TabularFigures
    ),
    labelMedium = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight(LabelMedium_Weight),
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = LabelMedium_Space.sp,
        fontFeatureSettings = TabularFigures
    ),
    // HIG accessibility.md: mobile minimum 11 pt — keep above the floor with Medium for small UI.
    labelSmall = TextStyle(
        fontFamily = AppUiFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = LabelSmall_Space.sp,
        fontFeatureSettings = TabularFigures
    )
)

// 4. Emphasized Styles (Extensions for Expressive Look)

// Glucose Value: Uses the Display Large config but allows local overrides if needed
val Typography.displayLargeExpressive: TextStyle
    get() = displayLarge.copy(
        letterSpacing = (-0.5).sp
    )

/** Current glucose — home hero only. Follows active style (V2 hero / V3 displayLarge). */
val Typography.glucoseValue: TextStyle
    get() = displayLarge

/** Trend caption under the glucose value (缓慢上升 / 稳定 / …). */
val Typography.trendCaption: TextStyle
    get() = labelLarge.copy(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.15.sp,
        fontFeatureSettings = TabularFigures
    )

/** IOB, COB, carbs — secondary figures. */
val Typography.metricValue: TextStyle
    get() = displaySmall.copy(
        fontSize = 19.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = TabularFigures
    )

/** Section eyebrow / meta under a card title — quieter so titles carry the hierarchy. */
val Typography.sectionMeta: TextStyle
    get() = labelMedium.copy(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.15.sp
    )

// Status Indicators
val Typography.labelSmallPrim: TextStyle
    get() = labelSmall.copy(
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.5.sp
    )

// Settings Labels
val Typography.labelLargeExpressive: TextStyle
    get() = labelLarge.copy(
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.5.sp
    )

/**
 * Emphasized styles stay on Medium. Headlines, titles, and labels are Noto Sans SC, which
 * only has regular and medium — SemiBold would be a synthetic bold. Inter display figures
 * that need a heavier cut set it on the style itself (see [glucoseValue]).
 * material3 1.5 reads these from the Typography (titleMediumEmphasized and friends); left
 * unset they fall back to the library's baseline styles in its default font, not Noto Sans SC.
 */
private fun TextStyle.emphasized(): TextStyle =
    copy(fontWeight = FontWeight.Medium)

@OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)
val AppTypography = Typography(
    displayLarge = BaseTypography.displayLarge,
    displayLargeEmphasized = BaseTypography.displayLarge.emphasized(),
    displayMedium = BaseTypography.displayMedium,
    displayMediumEmphasized = BaseTypography.displayMedium.emphasized(),
    displaySmall = BaseTypography.displaySmall,
    displaySmallEmphasized = BaseTypography.displaySmall.emphasized(),
    headlineLarge = BaseTypography.headlineLarge,
    headlineLargeEmphasized = BaseTypography.headlineLarge.emphasized(),
    headlineMedium = BaseTypography.headlineMedium,
    headlineMediumEmphasized = BaseTypography.headlineMedium.emphasized(),
    headlineSmall = BaseTypography.headlineSmall,
    headlineSmallEmphasized = BaseTypography.headlineSmall.emphasized(),
    titleLarge = BaseTypography.titleLarge,
    titleLargeEmphasized = BaseTypography.titleLarge.emphasized(),
    titleMedium = BaseTypography.titleMedium,
    titleMediumEmphasized = BaseTypography.titleMedium.emphasized(),
    titleSmall = BaseTypography.titleSmall,
    titleSmallEmphasized = BaseTypography.titleSmall.emphasized(),
    bodyLarge = BaseTypography.bodyLarge,
    bodyLargeEmphasized = BaseTypography.bodyLarge.emphasized(),
    bodyMedium = BaseTypography.bodyMedium,
    bodyMediumEmphasized = BaseTypography.bodyMedium.emphasized(),
    bodySmall = BaseTypography.bodySmall,
    bodySmallEmphasized = BaseTypography.bodySmall.emphasized(),
    labelLarge = BaseTypography.labelLarge,
    labelLargeEmphasized = BaseTypography.labelLarge.emphasized(),
    labelMedium = BaseTypography.labelMedium,
    labelMediumEmphasized = BaseTypography.labelMedium.emphasized(),
    labelSmall = BaseTypography.labelSmall,
    labelSmallEmphasized = BaseTypography.labelSmall.emphasized()
)
