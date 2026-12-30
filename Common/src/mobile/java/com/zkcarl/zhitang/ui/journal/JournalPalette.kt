package com.zkcarl.zhitang.ui.journal

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.ui.isAppInDarkTheme
import com.zkcarl.zhitang.ui.theme.AppTokens
import com.zkcarl.zhitang.ui.theme.AppTokensV3
import com.zkcarl.zhitang.ui.theme.lookInk
import com.zkcarl.zhitang.ui.theme.lookStone
import com.zkcarl.zhitang.ui.theme.lookSurface
import com.zkcarl.zhitang.ui.theme.lookWell

/**
 * Saturated type hues for icons / FAB / markers — must stay distinct from each other
 * and from near-black ink. Chart trace greys ([AppTokens.iob]/[AppTokens.cob]) stay
 * separate so plot lines do not shout. Dark surfaces lift the same hues so icons
 * stay readable on the night field.
 */
fun journalTypeColor(type: JournalEntryType, dark: Boolean = false): Color = when (type) {
    JournalEntryType.INSULIN, JournalEntryType.TEMP_BASAL ->
        if (dark) Color(0xFF9AA3FF) else Color(0xFF4F5BD5) // indigo
    JournalEntryType.CARBS ->
        if (dark) Color(0xFF4ED0A0) else Color(0xFF2F9E6F) // green
    JournalEntryType.FINGERSTICK ->
        if (dark) AppTokens.highDark else AppTokens.high
    JournalEntryType.ACTIVITY ->
        if (dark) Color(0xFFFFB15A) else Color(0xFFE67E22) // amber
    JournalEntryType.NOTE ->
        if (dark) Color(0xFFA8B4C4) else Color(0xFF5B6B7C) // slate
    JournalEntryType.BLOOD_PRESSURE ->
        if (dark) Color(0xFF7EB8BA) else Color(0xFF3E7A7C)
}

fun journalTypeWash(type: JournalEntryType, dark: Boolean): Color = when (type) {
    JournalEntryType.FINGERSTICK ->
        if (dark) AppTokens.alertWashDark else AppTokens.alertWash
    else -> lookSurface(dark)
}

fun journalTypeSelectedContainerColor(
    type: JournalEntryType,
    surfaceColor: Color,
    dark: Boolean = false,
): Color {
    return lerp(surfaceColor, journalTypeColor(type, dark), 0.18f)
}

fun journalTypeSubtleContainerColor(
    type: JournalEntryType,
    surfaceColor: Color,
    dark: Boolean = false,
): Color {
    return lerp(surfaceColor, journalTypeColor(type, dark), 0.08f)
}

@Composable
fun journalTypeSelectedContainerColor(type: JournalEntryType): Color {
    val dark = isAppInDarkTheme()
    return journalTypeSelectedContainerColor(type, MaterialTheme.colorScheme.surfaceContainerHigh, dark)
}

@Composable
fun journalTypeSubtleContainerColor(type: JournalEntryType): Color {
    val dark = isAppInDarkTheme()
    return journalTypeSubtleContainerColor(type, MaterialTheme.colorScheme.surfaceContainerHigh, dark)
}

@Composable
fun journalTypeWash(type: JournalEntryType): Color = journalTypeWash(type, isAppInDarkTheme())

@Composable
fun journalTypeColorThemed(type: JournalEntryType): Color = journalTypeColor(type, isAppInDarkTheme())

fun journalMetricAccent(dark: Boolean): Color =
    if (dark) lookInk(dark) else AppTokens.metricAccent

fun journalMetricCard(dark: Boolean): Color =
    if (dark) lookSurface(dark) else AppTokens.metricCard

fun journalMetricWell(dark: Boolean): Color =
    if (dark) lookWell(dark) else AppTokens.metricWell

fun journalMetricIcon(dark: Boolean): Color =
    if (dark) lookStone(dark) else AppTokens.metricIcon

@Composable
fun journalMetricAccent(): Color = journalMetricAccent(isAppInDarkTheme())

@Composable
fun journalMetricCard(): Color = journalMetricCard(isAppInDarkTheme())

@Composable
fun journalMetricWell(): Color = journalMetricWell(isAppInDarkTheme())

@Composable
fun journalMetricIcon(): Color = journalMetricIcon(isAppInDarkTheme())
