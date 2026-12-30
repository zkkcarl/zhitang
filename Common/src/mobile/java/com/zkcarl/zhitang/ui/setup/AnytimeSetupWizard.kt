// 知糖 — Anytime / Yuwell CT3 Setup Wizard
//
// BLE-scan onboarding: scan for advertisers matching the Anytime device-name
// catalog (SN16, SN26..98, etc.) or carrying the proprietary 0x1000 service
// UUID, let the user optionally scan/enter the calibration QR sticker, then
// register the sensor via AnytimeRegistry and kick off a connect.
//
// Mirrors MQSetupWizard but without an account / follower / vendor bootstrap
// layer — Anytime CGM works fully offline once the QR code is captured.

package com.zkcarl.zhitang.ui.setup

import androidx.compose.ui.graphics.Color
import com.zkcarl.zhitang.ui.theme.paperButtonShapes
import com.zkcarl.zhitang.ui.theme.v3GlassChrome

import com.zkcarl.zhitang.ui.components.SensorWizardHero
import com.zkcarl.zhitang.ui.components.rememberSensorHeroCompact
import com.zkcarl.zhitang.ui.components.AdaptiveButtonRow
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ButtonDefaults
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import com.zkcarl.zhitang.ui.components.AppAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.zkcarl.zhitang.ui.components.AppScaffold
import com.zkcarl.zhitang.ui.components.AppTopBar
import com.zkcarl.zhitang.ui.components.scrollsUnderTopBar
import com.zkcarl.zhitang.Log
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.ui.components.SensorType
import com.zkcarl.zhitang.drivers.anytime.AnytimeAlgorithm
import com.zkcarl.zhitang.drivers.anytime.AnytimeConstants
import com.zkcarl.zhitang.drivers.anytime.AnytimeRegistry
import com.zkcarl.zhitang.ui.util.BleDeviceScanner
import com.zkcarl.zhitang.ui.util.rememberBleScanner
import com.zkcarl.zhitang.ui.symbols.Symbols

private enum class AnytimeSetupStep { SCAN, CONNECTING, SUCCESS }

internal data class AnytimeScanCandidate(
    val address: String,
    val displayName: String,
    val isLikelyAnytime: Boolean,
    val advertisesPrimaryService: Boolean,
    val familyEntry: AnytimeConstants.FamilyEntry,
)

private data class AnytimeQrSetupValidation(
    val normalizedQr: String?,
    val error: String?,
    val summary: String?,
) {
    val isAllowed: Boolean get() = error == null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnytimeSetupWizard(
    onDismiss: () -> Unit,
    onNavigateToReadiness: () -> Unit = {},
    onComplete: () -> Unit,
) {
    val tag = "AnytimeSetupWizard"
    val ui = rememberWizardUiMetrics()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentStep by remember { mutableStateOf(AnytimeSetupStep.SCAN) }
    var selectedLabel by remember { mutableStateOf("") }
    var qrCodeContent by remember { mutableStateOf("") }
    var showManualQrEntry by remember { mutableStateOf(false) }
    var pendingWithoutQr by remember { mutableStateOf<Pair<AnytimeScanCandidate, Boolean?>?>(null) }
    var pendingRunning by remember { mutableStateOf<AnytimeScanCandidate?>(null) }
    val qrValidation = validateAnytimeSetupQr(qrCodeContent)

    fun addDevice(candidate: AnytimeScanCandidate, joinRunning: Boolean? = null) {
        selectedLabel = candidate.displayName.ifBlank { candidate.address }
        currentStep = AnytimeSetupStep.CONNECTING
        scope.launch {
            try {
                val normalizedQr = qrValidation.normalizedQr
                val sensorId = withContext(Dispatchers.IO) {
                    AnytimeRegistry.addSensor(
                        context = context,
                        displayName = candidate.displayName.ifBlank { null },
                        address = candidate.address,
                        deviceName = candidate.displayName.ifBlank { null },
                        qrCodeContent = normalizedQr,
                        connectNow = false,
                        joinRunning = joinRunning,
                    )
                }
                if (sensorId == null) {
                    Toast.makeText(
                        context,
                        context.getString(R.string.nobluetooth),
                        Toast.LENGTH_LONG
                    ).show()
                    currentStep = AnytimeSetupStep.SCAN
                    return@launch
                }
                withContext(Dispatchers.IO) {
                    if (normalizedQr != null || joinRunning != null) {
                        AnytimeRegistry.reloadAndReconnect(context, sensorId)
                    } else {
                        AnytimeRegistry.connectSensor(context, sensorId)
                    }
                }
                delay(2000)
                currentStep = AnytimeSetupStep.SUCCESS
            } catch (t: Throwable) {
                Log.e(tag, "Failed to add Anytime sensor: ${t.message}")
                Toast.makeText(
                    context,
                    context.getString(R.string.nobluetooth),
                    Toast.LENGTH_LONG
                ).show()
                currentStep = AnytimeSetupStep.SCAN
            }
        }
    }

    fun warnOrAddDevice(candidate: AnytimeScanCandidate, joinRunning: Boolean?) {
        if (warnsAboutMissingQr(context, candidate, qrValidation.normalizedQr, joinRunning)) {
            pendingWithoutQr = candidate to joinRunning
        } else {
            addDevice(candidate, joinRunning)
        }
    }

    pendingRunning?.let { candidate ->
        AnytimeRunningSensorDialog(
            onDismiss = { pendingRunning = null },
            onAnswer = { running ->
                pendingRunning = null
                warnOrAddDevice(candidate, joinRunning = running)
            },
        )
    }

    pendingWithoutQr?.let { (candidate, joinRunning) ->
        AnytimeMissingQrDialog(
            onDismiss = { pendingWithoutQr = null },
            onScanQr = {
                pendingWithoutQr = null
                showManualQrEntry = true
            },
            onContinue = {
                pendingWithoutQr = null
                addDevice(candidate, joinRunning)
            },
        )
    }

    if (showManualQrEntry) {
        AnytimeManualQrEntryDialog(
            initialValue = qrCodeContent,
            onDismiss = { showManualQrEntry = false },
            onConfirm = { code ->
                qrCodeContent = code
                showManualQrEntry = false
            },
        )
    }

    BackHandler {
        when (currentStep) {
            AnytimeSetupStep.SCAN -> onDismiss()
            else -> currentStep = AnytimeSetupStep.SCAN
        }
    }

    LaunchedEffect(currentStep) {
        if (currentStep == AnytimeSetupStep.SUCCESS) {
            delay(SENSOR_SETUP_SUCCESS_AUTO_ADVANCE_MS)
            onComplete()
        }
    }

    AppScaffold(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.anytime_setup_title),
                onNavigateBack = onDismiss,
                navigationContentDescription = stringResource(R.string.cancel),
                below = {
                    AnimatedVisibility(visible = currentStep == AnytimeSetupStep.SCAN) {
                        LinearWavyProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                },
            )
        }
    ) { padding ->
        AnimatedContent(
            targetState = currentStep,
            modifier = Modifier.padding(padding),
            label = "AnytimeWizard"
        ) { step ->
            when (step) {
                AnytimeSetupStep.SCAN -> AnytimeScanStep(
                    ui = ui,
                    qrCodeContent = qrCodeContent,
                    qrValidation = qrValidation,
                    onNavigateToReadiness = onNavigateToReadiness,
                    onQrCodeChanged = { qrCodeContent = normalizeAnytimeQrCode(it) },
                    onShowManualQrEntry = { showManualQrEntry = true },
                    onCredentialsImported = { record ->
                        selectedLabel = record.displayName.ifBlank { record.sensorId }
                        currentStep = AnytimeSetupStep.CONNECTING
                        scope.launch {
                            AnytimeRegistry.reconnectAfterCt5CredentialImport(context, record.sensorId)
                            delay(2000)
                            currentStep = AnytimeSetupStep.SUCCESS
                        }
                    },
                    onDeviceSelected = { candidate ->
                        if (!qrValidation.isAllowed) {
                            Toast.makeText(
                                context,
                                qrValidation.error ?: "Invalid Anytime QR code",
                                Toast.LENGTH_LONG,
                            ).show()
                            return@AnytimeScanStep
                        }
                        if (asksWhetherRunning(context, candidate)) {
                            pendingRunning = candidate
                        } else {
                            warnOrAddDevice(candidate, joinRunning = null)
                        }
                    }
                )
                AnytimeSetupStep.CONNECTING -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    SensorSetupConnectingScreen(
                        ui = ui,
                        sensor = SensorType.ANYTIME,
                        sensorLabel = selectedLabel.ifBlank { null }
                    )
                }
                AnytimeSetupStep.SUCCESS -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    SensorSetupSuccessScreen(
                        ui = ui,
                        sensor = SensorType.ANYTIME,
                        sensorLabel = selectedLabel.ifBlank { null }
                    )
                }
            }
        }
    }
}

@Composable
private fun AnytimeScanStep(
    ui: WizardUiMetrics,
    qrCodeContent: String,
    qrValidation: AnytimeQrSetupValidation,
    onNavigateToReadiness: () -> Unit,
    onQrCodeChanged: (String) -> Unit,
    onShowManualQrEntry: () -> Unit,
    onCredentialsImported: (AnytimeRegistry.SensorRecord) -> Unit,
    onDeviceSelected: (AnytimeScanCandidate) -> Unit,
) {
    val context = LocalContext.current
    var devices by remember { mutableStateOf<List<AnytimeScanCandidate>>(emptyList()) }
    val scanner = rememberBleScanner()
    var scanPermissionGranted by remember { mutableStateOf(hasBleScanPermissions(context)) }
    var bluetoothEnabled by remember { mutableStateOf(scanner.isBluetoothEnabled()) }
    var scanRetryKey by remember { mutableStateOf(0) }
    var scanError by remember { mutableStateOf<BleDeviceScanner.ScanStartError?>(null) }
    var requestedPermissionOnce by remember { mutableStateOf(false) }
    var showAllDevices by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        scanPermissionGranted = hasBleScanPermissions(context)
        bluetoothEnabled = scanner.isBluetoothEnabled()
        scanError = null
        scanRetryKey += 1
    }
    val enableBluetoothLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        bluetoothEnabled = scanner.isBluetoothEnabled()
        scanError = null
        scanRetryKey += 1
    }

    val requestScanPermission = {
        val required = requiredBleScanPermissions()
        if (required.isEmpty()) {
            scanPermissionGranted = true
            scanRetryKey += 1
        } else {
            permissionLauncher.launch(required)
        }
    }

    LaunchedEffect(Unit) {
        if (!scanPermissionGranted && !requestedPermissionOnce) {
            requestedPermissionOnce = true
            requestScanPermission()
        }
    }

    DisposableEffect(scanPermissionGranted, bluetoothEnabled, scanRetryKey, showAllDevices) {
        if (!scanPermissionGranted || !bluetoothEnabled) {
            scanner.stopScan()
            devices = emptyList()
            return@DisposableEffect onDispose { scanner.stopScan() }
        }

        devices = emptyList()
        scanner.startScan(
            onResult = { result ->
                val device = result.device
                val address = try {
                    device.address
                } catch (_: SecurityException) {
                    null
                } ?: return@startScan

                val record = result.scanRecord
                val scanName = try {
                    device.name
                } catch (_: SecurityException) {
                    null
                }
                val nameCandidates = listOfNotNull(scanName, record?.deviceName)
                    .mapNotNull { it.trim().takeIf(String::isNotBlank) }

                // Prefer the candidate that classifies as an Anytime family over a generic
                // advert, so the persisted device name is the SN## one.
                val bestName = nameCandidates.firstOrNull {
                    AnytimeConstants.resolveFamily(it).family != AnytimeConstants.Family.UNKNOWN
                } ?: nameCandidates.firstOrNull().orEmpty()
                val advertisesPrimary =
                    record?.serviceUuids?.any {
                        it.uuid == AnytimeConstants.SERVICE_PRIMARY ||
                                it.uuid == AnytimeConstants.SERVICE_LEGACY_CT2
                    } == true
                val nameLooksAnytime = nameCandidates.any(AnytimeConstants::isAnytimeDevice)
                val isLikelyAnytime = advertisesPrimary || nameLooksAnytime
                val familyEntry = AnytimeConstants.resolveFamily(bestName)

                if (!showAllDevices && !isLikelyAnytime) return@startScan

                if (devices.none { it.address.equals(address, ignoreCase = true) }) {
                    devices = devices + AnytimeScanCandidate(
                        address = address,
                        displayName = bestName,
                        isLikelyAnytime = isLikelyAnytime,
                        advertisesPrimaryService = advertisesPrimary,
                        familyEntry = familyEntry,
                    )
                }
            },
            onError = { error ->
                scanError = error
                when (error) {
                    BleDeviceScanner.ScanStartError.NoPermission -> scanPermissionGranted = false
                    BleDeviceScanner.ScanStartError.BluetoothDisabled -> bluetoothEnabled = false
                    else -> Unit
                }
            }
        )
        onDispose { scanner.stopScan() }
    }

    LazyColumn(
        state = rememberLazyListState().scrollsUnderTopBar(),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = ui.horizontalPadding,
            end = ui.horizontalPadding,
            top = ui.spacerMedium,
            bottom = ui.spacerLarge,
        ),
        verticalArrangement = Arrangement.spacedBy(ui.spacerMedium),
    ) {
        item {
            com.zkcarl.zhitang.ui.CgmReadinessSetupBanner(onOpenReadiness = onNavigateToReadiness)
        }
        item {
            SensorWizardHero(
                SensorType.ANYTIME,
                modifier = Modifier.padding(horizontal = ui.horizontalPadding),
                compact = rememberSensorHeroCompact(sharesScreen = true),
            )
            Spacer(Modifier.height(ui.spacerSmall))
            ScanFilterHeader(
                title = stringResource(R.string.anytime_searching_sensors),
                showAllDevices = showAllDevices,
                onToggleFilter = { showAllDevices = !showAllDevices },
            )
        }
        items(devices.filter { showAllDevices || it.isLikelyAnytime }) { device ->
            val title = device.displayName.ifBlank { stringResource(R.string.unknown) }
            val supporting = when {
                device.familyEntry.family != AnytimeConstants.Family.UNKNOWN ->
                    "${device.familyEntry.family.displayName} · ${device.address}"
                device.isLikelyAnytime ->
                    stringResource(R.string.anytime_detected_label, device.address)
                else -> stringResource(R.string.anytime_selectable_unrecognized, device.address)
            }
            ListItem(
                headlineContent = { Text(title) },
                supportingContent = { Text(supporting) },
                leadingContent = { Icon(Symbols.Bluetooth, null) },
                modifier = Modifier.clickable { onDeviceSelected(device) }
            )
            HorizontalDivider()
        }
        item {
            AnytimeCt5CredentialsCard(onImported = onCredentialsImported)
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().v3GlassChrome(SetupCardShape),
                shape = SetupCardShape,
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Spacer(Modifier.height(12.dp))
                    InlineQrScannerCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp),
                        onScanResult = { raw ->
                            onQrCodeChanged(raw)
                            true
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    if (qrCodeContent.isNotBlank()) {
                        val qrStatus = qrValidation.error ?: qrValidation.summary
                        Text(
                            text = "${stringResource(R.string.scan_sensor_qr)}: $qrCodeContent",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!qrStatus.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = qrStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (qrValidation.error == null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    OutlinedButton(
                        onClick = onShowManualQrEntry,
                        modifier = Modifier.fillMaxWidth(),
                        shapes = paperButtonShapes(),
                        contentPadding = ButtonDefaults.ContentPadding
                    ) {
                        Text(stringResource(R.string.enter_code_manually))
                    }
                }
            }
        }

        if (!scanPermissionGranted || !bluetoothEnabled || scanError != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = SetupCardShape,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(R.string.anytime_no_sensors_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnytimeCt5CredentialsCard(
    onImported: (AnytimeRegistry.SensorRecord) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var refreshKey by remember { mutableIntStateOf(0) }
    var exportRecord by remember { mutableStateOf<AnytimeRegistry.SensorRecord?>(null) }
    var status by remember { mutableStateOf("") }
    var statusIsError by remember { mutableStateOf(false) }

    LaunchedEffect(refreshKey) {
        exportRecord = withContext(Dispatchers.IO) {
            AnytimeRegistry.persistedRecords(context).firstOrNull { record ->
                AnytimeRegistry.exportCt5Credentials(context, record.sensorId) != null
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        val record = exportRecord
        if (uri != null && record != null) scope.launch {
            val saved = withContext(Dispatchers.IO) {
                val json = AnytimeRegistry.exportCt5Credentials(context, record.sensorId)
                    ?: return@withContext false
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(json.toByteArray(Charsets.UTF_8))
                    } != null
                }.getOrDefault(false)
            }
            statusIsError = !saved
            status = context.getString(
                if (saved) R.string.export_successful else R.string.export_failed,
            )
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) scope.launch {
            val imported = withContext(Dispatchers.IO) {
                val json = runCatching {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                }.getOrNull() ?: return@withContext null
                AnytimeRegistry.importCt5Credentials(context, json)
            }
            if (imported != null) {
                refreshKey += 1
                statusIsError = false
                status = context.getString(R.string.saved)
                onImported(imported)
            } else {
                statusIsError = true
                status = context.getString(R.string.error)
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().v3GlassChrome(SetupCardShape),
        shape = SetupCardShape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // ui-guardrails: allow text_literal - CT5 is the product name
            Text(
                text = "CT5 · ${stringResource(R.string.ottai_saved_credentials_title)}",
                style = MaterialTheme.typography.titleMedium,
            )
            exportRecord?.let { record ->
                Text(
                    text = record.displayName.ifBlank { record.sensorId },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (exportRecord != null) {
                AdaptiveButtonRow(
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = {
                            exportLauncher.launch("anytime_ct5_${exportRecord?.sensorId.orEmpty()}.json")
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shapes = paperButtonShapes(),
                        contentPadding = ButtonDefaults.ContentPadding,
                    ) {
                        Icon(Symbols.FileUploadFilled, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.export))
                    }
                    OutlinedButton(
                        onClick = {
                            importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shapes = paperButtonShapes(),
                        contentPadding = ButtonDefaults.ContentPadding,
                    ) {
                        Icon(Symbols.FileDownloadFilled, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.ottai_credentials_replace))
                    }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/*", "*/*"))
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shapes = paperButtonShapes(),
                    contentPadding = ButtonDefaults.ContentPadding,
                ) {
                    Icon(Symbols.FileDownloadFilled, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.ottai_credentials_import))
                }
            }
            if (status.isNotBlank()) {
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (statusIsError) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun AnytimeManualQrEntryDialog(
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember { mutableStateOf(initialValue) }
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.enter_code_manually)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = normalizeAnytimeQrCode(it) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(normalizeAnytimeQrCode(text)) }, shapes = paperButtonShapes(), contentPadding = ButtonDefaults.ContentPadding) {
                Text(stringResource(R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, shapes = paperButtonShapes(), contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun normalizeAnytimeQrCode(raw: String): String =
    raw.trim().uppercase().filter { it.isLetterOrDigit() }

private fun validateAnytimeSetupQr(raw: String): AnytimeQrSetupValidation {
    val normalized = normalizeAnytimeQrCode(raw)
    if (normalized.isBlank()) {
        // QR is optional: allow setup without it. The driver will run in raw/linear
        // mode until a valid calibration QR is provided later.
        return AnytimeQrSetupValidation(
            normalizedQr = null,
            error = null,
            summary = null,
        )
    }

    val parsed = AnytimeAlgorithm.decodeQr(normalized)
    if (parsed == null) {
        return AnytimeQrSetupValidation(
            normalizedQr = null,
            error = "This QR code is not a valid Anytime calibration code. Clear it to continue without QR, or scan the sensor calibration QR.",
            summary = null,
        )
    }
    if (!parsed.isFactoryCalibration) {
        return AnytimeQrSetupValidation(
            normalizedQr = null,
            error = "This looks like a product/UDI label, not the calibration QR. Clear it to continue without QR, or scan the sensor calibration QR.",
            summary = null,
        )
    }
    return AnytimeQrSetupValidation(
        normalizedQr = normalized,
        error = null,
        summary = "Calibration QR OK · K=${"%.2f".format(parsed.k)} R=${"%.1f".format(parsed.r)} · ${parsed.lifeTime}d",
    )
}

/** A sensor this phone is running is never restarted; the restart on init was seen on SN99, so ask for its family. */
internal fun asksWhetherRunning(context: android.content.Context, candidate: AnytimeScanCandidate): Boolean =
    familyOf(context, candidate).family == AnytimeConstants.Family.CT3_ULTRASONIC &&
        !AnytimeRegistry.isRunningHere(AnytimeConstants.canonicalSensorId(candidate.address))

private fun familyOf(context: android.content.Context, candidate: AnytimeScanCandidate): AnytimeConstants.FamilyEntry =
    AnytimeConstants.resolveFamily(
        AnytimeRegistry.bestDeviceName(context, candidate.address, candidate.displayName)
    )

/** A saved code belongs to the sensor it was scanned for, so it does not count for a new one ([joinRunning] false). */
internal fun warnsAboutMissingQr(
    context: android.content.Context,
    candidate: AnytimeScanCandidate,
    scannedQr: String?,
    joinRunning: Boolean?,
): Boolean = scannedQr == null && AnytimeAlgorithm.isCt3Family(familyOf(context, candidate)) &&
    (joinRunning == false ||
        AnytimeRegistry.loadQrContent(context, AnytimeConstants.canonicalSensorId(candidate.address)).isBlank())

@Composable
internal fun AnytimeRunningSensorDialog(onDismiss: () -> Unit, onAnswer: (Boolean) -> Unit) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.anytime_setup_running_title)) },
        text = { Text(stringResource(R.string.anytime_setup_running_message)) },
        confirmButton = {
            Button(onClick = { onAnswer(true) }, shapes = paperButtonShapes(), contentPadding = ButtonDefaults.ContentPadding) {
                Text(stringResource(R.string.anytime_setup_running_keep))
            }
        },
        dismissButton = {
            TextButton(onClick = { onAnswer(false) }, shapes = paperButtonShapes(), contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Text(stringResource(R.string.anytime_setup_running_new))
            }
        },
    )
}

@Composable
private fun AnytimeMissingQrDialog(onDismiss: () -> Unit, onScanQr: () -> Unit, onContinue: () -> Unit) {
    AppAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.anytime_setup_qr_missing_title)) },
        text = { Text(stringResource(R.string.anytime_setup_qr_missing_message)) },
        confirmButton = {
            Button(onClick = onScanQr, shapes = paperButtonShapes(), contentPadding = ButtonDefaults.ContentPadding) {
                Text(stringResource(R.string.scan_sensor_qr))
            }
        },
        dismissButton = {
            TextButton(onClick = onContinue, shapes = paperButtonShapes(), contentPadding = ButtonDefaults.TextButtonContentPadding) {
                Text(stringResource(R.string.anytime_setup_qr_missing_continue))
            }
        },
    )
}
