package com.zkcarl.zhitang.glucosemeter

/**
 * Decides whether a scan hit is a meter the user already added.
 *
 * The settings search can list a device from the advertisement name when
 * [android.bluetooth.BluetoothDevice.getName] is still empty. The reconnect
 * scan has to accept that same hit, and it has to accept the saved address
 * even when the name is missing, or the card stays on "waiting for connection".
 */
object MeterScanMatch {
    @JvmStatic
    fun advertisedName(deviceName: String?, recordName: String?): String? {
        val live = deviceName?.trim().orEmpty()
        if (live.isNotEmpty()) return live
        val recorded = recordName?.trim().orEmpty()
        return recorded.ifEmpty { null }
    }

    @JvmStatic
    fun matches(
        savedAddress: String?,
        savedName: String?,
        scanAddress: String?,
        scanName: String?,
    ): Boolean {
        val saved = savedAddress?.trim().orEmpty()
        val seen = scanAddress?.trim().orEmpty()
        if (saved.isNotEmpty() && seen.isNotEmpty() && saved.equals(seen, ignoreCase = true)) {
            return true
        }
        val configured = savedName?.trim().orEmpty()
        val advertised = scanName?.trim().orEmpty()
        return configured.isNotEmpty() && advertised.isNotEmpty() && configured == advertised
    }
}
