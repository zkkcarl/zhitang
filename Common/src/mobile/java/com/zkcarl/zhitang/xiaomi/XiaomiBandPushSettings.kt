package com.zkcarl.zhitang.xiaomi

import android.content.Context
import android.content.SharedPreferences
import com.zkcarl.zhitang.Applic
import com.zkcarl.zhitang.settings.KEY_XIAOMI_BAND_APP_HOST
import com.zkcarl.zhitang.settings.KEY_XIAOMI_BAND_AUTH_KEY
import com.zkcarl.zhitang.settings.KEY_XIAOMI_BAND_MAC
import com.zkcarl.zhitang.settings.KEY_XIAOMI_BAND_PUSH_ENABLED
import com.zkcarl.zhitang.settings.SettingsRegistry

/**
 * Toggles for pushing the latest glucose frame to a Xiaomi Vela band RPK
 * (`com.zkcarl.zhitang`) through xms-wearable interconnect, or through the
 * phone as the band host.
 *
 * Push default is on. Automatic pushes leave 知糖 closed on the band and do
 * not send a band notification.
 */
class XiaomiBandPushSettings private constructor() {
    companion object {
    const val PREFS = SettingsRegistry.FILE
    const val KEY_ENABLED = KEY_XIAOMI_BAND_PUSH_ENABLED
    const val KEY_APP_HOST = KEY_XIAOMI_BAND_APP_HOST
    const val KEY_MAC = KEY_XIAOMI_BAND_MAC
    const val KEY_AUTH_KEY = KEY_XIAOMI_BAND_AUTH_KEY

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

    @JvmStatic
    fun isAppHost(context: Context? = Applic.app): Boolean {
        val ctx = context ?: return false
        return SettingsRegistry.XIAOMI_BAND_APP_HOST.readBool(ctx)
    }

    @JvmStatic
    fun setAppHost(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_APP_HOST, enabled).apply()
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
