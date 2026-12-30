@file:OptIn(ExperimentalMaterial3Api::class)

package com.zkcarl.zhitang.ui

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.appcompat.app.AppCompatActivity
import androidx.annotation.Keep
import androidx.core.content.res.ResourcesCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material3.Slider
import com.zkcarl.zhitang.ui.components.StyledSwitch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Alignment
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.clip
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.sp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.ui.platform.LocalConfiguration
import android.content.res.Configuration
import android.text.Layout
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.RectangleShape
import com.zkcarl.zhitang.SensorIdentity
import com.zkcarl.zhitang.ui.util.ConnectedButtonGroup
import com.zkcarl.zhitang.ui.util.AdaptiveLayoutDensity
import com.zkcarl.zhitang.ui.util.findActivity
import com.zkcarl.zhitang.ui.util.hardRestart
import com.zkcarl.zhitang.ui.util.rememberAdaptiveWindowMetrics
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.gestures.rememberScrollableState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import com.zkcarl.zhitang.ui.util.ExpressiveMotion
import com.zkcarl.zhitang.ui.util.StatusCardSettleDialog
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.draw.alpha
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally

import kotlinx.coroutines.launch
import com.zkcarl.zhitang.DataSmoothing
import com.zkcarl.zhitang.DegradedState
import com.zkcarl.zhitang.DegradedStateBus
import com.zkcarl.zhitang.DisplayDataState
import com.zkcarl.zhitang.Libre3NfcSettings
import com.zkcarl.zhitang.Notify
import com.zkcarl.zhitang.SensorBluetooth
import com.zkcarl.zhitang.QRmake
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.MainActivity
import com.zkcarl.zhitang.UiRefreshBus
import com.zkcarl.zhitang.WallClock
import com.zkcarl.zhitang.data.GlucoseUiSnapshotStore
import android.widget.Toast
import com.zkcarl.zhitang.data.journal.JournalChartMarker
import com.zkcarl.zhitang.data.journal.JournalDashboardVisibility
import com.zkcarl.zhitang.data.journal.JournalEntry
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.data.journal.JournalFood
import com.zkcarl.zhitang.data.journal.JournalInsulinPreset
import com.zkcarl.zhitang.data.prediction.GlucosePredictionSeries
import com.zkcarl.zhitang.data.prediction.StateDoseHint
import com.zkcarl.zhitang.data.prediction.StateDoseHintCalculator
import com.zkcarl.zhitang.data.prediction.StateDoseHintContinuity
import com.zkcarl.zhitang.data.prediction.StateDoseHintDisplaySnapshot
import com.zkcarl.zhitang.data.prediction.StateDoseHintEvaluation
import com.zkcarl.zhitang.data.prediction.PredictiveSimulationSettings
import com.zkcarl.zhitang.data.prediction.buildGlucosePrediction
import com.zkcarl.zhitang.ui.journal.JournalMetricsPanel
import com.zkcarl.zhitang.ui.restricted.addableSensorTypes
import com.zkcarl.zhitang.ui.journal.rememberJournalCob
import com.zkcarl.zhitang.ui.journal.JournalFloatingActionMenu
import com.zkcarl.zhitang.ui.journal.JournalInlineChip
import com.zkcarl.zhitang.ui.journal.JournalSettingsScreen
import com.zkcarl.zhitang.data.journal.JournalIobCalculator
import com.zkcarl.zhitang.data.journal.JournalActiveInsulinSummary
import com.zkcarl.zhitang.RemoteIobSnapshot
import com.zkcarl.zhitang.ui.journal.buildJournalChartMarkers
import com.zkcarl.zhitang.ui.viewmodel.DashboardViewModel
import com.zkcarl.zhitang.ui.theme.AppSpace
import com.zkcarl.zhitang.ui.theme.displayLargeExpressive
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.ui.res.stringResource
import java.util.Locale
import androidx.compose.ui.platform.LocalUriHandler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animate
import java.io.File
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import com.zkcarl.zhitang.ui.components.CardPosition
import com.zkcarl.zhitang.ui.components.MasterSwitchCard
import com.zkcarl.zhitang.ui.components.SectionLabel
import com.zkcarl.zhitang.ui.components.SettingsItem
import com.zkcarl.zhitang.ui.components.SettingsSwitchItem
import kotlin.math.abs
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.withStyle
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown

import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.Crossfade
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange

enum class TimeRange(val labelResId: Int, val hours: Int, val labelAmount: Int = hours) {
    H1(R.string.dashboard_range_hours, 1),
    H3(R.string.dashboard_range_hours, 3),
    H6(R.string.dashboard_range_hours, 6),
    H12(R.string.dashboard_range_hours, 12),
    H24(R.string.dashboard_range_hours, 24),
    D3(R.string.dashboard_range_days, 72, 3);

    companion object {
        fun fromPreference(value: String?): TimeRange =
            values().firstOrNull { it.name == value } ?: H3
    }
}

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = viewModel(),
    calibrations: List<com.zkcarl.zhitang.data.calibration.CalibrationEntity> = emptyList(),
    onNavigateToCalibrations: () -> Unit = {},
    onNavigateToHistory: () -> Unit = {},
    onNavigateToMqAccount: () -> Unit = {},
    onNavigateToReadiness: () -> Unit = {},
    onNavigateToAppUpdates: () -> Unit = {},
    onNavigateToQuietWindow: () -> Unit = {},
    onNavigateToPredictionModelProfile: () -> Unit = {},
    onNavigateToSensors: () -> Unit = {},
    onNavigateToFoodLibrary: () -> Unit = {},
    onTriggerCalibration: (CalibrationSheetState) -> Unit = {}
) {
    // Read once here: the LazyColumns below use Arrangement.spacedBy, which reserves its gap
    // around an item even when that item renders nothing. An always-emitted banner item would
    // push the whole dashboard down by one gap whenever there is no update to announce.
    val appUpdateBannerVisible = rememberAppUpdateBannerVisible()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val dashboardPrefs = remember(context) {
        context.getSharedPreferences("com.zkcarl.zhitang_preferences", Context.MODE_PRIVATE)
    }
    var timeRange by rememberSaveable {
        mutableStateOf(
            TimeRange.fromPreference(
                dashboardPrefs.getString("dashboard_chart_time_range", TimeRange.H3.name)
            )
        )
    }
    LaunchedEffect(timeRange) {
        dashboardPrefs.edit().putString("dashboard_chart_time_range", timeRange.name).apply()
    }
    val currentGlucose by viewModel.currentGlucose.collectAsStateWithLifecycle()
    val currentRate by viewModel.currentRate.collectAsStateWithLifecycle()
    val sensorName by viewModel.sensorName.collectAsStateWithLifecycle()
    val daysRemaining by viewModel.daysRemaining.collectAsStateWithLifecycle()
    val glucoseHistory by viewModel.glucoseHistory.collectAsStateWithLifecycle()
    if (com.zkcarl.zhitang.BuildConfig.DEBUG) {
        LaunchedEffect(glucoseHistory) {
            android.util.Log.d("DashboardHistory", "compose count=${glucoseHistory.size} latest=${glucoseHistory.lastOrNull()?.timestamp}")
        }
    }
    val timelineExtents by viewModel.timelineExtents.collectAsStateWithLifecycle()
    // Only once there is data to draw: with bounds alone the chart would compose
    // empty and paint its axes over nothing for the frames before the first
    // readings land, where it used to appear complete in one frame. The live
    // tail is always loaded, so data is never far behind the bounds.
    val chartDataBounds = remember(timelineExtents, glucoseHistory.isEmpty()) {
        timelineExtents?.takeIf { glucoseHistory.isNotEmpty() }?.let { ChartDataBounds(it.earliestMs, it.latestMs) }
    }
    val multiSensorDisplay by viewModel.multiSensorDisplay.collectAsStateWithLifecycle()
    val mainSensorOwnership by viewModel.mainSensorOwnership.collectAsStateWithLifecycle()
    val peerCurrentReadings by viewModel.peerCurrentReadings.collectAsStateWithLifecycle()
    val selectedSensorIds by viewModel.selectedSensorIds.collectAsStateWithLifecycle()
    val sensorViewModes by viewModel.sensorViewModes.collectAsStateWithLifecycle()
    // Multi-sensor mode is active whenever more than one sensor is selected —
    // stable across new readings, so per-row tinting never flashes uncolored.
    val multiSensorActive = selectedSensorIds.size > 1
    val unit by viewModel.unit.collectAsStateWithLifecycle()
    val graphLow by viewModel.graphLow.collectAsStateWithLifecycle()
    val graphHigh by viewModel.graphHigh.collectAsStateWithLifecycle()
    val targetLow by viewModel.targetLow.collectAsStateWithLifecycle()
    val targetHigh by viewModel.targetHigh.collectAsStateWithLifecycle()
    val veryLowThreshold by viewModel.veryLowThreshold.collectAsStateWithLifecycle()
    val veryHighThreshold by viewModel.veryHighThreshold.collectAsStateWithLifecycle()
    // Read outside the lazy list: an item that renders nothing still costs the list's
    // inter-item spacing, so the row has to be omitted rather than emitted empty.
    val showPinnedStats = com.zkcarl.zhitang.ui.stats.hasPinnedStats()
    // Owned here, not inside the strip: portrait and landscape compose it from two different
    // call sites, so state living in the strip was discarded on every rotation and the window
    // fell back to 24h. This screen stays in composition across the orientation change.
    val pinnedStatsWindow = rememberSaveable {
        mutableStateOf(com.zkcarl.zhitang.ui.stats.PinnedWindow.TODAY)
    }
    val chartSmoothingMinutes by viewModel.chartSmoothingMinutes.collectAsStateWithLifecycle()
    val dataSmoothingTargets by viewModel.dataSmoothingTargets.collectAsStateWithLifecycle()
    // The chart's window and the reading's window, resolved once from the same switches.
    // The chart is presentation; everything else on this screen is what the app is going
    // to reason with, so it gets the window the notification and the alarms use.
    val visualSmoothingMinutes = com.zkcarl.zhitang.DataSmoothing.graphSmoothingMinutes(
        smoothingMinutes = chartSmoothingMinutes,
        targets = dataSmoothingTargets
    )
    val evaluationSmoothingMinutes = com.zkcarl.zhitang.DataSmoothing.localSmoothingMinutes(
        smoothingMinutes = chartSmoothingMinutes,
        targets = dataSmoothingTargets
    )
    val visualCollapseMinutes = com.zkcarl.zhitang.DataSmoothing.graphCollapseMinutes(chartSmoothingMinutes, dataSmoothingTargets)
    val evaluationCollapseMinutes = com.zkcarl.zhitang.DataSmoothing.localCollapseMinutes(chartSmoothingMinutes, dataSmoothingTargets)
    val dataSmoothingCausal by viewModel.dataSmoothingCausal.collectAsStateWithLifecycle()
    val evaluationMgdlPerUnit = if (com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmol(unit)) {
        com.zkcarl.zhitang.ui.util.GlucoseFormatter.MGDL_PER_MMOL
    } else {
        1f
    }
    val previewWindowMode by viewModel.previewWindowMode.collectAsStateWithLifecycle()
    val journalEnabled by viewModel.journalEnabled.collectAsStateWithLifecycle()
    val journalEiobDisplayEnabled by viewModel.journalEiobDisplayEnabled.collectAsStateWithLifecycle()
    val journalQuickAddAlwaysNow by viewModel.journalQuickAddAlwaysNow.collectAsStateWithLifecycle()
    val journalDashboardQuickAdd by viewModel.journalDashboardQuickAddButton.collectAsStateWithLifecycle()
    // Restricted mode without journal entries: the journal still shows, adding and editing
    // ask for full mode.
    val restrictedMode by com.zkcarl.zhitang.RestrictedMode.state.collectAsStateWithLifecycle()
    val journalEditable = restrictedMode.canEditJournal
    val fullModeGuard = com.zkcarl.zhitang.ui.restricted.rememberFullModeGuard()
    val journalGuard = com.zkcarl.zhitang.ui.restricted.rememberRestrictedJournalGuard()
    val glucoseRangeColorsDisplayEnabled by viewModel.glucoseValueRangeColorsEnabled.collectAsStateWithLifecycle()
    val glucoseArrowForecastEnabled by viewModel.glucoseArrowForecastColorsEnabled.collectAsStateWithLifecycle()
    val appChartRangeColorsEnabled by viewModel.glucoseAppChartRangeColorsEnabled.collectAsStateWithLifecycle()
    val dashboardShowDelta by viewModel.dashboardShowDelta.collectAsStateWithLifecycle()
    val dashboardRowsShowDelta by viewModel.dashboardRowsShowDelta.collectAsStateWithLifecycle()
    val dashboardShowReadingAge by viewModel.dashboardShowReadingAge.collectAsStateWithLifecycle()
    val deltaIntervalMinutes by viewModel.deltaIntervalMinutes.collectAsStateWithLifecycle()
    val journalDoseCalculatorEnabled by viewModel.journalDoseCalculatorEnabled.collectAsStateWithLifecycle()
    val stateDoseHintEnabled by viewModel.stateDoseHintEnabled.collectAsStateWithLifecycle()
    val stateDoseHintHorizonMinutes by viewModel.stateDoseHintHorizonMinutes.collectAsStateWithLifecycle()
    val stateDoseHintCorrectInRange by viewModel.stateDoseHintCorrectInRange.collectAsStateWithLifecycle()
    val stateDoseHintProfileNoticeAck by viewModel.stateDoseHintProfileNoticeAck.collectAsStateWithLifecycle()
    val predictionModelProfileSaved by viewModel.predictionModelProfileSaved.collectAsStateWithLifecycle()
    val journalFoodMacrosEnabled by viewModel.journalFoodMacrosEnabled.collectAsStateWithLifecycle()
    val journalFoodLibraryEnabled by viewModel.journalFoodLibraryEnabled.collectAsStateWithLifecycle()
    val journalMealPhotoEnabled by viewModel.journalMealPhotoEnabled.collectAsStateWithLifecycle()
    val journalMealPhotoEndpointUrl by viewModel.journalMealPhotoEndpointUrl.collectAsStateWithLifecycle()
    val journalFoodOnlineEnabled by viewModel.journalFoodOnlineEnabled.collectAsStateWithLifecycle()
    val predictiveSimulationEnabled by viewModel.predictiveSimulationEnabled.collectAsStateWithLifecycle()
    val predictionTrendMomentumEnabled by viewModel.predictionTrendMomentumEnabled.collectAsStateWithLifecycle()
    val predictionAdaptiveEnabled by viewModel.predictionAdaptiveEnabled.collectAsStateWithLifecycle()
    val predictionCarbRatioGramsPerUnit by viewModel.predictionCarbRatioGramsPerUnit.collectAsStateWithLifecycle()
    val predictionInsulinSensitivityMgDlPerUnit by viewModel.predictionInsulinSensitivityMgDlPerUnit.collectAsStateWithLifecycle()
    val predictionModelProfile by viewModel.predictionModelProfile.collectAsStateWithLifecycle()
    val basalProfile by viewModel.basalProfile.collectAsStateWithLifecycle()
    val basalProfileSaved by viewModel.basalProfileSaved.collectAsStateWithLifecycle()
    val predictionDoseTargetMgDl by viewModel.predictionDoseTargetMgDl.collectAsStateWithLifecycle()
    val predictionCarbAbsorptionGramsPerHour by viewModel.predictionCarbAbsorptionGramsPerHour.collectAsStateWithLifecycle()
    val predictionHorizonMinutes by viewModel.predictionHorizonMinutes.collectAsStateWithLifecycle()
    val journalEntries by viewModel.journalEntries.collectAsStateWithLifecycle()
    val healthConnectActivityEnabled by viewModel.journalHealthConnectActivityEnabled.collectAsStateWithLifecycle()
    val healthConnectBloodPressureEnabled by viewModel.journalHealthConnectBloodPressureEnabled.collectAsStateWithLifecycle()
    val heartRateChartView by viewModel.heartRateChartView.collectAsStateWithLifecycle()
    val restingHeartRateEnabled by viewModel.journalHealthConnectRestingHeartRateEnabled.collectAsStateWithLifecycle()
    val homeTherapyEstimate by viewModel.homeTherapyEstimate.collectAsStateWithLifecycle()
    val journalTempBasals by viewModel.journalTempBasals.collectAsStateWithLifecycle()
    val journalDashboardHiddenTypes by viewModel.journalDashboardHiddenTypes.collectAsStateWithLifecycle()
    val journalInsulinPresets by viewModel.journalInsulinPresets.collectAsStateWithLifecycle()
    // Refresh on each new reading so the strip stays current. The view model
    // reuses the last 14-day fit until inputs change or the 15-minute sample
    // bucket advances, and it keeps querying while history is still short.
    val latestHistoryMillis = glucoseHistory.lastOrNull()?.timestamp ?: 0L
    val historyReadyForEstimate = glucoseHistory.size >= 12
    LaunchedEffect(
        journalEnabled,
        journalEntries,
        journalTempBasals,
        journalInsulinPresets,
        predictionModelProfile,
        basalProfile,
        basalProfileSaved,
        historyReadyForEstimate,
        latestHistoryMillis,
    ) {
        if (journalEnabled) viewModel.refreshHomeTherapyEstimate()
    }
    val journalFoods by viewModel.journalFoods.collectAsStateWithLifecycle()
    val sensorStatus by viewModel.sensorStatus.collectAsStateWithLifecycle()
    val sensorProgress by viewModel.sensorProgress.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val activeSensorList by viewModel.activeSensorList.collectAsStateWithLifecycle()
    val sensorSetupSkipped by viewModel.sensorSetupSkipped.collectAsStateWithLifecycle()
    val hasSensorContext = sensorName.isNotBlank() || activeSensorList.isNotEmpty()
    val sensorHoursRemaining by viewModel.sensorHoursRemaining.collectAsStateWithLifecycle()
    val currentDay by viewModel.currentDay.collectAsStateWithLifecycle()
    val predictionCalibrationRefresh by UiRefreshBus.revision.collectAsStateWithLifecycle(initialValue = 0L)
    val calibrationRevision by com.zkcarl.zhitang.data.calibration.CalibrationManager.revision.collectAsStateWithLifecycle()
    val predictionHideInitial by com.zkcarl.zhitang.data.calibration.CalibrationManager.hideChartSourceWhenCalibrated.collectAsStateWithLifecycle()

    // Initialize Calibration Manager
    LaunchedEffect(Unit) {
        com.zkcarl.zhitang.data.calibration.CalibrationManager.init(context)
        com.zkcarl.zhitang.data.calibration.CalibrationManager.loadCalibrations()
        // Journal BG entries can arrive while the app is not running — a meter
        // handing over its stored readings, a Nightscout pull — so the derived
        // calibrations are re-paired once here rather than only on a live edit.
        com.zkcarl.zhitang.data.calibration.JournalCalibrationSync.onAppStart()
    }
    // The alarm quiet window: a header chip while one runs, nothing otherwise.
    val quietWindowUntilMs by viewModel.quietWindowUntilMs.collectAsStateWithLifecycle()
    // State for wizards (matching SensorScreen pattern)
    var showSibionicsWizard by remember { mutableStateOf(false) }
    var showLibreWizard by remember { mutableStateOf(false) }
    var showDexcomWizard by remember { mutableStateOf(false) }
    var showAccuChekWizard by remember { mutableStateOf(false) }
    var showCareSensAirWizard by remember { mutableStateOf(false) }
    var showAiDexWizard by remember { mutableStateOf(false) }
    var showICanHealthWizard by remember { mutableStateOf(false) }
    var showMQWizard by remember { mutableStateOf(false) }
    var showAnytimeWizard by remember { mutableStateOf(false) }
    var showOttaiWizard by remember { mutableStateOf(false) }
    var showMedtrumWizard by remember { mutableStateOf(false) }
    // Restricted mode: the empty dashboard offers only the families that may be added, and
    // a setup left open when the session locks again (or its family is dropped) closes.
    val addableSensorTypes = restrictedMode.addableSensorTypes()
    LaunchedEffect(addableSensorTypes) {
        val allowed = addableSensorTypes ?: return@LaunchedEffect
        if (com.zkcarl.zhitang.ui.components.SensorType.SIBIONICS !in allowed) showSibionicsWizard = false
        if (com.zkcarl.zhitang.ui.components.SensorType.LIBRE !in allowed) showLibreWizard = false
        if (com.zkcarl.zhitang.ui.components.SensorType.DEXCOM !in allowed) showDexcomWizard = false
        if (com.zkcarl.zhitang.ui.components.SensorType.ACCUCHEK !in allowed) showAccuChekWizard = false
        if (com.zkcarl.zhitang.ui.components.SensorType.CARESENS_AIR !in allowed) showCareSensAirWizard = false
        if (com.zkcarl.zhitang.ui.components.SensorType.AIDEX !in allowed) showAiDexWizard = false
        if (com.zkcarl.zhitang.ui.components.SensorType.ICANHEALTH !in allowed) showICanHealthWizard = false
        if (com.zkcarl.zhitang.ui.components.SensorType.MQ !in allowed) showMQWizard = false
        if (com.zkcarl.zhitang.ui.components.SensorType.ANYTIME !in allowed) showAnytimeWizard = false
        if (com.zkcarl.zhitang.ui.components.SensorType.OTTAI !in allowed) showOttaiWizard = false
        if (com.zkcarl.zhitang.ui.components.SensorType.MEDTRUM !in allowed) showMedtrumWizard = false
    }
    var journalEditorRequest by remember { mutableStateOf<JournalEditorRequest?>(null) }
    var journalActionTimestamp by rememberSaveable { mutableStateOf<Long?>(null) }
    // Where the chart draws the tapped time's dot, for the journal menu to grow from.
    val journalActionAnchor = remember { com.zkcarl.zhitang.ui.ChartActionAnchor() }
    var journalActionSuggestedGlucoseMgDl by remember { mutableStateOf<Float?>(null) }
    var journalActionSuggestedAmountFraction by remember { mutableStateOf<Float?>(null) }
    var lastJournalType by rememberSaveable { mutableStateOf(JournalEntryType.INSULIN) }
    var journalNow by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var dashboardChartViewport by remember { mutableStateOf<ChartViewportSnapshot?>(null) }
    // Not saveable: leaving the screen by any route closes the menu, as it did the popup.
    var dashboardFabExpanded by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()
    val journalPresetsById = remember(journalInsulinPresets) { journalInsulinPresets.associateBy { it.id } }
    val journalFoodsById = remember(journalFoods) { journalFoods.associateBy { it.id } }
    // Mirror the History route: journal entries are time-bound, not
    // sensor-bound. Scoping them by the active sensor would silently hide
    // entries logged before a sensor swap.
    val scopedJournalEntries = remember(journalEnabled, journalEntries) {
        if (!journalEnabled) emptyList() else journalEntries
    }
    val activityChartHistory = LocalActivityChartHistory.current
    val healthConnectBloodPressure = rememberHealthConnectBloodPressure(
        enabled = healthConnectBloodPressureEnabled,
        pairRestingPulse = restingHeartRateEnabled,
    )
    val bloodPressureFallbackTitle = stringResource(R.string.journal_type_blood_pressure)
    // Prediction needs temp basals (partitioned out of journal rows for the chart icicles).
    val predictionJournalEntries = remember(journalEnabled, scopedJournalEntries, journalTempBasals) {
        if (!journalEnabled) emptyList()
        else if (journalTempBasals.isEmpty()) scopedJournalEntries
        else scopedJournalEntries + journalTempBasals
    }
    // What the main screen draws: the types the journal settings leave shown, plus the AAPS
    // temp basal icicles and live read-only Health Connect blood pressure measurements. Hiding
    // is visual only — IOB, COB, the prediction and the dose hints below keep reading
    // scopedJournalEntries, so a hidden bolus still counts.
    val baseDashboardJournalEntries = remember(scopedJournalEntries, journalDashboardHiddenTypes) {
        JournalDashboardVisibility.visible(scopedJournalEntries, journalDashboardHiddenTypes)
    }
    val showHealthConnectBloodPressure = healthConnectBloodPressureEnabled &&
        JournalEntryType.BLOOD_PRESSURE !in journalDashboardHiddenTypes
    val dashboardJournalEntries = remember(
        baseDashboardJournalEntries,
        showHealthConnectBloodPressure,
        healthConnectBloodPressure,
        bloodPressureFallbackTitle,
    ) {
        if (!showHealthConnectBloodPressure) {
            baseDashboardJournalEntries
        } else {
            com.zkcarl.zhitang.mergeJournalEntriesWithBloodPressure(
                baseDashboardJournalEntries,
                healthConnectBloodPressure,
                bloodPressureFallbackTitle,
            )
        }
    }
    val dashboardTempBasals = remember(journalEnabled, journalTempBasals, journalDashboardHiddenTypes) {
        if (!journalEnabled || JournalEntryType.TEMP_BASAL in journalDashboardHiddenTypes) {
            emptyList()
        } else {
            journalTempBasals
        }
    }
    // Deliberately not keyed on glucoseHistory: the markers do not depend on it,
    // and keying on it rebuilt the list — and so recomposed the chart — on every
    // new reading, once a minute, for an identical result.
    val journalRowMarkers = remember(journalEnabled, dashboardJournalEntries, journalPresetsById, journalFoodsById, unit) {
        if (!journalEnabled || dashboardJournalEntries.isEmpty()) {
            emptyList()
        } else {
            buildJournalChartMarkers(dashboardJournalEntries, journalPresetsById, unit, journalFoodsById)
        }
    }
    // Temp basals pile up from AAPS every few minutes and are never pruned, so their
    // markers are built off the main thread. The previous markers stay up meanwhile.
    val tempBasalMarkers by produceState(initialValue = emptyList<JournalChartMarker>(), dashboardTempBasals, unit) {
        value = if (dashboardTempBasals.isEmpty()) {
            emptyList()
        } else {
            withContext(Dispatchers.Default) { buildJournalChartMarkers(dashboardTempBasals, emptyMap(), unit) }
        }
    }
    val journalChartMarkers = remember(journalRowMarkers, tempBasalMarkers) {
        if (tempBasalMarkers.isEmpty()) journalRowMarkers else journalRowMarkers + tempBasalMarkers
    }
    val basalPdCurve = remember(basalProfileSaved, predictionCalibrationRefresh) {
        val prefs = context.getSharedPreferences("com.zkcarl.zhitang_preferences", android.content.Context.MODE_PRIVATE)
        com.zkcarl.zhitang.data.prediction.BasalPdCurve.load(prefs)
    }
    val basalIobInput = remember(basalProfile, basalProfileSaved, basalPdCurve) {
        JournalIobCalculator.BasalIobInput(
            profile = basalProfile,
            profileConfigured = basalProfileSaved,
            curvePoints = basalPdCurve,
        )
    }
    val localInsulinSummary = remember(
        journalEnabled,
        predictionJournalEntries,
        journalPresetsById,
        journalNow,
        basalIobInput,
    ) {
        if (!journalEnabled || predictionJournalEntries.isEmpty()) {
            null
        } else {
            JournalIobCalculator.buildActiveInsulinSummary(
                predictionJournalEntries,
                journalPresetsById,
                journalNow,
                basalIobInput,
            )
        }
    }
    // Clone and Nightscout resolve through one precedence policy shared with
    // notifications and broadcasts. UiRefreshBus makes a received/cleared
    // snapshot visible immediately; the ticker still retires stale state.
    val remoteInsulin = remember(journalEnabled, journalNow, predictionCalibrationRefresh) {
        if (journalEnabled) RemoteIobSnapshot.fresh(journalNow) else null
    }
    val activeInsulinSummary = remember(localInsulinSummary, remoteInsulin) {
        when {
            remoteInsulin == null -> localInsulinSummary
            localInsulinSummary == null && remoteInsulin.iobUnits < 0.005f -> null
            else -> (localInsulinSummary ?: JournalActiveInsulinSummary(0, 0f, 0, null)).copy(
                iobUnits = remoteInsulin.iobUnits,
                eiobUnits = remoteInsulin.eiobUnits.takeIf { it.isFinite() }
                    ?: localInsulinSummary?.eiobUnits ?: 0f
            )
        }
    }
    val activeInsulinFromRemote = remoteInsulin != null && activeInsulinSummary != null
    val activeCarbsGrams = if (journalEnabled) rememberJournalCob(journalNow, scopedJournalEntries) else null
    val biphasicMealAssist = remember(context) {
        com.zkcarl.zhitang.ui.settings.labFlag(
            context,
            com.zkcarl.zhitang.ui.settings.LAB_BIPHASIC_MEAL_ASSIST,
            true,
        )
    }
    var biphasicMealAssistState by remember { mutableStateOf(biphasicMealAssist) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        biphasicMealAssistState = com.zkcarl.zhitang.ui.settings.labFlag(
            context,
            com.zkcarl.zhitang.ui.settings.LAB_BIPHASIC_MEAL_ASSIST,
            true,
        )
    }
    val predictionSettings = remember(
        predictiveSimulationEnabled,
        predictionTrendMomentumEnabled,
        predictionCarbRatioGramsPerUnit,
        predictionInsulinSensitivityMgDlPerUnit,
        predictionModelProfile,
        predictionCarbAbsorptionGramsPerHour,
        predictionHorizonMinutes,
        journalEnabled,
        journalFoodMacrosEnabled,
        predictionAdaptiveEnabled,
        biphasicMealAssistState,
        basalProfile,
        basalProfileSaved,
        basalPdCurve,
    ) {
        PredictiveSimulationSettings(
            enabled = predictiveSimulationEnabled,
            trendMomentumEnabled = predictionTrendMomentumEnabled,
            horizonMinutes = predictionHorizonMinutes,
            carbRatioGramsPerUnit = predictionCarbRatioGramsPerUnit,
            insulinSensitivityMgDlPerUnit = predictionInsulinSensitivityMgDlPerUnit,
            carbAbsorptionGramsPerHour = predictionCarbAbsorptionGramsPerHour,
            foodMacrosEnabled = journalEnabled && journalFoodMacrosEnabled,
            modelProfile = predictionModelProfile,
            adaptive = predictionAdaptiveEnabled,
            biphasicMealAssist = biphasicMealAssistState,
            basalProfile = basalProfile,
            basalProfileConfigured = basalProfileSaved,
            basalPdCurve = basalPdCurve,
        )
    }
    val consumerHistory = remember(
        glucoseHistory,
        evaluationSmoothingMinutes,
        evaluationCollapseMinutes,
        dataSmoothingCausal,
        evaluationMgdlPerUnit,
    ) {
        buildSmoothedConsumerHistory(
            points = glucoseHistory,
            evaluationSmoothingMinutes = evaluationSmoothingMinutes,
            evaluationCollapseMinutes = evaluationCollapseMinutes,
            causal = dataSmoothingCausal,
            mgdlPerUnit = evaluationMgdlPerUnit,
        )
    }
    // The peers' counterpart of [consumerHistory]: what the reading rows pair with the
    // main value and what each peer's forecast extends. The chart keeps the unsmoothed
    // [multiSensorDisplay] and applies its own window, as it does for the main line.
    val consumerPeerDisplay = remember(
        multiSensorDisplay,
        evaluationSmoothingMinutes,
        dataSmoothingCausal,
        evaluationMgdlPerUnit,
    ) {
        buildSmoothedPeerReadings(
            multiSensorDisplay,
            evaluationSmoothingMinutes,
            causal = dataSmoothingCausal,
            mgdlPerUnit = evaluationMgdlPerUnit,
        )
    }
    // Read off the current state, not off the far end of the forecast: the hint answers
    // "what does the value need right now", which is a question the last point of a curve
    // several hours out cannot answer.
    val stateDoseHintEvaluation = remember(
        stateDoseHintEnabled,
        stateDoseHintHorizonMinutes,
        stateDoseHintCorrectInRange,
        journalEnabled,
        consumerHistory,
        activeInsulinSummary,
        unit,
        targetHigh,
        predictionDoseTargetMgDl,
        predictionSettings,
        journalNow
    ) {
        val summary = activeInsulinSummary
        if (!stateDoseHintEnabled || !journalEnabled) {
            StateDoseHintEvaluation.Complete(null, 0L, null)
        } else {
            StateDoseHintCalculator.evaluate(
                history = consumerHistory,
                unit = unit,
                targetHighDisplay = targetHigh,
                doseTargetMgDl = predictionDoseTargetMgDl,
                iobUnits = summary?.iobUnits,
                parameters = predictionSettings.modelParametersAt(journalNow),
                horizonMinutes = stateDoseHintHorizonMinutes,
                correctInRange = stateDoseHintCorrectInRange,
                nowMillis = journalNow,
                maxReadingAgeMillis = Notify.glucosetimeout
            )
        }
    }
    var retainedDoseHint by remember { mutableStateOf<StateDoseHintDisplaySnapshot?>(null) }
    var incompleteDoseHintSinceMs by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(stateDoseHintEvaluation) {
        incompleteDoseHintSinceMs = when (stateDoseHintEvaluation) {
            is StateDoseHintEvaluation.Incomplete ->
                incompleteDoseHintSinceMs ?: journalNow
            else -> null
        }
    }
    val canRetainDoseHint = stateDoseHintEvaluation is StateDoseHintEvaluation.Incomplete &&
        StateDoseHintContinuity.canRetain(
            previous = retainedDoseHint,
            incomplete = stateDoseHintEvaluation,
            nowMillis = journalNow,
            maxReadingAgeMillis = Notify.glucosetimeout,
            incompleteSinceMillis = incompleteDoseHintSinceMs ?: journalNow,
        )
    val stateDoseHint: StateDoseHint? = when (val evaluation = stateDoseHintEvaluation) {
        is StateDoseHintEvaluation.Complete -> evaluation.hint
        is StateDoseHintEvaluation.Incomplete -> retainedDoseHint?.hint.takeIf { canRetainDoseHint }
    }
    LaunchedEffect(stateDoseHintEvaluation, canRetainDoseHint) {
        when (val evaluation = stateDoseHintEvaluation) {
            is StateDoseHintEvaluation.Complete -> {
                retainedDoseHint = evaluation.hint?.let { hint ->
                    StateDoseHintDisplaySnapshot(
                        hint = hint,
                        latestTimestamp = evaluation.latestTimestamp,
                        sensorSerial = evaluation.sensorSerial
                    )
                }
            }
            is StateDoseHintEvaluation.Incomplete -> {
                if (!canRetainDoseHint) {
                    retainedDoseHint = null
                } else {
                    android.util.Log.d(
                        "StateDoseHint",
                        "Holding previous hint during incomplete history snapshot"
                    )
                    delay(StateDoseHintContinuity.INCOMPLETE_HOLD_MILLIS)
                    retainedDoseHint = null
                }
            }
        }
    }
    val predictionSeries = remember(
        hasSensorContext,
        journalEnabled,
        predictionSettings,
        consumerHistory,
        viewMode,
        calibrationRevision,
        predictionHideInitial,
        predictionJournalEntries,
        journalPresetsById,
        unit,
        targetLow,
        targetHigh
    ) {
        // A forecast continues a sensor's readings, so with none connected there is nothing
        // for it to continue.
        if (!hasSensorContext) {
            emptyList()
        } else {
            buildPredictionSeriesForChart(
                points = consumerHistory,
                journalEntries = predictionJournalEntries,
                insulinPresetsById = journalPresetsById,
                unit = unit,
                targetLow = targetLow,
                targetHigh = targetHigh,
                viewMode = viewMode,
                settings = predictionSettings
            )
        }
    }
    val stateDoseHintProfileNoticeDue = StateDoseHintCalculator.profileNoticeDue(
        hintPresent = stateDoseHint != null,
        modelProfileSaved = predictionModelProfileSaved,
        noticeAcknowledged = stateDoseHintProfileNoticeAck
    )
    // Per-peer prediction series so the simulation extends every drawn line,
    // not just the primary. Same journal/settings (same person), each peer's
    // own points + view mode.
    val peerPredictionSeries = remember(
        consumerPeerDisplay,
        journalEnabled,
        predictionSettings,
        calibrationRevision,
        predictionHideInitial,
        predictionJournalEntries,
        journalPresetsById,
        unit,
        targetLow,
        targetHigh
    ) {
        if (consumerPeerDisplay.isEmpty || !predictionSettings.enabled) {
            emptyMap()
        } else {
            // Only series that are still running get a prediction.
            //
            // A prediction extends a line forward from its last point, so a
            // series that stopped in the past projects a curve out of the middle
            // of the chart — a simulation of a future that has already happened.
            // Any retired sensor could do this; what made it routine is the
            // historical fragment drawn for a swapped-in main sensor, which by
            // construction ends at the grace-window boundary, so the leftover
            // curves appeared exactly an hour back every time.
            //
            // The chart's own gap rule is the freshness test: a series whose
            // last point is further behind than the chart would bridge is not
            // producing readings, and nothing should be extrapolated from it.
            val predictionFreshnessCutoff =
                System.currentTimeMillis() - com.zkcarl.zhitang.GlucoseChartGap.THRESHOLD_MS
            consumerPeerDisplay.series.filter { peer ->
                (peer.points.lastOrNull()?.timestamp ?: 0L) >= predictionFreshnessCutoff
            }.associate { peer ->
                peer.sensorId to buildPredictionSeriesForChart(
                    points = peer.points,
                    journalEntries = predictionJournalEntries,
                    insulinPresetsById = journalPresetsById,
                    unit = unit,
                    targetLow = targetLow,
                    targetHigh = targetHigh,
                    viewMode = peer.viewMode,
                    settings = predictionSettings
                )
            }.filterValues { it.isNotEmpty() }
        }
    }
    val journalEntriesById = remember(scopedJournalEntries, dashboardJournalEntries) {
        (scopedJournalEntries + dashboardJournalEntries).associateBy { it.id }
    }
    val onDashboardVisibleRangeChanged: (Long, Long) -> Unit = { startMs, endMs ->
        viewModel.onChartViewportChanged(startMs, endMs)
        activityChartHistory?.requestBloodPressureRange(startMs, endMs)
        activityChartHistory?.requestRestingHeartRateRange(startMs, endMs)
    }
    val isMmolUnit = remember(unit) { com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmol(unit) }
    val journalActionSuggestedDisplayValue = remember(journalActionSuggestedGlucoseMgDl, isMmolUnit) {
        journalActionSuggestedGlucoseMgDl?.let {
            com.zkcarl.zhitang.ui.util.GlucoseFormatter.displayFromMgDl(it, isMmolUnit)
        }
    }
    fun clearJournalAction(withHaptic: Boolean = false) {
        journalActionTimestamp = null
        journalActionSuggestedGlucoseMgDl = null
        journalActionSuggestedAmountFraction = null
        if (withHaptic) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
    fun showJournalAction(suggestion: ChartTimelineTapSuggestion) {
        if (!journalEditable) return
        if (journalActionTimestamp != null && !suggestion.forceMenu) {
            clearJournalAction(withHaptic = true)
            return
        }
        val suggestedMgDl = suggestion.suggestedDisplayGlucose?.let {
            if (isMmolUnit) com.zkcarl.zhitang.ui.util.GlucoseFormatter.mmolToMg(it) else it
        }
        journalActionTimestamp = suggestion.timestamp
        journalActionSuggestedGlucoseMgDl = suggestedMgDl
        journalActionSuggestedAmountFraction = suggestion.normalizedYFraction
        view.performHapticFeedback(
            if (suggestion.forceMenu) HapticFeedbackConstants.LONG_PRESS
            else HapticFeedbackConstants.CLOCK_TICK
        )
    }
    LaunchedEffect(journalEnabled) {
        if (!journalEnabled) {
            clearJournalAction()
            journalEditorRequest = null
        }
    }
    // Every way into the editor (markers, rows, menus) sets journalEditorRequest. Opened
    // while the journal is closed, it says full mode is in Settings; an editor left open when
    // the session locks again just closes, without a message.
    var journalWasEditable by remember { mutableStateOf(journalEditable) }
    LaunchedEffect(journalEditorRequest, journalEditable) {
        val justClosed = journalWasEditable && !journalEditable
        journalWasEditable = journalEditable
        if (!journalEditable) clearJournalAction()
        val request = journalEditorRequest
        if (request != null && !journalEditable) {
            journalEditorRequest = null
            if (!justClosed) fullModeGuard { journalEditorRequest = request }
        }
    }

    LaunchedEffect(journalEnabled, lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            journalNow = System.currentTimeMillis()
            if (journalEnabled) {
                while (true) {
                    delay(30_000L)
                    journalNow = System.currentTimeMillis()
                }
            }
        }
    }

    // Import launcher for glucose history. Accepts a Zhitang export package
    // (JSON) — from which ONLY the glucose section is imported — and history CSV
    // files. Settings/calibrations in a package are intentionally ignored here.
    fun toast(message: String) {
        android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_LONG).show()
    }
    val importLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                when (com.zkcarl.zhitang.data.ExportPackageExporter.detectImportFileType(context, uri)) {
                    com.zkcarl.zhitang.data.ExportPackageExporter.ImportFileType.EXPORT_PACKAGE -> {
                        com.zkcarl.zhitang.data.ExportPackageExporter.importHistoryFromPackage(context, uri)
                            .onSuccess { outcome ->
                                if (outcome == null || outcome.readings == 0) {
                                    // Valid package, but it has no glucose (e.g. settings-only export)
                                    toast(context.getString(R.string.import_no_glucose))
                                } else {
                                    toast(context.getString(R.string.imported_readings_count, outcome.readings))
                                    viewModel.onHistoryImported()
                                }
                            }
                            .onFailure { throwable ->
                                toast(context.getString(R.string.import_failed_with_error, throwable.localizedMessage ?: ""))
                            }
                    }
                    com.zkcarl.zhitang.data.ExportPackageExporter.ImportFileType.SETTINGS -> {
                        // A valid Zhitang settings export contains no glucose data
                        toast(context.getString(R.string.import_no_glucose))
                    }
                    com.zkcarl.zhitang.data.ExportPackageExporter.ImportFileType.OTHER -> {
                        val result = com.zkcarl.zhitang.data.HistoryExporter.importFromCsv(context, uri)
                        when {
                            result.success && result.successCount > 0 -> {
                                toast(context.getString(R.string.imported_readings_count, result.successCount))
                                viewModel.onHistoryImported()
                            }
                            result.success -> toast(context.getString(R.string.import_no_glucose))
                            // Say what was wrong with the file — a bare
                            // "unsupported" leaves the user guessing.
                            result.errorMessage != null ->
                                toast(context.getString(R.string.import_failed_with_error, result.errorMessage))
                            else -> toast(context.getString(R.string.import_unsupported_file))
                        }
                    }
                }
            }
        }
    }

    if (DashboardSensorWizards(
            showSibionicsWizard = showSibionicsWizard,
            onDismissSibionics = { showSibionicsWizard = false },
            showLibreWizard = showLibreWizard,
            onDismissLibre = { showLibreWizard = false },
            showDexcomWizard = showDexcomWizard,
            onDismissDexcom = { showDexcomWizard = false },
            showAccuChekWizard = showAccuChekWizard,
            onDismissAccuChek = { showAccuChekWizard = false },
            showCareSensAirWizard = showCareSensAirWizard,
            onDismissCareSensAir = { showCareSensAirWizard = false },
            showMedtrumWizard = showMedtrumWizard,
            onDismissMedtrum = { showMedtrumWizard = false },
            showAiDexWizard = showAiDexWizard,
            onDismissAiDex = { showAiDexWizard = false },
            showICanHealthWizard = showICanHealthWizard,
            onDismissICanHealth = { showICanHealthWizard = false },
            showMQWizard = showMQWizard,
            onDismissMQ = { showMQWizard = false },
            showAnytimeWizard = showAnytimeWizard,
            onDismissAnytime = { showAnytimeWizard = false },
            showOttaiWizard = showOttaiWizard,
            onDismissOttai = { showOttaiWizard = false },
            onNavigateToReadiness = onNavigateToReadiness,
            onRefreshData = viewModel::refreshData,
        )
    ) {
        return
    }

    DashboardJournalEditorHost(
        request = journalEditorRequest,
        journalEditable = journalEditable,
        unit = unit,
        suggestedDose = stateDoseHint,
        insulinPresets = journalInsulinPresets,
        foods = journalFoods,
        foodLibraryEnabled = journalFoodLibraryEnabled,
        foodOnlineEnabled = journalFoodOnlineEnabled,
        mealPhotoEnabled = journalMealPhotoEnabled,
        mealPhotoEndpointUrl = journalMealPhotoEndpointUrl,
        foodMacrosEnabled = journalFoodMacrosEnabled,
        doseJournalEntries = scopedJournalEntries,
        journalEnabled = journalEnabled,
        journalDoseCalculatorEnabled = journalDoseCalculatorEnabled,
        carbRatioGramsPerUnit = predictionCarbRatioGramsPerUnit,
        insulinSensitivityMgDlPerUnit = predictionInsulinSensitivityMgDlPerUnit,
        modelProfile = predictionModelProfile,
        doseTargetMgDl = predictionDoseTargetMgDl,
        glucoseHistory = glucoseHistory,
        journalGuard = journalGuard,
        sensorName = sensorName,
        onDismiss = { journalEditorRequest = null },
        onSavedType = { lastJournalType = it },
        onClearJournalAction = { clearJournalAction() },
        onSaveEntry = viewModel::saveJournalEntry,
        onDeleteEntry = viewModel::deleteJournalEntry,
    )

    // Undo snackbars are shown from the app root (UndoSnackbar), above the navigation bar.
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top),
        containerColor = com.zkcarl.zhitang.ui.theme.lookPageFill(MaterialTheme.colorScheme.background),
        // FAB removed - empty state now has inline cards
    ) { padding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val latestPoint = remember(glucoseHistory) {
                val tail = glucoseHistory.lastOrNull()
                if (tail == null || glucoseHistory.size < 2) {
                    tail
                } else {
                    val previous = glucoseHistory[glucoseHistory.lastIndex - 1]
                    if (tail.timestamp >= previous.timestamp) tail else glucoseHistory.maxByOrNull { it.timestamp }
                }
            }
            // Hero / six-tile glucose frame: one StateFlow snapshot (unit, thresholds,
            // reading, connection) instead of UiRefreshBus + ad-hoc Natives resolves.
            val glucoseUiSnapshot by GlucoseUiSnapshotStore.snapshot.collectAsStateWithLifecycle()
            val refreshRevision = glucoseUiSnapshot.revision
            val dashboardCurrentSnapshot = glucoseUiSnapshot.current
            val heroIsMmol = if (refreshRevision > 0L) {
                glucoseUiSnapshot.isMmol
            } else {
                com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmol(unit)
            }
            val heroTargetLow = if (refreshRevision > 0L) glucoseUiSnapshot.targetLow else targetLow
            val heroTargetHigh = if (refreshRevision > 0L) glucoseUiSnapshot.targetHigh else targetHigh
            val heroVeryLow = if (refreshRevision > 0L) glucoseUiSnapshot.veryLow else veryLowThreshold
            val heroVeryHigh = if (refreshRevision > 0L) glucoseUiSnapshot.veryHigh else veryHighThreshold
            val freshnessTick by produceState(
                initialValue = WallClock.SYSTEM.nowMillis(),
                key1 = hasSensorContext,
                key2 = dashboardCurrentSnapshot?.timeMillis,
                key3 = lifecycleOwner
            ) {
                if (!hasSensorContext) return@produceState
                val clock = WallClock.SYSTEM
                lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                    value = clock.nowMillis()
                    while (true) {
                        delay(15_000L)
                        value = clock.nowMillis()
                    }
                }
            }
            val dashboardDataState = remember(
                hasSensorContext,
                dashboardCurrentSnapshot?.timeMillis,
                latestPoint?.timestamp,
                freshnessTick
            ) {
                DisplayDataState.resolve(
                    sensorPresent = hasSensorContext,
                    currentTimestampMillis = dashboardCurrentSnapshot?.timeMillis ?: 0L,
                    latestHistoryTimestampMillis = latestPoint?.timestamp ?: 0L,
                    nowMillis = freshnessTick
                )
            }
            // Retire a stuck ReadingStale bus entry once live data is fresh again
            // (managed / history paths may not clear the bus the way GATT does).
            LaunchedEffect(dashboardDataState.isFresh, dashboardDataState.latestTimestampMillis) {
                if (!dashboardDataState.isFresh) return@LaunchedEffect
                if (DegradedStateBus.current() is DegradedState.ReadingStale) {
                    DegradedStateBus.clear()
                }
            }
            // The sensor card's out-of-reach prompt, repeated here for the main sensor:
            // the hero only says the value is old, not that the phone cannot get to it.
            // Only this sensor's own readings count: the chart's history and the current
            // value can come from another sensor that is still sending.
            val reachSensor = sensorName.ifBlank { activeSensorList.firstOrNull().orEmpty() }
            val reachRoomSerial = remember(reachSensor, refreshRevision) {
                com.zkcarl.zhitang.drivers.ManagedSensorRuntime.resolveUiSnapshot(reachSensor, reachSensor)?.serial ?: reachSensor
            }
            val reachLatestReading by remember(reachRoomSerial) {
                com.zkcarl.zhitang.data.HistoryRepository().getLatestReadingFlowForSensor(reachRoomSerial)
            }.collectAsStateWithLifecycle(initialValue = null)
            val reachOwnCurrentMs = dashboardCurrentSnapshot
                ?.takeIf { SensorIdentity.matches(it.sensorId, reachRoomSerial) }
                ?.timeMillis ?: 0L
            val sensorReach = rememberSensorReach(
                serial = reachSensor,
                lastReadingMs = maxOf(reachOwnCurrentMs, reachLatestReading?.timestamp ?: 0L),
            )
            val showSensorReachPrompt = hasSensorContext &&
                sensorReach.reach == com.zkcarl.zhitang.drivers.SensorReach.OUT_OF_REACH
            val adaptiveMetrics = rememberAdaptiveWindowMetrics()
            val isLandscape = adaptiveMetrics.isLandscape
            val topContentInset = padding.calculateTopPadding()
            val bottomContentInset = padding.calculateBottomPadding()
            val viewportHeight = remember(maxHeight, topContentInset, bottomContentInset) {
                (maxHeight - topContentInset - bottomContentInset).coerceAtLeast(0.dp)
            }
            val listState = rememberLazyListState()
            val collapseDistancePx = with(LocalDensity.current) { 220.dp.toPx() }
            // Held as a State rather than read through `by`: every consumer of this is
            // inside the chart item, and reading it out here recomposed the whole
            // ~1500-line dashboard body on every scrolled pixel.
            val collapseFractionState = remember(listState, collapseDistancePx, isLandscape) {
                derivedStateOf {
                    if (isLandscape) {
                        1f
                    } else if (listState.firstVisibleItemIndex > 0) {
                        1f
                    } else {
                        (listState.firstVisibleItemScrollOffset / collapseDistancePx).coerceIn(0f, 1f)
                    }
                }
            }
            var isChartExpanded by rememberSaveable(isLandscape) { mutableStateOf(!isLandscape) }
            var pendingStatusShare by remember {
                mutableStateOf<GlucoseStatusCardShare.Pending?>(null)
            }
            pendingStatusShare?.let { pending ->
                StatusCardSettleDialog(
                    primaryText = pending.primaryText,
                    ageLabel = pending.ageLabel,
                    valueColor = androidx.compose.ui.graphics.Color(pending.valueColorArgb),
                    onSettled = {
                        GlucoseStatusCardShare.share(
                            context = context,
                            primaryText = pending.primaryText,
                            rateMgdlPerMin = pending.rateMgdlPerMin,
                            readingMillis = pending.readingMillis,
                            isMmol = pending.isMmol,
                            primaryValue = pending.primaryValue,
                        )
                    },
                    onDismiss = { pendingStatusShare = null },
                )
            }
            // Collected rather than keyed on: as a LaunchedEffect key the fraction was
            // read during composition, which is the recomposition-per-frame again. The
            // hysteresis thresholds are unchanged.
            LaunchedEffect(collapseFractionState, isLandscape) {
                if (isLandscape) {
                    isChartExpanded = false
                    return@LaunchedEffect
                }
                snapshotFlow { collapseFractionState.value }.collect { fraction ->
                    isChartExpanded = if (isChartExpanded) fraction < 0.72f else fraction < 0.48f
                }
            }

            // Same gutter as the tab screens — one horizontal rhythm.
            val contentHorizontalPadding = when (adaptiveMetrics.layoutDensity) {
                AdaptiveLayoutDensity.Compact -> AppSpace.gutter
                AdaptiveLayoutDensity.Regular -> AppSpace.gutter
                AdaptiveLayoutDensity.Comfortable -> AppSpace.gutter + 4.dp
            }
            val contentGap = contentHorizontalPadding
            // Spotlight glucose only — metrics sit below the chart, so collapse
            // distance no longer reserves three equal-height tiles.
            val heroFallbackHeight = 84.dp
            val dashboardListTopPadding = AppSpace.row
            // Section gap between home groups (hero, chart, readings, metrics).
            val dashboardItemSpacing = AppSpace.section
            val voiceReadingsStatus = rememberVoiceReadingsStatus()
            val readingsTopSpacing = 0.dp
            val collapsedChartHorizontalPadding =
                if (com.zkcarl.zhitang.ui.theme.isAppStyleApple()) 0.dp else AppSpace.sm
            val defaultVisibleReadingRows = when (adaptiveMetrics.layoutDensity) {
                AdaptiveLayoutDensity.Compact -> 4.0f
                AdaptiveLayoutDensity.Regular -> 4.5f
                AdaptiveLayoutDensity.Comfortable -> 5.0f
            }
            val middleVisibleReadingRows = when (adaptiveMetrics.layoutDensity) {
                AdaptiveLayoutDensity.Compact -> 1.0f
                AdaptiveLayoutDensity.Regular -> 1.5f
                AdaptiveLayoutDensity.Comfortable -> 2.0f
            }
            val fallbackReadingRowHeight = when (adaptiveMetrics.layoutDensity) {
                AdaptiveLayoutDensity.Compact -> 56.dp
                AdaptiveLayoutDensity.Regular -> 58.dp
                AdaptiveLayoutDensity.Comfortable -> 60.dp
            }
            val density = LocalDensity.current
            var measuredHeaderHeightPx by rememberSaveable { mutableIntStateOf(0) }
            var measuredReadingBaselineHeightPx by rememberSaveable { mutableIntStateOf(0) }
            val measuredHeaderHeight = with(density) {
                if (measuredHeaderHeightPx > 0) measuredHeaderHeightPx.toDp() else heroFallbackHeight
            }
            val measuredReadingBaselineHeight = with(density) {
                if (measuredReadingBaselineHeightPx > 0) {
                    measuredReadingBaselineHeightPx.toDp()
                } else {
                    fallbackReadingRowHeight
                }
            }

            // --- GESTURE-CONTROLLED CHART EXPANSION (Nested Scroll) ---

            // Overlay tab + system gesture/nav — same clearance the LazyColumn uses in
            // contentPadding. Fullscreen boost must stop above it or the range picker
            // lands under the tab (and the metric strip is unreachable without a fling).
            val chromeBottomInset =
                com.zkcarl.zhitang.ui.theme.LocalMainChromeBottomInset.current
            val chartViewportReserve = remember(
                viewportHeight,
                measuredHeaderHeight,
                dashboardListTopPadding,
                dashboardItemSpacing,
                readingsTopSpacing
            ) {
                dashboardListTopPadding +
                    measuredHeaderHeight +
                    dashboardItemSpacing +
                    readingsTopSpacing
            }
            // Everything below the reserved header, which the row budgets are counted from.
            val chartViewportHeight = remember(viewportHeight, chartViewportReserve) {
                (viewportHeight - chartViewportReserve).coerceAtLeast(0.dp)
            }
            // Fully expanded still leaves the list's spacing under the range picker, the
            // same gap it has above the pinned stats, rather than running into the bottom —
            // and clears the overlay tab so 1H/3H/放大 stay tappable.
            val fullscreenChartItemHeight = remember(
                chartViewportHeight,
                dashboardItemSpacing,
                chromeBottomInset,
            ) {
                (chartViewportHeight - dashboardItemSpacing - chromeBottomInset)
                    .coerceAtLeast(0.dp)
            }
            val boundedFullscreenChartItemHeight = fullscreenChartItemHeight.coerceAtLeast(0.dp)
            val middleChartItemHeight = remember(
                chartViewportHeight,
                boundedFullscreenChartItemHeight,
                measuredReadingBaselineHeight,
                middleVisibleReadingRows
            ) {
                (chartViewportHeight - (measuredReadingBaselineHeight * middleVisibleReadingRows))
                    .coerceIn(0.dp, boundedFullscreenChartItemHeight)
            }
            val boundedMiddleChartItemHeight = middleChartItemHeight
                .coerceAtLeast(0.dp)
                .coerceAtMost(boundedFullscreenChartItemHeight)
            val collapsedChartItemHeight = remember(
                chartViewportHeight,
                boundedMiddleChartItemHeight,
                measuredReadingBaselineHeight,
                defaultVisibleReadingRows
            ) {
                (chartViewportHeight - (measuredReadingBaselineHeight * defaultVisibleReadingRows))
                    .coerceIn(0.dp, boundedMiddleChartItemHeight)
            }
            val boundedCollapsedChartItemHeight = collapsedChartItemHeight
                .coerceAtLeast(0.dp)
                .coerceAtMost(boundedFullscreenChartItemHeight)
            val middleChartBoostDp = (boundedMiddleChartItemHeight - boundedCollapsedChartItemHeight).coerceAtLeast(0.dp)
            val maxChartBoostDp = (boundedFullscreenChartItemHeight - boundedCollapsedChartItemHeight).coerceAtLeast(0.dp)
            val middleChartBoostPx = with(density) { middleChartBoostDp.toPx() }
            val maxChartBoostPx = with(density) { maxChartBoostDp.toPx() }

            // Portrait list order: optional banners, then the chart. Pull-to-expand
            // must key off the chart item, not absolute index 0.
            val dashboardChartItemIndex = remember(
                showSensorReachPrompt,
                appUpdateBannerVisible,
                stateDoseHintProfileNoticeDue,
            ) {
                var index = 0
                if (showSensorReachPrompt) index++
                if (appUpdateBannerVisible) index++
                if (stateDoseHintProfileNoticeDue) index++
                index
            }
            val chartScrollExpansion = rememberDashboardChartScrollExpansion(
                listState = listState,
                maxChartBoostPx = maxChartBoostPx,
                middleChartBoostPx = middleChartBoostPx,
                chartItemIndex = dashboardChartItemIndex,
            )
            val chartExpansionGestureGate = chartScrollExpansion.gestureGate
            val nestedScrollConnection = chartScrollExpansion.nestedScrollConnection

            // --- REUSABLE UI SECTIONS ---


            val recentReadings = remember(consumerHistory) {
                buildDisplayReadings(consumerHistory, limit = 10)
            }
            // Rows drawn vs points the row arrows regress over — see buildTrendHistory.
            // recentReadings stays an exact prefix of this, which is what keeps
            // ReadingRow's `history.drop(index)` aligned to the displayed rows.
            val recentReadingsTrendHistory = remember(consumerHistory) {
                buildTrendHistory(consumerHistory)
            }
            val recentReadingPeers = remember(recentReadings, consumerPeerDisplay) {
                recentReadings.map { reading -> consumerPeerDisplay.peersAt(reading.timestamp) }
            }
            // Per-row Δ: the hero's DisplayDeltaSource computation anchored at each
            // row's timestamp, over the same measured history the hero reads, so the
            // newest row and the hero can never disagree. Historical rows skip the
            // live freshness gate that blanks the hero after the reading timeout.
            val recentReadingDeltas = remember(
                dashboardRowsShowDelta, recentReadings, glucoseHistory, unit, deltaIntervalMinutes, viewMode, sensorName
            ) {
                if (dashboardRowsShowDelta) {
                    val isMmol = com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmol(unit)
                    recentReadings.map { reading ->
                        val sensorId = reading.sensorSerial?.takeIf { it.isNotBlank() }
                            ?: sensorName.takeIf { it.isNotBlank() }
                            ?: glucoseHistory.lastOrNull { !it.sensorSerial.isNullOrBlank() }?.sensorSerial
                        historicalReadingDelta(
                            history = glucoseHistory,
                            sensorId = sensorId,
                            shownAt = reading.timestamp,
                            viewMode = viewMode,
                            isMmol = isMmol,
                            deltaIntervalMinutes = deltaIntervalMinutes,
                        )
                    }
                } else {
                    emptyList()
                }
            }
            val recentReadingDeltaTexts = remember(recentReadingDeltas) {
                recentReadingDeltas.map { it?.text }
            }
            // The row's peer arrows regress over these points, so they read the same
            // smoothed series as the peer values beside them.
            val peerSeriesById = remember(consumerPeerDisplay) {
                consumerPeerDisplay.series.associateBy { it.sensorId }
            }
            val recentReadingJournalEntries = remember(recentReadings, consumerHistory, dashboardJournalEntries) {
                groupJournalEntriesByReading(recentReadings, dashboardJournalEntries, history = consumerHistory)
            }
            val journalOnlyRows = remember(recentReadings, recentReadingJournalEntries, dashboardJournalEntries) {
                journalRowsAfterReadings(
                    entries = dashboardJournalEntries,
                    readingEntries = recentReadingJournalEntries,
                    newestReadingMillis = recentReadings.maxOfOrNull { it.timestamp }
                )
            }
            val journalOnlyRowsContent: (@Composable () -> Unit)? = if (journalOnlyRows.isEmpty()) {
                null
            } else {
                {
                    // One past the end while readings follow, so the last of these draws the
                    // divider above them.
                    val rowCount = journalOnlyRows.size + if (recentReadings.isEmpty()) 0 else 1
                    journalOnlyRows.forEachIndexed { index, row ->
                        key(row.timestamp) {
                            JournalTimelineRow(
                                timestamp = row.timestamp,
                                unit = unit,
                                journalEntries = row.entries,
                                journalPresetsById = journalPresetsById,
                                journalFoodsById = journalFoodsById,
                                onJournalEntryClick = { entry ->
                                    if (entry.type == JournalEntryType.BLOOD_PRESSURE) return@JournalTimelineRow
                                    lastJournalType = entry.type
                                    clearJournalAction()
                                    journalEditorRequest = JournalEditorRequest(entry.type, entry.timestamp, entry)
                                },
                                onAddJournalEntry = {
                                    clearJournalAction()
                                    journalEditorRequest = JournalEditorRequest(lastJournalType, row.timestamp)
                                },
                                index = index,
                                totalCount = rowCount,
                                reserveValueSlot = false
                            )
                        }
                    }
                }
            }
            val triggerCalibrationIfEnabled: (CalibrationSheetState) -> Unit = { state ->
                val targetSensorId = when (state) {
                    is CalibrationSheetState.New -> state.sensorId
                    is CalibrationSheetState.Edit -> state.entity.sensorId
                    CalibrationSheetState.Hidden -> ""
                }
                val targetRawMode = when (state) {
                    is CalibrationSheetState.New -> {
                        val targetMode = state.viewModeOverride ?: viewMode
                        targetMode == 1 || targetMode == 3
                    }
                    is CalibrationSheetState.Edit -> state.entity.isRawMode
                    CalibrationSheetState.Hidden -> false
                }
                if (com.zkcarl.zhitang.data.calibration.CalibrationManager.isEnabledForMode(targetRawMode, targetSensorId)) {
                    onTriggerCalibration(state)
                }
            }

        // Compute calibrated value for current reading (respects viewMode)
            val isRawModeHero = viewMode == 1 || viewMode == 3
            val calibrationSensorId = sensorName.ifBlank { null }
            val calibratedValue = remember(
                latestPoint,
                viewMode,
                calibrationSensorId,
                predictionCalibrationRefresh,
                calibrationRevision
            ) {
                latestPoint?.let { point ->
                    SealedGlucoseValue.calibratedFor(
                        point = point,
                        isRawMode = isRawModeHero,
                        sensorId = calibrationSensorId
                    )
                }
            }

        val openJournalQuickAdd: ((JournalEntryType) -> Unit)? =
            if (!journalEditable) {
                null
            } else {
                { type ->
                    lastJournalType = type
                    journalEditorRequest = dashboardJournalQuickAddRequest(
                        type = type,
                        selectedPoint = dashboardChartViewport?.selectedPoint,
                        unit = unit,
                        alwaysNow = journalQuickAddAlwaysNow,
                    )
                }
            }

        // --- LAYOUT LOGIC ---

        // Empty state check
            if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        com.zkcarl.zhitang.ui.theme.lookPageFill(MaterialTheme.colorScheme.background),
                    ),
            )
            } else if (glucoseHistory.isEmpty() && !hasSensorContext && !sensorSetupSkipped) {
            com.zkcarl.zhitang.ui.components.DashboardEmptyState(
                allowedTypes = addableSensorTypes,
                // It turns the journal on, which a restricted phone may have closed.
                onContinueWithoutSensor = if (restrictedMode.canEditJournal) viewModel::skipSensorSetup else null,
                onSensorSelected = { type ->
                    when (type) {
                        com.zkcarl.zhitang.ui.components.SensorType.SIBIONICS -> showSibionicsWizard = true
                        com.zkcarl.zhitang.ui.components.SensorType.LIBRE -> showLibreWizard = true
                    com.zkcarl.zhitang.ui.components.SensorType.DEXCOM -> showDexcomWizard = true
                    com.zkcarl.zhitang.ui.components.SensorType.ACCUCHEK -> showAccuChekWizard = true
                    com.zkcarl.zhitang.ui.components.SensorType.CARESENS_AIR -> showCareSensAirWizard = true
                    com.zkcarl.zhitang.ui.components.SensorType.AIDEX -> showAiDexWizard = true
                    com.zkcarl.zhitang.ui.components.SensorType.ICANHEALTH -> showICanHealthWizard = true
                    com.zkcarl.zhitang.ui.components.SensorType.MQ -> showMQWizard = true
                        com.zkcarl.zhitang.ui.components.SensorType.ANYTIME -> showAnytimeWizard = true
                        com.zkcarl.zhitang.ui.components.SensorType.OTTAI -> showOttaiWizard = true
                        com.zkcarl.zhitang.ui.components.SensorType.MEDTRUM -> showMedtrumWizard = true
                }
            },
                // Importing writes history, which needs full mode like the settings import.
                onImportHistory = if (restrictedMode.locked) null else {
                    {
                    importLauncher.launch(
                        arrayOf(
                            "application/json",
                            "application/gzip",
                            "application/zstd",
                            "text/csv",
                            "text/comma-separated-values",
                            "text/tab-separated-values",
                            "*/*"
                        )
                    )
                    }
                },
                modifier = Modifier
                    .padding(padding),
                readinessContent = {
                    DashboardCgmReadinessBanner(onOpenReadiness = onNavigateToReadiness)
                    if (appUpdateBannerVisible) {
                        DashboardAppUpdateBanner(
                            modifier = Modifier.padding(top = AppSpace.row),
                            onOpenAppUpdates = onNavigateToAppUpdates
                        )
                    }
                    if (stateDoseHintProfileNoticeDue) {
                        StateDoseHintProfileBanner(
                            modifier = Modifier.padding(top = AppSpace.row),
                            onAcknowledge = { viewModel.acknowledgeStateDoseHintProfileNotice() },
                            onOpenModelProfile = onNavigateToPredictionModelProfile
                        )
                    }
                }
            )
            } else if (isLandscape) {
            // LANDSCAPE: SPLIT VIEW
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = contentHorizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(contentGap)
            ) {
                // Left Pane: Status + Info + History (Scrollable)
                LazyColumn(
                    modifier = Modifier
                        .weight(0.25f)
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
                    verticalArrangement = Arrangement.spacedBy(AppSpace.row),
                    contentPadding = PaddingValues(top = AppSpace.gutter, bottom = AppSpace.gutter)
                ) {
                     item(key = "landscape-hero") {
                        FontScaleCap {
                            DashboardCombinedHeader(
                                currentGlucose = currentGlucose,
                                currentRate = currentRate,
                                viewMode = viewMode,
                                latestPoint = latestPoint,
                                sensorName = sensorName,
                                daysRemaining = daysRemaining,
                                activeSensors = activeSensorList,
                                sensorStatus = sensorStatus,
                                sensorProgress = sensorProgress,
                                sensorHoursRemaining = sensorHoursRemaining,
                                currentDay = currentDay,
                                history = glucoseHistory, // Trend must see measured data: visual smoothing
                                // reshapes the recent slope, and the notification/broadcast
                                // arrow computes from unsmoothed history
                                calibratedValue = calibratedValue,
                                currentSnapshot = dashboardCurrentSnapshot,
                                dataState = dashboardDataState,
                                peerReadings = peerCurrentReadings,
                                onPeerReadingClick = { viewModel.promoteSensorToPrimary(it) },
                                isMmol = heroIsMmol,
                                targetLow = heroTargetLow,
                                targetHigh = heroTargetHigh,
                                veryLowThreshold = heroVeryLow,
                                veryHighThreshold = heroVeryHigh,
                                valueRangeColorsEnabled = glucoseRangeColorsDisplayEnabled,
                                showDelta = dashboardShowDelta,
                                showReadingAge = dashboardShowReadingAge,
                                deltaIntervalMinutes = deltaIntervalMinutes,
                                arrowForecastColorsEnabled = glucoseArrowForecastEnabled,
                                quietWindowUntilMs = quietWindowUntilMs,
                                onQuietWindowClick = onNavigateToQuietWindow,
                                onAddSensorClick = onNavigateToSensors,
                                onSensorCardClick = onNavigateToSensors,
                                onHeroClick = {
                                    val autoVal = latestPoint?.value ?: com.zkcarl.zhitang.GlucoseValueParser.parseFirstOrZero(currentGlucose)
                                    val rawVal = latestPoint?.rawValue ?: autoVal
                                    triggerCalibrationIfEnabled(
                                        CalibrationSheetState.New(
                                            autoVal,
                                            rawVal,
                                            latestPoint?.timestamp ?: System.currentTimeMillis(),
                                            latestPoint?.sensorSerial?.takeIf { it.isNotBlank() } ?: sensorName
                                        )
                                    )
                                },
                                onShareReading = {
                                    val snap = dashboardCurrentSnapshot
                                    val primary = snap?.primaryStr ?: currentGlucose
                                    val value = snap?.primaryValue
                                        ?: latestPoint?.value
                                        ?: com.zkcarl.zhitang.GlucoseValueParser.parseFirstOrZero(currentGlucose)
                                    pendingStatusShare = GlucoseStatusCardShare.pending(
                                        context = context,
                                        primaryText = primary,
                                        rateMgdlPerMin = snap?.rate ?: currentRate,
                                        readingMillis = snap?.timeMillis ?: latestPoint?.timestamp ?: 0L,
                                        isMmol = heroIsMmol,
                                        primaryValue = value,
                                    )
                                },
                            )
                        }
                    }

                    if (journalEnabled) {
                        item(key = "journal-metrics") {
                            JournalMetricsPanel(
                                entries = scopedJournalEntries,
                                presetsById = journalPresetsById,
                                showEiob = journalEiobDisplayEnabled,
                                paperCards = true,
                                compact = true,
                                auxiliaryStrip = true,
                                isMmol = isMmolUnit,
                                iobEntries = predictionJournalEntries,
                                basalIob = basalIobInput,
                                hiddenChartTypes = journalDashboardHiddenTypes,
                                onToggleChartType = { type ->
                                    viewModel.setJournalTypeShownOnDashboard(
                                        type,
                                        type in journalDashboardHiddenTypes
                                    )
                                },
                                onAddType = openJournalQuickAdd,
                                onEntryClick = if (!journalEditable) {
                                    null
                                } else {
                                    { entry ->
                                        lastJournalType = entry.type
                                        journalEditorRequest = JournalEditorRequest(
                                            entry.type,
                                            entry.timestamp,
                                            entry
                                        )
                                    }
                                },
                                glucoseHistory = glucoseHistory,
                                onOpenFoodLibrary = onNavigateToFoodLibrary,
                                homeTherapyEstimate = homeTherapyEstimate,
                            )
                        }
                    }

                    if (showSensorReachPrompt) {
                        item(key = "sensor-reach") {
                            SensorOutOfReachChip(
                                state = sensorReach,
                                host = SensorReachPromptHost.DASHBOARD,
                                onClick = onNavigateToSensors,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Pinned metrics live in the narrow left column here, two rows of
                    // two, rather than four cells squeezed across it.
                    if (showPinnedStats) {
                        item(key = "pinned-stats") {
                            FontScaleCap {
                                com.zkcarl.zhitang.ui.stats.PinnedStatsStrip(
                                    modifier = Modifier.padding(top = AppSpace.tile + 4.dp),
                                    rows = 2,
                                    windowState = pinnedStatsWindow
                                )
                            }
                        }
                    }


                    item(key = "cgm-readiness") {
                        DashboardCgmReadinessBanner(onOpenReadiness = onNavigateToReadiness)
                    }

                    if (appUpdateBannerVisible) {
                        item(key = "app-update-banner") {
                            DashboardAppUpdateBanner(onOpenAppUpdates = onNavigateToAppUpdates)
                        }
                    }

                    if (stateDoseHintProfileNoticeDue) {
                        item(key = "state-dose-hint-banner") {
                            StateDoseHintProfileBanner(
                                onAcknowledge = { viewModel.acknowledgeStateDoseHintProfileNotice() },
                                onOpenModelProfile = onNavigateToPredictionModelProfile
                            )
                        }
                    }

                    item(key = "recent-readings") {
                        DashboardRecentReadingsSection(
                            recentReadings = recentReadings,
                            unit = unit,
                            viewMode = viewMode,
                            onViewHistory = onNavigateToHistory,
                            leadingRows = journalOnlyRowsContent,
                            recentReadingsTrendHistory = recentReadingsTrendHistory,
                            recentReadingDeltas = recentReadingDeltas,
                            recentReadingDeltaTexts = recentReadingDeltaTexts,
                            recentReadingPeers = recentReadingPeers,
                            peerSeriesById = peerSeriesById,
                            multiSensorActive = multiSensorActive,
                            sensorName = sensorName,
                            calibrations = calibrations,
                            recentReadingJournalEntries = recentReadingJournalEntries,
                            journalPresetsById = journalPresetsById,
                            journalEnabled = journalEnabled,
                            lastJournalType = lastJournalType,
                            sensorViewModes = sensorViewModes,
                            onJournalEntryClick = { entry ->
                                if (entry.type != JournalEntryType.BLOOD_PRESSURE) {
                                    lastJournalType = entry.type
                                    clearJournalAction()
                                    journalEditorRequest = JournalEditorRequest(entry.type, entry.timestamp, entry)
                                }
                            },
                            onOpenJournalEditor = { journalEditorRequest = it },
                            onClearJournalAction = { clearJournalAction() },
                            onTriggerCalibration = triggerCalibrationIfEnabled,
                            onDeleteReading = if (restrictedMode.canClearData) {
                                { point -> viewModel.deleteHistoryReading(point, sensorName) }
                            } else {
                                null
                            },
                            onBaselineHeightMeasured = null,
                        )
                    }
                }

                // Right pane: the chart really is the whole pane in landscape, so it is
                // drawn full-bleed (expandedProgress = 1) rather than as an inset card
                // floating inside its own container. Pinned metrics ride underneath it.
                Column(
                    modifier = Modifier
                        .weight(0.75f)
                        .fillMaxHeight()
                        // The scaffold only consumes the top inset, so the bottom one has
                        // to be taken here or the strip sits under the gesture bar.
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                        .padding(top = AppSpace.gutter, bottom = AppSpace.gutter)
                ) {
                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                    DashboardChartPane(
                                        modifier = Modifier.fillMaxSize(),
                                        glucoseHistory = glucoseHistory,
                                        primarySensorId = sensorName,
                                        dataBounds = chartDataBounds,
                                        onVisibleRangeChanged = onDashboardVisibleRangeChanged,
                                        multiSensorDisplay = multiSensorDisplay,
                                        mainSensorOwnership = mainSensorOwnership,
                                        peerPredictionSeries = peerPredictionSeries,
                                        journalMarkers = journalChartMarkers,
                                        activeInsulinSummary = activeInsulinSummary.takeUnless { journalEnabled },
                                        activeCarbsGrams = activeCarbsGrams.takeUnless { journalEnabled },
                                        stateDoseHint = stateDoseHint,
                                        activeInsulinFromRemote = activeInsulinFromRemote,
                                        showEiob = journalEiobDisplayEnabled,
                                        appChartRangeColors = appChartRangeColorsEnabled,
                                        predictionSeries = predictionSeries,
                                        graphSmoothingMinutes = visualSmoothingMinutes,
                                        graphCollapseMinutes = visualCollapseMinutes,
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
                                        selectedTimeRange = timeRange,
                                        onTimeRangeSelected = { timeRange = it },
                                        headerAccessory = voiceReadingsStatus?.let { voice ->
                                            { compact -> VoiceReadingsChartPill(voice, compact) }
                                        },
                                        journalEnabled = journalEnabled,
                                        journalActionTimestamp = journalActionTimestamp,
                                        journalActionDisplayValue = journalActionSuggestedDisplayValue,
                                        journalActionAnchor = journalActionAnchor,
                                        journalActionSuggestedGlucoseMgDl = journalActionSuggestedGlucoseMgDl,
                                        journalActionSuggestedAmountFraction = journalActionSuggestedAmountFraction,
                                        journalEntriesById = journalEntriesById,
                                        onClearJournalAction = { clearJournalAction() },
                                        onShowJournalAction = { showJournalAction(it) },
                                        onOpenJournalEditor = { journalEditorRequest = it },
                                        onRememberJournalType = { lastJournalType = it },
                                        onTriggerCalibration = triggerCalibrationIfEnabled,
                                        onViewportSnapshotChanged = { dashboardChartViewport = it },
                                        isExpanded = true,
                                        expandedProgress = 1f,
                                        healthConnectActivity = healthConnectActivityEnabled,
                                    )
                        }

                }
            }
            } else {
            // PORTRAIT: sticky floating glucose strip above a scrolling body.
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                Column(
                    modifier = Modifier
                        .zIndex(2f)
                        .fillMaxWidth()
                        // Opaque page fill so expanded chart does not show through sticky gaps.
                        .background(
                            when {
                                com.zkcarl.zhitang.ui.theme.isAppStyleApple() ->
                                    com.zkcarl.zhitang.ui.theme.lookSurface()
                                com.zkcarl.zhitang.ui.theme.isAppStyleLiquid() ->
                                    com.zkcarl.zhitang.ui.theme.lookSurface()
                                else -> MaterialTheme.colorScheme.background
                            }
                        )
                        .padding(
                            horizontal = if (com.zkcarl.zhitang.ui.theme.isAppStyleApple()) {
                                0.dp
                            } else {
                                contentHorizontalPadding
                            }
                        )
                        .padding(top = dashboardListTopPadding, bottom = AppSpace.xs)
                        .onSizeChanged { measuredHeaderHeightPx = it.height }
                ) {
                    FontScaleCap {
                        DashboardCombinedHeader(
                            currentGlucose = currentGlucose,
                            currentRate = currentRate,
                            viewMode = viewMode,
                            latestPoint = latestPoint,
                            sensorName = sensorName,
                            daysRemaining = daysRemaining,
                            activeSensors = activeSensorList,
                            sensorStatus = sensorStatus,
                            sensorProgress = sensorProgress,
                            sensorHoursRemaining = sensorHoursRemaining,
                            currentDay = currentDay,
                            history = glucoseHistory, // Trend must see measured data: visual smoothing
                            // reshapes the recent slope, and the notification/broadcast
                            // arrow computes from unsmoothed history
                            calibratedValue = calibratedValue,
                            currentSnapshot = dashboardCurrentSnapshot,
                            dataState = dashboardDataState,
                            peerReadings = peerCurrentReadings,
                            onPeerReadingClick = { viewModel.promoteSensorToPrimary(it) },
                            isMmol = heroIsMmol,
                            targetLow = heroTargetLow,
                            targetHigh = heroTargetHigh,
                            veryLowThreshold = heroVeryLow,
                            veryHighThreshold = heroVeryHigh,
                            valueRangeColorsEnabled = glucoseRangeColorsDisplayEnabled,
                            showDelta = dashboardShowDelta,
                            showReadingAge = dashboardShowReadingAge,
                            deltaIntervalMinutes = deltaIntervalMinutes,
                            arrowForecastColorsEnabled = glucoseArrowForecastEnabled,
                            quietWindowUntilMs = quietWindowUntilMs,
                            onQuietWindowClick = onNavigateToQuietWindow,
                            onAddSensorClick = onNavigateToSensors,
                            onSensorCardClick = onNavigateToSensors,
                            onHeroClick = {
                                val autoVal = latestPoint?.value ?: com.zkcarl.zhitang.GlucoseValueParser.parseFirstOrZero(currentGlucose)
                                val rawVal = latestPoint?.rawValue ?: autoVal
                                triggerCalibrationIfEnabled(
                                    CalibrationSheetState.New(
                                        autoVal,
                                        rawVal,
                                        latestPoint?.timestamp ?: System.currentTimeMillis(),
                                        latestPoint?.sensorSerial?.takeIf { it.isNotBlank() } ?: sensorName
                                    )
                                )
                            },
                            onShareReading = {
                                val snap = dashboardCurrentSnapshot
                                val primary = snap?.primaryStr ?: currentGlucose
                                val value = snap?.primaryValue
                                    ?: latestPoint?.value
                                    ?: com.zkcarl.zhitang.GlucoseValueParser.parseFirstOrZero(currentGlucose)
                                pendingStatusShare = GlucoseStatusCardShare.pending(
                                    context = context,
                                    primaryText = primary,
                                    rateMgdlPerMin = snap?.rate ?: currentRate,
                                    readingMillis = snap?.timeMillis ?: latestPoint?.timestamp ?: 0L,
                                    isMmol = isMmolUnit,
                                    primaryValue = value,
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            // Journal metrics / sensor details live below the chart.
                            showSensorPanel = !journalEnabled,
                            spotlight = true,
                        )
                    }
                    DashboardCgmReadinessBanner(
                        onOpenReadiness = onNavigateToReadiness
                    )
                }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(listState, chartExpansionGestureGate, chartScrollExpansion, dashboardChartItemIndex) {
                        awaitEachGesture {
                            awaitFirstDown(
                                requireUnconsumed = false,
                                pass = PointerEventPass.Initial
                            )
                            chartExpansionGestureGate.onGestureStarted(
                                startedAtTop = isDashboardChartExpandAnchor(
                                    firstVisibleItemIndex = listState.firstVisibleItemIndex,
                                    firstVisibleItemScrollOffset = listState.firstVisibleItemScrollOffset,
                                    chartItemIndex = dashboardChartItemIndex,
                                ),
                                chartExpanded = chartScrollExpansion.boostProgress > 0f
                            )
                            try {
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Final)
                                } while (event.changes.any { it.pressed })
                            } finally {
                                chartExpansionGestureGate.onGestureEnded()
                            }
                        }
                    }
                    .nestedScroll(nestedScrollConnection),
                state = listState,
                // Gutter between blocks — section (36) left a big hole under the 2×2 tiles.
                // Chart height math still uses dashboardItemSpacing (= section).
                verticalArrangement = Arrangement.spacedBy(AppSpace.gutter),
                contentPadding = PaddingValues(
                    bottom = com.zkcarl.zhitang.ui.components.TabScreenDefaults.BottomPadding +
                        com.zkcarl.zhitang.ui.theme.LocalMainChromeBottomInset.current,
                )
            ) {
                if (showSensorReachPrompt) {
                    item(key = "sensor-reach") {
                        SensorOutOfReachChip(
                            state = sensorReach,
                            host = SensorReachPromptHost.DASHBOARD,
                            onClick = onNavigateToSensors,
                            modifier = Modifier
                                .padding(horizontal = contentHorizontalPadding)
                                .fillMaxWidth(),
                        )
                    }
                }

                if (appUpdateBannerVisible) {
                    item(key = "app-update-banner") {
                        DashboardAppUpdateBanner(
                            modifier = Modifier.padding(horizontal = contentHorizontalPadding),
                            onOpenAppUpdates = onNavigateToAppUpdates
                        )
                    }
                }

                if (stateDoseHintProfileNoticeDue) {
                    item(key = "state-dose-hint-banner") {
                        StateDoseHintProfileBanner(
                            modifier = Modifier.padding(horizontal = contentHorizontalPadding),
                            onAcknowledge = { viewModel.acknowledgeStateDoseHintProfileNotice() },
                            onOpenModelProfile = onNavigateToPredictionModelProfile
                        )
                    }
                }

                item(key = "dashboard-chart") {
                    // Every scroll-driven value is read here rather than in the screen
                    // body, so a scroll invalidates this item and nothing else.
                    val collapseFraction = collapseFractionState.value
                    val chartBoostProgress = chartScrollExpansion.boostProgress
                    val chartHeightBoostDp = with(density) {
                        (chartBoostProgress * maxChartBoostPx).toDp()
                    }
                    // While the list is moving or boost is settling, springs fight the
                    // finger / settle spring — follow the live values 1:1 instead.
                    val scrolling = listState.isScrollInProgress
                    val boostSettling = chartScrollExpansion.isSettling
                    val followLiveChartMotion = scrolling || boostSettling
                    val animatedCollapse by animateFloatAsState(
                        targetValue = collapseFraction,
                        animationSpec = if (followLiveChartMotion) {
                            tween(durationMillis = 0)
                        } else {
                            // Paper unfold: size spring may overshoot slightly when settling.
                            ExpressiveMotion.defaultSpatial()
                        },
                        label = "DashboardChartCollapse"
                    )
                    val collapseForLayout = if (followLiveChartMotion) collapseFraction else animatedCollapse
                    val expandedProgress = (1f - collapseForLayout).coerceIn(0f, 1f)

                    // Portrait chart sizing is anchored to explicit visible-row budgets:
                    // top state shows ~3-4 rows, middle shows ~1-2, fullscreen hides the list.
                    val chartItemHeightTarget = (boundedCollapsedChartItemHeight + chartHeightBoostDp)
                        .coerceIn(boundedCollapsedChartItemHeight, boundedFullscreenChartItemHeight)
                    val animatedChartHorizontalPadding = collapsedChartHorizontalPadding * collapseForLayout
                    val animatedChartItemHeight by animateDpAsState(
                        targetValue = chartItemHeightTarget,
                        animationSpec = if (followLiveChartMotion) {
                            tween(durationMillis = 0)
                        } else {
                            ExpressiveMotion.slowSpatial()
                        },
                        label = "DashboardChartItemHeight"
                    )
                    val chartItemHeight = if (followLiveChartMotion) chartItemHeightTarget else animatedChartItemHeight
                    Box(
                        modifier = Modifier
                            // Under every other item: expanded, the chart's grid carries on
                            // behind the hero above and the readings below, and those cards
                            // have to land on top of it, not under it.
                            .zIndex(-1f)
                            .padding(horizontal = animatedChartHorizontalPadding.coerceAtLeast(0.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(chartItemHeight)
                        ) {
                                    DashboardChartPane(
                                        modifier = Modifier.fillMaxSize(),
                                        glucoseHistory = glucoseHistory,
                                        primarySensorId = sensorName,
                                        dataBounds = chartDataBounds,
                                        onVisibleRangeChanged = onDashboardVisibleRangeChanged,
                                        multiSensorDisplay = multiSensorDisplay,
                                        mainSensorOwnership = mainSensorOwnership,
                                        peerPredictionSeries = peerPredictionSeries,
                                        journalMarkers = journalChartMarkers,
                                        activeInsulinSummary = activeInsulinSummary.takeUnless { journalEnabled },
                                        activeCarbsGrams = activeCarbsGrams.takeUnless { journalEnabled },
                                        stateDoseHint = stateDoseHint,
                                        activeInsulinFromRemote = activeInsulinFromRemote,
                                        showEiob = journalEiobDisplayEnabled,
                                        appChartRangeColors = appChartRangeColorsEnabled,
                                        predictionSeries = predictionSeries,
                                        graphSmoothingMinutes = visualSmoothingMinutes,
                                        graphCollapseMinutes = visualCollapseMinutes,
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
                                        selectedTimeRange = timeRange,
                                        onTimeRangeSelected = { timeRange = it },
                                        headerAccessory = voiceReadingsStatus?.let { voice ->
                                            { compact -> VoiceReadingsChartPill(voice, compact) }
                                        },
                                        journalEnabled = journalEnabled,
                                        journalActionTimestamp = journalActionTimestamp,
                                        journalActionDisplayValue = journalActionSuggestedDisplayValue,
                                        journalActionAnchor = journalActionAnchor,
                                        journalActionSuggestedGlucoseMgDl = journalActionSuggestedGlucoseMgDl,
                                        journalActionSuggestedAmountFraction = journalActionSuggestedAmountFraction,
                                        journalEntriesById = journalEntriesById,
                                        onClearJournalAction = { clearJournalAction() },
                                        onShowJournalAction = { showJournalAction(it) },
                                        onOpenJournalEditor = { journalEditorRequest = it },
                                        onRememberJournalType = { lastJournalType = it },
                                        onTriggerCalibration = triggerCalibrationIfEnabled,
                                        onViewportSnapshotChanged = { dashboardChartViewport = it },
                                        isExpanded = isChartExpanded,
                                        expandedProgress = expandedProgress,
                                        chartBoostProgress = chartBoostProgress,
                                        onToggleExpanded = chartScrollExpansion.toggleBoostExpand,
                                        backdropBleed = viewportHeight,
                                        backdropContentInset = contentHorizontalPadding,
                                        healthConnectActivity = healthConnectActivityEnabled,
                                    )
                        }
                    }

                    // Shares the chart's item so the gap above it can be set here. It is the
                    // list's own spacing: the strip sits as far from the range picker as
                    // the readings sit from the strip, collapsed or expanded.
                    if (showPinnedStats) {
                        FontScaleCap {
                            com.zkcarl.zhitang.ui.stats.PinnedStatsStrip(
                                modifier = Modifier.padding(
                                    start = contentHorizontalPadding,
                                    end = contentHorizontalPadding,
                                    // Tight to the range picker — section (36dp) read as empty air.
                                    top = AppSpace.tile + 4.dp,
                                ),
                                windowState = pinnedStatsWindow
                            )
                        }
                    }
                }

                if (journalEnabled) {
                    item(key = "home-metrics") {
                        Box(
                            Modifier.padding(horizontal = contentHorizontalPadding)
                        ) {
                            JournalMetricsPanel(
                                entries = scopedJournalEntries,
                                presetsById = journalPresetsById,
                                showEiob = journalEiobDisplayEnabled,
                                paperCards = true,
                                compact = true,
                                auxiliaryStrip = true,
                                isMmol = isMmolUnit,
                                iobEntries = predictionJournalEntries,
                                basalIob = basalIobInput,
                                hiddenChartTypes = journalDashboardHiddenTypes,
                                onToggleChartType = { type ->
                                    viewModel.setJournalTypeShownOnDashboard(
                                        type,
                                        type in journalDashboardHiddenTypes
                                    )
                                },
                                onAddType = openJournalQuickAdd,
                                onEntryClick = if (!journalEditable) {
                                    null
                                } else {
                                    { entry ->
                                        lastJournalType = entry.type
                                        journalEditorRequest = JournalEditorRequest(
                                            entry.type,
                                            entry.timestamp,
                                            entry
                                        )
                                    }
                                },
                                glucoseHistory = glucoseHistory,
                                onOpenFoodLibrary = onNavigateToFoodLibrary,
                                homeTherapyEstimate = homeTherapyEstimate,
                            )
                        }
                    }
                }

                item(key = "recent-readings") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .padding(
                                start = contentHorizontalPadding,
                                top = readingsTopSpacing,
                                end = contentHorizontalPadding
                            )
                    ) {
                        DashboardRecentReadingsSection(
                            recentReadings = recentReadings,
                            unit = unit,
                            viewMode = viewMode,
                            onViewHistory = onNavigateToHistory,
                            leadingRows = journalOnlyRowsContent,
                            recentReadingsTrendHistory = recentReadingsTrendHistory,
                            recentReadingDeltas = recentReadingDeltas,
                            recentReadingDeltaTexts = recentReadingDeltaTexts,
                            recentReadingPeers = recentReadingPeers,
                            peerSeriesById = peerSeriesById,
                            multiSensorActive = multiSensorActive,
                            sensorName = sensorName,
                            calibrations = calibrations,
                            recentReadingJournalEntries = recentReadingJournalEntries,
                            journalPresetsById = journalPresetsById,
                            journalEnabled = journalEnabled,
                            lastJournalType = lastJournalType,
                            sensorViewModes = sensorViewModes,
                            onJournalEntryClick = { entry ->
                                if (entry.type != JournalEntryType.BLOOD_PRESSURE) {
                                    lastJournalType = entry.type
                                    clearJournalAction()
                                    journalEditorRequest = JournalEditorRequest(entry.type, entry.timestamp, entry)
                                }
                            },
                            onOpenJournalEditor = { journalEditorRequest = it },
                            onClearJournalAction = { clearJournalAction() },
                            onTriggerCalibration = triggerCalibrationIfEnabled,
                            onDeleteReading = if (restrictedMode.canClearData) {
                                { point -> viewModel.deleteHistoryReading(point, sensorName) }
                            } else {
                                null
                            },
                            onBaselineHeightMeasured = { measuredReadingBaselineHeightPx = it },
                        )
                    }
                    }
                }

            } // LazyColumn
            } // sticky floating hero Column
            }

            DashboardJournalQuickAddFab(
                visible = journalEnabled && journalDashboardQuickAdd && journalEditable,
                expanded = dashboardFabExpanded,
                onExpandedChange = { dashboardFabExpanded = it },
                unit = unit,
                journalQuickAddAlwaysNow = journalQuickAddAlwaysNow,
                selectedChartPoint = dashboardChartViewport?.selectedPoint,
                onClearJournalAction = { clearJournalAction() },
                onOpenEditor = { journalEditorRequest = it },
                onRememberType = { lastJournalType = it },
            )
        }
    }

}
