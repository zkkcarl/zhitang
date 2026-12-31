package com.zkcarl.zhitang.ui

/**
 * Single place for Settings-tab navigation strings so the home screen, search index,
 * restricted gate, and MainNavigation do not invent parallel spellings.
 *
 * Share/follow destinations stay in [ShareFollowRoutes]; this object covers the rest.
 */
internal object SettingsRoutes {
    const val HOME = "settings"

    const val RESTRICTED_MODE = "settings/restricted-mode"
    const val RESTRICTED_PIN = "settings/restricted-mode/pin"
    const val LICENSE = "settings/license"
    const val DATA_MANAGEMENT = "settings/data-management"
    const val APP_UPDATES = "settings/app-updates"
    const val DEBUG = "settings/debug"
    const val LAB_SWITCHES = "settings/lab-switches"
    const val SHIZUKU = "settings/shizuku"
    const val CGM_READINESS = "settings/cgm-readiness"

    const val ALERTS = "settings/alerts"
    const val ALERT_HISTORY = "settings/alerts/history"
    const val TALKER = "settings/alerts/talker"

    const val JOURNAL = "settings/journal"
    const val JOURNAL_CALCULATIONS = "settings/journal/calculations"
    const val JOURNAL_ENTRY_TYPES = "settings/journal/entry-types"
    const val JOURNAL_HISTORY = "settings/journal/history"
    const val JOURNAL_FOODS = "settings/journal/foods"
    const val JOURNAL_INSULIN = "settings/journal/insulin"

    const val CALIBRATIONS = "settings/calibrations"
    const val CALIBRATIONS_MODEL_TABLE = "settings/calibrations/model-table"

    const val DISPLAY_COLORS = "settings/display-colors"
    const val DATA_SMOOTHING = "settings/data-smoothing"
    const val PREDICTIVE_SIMULATION = "settings/predictive-simulation"
    const val PREDICTIVE_MODEL_PROFILE = "settings/predictive-simulation/model-profile"
    const val BASAL_PROFILE = "settings/predictive-simulation/basal-profile"
    const val PREDICTIVE_ANALYSIS = "settings/predictive-simulation/analysis"
    const val PREDICTIVE_FORECASTS = "settings/predictive-simulation/analysis/forecasts"
    const val NOTIFICATION_DISPLAY = "settings/notification-display"
    const val FLOATING_DISPLAY = "settings/floating-display"
    const val AOD_DISPLAY = "settings/aod-display"

    const val DEVICES = "settings/devices"
    const val WATCH = "settings/watch"
    const val XIAOMI_BAND = "settings/watch/band"
    /** Legacy alias of [WATCH]; keep for old deep links. */
    const val WEAR_TRANSPORT = "settings/weartransport"
    const val WEAROS_CONFIG = "settings/watch/wearos-config"
    const val GARMIN_STATUS = "settings/watch/garmin-status"
    const val INSULIN_PENS = "settings/insulin-pens"
    const val GLUCOSE_METERS = "settings/glucose-meters"
    const val SENSOR_CONNECTION = "settings/sensor-connection"
    const val OTTAI = "settings/ottai"

    const val TURN_SERVER = "settings/turnserver"
}
