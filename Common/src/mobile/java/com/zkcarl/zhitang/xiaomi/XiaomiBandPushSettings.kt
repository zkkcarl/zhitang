package com.zkcarl.zhitang.xiaomi

import android.content.Context
import android.content.SharedPreferences
import com.zkcarl.zhitang.Applic
import com.zkcarl.zhitang.settings.KEY_XIAOMI_BAND_APP_HOST
import com.zkcarl.zhitang.settings.KEY_XIAOMI_BAND_AUTH_KEY
import com.zkcarl.zhitang.settings.KEY_XIAOMI_BAND_GADGETBRIDGE_HOST
import com.zkcarl.zhitang.settings.KEY_XIAOMI_BAND_LAUNCH_WEAR_APP
import com.zkcarl.zhitang.settings.KEY_XIAOMI_BAND_MAC
import com.zkcarl.zhitang.settings.KEY_XIAOMI_BAND_PUSH_ENABLED
import com.zkcarl.zhitang.settings.SettingsRegistry

/**
 * Toggles for pushing the latest glucose frame to a Xiaomi Vela band RPK
 * (`com.zkcarl.zhitang`) through xms-wearable interconnect.
 *
 * - Push default **on**: new readings go out when Mi Fitness is paired.
 * - [isLaunchWearAppEnabled] default **on**: WatchDrip on Band 9 launches the
 *   band app before each reading so it can write the watch-face file.
 */
class XiaomiBandPushSettings private constructor() {
    companion object {
    const val PREFS = SettingsRegistry.FILE
    const val KEY_ENABLED = KEY_XIAOMI_BAND_PUSH_ENABLED
    const val KEY_LAUNCH_WEAR_APP = KEY_XIAOMI_BAND_LAUNCH_WEAR_APP
    const val KEY_GADGETBRIDGE_HOST = KEY_XIAOMI_BAND_GADGETBRIDGE_HOST
    const val KEY_APP_HOST = KEY_XIAOMI_BAND_APP_HOST
    const val KEY_MAC = KEY_XIAOMI_BAND_MAC
    const val KEY_AUTH_KEY = KEY_XIAOMI_BAND_AUTH_KEY
    private const val KEY_LAUNCH_MIGRATED_OFF = "xiaomi_band_launch_migrated_off"
    private const val KEY_LAUNCH_MIGRATED_WATCHFACE = "xiaomi_band_launch_migrated_watchface"
    private const val KEY_LAUNCH_MIGRATED_QUIET = "xiaomi_band_launch_migrated_quiet"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    @JvmStatic
    fun isEnabled(context: Context? = Applic.app): Boolean {
        val ctx = context ?: return true
        return SettingsRegistry.XIAOMI_BAND_PUSH_ENABLED.readBool(ctx)
    }

    @JvmStatic
    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) {
            XiaomiBandGlucosePush.onEnabled(context)
        } else {
            XiaomiBandInterconnect.release()
            XiaomiBandHost.stop()
        }
    }

    /**
     * When true, new-reading pushes open the band RPK so it can write
     * `cgm.txt`. This is the WatchDrip Band 9 path. The open shows 知糖
     * briefly, then the RPK exits back to the watch face.
     */
    /**
     * The previous build turned launch off so the 知糖 page would stop
     * covering the watch face. Watch-face updates need that launch again,
     * so turn the stored choice on once.
     */
    @JvmStatic
    fun migrateLaunchOffOnce(context: Context) {
        migrateLaunchForWatchfaceOnce(context)
    }

    @JvmStatic
    fun migrateLaunchForWatchfaceOnce(context: Context) {
        migrateLaunchQuietOnce(context)
    }

    /** Automatic pushes no longer open 知糖 on the band. */
    @JvmStatic
    fun migrateLaunchQuietOnce(context: Context) {
        val prefs = prefs(context)
        if (prefs.getBoolean(KEY_LAUNCH_MIGRATED_QUIET, false)) return
        prefs.edit()
            .putBoolean(KEY_LAUNCH_WEAR_APP, false)
            .putBoolean(KEY_GADGETBRIDGE_HOST, false)
            .putBoolean(KEY_LAUNCH_MIGRATED_OFF, true)
            .putBoolean(KEY_LAUNCH_MIGRATED_WATCHFACE, true)
            .putBoolean(KEY_LAUNCH_MIGRATED_QUIET, true)
            .apply()
    }

    @JvmStatic
    fun isLaunchWearAppEnabled(context: Context? = Applic.app): Boolean {
        val ctx = context ?: return false
        migrateLaunchQuietOnce(ctx)
        return false
    }

    @JvmStatic
    fun setLaunchWearAppEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_LAUNCH_WEAR_APP, enabled).apply()
        if (!isEnabled(context)) return
        if (enabled) {
            // One catch-up with launch so cgm.txt refreshes immediately.
            XiaomiBandGlucosePush.flush("launch-setting-on")
        }
    }

    @JvmStatic
    fun isGadgetbridgeHost(context: Context? = Applic.app): Boolean {
        val ctx = context ?: return false
        migrateLaunchQuietOnce(ctx)
        return false
    }

    @JvmStatic
    fun setGadgetbridgeHost(context: Context, enabled: Boolean) {
        val edit = prefs(context).edit().putBoolean(KEY_GADGETBRIDGE_HOST, enabled)
        if (enabled) edit.putBoolean(KEY_APP_HOST, false)
        edit.apply()
        if (enabled) XiaomiBandHost.stop()
        if (enabled && isEnabled(context)) {
            XiaomiBandGlucosePush.flush("enabled")
        }
    }

    @JvmStatic
    fun isAppHost(context: Context? = Applic.app): Boolean {
        val ctx = context ?: return false
        return SettingsRegistry.XIAOMI_BAND_APP_HOST.readBool(ctx)
    }

    @JvmStatic
    fun setAppHost(context: Context, enabled: Boolean) {
        val edit = prefs(context).edit().putBoolean(KEY_APP_HOST, enabled)
        if (enabled) edit.putBoolean(KEY_GADGETBRIDGE_HOST, false)
        edit.apply()
        if (enabled && isEnabled(context)) {
            XiaomiBandHost.start(context)
            XiaomiBandGlucosePush.flush("enabled")
        } else {
            XiaomiBandHost.stop()
        }
    }

    @JvmStatic
    fun authKey(context: Context? = Applic.app): String {
        val ctx = context ?: return ""
        return XiaomiBandWire.normalizeAuthKey(SettingsRegistry.XIAOMI_BAND_AUTH_KEY.readString(ctx))
    }

    @JvmStatic
    fun setAuthKey(context: Context, raw: String) {
        prefs(context).edit()
            .putString(KEY_AUTH_KEY, XiaomiBandWire.normalizeAuthKey(raw))
            .apply()
        if (isAppHost(context) && isEnabled(context)) {
            XiaomiBandHost.stop()
            XiaomiBandHost.start(context)
        }
    }

    @JvmStatic
    fun bandMac(context: Context? = Applic.app): String {
        val ctx = context ?: return ""
        return XiaomiBandGadgetbridge.normalizeMac(SettingsRegistry.XIAOMI_BAND_MAC.readString(ctx))
    }

    @JvmStatic
    fun setBandMac(context: Context, mac: String) {
        prefs(context).edit()
            .putString(KEY_MAC, XiaomiBandGadgetbridge.normalizeMac(mac))
            .apply()
        if (isAppHost(context) && isEnabled(context)) {
            XiaomiBandHost.stop()
            XiaomiBandHost.start(context)
        }
    }
    }
}
