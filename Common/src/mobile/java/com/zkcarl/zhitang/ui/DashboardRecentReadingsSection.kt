package com.zkcarl.zhitang.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.SensorIdentity
import com.zkcarl.zhitang.data.calibration.CalibrationEntity
import com.zkcarl.zhitang.data.journal.JournalEntry
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.data.journal.JournalInsulinPreset
import com.zkcarl.zhitang.ui.util.GlucoseFormatter

/**
 * Shared recent-readings card used by landscape and portrait dashboard layouts.
 * Portrait may supply [onBaselineHeightMeasured] for the lead row's height budget.
 */
@Composable
internal fun DashboardRecentReadingsSection(
    recentReadings: List<GlucosePoint>,
    unit: String,
    viewMode: Int,
    onViewHistory: () -> Unit,
    leadingRows: (@Composable () -> Unit)?,
    recentReadingsTrendHistory: List<GlucosePoint>,
    recentReadingDeltas: List<ReadingDelta?>,
    recentReadingDeltaTexts: List<String?>,
    recentReadingPeers: List<List<GlucosePoint>>,
    peerSeriesById: Map<String, PeerSensorSeries>,
    multiSensorActive: Boolean,
    sensorName: String,
    calibrations: List<CalibrationEntity>,
    recentReadingJournalEntries: Map<Long, List<JournalEntry>>,
    journalPresetsById: Map<Long, JournalInsulinPreset>,
    journalEnabled: Boolean,
    lastJournalType: JournalEntryType,
    sensorViewModes: Map<String, Int>,
    onJournalEntryClick: (JournalEntry) -> Unit,
    onOpenJournalEditor: (JournalEditorRequest) -> Unit,
    onClearJournalAction: () -> Unit,
    onTriggerCalibration: (CalibrationSheetState) -> Unit,
    onDeleteReading: ((GlucosePoint) -> Unit)?,
    onBaselineHeightMeasured: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    RecentReadingsCard(
        recentReadings = recentReadings,
        unit = unit,
        viewMode = viewMode,
        footerLabel = stringResource(R.string.historyname),
        onViewHistory = onViewHistory,
        leadingRows = leadingRows,
    ) { index, item ->
        ReadingRow(
            point = item,
            unit = unit,
            viewMode = viewMode,
            index = index,
            totalCount = recentReadings.size,
            history = recentReadingsTrendHistory,
            deltaText = recentReadingDeltaTexts.getOrNull(index),
            deltaRateMgdlPerMinute = recentReadingDeltas.getOrNull(index)?.rateMgdlPerMinute,
            peerReadings = recentReadingPeers.getOrNull(index).orEmpty(),
            peerSeries = peerSeriesById,
            multiSensorActive = multiSensorActive,
            sensorId = sensorName,
            calibrations = calibrations,
            journalEntries = recentReadingJournalEntries[item.timestamp].orEmpty(),
            journalPresetsById = journalPresetsById,
            journalChipExpanded = false,
            onJournalEntryClick = onJournalEntryClick,
            highlightLeadRow = false,
            showLeadingAction = journalEnabled,
            leadingActionEmphasis = if (index == 0) 1f else 0.38f,
            onLeadingActionClick = if (journalEnabled) {
                {
                    onClearJournalAction()
                    val rowGlucoseMgDl = if (GlucoseFormatter.isMmol(unit)) {
                        GlucoseFormatter.mmolToMg(item.value)
                    } else {
                        item.value
                    }
                    onOpenJournalEditor(
                        JournalEditorRequest(
                            type = lastJournalType,
                            timestamp = item.timestamp,
                            suggestedGlucoseMgDl = rowGlucoseMgDl,
                            suggestedChartAnchorGlucoseMgDl = rowGlucoseMgDl
                                .takeIf { lastJournalType == JournalEntryType.FINGERSTICK },
                        ),
                    )
                }
            } else {
                null
            },
            onValueClick = {
                onClearJournalAction()
                onTriggerCalibration(
                    CalibrationSheetState.New(
                        item.value,
                        item.rawValue,
                        item.timestamp,
                        item.sensorSerial?.takeIf { it.isNotBlank() } ?: sensorName,
                    ),
                )
            },
            onSensorValueClick = { reading ->
                onClearJournalAction()
                val readingSensorId = reading.sensorSerial?.takeIf { it.isNotBlank() } ?: sensorName
                val readingViewMode = sensorViewModes.entries.firstOrNull { (sensorId, _) ->
                    SensorIdentity.matches(sensorId, readingSensorId)
                }?.value ?: viewMode
                onTriggerCalibration(
                    CalibrationSheetState.New(
                        auto = reading.value,
                        raw = reading.rawValue,
                        timestamp = reading.timestamp,
                        sensorId = readingSensorId,
                        viewModeOverride = readingViewMode,
                    ),
                )
            },
            onDeleteReading = onDeleteReading,
            onBaselineHeightMeasured = if (index == 0) onBaselineHeightMeasured else null,
            modifier = modifier,
        )
    }
}
