@file:OptIn(ExperimentalMaterial3Api::class)

package com.zkcarl.zhitang.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.drivers.nightscout.NightscoutModePreference
import com.zkcarl.zhitang.ui.components.AppScaffold
import com.zkcarl.zhitang.ui.components.settingsRowGroupArrangement
import com.zkcarl.zhitang.ui.components.AppTopBar
import com.zkcarl.zhitang.ui.components.CardPosition
import com.zkcarl.zhitang.ui.components.SectionLabel
import com.zkcarl.zhitang.ui.components.SettingsItem
import com.zkcarl.zhitang.ui.components.scrollsUnderTopBar
import com.zkcarl.zhitang.ui.symbols.Symbols

private data class HubNavEntry(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
    val route: String,
    val key: String = route,
)

/**
 * Hub for outbound uploads and follower sources.
 *
 * Outbound = this phone pushes glucose elsewhere.
 * Follow = this phone pulls glucose in as a read-only source.
 * Individual screens keep dedicated routes for search and deep links.
 */
@Composable
fun ShareAndFollowSettingsScreen(
    navController: NavController,
    initialTab: Int = 0,
) {
    val context = LocalContext.current
    val sensorStatusRevision by com.zkcarl.zhitang.UiRefreshBus.revision.collectAsStateWithLifecycle()
    var selectedTab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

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

    val cloudEntries = remember(showDexcomShare, showMqAccount, showLibreView, showClarity) {
        buildList {
            add(
                HubNavEntry(
                    R.string.nightscout_upload_title,
                    R.string.nightscout_upload_hub_desc,
                    Symbols.CloudUpload,
                    ShareFollowRoutes.nightscout(NightscoutModePreference.Mode.UPLOAD),
                    key = "outbound-nightscout",
                )
            )
            if (showDexcomShare) {
                add(
                    HubNavEntry(
                        R.string.dexcom_share_title,
                        R.string.dexcom_share_desc,
                        Symbols.CloudUpload,
                        ShareFollowRoutes.DEXCOM_SHARE,
                    )
                )
            }
            if (showClarity) {
                add(
                    HubNavEntry(
                        R.string.clarity_title,
                        R.string.clarity_desc,
                        Symbols.CloudUpload,
                        ShareFollowRoutes.CLARITY,
                    )
                )
            }
            if (showMqAccount) {
                add(
                    HubNavEntry(
                        R.string.mq_account_title,
                        R.string.settings_mq_account_desc,
                        Symbols.AccountCircleFilled,
                        ShareFollowRoutes.MQ_ACCOUNT,
                    )
                )
            }
            if (showLibreView) {
                add(
                    HubNavEntry(
                        R.string.libreview_config,
                        R.string.libreview_hub_desc,
                        Symbols.Cloud,
                        ShareFollowRoutes.LIBREVIEW,
                    )
                )
            }
        }
    }

    val localEntries = remember {
        listOf(
            HubNavEntry(
                R.string.outbound_api_title,
                R.string.outbound_api_desc,
                Symbols.WebhookFilled,
                ShareFollowRoutes.OUTBOUND_API,
            ),
            HubNavEntry(
                R.string.webserver,
                R.string.settings_webserver_desc,
                Symbols.Dns,
                ShareFollowRoutes.WEB_SERVER,
            ),
        )
    }

    val followEntries = remember {
        listOf(
            HubNavEntry(
                R.string.family_follow_title,
                R.string.settings_mirror_desc,
                Symbols.Devices,
                ShareFollowRoutes.MIRROR,
            ),
            HubNavEntry(
                R.string.mq_follower_settings_title,
                R.string.mq_follower_settings_subtitle,
                Symbols.PersonAddFilled,
                ShareFollowRoutes.MQ_FOLLOWER,
            ),
            HubNavEntry(
                R.string.nightscout_follow_title,
                R.string.nightscout_follow_desc,
                Symbols.CloudDownloadFilled,
                ShareFollowRoutes.nightscout(NightscoutModePreference.Mode.FOLLOW),
                key = "follow-nightscout",
            ),
            HubNavEntry(
                R.string.api_source_title,
                R.string.api_source_desc,
                Symbols.ApiFilled,
                ShareFollowRoutes.API_SOURCE,
            ),
        )
    }

    AppScaffold(
        contentWindowInsets = WindowInsets(0.dp),
        topBar = {
            Column {
                AppTopBar(
                    title = stringResource(R.string.share_and_follow_title),
                    onNavigateBack = { navController.popBackStack() },
                )
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(stringResource(R.string.share_and_follow_outbound_tab)) },
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(stringResource(R.string.share_and_follow_follow_tab)) },
                    )
                }
            }
        },
    ) { padding ->
        val listState = rememberLazyListState().scrollsUnderTopBar()
        val sharingColor = MaterialTheme.colorScheme.tertiary
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            if (selectedTab == 0) {
                item(key = "on_phone_label") {
                    SectionLabel(stringResource(R.string.share_and_follow_on_phone_section), topPadding = 8.dp)
                }
                item(key = "on_phone") {
                    val showHealthConnect = PhoneAppsSettings.healthConnectSupported
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = settingsRowGroupArrangement(),
                    ) {
                        SettingsItem(
                            title = stringResource(R.string.settings_phone_apps_title),
                            subtitle = stringResource(R.string.settings_phone_apps_desc),
                            icon = Symbols.PhoneAndroidFilled,
                            iconTint = sharingColor,
                            position = if (showHealthConnect) CardPosition.TOP else CardPosition.SINGLE,
                            onClick = { navController.navigate(ShareFollowRoutes.PHONE_APPS) },
                        )
                        if (showHealthConnect) {
                            SettingsItem(
                                title = stringResource(R.string.health_connect_title),
                                subtitle = stringResource(R.string.settings_health_connect_desc),
                                icon = Symbols.HealthAndSafetyFilled,
                                iconTint = sharingColor,
                                position = CardPosition.BOTTOM,
                                onClick = { navController.navigate(ShareFollowRoutes.HEALTH_CONNECT) },
                            )
                        }
                    }
                }
                item(key = "cloud_label") {
                    SectionLabel(stringResource(R.string.share_and_follow_cloud_section))
                }
                item(key = "cloud") {
                    HubNavGroup(cloudEntries, sharingColor, navController)
                }
                item(key = "local_label") {
                    SectionLabel(stringResource(R.string.share_and_follow_local_section))
                }
                item(key = "local") {
                    HubNavGroup(localEntries, sharingColor, navController)
                }
            } else {
                item(key = "follow") {
                    HubNavGroup(followEntries, sharingColor, navController)
                }
            }
        }
    }
}

@Composable
private fun HubNavGroup(
    entries: List<HubNavEntry>,
    sharingColor: androidx.compose.ui.graphics.Color,
    navController: NavController,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = settingsRowGroupArrangement(),
    ) {
        entries.forEachIndexed { index, entry ->
            val position = when {
                entries.size == 1 -> CardPosition.SINGLE
                index == 0 -> CardPosition.TOP
                index == entries.lastIndex -> CardPosition.BOTTOM
                else -> CardPosition.MIDDLE
            }
            SettingsItem(
                title = stringResource(entry.titleRes),
                subtitle = stringResource(entry.subtitleRes),
                icon = entry.icon,
                iconTint = sharingColor,
                position = position,
                onClick = { navController.navigate(entry.route) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
