// 知糖 — iCanHealth (Sinocare iCan i3/i6/i7) Setup Wizard
// iCan setup keeps QR/manual onboarding, and can also add a nearby advertiser:
// - scan the onboarding SN / active code
// - or pick a nearby iCan from BLE scan and bind by address
// Account ID stays hidden from the normal flow; bundled keys are selected automatically.

package com.zkcarl.zhitang.ui.setup

import com.zkcarl.zhitang.ui.theme.paperButtonShapes

import com.zkcarl.zhitang.ui.components.SensorWizardHero
import com.zkcarl.zhitang.ui.components.rememberSensorHeroCompact
import androidx.compose.material3.ButtonDefaults
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import com.zkcarl.zhitang.ui.components.AppAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.zkcarl.zhitang.ui.components.AppScaffold
import com.zkcarl.zhitang.ui.components.AppTopBar
import com.zkcarl.zhitang.ui.components.scrollsUnderTopBar
import com.zkcarl.zhitang.Log
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.ui.components.SensorType
import com.zkcarl.zhitang.drivers.icanhealth.ICanHealthConstants
import com.zkcarl.zhitang.drivers.icanhealth.ICanHealthRegistry
import com.zkcarl.zhitang.ui.symbols.Symbols
import com.zkcarl.zhitang.ui.util.BleDeviceScanner
import com.zkcarl.zhitang.ui.util.rememberBleScanner

private const val ICAN_HEALTH_ONBOARDING_EXAMPLE = "726022F50005"

private enum class ICanHealthSetupStep {
    ONBOARDING,
    NEARBY,
    CONNECTING,
    SUCCESS,
}

private data class ICanNearbyCandidate(
    val address: String,
    val displayName: String,
    val likelyICan: Boolean,
)

internal class ICanHealthSetupBrandHooks(
    private val context: android.content.Context,
    private val onboardingCode: String?,
    private val address: String?,
    private val displayName: String?,
    private val failureCopy: String,
) : SensorSetupBrandHooks {
    override suspend fun begin(): SensorSetupBeginResult {
        return try {
            val sensorId = ICanHealthRegistry.addSensor(
                context,
                displayName = displayName,
                address = address.orEmpty(),
                null,
                onboardingCode,
                null,
            ) ?: return SensorSetupBeginResult.Failed()
            val label = onboardingCode?.takeIf { it.isNotBlank() }
                ?: displayName?.takeIf { it.isNotBlank() }
                ?: address.orEmpty()
            SensorSetupBeginResult.Ready(sensorId = sensorId, label = label)
        } catch (t: Throwable) {
            com.zkcarl.zhitang.rethrowIfFatal(t)
            SensorSetupBeginResult.Failed(cause = t)
        }
    }

    // iCan discovers BLE in the background after registration; there is no
    // GATT session to await yet. Settle briefly so the connecting screen is visible.
    override suspend fun awaitLink(sensorId: String): SensorSetupLinkResult {
        SensorSetupFlow.settle()
        return SensorSetupLinkResult.Linked
    }

    override fun describeFailure(result: SensorSetupLinkResult): String? = failureCopy
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ICanHealthSetupWizard(
    onDismiss: () -> Unit,
    onNavigateToReadiness: () -> Unit = {},
    onComplete: () -> Unit
) {
    val tag = "ICanHealthSetupWizard"
    val ui = rememberWizardUiMetrics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val steps = remember { SensorSetupStepStack(ICanHealthSetupStep.ONBOARDING) }
    var currentStep by remember { mutableStateOf(steps.current) }
    var lastOnboardingCode by remember { mutableStateOf("") }
    var selectedSensorLabel by remember { mutableStateOf("") }
    var showManualEntry by remember { mutableStateOf(false) }
    var pendingAttachCode by remember { mutableStateOf<String?>(null) }
    var pendingNearbyScan by remember { mutableStateOf(false) }
    var lastAttachWasNearby by remember { mutableStateOf(false) }
    var attachAttempt by remember { mutableStateOf(0) }

    fun normalizeOnboardingInput(raw: String): String =
        ICanHealthConstants.normalizeOnboardingDeviceSn(raw)

    fun canAttach(code: String): Boolean {
        val normalized = normalizeOnboardingInput(code)
        return normalized.length in 8..13
    }

    fun go(next: ICanHealthSetupStep) {
        when (next) {
            ICanHealthSetupStep.ONBOARDING -> steps.reset(next)
            ICanHealthSetupStep.NEARBY -> {
                steps.reset(ICanHealthSetupStep.ONBOARDING)
                steps.push(next)
            }
            ICanHealthSetupStep.CONNECTING -> {
                if (steps.current != ICanHealthSetupStep.NEARBY) {
                    steps.reset(ICanHealthSetupStep.ONBOARDING)
                }
                steps.push(next)
            }
            ICanHealthSetupStep.SUCCESS -> steps.replace(next)
        }
        currentStep = steps.current
    }

    fun startAttach(
        normalizedOnboardingCode: String? = null,
        nearby: ICanNearbyCandidate? = null,
    ) {
        val normalized = normalizedOnboardingCode?.let(::normalizeOnboardingInput).orEmpty()
        if (nearby == null && !canAttach(normalized)) {
            return
        }
        selectedSensorLabel = nearby?.displayName?.ifBlank { nearby.address }
            ?: normalized
        lastAttachWasNearby = nearby != null
        go(ICanHealthSetupStep.CONNECTING)
        val attempt = ++attachAttempt
        val hooks = ICanHealthSetupBrandHooks(
            context = context,
            onboardingCode = normalized.takeIf { it.isNotBlank() },
            address = nearby?.address,
            displayName = nearby?.displayName,
            failureCopy = context.getString(
                if (nearby != null) R.string.ican_nearby_add_failed else R.string.nobluetooth
            ),
        )
        scope.launch {
            val outcome = SensorSetupFlow.runAttach(
                hooks = hooks,
                attemptToken = attempt,
                isCurrentAttempt = { it == attachAttempt },
            )
            if (attempt != attachAttempt) return@launch
            when (outcome.phase) {
                SensorSetupPhase.SUCCESS -> go(ICanHealthSetupStep.SUCCESS)
                SensorSetupPhase.FAILED -> {
                    Log.e(tag, "Failed to add iCanHealth sensor: ${outcome.failureMessage}")
                    Toast.makeText(
                        context,
                        outcome.failureMessage ?: context.getString(R.string.nobluetooth),
                        Toast.LENGTH_LONG,
                    ).show()
                    go(
                        if (lastAttachWasNearby) ICanHealthSetupStep.NEARBY
                        else ICanHealthSetupStep.ONBOARDING
                    )
                }
                SensorSetupPhase.DEGRADED,
                SensorSetupPhase.INPUT,
                SensorSetupPhase.CONNECTING -> go(
                    if (lastAttachWasNearby) ICanHealthSetupStep.NEARBY
                    else ICanHealthSetupStep.ONBOARDING
                )
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        val pending = pendingAttachCode
        val openNearby = pendingNearbyScan
        pendingAttachCode = null
        pendingNearbyScan = false
        if (!hasBleScanPermissions(context)) {
            return@rememberLauncherForActivityResult
        }
        if (pending != null) {
            startAttach(normalizedOnboardingCode = pending)
        } else if (openNearby) {
            go(ICanHealthSetupStep.NEARBY)
        }
    }

    fun requestPermissionsAndOpenNearby() {
        if (!hasBleScanPermissions(context)) {
            val required = requiredBleScanPermissions()
            if (required.isNotEmpty()) {
                pendingNearbyScan = true
                permissionLauncher.launch(required)
                return
            }
        }
        go(ICanHealthSetupStep.NEARBY)
    }

    fun requestPermissionsAndAttach(rawCode: String) {
        val normalized = normalizeOnboardingInput(rawCode)
        lastOnboardingCode = normalized
        if (!canAttach(normalized)) {
            return
        }
        if (!hasBleScanPermissions(context)) {
            val required = requiredBleScanPermissions()
            if (required.isNotEmpty()) {
                pendingAttachCode = normalized
                permissionLauncher.launch(required)
                return
            }
        }
        startAttach(normalizedOnboardingCode = normalized)
    }

    val launchFullscreenScan = rememberUnifiedQrScanLauncher(
        requestCode = com.zkcarl.zhitang.MainActivity.REQUEST_BARCODE,
        title = context.getString(R.string.icanhealth_sensor),
        onScanResult = ::requestPermissionsAndAttach
    )

    BackHandler {
        when {
            showManualEntry -> showManualEntry = false
            else -> {
                val previous = steps.backOrNull()
                if (previous == null) onDismiss() else {
                    attachAttempt++
                    currentStep = previous
                }
            }
        }
    }

    LaunchedEffect(currentStep) {
        if (currentStep == ICanHealthSetupStep.SUCCESS) {
            delay(SENSOR_SETUP_SUCCESS_AUTO_ADVANCE_MS)
            onComplete()
        }
    }

    if (showManualEntry) {
        ICanHealthManualEntryDialog(
            initialValue = lastOnboardingCode,
            onDismiss = { showManualEntry = false },
            onConfirm = { normalized ->
                showManualEntry = false
                requestPermissionsAndAttach(normalized)
            }
        )
    }

    AppScaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.icanhealth_sensor),
                onNavigateBack = onDismiss,
                navigationContentDescription = stringResource(R.string.cancel),
            )
        }
    ) { padding ->
        AnimatedContent(
            targetState = currentStep,
            modifier = Modifier.padding(padding),
            label = "ICanHealthWizard"
        ) { step ->
            when (step) {
                ICanHealthSetupStep.ONBOARDING -> ICanHealthOnboardingStep(
                    ui = ui,
                    onNavigateToReadiness = onNavigateToReadiness,
                    onInlineScanResult = ::requestPermissionsAndAttach,
                    onLaunchFullscreenScan = launchFullscreenScan,
                    onShowManualEntry = { showManualEntry = true },
                    onScanNearby = ::requestPermissionsAndOpenNearby,
                )

                ICanHealthSetupStep.NEARBY -> ICanHealthNearbyStep(
                    ui = ui,
                    onDeviceSelected = { candidate ->
                        startAttach(nearby = candidate)
                    },
                )

                ICanHealthSetupStep.CONNECTING -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    SensorSetupConnectingScreen(
                        ui = ui,
                        sensor = SensorType.ICANHEALTH,
                        sensorLabel = selectedSensorLabel.ifBlank { null }
                    )
                }

                ICanHealthSetupStep.SUCCESS -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    SensorSetupSuccessScreen(
                        ui = ui,
                        sensor = SensorType.ICANHEALTH,
                        sensorLabel = selectedSensorLabel.ifBlank { null }
                    )
                }
            }
        }
    }
}

@Composable
private fun ICanHealthOnboardingStep(
    ui: WizardUiMetrics,
    onNavigateToReadiness: () -> Unit,
    onInlineScanResult: (String) -> Unit,
    onLaunchFullscreenScan: () -> Unit,
    onShowManualEntry: () -> Unit,
    onScanNearby: () -> Unit,
) {
    // Lets go of the page while a finger is on the camera, so pinch-to-zoom and focus reach it.
    var scannerTouched by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState().scrollsUnderTopBar(), enabled = !scannerTouched)
            .padding(horizontal = ui.horizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Spacer(Modifier.height(ui.spacerMedium))

        com.zkcarl.zhitang.ui.CgmReadinessSetupBanner(onOpenReadiness = onNavigateToReadiness)
        Spacer(Modifier.height(ui.spacerMedium))

        SensorWizardHero(
            SensorType.ICANHEALTH,
            title = stringResource(R.string.scan_sensor_qr),
            compact = rememberSensorHeroCompact(sharesScreen = true),
        )

        Spacer(Modifier.height(ui.spacerMedium))

        InlineQrScannerCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (ui.compact) 240.dp else 280.dp),
            onScanResult = { raw ->
                onInlineScanResult(raw)
                true
            },
            onManualFallback = onLaunchFullscreenScan,
            manualFallbackLabel = stringResource(R.string.scan_qr_button),
            onTouchInteractionChanged = { scannerTouched = it },
        )

        Spacer(Modifier.height(ui.spacerMedium))

        OutlinedButton(
            onClick = onShowManualEntry,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ui.buttonHeight),
            shapes = paperButtonShapes(),
            contentPadding = ButtonDefaults.ContentPadding
        ) {
            Text(stringResource(R.string.enter_code_manually))
        }

        Spacer(Modifier.height(ui.spacerSmall))

        OutlinedButton(
            onClick = onScanNearby,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = ui.buttonHeight),
            shapes = paperButtonShapes(),
            contentPadding = ButtonDefaults.ContentPadding
        ) {
            Text(stringResource(R.string.ican_scan_nearby))
        }
    }
}

@Composable
private fun ICanHealthNearbyStep(
    ui: WizardUiMetrics,
    onDeviceSelected: (ICanNearbyCandidate) -> Unit,
) {
    val context = LocalContext.current
    var devices by remember { mutableStateOf<List<ICanNearbyCandidate>>(emptyList()) }
    val foundDevices = remember { linkedMapOf<String, ICanNearbyCandidate>() }
    val scanGeneration = remember { intArrayOf(0) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }
    val scanner = rememberBleScanner()
    var scanPermissionGranted by remember { mutableStateOf(hasBleScanPermissions(context)) }
    var bluetoothEnabled by remember { mutableStateOf(scanner.isBluetoothEnabled()) }
    var scanRetryKey by remember { mutableStateOf(0) }
    var showAllDevices by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        scanPermissionGranted = hasBleScanPermissions(context)
        bluetoothEnabled = scanner.isBluetoothEnabled()
        scanRetryKey += 1
    }

    LaunchedEffect(Unit) {
        if (!scanPermissionGranted) {
            val required = requiredBleScanPermissions()
            if (required.isEmpty()) {
                scanPermissionGranted = true
            } else {
                permissionLauncher.launch(required)
            }
        }
    }

    DisposableEffect(scanPermissionGranted, bluetoothEnabled, scanRetryKey) {
        if (!scanPermissionGranted || !bluetoothEnabled) {
            scanner.stopScan()
            foundDevices.clear()
            devices = emptyList()
            return@DisposableEffect onDispose { scanner.stopScan() }
        }
        val generation = scanGeneration[0] + 1
        scanGeneration[0] = generation
        foundDevices.clear()
        devices = emptyList()
        scanner.startScan(
            onResult = { result ->
                val address = try {
                    result.device.address
                } catch (_: SecurityException) {
                    null
                } ?: return@startScan
                val record = result.scanRecord
                val scanName = try {
                    result.device.name
                } catch (_: SecurityException) {
                    null
                }
                val displayName = listOfNotNull(record?.deviceName, scanName)
                    .map { it.trim() }
                    .firstOrNull { it.isNotEmpty() }
                    .orEmpty()
                val advertisesCgm = record?.serviceUuids
                    ?.any { it.uuid == ICanHealthConstants.CGM_SERVICE } == true ||
                    record?.serviceData?.keys?.any { it.uuid == ICanHealthConstants.CGM_SERVICE } == true
                val likelyICan = ICanHealthConstants.looksLikeNearbyICanAdvertisement(
                    displayName,
                    advertisesCgm,
                )
                mainHandler.post {
                    if (generation != scanGeneration[0]) return@post
                    val key = address.uppercase()
                    val current = foundDevices[key]
                    val updated = if (current == null) {
                        ICanNearbyCandidate(
                            address = address,
                            displayName = displayName,
                            likelyICan = likelyICan,
                        )
                    } else {
                        current.copy(
                            displayName = current.displayName.ifBlank { displayName },
                            likelyICan = current.likelyICan || likelyICan,
                        )
                    }
                    if (updated == current) return@post
                    foundDevices[key] = updated
                    devices = foundDevices.values.toList()
                }
            },
            onError = { error ->
                mainHandler.post {
                    if (generation != scanGeneration[0]) return@post
                    when (error) {
                        BleDeviceScanner.ScanStartError.NoPermission -> scanPermissionGranted = false
                        BleDeviceScanner.ScanStartError.BluetoothDisabled -> bluetoothEnabled = false
                        else -> Unit
                    }
                }
            },
        )
        onDispose {
            scanGeneration[0] = scanGeneration[0] + 1
            scanner.stopScan()
        }
    }

    val visible = devices.filter { showAllDevices || it.likelyICan }
    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ui.horizontalPadding,
            end = ui.horizontalPadding,
            top = ui.spacerMedium,
            bottom = ui.spacerLarge,
        ),
        verticalArrangement = Arrangement.spacedBy(ui.spacerSmall),
    ) {
        item {
            ScanFilterHeader(
                title = stringResource(R.string.ican_searching_nearby),
                showAllDevices = showAllDevices,
                onToggleFilter = { showAllDevices = !showAllDevices },
            )
            Spacer(Modifier.height(ui.spacerSmall))
            Text(
                text = stringResource(R.string.ican_nearby_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!scanPermissionGranted) {
            item {
                Text(
                    text = stringResource(R.string.turn_on_nearby_devices_permission),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = ui.spacerMedium),
                )
                TextButton(onClick = {
                    val required = requiredBleScanPermissions()
                    if (required.isNotEmpty()) permissionLauncher.launch(required)
                }) {
                    Text(stringResource(R.string.turn_on_nearby_devices_permission))
                }
            }
        } else if (!bluetoothEnabled) {
            item {
                Text(
                    text = stringResource(R.string.bluetooth_is_turned_off),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = ui.spacerMedium),
                )
            }
        } else if (visible.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.scanning_devices),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = ui.spacerMedium),
                )
            }
        }
        items(visible, key = { it.address }) { device ->
            val title = device.displayName.ifBlank { stringResource(R.string.unknown) }
            val supporting = if (device.likelyICan) {
                stringResource(R.string.ican_nearby_detected, device.address)
            } else {
                stringResource(R.string.ican_nearby_unrecognized, device.address)
            }
            ListItem(
                headlineContent = { Text(title) },
                supportingContent = { Text(supporting) },
                leadingContent = { Icon(Symbols.Bluetooth, contentDescription = null) },
                modifier = Modifier.clickable { onDeviceSelected(device) },
            )
            HorizontalDivider()
        }
    }
}

@Composable
private fun ICanHealthManualEntryDialog(
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(initialValue) { mutableStateOf(initialValue) }
    val normalized = remember(value) {
        ICanHealthConstants.normalizeOnboardingDeviceSn(value)
    }
    val isValid = normalized.length in 8..13

    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.enter_code_manually)) },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = { input ->
                        value = input.uppercase().filter { it.isLetterOrDigit() }
                    },
                    label = { Text(stringResource(R.string.serial_number_label)) },
                    placeholder = { Text(ICAN_HEALTH_ONBOARDING_EXAMPLE) },
                    supportingText = {
                        Text(stringResource(R.string.serial_number_supporting, ICAN_HEALTH_ONBOARDING_EXAMPLE))
                    },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    singleLine = true,
                    isError = value.isNotBlank() && !isValid,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(normalized) },
                enabled = isValid,
                shapes = paperButtonShapes(),
                contentPadding = ButtonDefaults.TextButtonContentPadding
            ) {
                Text(stringResource(R.string.confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = paperButtonShapes(), contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}
