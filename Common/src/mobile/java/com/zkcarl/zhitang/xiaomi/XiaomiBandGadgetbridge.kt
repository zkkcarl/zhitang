package com.zkcarl.zhitang.xiaomi

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.zkcarl.zhitang.Applic
import com.zkcarl.zhitang.Log

/**
 * Sends 知糖 frames to the band app through Gadgetbridge's public Intent API.
 * Gadgetbridge owns the band Bluetooth link. 知糖 does not speak the Xiaomi
 * protobuf protocol and does not read the pairing key.
 *
 * https://gadgetbridge.org/internals/automations/intents/
 */
object XiaomiBandGadgetbridge {
    private const val LOG_ID = "XiaomiBandGB"
    const val ACTION_SEND = "nodomain.freeyourgadget.gadgetbridge.command.SEND_WATCH_APP_MESSAGE"
    const val ACTION_FROM_BAND = "nodomain.freeyourgadget.gadgetbridge.action.WATCH_APP_MESSAGE"
    const val EXTRA_DEVICE = "device"
    const val EXTRA_APP_ID = "appId"
    const val EXTRA_PAYLOAD = "payload"
    const val BAND_APP_ID = "com.zkcarl.zhitang"

    val PACKAGES = listOf(
        "nodomain.freeyourgadget.gadgetbridge",
        "nodomain.freeyourgadget.gadgetbridge.nightly",
        "nodomain.freeyourgadget.gadgetbridge.nightly_nopebble",
    )

    private val MAC = Regex("^[0-9A-F]{2}(:[0-9A-F]{2}){5}$")

    fun normalizeMac(raw: String): String {
        val hex = raw.trim().uppercase().replace('-', ':')
        return if (MAC.matches(hex)) hex else ""
    }

    fun installedPackage(context: Context): String? {
        val pm = context.packageManager
        for (name in PACKAGES) {
            val installed = try {
                pm.getPackageInfo(name, 0)
                true
            } catch (_: PackageManager.NameNotFoundException) {
                false
            }
            if (installed) return name
        }
        return null
    }

    fun send(context: Context, frame: String): Boolean {
        val app = context.applicationContext
        val pkg = installedPackage(app)
        if (pkg == null) {
            Log.w(LOG_ID, "Gadgetbridge is not installed")
            return false
        }
        val mac = XiaomiBandPushSettings.bandMac(app)
        if (mac.isEmpty()) {
            Log.w(LOG_ID, "band MAC is empty")
            return false
        }
        return try {
            val intent = Intent(ACTION_SEND)
                .setPackage(pkg)
                .putExtra(EXTRA_DEVICE, mac)
                .putExtra(EXTRA_APP_ID, BAND_APP_ID)
                .putExtra(EXTRA_PAYLOAD, frame)
                .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
            app.sendBroadcast(intent)
            Log.i(LOG_ID, "sent watch-app message via $pkg to $mac chars=${frame.length}")
            true
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "send failed", th)
            false
        }
    }

    data class BondedBand(val name: String, val mac: String)

    @SuppressLint("MissingPermission")
    fun bondedBands(context: Context = Applic.app): List<BondedBand> {
        val adapter = try {
            context.getSystemService(BluetoothManager::class.java)?.adapter
        } catch (_: Throwable) {
            null
        } ?: return emptyList()
        val bonded = try {
            adapter.bondedDevices
        } catch (_: SecurityException) {
            return emptyList()
        } ?: return emptyList()
        return bonded.mapNotNull { device ->
            val mac = normalizeMac(device.address ?: return@mapNotNull null)
            if (mac.isEmpty()) return@mapNotNull null
            val name = try {
                device.name
            } catch (_: SecurityException) {
                null
            }.orEmpty()
            if (!looksLikeBand(name)) return@mapNotNull null
            BondedBand(name.ifBlank { mac }, mac)
        }.sortedBy { it.name }
    }

    private fun looksLikeBand(name: String): Boolean {
        val n = name.lowercase()
        return n.contains("band") || n.contains("xiaomi") || n.contains("手环") || n.contains("mi ")
    }
}
