package com.zkcarl.zhitang.hyperos

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.provider.Settings
import com.zkcarl.zhitang.Log
import com.zkcarl.zhitang.shizuku.ShizukuAccess

/**
 * Probe HyperOS Super Island capability on Xiaomi CN. Soft-fail everywhere.
 *
 * Island posting uses the AOSP promoted ongoing path that HyperOS 4 keeps.
 * Shizuku is optional and only gates Xiaomi service networking around the post.
 */
object HyperOsIslandCapability {
    private const val LOG_ID = "HyperOsIslandCap"
    private const val FOCUS_PROTOCOL = "notification_focus_protocol"
    private const val ISLAND_PROP = "persist.sys.feature.island"

    data class Snapshot(
        val xiaomiDevice: Boolean,
        val focusProtocol: Int,
        val islandFeature: Boolean,
        val canPostPromoted: Boolean,
        val shizukuReady: Boolean,
        val apiLevel: Int = Build.VERSION.SDK_INT,
    ) {
        /** Declared HyperOS island / Focus protocol surface. */
        val supportsIsland: Boolean
            get() = xiaomiDevice && (focusProtocol >= 3 || islandFeature || apiLevel >= 36)

        /** Hardware/OS can do AOSP promoted island (API 36+). */
        val supportsAospIsland: Boolean
            get() = xiaomiDevice && apiLevel >= 36 && (islandFeature || focusProtocol >= 3 || apiLevel >= 36)

        /** AOSP path is usable only when the user left Live Updates on. */
        val aospPromotedReady: Boolean
            get() = supportsAospIsland && canPostPromoted

        val mode: Mode
            get() = when {
                !xiaomiDevice -> Mode.NOTIFICATION_ONLY
                supportsAospIsland -> Mode.AOSP_PROMOTED
                else -> Mode.NOTIFICATION_ONLY
            }
    }

    enum class Mode {
        /** API 36+ promoted ongoing + shortCriticalText. */
        AOSP_PROMOTED,
        /** Focus auth: gate XMSF then notify with focus extras. */
        SHIZUKU_BYPASS,
        /** Quiet ongoing only. */
        NOTIFICATION_ONLY,
    }

    @Volatile private var cached: Snapshot? = null

    fun invalidate() {
        cached = null
    }

    fun current(context: Context, force: Boolean = false): Snapshot {
        val existing = cached
        if (!force && existing != null) {
            return refreshLiveBits(context, existing)
        }
        val xiaomi = isXiaomiDevice()
        val snap = Snapshot(
            xiaomiDevice = xiaomi,
            focusProtocol = focusProtocolVersion(context),
            islandFeature = islandFeatureEnabled(),
            canPostPromoted = canPostPromoted(context),
            shizukuReady = ShizukuAccess.isReady(),
            apiLevel = Build.VERSION.SDK_INT,
        )
        cached = snap
        Log.i(
            LOG_ID,
            "xiaomi=${snap.xiaomiDevice} api=${snap.apiLevel} " +
                "protocol=${snap.focusProtocol} island=${snap.islandFeature} " +
                "canPost=${snap.canPostPromoted} shizuku=${snap.shizukuReady} → ${snap.mode}",
        )
        return snap
    }

    /**
     * System properties stay put, but Shizuku and Live Updates can change
     * after the first probe. Refresh those two bits without re-reading props.
     */
    private fun refreshLiveBits(context: Context, existing: Snapshot): Snapshot {
        val shizukuReady = ShizukuAccess.isReady()
        val canPost = canPostPromoted(context)
        if (shizukuReady == existing.shizukuReady && canPost == existing.canPostPromoted) {
            return existing
        }
        val updated = existing.copy(
            canPostPromoted = canPost,
            shizukuReady = shizukuReady,
        )
        cached = updated
        return updated
    }

    fun diagnosticLine(context: Context): String {
        val s = current(context, force = true)
        return "api=${s.apiLevel} protocol=${s.focusProtocol} " +
            "island=${s.islandFeature} canPost=${s.canPostPromoted} " +
            "shizuku=${s.shizukuReady} mode=${s.mode}"
    }

    fun canPostPromoted(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        return runCatching {
            context.getSystemService(NotificationManager::class.java)
                ?.canPostPromotedNotifications()
                ?: false
        }.getOrDefault(false)
    }

    fun isXiaomiDevice(): Boolean {
        val m = Build.MANUFACTURER.orEmpty().lowercase()
        val b = Build.BRAND.orEmpty().lowercase()
        return m.contains("xiaomi") || m.contains("redmi") || m.contains("poco") ||
            b.contains("xiaomi") || b.contains("redmi") || b.contains("poco") ||
            b.contains("blackshark") ||
            systemProperty("ro.miui.ui.version.name").isNotBlank() ||
            systemProperty("ro.mi.os.version.name").isNotBlank()
    }

    fun focusProtocolVersion(context: Context): Int =
        runCatching {
            Settings.System.getInt(context.contentResolver, FOCUS_PROTOCOL, 0)
        }.getOrDefault(0)

    fun islandFeatureEnabled(): Boolean =
        systemPropertyBoolean(ISLAND_PROP, false)

    private fun systemProperty(key: String): String =
        runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getDeclaredMethod("get", String::class.java, String::class.java)
            method.invoke(null, key, "") as? String ?: ""
        }.getOrDefault("")

    private fun systemPropertyBoolean(key: String, default: Boolean): Boolean =
        runCatching {
            val clazz = Class.forName("android.os.SystemProperties")
            val method = clazz.getDeclaredMethod(
                "getBoolean",
                String::class.java,
                Boolean::class.javaPrimitiveType,
            )
            method.invoke(null, key, default) as? Boolean ?: default
        }.getOrDefault(default)
}
