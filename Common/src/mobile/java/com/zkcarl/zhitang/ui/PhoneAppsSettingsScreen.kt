package com.zkcarl.zhitang.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.ui.components.AppScaffold
import com.zkcarl.zhitang.ui.components.settingsRowGroupArrangement
import com.zkcarl.zhitang.ui.components.AppTopBar
import com.zkcarl.zhitang.ui.components.scrollsUnderTopBar
import com.zkcarl.zhitang.ui.components.CardPosition
import com.zkcarl.zhitang.ui.components.RevealSettingsSearchAnchor
import com.zkcarl.zhitang.ui.components.SectionLabel
import com.zkcarl.zhitang.ui.components.SettingsItem
import com.zkcarl.zhitang.ui.components.SettingsSwitchItem
import com.zkcarl.zhitang.ui.viewmodel.DashboardViewModel
import com.zkcarl.zhitang.ui.symbols.Symbols
import com.zkcarl.zhitang.ui.settings.LAB_PHONE_BROADCAST_ADVANCED
import com.zkcarl.zhitang.ui.settings.labFlag

/**
 * Same-phone glucose broadcast formats. Health Connect stays on the Settings tab;
 * Nightscout, Mirror, and the other network destinations live on Share and follow.
 */
@Composable
fun PhoneAppsSettingsScreen(
    navController: NavController,
    viewModel: DashboardViewModel
) {
    val context = LocalContext.current
    val patchedLibreEnabled by viewModel.patchedLibreBroadcastEnabled.collectAsStateWithLifecycle()
    val glucodataBroadcastEnabled by viewModel.glucodataBroadcastEnabled.collectAsStateWithLifecycle()
    val broadcastComputedTrend by viewModel.broadcastComputedTrend.collectAsStateWithLifecycle()
    val broadcastAdvanced = labFlag(context, LAB_PHONE_BROADCAST_ADVANCED)
    val showAppTrend = PhoneAppsSettings.showsAppTrend(
        patchedLibreEnabled, glucodataBroadcastEnabled, broadcastComputedTrend
    )

    val appColor = MaterialTheme.colorScheme.tertiary

    AppScaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.settings_phone_apps_title),
                onNavigateBack = { navController.popBackStack() },
            )
        }
    ) { padding ->
        val listState = rememberLazyListState().scrollsUnderTopBar()
        RevealSettingsSearchAnchor(
            listState,
            setOfNotNull(
                SettingsSearchAnchors.PATCHED_LIBRE.takeIf { broadcastAdvanced },
                SettingsSearchAnchors.GLUCODATA,
                SettingsSearchAnchors.APP_TREND.takeIf { showAppTrend },
            )
        )
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp)
        ) {
            item(key = "apps") {
                Column(verticalArrangement = settingsRowGroupArrangement()) {
                    if (broadcastAdvanced) {
                        SettingsSwitchItem(
                            title = stringResource(R.string.settings_patched_libre_title),
                            subtitle = stringResource(R.string.settings_patched_libre_desc),
                            checked = patchedLibreEnabled,
                            icon = Symbols.Share,
                            iconTint = appColor,
                            position = CardPosition.TOP,
                            searchAnchor = SettingsSearchAnchors.PATCHED_LIBRE,
                            onCheckedChange = { viewModel.togglePatchedLibreBroadcast(it) }
                        )
                    } else {
                        SettingsItem(
                            title = stringResource(R.string.settings_patched_libre_title),
                            subtitle = stringResource(R.string.settings_patched_libre_lab_hint),
                            icon = Symbols.Share,
                            iconTint = appColor,
                            position = CardPosition.TOP,
                            searchAnchor = SettingsSearchAnchors.PATCHED_LIBRE,
                            onClick = { navController.navigate(SettingsRoutes.LAB_SWITCHES) },
                        )
                    }
                    SettingsSwitchItem(
                        title = stringResource(R.string.settings_glucodata_title),
                        subtitle = stringResource(R.string.settings_glucodata_desc),
                        checked = glucodataBroadcastEnabled,
                        icon = Symbols.SendFilled,
                        iconTint = appColor,
                        position = CardPosition.BOTTOM,
                        searchAnchor = SettingsSearchAnchors.GLUCODATA,
                        onCheckedChange = { viewModel.toggleGlucodataBroadcast(it) }
                    )
                }
            }

            if (showAppTrend) {
                item(key = "options_label") {
                    SectionLabel(stringResource(R.string.settings_broadcast_options))
                }
                item(key = "options") {
                    Column(verticalArrangement = settingsRowGroupArrangement()) {
                        SettingsSwitchItem(
                            title = stringResource(R.string.settings_app_trend_title),
                            subtitle = stringResource(R.string.settings_app_trend_desc),
                            checked = broadcastComputedTrend,
                            icon = Symbols.TrendingUp,
                            iconTint = appColor,
                            position = CardPosition.SINGLE,
                            searchAnchor = SettingsSearchAnchors.APP_TREND,
                            onCheckedChange = { viewModel.setBroadcastComputedTrend(it) }
                        )
                    }
                }
            }
        }
    }
}