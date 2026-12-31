package com.zkcarl.zhitang.ui

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.RestrictedModeConfig
import com.zkcarl.zhitang.ui.symbols.Symbols

/** Top-level groups on the Settings tab (and the restricted subset). */
internal enum class SettingsHomeSection {
    GENERAL,
    CORE,
    DISPLAY,
    SHARING,
    DEVICES,
    MORE,
}

/**
 * Which restricted-mode admin switch opens this row. [NONE] means the row is only
 * available in full mode (or is an action dialog on the home screen).
 */
internal enum class SettingsRestrictedGate {
    NONE,
    ALWAYS,
    ALARMS,
    VOICE,
    DISPLAY,
    READINESS,
}

/**
 * Declarative metadata for a Settings-home destination. Dynamic subtitles and master
 * switches stay in the screen; this carries what restricted mode, search, and routing
 * share so a new row is not wired three times by hand.
 */
internal data class SettingsHomeRowSpec(
    val id: String,
    val section: SettingsHomeSection,
    @StringRes val title: Int,
    @StringRes val staticSubtitle: Int? = null,
    val icon: ImageVector,
    val tone: SettingsSearchTone,
    val route: String? = null,
    val action: SettingsSearchAction? = null,
    val restrictedGate: SettingsRestrictedGate = SettingsRestrictedGate.NONE,
    val searchKeywords: List<Int> = emptyList(),
    val searchTerms: List<String> = emptyList(),
    /** Omit from auto search when a richer hand-written entry already covers the row. */
    val searchable: Boolean = true,
    /** Shown on the full Settings tab. Restricted-only rows (e.g. voice) set this false. */
    val onHome: Boolean = true,
    /** Home row only while an Ottai driver UI is enabled. */
    val needsOttai: Boolean = false,
)

internal object SettingsHomeCatalog {

    private val P = SettingsSearchTone.PRIMARY
    private val S = SettingsSearchTone.SECONDARY
    private val T = SettingsSearchTone.TERTIARY
    private val N = SettingsSearchTone.NEUTRAL
    private val E = SettingsSearchTone.ERROR

    /**
     * Destinations that appear on the Settings tab or its restricted surface.
     * Order within a section matches the home screen top-to-bottom order.
     */
    val rows: List<SettingsHomeRowSpec> = listOf(
        // General — dialogs on the home screen
        SettingsHomeRowSpec(
            id = "unit",
            section = SettingsHomeSection.GENERAL,
            title = R.string.settings_unit_title,
            icon = Symbols.Straighten,
            tone = P,
            action = SettingsSearchAction.UNIT,
            restrictedGate = SettingsRestrictedGate.NONE,
            searchTerms = listOf("mg/dL", "mmol/L", "decimal", "小数"),
            searchable = false, // richer entry already in SettingsSearchIndex
        ),
        SettingsHomeRowSpec(
            id = "theme",
            section = SettingsHomeSection.GENERAL,
            title = R.string.theme_title,
            icon = Symbols.DarkMode,
            tone = P,
            action = SettingsSearchAction.THEME,
            restrictedGate = SettingsRestrictedGate.ALWAYS,
            searchKeywords = listOf(R.string.theme_light, R.string.theme_dark),
            searchable = false,
        ),
        SettingsHomeRowSpec(
            id = "language",
            section = SettingsHomeSection.GENERAL,
            title = R.string.languagename,
            icon = Symbols.Language,
            tone = P,
            action = SettingsSearchAction.LANGUAGE,
            restrictedGate = SettingsRestrictedGate.ALWAYS,
            searchable = false,
        ),

        // Core
        SettingsHomeRowSpec(
            id = "alerts",
            section = SettingsHomeSection.CORE,
            title = R.string.glucose_alerts_title,
            staticSubtitle = R.string.settings_alerts_desc,
            icon = Symbols.AddAlert,
            tone = E,
            route = SettingsRoutes.ALERTS,
            restrictedGate = SettingsRestrictedGate.ALARMS,
            searchKeywords = listOf(R.string.settings_alerts_desc),
            searchable = false,
        ),
        SettingsHomeRowSpec(
            id = "voice",
            section = SettingsHomeSection.CORE,
            title = R.string.talker,
            staticSubtitle = R.string.speakglucose,
            icon = Symbols.VolumeUpFilled,
            tone = E,
            route = SettingsRoutes.TALKER,
            restrictedGate = SettingsRestrictedGate.VOICE,
            searchKeywords = listOf(R.string.speakglucose, R.string.speakalarms),
            searchable = false,
            onHome = false, // lives under Alerts on the full Settings tab
        ),
        SettingsHomeRowSpec(
            id = "calibration",
            section = SettingsHomeSection.CORE,
            title = R.string.settings_calibration_title,
            icon = Symbols.WaterDrop,
            tone = P,
            route = SettingsRoutes.CALIBRATIONS,
            searchTerms = listOf("fingerstick"),
            searchable = false,
        ),
        SettingsHomeRowSpec(
            id = "freeze",
            section = SettingsHomeSection.CORE,
            title = R.string.freeze_displayed_values,
            icon = Symbols.Lock,
            tone = P,
            action = SettingsSearchAction.KEEP_DISPLAYED_VALUES,
            searchable = false,
        ),
        SettingsHomeRowSpec(
            id = "journal",
            section = SettingsHomeSection.CORE,
            title = R.string.journal_title,
            staticSubtitle = R.string.settings_journal_desc,
            icon = Symbols.EditNoteFilled,
            tone = P,
            route = SettingsRoutes.JOURNAL,
            searchable = false,
        ),
        SettingsHomeRowSpec(
            id = "smoothing",
            section = SettingsHomeSection.CORE,
            title = R.string.graph_smoothing_title,
            icon = Symbols.TrendingUp,
            tone = S,
            route = SettingsRoutes.DATA_SMOOTHING,
            searchable = false,
        ),

        // Display
        SettingsHomeRowSpec(
            id = "dashboard_charts",
            section = SettingsHomeSection.DISPLAY,
            title = R.string.settings_dashboard_charts_title,
            staticSubtitle = R.string.settings_dashboard_charts_desc,
            icon = Symbols.Palette,
            tone = S,
            route = SettingsRoutes.DISPLAY_COLORS,
            restrictedGate = SettingsRestrictedGate.DISPLAY,
            searchable = false,
        ),
        SettingsHomeRowSpec(
            id = "prediction",
            section = SettingsHomeSection.DISPLAY,
            title = R.string.predictive_simulation_title,
            staticSubtitle = R.string.settings_prediction_desc,
            icon = Symbols.ShowChart,
            tone = S,
            route = SettingsRoutes.PREDICTIVE_SIMULATION,
            searchable = false,
        ),
        SettingsHomeRowSpec(
            id = "notification",
            section = SettingsHomeSection.DISPLAY,
            title = R.string.notification_settings_title,
            staticSubtitle = R.string.notification_settings_subtitle,
            icon = Symbols.ClearAll,
            tone = S,
            route = SettingsRoutes.NOTIFICATION_DISPLAY,
            restrictedGate = SettingsRestrictedGate.DISPLAY,
            searchable = false,
        ),
        SettingsHomeRowSpec(
            id = "floating",
            section = SettingsHomeSection.DISPLAY,
            title = R.string.floatglucose,
            staticSubtitle = R.string.settings_floating_desc,
            icon = Symbols.PictureInPictureFilled,
            tone = S,
            route = SettingsRoutes.FLOATING_DISPLAY,
            restrictedGate = SettingsRestrictedGate.DISPLAY,
            searchable = false,
        ),
        SettingsHomeRowSpec(
            id = "lock_screen",
            section = SettingsHomeSection.DISPLAY,
            title = R.string.settings_lock_screen_title,
            staticSubtitle = R.string.settings_lock_screen_desc,
            icon = Symbols.ScreenLockPortraitFilled,
            tone = S,
            route = SettingsRoutes.AOD_DISPLAY,
            restrictedGate = SettingsRestrictedGate.DISPLAY,
            searchable = false,
        ),

        // Sharing — Glucy home rows and order, then the follow sources this app already had.
        SettingsHomeRowSpec(
            id = "phone_apps",
            section = SettingsHomeSection.SHARING,
            title = R.string.settings_phone_apps_title,
            staticSubtitle = R.string.settings_phone_apps_none,
            icon = Symbols.PhoneAndroidFilled,
            tone = T,
            route = ShareFollowRoutes.PHONE_APPS,
            searchable = false,
        ),
        SettingsHomeRowSpec(
            id = "health_connect",
            section = SettingsHomeSection.SHARING,
            title = R.string.health_connect_title,
            staticSubtitle = R.string.settings_health_connect_desc,
            icon = Symbols.HealthAndSafetyFilled,
            tone = T,
            route = ShareFollowRoutes.HEALTH_CONNECT,
            searchable = false,
        ),
        SettingsHomeRowSpec(
            id = "share_follow",
            section = SettingsHomeSection.SHARING,
            title = R.string.share_and_follow_title,
            staticSubtitle = R.string.share_and_follow_desc,
            icon = Symbols.Share,
            tone = T,
            route = ShareFollowRoutes.HUB,
            searchKeywords = listOf(R.string.share_and_follow_desc),
            searchTerms = listOf("Nightscout", "LibreView", "Dexcom", "Clarity", "follower", "webhook"),
        ),
        SettingsHomeRowSpec(
            id = "nightscout",
            section = SettingsHomeSection.SHARING,
            title = R.string.nightscout_settings_title,
            staticSubtitle = R.string.nightscout_desc,
            icon = Symbols.CloudUploadFilled,
            tone = T,
            route = ShareFollowRoutes.NIGHTSCOUT,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "libreview",
            section = SettingsHomeSection.SHARING,
            title = R.string.libreview_config,
            staticSubtitle = R.string.libreview_desc,
            icon = Symbols.CloudFilled,
            tone = T,
            route = ShareFollowRoutes.LIBREVIEW,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "dexcom_share",
            section = SettingsHomeSection.SHARING,
            title = R.string.dexcom_share_title,
            staticSubtitle = R.string.dexcom_share_desc,
            icon = Symbols.CloudUploadFilled,
            tone = T,
            route = ShareFollowRoutes.DEXCOM_SHARE,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "clarity",
            section = SettingsHomeSection.SHARING,
            title = R.string.clarity_title,
            staticSubtitle = R.string.clarity_desc,
            icon = Symbols.CloudUploadFilled,
            tone = T,
            route = ShareFollowRoutes.CLARITY,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "mq_account",
            section = SettingsHomeSection.SHARING,
            title = R.string.mq_account_title,
            staticSubtitle = R.string.settings_mq_account_desc,
            icon = Symbols.AccountCircleFilled,
            tone = T,
            route = ShareFollowRoutes.MQ_ACCOUNT,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "mirror",
            section = SettingsHomeSection.SHARING,
            title = R.string.mirror,
            staticSubtitle = R.string.settings_mirror_desc,
            icon = Symbols.DevicesFilled,
            tone = T,
            route = ShareFollowRoutes.MIRROR,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "webserver",
            section = SettingsHomeSection.SHARING,
            title = R.string.webserver,
            staticSubtitle = R.string.settings_webserver_desc,
            icon = Symbols.DnsFilled,
            tone = T,
            route = ShareFollowRoutes.WEB_SERVER,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "outbound_api",
            section = SettingsHomeSection.SHARING,
            title = R.string.outbound_api_title,
            staticSubtitle = R.string.outbound_api_desc,
            icon = Symbols.WebhookFilled,
            tone = T,
            route = ShareFollowRoutes.OUTBOUND_API,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "mq_follower",
            section = SettingsHomeSection.SHARING,
            title = R.string.mq_follower_settings_title,
            staticSubtitle = R.string.mq_follower_settings_subtitle,
            icon = Symbols.PersonAddFilled,
            tone = T,
            route = ShareFollowRoutes.MQ_FOLLOWER,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "api_source",
            section = SettingsHomeSection.SHARING,
            title = R.string.api_source_title,
            staticSubtitle = R.string.api_source_desc,
            icon = Symbols.ApiFilled,
            tone = T,
            route = ShareFollowRoutes.API_SOURCE,
            searchable = false,
            onHome = false,
        ),

        // Devices
        SettingsHomeRowSpec(
            id = "devices",
            section = SettingsHomeSection.DEVICES,
            title = R.string.settings_devices_hub_title,
            staticSubtitle = R.string.settings_devices_hub_desc,
            icon = Symbols.DevicesFilled,
            tone = P,
            route = SettingsRoutes.DEVICES,
            searchKeywords = listOf(R.string.settings_devices_hub_desc),
            searchTerms = listOf("watch", "Wear OS", "Garmin", "Xiaomi", "pen", "meter", "Libre 3"),
        ),
        SettingsHomeRowSpec(
            id = "watch",
            section = SettingsHomeSection.DEVICES,
            title = R.string.watches,
            staticSubtitle = R.string.settings_watch_desc,
            icon = Symbols.Watch,
            tone = P,
            route = SettingsRoutes.WATCH,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "xiaomi_band",
            section = SettingsHomeSection.DEVICES,
            title = R.string.xiaomi_band_page_title,
            staticSubtitle = R.string.xiaomi_band_page_desc,
            icon = Symbols.Watch,
            tone = P,
            route = SettingsRoutes.XIAOMI_BAND,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "insulin_pens",
            section = SettingsHomeSection.DEVICES,
            title = R.string.insulin_pens_title,
            staticSubtitle = R.string.insulin_pens_desc,
            icon = Symbols.Vaccines,
            tone = P,
            route = SettingsRoutes.INSULIN_PENS,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "meters",
            section = SettingsHomeSection.DEVICES,
            title = R.string.meterlist,
            staticSubtitle = R.string.glucose_meters_desc,
            icon = Symbols.Bloodtype,
            tone = P,
            route = SettingsRoutes.GLUCOSE_METERS,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "libre3",
            section = SettingsHomeSection.DEVICES,
            title = R.string.libre3_managed_title,
            staticSubtitle = R.string.libre3_managed_settings_desc,
            icon = Symbols.NfcFilled,
            tone = P,
            route = ShareFollowRoutes.LIBRE3,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "ottai",
            section = SettingsHomeSection.DEVICES,
            title = R.string.ottai_setup_title,
            staticSubtitle = R.string.settings_ottai_desc,
            icon = Symbols.SensorsFilled,
            tone = P,
            route = SettingsRoutes.OTTAI,
            searchable = false,
            onHome = false,
            needsOttai = true,
        ),
        SettingsHomeRowSpec(
            id = "sensor_connection",
            section = SettingsHomeSection.DEVICES,
            title = R.string.settings_sensor_connection_title,
            staticSubtitle = R.string.settings_sensor_connection_desc,
            icon = Symbols.Bluetooth,
            tone = P,
            route = SettingsRoutes.SENSOR_CONNECTION,
            searchable = false,
            onHome = false,
        ),
        SettingsHomeRowSpec(
            id = "readiness",
            section = SettingsHomeSection.DEVICES,
            title = R.string.cgm_readiness_title,
            staticSubtitle = R.string.cgm_readiness_settings_desc,
            icon = Symbols.Security,
            tone = P,
            route = SettingsRoutes.CGM_READINESS,
            restrictedGate = SettingsRestrictedGate.READINESS,
            searchable = false,
            onHome = false,
        ),

        // More
        SettingsHomeRowSpec(
            id = "data_management",
            section = SettingsHomeSection.MORE,
            title = R.string.settings_data_management_title,
            staticSubtitle = R.string.settings_data_management_desc,
            icon = Symbols.FolderOpen,
            tone = N,
            route = SettingsRoutes.DATA_MANAGEMENT,
            searchable = false,
        ),
    )

    fun rowsIn(section: SettingsHomeSection): List<SettingsHomeRowSpec> =
        rows.filter { it.section == section }

    /** Home-tab rows for [section], optionally including Ottai. */
    fun homeRows(section: SettingsHomeSection, showOttai: Boolean): List<SettingsHomeRowSpec> =
        rowsIn(section).filter { it.onHome && (!it.needsOttai || showOttai) }

    val homeSections: List<SettingsHomeSection> = listOf(
        SettingsHomeSection.GENERAL,
        SettingsHomeSection.CORE,
        SettingsHomeSection.DISPLAY,
        SettingsHomeSection.SHARING,
        SettingsHomeSection.DEVICES,
        SettingsHomeSection.MORE,
    )

    /** Rows the restricted Settings tab may show, in catalog order. */
    fun restrictedRows(config: RestrictedModeConfig): List<SettingsHomeRowSpec> = rows.filter { row ->
        when (row.restrictedGate) {
            SettingsRestrictedGate.ALWAYS -> true
            SettingsRestrictedGate.ALARMS -> config.allowAlarmSettings
            SettingsRestrictedGate.VOICE -> config.allowVoiceSettings
            SettingsRestrictedGate.DISPLAY -> config.allowDisplaySettings
            SettingsRestrictedGate.READINESS -> true
            SettingsRestrictedGate.NONE -> false
        }
    }

    fun sectionPath(section: SettingsHomeSection): List<Int> = when (section) {
        SettingsHomeSection.GENERAL -> listOf(R.string.settings_section_general)
        SettingsHomeSection.CORE -> listOf(R.string.settings_section_core)
        SettingsHomeSection.DISPLAY -> listOf(R.string.settings_section_display)
        SettingsHomeSection.SHARING -> listOf(R.string.settings_section_sharing)
        SettingsHomeSection.DEVICES -> listOf(R.string.settings_section_devices)
        SettingsHomeSection.MORE -> listOf(R.string.settings_data_management_title)
    }

    /** Home-level search entries derived from the catalog (skips [SettingsHomeRowSpec.searchable] false). */
    fun searchEntries(): List<SettingsSearchEntry> = rows
        .filter { it.searchable && (it.route != null || it.action != null) }
        .map { row ->
            SettingsSearchEntry(
                title = row.title,
                path = sectionPath(row.section),
                icon = row.icon,
                tone = row.tone,
                target = when {
                    row.route != null -> SettingsSearchTarget.Route(row.route)
                    row.action != null -> SettingsSearchTarget.Action(row.action)
                    else -> error("SettingsHomeRowSpec ${row.id} needs a route or action")
                },
                keywords = row.searchKeywords + listOfNotNull(row.staticSubtitle),
                terms = row.searchTerms,
            )
        }
}
