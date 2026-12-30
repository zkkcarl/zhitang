@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.zkcarl.zhitang.ui

import android.app.Activity
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.key
import androidx.compose.material3.WideNavigationRail
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zkcarl.zhitang.ui.util.LargestFittingSize
import com.zkcarl.zhitang.ui.util.labelSizes
import com.zkcarl.zhitang.ui.util.rememberAdaptiveWindowMetrics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.navigation.NavBackStackEntry
import com.zkcarl.zhitang.ui.theme.AppStyle
import com.zkcarl.zhitang.ui.theme.LocalV3GlassElevated
import com.zkcarl.zhitang.ui.theme.ProvideChromeHaze
import com.zkcarl.zhitang.ui.theme.liquidAtmosphere
import com.zkcarl.zhitang.ui.theme.v3ChromeBlur
import com.zkcarl.zhitang.ui.theme.v3ChromeSource
import com.zkcarl.zhitang.ui.util.ExpressiveMotion
import com.zkcarl.zhitang.ui.util.PremiumTransitions
import com.zkcarl.zhitang.ui.util.prefersReducedMotion
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.platform.LocalLayoutDirection
import com.zkcarl.zhitang.InsulinPenManager
import com.zkcarl.zhitang.RestrictedMode
import com.zkcarl.zhitang.ui.restricted.LocalRequestFullMode
import com.zkcarl.zhitang.ui.restricted.RestrictedModeRoutes
import com.zkcarl.zhitang.ui.restricted.RestrictedModeSettingsScreen
import com.zkcarl.zhitang.ui.restricted.RestrictedPinSetupScreen
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.SensorIdentity
import com.zkcarl.zhitang.data.journal.JournalEntry
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.ui.components.AppScaffold
import com.zkcarl.zhitang.ui.components.AppTopBar
import com.zkcarl.zhitang.ui.components.LocalNavigationTapCatcher
import com.zkcarl.zhitang.ui.components.NavigationTapCatcher
import com.zkcarl.zhitang.ui.components.NavigationTapCatcherLayer
import com.zkcarl.zhitang.ui.journal.JournalDoseProfile
import com.zkcarl.zhitang.ui.journal.JournalEntrySheet
import com.zkcarl.zhitang.ui.journal.JournalFoodLibraryScreen
import com.zkcarl.zhitang.ui.journal.JournalInsulinLibraryScreen
import com.zkcarl.zhitang.ui.journal.JournalCalculationsSettingsScreen
import com.zkcarl.zhitang.ui.journal.JournalEntryTypesSettingsScreen
import com.zkcarl.zhitang.ui.journal.JournalScreen
import com.zkcarl.zhitang.ui.journal.JournalSettingsScreen
import com.zkcarl.zhitang.ui.viewmodel.DashboardViewModel
import com.zkcarl.zhitang.ui.isAppInDarkTheme
import com.zkcarl.zhitang.ui.symbols.Symbols

sealed class CalibrationSheetState {
    object Hidden : CalibrationSheetState()
    data class New(
        val auto: Float,
        val raw: Float,
        val timestamp: Long,
        val sensorId: String,
        val viewModeOverride: Int? = null
    ) : CalibrationSheetState()
    data class Edit(val entity: com.zkcarl.zhitang.data.calibration.CalibrationEntity) : CalibrationSheetState()
}

internal data class JournalEditorRequest(
    val type: JournalEntryType,
    val timestamp: Long,
    val existingEntry: JournalEntry? = null,
    val suggestedGlucoseMgDl: Float? = null,
    val suggestedChartAnchorGlucoseMgDl: Float? = null,
    val suggestedAmountFraction: Float? = null,
    val presetNote: String? = null,
    val presetDurationMinutes: Int? = null
)

@Composable
private fun DashboardRoute(
    dashboardViewModel: DashboardViewModel,
    navController: androidx.navigation.NavController,
    onTriggerCalibration: (CalibrationSheetState) -> Unit
) {
    val calibrations by com.zkcarl.zhitang.data.calibration.CalibrationManager.calibrations.collectAsStateWithLifecycle()

    DashboardScreen(
        viewModel = dashboardViewModel,
        calibrations = calibrations,
        onNavigateToCalibrations = { navController.navigate("calibrations") },
        onNavigateToHistory = { navController.navigate("history") },
        onNavigateToMqAccount = { navController.navigate(ShareFollowRoutes.MQ_ACCOUNT) },
        onNavigateToReadiness = { navController.navigate(SettingsRoutes.CGM_READINESS) },
        onNavigateToAppUpdates = { navController.navigate(SettingsRoutes.APP_UPDATES) },
        onNavigateToQuietWindow = { navController.navigate(SettingsRoutes.ALERTS) },
        onNavigateToPredictionModelProfile = {
            navController.navigate(SettingsRoutes.PREDICTIVE_MODEL_PROFILE)
        },
        // Placed as a tab tap would, so the bar keeps working from there.
        onNavigateToSensors = {
            navController.navigate("sensors") {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        },
        onNavigateToFoodLibrary = { navController.navigate(SettingsRoutes.JOURNAL_FOODS) },
        onTriggerCalibration = onTriggerCalibration
    )
}

@Composable
private fun HistoryRoute(
    dashboardViewModel: DashboardViewModel,
    title: String,
    browseMode: TimelineBrowseMode,
    onBack: (() -> Unit)?,
    onTriggerCalibration: (CalibrationSheetState) -> Unit,
//    initialShowReadingRows: Boolean = true
) {
    // The merged cross-sensor timeline — the previous sensor's calibrated
    // readings, imports and older device data stay visible across a sensor
    // swap — loaded around the chart's viewport plus the live tail. The chart
    // reports where it is looking through onVisibleRangeChanged and the view
    // model loads accordingly; the store's ends come from timelineExtents.
    val glucoseHistory by dashboardViewModel.glucoseHistory.collectAsStateWithLifecycle()
    val timelineExtents by dashboardViewModel.timelineExtents.collectAsStateWithLifecycle()
    val unit by dashboardViewModel.unit.collectAsStateWithLifecycle()
    val viewMode by dashboardViewModel.viewMode.collectAsStateWithLifecycle()
    val sensorName by dashboardViewModel.sensorName.collectAsStateWithLifecycle()
    val graphLow by dashboardViewModel.graphLow.collectAsStateWithLifecycle()
    val graphHigh by dashboardViewModel.graphHigh.collectAsStateWithLifecycle()
    val targetLow by dashboardViewModel.targetLow.collectAsStateWithLifecycle()
    val targetHigh by dashboardViewModel.targetHigh.collectAsStateWithLifecycle()
    val chartSmoothingMinutes by dashboardViewModel.chartSmoothingMinutes.collectAsStateWithLifecycle()
    val dataSmoothingTargets by dashboardViewModel.dataSmoothingTargets.collectAsStateWithLifecycle()
    val visualSmoothingMinutes = com.zkcarl.zhitang.DataSmoothing.graphSmoothingMinutes(
        smoothingMinutes = chartSmoothingMinutes,
        targets = dataSmoothingTargets
    )
    val evaluationSmoothingMinutes = com.zkcarl.zhitang.DataSmoothing.localSmoothingMinutes(
        smoothingMinutes = chartSmoothingMinutes,
        targets = dataSmoothingTargets
    )
    val dataSmoothingCausal by dashboardViewModel.dataSmoothingCausal.collectAsStateWithLifecycle()
    val visualCollapseMinutes = com.zkcarl.zhitang.DataSmoothing.graphCollapseMinutes(chartSmoothingMinutes, dataSmoothingTargets)
    val previewWindowMode by dashboardViewModel.previewWindowMode.collectAsStateWithLifecycle()
    val journalEnabled by dashboardViewModel.journalEnabled.collectAsStateWithLifecycle()
    val journalDoseCalculatorEnabled by dashboardViewModel.journalDoseCalculatorEnabled.collectAsStateWithLifecycle()
    val journalFoodMacrosEnabled by dashboardViewModel.journalFoodMacrosEnabled.collectAsStateWithLifecycle()
    val journalFoodLibraryEnabled by dashboardViewModel.journalFoodLibraryEnabled.collectAsStateWithLifecycle()
    val journalFoodOnlineEnabled by dashboardViewModel.journalFoodOnlineEnabled.collectAsStateWithLifecycle()
    val journalMealPhotoEnabled by dashboardViewModel.journalMealPhotoEnabled.collectAsStateWithLifecycle()
    val journalMealPhotoEndpointUrl by dashboardViewModel.journalMealPhotoEndpointUrl.collectAsStateWithLifecycle()
    val journalEntries by dashboardViewModel.journalEntries.collectAsStateWithLifecycle()
    val journalHealthConnectBloodPressureEnabled by dashboardViewModel.journalHealthConnectBloodPressureEnabled.collectAsStateWithLifecycle()
    val journalHealthConnectRestingHeartRateEnabled by dashboardViewModel.journalHealthConnectRestingHeartRateEnabled.collectAsStateWithLifecycle()
    val healthConnectBloodPressure = rememberHealthConnectBloodPressure(
        enabled = journalHealthConnectBloodPressureEnabled,
        pairRestingPulse = journalHealthConnectRestingHeartRateEnabled,
    )
    val activityChartHistory = LocalActivityChartHistory.current
    val bloodPressureFallbackTitle = stringResource(R.string.journal_type_blood_pressure)
    val journalInsulinPresets by dashboardViewModel.journalInsulinPresets.collectAsStateWithLifecycle()
    val journalFoods by dashboardViewModel.journalFoods.collectAsStateWithLifecycle()
    val journalQuickAddAlwaysNow by dashboardViewModel.journalQuickAddAlwaysNow.collectAsStateWithLifecycle()
    val appChartRangeColorsEnabled by dashboardViewModel.glucoseAppChartRangeColorsEnabled.collectAsStateWithLifecycle()
    val rowsShowDelta by dashboardViewModel.dashboardRowsShowDelta.collectAsStateWithLifecycle()
    val deltaIntervalMinutes by dashboardViewModel.deltaIntervalMinutes.collectAsStateWithLifecycle()
    val predictionCarbRatioGramsPerUnit by dashboardViewModel.predictionCarbRatioGramsPerUnit.collectAsStateWithLifecycle()
    val predictionInsulinSensitivityMgDlPerUnit by dashboardViewModel.predictionInsulinSensitivityMgDlPerUnit.collectAsStateWithLifecycle()
    val predictionModelProfile by dashboardViewModel.predictionModelProfile.collectAsStateWithLifecycle()
    val predictionDoseTargetMgDl by dashboardViewModel.predictionDoseTargetMgDl.collectAsStateWithLifecycle()
    val calibrations by com.zkcarl.zhitang.data.calibration.CalibrationManager.calibrations.collectAsStateWithLifecycle()
    var journalEditorRequest by remember { mutableStateOf<JournalEditorRequest?>(null) }
    var lastJournalType by rememberSaveable { mutableStateOf(JournalEntryType.INSULIN) }
    val restricted by RestrictedMode.state.collectAsStateWithLifecycle()
    val fullModeGuard = com.zkcarl.zhitang.ui.restricted.rememberFullModeGuard()
    val journalGuard = com.zkcarl.zhitang.ui.restricted.rememberRestrictedJournalGuard()
    // Restricted again with the editor open (an adult left it a minute): close it.
    LaunchedEffect(restricted.canEditJournal) {
        if (!restricted.canEditJournal) journalEditorRequest = null
    }

    // Journal entries are time-bound user events (insulin, food, fingersticks);
    // they must stay visible across sensor swaps. The History route deliberately
    // does NOT scope them by the current sensor — otherwise the previous
    // sensor's period goes empty as soon as a replacement is paired.
    val scopedJournalEntries = remember(
        journalEntries,
        journalHealthConnectBloodPressureEnabled,
        healthConnectBloodPressure,
        bloodPressureFallbackTitle,
    ) {
        if (!journalHealthConnectBloodPressureEnabled) {
            journalEntries
        } else {
            com.zkcarl.zhitang.mergeJournalEntriesWithBloodPressure(
                journalEntries,
                healthConnectBloodPressure,
                bloodPressureFallbackTitle,
            )
        }
    }

    HistoryBrowseScreen(
        glucoseHistory = glucoseHistory,
        unit = unit,
        viewMode = viewMode,
        sensorId = sensorName,
        graphLow = graphLow,
        graphHigh = graphHigh,
        targetLow = targetLow,
        targetHigh = targetHigh,
        graphSmoothingMinutes = visualSmoothingMinutes,
        evaluationSmoothingMinutes = evaluationSmoothingMinutes,
        evaluationCausal = dataSmoothingCausal,
        graphCollapseMinutes = visualCollapseMinutes,
        previewWindowMode = previewWindowMode,
        calibrations = calibrations,
        title = title,
        browseMode = browseMode,
        chartRangeColors = appChartRangeColorsEnabled,
//        initialShowReadingRows = initialShowReadingRows,
        journalEnabled = journalEnabled,
        journalEntries = scopedJournalEntries,
        journalInsulinPresets = journalInsulinPresets,
        journalFoods = journalFoods,
        quickAddAlwaysNow = journalQuickAddAlwaysNow,
        showRowDelta = rowsShowDelta,
        deltaIntervalMinutes = deltaIntervalMinutes,
        timelineExtents = timelineExtents,
        onVisibleRangeChanged = { startMs, endMs ->
            dashboardViewModel.onChartViewportChanged(startMs, endMs)
            activityChartHistory?.requestBloodPressureRange(startMs, endMs)
            activityChartHistory?.requestRestingHeartRateRange(startMs, endMs)
        },
        rangeSummaryFlow = dashboardViewModel::timelineRangeSummaryFlow,
        onBack = onBack,
        onPointClick = { point ->
            onTriggerCalibration(
                CalibrationSheetState.New(
                    point.value,
                    point.rawValue,
                    point.timestamp,
                    point.sensorSerial?.takeIf { it.isNotBlank() } ?: sensorName
                )
            )
        },
        // Restricted mode: deleting readings is data clearing, and stays hidden.
        onDeleteReading = if (restricted.canClearData) {
            { point -> dashboardViewModel.deleteHistoryReading(point, sensorName) }
        } else {
            null
        },
        onJournalEntryClick = { entry ->
            if (entry.type == JournalEntryType.BLOOD_PRESSURE) return@HistoryBrowseScreen
            val open = {
                lastJournalType = entry.type
                journalEditorRequest = JournalEditorRequest(entry.type, entry.timestamp, entry)
            }
            if (restricted.canEditJournal) open() else fullModeGuard(open)
        },
        onAddJournalEntry = if (!restricted.canEditJournal) null else { timestamp, suggestedType, suggestedDisplayGlucose ->
            val type = suggestedType ?: lastJournalType
            val suggestedGlucoseMgDl = suggestedDisplayGlucose?.let {
                if (com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmol(unit)) {
                    com.zkcarl.zhitang.ui.util.GlucoseFormatter.mmolToMg(it)
                } else {
                    it
                }
            }
            lastJournalType = type
            journalEditorRequest = JournalEditorRequest(
                type = type,
                timestamp = timestamp,
                suggestedGlucoseMgDl = suggestedGlucoseMgDl,
                suggestedChartAnchorGlucoseMgDl = suggestedGlucoseMgDl
                    .takeIf { type == JournalEntryType.FINGERSTICK }
            )
        }
    )

    journalEditorRequest?.let { request ->
        JournalEntrySheet(
            unit = unit,
            selectedTimestamp = request.timestamp,
            suggestedGlucoseMgDl = request.suggestedGlucoseMgDl,
            suggestedChartAnchorGlucoseMgDl = request.suggestedChartAnchorGlucoseMgDl,
            suggestedAmountFraction = request.suggestedAmountFraction,
            presetNote = request.presetNote,
            presetDurationMinutes = request.presetDurationMinutes,
            insulinPresets = journalInsulinPresets,
            foods = journalFoods,
            foodLibraryEnabled = journalFoodLibraryEnabled,
            foodOnlineEnabled = journalFoodOnlineEnabled,
            mealPhotoEnabled = journalMealPhotoEnabled,
            mealPhotoEndpointUrl = journalMealPhotoEndpointUrl.ifBlank { null },
            foodMacrosEnabled = journalFoodMacrosEnabled,
            doseJournalEntries = scopedJournalEntries,
            doseProfile = JournalDoseProfile(
                enabled = journalEnabled && journalDoseCalculatorEnabled,
                carbRatioGramsPerUnit = predictionCarbRatioGramsPerUnit,
                insulinSensitivityMgDlPerUnit = predictionInsulinSensitivityMgDlPerUnit,
                foodMacrosEnabled = journalFoodMacrosEnabled,
                modelProfile = predictionModelProfile,
                targetMgDl = predictionDoseTargetMgDl
            ),
            initialType = request.type,
            existingEntry = request.existingEntry,
            onDismiss = { journalEditorRequest = null },
            onSave = { input ->
                journalGuard.save(request.existingEntry, listOf(input.type)) {
                    dashboardViewModel.saveJournalEntry(input)
                    lastJournalType = input.type
                    journalEditorRequest = null
                }
            },
            onSaveEntries = { inputs ->
                journalGuard.save(request.existingEntry, inputs.map { it.type }) {
                    inputs.forEach(dashboardViewModel::saveJournalEntry)
                    inputs.firstOrNull()?.let { lastJournalType = it.type }
                    journalEditorRequest = null
                }
            },
            onDelete = { entryId ->
                journalGuard.delete {
                    dashboardViewModel.deleteJournalEntry(entryId)
                    journalEditorRequest = null
                }
            },
            sensorSerialProvider = { sensorName.ifBlank { null } }
        )
    }
}

@Composable
private fun JournalRoute(
    dashboardViewModel: DashboardViewModel,
    navController: androidx.navigation.NavController,
    onTriggerCalibration: (CalibrationSheetState) -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = true,
    useStatusBarsPadding: Boolean = true,
    bottomContentPadding: Dp = 104.dp
) {
    val glucoseHistory by dashboardViewModel.glucoseHistory.collectAsStateWithLifecycle()
    val timelineExtents by dashboardViewModel.timelineExtents.collectAsStateWithLifecycle()
    // The ledger's readings come from bounded reads around the entries, not from
    // the loaded list; nothing else needs them, so they start with this screen.
    LaunchedEffect(dashboardViewModel) { dashboardViewModel.ensureJournalGlucoseAnchorsObserved() }
    val journalGlucoseAnchors by dashboardViewModel.journalGlucoseAnchors.collectAsStateWithLifecycle()
    val unit by dashboardViewModel.unit.collectAsStateWithLifecycle()
    val viewMode by dashboardViewModel.viewMode.collectAsStateWithLifecycle()
    val sensorName by dashboardViewModel.sensorName.collectAsStateWithLifecycle()
    val graphLow by dashboardViewModel.graphLow.collectAsStateWithLifecycle()
    val graphHigh by dashboardViewModel.graphHigh.collectAsStateWithLifecycle()
    val targetLow by dashboardViewModel.targetLow.collectAsStateWithLifecycle()
    val targetHigh by dashboardViewModel.targetHigh.collectAsStateWithLifecycle()
    val chartSmoothingMinutes by dashboardViewModel.chartSmoothingMinutes.collectAsStateWithLifecycle()
    val dataSmoothingTargets by dashboardViewModel.dataSmoothingTargets.collectAsStateWithLifecycle()
    val visualSmoothingMinutes = com.zkcarl.zhitang.DataSmoothing.graphSmoothingMinutes(
        smoothingMinutes = chartSmoothingMinutes,
        targets = dataSmoothingTargets
    )
    val evaluationSmoothingMinutes = com.zkcarl.zhitang.DataSmoothing.localSmoothingMinutes(
        smoothingMinutes = chartSmoothingMinutes,
        targets = dataSmoothingTargets
    )
    val visualCollapseMinutes = com.zkcarl.zhitang.DataSmoothing.graphCollapseMinutes(chartSmoothingMinutes, dataSmoothingTargets)
    val previewWindowMode by dashboardViewModel.previewWindowMode.collectAsStateWithLifecycle()
    val journalEnabled by dashboardViewModel.journalEnabled.collectAsStateWithLifecycle()
    val journalDoseCalculatorEnabled by dashboardViewModel.journalDoseCalculatorEnabled.collectAsStateWithLifecycle()
    val journalFoodMacrosEnabled by dashboardViewModel.journalFoodMacrosEnabled.collectAsStateWithLifecycle()
    val journalFoodLibraryEnabled by dashboardViewModel.journalFoodLibraryEnabled.collectAsStateWithLifecycle()
    val journalFoodOnlineEnabled by dashboardViewModel.journalFoodOnlineEnabled.collectAsStateWithLifecycle()
    val journalMealPhotoEnabled by dashboardViewModel.journalMealPhotoEnabled.collectAsStateWithLifecycle()
    val journalMealPhotoEndpointUrl by dashboardViewModel.journalMealPhotoEndpointUrl.collectAsStateWithLifecycle()
    val journalEntries by dashboardViewModel.journalEntries.collectAsStateWithLifecycle()
    val journalHealthConnectBloodPressureEnabled by dashboardViewModel.journalHealthConnectBloodPressureEnabled.collectAsStateWithLifecycle()
    val journalHealthConnectRestingHeartRateEnabled by dashboardViewModel.journalHealthConnectRestingHeartRateEnabled.collectAsStateWithLifecycle()
    val healthConnectBloodPressure = rememberHealthConnectBloodPressure(
        enabled = journalHealthConnectBloodPressureEnabled,
        pairRestingPulse = journalHealthConnectRestingHeartRateEnabled,
    )
    val activityChartHistory = LocalActivityChartHistory.current
    val bloodPressureFallbackTitle = stringResource(R.string.journal_type_blood_pressure)
    val scopedJournalEntries = remember(
        journalEntries,
        journalHealthConnectBloodPressureEnabled,
        healthConnectBloodPressure,
        bloodPressureFallbackTitle,
    ) {
        if (!journalHealthConnectBloodPressureEnabled) {
            journalEntries
        } else {
            com.zkcarl.zhitang.mergeJournalEntriesWithBloodPressure(
                journalEntries,
                healthConnectBloodPressure,
                bloodPressureFallbackTitle,
            )
        }
    }
    val journalTempBasals by dashboardViewModel.journalTempBasals.collectAsStateWithLifecycle()
    val journalInsulinPresets by dashboardViewModel.journalInsulinPresets.collectAsStateWithLifecycle()
    val journalFoods by dashboardViewModel.journalFoods.collectAsStateWithLifecycle()
    val journalEiobDisplayEnabled by dashboardViewModel.journalEiobDisplayEnabled.collectAsStateWithLifecycle()
    val journalQuickAddAlwaysNow by dashboardViewModel.journalQuickAddAlwaysNow.collectAsStateWithLifecycle()
    val highFatMealLabel = stringResource(R.string.journal_high_fat_meal)
    val appChartRangeColorsEnabled by dashboardViewModel.glucoseAppChartRangeColorsEnabled.collectAsStateWithLifecycle()
    val predictionCarbRatioGramsPerUnit by dashboardViewModel.predictionCarbRatioGramsPerUnit.collectAsStateWithLifecycle()
    val predictionInsulinSensitivityMgDlPerUnit by dashboardViewModel.predictionInsulinSensitivityMgDlPerUnit.collectAsStateWithLifecycle()
    val predictionModelProfile by dashboardViewModel.predictionModelProfile.collectAsStateWithLifecycle()
    val basalProfile by dashboardViewModel.basalProfile.collectAsStateWithLifecycle()
    val basalProfileSaved by dashboardViewModel.basalProfileSaved.collectAsStateWithLifecycle()
    val predictionDoseTargetMgDl by dashboardViewModel.predictionDoseTargetMgDl.collectAsStateWithLifecycle()
    val calibrations by com.zkcarl.zhitang.data.calibration.CalibrationManager.calibrations.collectAsStateWithLifecycle()
    var journalEditorRequest by remember { mutableStateOf<JournalEditorRequest?>(null) }
    var lastJournalType by rememberSaveable { mutableStateOf(JournalEntryType.INSULIN) }
    val journalGuard = com.zkcarl.zhitang.ui.restricted.rememberRestrictedJournalGuard()
    val journalIobEntries = remember(journalEntries, journalTempBasals) {
        if (journalTempBasals.isEmpty()) journalEntries else journalEntries + journalTempBasals
    }
    val journalRouteContext = LocalContext.current
    val basalPdCurve = remember(basalProfileSaved) {
        val prefs = journalRouteContext.getSharedPreferences(
            com.zkcarl.zhitang.settings.SettingsRegistry.FILE,
            android.content.Context.MODE_PRIVATE,
        )
        com.zkcarl.zhitang.data.prediction.BasalPdCurve.load(prefs)
    }
    val basalIobInput = remember(basalProfile, basalProfileSaved, basalPdCurve) {
        com.zkcarl.zhitang.data.journal.JournalIobCalculator.BasalIobInput(
            profile = basalProfile,
            profileConfigured = basalProfileSaved,
            curvePoints = basalPdCurve,
        )
    }

    fun openJournalEditor(
        timestamp: Long,
        suggestedType: JournalEntryType?,
        suggestedDisplayGlucose: Float?,
        suggestedAmountFraction: Float? = null
    ) {
        val type = suggestedType ?: lastJournalType
        val suggestedGlucoseMgDl = suggestedDisplayGlucose?.let {
            if (com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmol(unit)) {
                com.zkcarl.zhitang.ui.util.GlucoseFormatter.mmolToMg(it)
            } else {
                it
            }
        }
        lastJournalType = type
        journalEditorRequest = JournalEditorRequest(
            type = type,
            timestamp = timestamp,
            suggestedGlucoseMgDl = suggestedGlucoseMgDl,
            suggestedChartAnchorGlucoseMgDl = suggestedGlucoseMgDl
                .takeIf { type == JournalEntryType.FINGERSTICK || suggestedAmountFraction != null },
            suggestedAmountFraction = suggestedAmountFraction
        )
    }

    JournalScreen(
        glucoseHistory = glucoseHistory,
        unit = unit,
        viewMode = viewMode,
        graphLow = graphLow,
        graphHigh = graphHigh,
        targetLow = targetLow,
        targetHigh = targetHigh,
        graphSmoothingMinutes = visualSmoothingMinutes,
        graphCollapseMinutes = visualCollapseMinutes,
        previewWindowMode = previewWindowMode,
        calibrations = calibrations,
        journalEntries = scopedJournalEntries,
        journalInsulinPresets = journalInsulinPresets,
        journalFoods = journalFoods,
        journalIobEntries = journalIobEntries,
        basalIob = basalIobInput,
        sensorId = sensorName,
        onPointClick = { point ->
            onTriggerCalibration(
                CalibrationSheetState.New(
                    point.value,
                    point.rawValue,
                    point.timestamp,
                    point.sensorSerial?.takeIf { it.isNotBlank() } ?: sensorName
                )
            )
        },
        onJournalEntryClick = { entry ->
            if (entry.type != JournalEntryType.BLOOD_PRESSURE) {
                lastJournalType = entry.type
                journalEditorRequest = JournalEditorRequest(entry.type, entry.timestamp, entry)
            }
        },
        onAddJournalEntry = { timestamp, suggestedType, suggestedDisplayGlucose, suggestedAmountFraction ->
            openJournalEditor(timestamp, suggestedType, suggestedDisplayGlucose, suggestedAmountFraction)
        },
        onAddHighFatMeal = {
            lastJournalType = JournalEntryType.CARBS
            journalEditorRequest = JournalEditorRequest(
                type = JournalEntryType.CARBS,
                timestamp = System.currentTimeMillis(),
                presetNote = highFatMealLabel,
                presetDurationMinutes = 200
            )
        },
        onOpenFoodLibrary = { navController.navigate(SettingsRoutes.JOURNAL_FOODS) },
        onOpenInsulinLibrary = { navController.navigate(SettingsRoutes.JOURNAL_INSULIN) },
        modifier = modifier,
        showTitle = showTitle,
        useStatusBarsPadding = useStatusBarsPadding,
        bottomContentPadding = bottomContentPadding,
        showEiob = journalEiobDisplayEnabled,
        chartRangeColors = appChartRangeColorsEnabled,
        quickAddAlwaysNow = journalQuickAddAlwaysNow,
        glucoseAnchors = journalGlucoseAnchors,
        timelineExtents = timelineExtents,
        onVisibleRangeChanged = { startMs, endMs ->
            dashboardViewModel.onChartViewportChanged(startMs, endMs)
            activityChartHistory?.requestBloodPressureRange(startMs, endMs)
            activityChartHistory?.requestRestingHeartRateRange(startMs, endMs)
        },
        bloodPressureEnabled = journalHealthConnectBloodPressureEnabled,
    )

    journalEditorRequest?.let { request ->
        JournalEntrySheet(
            unit = unit,
            selectedTimestamp = request.timestamp,
            suggestedGlucoseMgDl = request.suggestedGlucoseMgDl,
            suggestedChartAnchorGlucoseMgDl = request.suggestedChartAnchorGlucoseMgDl,
            suggestedAmountFraction = request.suggestedAmountFraction,
            presetNote = request.presetNote,
            presetDurationMinutes = request.presetDurationMinutes,
            insulinPresets = journalInsulinPresets,
            foods = journalFoods,
            foodLibraryEnabled = journalFoodLibraryEnabled,
            foodOnlineEnabled = journalFoodOnlineEnabled,
            mealPhotoEnabled = journalMealPhotoEnabled,
            mealPhotoEndpointUrl = journalMealPhotoEndpointUrl.ifBlank { null },
            foodMacrosEnabled = journalFoodMacrosEnabled,
            doseJournalEntries = journalEntries,
            doseProfile = JournalDoseProfile(
                enabled = journalEnabled && journalDoseCalculatorEnabled,
                carbRatioGramsPerUnit = predictionCarbRatioGramsPerUnit,
                insulinSensitivityMgDlPerUnit = predictionInsulinSensitivityMgDlPerUnit,
                foodMacrosEnabled = journalFoodMacrosEnabled,
                modelProfile = predictionModelProfile,
                targetMgDl = predictionDoseTargetMgDl
            ),
            initialType = request.type,
            existingEntry = request.existingEntry,
            onDismiss = { journalEditorRequest = null },
            onSave = { input ->
                journalGuard.save(request.existingEntry, listOf(input.type)) {
                    dashboardViewModel.saveJournalEntry(input)
                    lastJournalType = input.type
                    journalEditorRequest = null
                }
            },
            onSaveEntries = { inputs ->
                journalGuard.save(request.existingEntry, inputs.map { it.type }) {
                    inputs.forEach(dashboardViewModel::saveJournalEntry)
                    inputs.firstOrNull()?.let { lastJournalType = it.type }
                    journalEditorRequest = null
                }
            },
            onDelete = { entryId ->
                journalGuard.delete {
                    dashboardViewModel.deleteJournalEntry(entryId)
                    journalEditorRequest = null
                }
            },
            sensorSerialProvider = { sensorName.ifBlank { null } }
        )
    }
}

@Composable
private fun JournalSettingsHistoryRoute(
    dashboardViewModel: DashboardViewModel,
    navController: androidx.navigation.NavController,
    onTriggerCalibration: (CalibrationSheetState) -> Unit
) {
    AppScaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.journal_title),
                onNavigateBack = { navController.popBackStack() },
            )
        }
    ) { padding ->
        JournalRoute(
            dashboardViewModel = dashboardViewModel,
            navController = navController,
            onTriggerCalibration = onTriggerCalibration,
            modifier = Modifier.padding(padding),
            showTitle = false,
            useStatusBarsPadding = false,
            bottomContentPadding = 28.dp
        )
    }
}

@Composable
private fun CalibrationListRoute(
    dashboardViewModel: DashboardViewModel,
    navController: androidx.navigation.NavController,
    onTriggerCalibration: (CalibrationSheetState) -> Unit
) {
    // The sensor being calibrated is the current one, so the reading to prefill
    // from is its own newest — not the first element of a list, which was the
    // oldest reading in the store.
    val latestReading by dashboardViewModel.currentSensorLatestReading.collectAsStateWithLifecycle()
    val unit by dashboardViewModel.unit.collectAsStateWithLifecycle()
    val viewMode by dashboardViewModel.viewMode.collectAsStateWithLifecycle()
    val currentGlucose by dashboardViewModel.currentGlucose.collectAsStateWithLifecycle()
    val sensorName by dashboardViewModel.sensorName.collectAsStateWithLifecycle()

    val isMmol = com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmol(unit)

    com.zkcarl.zhitang.ui.calibration.CalibrationListScreen(
        navController = navController,
        isMmol = isMmol,
        viewMode = viewMode,
        sensorId = sensorName,
        onAdd = {
            val latest = latestReading
            val autoVal = latest?.value ?: com.zkcarl.zhitang.GlucoseValueParser.parseFirstOrZero(currentGlucose)
            val rawVal = latest?.rawValue ?: autoVal
            onTriggerCalibration(
                CalibrationSheetState.New(
                    autoVal,
                    rawVal,
                    latest?.timestamp ?: System.currentTimeMillis(),
                    latest?.sensorSerial?.takeIf { it.isNotBlank() } ?: sensorName
                )
            )
        },
        onEdit = { entity ->
            onTriggerCalibration(CalibrationSheetState.Edit(entity))
        },
        onOpenModelTable = {
            val current = navController.currentDestination?.route
            val route = if (current?.startsWith("settings/") == true) {
                "settings/calibrations/model-table"
            } else {
                "calibrations/model-table"
            }
            navController.navigate(route)
        }
    )
}

@Composable
private fun CalibrationModelTableRoute(
    dashboardViewModel: DashboardViewModel,
    navController: androidx.navigation.NavController,
    onTriggerCalibration: (CalibrationSheetState) -> Unit
) {
    val unit by dashboardViewModel.unit.collectAsStateWithLifecycle()
    val viewMode by dashboardViewModel.viewMode.collectAsStateWithLifecycle()
    val sensorName by dashboardViewModel.sensorName.collectAsStateWithLifecycle()

    com.zkcarl.zhitang.ui.calibration.CalibrationModelTableScreen(
        navController = navController,
        isMmol = com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmol(unit),
        viewMode = viewMode,
        sensorId = sensorName,
        onEdit = { entity ->
            onTriggerCalibration(CalibrationSheetState.Edit(entity))
        }
    )
}

@Composable
private fun CalibrationSheetHost(
    sheetState: CalibrationSheetState,
    dashboardViewModel: DashboardViewModel,
    onDismiss: () -> Unit,
    onNavigateToCalibrations: () -> Unit
) {
    if (sheetState is CalibrationSheetState.Hidden) return

    val multiSensorDisplay by dashboardViewModel.multiSensorDisplay.collectAsStateWithLifecycle()
    val unit by dashboardViewModel.unit.collectAsStateWithLifecycle()
    val viewMode by dashboardViewModel.viewMode.collectAsStateWithLifecycle()
    val sensorViewModes by dashboardViewModel.sensorViewModes.collectAsStateWithLifecycle()

    data class SheetInit(
        val auto: Float,
        val raw: Float,
        val timestamp: Long,
        val sensorId: String?,
        val viewMode: Int
    )

    val init = when (sheetState) {
        is CalibrationSheetState.New -> SheetInit(
            auto = sheetState.auto,
            raw = sheetState.raw,
            timestamp = sheetState.timestamp,
            sensorId = sheetState.sensorId.takeIf { it.isNotBlank() },
            viewMode = sheetState.viewModeOverride ?: viewMode
        )
        is CalibrationSheetState.Edit -> SheetInit(
            auto = sheetState.entity.sensorValue,
            raw = sheetState.entity.sensorValueRaw,
            timestamp = sheetState.entity.timestamp,
            sensorId = sheetState.entity.sensorId.takeIf { it.isNotBlank() },
            viewMode = if (sheetState.entity.isRawMode) 1 else 0
        )
        CalibrationSheetState.Hidden -> SheetInit(0f, 0f, 0L, null, viewMode)
    }

    // The sheet reads the timeline around the moment it is set to — the
    // nearest reading, and the trend leading up to it. That moment moves as
    // the user edits the time or picks an earlier calibration, so the window
    // follows it: six hours each side, re-centred once the moment leaves the
    // inner half of what is loaded.
    var sheetWindowCenter by remember(init.timestamp) { mutableStateOf(init.timestamp) }
    val sheetWindow = remember(sheetWindowCenter) {
        val half = CALIBRATION_SHEET_WINDOW_HALF_MS
        sheetWindowCenter - half to sheetWindowCenter + half
    }
    val windowedHistory by remember(sheetWindow) {
        dashboardViewModel.mergedWindowFlow(sheetWindow.first, sheetWindow.second)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val sheetHistory = remember(windowedHistory, multiSensorDisplay, init.sensorId) {
        val sensorId = init.sensorId
        val source = if (sensorId.isNullOrBlank()) {
            windowedHistory
        } else {
            val primarySerial = windowedHistory.lastOrNull()?.sensorSerial
            if (primarySerial == null || SensorIdentity.matches(sensorId, primarySerial)) {
                windowedHistory
            } else {
                multiSensorDisplay.seriesFor(sensorId)?.points.orEmpty()
            }
        }
        source.map { com.zkcarl.zhitang.GlucosePoint(it.timestamp, it.value, it.rawValue) }
    }

    com.zkcarl.zhitang.ui.calibration.CalibrationBottomSheet(
        onDismiss = onDismiss,
        initialValueAuto = init.auto,
        initialValueRaw = init.raw,
        initialTimestamp = init.timestamp,
        glucoseHistory = sheetHistory,
        isMmol = com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmol(unit),
        viewMode = sensorViewModes.entries.firstOrNull { (sensorId, _) ->
            init.sensorId != null && SensorIdentity.matches(sensorId, init.sensorId)
        }?.value ?: init.viewMode,
        sensorId = init.sensorId
            ?: SensorIdentity.resolveMainSensor()
            ?: return,
        onNavigateToHistory = {
            onDismiss()
            onNavigateToCalibrations()
        },
        onSelectedTimestampChanged = { selected ->
            val quarter = CALIBRATION_SHEET_WINDOW_HALF_MS / 2
            if (selected < sheetWindowCenter - quarter || selected > sheetWindowCenter + quarter) {
                sheetWindowCenter = selected
            }
        }
    )
}

/** How far each side of its moment the calibration sheet reads the timeline. */
private const val CALIBRATION_SHEET_WINDOW_HALF_MS = 6L * 60L * 60L * 1000L

/**
 * The size the tab labels share when the system's text is enlarged: the largest that shows every
 * one of them whole, so one long label does not stand out smaller than its neighbours. Never
 * smaller than they are at the default text size; past that, a label too long shrinks alone.
 */
@Composable
internal fun rememberNavigationLabelSize(labels: List<String>): TextUnit {
    val style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp)
    val density = LocalDensity.current.withFontScaleAtMost(DENSE_FONT_SCALE_CAP)
    val slotWidth = rememberAdaptiveWindowMetrics().widthDp.dp / labels.size.coerceAtLeast(1) -
        NavigationLabelGutter * 2
    val textMeasurer = rememberTextMeasurer()
    return remember(labels, style, density, slotWidth) {
        if (density.fontScale <= 1f) return@remember style.fontSize
        val slotPx = with(density) { slotWidth.toPx() }
        val sizes = labelSizes(
            largest = style.fontSize,
            default = style.fontSize,
            smallest = style.fontSize,
            density = density
        )
        sizes.firstOrNull { size ->
            labels.all { label ->
                textMeasurer.measure(
                    text = label,
                    style = style.copy(fontSize = size),
                    softWrap = false,
                    maxLines = 1,
                    density = density
                ).size.width <= slotPx
            }
        } ?: sizes.last()
    }
}

/** ShortNavigationBar's top-icon items only pad vertically; this keeps labels off each other. */
private val NavigationLabelGutter = 6.dp

@Composable
private fun TabSelectedWash(
    selected: Boolean,
    content: @Composable () -> Unit,
) {
    if (com.zkcarl.zhitang.ui.theme.isAppStyleApple()) {
        Box(
            modifier = Modifier.size(width = 48.dp, height = 28.dp),
            contentAlignment = Alignment.Center,
            content = { content() },
        )
        return
    }
    val wash by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = ExpressiveMotion.fastEffects(),
        label = "TabSelectedWash",
    )
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isAppInDarkTheme()) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f * wash)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = wash)
                },
            ),
        contentAlignment = Alignment.Center,
        content = { content() },
    )
}

@Composable
internal fun AdaptiveNavigationLabel(text: String, fontSize: TextUnit) {
    val regularStyle = MaterialTheme.typography.labelSmall.copy(fontSize = fontSize, letterSpacing = 0.sp)
    val defaultFontSize = MaterialTheme.typography.labelSmall.fontSize
    val compactFontSize = MaterialTheme.typography.labelSmall.fontSize
    val density = LocalDensity.current
    val autoSize = remember(compactFontSize, defaultFontSize, fontSize, density) {
        LargestFittingSize(
            labelSizes(
                largest = fontSize,
                default = defaultFontSize,
                smallest = compactFontSize,
                density = density
            )
        )
    }

    // ShortNavigationBar queries intrinsic sizes; a BoxWithConstraints label cannot provide them.
    // Reserve the label gutter before auto-sizing, without shrinking the item's full-width
    // touch target.
    Text(
        text = text,
        modifier = Modifier.padding(horizontal = NavigationLabelGutter),
        style = regularStyle,
        autoSize = autoSize,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun MainApp(
    themeMode: ThemeMode,
    onThemeChanged: (ThemeMode) -> Unit,
    appStyle: AppStyle = AppStyle.V3,
    onAppStyleChanged: (AppStyle) -> Unit = {},
) {
    PackageMigrationNotice()
    val licenseContext = LocalContext.current
    LaunchedEffect(Unit) {
        while (true) {
            com.zkcarl.zhitang.license.LicenseManager.refresh(licenseContext)
            kotlinx.coroutines.delay(20_000)
        }
    }
    // Readings and alarms stay available without a license; FeatureGate only
    // locks paid extras (Nightscout upload, floating window, advanced sharing).
    MainAppContent(
        themeMode = themeMode,
        onThemeChanged = onThemeChanged,
        appStyle = appStyle,
        onAppStyleChanged = onAppStyleChanged,
    )
}

@Composable
private fun MainAppContent(
    themeMode: ThemeMode,
    onThemeChanged: (ThemeMode) -> Unit,
    appStyle: AppStyle,
    onAppStyleChanged: (AppStyle) -> Unit,
) {
    val navController = rememberNavController()
    val dashboardViewModel: DashboardViewModel = viewModel()

    // Hoisted Calibration Sheet State
    var calibrationSheetState by remember { mutableStateOf<CalibrationSheetState>(CalibrationSheetState.Hidden) }

    // Restricted mode: the switch to full mode lives on the Settings tab. Something closed
    // that was reached by navigating (a locked screen, calibration) opens Settings and carries
    // on, back where it was asked from, once full mode is on.
    val restricted by RestrictedMode.state.collectAsStateWithLifecycle()
    var pendingFullModeAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var fullModeReturnRoute by remember { mutableStateOf<String?>(null) }
    val requestFullMode: (() -> Unit) -> Unit = { action ->
        if (!RestrictedMode.isLocked()) {
            action()
        } else {
            fullModeReturnRoute = navController.currentDestination?.route
            pendingFullModeAction = action
            navController.navigate("settings") {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
            }
        }
    }

    val onTriggerCalibration: (CalibrationSheetState) -> Unit = { state ->
        if (RestrictedMode.current().canCalibrate) {
            calibrationSheetState = state
        } else {
            requestFullMode { calibrationSheetState = state }
        }
    }
    LaunchedEffect(restricted.canCalibrate) {
        if (!restricted.canCalibrate) calibrationSheetState = CalibrationSheetState.Hidden
    }
    val navigationTapCatcher = remember { NavigationTapCatcher() }
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Handle back button to exit app when on start destination
    val currentBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = currentBackStackEntry?.destination?.route
    val journalEnabledForChart by dashboardViewModel.journalEnabled.collectAsStateWithLifecycle()
    val healthConnectActivityEnabled by dashboardViewModel.journalHealthConnectActivityEnabled.collectAsStateWithLifecycle()
    val healthConnectBloodPressureEnabled by dashboardViewModel.journalHealthConnectBloodPressureEnabled.collectAsStateWithLifecycle()
    val heartRateChartView by dashboardViewModel.heartRateChartView.collectAsStateWithLifecycle()
    val restingHeartRateEnabled by dashboardViewModel.journalHealthConnectRestingHeartRateEnabled.collectAsStateWithLifecycle()
    val activityChartHistory = rememberActivityChartHistory(
        enabled = journalEnabledForChart && healthConnectActivityEnabled,
        chartVisible = activityChartRouteVisible(currentRoute),
        heartRate = heartRateChartView != HeartRateChartView.OFF,
        bloodPressure = healthConnectBloodPressureEnabled,
        restingHeartRate = restingHeartRateEnabled,
    )

    fun collectionModeForRoute(route: String?): DashboardViewModel.CollectionMode = when (route) {
        "dashboard", "sensors", "settings" -> DashboardViewModel.CollectionMode.DASHBOARD
        "stats" -> DashboardViewModel.CollectionMode.INACTIVE
        "history",
        "journal",
        "settings/journal/history",
        "calibrations",
        "settings/calibrations",
        "calibrations/model-table",
        "settings/calibrations/model-table" -> DashboardViewModel.CollectionMode.FULL_HISTORY
        else -> when {
            route?.startsWith("sensors/") == true -> DashboardViewModel.CollectionMode.DASHBOARD
            route?.startsWith("settings/") == true -> DashboardViewModel.CollectionMode.DASHBOARD
            else -> DashboardViewModel.CollectionMode.INACTIVE
        }
    }

    LifecycleStartEffect(currentRoute, dashboardViewModel) {
        dashboardViewModel.setCollectionMode(collectionModeForRoute(currentRoute))
        onStopOrDispose {
            dashboardViewModel.setCollectionMode(DashboardViewModel.CollectionMode.INACTIVE)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        dashboardViewModel.onResume()
    }

    // Full mode lasts while the app is in use; a minute away and it is restricted again.
    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        RestrictedMode.onAppForegrounded()
        // Xiaomi Band: catch up history / flush when returning to foreground.
        com.zkcarl.zhitang.xiaomi.XiaomiBandGlucosePush.onAppForegrounded()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { RestrictedMode.onAppBackgrounded() }

    // The one gate for every way a screen opens — tabs, dashboard links, notification taps.
    // A closed screen reached while restricted goes to Settings, where full mode is switched
    // on, and opens once it is; one left open when the session locks again just closes.
    var gateWasLocked by remember { mutableStateOf(restricted.locked) }
    LaunchedEffect(restricted, currentRoute) {
        // The live state, not the collected one: unlocking and navigating happen in one
        // tap, and the collected value can still read "locked" for that frame.
        val live = RestrictedMode.current()
        val justLocked = live.locked && !gateWasLocked
        gateWasLocked = live.locked
        if (live.locked && !RestrictedModeRoutes.isOpenWhileLocked(currentRoute, live.config)) {
            val blocked = currentRoute
            navController.popBackStack(navController.graph.findStartDestination().id, inclusive = false)
            if (!justLocked && blocked != null) {
                requestFullMode { navController.navigate(blocked) { launchSingleTop = true } }
            }
        }
    }

    // Full mode switched on from Settings: back to where it was asked for, then carry on.
    LaunchedEffect(restricted.locked) {
        if (restricted.locked) return@LaunchedEffect
        val action = pendingFullModeAction ?: return@LaunchedEffect
        val back = fullModeReturnRoute
        pendingFullModeAction = null
        fullModeReturnRoute = null
        if (back != null && back != "settings" && navController.currentDestination?.route == "settings") {
            navController.navigate(back) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
        action()
    }
    // Left Settings without switching: what was waiting is dropped, so unlocking later from
    // the tab does not suddenly run it.
    // The live destination, not the captured one: the gate above runs in the same frame for
    // a closed route and has already moved on to Settings.
    LaunchedEffect(currentRoute) {
        val live = navController.currentDestination?.route
        if (live != null && live != "settings") {
            pendingFullModeAction = null
            fullModeReturnRoute = null
        }
    }

    // The TalkBack legacy menus live outside Compose, on MainActivity's back stack, and reach
    // every setting. Left open when the session locks again, they are closed the way Back
    // would close them: the menus and everything opened from them.
    LaunchedEffect(restricted.locked) {
        if (restricted.locked && com.zkcarl.zhitang.LegacyScreensAccess.menusOn) {
            var steps = 0
            while (com.zkcarl.zhitang.MainActivity.onbacknr() > 0 && steps++ < 32) {
                com.zkcarl.zhitang.MainActivity.doonback()
            }
        }
    }

    // A screen asked for from outside Compose — a notification's tap — is parked in
    // PendingNavigation by MainActivity and taken here, so it works from a cold start.
    // It is placed directly above the dashboard, as a tab tap would place it, so the
    // bar keeps working: whatever was open is popped (state saved), Back returns to
    // the dashboard, and the dashboard tab is one tap away.
    LaunchedEffect(navController) {
        PendingNavigation.route.collect { route ->
            if (route != null) {
                runCatching {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                    }
                }
                PendingNavigation.consume()
            }
        }
    }

    // The pen receiver is a manifest component switched by a setting; line it up with
    // the settings once per start, for an upgrade or a restored backup.
    LaunchedEffect(Unit) {
        InsulinPenManager.syncBackgroundReceiver(context)
    }

    BackHandler(enabled = currentRoute == "dashboard") {
        // OPTION 1 (Current): Traditional Android - Back button exits/destroys app
        (context as? Activity)?.finish()

        // OPTION 2 (Alternative): Modern UX - Back = Home (minimizes instead of destroying)
        // Uncomment below to make Back button minimize the app instead of destroying it.
        // This keeps the app in memory like pressing Home, avoiding reload delay.
        // (context as? Activity)?.moveTaskToBack(true)
    }

    // Navigation Items Logic (Shared)
    // Map subpages to their parent top-level destination
    fun getParentRoute(route: String?): String? = when {
        route == null -> null
        route.startsWith("settings/") -> "settings"
        route.startsWith("sensors/") -> "sensors"
        route == "history" -> "dashboard"
        route == "journal" -> "dashboard"
        route == "calibrations" || route.startsWith("calibrations/") -> "dashboard"
        else -> null
    }

    val onNavigate = { route: String ->
        val parentOfCurrent = getParentRoute(currentRoute)
        val isOnSubpageOf = parentOfCurrent == route

        when {
            // If we're on a subpage of the clicked nav item, pop back to it
            isOnSubpageOf -> navController.popBackStack(route, inclusive = false)
            // If we're on a different top-level or subpage, navigate normally
            currentRoute != route -> navController.navigate(route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
            // Already on the destination. Tapping the tab you are already on is how people
            // back out of a mode, so let it close Arrange rather than doing nothing.
            else -> com.zkcarl.zhitang.ui.stats.StatsArrangeMode.close()
        }
    }

    // Define items for use in both Bar and Rail
    data class NavItem(
        val route: String,
        val label: String,
        val selectedIcon: ImageVector,
        val unselectedIcon: ImageVector,
        val glyph: TabGlyph
    )
    val navItems = buildList {
        add(NavItem("dashboard", stringResource(R.string.dashboard), Symbols.LegendToggle, Symbols.LegendToggle, TabGlyph.DASHBOARD))
        add(NavItem("stats", stringResource(R.string.statistics_title), Symbols.BarChart, Symbols.BarChart, TabGlyph.STATISTICS))
        add(NavItem("sensors", stringResource(R.string.sensor), Symbols.Sensors, Symbols.Sensors, TabGlyph.SENSORS))
        add(NavItem("settings", stringResource(R.string.settings), Symbols.Settings, Symbols.Settings, TabGlyph.SETTINGS))
    }
    val selectedNavRoute = navItems.firstOrNull {
        it.route == currentRoute || it.route == getParentRoute(currentRoute)
    }?.route
    // Before the graph has its first route nothing is selected yet; the icons must not
    // read that first selection as a tab switch.
    val selectionKnown = currentRoute != null
    val navigationTick = rememberNavigationTick()
    val onNavItemClick = { route: String ->
        if (route != selectedNavRoute) navigationTick.play()
        if (restricted.locked && !RestrictedModeRoutes.isOpenWhileLocked(route, restricted.config)) {
            requestFullMode { onNavigate(route) }
        } else {
            onNavigate(route)
        }
    }
    // The Settings tab carries a small "open in full" mark while the phone is restricted: it
    // opens to the page where full mode is switched on.
    val tabLocked = { route: String -> restricted.locked && route == "settings" }
    // Pushed routes (settings children, journal, …) densify Tab/Rail frost; root tabs stay open.
    val chromeElevated = getParentRoute(currentRoute) != null

    // One NavHost in one place for both orientations. Rotation is handled by this activity
    // (configChanges), so the composition survives it; two NavHosts — one beside a rail, one
    // above a bar — meant every rotation disposed the open screen and rebuilt it from scratch.
    // The rail or the bar comes and goes around it; the NavHost keeps its slot.
    // Every deletion's Undo snackbar, from any screen or sheet (see UndoSnackbar).
    val undoSnackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    UndoSnackbarEffect(undoSnackbarHostState)

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val tabBarHeight = 64.dp
    // Collapsed M3 wide rail width — keep in sync with the overlay rail below.
    val chromeRailWidth = 80.dp
    // Tab overlays content so Haze can blur scroll-under pixels; lists read this inset.
    val chromeBottomInset = if (!isLandscape) tabBarHeight + navBarBottom else 0.dp

    ProvideChromeHaze(
        enabled = appStyle == AppStyle.V3 || appStyle == AppStyle.LIQUID,
        bottomInset = chromeBottomInset,
    ) {
    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0), // Child screens apply their own insets.
        containerColor = if (appStyle == AppStyle.LIQUID) {
            Color.Transparent
        } else {
            MaterialTheme.colorScheme.background
        },
        snackbarHost = {
            androidx.compose.material3.SnackbarHost(
                hostState = undoSnackbarHostState,
                // Portrait: overlay tab clears the gesture area. Landscape has no bar.
                modifier = if (isLandscape) {
                    Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                } else {
                    Modifier.padding(bottom = chromeBottomInset)
                }
            )
        },
        // Overlay Tab/Rail below — Scaffold bottomBar stays empty so content scrolls underneath.
        bottomBar = {},
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(
                    if (appStyle == AppStyle.LIQUID) {
                        Modifier.liquidAtmosphere()
                    } else {
                        Modifier
                    },
                ),
        ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .v3ChromeSource()
        ) {
            if (isLandscape) {
                Spacer(modifier = Modifier.width(chromeRailWidth))
            }
            CompositionLocalProvider(
                LocalNavigationTapCatcher provides navigationTapCatcher,
                LocalRequestFullMode provides requestFullMode,
                LocalActivityChartHistory provides activityChartHistory,
            ) {
                val reduceMotion = prefersReducedMotion()
                val pageEnter = if (reduceMotion) {
                    PremiumTransitions.pageMuted()
                } else {
                    PremiumTransitions.pageEnterV3()
                }
                val pageExit = if (reduceMotion) {
                    PremiumTransitions.pageMutedOut()
                } else {
                    PremiumTransitions.pageExitV3()
                }
                // No bottom pad — content paints under the overlay Tab for Haze.
                val layoutDir = LocalLayoutDirection.current
                val hostPadding = PaddingValues(
                    start = innerPadding.calculateStartPadding(layoutDir),
                    top = innerPadding.calculateTopPadding(),
                    end = innerPadding.calculateEndPadding(layoutDir),
                    bottom = 0.dp,
                )
                NavHost(
                    navController = navController,
                    startDestination = "dashboard",
                    modifier = Modifier
                        .weight(1f)
                        .padding(hostPadding)
                        .consumeWindowInsets(hostPadding),
                    // Quiet page crossfade — V3 adds a 0.98 spring scale; reduced-motion mutes.
                    enterTransition = { pageEnter },
                    exitTransition = { pageExit },
                    popEnterTransition = { pageEnter },
                    popExitTransition = { pageExit },
                ) {
                    appDestinations(
                        navController = navController,
                        dashboardViewModel = dashboardViewModel,
                        themeMode = themeMode,
                        onThemeChanged = onThemeChanged,
                        appStyle = appStyle,
                        onAppStyleChanged = onAppStyleChanged,
                        onTriggerCalibration = onTriggerCalibration,
                    )
                }
            }
        }
        if (!isLandscape) {
            val navLabelSize = rememberNavigationLabelSize(navItems.map { it.label })
            val appleHairline = com.zkcarl.zhitang.ui.theme.lookHairline()
            CompositionLocalProvider(LocalV3GlassElevated provides chromeElevated) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .then(
                        if (appStyle == AppStyle.APPLE) {
                            Modifier
                                .background(MaterialTheme.colorScheme.surface)
                                .drawBehind {
                                    drawLine(
                                        color = appleHairline,
                                        start = androidx.compose.ui.geometry.Offset.Zero,
                                        end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                                        strokeWidth = 0.5.dp.toPx(),
                                    )
                                }
                        } else {
                            Modifier.v3ChromeBlur()
                        }
                    ),
            ) {
                ShortNavigationBar(
                    modifier = Modifier.height(tabBarHeight),
                    containerColor = Color.Transparent,
                ) {
                    val tabColors = ShortNavigationBarItemDefaults.colors(
                        selectedIndicatorColor = Color.Transparent,
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColorTopIconPosition = MaterialTheme.colorScheme.primary,
                        selectedTextColorStartIconPosition = MaterialTheme.colorScheme.primary,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    navItems.forEach { item ->
                        key(item.route) {
                            val isSelected = item.route == selectedNavRoute
                            val interactionSource = remember { MutableInteractionSource() }
                            val pressed by interactionSource.collectIsPressedAsState()
                            ShortNavigationBarItem(
                                iconPosition = NavigationItemIconPosition.Top,
                                colors = tabColors,
                                icon = {
                                    TabSelectedWash(selected = isSelected) {
                                        LockableTabIcon(locked = tabLocked(item.route)) {
                                            TabIcon(
                                                isSelected = isSelected,
                                                selectedIcon = item.selectedIcon,
                                                unselectedIcon = item.unselectedIcon,
                                                description = item.label,
                                                glyph = item.glyph,
                                                pressed = pressed,
                                                selectionKnown = selectionKnown,
                                            )
                                        }
                                    }
                                },
                                label = {
                                    FontScaleCap {
                                        AdaptiveNavigationLabel(item.label, navLabelSize)
                                    }
                                },
                                selected = isSelected,
                                onClick = { onNavItemClick(item.route) },
                                interactionSource = interactionSource,
                            )
                        }
                    }
                }
                NavigationTapCatcherLayer(navigationTapCatcher)
            }
            } // LocalV3GlassElevated (portrait tab)
        }
        if (isLandscape) {
            CompositionLocalProvider(LocalV3GlassElevated provides chromeElevated) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(chromeRailWidth)
                    .then(
                        if (appStyle == AppStyle.APPLE) {
                            Modifier.background(MaterialTheme.colorScheme.surface)
                        } else {
                            Modifier.v3ChromeBlur()
                        }
                    ),
            ) {
                WideNavigationRail(
                    arrangement = Arrangement.Center,
                    // Transparent so the Haze chrome on the parent Box shows through.
                    colors = androidx.compose.material3.WideNavigationRailDefaults.colors(
                        containerColor = Color.Transparent,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                ) {
                    navItems.forEach { item ->
                        key(item.route) {
                            val isSelected = item.route == selectedNavRoute
                            val interactionSource = remember { MutableInteractionSource() }
                            val pressed by interactionSource.collectIsPressedAsState()
                            WideNavigationRailItem(
                                railExpanded = false,
                                colors = ShortNavigationBarItemDefaults.colors(
                                    selectedIndicatorColor = Color.Transparent,
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColorTopIconPosition = MaterialTheme.colorScheme.primary,
                                    selectedTextColorStartIconPosition = MaterialTheme.colorScheme.primary,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                icon = {
                                    TabSelectedWash(selected = isSelected) {
                                        LockableTabIcon(locked = tabLocked(item.route)) {
                                            TabIcon(
                                                isSelected = isSelected,
                                                selectedIcon = item.selectedIcon,
                                                unselectedIcon = item.unselectedIcon,
                                                description = item.label,
                                                glyph = item.glyph,
                                                pressed = pressed,
                                                selectionKnown = selectionKnown,
                                            )
                                        }
                                    }
                                },
                                label = {
                                    FontScaleCap {
                                        Text(item.label)
                                    }
                                },
                                selected = isSelected,
                                onClick = { onNavItemClick(item.route) },
                                interactionSource = interactionSource,
                            )
                        }
                    }
                }
                NavigationTapCatcherLayer(navigationTapCatcher)
            }
            } // LocalV3GlassElevated (landscape rail)
        }
        } // Box
    } // Scaffold content
    } // ProvideChromeHaze

    // --- INSULIN PEN REVIEW SHEET (Global) ---
    // A pen is tapped against the phone from any screen, so the review lives here.
    InsulinPenScanSheetHost()

    // --- CALIBRATION BOTTOM SHEET (Global) ---
    CalibrationSheetHost(
        sheetState = calibrationSheetState,
        dashboardViewModel = dashboardViewModel,
        onDismiss = { calibrationSheetState = CalibrationSheetState.Hidden },
        onNavigateToCalibrations = { navController.navigate("calibrations") }
    )
}

/**
 * The tab icon, with a small "open in full" mark while its screen needs full mode. Always inside the
 * BadgedBox, so the icon keeps its state (and its one-shot glyph motion) when the mark
 * comes and goes.
 */
@Composable
private fun LockableTabIcon(locked: Boolean, icon: @Composable () -> Unit) {
    BadgedBox(
        badge = {
            if (locked) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ) {
                    Icon(
                        Symbols.OpenInFullFilled,
                        contentDescription = stringResource(R.string.restricted_unlock_title),
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        },
    ) { icon() }
}

/**
 * A destination behind the restricted-mode gate. While a closed route is on screen for the
 * moment it takes MainApp's gate to send it back, it draws nothing rather than its content.
 */
private fun NavGraphBuilder.gatedComposable(
    route: String,
    content: @Composable AnimatedContentScope.(NavBackStackEntry) -> Unit,
) = composable(route) { entry ->
    // Collected so a change recomposes; the live state decides, so a relock the collector
    // has not delivered yet still draws nothing.
    val restricted by RestrictedMode.state.collectAsStateWithLifecycle()
    val live = restricted.let { RestrictedMode.current() }
    if (live.locked && !RestrictedModeRoutes.isOpenWhileLocked(route, live.config)) {
        Box(Modifier.fillMaxSize())
    } else {
        content(entry)
    }
}

private fun NavGraphBuilder.appDestinations(
    navController: NavHostController,
    dashboardViewModel: DashboardViewModel,
    themeMode: ThemeMode,
    onThemeChanged: (ThemeMode) -> Unit,
    appStyle: AppStyle,
    onAppStyleChanged: (AppStyle) -> Unit,
    onTriggerCalibration: (CalibrationSheetState) -> Unit,
) {
    gatedComposable("dashboard") {
        DashboardRoute(
            dashboardViewModel = dashboardViewModel,
            navController = navController,
            onTriggerCalibration = onTriggerCalibration
        )
    }
    gatedComposable("history") {
        HistoryRoute(
            dashboardViewModel = dashboardViewModel,
            title = stringResource(R.string.historyname),
            browseMode = TimelineBrowseMode.HISTORY,
            onBack = { navController.popBackStack() },
            onTriggerCalibration = onTriggerCalibration
        )
    }
    gatedComposable("journal") {
        JournalRoute(
            dashboardViewModel = dashboardViewModel,
            navController = navController,
            onTriggerCalibration = onTriggerCalibration,
        )
    }
    gatedComposable("stats") { FontScaleCap { com.zkcarl.zhitang.ui.stats.StatsScreen() } }
    gatedComposable("sensors") {
        SensorScreen(
            onNavigateToMqAccount = { navController.navigate(ShareFollowRoutes.MQ_ACCOUNT) },
            onNavigateToReadiness = { navController.navigate(SettingsRoutes.CGM_READINESS) }
        )
    }
    gatedComposable("settings") {
        ExpressiveSettingsScreen(
            navController = navController,
            themeMode = themeMode,
            onThemeChanged = onThemeChanged,
            appStyle = appStyle,
            onAppStyleChanged = onAppStyleChanged,
            viewModel = dashboardViewModel,
        )
    }
    gatedComposable(SettingsRoutes.RESTRICTED_MODE) { RestrictedModeSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.RESTRICTED_PIN) { RestrictedPinSetupScreen(navController) }
    gatedComposable(ShareFollowRoutes.NIGHTSCOUT) { NightscoutSettingsScreen(navController) }
    gatedComposable(ShareFollowRoutes.NIGHTSCOUT_UPLOAD) {
        NightscoutSettingsScreen(navController, initialMode = com.zkcarl.zhitang.drivers.nightscout.NightscoutModePreference.Mode.UPLOAD)
    }
    gatedComposable(ShareFollowRoutes.NIGHTSCOUT_FOLLOW) {
        NightscoutSettingsScreen(navController, initialMode = com.zkcarl.zhitang.drivers.nightscout.NightscoutModePreference.Mode.FOLLOW)
    }
    gatedComposable(ShareFollowRoutes.NIGHTSCOUT_SEND_LOG) { NightscoutSendLogScreen(navController) }
    gatedComposable(SettingsRoutes.LICENSE) { LicenseSettingsScreen(navController) }
    gatedComposable(ShareFollowRoutes.LIBREVIEW) { LibreViewSettingsScreen(navController) }
    gatedComposable(ShareFollowRoutes.LIBRE3) { Libre3SettingsScreen(onBack = { navController.popBackStack() }) }
    gatedComposable(ShareFollowRoutes.MQ_ACCOUNT) { MQAccountSettingsScreen(navController) }
    gatedComposable(ShareFollowRoutes.MQ_FOLLOWER) { MQFollowerSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.OTTAI) { com.zkcarl.zhitang.ui.setup.OttaiSettingsScreen(navController) }
    gatedComposable(ShareFollowRoutes.MIRROR) { MirrorSettingsScreen(navController) }
    gatedComposable(ShareFollowRoutes.OUTBOUND_API) { OutboundApiSettingsScreen(navController) }
    gatedComposable(ShareFollowRoutes.DEXCOM_SHARE) { DexcomShareSettingsScreen(navController) }
    gatedComposable(ShareFollowRoutes.CLARITY) { ClaritySettingsScreen(navController) }
    gatedComposable("settings/clarity/resume") {
        ClarityLoginScreen(navController, country = "", resume = true)
    }
    gatedComposable("settings/clarity/login/{country}") { entry ->
        ClarityLoginScreen(navController, entry.arguments?.getString("country").orEmpty())
    }
    gatedComposable(ShareFollowRoutes.API_SOURCE) { ApiSourceSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.GLUCOSE_METERS) { GlucoseMeterSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.INSULIN_PENS) { InsulinPenSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.WATCH) { WatchSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.XIAOMI_BAND) { XiaomiBandSettingsScreen(navController) }
    gatedComposable(ShareFollowRoutes.PHONE_APPS) { PhoneAppsSettingsScreen(navController, dashboardViewModel) }
    gatedComposable(ShareFollowRoutes.HEALTH_CONNECT) { HealthConnectSettingsScreen(navController, dashboardViewModel) }
    gatedComposable(SettingsRoutes.SENSOR_CONNECTION) { SensorConnectionSettingsScreen(navController) }
    // Keep legacy route for backward compatibility.
    gatedComposable(SettingsRoutes.WEAR_TRANSPORT) { WatchSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.WEAROS_CONFIG) { WearOsConfigScreen(navController) }
    gatedComposable(SettingsRoutes.GARMIN_STATUS) { GarminStatusScreen(navController) }
    gatedComposable(ShareFollowRoutes.HUB) { ShareAndFollowSettingsScreen(navController, initialTab = 0) }
    gatedComposable(ShareFollowRoutes.HUB_FOLLOW) { ShareAndFollowSettingsScreen(navController, initialTab = 1) }
    gatedComposable(ShareFollowRoutes.WEB_SERVER) { WebServerSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.NOTIFICATION_DISPLAY) {
        NotificationSettingsScreen(navController, dashboardViewModel)
    }
    gatedComposable(SettingsRoutes.DISPLAY_COLORS) {
        DisplayAndColorSettingsScreen(navController, dashboardViewModel)
    }
    gatedComposable(SettingsRoutes.DATA_SMOOTHING) {
        DataSmoothingSettingsScreen(navController, dashboardViewModel)
    }
    gatedComposable(SettingsRoutes.PREDICTIVE_SIMULATION) {
        PredictiveSimulationSettingsScreen(navController, dashboardViewModel)
    }
    gatedComposable(SettingsRoutes.PREDICTIVE_MODEL_PROFILE) {
        PredictionModelProfileScreen(navController, dashboardViewModel)
    }
    gatedComposable(SettingsRoutes.BASAL_PROFILE) {
        BasalProfileScreen(navController, dashboardViewModel)
    }
    gatedComposable(SettingsRoutes.PREDICTIVE_ANALYSIS) {
        PredictionAnalysisScreen(navController, dashboardViewModel)
    }
    gatedComposable(SettingsRoutes.PREDICTIVE_FORECASTS) {
        PredictionInspectorScreen(navController, dashboardViewModel)
    }
    gatedComposable(SettingsRoutes.FLOATING_DISPLAY) {
        FloatingGlucoseSettingsScreen(navController, dashboardViewModel)
    }
    gatedComposable(SettingsRoutes.AOD_DISPLAY) { AodSettingsScreen(navController) }

    gatedComposable(SettingsRoutes.TURN_SERVER) { com.zkcarl.zhitang.ui.TurnServerSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.DATA_MANAGEMENT) { DataManagementSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.DEBUG) { DebugSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.LAB_SWITCHES) {
        com.zkcarl.zhitang.ui.settings.LabSwitchesScreen(onBack = { navController.popBackStack() })
    }
    gatedComposable(SettingsRoutes.SHIZUKU) {
        com.zkcarl.zhitang.ui.settings.ShizukuSettingsScreen(navController)
    }
    gatedComposable(SettingsRoutes.CGM_READINESS) { CgmReadinessScreen(navController) }
    gatedComposable(SettingsRoutes.APP_UPDATES) { AppUpdatesScreen(navController) }
    gatedComposable(SettingsRoutes.ALERTS) { com.zkcarl.zhitang.ui.alerts.AlertSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.ALERT_HISTORY) { AlertEventLogScreen(navController) }
    gatedComposable(SettingsRoutes.TALKER) { com.zkcarl.zhitang.ui.alerts.TalkerSettingsScreen(navController) }
    gatedComposable(SettingsRoutes.JOURNAL) { JournalSettingsScreen(navController, dashboardViewModel) }
    gatedComposable(SettingsRoutes.JOURNAL_CALCULATIONS) { JournalCalculationsSettingsScreen(navController, dashboardViewModel) }
    gatedComposable(SettingsRoutes.JOURNAL_ENTRY_TYPES) { JournalEntryTypesSettingsScreen(navController, dashboardViewModel) }
    gatedComposable(SettingsRoutes.JOURNAL_HISTORY) {
        JournalSettingsHistoryRoute(
            dashboardViewModel = dashboardViewModel,
            navController = navController,
            onTriggerCalibration = onTriggerCalibration
        )
    }
    gatedComposable(SettingsRoutes.JOURNAL_FOODS) { JournalFoodLibraryScreen(navController, dashboardViewModel) }
    gatedComposable(SettingsRoutes.JOURNAL_INSULIN) { JournalInsulinLibraryScreen(navController, dashboardViewModel) }
    gatedComposable(SettingsRoutes.CALIBRATIONS) {
        CalibrationListRoute(
            dashboardViewModel = dashboardViewModel,
            navController = navController,
            onTriggerCalibration = onTriggerCalibration
        )
    }
    gatedComposable(SettingsRoutes.CALIBRATIONS_MODEL_TABLE) {
        CalibrationModelTableRoute(
            dashboardViewModel = dashboardViewModel,
            navController = navController,
            onTriggerCalibration = onTriggerCalibration
        )
    }
    gatedComposable("calibrations") {
        CalibrationListRoute(
            dashboardViewModel = dashboardViewModel,
            navController = navController,
            onTriggerCalibration = onTriggerCalibration
        )
    }
    gatedComposable("calibrations/model-table") {
        CalibrationModelTableRoute(
            dashboardViewModel = dashboardViewModel,
            navController = navController,
            onTriggerCalibration = onTriggerCalibration
        )
    }
}
