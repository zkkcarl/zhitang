package com.zkcarl.zhitang.ui

import com.zkcarl.zhitang.ui.theme.SpaceV3
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.ui.components.AppAlertDialog
import com.zkcarl.zhitang.ui.components.AppScaffold
import com.zkcarl.zhitang.ui.components.AppTopBar
import com.zkcarl.zhitang.ui.components.CardPosition
import com.zkcarl.zhitang.ui.components.RevealSettingsSearchAnchor
import com.zkcarl.zhitang.ui.components.SectionLabel
import com.zkcarl.zhitang.ui.components.SettingsItem
import com.zkcarl.zhitang.ui.components.SettingsSwitchItem
import com.zkcarl.zhitang.ui.components.scrollsUnderTopBar
import com.zkcarl.zhitang.ui.components.settingsRowGroupArrangement
import com.zkcarl.zhitang.ui.symbols.Symbols
import com.zkcarl.zhitang.xiaomi.XiaomiBandGadgetbridge
import com.zkcarl.zhitang.xiaomi.XiaomiBandHost
import com.zkcarl.zhitang.xiaomi.XiaomiBandPushSettings
import com.zkcarl.zhitang.xiaomi.XiaomiBandWire
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun XiaomiBandSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    var pushEnabled by rememberSaveable { mutableStateOf(XiaomiBandPushSettings.isEnabled(context)) }
    var appHost by rememberSaveable { mutableStateOf(XiaomiBandPushSettings.isAppHost(context)) }
    var mac by rememberSaveable { mutableStateOf(XiaomiBandPushSettings.bandMac(context)) }
    var authSaved by rememberSaveable { mutableStateOf(XiaomiBandPushSettings.authKey(context).isNotEmpty()) }
    var showMacDialog by rememberSaveable { mutableStateOf(false) }
    var showAuthDialog by rememberSaveable { mutableStateOf(false) }
    var linkLabel by rememberSaveable { mutableStateOf("") }
    var batteryLabel by rememberSaveable { mutableStateOf("") }
    var firmwareLabel by rememberSaveable { mutableStateOf("") }
    var modelLabel by rememberSaveable { mutableStateOf("") }
    var serialLabel by rememberSaveable { mutableStateOf("") }
    var wearLabel by rememberSaveable { mutableStateOf("") }
    var sleepLabel by rememberSaveable { mutableStateOf("") }
    var dropLabel by rememberSaveable { mutableStateOf("") }
    var installLabel by rememberSaveable { mutableStateOf("") }
    var installing by rememberSaveable { mutableStateOf(false) }
    var pendingInstall by remember { mutableStateOf<ByteArray?>(null) }
    val scope = rememberCoroutineScope()
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val bytes = withContext(Dispatchers.IO) {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            }
            if (bytes == null) {
                installLabel = context.getString(R.string.xiaomi_band_install_bad_file)
            } else {
                pendingInstall = bytes
            }
        }
    }

    fun startInstall(bytes: ByteArray) {
        if (installing) return
        installing = true
        installLabel = context.getString(R.string.xiaomi_band_install_busy)
        scope.launch {
            val result = withContext(Dispatchers.IO) { XiaomiBandHost.install(context, bytes) }
            installing = false
            installLabel = if (result.ok) {
                context.getString(R.string.xiaomi_band_install_ok)
            } else if (result.detail == "link" || result.detail == "missing") {
                context.getString(R.string.xiaomi_band_install_need_link)
            } else if (result.detail == "not an rpk or watch face" || result.detail == "empty" || result.detail == "too large") {
                context.getString(R.string.xiaomi_band_install_bad_file)
            } else {
                context.getString(R.string.xiaomi_band_install_failed) + " · " + result.detail
            }
        }
    }

    LaunchedEffect(pushEnabled) {
        if (pushEnabled) {
            withContext(Dispatchers.IO) { XiaomiBandHost.refreshInfo(context) }
        }
        while (true) {
            appHost = XiaomiBandPushSettings.isAppHost(context)
            linkLabel = bandLinkText(context)
            val snap = XiaomiBandHost.snapshot
            batteryLabel = batteryText(context, snap)
            firmwareLabel = snap.firmware.ifBlank { context.getString(R.string.xiaomi_band_info_waiting) }
            modelLabel = snap.model.ifBlank { context.getString(R.string.xiaomi_band_info_waiting) }
            serialLabel = snap.serial.ifBlank { context.getString(R.string.xiaomi_band_info_waiting) }
            val connected = XiaomiBandHost.state == XiaomiBandHost.LinkState.READY
            wearLabel = flagText(context, snap.wearing, R.string.xiaomi_band_worn, R.string.xiaomi_band_not_worn, connected)
            sleepLabel = flagText(context, snap.sleeping, R.string.xiaomi_band_asleep, R.string.xiaomi_band_awake, connected)
            dropLabel = XiaomiBandHost.lastDrop.ifBlank { context.getString(R.string.xiaomi_band_drop_none) }
            if (installing) {
                val progress = XiaomiBandHost.installProgress
                if (progress.isNotEmpty()) {
                    installLabel = context.getString(R.string.xiaomi_band_install_busy) + " · " + progress
                }
            }
            delay(1_000L)
        }
    }

    AppScaffold(
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0.dp),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.xiaomi_band_page_title),
                onNavigateBack = { navController.popBackStack() },
            )
        },
    ) { padding ->
        val listState = rememberLazyListState().scrollsUnderTopBar()
        RevealSettingsSearchAnchor(
            listState,
            setOf(
                SettingsSearchAnchors.forRow(R.string.xiaomi_band_push_title),
                SettingsSearchAnchors.forRow(R.string.xiaomi_band_app_host_title),
                SettingsSearchAnchors.forRow(R.string.xiaomi_band_mac_title),
                SettingsSearchAnchors.forRow(R.string.xiaomi_band_auth_title),
                SettingsSearchAnchors.forRow(R.string.xiaomi_band_install_file_title),
            ),
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item("band_link") {
                SectionLabel(stringResource(R.string.xiaomi_band_section_link), topPadding = 0.dp)
                Column(verticalArrangement = settingsRowGroupArrangement()) {
                    SettingsSwitchItem(
                        title = stringResource(R.string.xiaomi_band_push_title),
                        subtitle = stringResource(R.string.xiaomi_band_push_desc),
                        searchAnchor = SettingsSearchAnchors.forRow(R.string.xiaomi_band_push_title),
                        checked = pushEnabled,
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        position = CardPosition.TOP,
                        onCheckedChange = {
                            pushEnabled = it
                            XiaomiBandPushSettings.setEnabled(context, it)
                        },
                    )
                    SettingsSwitchItem(
                        title = stringResource(R.string.xiaomi_band_app_host_title),
                        subtitle = if (pushEnabled) linkLabel else stringResource(R.string.xiaomi_band_app_host_desc),
                        searchAnchor = SettingsSearchAnchors.forRow(R.string.xiaomi_band_app_host_title),
                        checked = appHost,
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        position = CardPosition.MIDDLE,
                        onCheckedChange = {
                            appHost = it
                            XiaomiBandPushSettings.setAppHost(context, it)
                        },
                    )
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_mac_title),
                        subtitle = mac.ifBlank { stringResource(R.string.xiaomi_band_mac_desc) },
                        searchAnchor = SettingsSearchAnchors.forRow(R.string.xiaomi_band_mac_title),
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        position = CardPosition.MIDDLE,
                        onClick = { showMacDialog = true },
                    )
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_auth_title),
                        subtitle = if (authSaved) {
                            stringResource(R.string.xiaomi_band_auth_saved)
                        } else {
                            stringResource(R.string.xiaomi_band_auth_desc)
                        },
                        searchAnchor = SettingsSearchAnchors.forRow(R.string.xiaomi_band_auth_title),
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        position = CardPosition.BOTTOM,
                        onClick = { showAuthDialog = true },
                    )
                }
            }

            item("band_info") {
                SectionLabel(stringResource(R.string.xiaomi_band_section_info))
                Column(verticalArrangement = settingsRowGroupArrangement()) {
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_battery_title),
                        subtitle = batteryLabel,
                        icon = Symbols.BatterySaverFilled,
                        iconTint = MaterialTheme.colorScheme.primary,
                        position = CardPosition.TOP,
                    )
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_firmware_title),
                        subtitle = firmwareLabel,
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        position = CardPosition.MIDDLE,
                    )
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_model_title),
                        subtitle = modelLabel,
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        position = CardPosition.MIDDLE,
                    )
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_serial_title),
                        subtitle = serialLabel,
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        position = CardPosition.MIDDLE,
                    )
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_wear_title),
                        subtitle = wearLabel,
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        position = CardPosition.MIDDLE,
                    )
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_sleep_title),
                        subtitle = sleepLabel,
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.secondary,
                        position = CardPosition.MIDDLE,
                    )
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_refresh_title),
                        subtitle = stringResource(R.string.xiaomi_band_refresh_desc),
                        icon = Symbols.Refresh,
                        iconTint = MaterialTheme.colorScheme.primary,
                        position = CardPosition.BOTTOM,
                        onClick = {
                            Thread({ XiaomiBandHost.refreshInfo(context) }, "xiaomi-band-refresh").start()
                        },
                    )
                }
            }

            item("band_quiet") {
                SectionLabel(stringResource(R.string.xiaomi_band_section_face))
                Column(verticalArrangement = settingsRowGroupArrangement()) {
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_quiet_title),
                        subtitle = stringResource(R.string.xiaomi_band_quiet_desc),
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        position = CardPosition.SINGLE,
                    )
                }
            }

            item("band_install") {
                SectionLabel(stringResource(R.string.xiaomi_band_section_install))
                Column(verticalArrangement = settingsRowGroupArrangement()) {
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_install_file_title),
                        subtitle = installLabel.ifBlank { stringResource(R.string.xiaomi_band_install_file_desc) },
                        searchAnchor = SettingsSearchAnchors.forRow(R.string.xiaomi_band_install_file_title),
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        position = CardPosition.SINGLE,
                        onClick = { if (!installing) pickFile.launch(arrayOf("*/*")) },
                    )
                }
            }

            item("band_drop") {
                SectionLabel(stringResource(R.string.xiaomi_band_section_log))
                Column(verticalArrangement = settingsRowGroupArrangement()) {
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_drop_title),
                        subtitle = dropLabel,
                        icon = Symbols.Watch,
                        iconTint = MaterialTheme.colorScheme.tertiary,
                        position = CardPosition.SINGLE,
                    )
                }
            }
        }
    }

    pendingInstall?.let { bytes ->
        AppAlertDialog(
            onDismissRequest = { pendingInstall = null },
            title = { Text(stringResource(R.string.xiaomi_band_section_install)) },
            text = { Text(stringResource(R.string.xiaomi_band_install_warn)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingInstall = null
                        startInstall(bytes)
                    },
                ) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingInstall = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
    if (showMacDialog) {
        var draft by rememberSaveable { mutableStateOf(mac) }
        val bonded = remember { XiaomiBandGadgetbridge.bondedBands(context) }
        AppAlertDialog(
            onDismissRequest = { showMacDialog = false },
            title = { Text(stringResource(R.string.xiaomi_band_mac_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.xiaomi_band_mac_desc),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (bonded.isNotEmpty()) {
                        Text(
                            text = stringResource(R.string.xiaomi_band_mac_pick),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        bonded.forEach { band ->
                            TextButton(
                                onClick = { draft = band.mac },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("${band.name}  ${band.mac}")
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val normalized = XiaomiBandGadgetbridge.normalizeMac(draft)
                        XiaomiBandPushSettings.setBandMac(context, normalized)
                        mac = normalized
                        showMacDialog = false
                    },
                ) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showMacDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
    if (showAuthDialog) {
        var draft by rememberSaveable { mutableStateOf("") }
        AppAlertDialog(
            onDismissRequest = { showAuthDialog = false },
            title = { Text(stringResource(R.string.xiaomi_band_auth_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.xiaomi_band_auth_desc),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val normalized = XiaomiBandWire.normalizeAuthKey(draft)
                        if (normalized.isNotEmpty()) {
                            XiaomiBandPushSettings.setAuthKey(context, normalized)
                            authSaved = true
                        }
                        showAuthDialog = false
                    },
                ) { Text(stringResource(android.R.string.ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showAuthDialog = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

private fun bandLinkText(context: android.content.Context): String = when (XiaomiBandHost.state) {
    XiaomiBandHost.LinkState.READY -> context.getString(R.string.xiaomi_band_link_ready)
    XiaomiBandHost.LinkState.CONNECTING -> context.getString(R.string.xiaomi_band_link_connecting)
    XiaomiBandHost.LinkState.FAILED -> if (XiaomiBandHost.detail == "missing") {
        context.getString(R.string.xiaomi_band_link_missing)
    } else {
        context.getString(R.string.xiaomi_band_link_failed)
    }
    XiaomiBandHost.LinkState.OFF -> context.getString(R.string.xiaomi_band_link_off)
}

private fun batteryText(context: android.content.Context, snap: XiaomiBandHost.BandSnapshot): String {
    val level = snap.battery ?: return context.getString(R.string.xiaomi_band_info_waiting)
    return if (snap.charging == true) {
        context.getString(R.string.xiaomi_band_battery_charging, level)
    } else {
        context.getString(R.string.xiaomi_band_battery_level, level)
    }
}

private fun flagText(
    context: android.content.Context,
    value: Boolean?,
    yes: Int,
    no: Int,
    connected: Boolean,
): String = when (value) {
    true -> context.getString(yes)
    false -> context.getString(no)
    null -> context.getString(
        if (connected) R.string.xiaomi_band_info_missing else R.string.xiaomi_band_info_waiting,
    )
}
