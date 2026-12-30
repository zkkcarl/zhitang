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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.ui.components.AppScaffold
import com.zkcarl.zhitang.ui.components.AppTopBar
import com.zkcarl.zhitang.ui.components.CardPosition
import com.zkcarl.zhitang.ui.components.RevealSettingsSearchAnchor
import com.zkcarl.zhitang.ui.components.SettingsSwitchItem
import com.zkcarl.zhitang.ui.components.scrollsUnderTopBar
import com.zkcarl.zhitang.ui.components.settingsRowGroupArrangement
import com.zkcarl.zhitang.ui.symbols.Symbols
import com.zkcarl.zhitang.ui.util.findActivity

/**
 * Health Connect lives on the Settings tab, the same way Glucy splits it out of
 * "Apps on this phone". Glucose export is the integration this app currently has.
 */
@Composable
fun HealthConnectSettingsScreen(navController: NavController) {
    val context = LocalContext.current
    var healthConnectEnabled by remember { mutableStateOf(PhoneAppsSettings.healthConnectEnabled()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                healthConnectEnabled = PhoneAppsSettings.healthConnectEnabled()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val sharingColor = MaterialTheme.colorScheme.tertiary

    AppScaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            AppTopBar(
                title = stringResource(R.string.health_connect_title),
                onNavigateBack = { navController.popBackStack() },
            )
        }
    ) { padding ->
        val listState = rememberLazyListState().scrollsUnderTopBar()
        RevealSettingsSearchAnchor(listState, setOf(SettingsSearchAnchors.HEALTH_CONNECT))
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp)
        ) {
            item(key = "health_connect") {
                Column(verticalArrangement = settingsRowGroupArrangement()) {
                    SettingsSwitchItem(
                        title = stringResource(R.string.health_connect_title),
                        subtitle = stringResource(R.string.settings_health_connect_desc),
                        checked = healthConnectEnabled,
                        icon = Symbols.HealthAndSafetyFilled,
                        iconTint = sharingColor,
                        position = CardPosition.SINGLE,
                        searchAnchor = SettingsSearchAnchors.HEALTH_CONNECT,
                        onCheckedChange = { enabled ->
                            PhoneAppsSettings.setHealthConnectEnabled(context.findActivity(), enabled)
                            healthConnectEnabled = enabled
                        }
                    )
                }
            }
        }
    }
}
