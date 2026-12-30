package com.zkcarl.zhitang.ui

import android.app.Activity
import android.content.Context
import android.os.Build
import com.zkcarl.zhitang.HealthConnectActivitySync
import com.zkcarl.zhitang.HealthConnectStatus
import com.zkcarl.zhitang.HealthConnection
import com.zkcarl.zhitang.MainActivity
import com.zkcarl.zhitang.Natives
import com.zkcarl.zhitang.OutboundApiSettings
import com.zkcarl.zhitang.SensorBluetooth
import com.zkcarl.zhitang.alerts.SensorHandoverRuntime

/**
 * Native and preference reads behind the "Apps on this phone" screen, kept out of the
 * composable file (see ArchitectureGateTests).
 */
internal object PhoneAppsSettings {
    val healthConnectSupported: Boolean
        get() = HealthConnectSettings.isSupported

    fun healthConnectEnabled(): Boolean = healthConnectSupported && Natives.gethealthConnect()

    fun setHealthConnectEnabled(activity: Activity?, enabled: Boolean) {
        Natives.sethealthConnect(enabled)
        if (enabled) {
            MainActivity.tryHealth = 5
            (activity as? MainActivity)?.let(HealthConnection::init)
        } else {
            MainActivity.tryHealth = 0
            HealthConnection.stop()
        }
    }

    /** Consumers of the exchange payload that live outside the phone-apps screen. */
    fun hasOtherTrendConsumer(): Boolean =
        OutboundApiSettings.isEnabled() || Natives.getgadgetbridge()

    /**
     * The computed trend only ever reaches an ExchangeGlucosePayload consumer, so the row is
     * noise until one of them is on. Stays visible while the setting itself is enabled,
     * otherwise turning the last consumer off would strand it out of reach.
     */
    fun showsAppTrend(
        patchedLibreEnabled: Boolean,
        glucodataEnabled: Boolean,
        computedTrend: Boolean,
        otherConsumer: Boolean = hasOtherTrendConsumer(),
    ): Boolean =
        computedTrend || patchedLibreEnabled || glucodataEnabled || otherConsumer

    fun webServerEnabled(): Boolean = Natives.getusexdripwebserver()

    fun setWebServerEnabled(enabled: Boolean) {
        Natives.setusexdripwebserver(enabled)
    }
}

/** Native and preference state behind the "Connection and handover" screen. */
internal object SensorConnectionSettings {
    private fun prefs(context: Context) =
        context.getSharedPreferences("com.zkcarl.zhitang_preferences", Context.MODE_PRIVATE)

    fun handoverEnabled(context: Context): Boolean =
        prefs(context).getBoolean(SensorHandoverRuntime.PREF_ENABLED, false)

    fun setHandoverEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(SensorHandoverRuntime.PREF_ENABLED, enabled).apply()
    }

    fun handoverOldAction(context: Context): Int =
        prefs(context).getInt(SensorHandoverRuntime.PREF_OLD_ACTION, SensorHandoverRuntime.OLD_ACTION_DEACTIVATE)

    fun setHandoverOldAction(context: Context, action: Int) {
        prefs(context).edit().putInt(SensorHandoverRuntime.PREF_OLD_ACTION, action).apply()
    }

    var highPriority: Boolean
        get() = Natives.getpriority()
        set(value) = Natives.setpriority(value)

    var autoConnect: Boolean
        get() = Natives.getAndroid13()
        set(value) = SensorBluetooth.setAutoconnect(value)
}

internal object HealthConnectSettings {
    private const val PREFS = "com.zkcarl.zhitang_preferences"
    private const val PAUSED_SNAPSHOT_KEY = "health_connect_paused_snapshot"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    val isSupported: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

    fun glucoseExportEnabled(): Boolean = isSupported && Natives.gethealthConnect()

    fun setGlucoseExportEnabled(activity: Activity?, enabled: Boolean) {
        Natives.sethealthConnect(enabled)
        if (enabled) {
            MainActivity.tryHealth = 5
            (activity as? MainActivity)?.let(HealthConnection::init)
        } else {
            MainActivity.tryHealth = 0
            HealthConnection.stop()
        }
    }

    fun loadPausedSnapshot(context: Context): com.zkcarl.zhitang.HealthConnectPauseSnapshot? =
        com.zkcarl.zhitang.HealthConnectPauseSnapshot.decode(prefs(context).getString(PAUSED_SNAPSHOT_KEY, null))

    fun savePausedSnapshot(context: Context, snapshot: com.zkcarl.zhitang.HealthConnectPauseSnapshot) {
        if (snapshot.isEmpty) {
            clearPausedSnapshot(context)
        } else {
            prefs(context).edit().putString(PAUSED_SNAPSHOT_KEY, snapshot.encode()).apply()
        }
    }

    fun clearPausedSnapshot(context: Context) {
        prefs(context).edit().remove(PAUSED_SNAPSHOT_KEY).apply()
    }

    suspend fun readPermissionState(context: Context): com.zkcarl.zhitang.HealthConnectPermissionState =
        com.zkcarl.zhitang.HealthConnectStatus.readPermissionState(context)

    fun requestPermissions(activity: Activity?, permissions: Set<String>): Boolean {
        val main = activity as? MainActivity ?: MainActivity.thisone ?: return false
        return HealthConnectStatus.requestPermissions(main, permissions)
    }

    fun openPermissions(context: Context): Boolean =
        com.zkcarl.zhitang.HealthConnectStatus.openPermissions(context)

    fun openSettings(context: Context): Boolean =
        com.zkcarl.zhitang.HealthConnectStatus.openSettings(context)

    fun openProviderStore(activity: Activity?) {
        com.zkcarl.zhitang.HealthConnectStatus.openProviderStore(activity as? MainActivity)
    }

    fun syncNow(activity: Activity?): Boolean {
        val main = activity as? MainActivity ?: return false
        if (!HealthConnectActivitySync.isAnyEnabled(main)) return false
        HealthConnectActivitySync.refresh(main, HealthConnectActivitySync.Trigger.FOREGROUND)
        return true
    }
}
