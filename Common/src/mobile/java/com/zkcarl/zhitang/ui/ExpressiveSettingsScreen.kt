@file:OptIn(ExperimentalMaterial3Api::class)

package com.zkcarl.zhitang.ui

import com.zkcarl.zhitang.ui.theme.AppRadii
import com.zkcarl.zhitang.ui.components.settingsSearchAnchor
import com.zkcarl.zhitang.ui.components.RevealSettingsSearchAnchor
import androidx.compose.foundation.lazy.rememberLazyListState
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import com.zkcarl.zhitang.ui.components.TabScreenDefaults
import com.zkcarl.zhitang.ui.components.TabScreenHeader
import com.zkcarl.zhitang.ui.components.AppTopBar
import com.zkcarl.zhitang.ui.util.findActivity
import com.zkcarl.zhitang.ui.util.fullRestart
import com.zkcarl.zhitang.ui.util.hardRestart
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.zkcarl.zhitang.DataSmoothing
import com.zkcarl.zhitang.Natives
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.SensorBluetooth
import com.zkcarl.zhitang.SensorSourceResolver
import com.zkcarl.zhitang.alerts.SensorHandoverRuntime
import com.zkcarl.zhitang.ui.settings.LAB_PHONE_BROADCAST_ADVANCED
import com.zkcarl.zhitang.ui.settings.labFlag
import com.zkcarl.zhitang.data.calibration.CalibrationManager
import com.zkcarl.zhitang.data.ScheduledBackupSettings
import com.zkcarl.zhitang.data.ScheduledBackupWorker
import com.zkcarl.zhitang.drivers.ManagedSensorRuntime
import com.zkcarl.zhitang.drivers.nightscout.NightscoutFollowerRegistry
import com.zkcarl.zhitang.drivers.nightscout.NightscoutModePreference
import com.zkcarl.zhitang.ui.components.StyledSwitch
import com.zkcarl.zhitang.ui.theme.AppSpace
import com.zkcarl.zhitang.ui.theme.labelLargeExpressive
import com.zkcarl.zhitang.ui.theme.paperButtonShapes
import com.zkcarl.zhitang.ui.viewmodel.DashboardViewModel
//import com.zkcarl.zhitang.ui.components.ExportDataDialog
import com.zkcarl.zhitang.ui.components.*
import kotlin.math.roundToInt
import java.util.Locale
import com.zkcarl.zhitang.ui.symbols.Symbols

/**
 * The Settings tab. Rows in one group are joined into a single card stack
 * ([CardPosition] TOP / MIDDLE / BOTTOM, 2dp apart); groups are separated by a
 * [SectionLabel].
 *
 * Each row answers its own question in its subtitle: the current value where there is
 * one, otherwise what the screen behind it holds. Rows with a switch don't repeat
 * "on"/"off" there; the switch already says it.
 */
@Composable
fun ExpressiveSettingsScreen(
    navController: NavController,
    themeMode: ThemeMode,
    onThemeChanged: (ThemeMode) -> Unit,
    appStyle: com.zkcarl.zhitang.ui.theme.AppStyle = com.zkcarl.zhitang.ui.theme.AppStyle.V3,
    onAppStyleChanged: (com.zkcarl.zhitang.ui.theme.AppStyle) -> Unit = {},
    viewModel: DashboardViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sensorStatusRevision by com.zkcarl.zhitang.UiRefreshBus.revision.collectAsStateWithLifecycle()
    val showMqAccount = remember(context, sensorStatusRevision) {
        ShareFollowHubVisibility.showMqAccount(context)
    }
    val showLibreView = remember(context, sensorStatusRevision) {
        ShareFollowHubVisibility.showLibreView(context)
    }
    val showDexcomShare = remember(context, sensorStatusRevision) {
        ShareFollowHubVisibility.showDexcomShare(context)
    }
    val showClarity = remember(context, sensorStatusRevision) {
        ShareFollowHubVisibility.showClarity(context)
    }
    val showLibre3 = rememberLibre3SettingsAvailable(context)
    var phoneBroadcastAdvanced by remember { mutableStateOf(labFlag(context, LAB_PHONE_BROADCAST_ADVANCED)) }
    val showOttaiSettings = remember {
        SensorBluetooth.mygatts().any { callback ->
            (callback as? com.zkcarl.zhitang.drivers.ottai.OttaiDriver)?.isUiEnabled() == true
        }
    }

    // States
    val unit by viewModel.unit.collectAsStateWithLifecycle()
    val isMmol = com.zkcarl.zhitang.ui.util.GlucoseFormatter.isMmol(unit)
    val chartSmoothingMinutes by viewModel.chartSmoothingMinutes.collectAsStateWithLifecycle()
    val dataSmoothingTargets by viewModel.dataSmoothingTargets.collectAsStateWithLifecycle()
    val journalEnabled by viewModel.journalEnabled.collectAsStateWithLifecycle()
    val predictiveSimulationEnabled by viewModel.predictiveSimulationEnabled.collectAsStateWithLifecycle()
    val alertsMasterEnabled by viewModel.alertsMasterEnabled.collectAsStateWithLifecycle()
    val viewMode by viewModel.viewMode.collectAsStateWithLifecycle()
    val sensorName by viewModel.sensorName.collectAsStateWithLifecycle()
    val isRawCalibrationMode = viewMode == 1 || viewMode == 3
    val calibrationRevision by CalibrationManager.revision.collectAsStateWithLifecycle()
    val calibrationEnabled = remember(isRawCalibrationMode, sensorName, calibrationRevision) {
        CalibrationManager.isEnabledForMode(isRawCalibrationMode, sensorName)
    }
    val freezeDisplayedValues by CalibrationManager.freezeDisplayedValues.collectAsStateWithLifecycle()
    val sealGraceHours by CalibrationManager.displaySealGraceHours.collectAsStateWithLifecycle()
    val patchedLibreEnabled by viewModel.patchedLibreBroadcastEnabled.collectAsStateWithLifecycle()
    val glucodataBroadcastEnabled by viewModel.glucodataBroadcastEnabled.collectAsStateWithLifecycle()
    val broadcastComputedTrend by viewModel.broadcastComputedTrend.collectAsStateWithLifecycle()

    // Rows that carry a master switch read the same state their own screen reads. The
    // system-granted ones can change while this screen is in the background, so they are
    // re-read on resume rather than only at first composition.
    val floatingOverlayEnabled by viewModel.floatingRepository.isEnabled.collectAsStateWithLifecycle(initialValue = false)
    var floatingOverlayAllowed by remember {
        mutableStateOf(android.provider.Settings.canDrawOverlays(context))
    }
    var aodServiceEnabled by remember { mutableStateOf(isAodAccessibilityEnabled(context)) }
    val insulinPensEnabled by com.zkcarl.zhitang.InsulinPenManager.enabled.collectAsStateWithLifecycle()
    val licenseStatus by com.zkcarl.zhitang.license.LicenseManager.status.collectAsStateWithLifecycle()
    var nightscoutActive by remember { mutableStateOf(isNightscoutActive(context)) }
    var webServerActive by remember { mutableStateOf(PhoneAppsSettings.webServerEnabled()) }
    var healthConnectEnabled by remember { mutableStateOf(PhoneAppsSettings.healthConnectEnabled()) }
    var otherTrendConsumer by remember { mutableStateOf(PhoneAppsSettings.hasOtherTrendConsumer()) }

    // Auto-refresh data when screen becomes active (e.g. returning from Alerts screen)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshData()
                com.zkcarl.zhitang.license.LicenseManager.refresh(context)
                floatingOverlayAllowed = android.provider.Settings.canDrawOverlays(context)
                aodServiceEnabled = isAodAccessibilityEnabled(context)
                nightscoutActive = isNightscoutActive(context)
                webServerActive = PhoneAppsSettings.webServerEnabled()
                healthConnectEnabled = PhoneAppsSettings.healthConnectEnabled()
                otherTrendConsumer = PhoneAppsSettings.hasOtherTrendConsumer()
                phoneBroadcastAdvanced = labFlag(context, LAB_PHONE_BROADCAST_ADVANCED)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Dialog states (infrequent backup / danger dialogs live on DataManagementSettingsScreen)
    var showUnitDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAppStyleDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showSealGraceDialog by remember { mutableStateOf(false) }

    // Search. The query survives a trip into a result's screen, so Back lands on the
    // same results and the next one is a tap away.
    var searchQuery by rememberSaveable { mutableStateOf("") }
    val searching = searchQuery.isNotBlank()
    val focusManager = LocalFocusManager.current
    val searchLocales = LocalConfiguration.current.locales
    val showAppTrend = PhoneAppsSettings.showsAppTrend(
        patchedLibreEnabled, glucodataBroadcastEnabled, broadcastComputedTrend, otherTrendConsumer
    )
    // Read once per visit: the mode only changes on the Nightscout screen, and coming back
    // from there composes this screen afresh.
    val nightscoutUploadMode = remember(context) {
        NightscoutModePreference.load(
            context = context,
            legacyUploaderActive = Natives.getuseuploader(),
            legacyFollowerEnabled = NightscoutFollowerRegistry.loadConfig(context).enabled,
        ) == NightscoutModePreference.Mode.UPLOAD
    }
    val journalQuickAddButton by viewModel.journalDashboardQuickAddButton.collectAsStateWithLifecycle()
    // Like the Nightscout mode, these only change on their own screen: once per visit is enough.
    val notificationChartEnabled by viewModel.notificationChartEnabled.collectAsStateWithLifecycle()
    val notificationRows = remember(context) { SettingsSearchIndex.notificationRows(context) }
    val hiddenRows = remember(context) { SettingsSearchIndex.hiddenRows(context) }
    val doseHints by viewModel.stateDoseHintEnabled.collectAsStateWithLifecycle()
    val searchCandidates = remember(
        context, searchLocales,         showLibreView, showDexcomShare, showClarity, showLibre3, showMqAccount, showOttaiSettings,
        showAppTrend, nightscoutUploadMode, journalEnabled, journalQuickAddButton,
        phoneBroadcastAdvanced, notificationChartEnabled, doseHints
    ) {
        SettingsSearchIndex.resolve(context) { condition ->
            when (condition) {
                SettingsSearchCondition.LIBRE3 -> showLibre3
                SettingsSearchCondition.LIBREVIEW -> showLibreView
                SettingsSearchCondition.DEXCOM_SHARE -> showDexcomShare
                SettingsSearchCondition.CLARITY -> showClarity
                SettingsSearchCondition.CLARITY_JOURNAL -> showClarity && journalEnabled
                SettingsSearchCondition.PHONE_BROADCAST_ADVANCED -> phoneBroadcastAdvanced
                SettingsSearchCondition.MQ_ACCOUNT -> showMqAccount
                SettingsSearchCondition.OTTAI -> showOttaiSettings
                SettingsSearchCondition.HEALTH_CONNECT -> PhoneAppsSettings.healthConnectSupported
                SettingsSearchCondition.HEALTH_CONNECT_HEART_RATE -> PhoneAppsSettings.healthConnectSupported
                SettingsSearchCondition.APP_TREND -> showAppTrend
                SettingsSearchCondition.NIGHTSCOUT_UPLOAD -> nightscoutUploadMode
                SettingsSearchCondition.NIGHTSCOUT_FOLLOW -> !nightscoutUploadMode
                SettingsSearchCondition.JOURNAL -> journalEnabled
                SettingsSearchCondition.NIGHTSCOUT_UPLOAD_JOURNAL -> journalEnabled && nightscoutUploadMode
                SettingsSearchCondition.NIGHTSCOUT_LONG_INSULIN -> journalEnabled && if (nightscoutUploadMode) {
                    hiddenRows.nightscoutUploadSendsTreatments
                } else {
                    hiddenRows.nightscoutFollowSendsTreatments
                }
                SettingsSearchCondition.JOURNAL_QUICK_ADD -> journalEnabled && journalQuickAddButton
                SettingsSearchCondition.NOTIFICATION_CHART -> notificationChartEnabled || notificationRows.collapsedChart
                SettingsSearchCondition.NOTIFICATION_IOB_COB -> notificationRows.iobOrCob
                SettingsSearchCondition.NOTIFICATION_RISK -> notificationRows.iobOrCob && notificationRows.riskColored
                SettingsSearchCondition.NOTIFICATION_FONT_WEIGHT -> android.os.Build.VERSION.SDK_INT >= 31
                SettingsSearchCondition.RESTRICTED_BIOMETRICS -> hiddenRows.restrictedBiometrics
                SettingsSearchCondition.DOSE_HINTS -> doseHints
                SettingsSearchCondition.WATCH_FORWARDING_INTERVAL -> hiddenRows.watchForwardingInterval
                SettingsSearchCondition.MIRROR_CONNECTIONS -> hiddenRows.mirrorConnections
                SettingsSearchCondition.CLONE_CUSTOM_SERVER -> hiddenRows.customCloneServer
                SettingsSearchCondition.CLONE_CUSTOM_RENDEZVOUS -> hiddenRows.customRendezvous
                SettingsSearchCondition.APP_UPDATES_SUPPORTED -> hiddenRows.appUpdatesSupported
            }
        }
    }
    val searchResults = remember(searchQuery, searchCandidates) {
        SettingsSearchMatcher.matches(searchQuery, searchCandidates)
    }
    BackHandler(enabled = searching) {
        searchQuery = ""
        focusManager.clearFocus()
    }

    val currentLocale = AppCompatDelegate.getApplicationLocales().get(0) ?: Locale.getDefault()
    val currentLangName = currentLocale.displayLanguage.replaceFirstChar { it.uppercase() }

    val themeLabel = when(themeMode) {
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
    }
    val appStyleLabel = stringResource(
        when (appStyle) {
            com.zkcarl.zhitang.ui.theme.AppStyle.MD -> R.string.app_style_md
            com.zkcarl.zhitang.ui.theme.AppStyle.APPLE -> R.string.app_style_apple
            com.zkcarl.zhitang.ui.theme.AppStyle.LIQUID -> R.string.app_style_liquid
            else -> R.string.app_style_v3
        }
    )
    val graphSmoothingLabel = if (chartSmoothingMinutes <= 0) {
        stringResource(R.string.settings_smoothing_off_desc)
    } else {
        val collapseIntervalMinutes = DataSmoothing.collapseIntervalMinutes(chartSmoothingMinutes)
        buildList {
            add(stringResource(R.string.minutes_short_format, chartSmoothingMinutes))
            val smoothedScope = dataSmoothingScopeLabel(dataSmoothingTargets)
            val fewerScope = dataSmoothingFewerScopeLabel(dataSmoothingTargets)
            smoothedScope?.let { add(stringResource(it)) }
            when (fewerScope) {
                null -> Unit
                // Fewer readings wherever it is smoothed: the interval says it all.
                smoothedScope -> add(stringResource(R.string.data_smoothing_collapse_summary_format, collapseIntervalMinutes))
                else -> add(stringResource(R.string.data_smoothing_fewer_summary_format, stringResource(fewerScope)))
            }
        }.joinToString(" · ")
    }
    val updateState by com.zkcarl.zhitang.update.AppUpdateController.state.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) {
        com.zkcarl.zhitang.update.AppUpdateController.initialize(context)
    }
    val showUpdateBanner = updateState.supported && updateState.available != null

    // Restricted mode: the tab opens to the switch to full mode and a few safe settings.
    val restrictedState by com.zkcarl.zhitang.RestrictedMode.state.collectAsStateWithLifecycle()
    // Back to restricted with a full-mode dialog still open (the app came back after the
    // grace): close it. Theme and language stay, as they are open while restricted too.
    LaunchedEffect(restrictedState.locked) {
        if (!restrictedState.locked) return@LaunchedEffect
        showUnitDialog = false
        showSealGraceDialog = false
    }

    fun openSearchResult(result: ResolvedSettingsSearchEntry) {
        focusManager.clearFocus()
        when (val target = result.entry.target) {
            is SettingsSearchTarget.Route -> {
                SettingsSearchReveal.request(result.anchor)
                navController.navigate(target.route)
            }
            is SettingsSearchTarget.Action -> when (target.action) {
                SettingsSearchAction.THEME -> showThemeDialog = true
                SettingsSearchAction.LANGUAGE -> showLanguageDialog = true
                SettingsSearchAction.UNIT -> showUnitDialog = true
                SettingsSearchAction.APP_STYLE -> showAppStyleDialog = true
                SettingsSearchAction.KEEP_DISPLAYED_VALUES -> showSealGraceDialog = true
                SettingsSearchAction.BACKUPS,
                SettingsSearchAction.EXPORT,
                SettingsSearchAction.IMPORT,
                SettingsSearchAction.RESTART,
                SettingsSearchAction.CLEAR_HISTORY,
                SettingsSearchAction.FACTORY_RESET -> {
                    SettingsSearchReveal.request(result.anchor)
                    navController.navigate(SettingsRoutes.DATA_MANAGEMENT)
                }
            }
        }
    }

    val freezeSubtitle = if (freezeDisplayedValues) {
        stringResource(
            R.string.freeze_displayed_values_after,
            pluralStringResource(R.plurals.duration_hours, sealGraceHours, sealGraceHours)
        )
    } else {
        stringResource(R.string.freeze_displayed_values_off)
    }
    val alertsSubtitle = stringResource(
        if (alertsMasterEnabled) R.string.settings_alerts_desc else R.string.settings_alerts_off_desc
    )
    val calibrationSubtitle = stringResource(
        R.string.settings_calibration_desc,
        stringResource(if (isRawCalibrationMode) R.string.raw else R.string.auto)
    )
    val journalSubtitle = stringResource(R.string.settings_journal_desc)
    val dashboardChartsSubtitle = stringResource(R.string.settings_dashboard_charts_desc)
    val predictionSubtitle = stringResource(R.string.settings_prediction_desc)
    val notificationSubtitle = stringResource(R.string.notification_settings_subtitle)
    val floatingSubtitle = stringResource(
        if (floatingOverlayAllowed) R.string.settings_floating_desc
        else R.string.settings_floating_permission_desc
    )
    val lockScreenSubtitle = stringResource(
        if (aodServiceEnabled) R.string.settings_lock_screen_desc
        else R.string.settings_lock_screen_off_desc
    )
    val phoneAppsLabel = buildList {
        if (patchedLibreEnabled) add(stringResource(R.string.settings_app_name_patched_libre))
        if (glucodataBroadcastEnabled) add(stringResource(R.string.settings_app_name_glucodata))
    }.joinToString(" · ").ifEmpty { stringResource(R.string.settings_phone_apps_none) }
    val healthConnectLabel = stringResource(
        if (healthConnectEnabled) R.string.settings_health_connect_on
        else R.string.settings_health_connect_desc
    )
    val nightscoutLabel = stringResource(R.string.nightscout_desc)
    val libreViewLabel = stringResource(R.string.libreview_desc)
    val dexcomShareLabel = stringResource(R.string.dexcom_share_desc)
    val clarityLabel = stringResource(R.string.clarity_desc)
    val libre3Label = stringResource(R.string.libre3_managed_settings_desc)
    val mqAccountLabel = stringResource(R.string.settings_mq_account_desc)
    val mirrorLabel = stringResource(R.string.settings_mirror_desc)
    val webServerLabel = stringResource(R.string.settings_webserver_desc)
    val outboundApiLabel = stringResource(R.string.outbound_api_desc)
    val mqFollowerLabel = stringResource(R.string.mq_follower_settings_subtitle)
    val apiSourceLabel = stringResource(R.string.api_source_desc)
    val watchSubtitle = stringResource(R.string.settings_watch_desc)
    val xiaomiBandSubtitle = stringResource(R.string.xiaomi_band_page_desc)
    val insulinPensSubtitle = stringResource(R.string.insulin_pens_desc)
    val metersSubtitle = stringResource(R.string.glucose_meters_desc)
    val ottaiSubtitle = stringResource(R.string.settings_ottai_desc)
    val sensorConnectionSubtitle = stringResource(R.string.settings_sensor_connection_desc)
    val readinessSubtitle = stringResource(R.string.cgm_readiness_settings_desc)
    val dataManagementSubtitle = stringResource(R.string.settings_data_management_desc)
    val alertsErrorTint = MaterialTheme.colorScheme.error
    val unitSubtitle = stringResource(
        if (isMmol) R.string.settings_unit_mmol_option else R.string.settings_unit_mgdl_option
    )
    val homeBindings = mapOf(
        "unit" to SettingsHomeBinding.Nav(subtitle = unitSubtitle, onClick = { showUnitDialog = true }),
        "theme" to SettingsHomeBinding.Nav(
            subtitle = themeLabel,
            iconOverride = if (themeMode == ThemeMode.LIGHT) Symbols.LightMode else Symbols.DarkMode,
            onClick = { showThemeDialog = true }
        ),
        "app_style" to SettingsHomeBinding.Nav(
            subtitle = appStyleLabel,
            onClick = { showAppStyleDialog = true }
        ),
        "language" to SettingsHomeBinding.Nav(subtitle = currentLangName, onClick = { showLanguageDialog = true }),
        "alerts" to SettingsHomeBinding.NavSwitch(
            subtitle = alertsSubtitle,
            checked = alertsMasterEnabled,
            onCheckedChange = { viewModel.setAlertsMasterEnabled(it) },
            iconTintOverride = alertsErrorTint,
            onClick = { navController.navigate(SettingsRoutes.ALERTS) },
        ),
        "calibration" to SettingsHomeBinding.NavSwitch(
            subtitle = calibrationSubtitle,
            checked = calibrationEnabled,
            onCheckedChange = {
                CalibrationManager.setEnabledForMode(isRawCalibrationMode, it, sensorName)
            },
            onClick = { navController.navigate(SettingsRoutes.CALIBRATIONS) },
        ),
        "freeze" to SettingsHomeBinding.NavSwitch(
            subtitle = freezeSubtitle,
            checked = freezeDisplayedValues,
            onCheckedChange = { CalibrationManager.setFreezeDisplayedValues(it) },
            onClick = { showSealGraceDialog = true },
        ),
        "journal" to SettingsHomeBinding.NavSwitch(
            subtitle = journalSubtitle,
            checked = journalEnabled,
            onCheckedChange = { viewModel.setJournalEnabled(it) },
            onClick = { navController.navigate(SettingsRoutes.JOURNAL) },
        ),
        "smoothing" to SettingsHomeBinding.NavSwitch(
            subtitle = graphSmoothingLabel,
            checked = chartSmoothingMinutes > 0,
            onCheckedChange = { viewModel.setDataSmoothingEnabled(it) },
            onClick = { navController.navigate(SettingsRoutes.DATA_SMOOTHING) },
        ),
        "dashboard_charts" to SettingsHomeBinding.Nav(subtitle = dashboardChartsSubtitle, onClick = { navController.navigate(SettingsRoutes.DISPLAY_COLORS) }),
        "prediction" to SettingsHomeBinding.NavSwitch(
            subtitle = predictionSubtitle,
            checked = predictiveSimulationEnabled,
            onCheckedChange = { viewModel.setPredictiveSimulationEnabled(it) },
            onClick = { navController.navigate(SettingsRoutes.PREDICTIVE_SIMULATION) },
        ),
        "notification" to SettingsHomeBinding.Nav(subtitle = notificationSubtitle, onClick = { navController.navigate(SettingsRoutes.NOTIFICATION_DISPLAY) }),
        "floating" to SettingsHomeBinding.NavSwitch(
            subtitle = floatingSubtitle,
            checked = floatingOverlayEnabled,
            onCheckedChange = { enabled ->
                if (enabled && !floatingOverlayAllowed) {
                    val granted = com.zkcarl.zhitang.shizuku.ShizukuReadinessFixer.ensureOverlayPermission(context)
                    floatingOverlayAllowed = android.provider.Settings.canDrawOverlays(context)
                    if (granted || floatingOverlayAllowed) {
                        viewModel.toggleFloatingGlucose(true)
                    } else {
                        context.startActivity(
                            Intent(
                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:${context.packageName}")
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                } else {
                    viewModel.toggleFloatingGlucose(enabled)
                }
            },
            onClick = { navController.navigate(SettingsRoutes.FLOATING_DISPLAY) },
        ),
        "lock_screen" to SettingsHomeBinding.NavSwitch(
            subtitle = lockScreenSubtitle,
            checked = aodServiceEnabled,
            onCheckedChange = {
                context.startActivity(
                    Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            },
            onClick = { navController.navigate(SettingsRoutes.AOD_DISPLAY) },
        ),
        "phone_apps" to SettingsHomeBinding.Nav(subtitle = phoneAppsLabel, onClick = { navController.navigate(ShareFollowRoutes.PHONE_APPS) }),
        "health_connect" to SettingsHomeBinding.Nav(subtitle = healthConnectLabel, onClick = { navController.navigate(ShareFollowRoutes.HEALTH_CONNECT) }),
        "nightscout" to SettingsHomeBinding.NavSwitch(
            subtitle = nightscoutLabel,
            checked = nightscoutActive,
            onCheckedChange = {
                setNightscoutActive(context, it)
                nightscoutActive = it
            },
            onClick = { navController.navigate(ShareFollowRoutes.NIGHTSCOUT) },
        ),
        "libreview" to SettingsHomeBinding.Nav(subtitle = libreViewLabel, onClick = { navController.navigate(ShareFollowRoutes.LIBREVIEW) }),
        "dexcom_share" to SettingsHomeBinding.Nav(subtitle = dexcomShareLabel, onClick = { navController.navigate(ShareFollowRoutes.DEXCOM_SHARE) }),
        "clarity" to SettingsHomeBinding.Nav(subtitle = clarityLabel, onClick = { navController.navigate(ShareFollowRoutes.CLARITY) }),
        "libre3" to SettingsHomeBinding.Nav(subtitle = libre3Label, onClick = { navController.navigate(ShareFollowRoutes.LIBRE3) }),
        "mq_account" to SettingsHomeBinding.Nav(subtitle = mqAccountLabel, onClick = { navController.navigate(ShareFollowRoutes.MQ_ACCOUNT) }),
        "mirror" to SettingsHomeBinding.Nav(subtitle = mirrorLabel, onClick = { navController.navigate(ShareFollowRoutes.MIRROR) }),
        "webserver" to SettingsHomeBinding.NavSwitch(
            subtitle = webServerLabel,
            checked = webServerActive,
            onCheckedChange = {
                PhoneAppsSettings.setWebServerEnabled(it)
                webServerActive = it
            },
            onClick = { navController.navigate(ShareFollowRoutes.WEB_SERVER) },
        ),
        "outbound_api" to SettingsHomeBinding.Nav(subtitle = outboundApiLabel, onClick = { navController.navigate(ShareFollowRoutes.OUTBOUND_API) }),
        "mq_follower" to SettingsHomeBinding.Nav(subtitle = mqFollowerLabel, onClick = { navController.navigate(ShareFollowRoutes.MQ_FOLLOWER) }),
        "api_source" to SettingsHomeBinding.Nav(subtitle = apiSourceLabel, onClick = { navController.navigate(ShareFollowRoutes.API_SOURCE) }),
        "watch" to SettingsHomeBinding.Nav(subtitle = watchSubtitle, onClick = { navController.navigate(SettingsRoutes.WATCH) }),
        "xiaomi_band" to SettingsHomeBinding.Nav(subtitle = xiaomiBandSubtitle, onClick = { navController.navigate(SettingsRoutes.XIAOMI_BAND) }),
        "insulin_pens" to SettingsHomeBinding.NavSwitch(
            subtitle = insulinPensSubtitle,
            checked = insulinPensEnabled,
            onCheckedChange = { com.zkcarl.zhitang.InsulinPenManager.setEnabled(it) },
            onClick = { navController.navigate(SettingsRoutes.INSULIN_PENS) },
        ),
        "meters" to SettingsHomeBinding.Nav(subtitle = metersSubtitle, onClick = { navController.navigate(SettingsRoutes.GLUCOSE_METERS) }),
        "ottai" to SettingsHomeBinding.Nav(subtitle = ottaiSubtitle, onClick = { navController.navigate(SettingsRoutes.OTTAI) }),
        "sensor_connection" to SettingsHomeBinding.Nav(subtitle = sensorConnectionSubtitle, onClick = { navController.navigate(SettingsRoutes.SENSOR_CONNECTION) }),
        "readiness" to SettingsHomeBinding.Nav(subtitle = readinessSubtitle, onClick = { navController.navigate(SettingsRoutes.CGM_READINESS) }),
        "data_management" to SettingsHomeBinding.Nav(subtitle = dataManagementSubtitle, onClick = { navController.navigate(SettingsRoutes.DATA_MANAGEMENT) }),
    ).filterKeys { id ->
        when (id) {
            "health_connect" -> PhoneAppsSettings.healthConnectSupported
            "libreview" -> showLibreView
            "dexcom_share" -> showDexcomShare
            "clarity" -> showClarity
            "libre3" -> showLibre3
            "mq_account" -> showMqAccount
            else -> true
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(), // Add status bar padding
        contentPadding = TabScreenDefaults.contentPadding()
    ) {
        item(key = "title") {
            TabScreenHeader(title = stringResource(R.string.settings))
        }

        if (restrictedState.locked) {
            item(key = "restricted_full_mode") {
                com.zkcarl.zhitang.ui.restricted.RestrictedFullModeCard()
            }
            item(key = "restricted_allowed_label") {
                PaperSectionLabel(stringResource(R.string.restricted_section_available))
            }
            item(key = "restricted_allowed_group") {
                com.zkcarl.zhitang.ui.restricted.RestrictedAllowedSettings(
                    config = restrictedState.config,
                    themeIcon = if (themeMode == ThemeMode.LIGHT) Symbols.LightMode else Symbols.DarkMode,
                    themeLabel = themeLabel,
                    appStyleLabel = appStyleLabel,
                    languageLabel = currentLangName,
                    alertsEnabled = alertsMasterEnabled,
                    floatingAllowed = floatingOverlayAllowed,
                    lockScreenEnabled = aodServiceEnabled,
                    onTheme = { showThemeDialog = true },
                    onAppStyle = { showAppStyleDialog = true },
                    onLanguage = { showLanguageDialog = true },
                    onOpen = { route -> navController.navigate(route) },
                )
            }
            return@LazyColumn
        }

        item(key = "search") {
            SettingsSearchField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                modifier = Modifier.padding(bottom = AppSpace.tile)
            )
        }

        // While there is a query the results replace the groups below.
        if (searching) {
            item(key = "search_results") {
                SettingsSearchResults(
                    query = searchQuery,
                    results = searchResults,
                    onOpen = { openSearchResult(it) }
                )
            }
            return@LazyColumn
        }

        // Attention strip: only when something needs action.
        if (!licenseStatus.entitled) {
            item(key = "license_attention") {
                SettingsItem(
                    title = stringResource(R.string.license_title),
                    subtitle = stringResource(R.string.license_status_locked) + "\n" +
                        stringResource(R.string.license_settings_desc),
                    icon = Symbols.KeyFilled,
                    iconTint = MaterialTheme.colorScheme.error,
                    position = CardPosition.SINGLE,
                    onClick = { navController.navigate(SettingsRoutes.LICENSE) },
                )
            }
        }
        if (showUpdateBanner) {
            item(key = "updates_attention") {
                AppUpdatesSettingsItem(
                    iconTint = MaterialTheme.colorScheme.primary,
                    position = CardPosition.SINGLE,
                    onOpen = { navController.navigate(SettingsRoutes.APP_UPDATES) }
                )
            }
        }

        SettingsHomeCatalog.homeSections.forEach { section ->
            settingsHomeSection(section, homeBindings, showOttai = showOttaiSettings)
        }

        item(key = "about") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    stringResource(
                        R.string.about_branding,
                        com.zkcarl.zhitang.BuildConfig.BASE_VERSION_NAME
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    stringResource(R.string.about_text),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    com.zkcarl.zhitang.BuildConfig.APPLICATION_ID,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // Dialogs
    if (showSealGraceDialog) {
        SealGraceDialog(
            currentHours = sealGraceHours,
            onSave = { hours ->
                CalibrationManager.setDisplaySealGraceHours(hours)
                showSealGraceDialog = false
            },
            onDismiss = { showSealGraceDialog = false }
        )
    }
    if (showUnitDialog) UnitPickerDialog(isMmol, { 
        viewModel.setUnit(it)
        showUnitDialog = false
        context.findActivity()?.hardRestart() 
    }, { showUnitDialog = false })
    if (showThemeDialog) ThemePickerDialog(themeMode, { onThemeChanged(it); showThemeDialog = false }, { showThemeDialog = false })
    if (showAppStyleDialog) AppStylePickerDialog(
        current = appStyle,
        onSelect = { onAppStyleChanged(it); showAppStyleDialog = false },
        onDismiss = { showAppStyleDialog = false },
    )
    if (showLanguageDialog) LanguagePickerDialog { showLanguageDialog = false }
}


@Composable
internal fun PaperSectionLabel(
    text: String,
    isError: Boolean = false,
    topPadding: Dp = AppSpace.section,
) {
    SectionLabel(
        text = text,
        isError = isError,
        topPadding = topPadding,
        divided = false,
    )
}


// Components moved to com.zkcarl.zhitang.ui.components.SettingsComponents.kt

// ============================================================================
// DIALOGS - M3 Expressive Style with proper layout
// ============================================================================

/**
 * How long a displayed value stays revisable — see
 * `com.zkcarl.zhitang.data.ReadingDisplay.isSealedAt`. The choices are not evenly
 * spaced in hours, so the slider moves over their index: one stop per choice.
 * Nothing is applied until Save.
 */
@Composable
private fun SealGraceDialog(currentHours: Int, onSave: (Int) -> Unit, onDismiss: () -> Unit) {
    val choices = com.zkcarl.zhitang.data.calibration.CalibrationManager.DISPLAY_SEAL_GRACE_HOURS_CHOICES
    var index by remember { mutableFloatStateOf(choices.indexOf(currentHours).coerceAtLeast(0).toFloat()) }
    val selectedHours = choices[index.roundToInt().coerceIn(0, choices.lastIndex)]
    val selectedDuration = pluralStringResource(R.plurals.duration_hours, selectedHours, selectedHours)
    com.zkcarl.zhitang.ui.components.AppBasicAlertDialog(onDismissRequest = onDismiss) {
        com.zkcarl.zhitang.ui.components.AppDialogSurface {
            Column(modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)) {
                Text(
                    text = stringResource(R.string.freeze_displayed_values),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
                Text(
                    text = stringResource(R.string.freeze_displayed_values_grace_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Spacer(Modifier.height(16.dp))
                Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                    Surface(
                        shape = RoundedCornerShape(AppRadii.control),
                        color = settingsListCellColor(),
                    ) {
                        Text(
                            text = stringResource(R.string.freeze_displayed_values_after, selectedDuration),
                            style = MaterialTheme.typography.labelLargeEmphasized,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Slider(
                        value = index,
                        onValueChange = { index = it },
                        valueRange = 0f..choices.lastIndex.toFloat(),
                        steps = (choices.size - 2).coerceAtLeast(0),
                        modifier = Modifier.semantics { stateDescription = selectedDuration }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = pluralStringResource(R.plurals.duration_hours, choices.first(), choices.first()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = pluralStringResource(R.plurals.duration_hours, choices.last(), choices.last()),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                ) {
                    TextButton(onClick = onDismiss, shapes = paperButtonShapes(), contentPadding = ButtonDefaults.TextButtonContentPadding) {
                        Text(stringResource(R.string.cancel))
                    }
                    TextButton(onClick = { onSave(selectedHours) }, shapes = paperButtonShapes(), contentPadding = ButtonDefaults.TextButtonContentPadding) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    }
}

@Composable
private fun UnitPickerDialog(isMmol: Boolean, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    SingleChoiceDialog(
        title = stringResource(R.string.select_unit),
        options = listOf(
            stringResource(R.string.settings_unit_mgdl_option) to 2,
            stringResource(R.string.settings_unit_mmol_option) to 1,
        ),
        selected = if (isMmol) 1 else 2,
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

@Composable
private fun AppStylePickerDialog(
    current: com.zkcarl.zhitang.ui.theme.AppStyle,
    onSelect: (com.zkcarl.zhitang.ui.theme.AppStyle) -> Unit,
    onDismiss: () -> Unit,
) {
    SingleChoiceDialog(
        title = stringResource(R.string.choose_app_style),
        options = listOf(
            stringResource(R.string.app_style_v3) to com.zkcarl.zhitang.ui.theme.AppStyle.V3,
            stringResource(R.string.app_style_liquid) to com.zkcarl.zhitang.ui.theme.AppStyle.LIQUID,
            stringResource(R.string.app_style_md) to com.zkcarl.zhitang.ui.theme.AppStyle.MD,
            stringResource(R.string.app_style_apple) to com.zkcarl.zhitang.ui.theme.AppStyle.APPLE,
        ),
        selected = when (current) {
            com.zkcarl.zhitang.ui.theme.AppStyle.MD -> com.zkcarl.zhitang.ui.theme.AppStyle.MD
            com.zkcarl.zhitang.ui.theme.AppStyle.APPLE -> com.zkcarl.zhitang.ui.theme.AppStyle.APPLE
            com.zkcarl.zhitang.ui.theme.AppStyle.LIQUID -> com.zkcarl.zhitang.ui.theme.AppStyle.LIQUID
            else -> com.zkcarl.zhitang.ui.theme.AppStyle.V3
        },
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

@Composable
private fun ThemePickerDialog(current: ThemeMode, onSelect: (ThemeMode) -> Unit, onDismiss: () -> Unit) {
    SingleChoiceDialog(
        title = stringResource(R.string.choose_theme),
        options = ThemeMode.entries.map { mode ->
            val label = when (mode) {
                ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                ThemeMode.DARK -> stringResource(R.string.theme_dark)
            }
            label to mode
        },
        selected = current,
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun SensorHandoverActionPickerDialog(
    currentAction: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    SingleChoiceDialog(
        title = stringResource(R.string.sensor_handover_old_action_title),
        description = stringResource(R.string.sensor_handover_old_action_desc),
        options = listOf(
            stringResource(R.string.sensor_handover_action_deactivate) to SensorHandoverRuntime.OLD_ACTION_DEACTIVATE,
            stringResource(R.string.sensor_handover_action_remove) to SensorHandoverRuntime.OLD_ACTION_REMOVE,
        ),
        selected = currentAction,
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun PreviewWindowPickerDialog(
    currentMode: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    SingleChoiceDialog(
        title = stringResource(R.string.preview_window_title),
        description = stringResource(R.string.preview_window_desc),
        options = listOf(
            stringResource(R.string.preview_window_expanded_only) to 0,
            stringResource(R.string.preview_window_always) to 1,
            stringResource(R.string.preview_window_never) to 2,
        ),
        selected = currentMode,
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}

@Composable
private fun LanguagePickerDialog(onDismiss: () -> Unit) {
    val languages = listOf(
        "System" to null as String?,
        "English" to "en",
        "Chinese" to "zh",
    )
    val currentLocales = AppCompatDelegate.getApplicationLocales()
    val selected = when {
        currentLocales.isEmpty -> null
        else -> languages.mapNotNull { it.second }.firstOrNull { tag ->
            currentLocales.toLanguageTags().contains(tag)
        }
    }
    SingleChoiceDialog(
        title = stringResource(R.string.select_language),
        options = languages,
        selected = selected,
        onSelect = { tag ->
            val locale = if (tag != null) {
                LocaleListCompat.forLanguageTags(tag)
            } else {
                LocaleListCompat.getEmptyLocaleList()
            }
            AppCompatDelegate.setApplicationLocales(locale)
            onDismiss()
        },
        onDismiss = onDismiss,
        mark = SingleChoiceMark.CHECK,
        scrollable = true,
        selectedEquals = { option, current -> option == current },
    )
}

@Composable
internal fun ConfirmActionDialog(
    title: String,
    message: String,
    icon: ImageVector,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false,
    confirmLabel: String? = null
) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(icon, null, tint = if (isDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) },
        title = { Text(title) },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = if (isDestructive) ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error) else ButtonDefaults.textButtonColors(),
                shapes = paperButtonShapes(),
                contentPadding = ButtonDefaults.TextButtonContentPadding
            ) { Text(confirmLabel ?: if (isDestructive) stringResource(R.string.delete) else stringResource(R.string.ok)) }
        },
        dismissButton = { TextButton(onClick = onDismiss, shapes = paperButtonShapes(), contentPadding = ButtonDefaults.TextButtonContentPadding) { Text(stringResource(R.string.cancel)) } }
    )
}

/**
 * True when a currently active sensor is genuinely a Libre 2 / Libre 3.
 *
 * Deliberately does NOT reuse the native Libre check used for NFC readiness:
 * native `isLibre2()`/`isLibre3()` are defined by *exclusion* (anything that is
 * not AccuChek/Sibionics/Dexcom is reported as Libre), so Kotlin-driver sensors
 * such as Ottai — which have no native family flag but are mirrored into the
 * native glucose stream — come back as "Libre". Here we require a positive
 * LIBRE2/LIBRE3 kind and additionally drop any sensor claimed by a managed
 * Kotlin BLE driver.
 */
internal fun hasActiveLibreSensorForLibreView(): Boolean = runCatching {
    Natives.activeSensors()?.filterNotNull().orEmpty().any { sensorId ->
        // Owned by a Kotlin BLE driver (Ottai, MQ, iCan, AiDex, Anytime, Sibionics) -> not Libre.
        val managed = runCatching { ManagedSensorRuntime.resolveDriver(sensorId) }.getOrNull()
        if (managed != null) return@any false
        val kind = runCatching {
            SensorSourceResolver.resolveSensorKind(sensorId, SensorSourceResolver.SENSOR_KIND_UNKNOWN)
        }.getOrDefault(SensorSourceResolver.SENSOR_KIND_UNKNOWN)
        kind == SensorSourceResolver.SENSOR_KIND_LIBRE2 || kind == SensorSourceResolver.SENSOR_KIND_LIBRE3
    }
}.getOrDefault(false)

/** True when a currently active sensor is a Dexcom. */
internal fun hasActiveDexcomSensor(): Boolean = runCatching {
    Natives.activeSensors()?.filterNotNull().orEmpty().any { sensorId ->
        SensorSourceResolver.resolveSensorKind(sensorId, SensorSourceResolver.SENSOR_KIND_UNKNOWN) ==
            SensorSourceResolver.SENSOR_KIND_DEXCOM
    }
}.getOrDefault(false)

/** What Import offers in the file picker: Zhitang exports and history CSV/TSV files. */
internal val importMimeTypes = arrayOf(
    "application/json",
    "application/gzip",
    "application/zstd",
    "text/*",
    "text/csv",
    "text/tab-separated-values",
    "*/*"
)

