package com.zkcarl.zhitang.ui

import android.content.Context
import com.zkcarl.zhitang.Natives
import com.zkcarl.zhitang.share.Clarity
import com.zkcarl.zhitang.share.DexcomShareSettings

/**
 * Which Share-and-Follow hub rows are worth showing. Kept here so the hub and the
 * main settings search filters cannot drift apart.
 */
internal object ShareFollowHubVisibility {
    fun showMqAccount(context: Context): Boolean =
        com.zkcarl.zhitang.drivers.mq.MQRegistry.persistedRecords(context).isNotEmpty()

    fun showLibreView(context: Context): Boolean =
        hasActiveLibreSensorForLibreView() ||
            runCatching { Natives.getuselibreview() }.getOrDefault(false) ||
            runCatching { Natives.getlibreAccountIDnumber() }.getOrDefault(0L) > 0L

    fun showDexcomShare(context: Context): Boolean =
        runCatching { DexcomShareSettings.isSetUp(context) }.getOrDefault(false) ||
            hasActiveDexcomSensor()

    fun showClarity(context: Context): Boolean =
        hasActiveDexcomSensor() ||
            runCatching { Clarity.hasAccountOrPendingLogin() }.getOrDefault(false)
}
