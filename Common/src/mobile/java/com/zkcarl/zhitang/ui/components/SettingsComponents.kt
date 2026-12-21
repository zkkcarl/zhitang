package com.zkcarl.zhitang.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.ui.symbols.Symbols
import com.zkcarl.zhitang.ui.theme.AppSpace
import com.zkcarl.zhitang.ui.theme.ShapesV3
import com.zkcarl.zhitang.ui.theme.SpaceV3
import com.zkcarl.zhitang.ui.theme.v3GlassChrome
import com.zkcarl.zhitang.ui.theme.v3GroupedCellColor
import com.zkcarl.zhitang.ui.util.prefersReducedMotion
import com.zkcarl.zhitang.ui.util.softPress

/**
 * A settings row that opens its own content underneath, inside the same card:
 * header, divider, then the content. Extracted from the glucose range screen,
 * which is where this shape was already established.
 */
@Composable
fun ExpandableSettingsCard(
    title: String,
    summary: String,
    icon: ImageVector,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    position: CardPosition,
    iconTint: Color? = null,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val tint = iconTint ?: MaterialTheme.colorScheme.primary
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        label = "expandableSettingsChevron"
    )

    val hPad = settingsListHorizontalPad()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = settingsListShape(position),
        color = settingsListCellColor(),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Column {
            AdaptiveTrailingRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onExpandedChange(!expanded) }
                    .heightIn(min = 72.dp)
                    .padding(horizontal = hPad, vertical = hPad),
                trailingContent = {
                    Icon(
                        imageVector = Symbols.ExpandMoreFilled,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
                    )
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon = icon, tint = tint)
                    Spacer(Modifier.width(AppSpace.row))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = title, style = MaterialTheme.typography.titleMedium)
                        if (summary.isNotBlank()) Text(
                            modifier = Modifier.padding(top = 2.dp),
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(
                            start = hPad + IconTileDefaults.Size + IconTileDefaults.Gap,
                            end = hPad,
                        ),
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 0.5.dp,
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = hPad, vertical = AppSpace.row),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

/**
 * The switch-headed sibling of [ExpandableSettingsCard]: turning it on is what
 * reveals the content, because the content only exists to serve that choice.
 * Same card, same divider, so a page can mix the two without looking mixed.
 */
@Composable
fun DisclosingSwitchCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    position: CardPosition,
    iconTint: Color? = null,
    enabled: Boolean = true,
    searchAnchor: String? = null,
    content: @Composable () -> Unit,
) {
    val tint = iconTint ?: MaterialTheme.colorScheme.primary
    val shape = settingsListShape(position)
    val hPad = settingsListHorizontalPad()
    Surface(
        modifier = Modifier.fillMaxWidth().settingsSearchAnchor(searchAnchor, shape),
        shape = shape,
        color = settingsListCellColor(),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Column {
            AdaptiveTrailingRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled) { onCheckedChange(!checked) }
                    .heightIn(min = 72.dp)
                    .padding(horizontal = hPad, vertical = hPad),
                trailingContent = {
                    StyledSwitch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconTile(icon = icon, tint = tint)
                    Spacer(Modifier.width(AppSpace.row))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            modifier = Modifier.padding(top = 2.dp),
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = checked,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column {
                    HorizontalDivider(
                        modifier = Modifier.padding(
                            start = hPad + IconTileDefaults.Size + IconTileDefaults.Gap,
                            end = hPad,
                        ),
                        color = MaterialTheme.colorScheme.outlineVariant,
                        thickness = 0.5.dp,
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = hPad, vertical = AppSpace.row),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        content()
                    }
                }
            }
        }
    }
}

@Composable
fun SectionLabel(
    text: String,
    isError: Boolean = false,
    topPadding: Dp = 32.dp,
    modifier: Modifier = Modifier,
    /** Full-width rule above the label. The main settings page groups by [AppSpace.section] instead. */
    divided: Boolean = true,
) {
    Column(modifier = modifier.padding(top = topPadding, bottom = AppSpace.tile)) {
        if (divided) {
            HorizontalDivider(
                thickness = AppSpace.stroke,
                color = MaterialTheme.colorScheme.outlineVariant
            )
            Spacer(modifier = Modifier.height(AppSpace.row))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (isError) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

enum class CardPosition {
    SINGLE, // All corners rounded
    TOP,    // Top corners rounded
    MIDDLE, // No corners rounded
    BOTTOM  // Bottom corners rounded
}

fun cardShape(
    position: CardPosition,
    radius: Dp = ShapesV3.card,
    /** V3 inset groups: flush middle edges (0) instead of a 4dp micro-radius. */
    flush: Boolean = false,
): RoundedCornerShape {
    val mid = if (flush) 0.dp else 4.dp
    return when (position) {
        CardPosition.SINGLE -> RoundedCornerShape(radius)
        CardPosition.TOP -> RoundedCornerShape(topStart = radius, topEnd = radius, bottomStart = mid, bottomEnd = mid)
        CardPosition.MIDDLE -> RoundedCornerShape(mid)
        CardPosition.BOTTOM -> RoundedCornerShape(topStart = mid, topEnd = mid, bottomStart = radius, bottomEnd = radius)
    }
}

/**
 * [cardShape] for a row whose position changes at runtime, because the group it
 * belongs to grows or shrinks. Without this the row snaps between a rounded and
 * a square edge in a single frame while the neighbour beside it is still sliding
 * open, which reads as a glitch rather than as one group re-forming.
 */
@Composable
fun animatedCardShape(
    position: CardPosition,
    radius: Dp = ShapesV3.card,
    flush: Boolean = false,
): RoundedCornerShape {
    val spec = spring<Dp>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val mid = if (flush) 0.dp else 4.dp
    val topTarget = when (position) {
        CardPosition.SINGLE, CardPosition.TOP -> radius
        CardPosition.MIDDLE, CardPosition.BOTTOM -> mid
    }
    val bottomTarget = when (position) {
        CardPosition.SINGLE, CardPosition.BOTTOM -> radius
        CardPosition.TOP, CardPosition.MIDDLE -> mid
    }
    val top by animateDpAsState(topTarget, spec, label = "cardTopRadius")
    val bottom by animateDpAsState(bottomTarget, spec, label = "cardBottomRadius")
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom
    )
}

/** Shared list-row shape for SettingsItem siblings. */
@Composable
fun settingsListShape(
    position: CardPosition,
    animatePosition: Boolean = false,
): RoundedCornerShape {
    val radius = ShapesV3.card
    return if (animatePosition) {
        animatedCardShape(position, radius = radius, flush = true)
    } else {
        cardShape(position, radius = radius, flush = true)
    }
}

@Composable
fun settingsListCellColor() = v3GroupedCellColor()

@Composable
fun settingsListHorizontalPad(): Dp = SpaceV3.cardPad

/** Row-group seam: flush inset groups. */
@Composable
fun settingsRowGroupArrangement() = Arrangement.spacedBy(0.dp)

@Composable
fun settingsRowGroupGap(): Dp = 0.dp

@Composable
fun SettingsItem(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null, // Added tint
    trailingContent: (@Composable () -> Unit)? = null,
    position: CardPosition = CardPosition.SINGLE,
    animatePosition: Boolean = false,
    modifier: Modifier = Modifier,
    subtitleStyle: TextStyle? = null,
    searchAnchor: String? = null,
) = SettingsItem(
    title = AnnotatedString(title),
    subtitle = subtitle?.let(::AnnotatedString),
    onClick = onClick,
    icon = icon,
    iconTint = iconTint,
    trailingContent = trailingContent,
    position = position,
    animatePosition = animatePosition,
    modifier = modifier,
    subtitleStyle = subtitleStyle,
    searchAnchor = searchAnchor,
)

/** The same row with styled text, for a search result that marks the words it matched. */
@Composable
fun SettingsItem(
    title: AnnotatedString,
    subtitle: AnnotatedString?,
    onClick: (() -> Unit)? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    position: CardPosition = CardPosition.SINGLE,
    animatePosition: Boolean = false,
    modifier: Modifier = Modifier,
    subtitleStyle: TextStyle? = null,
    searchAnchor: String? = null,
) {
    val shape = settingsListShape(position, animatePosition)
    val cellColor = settingsListCellColor()
    val hPad = settingsListHorizontalPad()
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    val reduceMotion = prefersReducedMotion()
    val pressMod = if (onClick != null && !reduceMotion) {
        Modifier.softPress(interactionSource = interactionSource)
    } else {
        Modifier
    }
    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                onClick?.invoke()
            },
            enabled = onClick != null,
            modifier = Modifier
                .fillMaxWidth()
                .then(pressMod)
                .settingsSearchAnchor(searchAnchor, shape),
            shape = shape,
            color = cellColor,
            shadowElevation = 0.dp,
            tonalElevation = 0.dp,
            interactionSource = interactionSource,
        ) {
            AdaptiveTrailingRow(
                modifier = Modifier
                    .heightIn(min = 72.dp) // M3 Two-line item standard
                    .padding(horizontal = hPad, vertical = hPad),
                trailingContent = {
                    if (trailingContent != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) { trailingContent() }
                    }
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (icon != null) {
                        // An untinted row keeps a bare glyph on the card colour: the tile's wash is
                        // what says "this row belongs to a coloured group".
                        val tint = iconTint ?: MaterialTheme.colorScheme.onSurfaceVariant
                        IconTile(
                            icon = icon,
                            tint = tint,
                            containerColor = if (iconTint != null) IconTileDefaults.washColor(tint) else Color.Transparent,
                        )
                        Spacer(Modifier.width(IconTileDefaults.Gap))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        if (subtitle != null) {
                            Text(
                                subtitle,
                                style = subtitleStyle ?: MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
        // Inset separator — past the icon tile, inset on both ends.
        if (position == CardPosition.TOP || position == CardPosition.MIDDLE) {
            val insetStart = if (icon != null) {
                hPad + 40.dp + IconTileDefaults.Gap
            } else {
                hPad
            }
            HorizontalDivider(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = insetStart, end = hPad),
                thickness = 0.5.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
    }
}

/**
 * A row that does two jobs: the body opens a screen, the switch turns the feature off
 * without going there. The chevron marks that split, and that is the only thing it is
 * for — on a plain row the whole surface is already the target, so an arrow there says
 * nothing the tap does not already say.
 */
@Composable
fun SettingsNavSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    position: CardPosition = CardPosition.SINGLE,
    animatePosition: Boolean = false,
    switchEnabled: Boolean = true,
    modifier: Modifier = Modifier,
    searchAnchor: String? = null,
) {
    SettingsItem(
        title = title,
        subtitle = subtitle,
        icon = icon,
        iconTint = iconTint,
        onClick = onClick,
        position = position,
        animatePosition = animatePosition,
        modifier = modifier,
        searchAnchor = searchAnchor,
        trailingContent = {
            Icon(
                imageVector = Symbols.ChevronRightFilled,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(AppSpace.tile))
            VerticalDivider(
                modifier = Modifier.height(30.dp),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
            )
            Spacer(Modifier.width(AppSpace.tile))
            StyledSwitch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                enabled = switchEnabled
            )
        }
    )
}

@Composable
fun SettingsSwitchItem(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    position: CardPosition = CardPosition.SINGLE,
    animatePosition: Boolean = false,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    subtitleStyle: TextStyle? = null,
    searchAnchor: String? = null,
) {
    SettingsItem(
        title = title,
        subtitle = subtitle,
        icon = icon,
        iconTint = iconTint,
        onClick = if (enabled) {
            { onCheckedChange(!checked) }
        } else {
            null
        },
        modifier = modifier,
        subtitleStyle = subtitleStyle,
        searchAnchor = searchAnchor,
        trailingContent = {
            StyledSwitch(
                checked = checked,
                onCheckedChange = null, // Handled by parent click
                enabled = enabled
            )
        },
        position = position,
        animatePosition = animatePosition
    )
}

@Composable
fun MasterSwitchCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") bordered: Boolean = false,
) {
    val hPad = settingsListHorizontalPad()
    val shape = RoundedCornerShape(ShapesV3.card)
    // Glass chrome always; the checked wash sits on top, same as GlobalAlertSettingsCard.
    val containerColor by animateColorAsState(
        targetValue = if (checked) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f)
        } else {
            Color.Transparent
        },
        label = "masterSwitchContainer"
    )
    Card(
        modifier = modifier
            .fillMaxWidth()
            .v3GlassChrome(shape),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        shape = shape,
        border = null,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        AdaptiveTrailingRow(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 84.dp)
                .clickable(enabled = enabled) { onCheckedChange(!checked) }
                .padding(horizontal = hPad, vertical = 16.dp),
            trailingContent = {
                StyledSwitch(
                    checked = checked,
                    enabled = enabled,
                    onCheckedChange = onCheckedChange
                )
            }
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(
                    icon = icon,
                    tint = if (checked) iconTint else MaterialTheme.colorScheme.onSurfaceVariant,
                    containerColor = IconTileDefaults.toggleContainerColor(iconTint, checked),
                )

                Spacer(modifier = Modifier.width(IconTileDefaults.Gap))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMediumEmphasized,)
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/**
 * The controls of one settings section that are not list rows (choices, sliders), together
 * in one card of the section's group: each a label over its control, at the rows' 16dp
 * inset. Switches stay rows around it.
 */
@Composable
fun SettingsControlsCard(
    position: CardPosition = CardPosition.SINGLE,
    animatePosition: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val hPad = settingsListHorizontalPad()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = settingsListShape(position, animatePosition),
        color = settingsListCellColor(),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        // A slider's touch target leaves ~14dp under its track and a choice keeps 12dp
        // under its buttons, so the bottom padding and the gaps are 8dp, not 16.
        Column(
            modifier = Modifier
                .animateContentSize()
                .padding(start = hPad, end = hPad, top = hPad, bottom = AppSpace.tile),
            verticalArrangement = Arrangement.spacedBy(AppSpace.tile),
            content = content
        )
    }
}

// A control inside a [SettingsControlsCard] sits in the card's 16dp padding; its search
// mark grows into half of it, so it frames the control without touching the card edge.
private val SearchAnchorInCardShape = RoundedCornerShape(ShapesV3.control)
private val SearchAnchorInCardOutset = 8.dp

/**
 * A slider in a [SettingsControlsCard], under a [SliderHeader]: [title] at the start,
 * [valueText] at the end. The header shows the value, so the track draws no tick per step:
 * at 10-50 steps they are a row of dots.
 */
@Composable
fun SettingsSlider(
    title: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    steps: Int = 0,
    modifier: Modifier = Modifier,
    searchAnchor: String? = null,
) {
    Column(
    modifier = modifier
        .fillMaxWidth()
        .settingsSearchAnchor(
            searchAnchor,
            SearchAnchorInCardShape,
            outset = SearchAnchorInCardOutset
        ),
    verticalArrangement = Arrangement.spacedBy(SliderHeaderGap)
    ) {
    SliderHeader(label = title, value = valueText)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * A choice between a few short options in a [SettingsControlsCard]: the title over a
 * [com.zkcarl.zhitang.ui.util.ConnectedButtonGroup]. With [multiSelect], [selectedOptions] holds
 * the checked ones, which carry a check mark. [maxItemsPerRow] keeps longer lists in
 * aligned rows. [titleTrailingContent] can hold a help button without enlarging the heading.
 */
@Composable
fun <T> SettingsChoice(
    title: String,
    options: List<T>,
    labels: List<String>,
    onOptionSelected: (T) -> Unit,
    selectedOption: T? = null,
    selectedOptions: List<T> = emptyList(),
    multiSelect: Boolean = false,
    modifier: Modifier = Modifier,
    maxItemsPerRow: Int = Int.MAX_VALUE,
    titleTrailingContent: (@Composable () -> Unit)? = null,
    searchAnchor: String? = null,
) {
    // The bottom padding matches the room a slider leaves under its track.
    Column(
        modifier = modifier
            .fillMaxWidth()
            .settingsSearchAnchor(searchAnchor, SearchAnchorInCardShape, outset = SearchAnchorInCardOutset)
            .padding(bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(AppSpace.row)
    ) {
        if (titleTrailingContent == null) {
            Text(title, style = MaterialTheme.typography.titleMedium)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                // Let a 48dp help target extend into the card inset and title gap,
                // keeping the same title height as the other settings choices.
                Box(Modifier.height(24.dp).wrapContentHeight(unbounded = true)) {
                    titleTrailingContent()
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(AppSpace.tile)) {
            options.chunked(maxItemsPerRow).forEach { row ->
                com.zkcarl.zhitang.ui.util.ConnectedButtonGroup(
                    options = row,
                    selectedOption = selectedOption,
                    selectedOptions = selectedOptions,
                    multiSelect = multiSelect,
                    onOptionSelected = onOptionSelected,
                    label = {},
                    labelText = { labels[options.indexOf(it)] },
                    modifier = Modifier.fillMaxWidth(),
                    selectedContainerColor = MaterialTheme.colorScheme.secondary,
                    selectedContentColor = MaterialTheme.colorScheme.onSecondary,
                    // Match the recessed unselected controls used by alert settings.
                    unselectedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f),
                    unselectedContentColor = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun DangerItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    position: CardPosition = CardPosition.SINGLE,
    severity: DangerSeverity = DangerSeverity.HIGH,
    searchAnchor: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    // Same cell base as SettingsItem so developer / danger stacks share one paper.
    val cell = settingsListCellColor()
    val containerColor = when (severity) {
        DangerSeverity.LOW -> cell
        DangerSeverity.MEDIUM -> colors.tertiaryContainer.copy(alpha = 0.16f)
            .compositeOver(cell)
        DangerSeverity.HIGH -> colors.errorContainer.copy(alpha = 0.40f)
            .compositeOver(cell)
    }
    val titleColor = if (severity == DangerSeverity.HIGH) colors.onErrorContainer else colors.onSurface
    val subtitleColor = if (severity == DangerSeverity.HIGH) colors.onErrorContainer else colors.onSurfaceVariant
    val iconColor = when (severity) {
        DangerSeverity.LOW -> colors.onSurface
        DangerSeverity.MEDIUM -> colors.tertiary
        DangerSeverity.HIGH -> colors.onErrorContainer
    }
    
    val shape = settingsListShape(position)
    val hPad = settingsListHorizontalPad()
    Surface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .settingsSearchAnchor(searchAnchor, shape),
        shape = shape,
        color = containerColor,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = 72.dp)
                .padding(horizontal = hPad, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconTile(icon = icon, tint = iconColor)
            Spacer(Modifier.width(IconTileDefaults.Gap))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    color = titleColor
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = subtitleColor
                )
            }
        }
    }
}

enum class DangerSeverity { LOW, MEDIUM, HIGH }
