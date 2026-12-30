@file:OptIn(
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.zkcarl.zhitang.ui.journal

import com.zkcarl.zhitang.ui.components.IconButtonTooltip
import androidx.compose.material3.IconButtonDefaults
import android.view.HapticFeedbackConstants
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import com.zkcarl.zhitang.ui.theme.AppRadii
import com.zkcarl.zhitang.ui.theme.AppSpace
import com.zkcarl.zhitang.ui.theme.ShapesV3
import com.zkcarl.zhitang.ui.theme.glucoseValue
import com.zkcarl.zhitang.ui.theme.metricValue
import com.zkcarl.zhitang.ui.theme.paperButtonShapes
import com.zkcarl.zhitang.ui.theme.v3FloatingGlass
import com.zkcarl.zhitang.ui.theme.v3GlassChrome
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.zkcarl.zhitang.ui.util.ExpressiveMotion
import com.zkcarl.zhitang.ui.util.GlucoseFormatter
import com.zkcarl.zhitang.ui.util.prefersReducedMotion
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zkcarl.zhitang.ui.FontScaleCap
import com.zkcarl.zhitang.ui.isAppInDarkTheme
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.RemoteIobSnapshot
import com.zkcarl.zhitang.UiRefreshBus
import kotlinx.coroutines.delay
import com.zkcarl.zhitang.data.journal.JournalEntry
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.data.journal.JournalFood
import com.zkcarl.zhitang.data.journal.JournalInsulinPreset
import com.zkcarl.zhitang.data.journal.JournalActiveInsulinSummary
import com.zkcarl.zhitang.data.journal.JournalIobCalculator
import com.zkcarl.zhitang.data.journal.MealGlucoseReview
import com.zkcarl.zhitang.data.prediction.HomeTherapyEstimate
import com.zkcarl.zhitang.ui.UndoSnackbar
import com.zkcarl.zhitang.ui.ChartViewportSnapshot
import com.zkcarl.zhitang.ui.DashboardHomeTileMinHeight
import com.zkcarl.zhitang.ui.DashboardChartSection
import com.zkcarl.zhitang.ui.GlucosePoint
import com.zkcarl.zhitang.ui.JournalTimelineRow
import com.zkcarl.zhitang.ui.ReadingRow
import com.zkcarl.zhitang.ui.ChartDataBounds
import com.zkcarl.zhitang.ui.TimeRange
import com.zkcarl.zhitang.data.TimelineExtents
import com.zkcarl.zhitang.ui.viewmodel.JournalGlucoseAnchor
import com.zkcarl.zhitang.ui.ascendingByTimestamp
import com.zkcarl.zhitang.ui.rowTrendHistory
import com.zkcarl.zhitang.ui.uniqueRowKeys
import com.zkcarl.zhitang.ui.util.ConnectedButtonGroup
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale
import com.zkcarl.zhitang.ui.symbols.Symbols
import com.zkcarl.zhitang.ui.components.scrollsUnderTopBar

private data class JournalLedgerItem(
    val timestamp: Long,
    val entries: List<JournalEntry>,
    val point: GlucosePoint?,
    /** What the row's arrow regresses over; see [rowTrendHistory]. Empty without a reading. */
    val trendHistory: List<GlucosePoint> = emptyList()
)

private data class JournalDateSection(
    val date: LocalDate,
    val label: String,
    val items: List<JournalLedgerItem>,
    /** One stable LazyColumn key per item; see [uniqueRowKeys]. */
    val keys: List<String>
)

@Composable
fun JournalScreen(
    glucoseHistory: List<GlucosePoint>,
    unit: String,
    viewMode: Int,
    graphLow: Float,
    graphHigh: Float,
    targetLow: Float,
    targetHigh: Float,
    graphSmoothingMinutes: Int,
    graphCollapseMinutes: Int,
    previewWindowMode: Int,
    calibrations: List<com.zkcarl.zhitang.data.calibration.CalibrationEntity>,
    journalEntries: List<JournalEntry>,
    journalInsulinPresets: List<JournalInsulinPreset>,
    journalFoods: List<JournalFood>,
    /** Journal rows plus temp basal for IOB; defaults to [journalEntries]. */
    journalIobEntries: List<JournalEntry>? = null,
    basalIob: JournalIobCalculator.BasalIobInput? = null,
    sensorId: String?,
    onPointClick: ((GlucosePoint) -> Unit)?,
    onJournalEntryClick: ((JournalEntry) -> Unit)?,
    onAddJournalEntry: (Long, JournalEntryType?, Float?, Float?) -> Unit,
    onAddHighFatMeal: (() -> Unit)? = null,
    onOpenFoodLibrary: () -> Unit,
    onOpenInsulinLibrary: () -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    useStatusBarsPadding: Boolean = true,
    bottomContentPadding: Dp = 104.dp,
    showEiob: Boolean = true,
    chartRangeColors: Boolean = false,
    quickAddAlwaysNow: Boolean = false,
    /**
     * The reading each entry sits on, keyed by entry timestamp — see
     * [JournalGlucoseAnchors]. [glucoseHistory] is only the stretch loaded
     * around the chart, so the ledger cannot find its readings there; null
     * falls back to searching it, for callers that still pass the whole list.
     */
    glucoseAnchors: Map<Long, JournalGlucoseAnchor>? = null,
    /** The whole store's ends; see HistoryBrowseScreen. */
    timelineExtents: TimelineExtents? = null,
    onVisibleRangeChanged: ((startMs: Long, endMs: Long) -> Unit)? = null,
    bloodPressureEnabled: Boolean = false
) {
    val view = LocalView.current
    val sortedHistory = remember(glucoseHistory) { glucoseHistory.ascendingByTimestamp() }
    val presetsById = remember(journalInsulinPresets) { journalInsulinPresets.associateBy { it.id } }
    val foodsById = remember(journalFoods) { journalFoods.associateBy { it.id } }
    var selectedChartRange by rememberSaveable { mutableStateOf(TimeRange.H3) }
    var viewportSnapshot by remember { mutableStateOf<ChartViewportSnapshot?>(null) }
    var selectedTypeFilters by rememberSaveable {
        mutableStateOf(JournalEntryType.displayRowTypes.map { it.name })
    }
    var journalSearch by rememberSaveable { mutableStateOf("") }
    var chartActionTimestamp by rememberSaveable { mutableStateOf<Long?>(null) }
    // Where the chart draws the tapped time's dot, for the journal menu to grow from.
    val chartActionAnchor = remember { com.zkcarl.zhitang.ui.ChartActionAnchor() }
    var chartActionDisplayValue by remember { mutableStateOf<Float?>(null) }
    var chartActionAmountFraction by remember { mutableStateOf<Float?>(null) }
    // Not saveable: leaving the screen by any route closes the menu, as it did the popup.
    var fabExpanded by remember { mutableStateOf(false) }

    val visibleRowTypes = remember(bloodPressureEnabled) {
        if (bloodPressureEnabled) JournalEntryType.displayRowTypes else JournalEntryType.journalRowTypes
    }
    val selectedTypes = remember(selectedTypeFilters, visibleRowTypes) {
        selectedTypeFilters.mapNotNull { name ->
            runCatching { JournalEntryType.valueOf(name) }.getOrNull()
        }.filter { it in visibleRowTypes }
    }
    val filteredEntries = remember(journalEntries, selectedTypes, journalSearch, foodsById) {
        val q = journalSearch.trim()
        journalEntries.filter { entry ->
            if (entry.type !in selectedTypes) return@filter false
            if (q.isEmpty()) return@filter true
            val haystack = buildString {
                append(entry.note.orEmpty())
                append(' ')
                append(entry.title)
                entry.foodIds.forEach { id -> append(' ').append(foodsById[id]?.displayName.orEmpty()) }
            }
            haystack.contains(q, ignoreCase = true)
        }
    }
    val sections = remember(filteredEntries, sortedHistory, glucoseAnchors) {
        buildJournalSections(filteredEntries, sortedHistory, glucoseAnchors)
    }
    // Not keyed on the history: the markers do not depend on it, and keying on
    // it rebuilt them — and so recomposed the chart — on every new reading.
    val markers = remember(filteredEntries, presetsById, foodsById, unit) {
        buildJournalChartMarkers(filteredEntries, presetsById, unit, foodsById)
    }
    val entriesById = remember(filteredEntries) { filteredEntries.associateBy { it.id } }
    val selectedPointTimestamp = viewportSnapshot?.selectedPoint?.timestamp
    val selectedDisplayGlucose = viewportSnapshot?.selectedPoint?.value

    fun clearChartAction() {
        chartActionTimestamp = null
        chartActionDisplayValue = null
        chartActionAmountFraction = null
    }

    val chromeBottom = com.zkcarl.zhitang.ui.theme.LocalMainChromeBottomInset.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                com.zkcarl.zhitang.ui.theme.lookPageFill(MaterialTheme.colorScheme.background),
            )
            .then(if (useStatusBarsPadding) Modifier.statusBarsPadding() else Modifier)
    ) {
        LazyColumn(
            state = rememberLazyListState().scrollsUnderTopBar(),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = if (showTitle) 16.dp else 8.dp,
                // Tab route: clear the overlay bar. Inside AppScaffold the local is zeroed.
                // Extra 72dp so the type filter / empty state can scroll clear of the FAB.
                bottom = bottomContentPadding + chromeBottom + 72.dp
            )
        ) {
            if (showTitle) {
                item(key = "journal-title") {
                    JournalHeader(
                        onOpenFoodLibrary = onOpenFoodLibrary,
                        onOpenInsulinLibrary = onOpenInsulinLibrary
                    )
                }
            }

            item(key = "journal-metrics") {
                JournalMetricsPanel(
                    entries = journalEntries,
                    presetsById = presetsById,
                    showEiob = showEiob,
                    isMmol = GlucoseFormatter.isMmol(unit),
                    // V3: same paper/glass tiles as the home metrics strip.
                    paperCards = true,
                    iobEntries = journalIobEntries,
                    basalIob = basalIob,
                    onAddType = { type ->
                        onAddJournalEntry(
                            journalQuickAddTimestamp(
                                selectedPointTimestamp,
                                System.currentTimeMillis(),
                                quickAddAlwaysNow
                            ),
                            type,
                            selectedDisplayGlucose.takeIf {
                                type == JournalEntryType.FINGERSTICK && !quickAddAlwaysNow
                            },
                            null
                        )
                    },
                    onEntryClick = onJournalEntryClick,
                    onOpenFoodLibrary = onOpenFoodLibrary,
                )
            }

            item(key = "journal-chart") {
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (showTitle) 324.dp else 348.dp)
                ) {
                    FontScaleCap {
                        DashboardChartSection(
                            modifier = Modifier.matchParentSize(),
                            appChartRangeColors = chartRangeColors,
                            glucoseHistory = sortedHistory,
                            dataBounds = timelineExtents?.let { ChartDataBounds(it.earliestMs, it.latestMs) },
                            onVisibleRangeChanged = onVisibleRangeChanged,
                            journalMarkers = markers,
                            graphSmoothingMinutes = graphSmoothingMinutes,
                            graphCollapseMinutes = graphCollapseMinutes,
                            previewWindowMode = previewWindowMode,
                            graphLow = graphLow,
                            graphHigh = graphHigh,
                            targetLow = targetLow,
                            targetHigh = targetHigh,
                            unit = unit,
                            viewMode = viewMode,
                            calibrations = calibrations,
                            onTimeRangeSelected = { selectedChartRange = it },
                            selectedTimeRange = selectedChartRange,
                            isExpanded = false,
                            expandedProgress = 0f,
                            onToggleExpanded = null,
                            onPointClick = {
                                clearChartAction()
                                onPointClick?.invoke(it)
                            },
                            onCalibrationClick = null,
                            onTimelineTap = { suggestion ->
                                if (chartActionTimestamp != null && !suggestion.forceMenu) {
                                    clearChartAction()
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                } else {
                                    chartActionTimestamp = suggestion.timestamp
                                    chartActionDisplayValue = suggestion.suggestedDisplayGlucose
                                    chartActionAmountFraction = suggestion.normalizedYFraction
                                    view.performHapticFeedback(
                                        if (suggestion.forceMenu) HapticFeedbackConstants.LONG_PRESS
                                        else HapticFeedbackConstants.CLOCK_TICK
                                    )
                                }
                            },
                            journalActionTimestamp = chartActionTimestamp,
                            journalActionDisplayValue = chartActionDisplayValue,
                            journalActionAnchor = chartActionAnchor,
                            onDismissJournalAction = { clearChartAction() },
                            onJournalMarkerClick = { entryId ->
                                entriesById[entryId]?.let { entry ->
                                    if (entry.type != JournalEntryType.BLOOD_PRESSURE) {
                                        onJournalEntryClick?.invoke(entry)
                                    }
                                }
                            },
                            onViewportSnapshotChanged = { viewportSnapshot = it }
                        )
                    }

                    JournalFloatingActionMenu(
                        selectedTimestamp = chartActionTimestamp,
                        anchor = chartActionAnchor,
                        onDismissRequest = { clearChartAction() },
                        onTypeSelected = { type, actionTimestamp ->
                            onAddJournalEntry(
                                actionTimestamp,
                                type,
                                chartActionDisplayValue,
                                chartActionAmountFraction
                            )
                            clearChartAction()
                            fabExpanded = false
                        }
                    )
                }
            }

            item(key = "journal-missed-meal") {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val zone = remember { ZoneId.systemDefault() }
                var hintTick by remember { mutableLongStateOf(System.currentTimeMillis()) }
                LaunchedEffect(journalEntries) {
                    while (true) {
                        hintTick = System.currentTimeMillis()
                        delay(60_000L)
                    }
                }
                val missed = remember(journalEntries, hintTick) {
                    MissedMealHint.activeHint(ctx, journalEntries, hintTick, zone)
                }
                if (missed != null) {
                    val dayEpoch = LocalDate.now(zone).toEpochDay()
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = RoundedCornerShape(AppRadii.card),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    if (missed == MissedMealHint.Kind.LUNCH) {
                                        R.string.journal_missed_meal_lunch
                                    } else {
                                        R.string.journal_missed_meal_dinner
                                    }
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            androidx.compose.material3.TextButton(
                                onClick = {
                                    MissedMealHint.dismiss(ctx, missed, dayEpoch)
                                    hintTick = System.currentTimeMillis()
                                },
                                shapes = paperButtonShapes(),
                                contentPadding = androidx.compose.material3.ButtonDefaults.TextButtonContentPadding
                            ) {
                                Text(stringResource(R.string.journal_missed_meal_dismiss))
                            }
                        }
                    }
                }
            }

            item(key = "journal-filter") {
                Spacer(modifier = Modifier.height(12.dp))
                JournalTypeFilter(
                    includeBloodPressure = bloodPressureEnabled,
                    selectedTypes = selectedTypes,
                    onToggle = { type ->
                        selectedTypeFilters = if (type in selectedTypes) {
                            selectedTypes.filterNot { it == type }.map { it.name }
                        } else {
                            (selectedTypes + type).map { it.name }
                        }
                        clearChartAction()
                    }
                )
                OutlinedTextField(
                    value = journalSearch,
                    onValueChange = { journalSearch = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, end = 72.dp),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.journal_search_hint)) },
                    shape = RoundedCornerShape(AppRadii.control),
                )
            }

            if (sections.isEmpty()) {
                item(key = "journal-empty") {
                    com.zkcarl.zhitang.ui.components.PaperEmptyState(
                        title = stringResource(
                            if (journalSearch.isNotBlank() || selectedTypes.size < visibleRowTypes.size) {
                                R.string.journal_empty_filtered
                            } else {
                                R.string.journal_empty
                            }
                        ),
                    )
                }
            } else {
                sections.forEachIndexed { sectionIndex, section ->
                    item(key = "journal-date-${section.date.toEpochDay()}") {
                        Text(
                            text = section.label,
                            modifier = Modifier.padding(
                                start = 16.dp,
                                top = if (sectionIndex == 0) 12.dp else 16.dp,
                                bottom = 8.dp
                            ),
                            style = MaterialTheme.typography.titleSmallEmphasized,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    itemsIndexed(
                        items = section.items,
                        key = { index, _ -> section.keys[index] }
                    ) { index, item ->
                        val point = item.point
                        if (point != null) {
                            ReadingRow(
                                point = point,
                                unit = unit,
                                viewMode = viewMode,
                                index = 0,
                                totalCount = section.items.size,
                                history = item.trendHistory,
                                sensorId = sensorId,
                                calibrations = calibrations,
                                journalEntries = item.entries,
                                journalPresetsById = presetsById,
                                journalFoodsById = foodsById,
                                journalChipExpanded = true,
                                onJournalEntryClick = onJournalEntryClick,
                                highlightLeadRow = false,
                                showLeadingAction = false,
                                onLeadingActionClick = {
                                    onAddJournalEntry(item.timestamp, selectedTypes.singleOrNull(), point.value, null)
                                },
                                isGroupStart = index == 0,
                                isGroupEnd = index == section.items.lastIndex,
                                dividerHorizontalInset = 0.dp,
                                onValueClick = {
                                    onAddJournalEntry(item.timestamp, selectedTypes.singleOrNull(), point.value, null)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            JournalTimelineRow(
                                timestamp = item.timestamp,
                                unit = unit,
                                journalEntries = item.entries,
                                journalPresetsById = presetsById,
                                journalFoodsById = foodsById,
                                onJournalEntryClick = onJournalEntryClick,
                                onAddJournalEntry = {
                                    onAddJournalEntry(item.timestamp, selectedTypes.singleOrNull(), null, null)
                                },
                                index = index,
                                totalCount = section.items.size,
                                dividerHorizontalInset = 0.dp,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        JournalExpandableFab(
            expanded = fabExpanded,
            onExpandedChange = {
                fabExpanded = it
                if (it) clearChartAction()
            },
            onTypeSelected = { type ->
                onAddJournalEntry(
                    journalQuickAddTimestamp(selectedPointTimestamp, System.currentTimeMillis(), quickAddAlwaysNow),
                    type,
                    selectedDisplayGlucose.takeIf { type == JournalEntryType.FINGERSTICK && !quickAddAlwaysNow },
                    null
                )
            },
            onHighFatMeal = onAddHighFatMeal,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = chromeBottom)
        )
    }
}

/**
 * Timestamp seed for quick-add entries created without an explicit chart selection.
 * Tapping "+" means "log something happening now"; the last known reading or journal
 * entry can lag minutes behind wall clock (e.g. right after resume, before the data
 * flows re-emit) and must never seed the entry. Backdating stays an explicit act:
 * selecting a chart point or using the timeline/long-press menus.
 *
 * [alwaysNow] is the opt-in journal setting: the "+" button seeds wall-clock now
 * even while a chart point is selected — a selection can silently outlive a resume
 * or tab switch, and users who only ever log in the moment never want it as a seed.
 * Backdating then goes through the editor's time field or the chart/timeline menus.
 */
private const val CHART_TOGGLE_HINT_KEY = "home_tile_chart_toggle_hint_shown"

internal fun journalQuickAddTimestamp(
    selectedPointTimestamp: Long?,
    nowMillis: Long,
    alwaysNow: Boolean = false
): Long =
    if (alwaysNow) nowMillis else selectedPointTimestamp ?: nowMillis

@Composable
private fun JournalHeader(
    onOpenFoodLibrary: () -> Unit,
    onOpenInsulinLibrary: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.journal_title),
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp),
            style = MaterialTheme.typography.displaySmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButtonTooltip(stringResource(R.string.journal_food_library)) {
                IconButton(onClick = onOpenFoodLibrary, modifier = Modifier.size(40.dp), shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        imageVector = Symbols.RestaurantFilled,
                        contentDescription = stringResource(R.string.journal_food_library),
                        tint = journalTypeColorThemed(JournalEntryType.CARBS)
                    )
                }
            }
            IconButtonTooltip(stringResource(R.string.journal_insulin_library)) {
                IconButton(onClick = onOpenInsulinLibrary, modifier = Modifier.size(40.dp), shapes = IconButtonDefaults.shapes()) {
                    Icon(
                        imageVector = Symbols.VaccinesFilled,
                        contentDescription = stringResource(R.string.journal_insulin_library),
                        tint = journalTypeColorThemed(JournalEntryType.INSULIN)
                    )
                }
            }
        }
    }
}

@Composable
internal fun JournalMetricsPanel(
    entries: List<JournalEntry>,
    presetsById: Map<Long, JournalInsulinPreset>,
    showEiob: Boolean,
    compact: Boolean = false,
    onOpenFoodLibrary: (() -> Unit)? = null,
    isMmol: Boolean = false,
    homeGlucose: (@Composable RowScope.() -> Unit)? = null,
    /**
     * Below-chart home strip: no glucose tile, quieter metric cards, fingerstick kept.
     * Prefer this over embedding glucose in the old equal-height six-grid.
     */
    auxiliaryStrip: Boolean = false,
    /** Home strip: white tiles, no tinted edge. The journal page keeps its edge. */
    paperCards: Boolean = false,
    hiddenChartTypes: Set<JournalEntryType> = emptySet(),
    onToggleChartType: ((JournalEntryType) -> Unit)? = null,
    onAddType: ((JournalEntryType) -> Unit)? = null,
    onEntryClick: ((JournalEntry) -> Unit)? = null,
    glucoseHistory: List<GlucosePoint> = emptyList(),
    /** Entries for IOB (include temp basal). Defaults to [entries]. */
    iobEntries: List<JournalEntry>? = null,
    basalIob: JournalIobCalculator.BasalIobInput? = null,
    /** Home strip: recent carb ratio, sensitivity and basal-rate estimate. */
    homeTherapyEstimate: HomeTherapyEstimate? = null,
) {
    // Tick the clock so IOB/eIOB keep decaying while the screen stays open
    // (mirrors the dashboard's journalNow ticker).
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(entries) {
        nowMillis = System.currentTimeMillis()
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val zone = remember { ZoneId.systemDefault() }
    val startOfDayMillis = remember(nowMillis, zone) {
        LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
    }
    val todaysEntries = remember(entries, startOfDayMillis, nowMillis) {
        entries.filter { it.timestamp in startOfDayMillis..nowMillis }
    }
    val insulinEntries = iobEntries ?: entries
    val localActiveInsulin = remember(insulinEntries, presetsById, nowMillis, basalIob) {
        JournalIobCalculator.buildActiveInsulinSummary(
            insulinEntries,
            presetsById,
            nowMillis,
            basalIob,
        )
    }
    // Mirrors the dashboard chip and every outbound surface. A received or
    // cleared Clone snapshot updates immediately; the ticker retires stale
    // remote state on its own.
    val iobRefreshRevision by UiRefreshBus.revision.collectAsStateWithLifecycle(initialValue = 0L)
    val remoteInsulin = remember(nowMillis, iobRefreshRevision) {
        RemoteIobSnapshot.fresh(nowMillis)
    }
    val activeInsulin = remember(localActiveInsulin, remoteInsulin) {
        when {
            remoteInsulin == null -> localActiveInsulin
            localActiveInsulin == null && remoteInsulin.iobUnits < 0.005f -> null
            else -> (localActiveInsulin ?: JournalActiveInsulinSummary(0, 0f, 0, null)).copy(
                iobUnits = remoteInsulin.iobUnits,
                eiobUnits = remoteInsulin.eiobUnits.takeIf { it.isFinite() }
                    ?: localActiveInsulin?.eiobUnits ?: 0f
            )
        }
    }
    val activeInsulinFromRemote = remoteInsulin != null && activeInsulin != null
    val iobUnits = activeInsulin?.iobUnits?.coerceAtLeast(0f) ?: 0f
    val eiobUnits = activeInsulin?.eiobUnits?.coerceAtLeast(0f) ?: 0f
    val activeUntilFormatter = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val eiobText = if (showEiob) {
        stringResource(R.string.journal_metric_eiob, formatJournalIob(eiobUnits))
    } else {
        null
    }
    val untilText = activeInsulin?.activeUntil?.let { endingAt ->
        stringResource(R.string.journal_active_insulin_until, activeUntilFormatter.format(Date(endingAt)))
    }
    val activeInsulinDetail = if (activeInsulin == null) {
        stringResource(R.string.journal_no_active_insulin)
    } else {
        listOfNotNull(eiobText, untilText).joinToString(" · ")
            .ifEmpty { stringResource(R.string.journal_active_now_percent, activeInsulin.weightedActivityPercent) }
    }
    val foodToday = todaysEntries
        .filter { it.type == JournalEntryType.CARBS }
        .sumOf { (it.amount ?: 0f).toDouble() }
        .toFloat()
    val insulinToday = todaysEntries
        .filter { it.type == JournalEntryType.INSULIN }
        .sumOf { (it.amount ?: 0f).toDouble() }
        .toFloat()
    val activityMinutesToday = todaysEntries
        .filter { it.type == JournalEntryType.ACTIVITY }
        .sumOf { (it.durationMinutes ?: 0).toInt() }
    val todaysFingersticks = remember(todaysEntries) {
        todaysEntries.filter { it.type == JournalEntryType.FINGERSTICK }
            .sortedByDescending { it.timestamp }
    }
    val todaysInsulin = remember(todaysEntries) {
        todaysEntries.filter { it.type == JournalEntryType.INSULIN }
            .sortedByDescending { it.timestamp }
    }
    val todaysFoods = remember(todaysEntries) {
        todaysEntries.filter { it.type == JournalEntryType.CARBS }
            .sortedByDescending { it.timestamp }
    }
    val lastFingerstick = remember(todaysFingersticks, entries) {
        todaysFingersticks.firstOrNull()
            ?: entries.filter { it.type == JournalEntryType.FINGERSTICK }.maxByOrNull { it.timestamp }
    }
    val fingerstickValue = lastFingerstick?.glucoseValueMgDl?.let { mgdl ->
        GlucoseFormatter.formatFromMgDl(mgdl, isMmol)
    } ?: "—"
    val fingerstickTime = lastFingerstick?.let { entry ->
        activeUntilFormatter.format(Date(entry.timestamp))
    }.orEmpty()
    val lastMeal = remember(todaysEntries, entries) {
        todaysEntries.filter { it.type == JournalEntryType.CARBS }.maxByOrNull { it.timestamp }
            ?: entries.filter { it.type == JournalEntryType.CARBS }.maxByOrNull { it.timestamp }
    }
    val mealTime = lastMeal?.let { entry ->
        activeUntilFormatter.format(Date(entry.timestamp))
    }.orEmpty()
    val view = LocalView.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val lastMealReview = remember(todaysEntries, glucoseHistory, nowMillis, isMmol) {
        todaysEntries
            .filter { it.type == JournalEntryType.CARBS }
            .maxByOrNull { it.timestamp }
            ?.let { meal ->
                val fromMs = meal.timestamp - MealGlucoseReview.SAMPLE_SLACK_MS
                val mealHistory = glucoseHistory.dropWhile { it.timestamp < fromMs }
                MealGlucoseReview.fromHistory(meal.timestamp, mealHistory, isMmol, nowMillis)
            }
    }
    val toggleChartType = onToggleChartType
    fun toggleChart(type: JournalEntryType) {
        if (toggleChartType == null) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        toggleChartType(type)
        val prefs = context.getSharedPreferences(context.packageName + "_preferences", android.content.Context.MODE_PRIVATE)
        if (!prefs.getBoolean(CHART_TOGGLE_HINT_KEY, false)) {
            prefs.edit().putBoolean(CHART_TOGGLE_HINT_KEY, true).apply()
            UndoSnackbar.notice(context.getString(R.string.journal_chart_toggle_hint))
        }
    }
    fun addType(type: JournalEntryType) {
        val add = onAddType ?: return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        add(type)
    }
    fun tileClick(type: JournalEntryType, fallback: (() -> Unit)? = null): (() -> Unit)? = when {
        onAddType != null -> ({ addType(type) })
        fallback != null -> fallback
        toggleChartType != null -> ({ toggleChart(type) })
        else -> null
    }
    fun tileLongClick(type: JournalEntryType): (() -> Unit)? =
        if (onAddType != null && toggleChartType != null) {
            { toggleChart(type) }
        } else {
            null
        }

    var expandedPanelName by rememberSaveable { mutableStateOf<String?>(null) }
    val expandedPanel = expandedPanelName?.let { name ->
        runCatching { JournalMetricPanel.valueOf(name) }.getOrNull()
    }
    fun toggleMetricPanel(panel: JournalMetricPanel) {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        expandedPanelName = if (expandedPanelName == panel.name) null else panel.name
    }
    // One shared slot under the whole tile grid — tap again to collapse, tap
    // another tile to swap content. Do not auto-dismiss IOB when the summary
    // briefly clears; the panel itself shows the empty state.
    val shownPanel = expandedPanel
    var retainedPanel by remember { mutableStateOf(JournalMetricPanel.FOOD) }
    if (shownPanel != null) retainedPanel = shownPanel
    val reduceMotion = prefersReducedMotion()
    val glucoseUnit = stringResource(if (isMmol) R.string.mmolL else R.string.mgdL)
    val cobGrams = rememberJournalCob(nowMillis, entries)
    val tileCompact = compact || auxiliaryStrip
    val stripGap = if (auxiliaryStrip || paperCards) AppSpace.tile else AppSpace.cardGap
    // Home keeps IOB and today's insulin on one tile; the journal page still splits them.
    val combineTodayInsulin = auxiliaryStrip || homeGlucose != null
    val iobCard: @Composable RowScope.() -> Unit = {
        JournalMetricCard(
            title = stringResource(R.string.journal_metric_iob),
            value = if (tileCompact) {
                formatJournalIob(iobUnits)
            } else {
                stringResource(R.string.unit_insulin_value, formatJournalIob(iobUnits))
            },
            detail = if (tileCompact) "" else activeInsulinDetail,
            // Same icon + value layout as food / fingerstick. Today's insulin sits where
            // those tiles put the clock; eIOB stays on the journal page tile.
            trailingMeta = when {
                combineTodayInsulin && tileCompact -> stringResource(
                    R.string.journal_metric_insulin_today_trailing,
                    formatJournalDose(insulinToday)
                )
                tileCompact && showEiob -> stringResource(
                    R.string.journal_metric_eiob_trailing,
                    formatJournalIob(eiobUnits)
                )
                else -> ""
            },
            icon = Symbols.VaccinesFilled,
            type = JournalEntryType.INSULIN,
            compact = tileCompact,
            quiet = auxiliaryStrip,
            edged = !paperCards,
            modifier = Modifier.weight(1f),
            chartVisible = !combineTodayInsulin || JournalEntryType.INSULIN !in hiddenChartTypes,
            expanded = shownPanel == JournalMetricPanel.IOB,
            onClick = { toggleMetricPanel(JournalMetricPanel.IOB) },
            onLongClick = if (combineTodayInsulin) tileLongClick(JournalEntryType.INSULIN) else null,
        )
    }
    val foodCard: @Composable RowScope.() -> Unit = {
        JournalMetricCard(
            title = stringResource(R.string.journal_type_food),
            // Compact strip: bare grams number + last-meal clock, matching fingerstick.
            value = if (tileCompact) {
                formatJournalMetric(foodToday, wholeNumber = true)
            } else {
                stringResource(
                    R.string.unit_carbs_value,
                    formatJournalMetric(foodToday, wholeNumber = true)
                )
            },
            detail = if (tileCompact) {
                ""
            } else {
                listOfNotNull(
                    lastMealReview?.signedDelta(isMmol)?.let { delta ->
                        stringResource(R.string.meal_review_delta, delta)
                    } ?: lastMealReview?.let {
                        if (it.windowComplete) {
                            stringResource(R.string.meal_review_waiting)
                        } else {
                            stringResource(R.string.meal_review_pending)
                        }
                    },
                    stringResource(
                        R.string.journal_events_today,
                        todaysEntries.count { it.type == JournalEntryType.CARBS }
                    )
                ).joinToString(" · ")
            },
            trailingMeta = if (tileCompact) mealTime else "",
            icon = Symbols.RestaurantFilled,
            type = JournalEntryType.CARBS,
            compact = tileCompact,
            quiet = auxiliaryStrip,
            edged = !paperCards,
            modifier = Modifier.weight(1f),
            chartVisible = JournalEntryType.CARBS !in hiddenChartTypes,
            showChartToggle = toggleChartType != null && !auxiliaryStrip,
            expanded = shownPanel == JournalMetricPanel.FOOD,
            onClick = { toggleMetricPanel(JournalMetricPanel.FOOD) },
            onLongClick = tileLongClick(JournalEntryType.CARBS)
                ?: tileClick(JournalEntryType.CARBS, onOpenFoodLibrary)
        )
    }
    val fingerstickCard: @Composable RowScope.() -> Unit = {
        JournalMetricCard(
            title = stringResource(R.string.journal_type_fingerstick),
            value = fingerstickValue,
            detail = if (tileCompact) {
                ""
            } else {
                stringResource(
                    R.string.journal_events_today,
                    todaysEntries.count { it.type == JournalEntryType.FINGERSTICK }
                )
            },
            trailingMeta = if (tileCompact) fingerstickTime else "",
            icon = Symbols.BloodtypeFilled,
            type = JournalEntryType.FINGERSTICK,
            compact = tileCompact,
            quiet = auxiliaryStrip,
            edged = !paperCards,
            modifier = Modifier.weight(1f),
            chartVisible = JournalEntryType.FINGERSTICK !in hiddenChartTypes,
            showChartToggle = toggleChartType != null && !auxiliaryStrip,
            expanded = shownPanel == JournalMetricPanel.FINGERSTICK,
            onClick = { toggleMetricPanel(JournalMetricPanel.FINGERSTICK) },
            onLongClick = tileLongClick(JournalEntryType.FINGERSTICK)
        )
    }
    val insulinCard: @Composable RowScope.() -> Unit = {
        JournalMetricCard(
            title = stringResource(R.string.journal_metric_insulin_today),
            // Compact strip: bare dose like IOB/food — unit lives in the title, not the value.
            value = if (tileCompact) {
                formatJournalDose(insulinToday)
            } else {
                stringResource(R.string.unit_insulin_value, formatJournalDose(insulinToday))
            },
            detail = if (tileCompact) "" else stringResource(R.string.journal_type_insulin),
            icon = Symbols.VaccinesFilled,
            type = JournalEntryType.INSULIN,
            compact = tileCompact,
            quiet = auxiliaryStrip,
            edged = !paperCards,
            modifier = Modifier.weight(1f),
            chartVisible = JournalEntryType.INSULIN !in hiddenChartTypes,
            showChartToggle = toggleChartType != null && !auxiliaryStrip,
            expanded = shownPanel == JournalMetricPanel.INSULIN,
            onClick = { toggleMetricPanel(JournalMetricPanel.INSULIN) },
            onLongClick = tileLongClick(JournalEntryType.INSULIN)
        )
    }
    val estimateCard: @Composable RowScope.() -> Unit = {
        JournalHomeTherapyEstimateTile(
            estimate = homeTherapyEstimate ?: HomeTherapyEstimate(),
            isMmol = isMmol,
            expanded = shownPanel == JournalMetricPanel.ESTIMATE,
            quiet = auxiliaryStrip,
            edged = !paperCards,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            onClick = { toggleMetricPanel(JournalMetricPanel.ESTIMATE) },
        )
    }
    val activityCard: @Composable RowScope.() -> Unit = {
        JournalMetricCard(
            title = stringResource(R.string.journal_metric_activity_today),
            value = stringResource(R.string.minutes_short_format, activityMinutesToday),
            detail = if (tileCompact) "" else stringResource(R.string.journal_type_activity),
            icon = Symbols.DirectionsRunFilled,
            type = JournalEntryType.ACTIVITY,
            compact = tileCompact,
            quiet = auxiliaryStrip,
            edged = !paperCards,
            modifier = Modifier.weight(1f),
            chartVisible = JournalEntryType.ACTIVITY !in hiddenChartTypes,
            showChartToggle = toggleChartType != null && !auxiliaryStrip,
            onClick = tileClick(JournalEntryType.ACTIVITY),
            onLongClick = tileLongClick(JournalEntryType.ACTIVITY)
        )
    }
    // Full tile grid first, then one shared expansion slot under it. Never insert
    // the panel between rows — that used to split the 2×2 / 3×2 and made IOB look
    // like an in-grid stretch while food opened "below".
    Column(verticalArrangement = Arrangement.spacedBy(stripGap)) {
        when {
            // Home under-chart strip: same 2×2 rhythm as the old tiles, without
            // activity (noise for most users) and without embedding glucose.
            auxiliaryStrip -> {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(stripGap),
                ) {
                    iobCard()
                    foodCard()
                }
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(stripGap),
                ) {
                    fingerstickCard()
                    estimateCard()
                }
            }
            homeGlucose != null -> {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(stripGap),
                ) {
                    homeGlucose()
                    iobCard()
                }
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(stripGap),
                ) {
                    fingerstickCard()
                    foodCard()
                }
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(stripGap),
                ) {
                    estimateCard()
                    activityCard()
                }
            }
            else -> {
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(stripGap),
                ) {
                    iobCard()
                    foodCard()
                }
                Row(
                    modifier = Modifier.height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(stripGap),
                ) {
                    insulinCard()
                    activityCard()
                }
            }
        }
        AnimatedVisibility(
            visible = shownPanel != null,
            enter = if (reduceMotion) {
                fadeIn()
            } else {
                expandVertically(
                    animationSpec = ExpressiveMotion.defaultSpatial(),
                    expandFrom = Alignment.Top,
                ) + fadeIn(ExpressiveMotion.defaultEffects())
            },
            exit = if (reduceMotion) {
                fadeOut()
            } else {
                shrinkVertically(
                    animationSpec = ExpressiveMotion.defaultSpatial(),
                    shrinkTowards = Alignment.Top,
                ) + fadeOut(ExpressiveMotion.defaultEffects())
            },
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .v3FloatingGlass(),
                shape = RoundedCornerShape(ShapesV3.card),
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
            ) {
                Crossfade(
                    targetState = retainedPanel,
                    animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
                    modifier = Modifier.animateContentSize(
                        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultSpatial()
                    ),
                    label = "journalMetricPanel",
                ) { panel ->
                    when (panel) {
                        JournalMetricPanel.IOB -> {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val summary = activeInsulin
                                if (summary == null) {
                                    Text(
                                        text = stringResource(R.string.journal_no_active_insulin),
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                } else {
                                    Text(
                                        text = buildString {
                                            append(
                                                stringResource(
                                                    R.string.journal_iob_expanded,
                                                    formatJournalIob(summary.iobUnits.coerceAtLeast(0f))
                                                )
                                            )
                                            if (showEiob) {
                                                append(" · ")
                                                append(
                                                    stringResource(
                                                        R.string.journal_eiob_expanded,
                                                        formatJournalIob(summary.eiobUnits.coerceAtLeast(0f))
                                                    )
                                                )
                                            }
                                        },
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = stringResource(
                                            R.string.journal_active_insulin_summary,
                                            summary.activeEntryCount,
                                            formatJournalDose(summary.totalUnits),
                                            summary.weightedActivityPercent
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    summary.activeUntil?.let { endingAt ->
                                        Text(
                                            text = stringResource(
                                                R.string.journal_active_insulin_until,
                                                activeUntilFormatter.format(Date(endingAt))
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (activeInsulinFromRemote) {
                                        Text(
                                            text = stringResource(R.string.journal_iob_source_remote),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = stringResource(
                                        R.string.journal_insulin_today_amount,
                                        formatJournalDose(insulinToday)
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                JournalTodayMetricRows(
                                    rows = todaysInsulin.map { entry ->
                                        val name = presetsById[entry.insulinPresetId]?.displayName
                                            ?.takeIf { it.isNotBlank() }
                                            ?: entry.title.ifBlank {
                                                stringResource(R.string.journal_type_insulin)
                                            }
                                        JournalTodayMetricRow(
                                            time = activeUntilFormatter.format(Date(entry.timestamp)),
                                            primary = stringResource(
                                                R.string.unit_insulin_value,
                                                formatJournalDose(entry.amount ?: 0f)
                                            ),
                                            secondary = name,
                                            entry = entry,
                                        )
                                    },
                                    onEntryClick = onEntryClick,
                                )
                                if (onAddType != null) {
                                    androidx.compose.material3.TextButton(
                                        onClick = {
                                            expandedPanelName = null
                                            addType(JournalEntryType.INSULIN)
                                        },
                                        shapes = paperButtonShapes(),
                                        contentPadding = androidx.compose.material3.ButtonDefaults.TextButtonContentPadding
                                    ) {
                                        Text(stringResource(R.string.journal_carb_log_action))
                                    }
                                }
                            }
                        }
                        JournalMetricPanel.FOOD -> {
                            Column(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        R.string.journal_carb_today_amount,
                                        formatJournalMetric(foodToday, wholeNumber = true)
                                    ),
                                    style = MaterialTheme.typography.titleSmall
                                )
                                cobGrams?.let { cob ->
                                    Text(
                                        text = stringResource(
                                            R.string.dashboard_cob_full,
                                            formatJournalMetric(cob, wholeNumber = false)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                lastMealReview?.signedDelta(isMmol)?.let { delta ->
                                    Text(
                                        text = stringResource(R.string.meal_review_delta, delta),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                JournalTodayMetricRows(
                                    rows = todaysFoods.map { entry ->
                                        JournalTodayMetricRow(
                                            time = activeUntilFormatter.format(Date(entry.timestamp)),
                                            primary = stringResource(
                                                R.string.unit_carbs_value,
                                                formatJournalMetric(entry.amount ?: 0f, wholeNumber = true)
                                            ),
                                            secondary = entry.title.ifBlank {
                                                entry.note?.takeIf { it.isNotBlank() }.orEmpty()
                                            },
                                            entry = entry,
                                        )
                                    },
                                    onEntryClick = onEntryClick,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    androidx.compose.material3.TextButton(
                                        onClick = {
                                            expandedPanelName = null
                                            if (onAddType != null) {
                                                addType(JournalEntryType.CARBS)
                                            } else {
                                                onOpenFoodLibrary?.invoke()
                                            }
                                        },
                                        shapes = paperButtonShapes(),
                                        contentPadding = androidx.compose.material3.ButtonDefaults.TextButtonContentPadding
                                    ) {
                                        Text(stringResource(R.string.journal_carb_log_action))
                                    }
                                    androidx.compose.material3.TextButton(
                                        onClick = {
                                            expandedPanelName = null
                                            onOpenFoodLibrary?.invoke()
                                        },
                                        shapes = paperButtonShapes(),
                                        contentPadding = androidx.compose.material3.ButtonDefaults.TextButtonContentPadding
                                    ) {
                                        Text(stringResource(R.string.journal_food_library))
                                    }
                                }
                            }
                        }
                        JournalMetricPanel.FINGERSTICK -> {
                            JournalTodayMetricDropdown(
                                summary = stringResource(
                                    R.string.journal_events_today,
                                    todaysFingersticks.size
                                ),
                                emptyText = stringResource(R.string.journal_fingerstick_today_none),
                                rows = todaysFingersticks.map { entry ->
                                    val value = entry.glucoseValueMgDl?.let { mgdl ->
                                        stringResource(
                                            R.string.journal_glucose_with_unit,
                                            GlucoseFormatter.formatFromMgDl(mgdl, isMmol),
                                            glucoseUnit
                                        )
                                    } ?: "—"
                                    JournalTodayMetricRow(
                                        time = activeUntilFormatter.format(Date(entry.timestamp)),
                                        primary = value,
                                        secondary = entry.note?.takeIf { it.isNotBlank() }.orEmpty(),
                                        entry = entry,
                                    )
                                },
                                onEntryClick = onEntryClick,
                                onLog = onAddType?.let {
                                    {
                                        expandedPanelName = null
                                        addType(JournalEntryType.FINGERSTICK)
                                    }
                                }
                            )
                        }
                        JournalMetricPanel.INSULIN -> {
                            JournalTodayMetricDropdown(
                                summary = stringResource(
                                    R.string.journal_insulin_today_amount,
                                    formatJournalDose(insulinToday)
                                ),
                                emptyText = stringResource(R.string.journal_insulin_today_none),
                                rows = todaysInsulin.map { entry ->
                                    val name = presetsById[entry.insulinPresetId]?.displayName
                                        ?.takeIf { it.isNotBlank() }
                                        ?: entry.title.ifBlank { stringResource(R.string.journal_type_insulin) }
                                    JournalTodayMetricRow(
                                        time = activeUntilFormatter.format(Date(entry.timestamp)),
                                        primary = stringResource(
                                            R.string.unit_insulin_value,
                                            formatJournalDose(entry.amount ?: 0f)
                                        ),
                                        secondary = name,
                                        entry = entry,
                                    )
                                },
                                onEntryClick = onEntryClick,
                                onLog = onAddType?.let {
                                    {
                                        expandedPanelName = null
                                        addType(JournalEntryType.INSULIN)
                                    }
                                }
                            )
                        }
                        JournalMetricPanel.ESTIMATE -> {
                            JournalHomeTherapyEstimatePanel(
                                estimate = homeTherapyEstimate ?: HomeTherapyEstimate(),
                                isMmol = isMmol,
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class JournalMetricPanel { IOB, FOOD, FINGERSTICK, INSULIN, ESTIMATE }

private data class JournalTodayMetricRow(
    val time: String,
    val primary: String,
    val secondary: String = "",
    val entry: JournalEntry? = null,
)

@Composable
private fun JournalTodayMetricRows(
    rows: List<JournalTodayMetricRow>,
    onEntryClick: ((JournalEntry) -> Unit)?,
) {
    if (rows.isEmpty()) return
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 168.dp)
            .verticalScroll(scroll),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        rows.forEach { row ->
            val entry = row.entry
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AppRadii.control))
                    .then(
                        if (onEntryClick != null && entry != null) {
                            Modifier.clickable { onEntryClick(entry) }
                        } else {
                            Modifier
                        }
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = row.time,
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum, lnum"),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = row.primary,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (row.secondary.isNotBlank()) {
                    Text(
                        text = row.secondary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalTodayMetricDropdown(
    summary: String,
    emptyText: String,
    rows: List<JournalTodayMetricRow>,
    onEntryClick: ((JournalEntry) -> Unit)? = null,
    onLog: (() -> Unit)?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = summary,
            style = MaterialTheme.typography.titleSmall
        )
        if (rows.isEmpty()) {
            Text(
                text = emptyText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            JournalTodayMetricRows(rows = rows, onEntryClick = onEntryClick)
        }
        if (onLog != null) {
            androidx.compose.material3.TextButton(
                onClick = onLog,
                shapes = paperButtonShapes(),
                contentPadding = androidx.compose.material3.ButtonDefaults.TextButtonContentPadding
            ) {
                Text(stringResource(R.string.journal_carb_log_action))
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun JournalMetricCard(
    title: String,
    value: String,
    detail: String,
    icon: ImageVector,
    secondaryTitle: String = "",
    secondaryValue: String = "",
    /** Quiet trailing meta (e.g. fingerstick clock) on the right of a single-value tile. */
    trailingMeta: String = "",
    type: JournalEntryType,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    /** Lower-saturation strip under the chart — demotes metrics vs glucose. */
    quiet: Boolean = false,
    chartVisible: Boolean = true,
    showChartToggle: Boolean = false,
    expanded: Boolean = false,
    edged: Boolean = true,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null
) {
    val tint = journalTypeColorThemed(type)
    val wash = journalTypeWash(type)
    val cardView = LocalView.current
    val reduceMotion = prefersReducedMotion()
    // Home strip / journal paper tiles: per-tile glass; tile order unchanged.
    val v3QuietGlass = quiet || !edged
    val tileShape = RoundedCornerShape(if (v3QuietGlass) ShapesV3.card else AppRadii.card)
    val container = when {
        v3QuietGlass -> Color.Transparent
        quiet -> MaterialTheme.colorScheme.surfaceContainerLow
        wash == Color.Transparent -> MaterialTheme.colorScheme.surfaceContainerLowest
        else -> wash
    }
    val selectedContainer = journalTypeSelectedContainerColor(type, container, isAppInDarkTheme())
    val containerColor by animateColorAsState(
        targetValue = if (expanded) selectedContainer else container,
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
        label = "journalMetricCardWash",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            expanded -> tint.copy(alpha = 0.78f)
            quiet -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
            else -> tint.copy(alpha = 0.45f)
        },
        animationSpec = if (reduceMotion) snap() else ExpressiveMotion.defaultEffects(),
        label = "journalMetricCardBorder",
    )
    // Compact tiles keep a minimum height, then grow with the text so large
    // fonts do not clip the value. The row uses IntrinsicSize.Min so a taller
    // neighbour stretches the pair together.
    val tileHeight = when {
        quiet || compact -> DashboardHomeTileMinHeight
        else -> null
    }
    Surface(
        modifier = modifier
            .then(
                if (tileHeight != null) {
                    Modifier
                        .heightIn(min = tileHeight)
                        .fillMaxHeight()
                } else {
                    Modifier
                }
            )
            .then(if (v3QuietGlass) Modifier.v3GlassChrome(tileShape) else Modifier)
            .clip(tileShape)
            .combinedClickable(
                enabled = onClick != null || onLongClick != null,
                onClick = { onClick?.invoke() },
                onLongClick = onLongClick?.let { longClick ->
                    {
                        cardView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        longClick()
                    }
                }
            ),
        shape = tileShape,
        color = containerColor,
        border = if (edged && !v3QuietGlass) BorderStroke(AppSpace.stroke, borderColor) else null,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(modifier = if (compact || quiet) Modifier.fillMaxWidth() else Modifier) {
            if (showChartToggle) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(4.dp)
                        .background(
                            if (chartVisible) tint else MaterialTheme.colorScheme.outlineVariant
                        )
                )
            }
            Row(
                modifier = Modifier
                    .then(if (compact || quiet) Modifier.fillMaxHeight() else Modifier)
                    .padding(
                        start = if (compact || quiet) AppSpace.tile else AppSpace.cardPad,
                        end = if (compact || quiet) AppSpace.tile else AppSpace.cardPad,
                        top = if (compact || quiet) 6.dp else AppSpace.cardPad,
                        bottom = if (compact || quiet) 6.dp else AppSpace.cardPad
                    )
                    .padding(start = if (showChartToggle) 4.dp else 0.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact || quiet) AppSpace.tile else 10.dp)
            ) {
                val dualCompact = compact && secondaryValue.isNotBlank()
                val emptyValue = value == "—" || value == "-"
                val valueColor = when {
                    emptyValue -> MaterialTheme.colorScheme.onSurfaceVariant
                    quiet -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                    chartVisible -> MaterialTheme.colorScheme.onSurface
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                if (!dualCompact) {
                    Surface(
                        modifier = Modifier.size(if (compact || quiet) 24.dp else 36.dp),
                        shape = RoundedCornerShape(if (quiet || compact) ShapesV3.control else AppRadii.control),
                        color = tint.copy(alpha = if (chartVisible) 0.18f else 0.10f),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (chartVisible) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(if (compact || quiet) 14.dp else 20.dp)
                            )
                        }
                    }
                }
                if (dualCompact) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompactMetricStack(
                            title = title,
                            value = value,
                            valueColor = valueColor,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .fillMaxHeight()
                                .padding(vertical = 4.dp)
                                .background(tint.copy(alpha = 0.28f))
                        )
                        CompactMetricStack(
                            title = secondaryTitle,
                            value = secondaryValue,
                            valueColor = valueColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = if (compact) {
                                MaterialTheme.typography.labelSmall
                            } else {
                                MaterialTheme.typography.labelMedium
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = value,
                            // metricValue only — glucoseValue is the home hero size and
                            // ellipsizes "0.0 U" / "0 分钟" into "0…" inside these tiles.
                            style = MaterialTheme.typography.metricValue,
                            color = valueColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            autoSize = TextAutoSize.StepBased(
                                minFontSize = 13.sp,
                                maxFontSize = 22.sp,
                                stepSize = 0.5.sp
                            )
                        )
                        if (detail.isNotBlank()) {
                            Text(
                                text = detail,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (trailingMeta.isNotBlank()) {
                        Text(
                            text = trailingMeta,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum, lnum"),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMetricStack(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxHeight()) {
        Text(
            text = title,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.metricValue,
            color = valueColor,
            maxLines = 1,
            softWrap = false,
            autoSize = TextAutoSize.StepBased(
                minFontSize = 13.sp,
                maxFontSize = 22.sp,
                stepSize = 0.5.sp
            )
        )
    }
}

@Composable
private fun JournalTypeFilter(
    includeBloodPressure: Boolean,
    selectedTypes: List<JournalEntryType>,
    onToggle: (JournalEntryType) -> Unit
) {
    val selectedContainerBase = MaterialTheme.colorScheme.surfaceContainerHigh
    val selectedContentColor = MaterialTheme.colorScheme.onSurface
    val unselectedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f)
    val unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant
    val dark = isAppInDarkTheme()
    ConnectedButtonGroup(
        options = if (includeBloodPressure) JournalEntryType.displayRowTypes else JournalEntryType.journalRowTypes,
        selectedOptions = selectedTypes,
        multiSelect = true,
        onOptionSelected = onToggle,
        label = { },
        icon = { it.journalActionIcon() },
        iconOnly = true,
        // Leave a seat for the bottom-end FAB so the last type chip is not covered.
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 72.dp),
        itemHeight = 44.dp,
        spacing = 3.dp,
        selectedContainerColorFor = { type ->
            journalTypeSelectedContainerColor(type, selectedContainerBase, dark)
        },
        selectedContentColorFor = { selectedContentColor },
        iconTint = { type, _ -> journalTypeColor(type, dark) },
        unselectedContainerColor = unselectedContainerColor,
        unselectedContentColor = unselectedContentColor
    )
}

private fun buildJournalSections(
    entries: List<JournalEntry>,
    points: List<GlucosePoint>,
    anchors: Map<Long, JournalGlucoseAnchor>?
): List<JournalDateSection> {
    if (entries.isEmpty()) return emptyList()
    val formatter = SimpleDateFormat("MMM d", Locale.getDefault())
    val zone = ZoneId.systemDefault()
    val items = entries
        .groupBy { it.timestamp }
        .map { (timestamp, groupedEntries) ->
            val anchor = anchors?.get(timestamp)
            val point = if (anchors != null) anchor?.point else findClosestPoint(points, timestamp)
            JournalLedgerItem(
                timestamp = timestamp,
                entries = groupedEntries.sortedByDescending { it.timestamp },
                point = point,
                trendHistory = when {
                    point == null -> emptyList()
                    anchors != null -> anchor?.trendHistory.orEmpty()
                    else -> rowTrendHistory(points, point.timestamp)
                }
            )
        }
        .sortedByDescending { it.timestamp }
    // Keys are unique across the whole list, not per section: LazyColumn requires it.
    val keys = uniqueRowKeys(items.map { "${it.timestamp}-${it.entries.joinToString(",") { entry -> entry.id.toString() }}" })
    return items
        .foldIndexed(mutableListOf<JournalDateSectionBuilder>()) { index, sections, item ->
            val date = Instant.ofEpochMilli(item.timestamp).atZone(zone).toLocalDate()
            val section = sections.lastOrNull()?.takeIf { it.date == date }
                ?: JournalDateSectionBuilder(
                    date = date,
                    label = formatter.format(Date(item.timestamp))
                ).also(sections::add)
            section.items.add(item)
            section.keys.add(keys[index])
            sections
        }
        .map { builder ->
            JournalDateSection(
                date = builder.date,
                label = builder.label,
                items = builder.items.toList(),
                keys = builder.keys.toList()
            )
        }
}

private fun findClosestPoint(
    points: List<GlucosePoint>,
    timestamp: Long,
    maxDistanceMillis: Long = 20L * 60L * 1000L
): GlucosePoint? {
    if (points.isEmpty()) return null
    val insertionIndex = points.binarySearchBy(timestamp) { it.timestamp }
        .let { if (it >= 0) it else (-it - 1) }
        .coerceIn(0, points.lastIndex)
    var closestPoint: GlucosePoint? = null
    var closestDistance = Long.MAX_VALUE
    for (candidateIndex in maxOf(0, insertionIndex - 1)..minOf(points.lastIndex, insertionIndex + 1)) {
        val candidate = points[candidateIndex]
        val distance = kotlin.math.abs(candidate.timestamp - timestamp)
        if (distance < closestDistance) {
            closestPoint = candidate
            closestDistance = distance
        }
    }
    return closestPoint.takeIf { closestDistance <= maxDistanceMillis }
}

/** Doses are entered in 0.1 U or finer steps, so a total keeps its decimals (10.5 stays 10.5). */
internal fun formatJournalDose(value: Float): String =
    java.text.DecimalFormat("0.##", java.text.DecimalFormatSymbols(Locale.getDefault())).format(value.toDouble())

/** Insulin on board is a small fractional quantity; one decimal at every size, never whole units. */
internal fun formatJournalIob(value: Float): String =
    String.format(Locale.getDefault(), "%.1f", value)

private fun formatJournalMetric(value: Float, wholeNumber: Boolean = false): String {
    val pattern = when {
        wholeNumber -> "%.0f"
        kotlin.math.abs(value) >= 10f -> "%.0f"
        else -> "%.1f"
    }
    return String.format(Locale.getDefault(), pattern, value)
}

private class JournalDateSectionBuilder(
    val date: LocalDate,
    val label: String,
    val items: MutableList<JournalLedgerItem> = mutableListOf(),
    val keys: MutableList<String> = mutableListOf()
)
