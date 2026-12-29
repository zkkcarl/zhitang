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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.material3.Slider
import com.zkcarl.zhitang.ui.components.TabScreenDefaults
import com.zkcarl.zhitang.ui.restricted.addableSensorTypes
import com.zkcarl.zhitang.ui.components.TabScreenHeader
import com.zkcarl.zhitang.ui.components.StyledSwitch
import com.zkcarl.zhitang.ui.lifetimeEndMs
import com.zkcarl.zhitang.ui.theme.ShapesV3
import com.zkcarl.zhitang.ui.theme.AppSpace
import com.zkcarl.zhitang.ui.theme.AppTokens
import com.zkcarl.zhitang.ui.viewmodel.SensorInfo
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
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.graphics.RectangleShape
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

import androidx.compose.ui.draw.alpha

import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally

import kotlinx.coroutines.launch
import com.zkcarl.zhitang.CurrentDisplaySource
import com.zkcarl.zhitang.DataSmoothing
import com.zkcarl.zhitang.DisplayDataState
import com.zkcarl.zhitang.Libre3NfcSettings
import com.zkcarl.zhitang.Natives
import com.zkcarl.zhitang.Notify
import com.zkcarl.zhitang.SensorBluetooth
import com.zkcarl.zhitang.QRmake
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.MainActivity
import com.zkcarl.zhitang.UiRefreshBus
import android.widget.Toast
import com.zkcarl.zhitang.data.journal.JournalEntry
import com.zkcarl.zhitang.data.journal.JournalEntryType
import com.zkcarl.zhitang.data.journal.JournalInsulinPreset
import com.zkcarl.zhitang.data.prediction.GlucosePredictionSeries
import com.zkcarl.zhitang.data.prediction.GlucosePredictionSeriesKind
import com.zkcarl.zhitang.data.prediction.PredictiveSimulationSettings
import com.zkcarl.zhitang.data.prediction.buildGlucosePrediction
import com.zkcarl.zhitang.ui.journal.JournalDoseProfile
import com.zkcarl.zhitang.ui.journal.JournalEntrySheet
import com.zkcarl.zhitang.ui.journal.JournalInlineChip
import com.zkcarl.zhitang.ui.journal.JournalSettingsScreen
import com.zkcarl.zhitang.ui.journal.buildJournalChartMarkers
import com.zkcarl.zhitang.ui.journal.journalTypeColor
import com.zkcarl.zhitang.ui.journal.journalTypeSelectedContainerColor
import com.zkcarl.zhitang.ui.journal.journalTypeSubtleContainerColor
import com.zkcarl.zhitang.ui.viewmodel.DashboardViewModel
import com.zkcarl.zhitang.ui.theme.displayLargeExpressive
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.ui.res.stringResource
import java.util.Locale
import androidx.compose.material3.Icon
import androidx.compose.ui.platform.LocalUriHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import com.zkcarl.zhitang.ui.symbols.Symbols

private fun String.capitalize(): String {
    return this.replaceFirstChar { if (it.isLowerCase()) it.titlecase(java.util.Locale.getDefault()) else it.toString() }
}

@Composable
fun SensorScreen(
    onNavigateToMqAccount: () -> Unit = {},
    onNavigateToReadiness: () -> Unit = {},
    viewModel: com.zkcarl.zhitang.ui.viewmodel.SensorViewModel = viewModel(),
) {
    val context = LocalContext.current
    val sensors by viewModel.sensors.collectAsStateWithLifecycle()
    val adaptiveMetrics = rememberAdaptiveWindowMetrics()
    val compactLayout = adaptiveMetrics.isCompact
    val panelPadding = AppSpace.cardGap
    val fabPadding = AppSpace.page
    
    // Start/stop real-time polling based on screen visibility.
    // Tied to the lifecycle, not just to composition: this screen is a tab, so leaving the
    // app while it is open keeps it composed. Without ON_START/ON_STOP the refresh loop would
    // keep polling native sensor state in the background forever.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.startPolling()
                Lifecycle.Event.ON_STOP -> viewModel.stopPolling()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopPolling() // Stop when leaving screen
        }
    }
    
    // State for sensor type picker and wizards
    var showSensorPicker by remember { mutableStateOf(false) }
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

    val openWizard: (com.zkcarl.zhitang.ui.components.SensorType) -> Unit = { type ->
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
    }

    // Restricted mode: simplified cards, and adding only the families the adult allowed.
    val restricted by com.zkcarl.zhitang.RestrictedMode.state.collectAsStateWithLifecycle()
    val restrictedLocked = restricted.locked
    val allowedSensorTypes = restricted.addableSensorTypes()
    // Restricted again (or a family no longer allowed) with its setup open: close it.
    LaunchedEffect(allowedSensorTypes) {
        val allowed = allowedSensorTypes ?: return@LaunchedEffect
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
        if (allowed.isEmpty()) showSensorPicker = false
    }
    val canAddSensor = allowedSensorTypes == null || allowedSensorTypes.isNotEmpty()
    val requestFullMode = com.zkcarl.zhitang.ui.restricted.LocalRequestFullMode.current
    val onAddSensor: () -> Unit = {
        // One allowed family: straight to its setup, no picker with a single row.
        val only = allowedSensorTypes?.singleOrNull()
        if (only != null) openWizard(only) else showSensorPicker = true
    }

    // Sensor Type Picker Bottom Sheet
    if (showSensorPicker && canAddSensor) {
        com.zkcarl.zhitang.ui.components.SensorTypePicker(
            onDismiss = { showSensorPicker = false },
            onSensorSelected = { type ->
                showSensorPicker = false
                openWizard(type)
            },
            allowedTypes = allowedSensorTypes,
        )
    }

    // Sibionics Setup Wizard (Full Screen)
    if (showSibionicsWizard) {
        com.zkcarl.zhitang.ui.setup.SibionicsSetupWizard(
            onDismiss = { showSibionicsWizard = false },
            onNavigateToReadiness = onNavigateToReadiness,
            onComplete = {
                showSibionicsWizard = false
                viewModel.refreshSensors()
            }
        )
        return // Exit early to show wizard full screen
    }
    
    // Libre Setup Wizard
    if (showLibreWizard) {
        com.zkcarl.zhitang.ui.setup.LibreSetupWizard(
            onDismiss = { showLibreWizard = false },
            onNavigateToReadiness = onNavigateToReadiness,
            onScanNfc = {
                showLibreWizard = false
                com.zkcarl.zhitang.MainActivity.launchLibreNfcScan()
            }
        )
        return
    }
    
    // Dexcom Setup Wizard
    if (showDexcomWizard) {
        com.zkcarl.zhitang.ui.setup.DexcomSetupWizard(
            onDismiss = {
                showDexcomWizard = false
            },
            onNavigateToReadiness = onNavigateToReadiness,
            onScanResult = { raw ->
                com.zkcarl.zhitang.MainActivity.handleInlineQrScan(raw, com.zkcarl.zhitang.MainActivity.REQUEST_BARCODE)
                showDexcomWizard = false
            }
        )
        return
    }

    // Accu-Chek Setup Wizard
    if (showAccuChekWizard) {
        com.zkcarl.zhitang.ui.setup.AccuChekSetupWizard(
            onDismiss = {
                showAccuChekWizard = false
            },
            onNavigateToReadiness = onNavigateToReadiness,
            onScanResult = { raw ->
                com.zkcarl.zhitang.MainActivity.handleInlineQrScan(raw, com.zkcarl.zhitang.MainActivity.REQUEST_BARCODE)
                showAccuChekWizard = false
            }
        )
        return
    }

    // CareSens Air Setup Wizard
    if (showCareSensAirWizard) {
        com.zkcarl.zhitang.ui.setup.CareSensAirSetupWizard(
            onDismiss = {
                showCareSensAirWizard = false
            },
            onNavigateToReadiness = onNavigateToReadiness,
            onScanResult = { raw ->
                com.zkcarl.zhitang.MainActivity.handleInlineQrScan(raw, com.zkcarl.zhitang.MainActivity.REQUEST_BARCODE)
                showCareSensAirWizard = false
            }
        )
        return
    }
    
    // AiDex Setup Wizard (Edit 48e: was missing — selecting AiDex from SensorTypePicker did nothing)
    if (showAiDexWizard) {
        com.zkcarl.zhitang.ui.setup.AiDexSetupWizard(
            onDismiss = { showAiDexWizard = false },
            onNavigateToReadiness = onNavigateToReadiness,
            onComplete = {
                showAiDexWizard = false
                viewModel.refreshSensors()
            }
        )
        return
    }

    if (showMedtrumWizard) {
        com.zkcarl.zhitang.ui.setup.MedtrumSetupWizard(
            onDismiss = { showMedtrumWizard = false },
            onNavigateToReadiness = onNavigateToReadiness,
            onComplete = {
                showMedtrumWizard = false
                viewModel.refreshSensors()
            }
        )
        return
    }

    if (showICanHealthWizard) {
        com.zkcarl.zhitang.ui.setup.ICanHealthSetupWizard(
            onDismiss = { showICanHealthWizard = false },
            onNavigateToReadiness = onNavigateToReadiness,
            onComplete = {
                showICanHealthWizard = false
                viewModel.refreshSensors()
            }
        )
        return
    }

    // MQ / Glutec Setup Wizard
    if (showMQWizard) {
        com.zkcarl.zhitang.ui.setup.MQSetupWizard(
            onDismiss = { showMQWizard = false },
            onNavigateToReadiness = onNavigateToReadiness,
            onComplete = {
                showMQWizard = false
                viewModel.refreshSensors()
            },
        )
        return
    }

    // Anytime / Yuwell CT3 Setup Wizard
    if (showAnytimeWizard) {
        com.zkcarl.zhitang.ui.setup.AnytimeSetupWizard(
            onDismiss = { showAnytimeWizard = false },
            onNavigateToReadiness = onNavigateToReadiness,
            onComplete = {
                showAnytimeWizard = false
                viewModel.refreshSensors()
            },
        )
        return
    }


    // Ottai Setup Wizard
    if (showOttaiWizard) {
        com.zkcarl.zhitang.ui.setup.OttaiSetupWizard(
            onDismiss = { showOttaiWizard = false },
            onComplete = {
                showOttaiWizard = false
                viewModel.refreshSensors()
            },
        )
        return
    }

    val tabGutter = TabScreenDefaults.gutter()

    // Use Box instead of Scaffold to avoid double padding from parent nav
    Box(modifier = Modifier.fillMaxSize().statusBarsPadding()) {
        if (sensors.isEmpty()) {
            // Show sensor selection cards for empty state
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = tabGutter)
                    // Match the non-empty LazyColumn: clear the overlay tab bar + nav inset.
                    .padding(
                        bottom = TabScreenDefaults.BottomPadding +
                            com.zkcarl.zhitang.ui.theme.LocalMainChromeBottomInset.current
                    )
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                TabScreenHeader(
                    title = stringResource(R.string.sensors_title),
                    bottomSpacing = 6.dp,
                )
                if (!restrictedLocked) {
                    SensorsCgmReadinessBanner(onOpenReadiness = onNavigateToReadiness)
                }
                Spacer(modifier = Modifier.height(panelPadding))
                if (canAddSensor) {
                    com.zkcarl.zhitang.ui.components.SensorsEmptyState(
                        onSensorSelected = openWizard,
                        allowedTypes = allowedSensorTypes,
                    )
                } else {
                    com.zkcarl.zhitang.ui.restricted.RestrictedSensorsLockedState(
                        onUnlock = { requestFullMode {} },
                    )
                }
                if (!restrictedLocked) {
                    GlucoseMeterSyncHost(
                        scrollable = false,
                        contentPadding = PaddingValues(top = panelPadding, bottom = panelPadding),
                        showIntro = false,
                    )
                }
            }
        } else {
            // LazyColumn with header that scrolls
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(AppSpace.cardGap),
                contentPadding = PaddingValues(
                    start = tabGutter,
                    end = tabGutter,
                    top = 4.dp,
                    bottom = (if (canAddSensor) {
                        TabScreenDefaults.BottomPaddingWithFab
                    } else {
                        TabScreenDefaults.BottomPadding
                    }) + com.zkcarl.zhitang.ui.theme.LocalMainChromeBottomInset.current,
                )
            ) {
                // Keep title + optional banners in one item so empty banners do not
                // invent spacedBy gaps between the title and the first sensor card.
                item(key = "sensors-header") {
                    TabScreenHeader(
                        title = stringResource(R.string.sensors_title),
                        bottomSpacing = 6.dp,
                    )
                    SensorExpirySoonBanners(sensors = sensors)
                    if (!restrictedLocked) {
                        SensorsCgmReadinessBanner(onOpenReadiness = onNavigateToReadiness)
                    }
                }
                items(sensors, key = { it.serial }) { sensor ->
                    FontScaleCap {
                        // The same card either way; restricted, it keeps only what describes
                        // the sensor (see SensorCard's restricted parameter).
                        SensorCard(
                            sensor,
                            viewModel,
                            sensorCount = sensors.size,
                            onNavigateToMqAccount = onNavigateToMqAccount,
                            restricted = restrictedLocked,
                            allowDisconnect = restricted.config.allowSensorChange,
                        )
                    }
                }
                if (!restrictedLocked) {
                    item(key = "glucose-meters") {
                        GlucoseMeterSyncHost(
                            scrollable = false,
                            contentPadding = PaddingValues(top = panelPadding, bottom = panelPadding),
                            showIntro = false,
                        )
                    }
                }
            }
        }
        
        // FAB overlay - only show when sensors exist
        if (sensors.isNotEmpty() && canAddSensor) {
            FloatingActionButton(
                onClick = onAddSensor,
                shape = RoundedCornerShape(ShapesV3.card),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    // The tab bar overlays this page, so the FAB sits above that inset.
                    .padding(
                        start = fabPadding,
                        end = fabPadding,
                        top = fabPadding,
                        bottom = fabPadding +
                            com.zkcarl.zhitang.ui.theme.LocalMainChromeBottomInset.current,
                    )
            ) {
                Icon(
                    imageVector = Symbols.Add,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/** G2: approaching official end — Sensors tab only, never the home glucose tile. */
@Composable
private fun SensorExpirySoonBanners(sensors: List<SensorInfo>) {
    val now = System.currentTimeMillis()
    val twoDaysMs = 2L * 24L * 60L * 60L * 1000L
    val soon = sensors.mapNotNull { sensor ->
        val end = sensor.lifetimeEndMs()
        if (end <= sensor.startMs || end <= now) return@mapNotNull null
        val left = end - now
        if (left in 1..twoDaysMs) {
            val days = ((left + 12L * 60L * 60L * 1000L) / (24L * 60L * 60L * 1000L)).toInt().coerceAtLeast(1)
            sensor to days
        } else null
    }
    soon.forEach { (sensor, days) ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(ShapesV3.card),
            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
            border = BorderStroke(
                0.5.dp,
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f),
            ),
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Symbols.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = stringResource(
                        R.string.sensor_expiry_soon_banner,
                        sensor.displayName.ifBlank { sensor.serial },
                        days,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
