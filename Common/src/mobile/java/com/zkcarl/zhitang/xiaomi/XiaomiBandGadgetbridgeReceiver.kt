package com.zkcarl.zhitang.xiaomi

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zkcarl.zhitang.Log
import org.json.JSONObject

/**
 * Gadgetbridge forwards a band-app message to the phone package with the same
 * name as the watch app. A manual open of 知糖 asks for the latest reading.
 */
class XiaomiBandGadgetbridgeReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != XiaomiBandGadgetbridge.ACTION_FROM_BAND) return
        if (!XiaomiBandPushSettings.isEnabled(context)) return
        if (!XiaomiBandPushSettings.isGadgetbridgeHost(context)) return
        val appId = intent.getStringExtra(XiaomiBandGadgetbridge.EXTRA_APP_ID).orEmpty()
        if (appId.isNotEmpty() && appId != XiaomiBandGadgetbridge.BAND_APP_ID) return
        val payload = intent.getStringExtra(XiaomiBandGadgetbridge.EXTRA_PAYLOAD).orEmpty()
        val type = try {
            JSONObject(payload).optString("type")
        } catch (_: Throwable) {
            ""
        }
        if (type != "sync") {
            Log.i(LOG_ID, "ignore band payload type=$type")
            return
        }
        Log.i(LOG_ID, "band sync via Gadgetbridge")
        XiaomiBandGlucosePush.flush("band-sync")
    }

    companion object {
        private const val LOG_ID = "XiaomiBandGB"
    }
}
