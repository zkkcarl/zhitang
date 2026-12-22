package com.zkcarl.zhitang.xiaomi

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import com.zkcarl.zhitang.Applic

/**
 * Paired-band lookup and MAC normalization for the Xiaomi band settings page.
 */
object XiaomiBandGadgetbridge {
    private val MAC = Regex("^[0-9A-F]{2}(:[0-9A-F]{2}){5}$")

    fun normalizeMac(raw: String): String {
        val hex = raw.trim().uppercase().replace('-', ':')
        return if (MAC.matches(hex)) hex else ""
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
