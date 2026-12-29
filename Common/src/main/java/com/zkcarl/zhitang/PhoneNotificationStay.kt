package com.zkcarl.zhitang

import android.content.Context

/**
 * While band push is on, 知糖 notifications stay on the phone so Mi Fitness
 * does not light the band. The open band app is the reading surface.
 */
object PhoneNotificationStay {
    @JvmStatic
    fun staysOnPhone(context: Context): Boolean {
        if (Applic.isWearable) return false
        try {
            if (Applic.useWearos()) return false
        } catch (_: Throwable) {
        }
        return try {
            context.getSharedPreferences("com.zkcarl.zhitang_preferences", Context.MODE_PRIVATE)
                .getBoolean("xiaomi_band_push_enabled", true)
        } catch (_: Throwable) {
            false
        }
    }
}
