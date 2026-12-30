package com.zkcarl.zhitang.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.chart.MainSensorOwnership
import com.zkcarl.zhitang.data.calibration.CalibrationEntity
import com.zkcarl.zhitang.data.journal.JournalActiveInsulinSummary
import com.zkcarl.zhitang.data.journal.JournalChartMarker
import com.zkcarl.zhitang.data.journal.JournalEntry
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.data.prediction.GlucosePredictionSeries
import com.zkcarl.zhitang.data.prediction.StateDoseHint
import com.zkcarl.zhitang.ui.journal.JournalFloatingActionMenu
import com.zkcarl.zhitang.ui.theme.v3ChartFrostOverlay

/**
 * Shared dashboard chart + timeline journal menu for landscape and portrait.
 * Layout-specific expansion / backdrop params stay at the call site.
 */
@Composable
internal fun DashboardChartPane(
    modifier: Modifier = Modifier,
    glucoseHistory: List<GlucosePoint>,
    primarySensorId: String,
    dataBounds: ChartDataBounds?,
    onVisibleRangeChanged: (startMs: Long, endMs: Long) -> Unit,
    multiSensorDisplay: MultiSensorDisplayData,
    mainSensorOwnership: MainSensorOwnership,
    peerPredictionSeries: Map<String, List<GlucosePredictionSeries>>,
    journalMarkers: List<JournalChartMarker>,
    activeInsulinSummary: JournalActiveInsulinSummary?,
    activeCarbsGrams: Float?,
    stateDoseHint: StateDoseHint?,
    activeInsulinFromRemote: Boolean,
    showEiob: Boolean,
    appChartRangeColors: Boolean,
    predictionSeries: List<GlucosePredictionSeries>,
    graphSmoothingMinutes: Int,
    graphCollapseMinutes: Int,
    previewWindowMode: Int,
    graphLow: Float,
    graphHigh: Float,
    targetLow: Float,
    targetHigh: Float,
    unit: String,
    veryLowThreshold: Float,
    veryHighThreshold: Float,
    calibrations: List<CalibrationEntity>,
    viewMode: Int,
    selectedTimeRange: TimeRange,
    onTimeRangeSelected: (TimeRange) -> Unit,
    isExpanded: Boolean,
    expandedProgress: Float,
    chartBoostProgress: Float = 0f,
    onToggleExpanded: (() -> Unit)? = null,
    backdropBleed: Dp = 0.dp,
    backdropContentInset: Dp = 16.dp,
    headerAccessory: (@Composable (compact: Boolean) -> Unit)?,
    journalEnabled: Boolean,
    journalActionTimestamp: Long?,
    journalActionDisplayValue: Float?,
    journalActionAnchor: ChartActionAnchor,
    journalActionSuggestedGlucoseMgDl: Float?,
    journalActionSuggestedAmountFraction: Float?,
    journalEntriesById: Map<Long, JournalEntry>,
    onClearJournalAction: () -> Unit,
    onShowJournalAction: (ChartTimelineTapSuggestion) -> Unit,
    onOpenJournalEditor: (JournalEditorRequest) -> Unit,
    onRememberJournalType: (JournalEntryType) -> Unit,
    onTriggerCalibration: (CalibrationSheetState) -> Unit,
    onViewportSnapshotChanged: (ChartViewportSnapshot) -> Unit,
    healthConnectActivity: Boolean? = null,
) {
    Box(modifier = modifier.v3ChartFrostOverlay()) {
        key(Unit) {
            FontScaleCap {
                DashboardChartSection(
                    headerAccessory = headerAccessory,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 0.dp),
                    glucoseHistory = glucoseHistory,
                    primarySensorId = primarySensorId,
                    dataBounds = dataBounds,
                    onVisibleRangeChanged = onVisibleRangeChanged,
                    multiSensorDisplay = multiSensorDisplay,
                    mainSensorOwnership = mainSensorOwnership,
                    peerPredictionSeries = peerPredictionSeries,
                    journalMarkers = journalMarkers,
                    activeInsulinSummary = activeInsulinSummary,
                    activeCarbsGrams = activeCarbsGrams,
                    stateDoseHint = stateDoseHint,
                    activeInsulinFromRemote = activeInsulinFromRemote,
                    showEiob = showEiob,
                    appChartRangeColors = appChartRangeColors,
                    predictionSeries = predictionSeries,
                    graphSmoothingMinutes = graphSmoothingMinutes,
                    graphCollapseMinutes = graphCollapseMinutes,
                    previewWindowMode = previewWindowMode,
                    graphLow = graphLow,
                    graphHigh = graphHigh,
                    targetLow = targetLow,
                    targetHigh = targetHigh,
                    unit = unit,
                    veryLowThreshold = veryLowThreshold,
                    veryHighThreshold = veryHighThreshold,
                    calibrations = calibrations,
                    viewMode = viewMode,
                    onTimeRangeSelected = onTimeRangeSelected,
                    selectedTimeRange = selectedTimeRange,
                    isExpanded = isExpanded,
                    expandedProgress = expandedProgress,
                    expandedUnderlayBottom = 0.dp,
                    onToggleExpanded = onToggleExpanded,
                    chartBoostProgress = chartBoostProgress,
                    backdropBleed = backdropBleed,
                    backdropContentInset = backdropContentInset,
                    onPointClick = { point ->
                        onClearJournalAction()
                        onTriggerCalibration(
                            CalibrationSheetState.New(
                                point.value,
                                point.rawValue,
                                point.timestamp,
                                point.sensorSerial?.takeIf { it.isNotBlank() } ?: primarySensorId,
                            ),
                        )
                    },
                    onCalibrationClick = { cal ->
                        onClearJournalAction()
                        onTriggerCalibration(CalibrationSheetState.Edit(cal))
                    },
                    onTimelineTap = { suggestion ->
                        if (journalEnabled) onShowJournalAction(suggestion)
                    },
                    journalActionTimestamp = if (journalEnabled) journalActionTimestamp else null,
                    journalActionDisplayValue = if (journalEnabled) journalActionDisplayValue else null,
                    journalActionAnchor = journalActionAnchor,
                    onDismissJournalAction = onClearJournalAction,
                    onJournalMarkerClick = { entryId ->
                        journalEntriesById[entryId]?.let { entry ->
                            if (entry.type == JournalEntryType.BLOOD_PRESSURE) return@let
                            onClearJournalAction()
                            onRememberJournalType(entry.type)
                            onOpenJournalEditor(
                                JournalEditorRequest(entry.type, entry.timestamp, entry),
                            )
                        }
                    },
                    onViewportSnapshotChanged = onViewportSnapshotChanged,
                    healthConnectActivity = healthConnectActivity,
                )
            }
        }
        JournalFloatingActionMenu(
            selectedTimestamp = journalActionTimestamp?.takeIf { journalEnabled },
            anchor = journalActionAnchor,
            onDismissRequest = onClearJournalAction,
            onTypeSelected = { type, actionTimestamp ->
                onRememberJournalType(type)
                onClearJournalAction()
                onOpenJournalEditor(
                    JournalEditorRequest(
                        type = type,
                        timestamp = actionTimestamp,
                        suggestedGlucoseMgDl = journalActionSuggestedGlucoseMgDl,
                        suggestedChartAnchorGlucoseMgDl = journalActionSuggestedGlucoseMgDl,
                        suggestedAmountFraction = journalActionSuggestedAmountFraction,
                    ),
                )
            },
        )
    }
}
