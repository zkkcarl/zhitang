package com.zkcarl.zhitang.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.SensorBluetooth
import com.zkcarl.zhitang.ui.components.AppScaffold
import com.zkcarl.zhitang.ui.components.AppTopBar
import com.zkcarl.zhitang.ui.components.CardPosition
import com.zkcarl.zhitang.ui.components.SectionLabel
import com.zkcarl.zhitang.ui.components.SettingsItem
import com.zkcarl.zhitang.ui.components.scrollsUnderTopBar
import com.zkcarl.zhitang.ui.components.settingsRowGroupArrangement
import com.zkcarl.zhitang.ui.symbols.Symbols

/**
 * Hub for watches, pens, meters, and sensor extras.
 * Individual screens keep dedicated routes for search and deep links.
 */
@Composable
fun DevicesSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    val showLibre3 = rememberLibre3SettingsAvailable(context)
    val showOttai = remember {
        SensorBluetooth.mygatts().any { callback ->
            (callback as? com.zkcarl.zhitang.drivers.ottai.OttaiDriver)?.isUiEnabled() == true
        }
    }
    val deviceColor = MaterialTheme.colorScheme.primary

    AppScaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.settings_devices_hub_title),
                onNavigateBack = { navController.popBackStack() },
            )
        },
    ) { padding ->
        val listState = rememberLazyListState().scrollsUnderTopBar()
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            item(key = "wear_label") {
                SectionLabel(stringResource(R.string.settings_devices_wear_section), topPadding = 8.dp)
            }
            item(key = "wear") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = settingsRowGroupArrangement(),
                ) {
                    SettingsItem(
                        title = stringResource(R.string.watches),
                        subtitle = stringResource(R.string.settings_watch_desc),
                        icon = Symbols.Watch,
                        iconTint = deviceColor,
                        position = CardPosition.TOP,
                        onClick = { navController.navigate(SettingsRoutes.WATCH) },
                    )
                    SettingsItem(
                        title = stringResource(R.string.xiaomi_band_page_title),
                        subtitle = stringResource(R.string.xiaomi_band_page_desc),
                        icon = Symbols.Watch,
                        iconTint = deviceColor,
                        position = CardPosition.BOTTOM,
                        onClick = { navController.navigate(SettingsRoutes.XIAOMI_BAND) },
                    )
                }
            }
            item(key = "care_label") {
                SectionLabel(stringResource(R.string.settings_devices_care_section))
            }
            item(key = "care") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = settingsRowGroupArrangement(),
                ) {
                    SettingsItem(
                        title = stringResource(R.string.insulin_pens_title),
                        subtitle = stringResource(R.string.insulin_pens_desc),
                        icon = Symbols.Vaccines,
                        iconTint = deviceColor,
                        position = CardPosition.TOP,
                        onClick = { navController.navigate(SettingsRoutes.INSULIN_PENS) },
                    )
                    SettingsItem(
                        title = stringResource(R.string.meterlist),
                        subtitle = stringResource(R.string.glucose_meters_desc),
                        icon = Symbols.Bloodtype,
                        iconTint = deviceColor,
                        position = CardPosition.BOTTOM,
                        onClick = { navController.navigate(SettingsRoutes.GLUCOSE_METERS) },
                    )
                }
            }
            item(key = "sensor_label") {
                SectionLabel(stringResource(R.string.settings_devices_sensor_section))
            }
            item(key = "sensor") {
                val sensorRows = buildList {
                    if (showLibre3) add("libre3")
                    if (showOttai) add("ottai")
                    add("connection")
                    add("readiness")
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = settingsRowGroupArrangement(),
                ) {
                    sensorRows.forEachIndexed { index, id ->
                        val position = when {
                            sensorRows.size == 1 -> CardPosition.SINGLE
                            index == 0 -> CardPosition.TOP
                            index == sensorRows.lastIndex -> CardPosition.BOTTOM
                            else -> CardPosition.MIDDLE
                        }
                        when (id) {
                            "libre3" -> SettingsItem(
                                title = stringResource(R.string.libre3_managed_title),
                                subtitle = stringResource(R.string.libre3_managed_settings_desc),
                                icon = Symbols.NfcFilled,
                                iconTint = deviceColor,
                                position = position,
                                onClick = { navController.navigate(ShareFollowRoutes.LIBRE3) },
                            )
                            "ottai" -> SettingsItem(
                                title = stringResource(R.string.ottai_setup_title),
                                subtitle = stringResource(R.string.settings_ottai_desc),
                                icon = Symbols.SensorsFilled,
                                iconTint = deviceColor,
                                position = position,
                                onClick = { navController.navigate(SettingsRoutes.OTTAI) },
                            )
                            "connection" -> SettingsItem(
                                title = stringResource(R.string.settings_sensor_connection_title),
                                subtitle = stringResource(R.string.settings_sensor_connection_desc),
                                icon = Symbols.Bluetooth,
                                iconTint = deviceColor,
                                position = position,
                                onClick = { navController.navigate(SettingsRoutes.SENSOR_CONNECTION) },
                            )
                            else -> SettingsItem(
                                title = stringResource(R.string.cgm_readiness_title),
                                subtitle = stringResource(R.string.cgm_readiness_settings_desc),
                                icon = Symbols.Security,
                                iconTint = deviceColor,
                                position = position,
                                onClick = { navController.navigate(SettingsRoutes.CGM_READINESS) },
                            )
                        }
                    }
                }
            }
        }
    }
}
