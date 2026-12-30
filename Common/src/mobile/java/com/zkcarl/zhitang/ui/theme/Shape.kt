@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.zkcarl.zhitang.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/** V2 Material shapes — only control / card / sheet. */
val AppShapes = ShapesV2.material

/**
 * Radii — only three values (Design V2).
 * Prefer [ShapesV2] / [AppRadii] over bare `RoundedCornerShape(N.dp)`.
 */
object AppRadii {
    val control = ShapesV2.control
    val card = ShapesV2.card
    val sheet = ShapesV2.sheet
}

/**
 * Spacing — four steps (Design V3): 4 / 8 / 20 / 32.
 * Legacy property names alias onto those four so call sites stay mechanical.
 * [stroke] is a hairline width, not a spacing step.
 */
object AppSpace {
    val xs = SpaceV3.xs
    val sm = SpaceV3.sm
    val gutter = SpaceV3.gutter
    val section = SpaceV3.section

    val grid = sm
    /** Page left/right inset. */
    val page = gutter
    /** Space within a group — chips, stacked tiles, in-card clusters. */
    val tile = sm
    /** Inline gap between elements in a row. */
    val row = sm
    val cardGap = gutter
    val cardPad = SpaceV3.cardPad
    val metricPad = sm
    val sectionGap = section
    val stroke = 1.dp
    val controlGap = sm
}

val AppButtonShape = ShapesV2.controlShape
val AppButtonPressedShape = ShapesV2.controlShape

@Composable
fun paperButtonShapes(
    shape: Shape = if (isAppStyleMd()) CircleShape else AppButtonShape,
    pressedShape: Shape = if (isAppStyleMd()) CircleShape else AppButtonPressedShape,
) = ButtonDefaults.shapes(shape = shape, pressedShape = pressedShape)

@Composable
fun paperIconButtonShapes(
    shape: Shape = if (isAppStyleMd()) CircleShape else AppButtonShape,
    pressedShape: Shape = if (isAppStyleMd()) CircleShape else AppButtonPressedShape,
) = IconButtonDefaults.shapes(shape = shape, pressedShape = pressedShape)

@Composable
fun paperFilterChipShapes() = FilterChipDefaults.shapes(
    shape = if (isAppStyleMd()) CircleShape else AppButtonShape,
    pressedShape = if (isAppStyleMd()) CircleShape else AppButtonPressedShape,
    selectedShape = if (isAppStyleMd()) CircleShape else AppButtonShape,
)

/** Shared FilterChip colours — selected is accent pill, unselected a surface well. */
@Composable
fun paperFilterChipColors() = FilterChipDefaults.filterChipColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    iconColor = MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor = MaterialTheme.colorScheme.primary,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
)
