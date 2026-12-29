package com.zkcarl.zhitang.hyperos

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.drawable.Icon
import com.zkcarl.zhitang.TrendArrowAngle
import kotlin.math.abs
import android.os.Build
import android.os.Bundle
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.zkcarl.zhitang.Log
import com.zkcarl.zhitang.MainActivity
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.WatchInterop
import com.zkcarl.zhitang.xiaomi.XiaomiBandPushSettings
import com.zkcarl.zhitang.data.GlucoseUiSnapshot
import com.zkcarl.zhitang.data.GlucoseUiSnapshotStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Posts glucose onto HyperOS Super Island with the 1.2.110 engine.
 *
 * Focus notifications carry the island JSON and never mix
 * `requestPromotedOngoing` / `shortCriticalText`. The AOSP Live Update path
 * stays as the fallback when Shizuku cannot gate Focus. No chart and no
 * RemoteViews are attached.
 */
class HyperOsIslandPush private constructor() {
    companion object {
    private const val LOG_ID = "HyperOsIsland"
    const val NOTIFICATION_ID = 0x484F49 // 'HOI'
    private const val LEGACY_CHART_ID = 0x484F43 // 'HOC'
    private val LEGACY_CHANNEL_IDS = arrayOf(
        "hyperos_island",
        "hyperos_island_v2",
        "hyperos_island_v3",
        "hyperos_island_v4",
        "hyperos_island_v5",
        "hyperos_island_v6",
        "hyperos_island_v7",
        "hyperos_island_v8",
        "hyperos_island_v9",
        "hyperos_island_v10",
        "hyperos_island_v11",
        "hyperos_island_v12",
        "hyperos_island_v13",
        "hyperos_island_v14",
        "hyperos_island_chart",
        "hyperos_island_chart_v2",
    )
    private const val CHANNEL_ID = HyperOsIslandPayload.CHANNEL_ID
    /** Shared island ink for digits and the trend arrow. */
    private const val ISLAND_INK = 0xFFC8C8C8.toInt()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val postMutex = Mutex()
    private var collectJob: Job? = null

    @Volatile private var lastContentKey: String = ""
    @Volatile private var lastStatus: String = ""
    @Volatile private var postedOnce: Boolean = false
    @Volatile private var legacyCleared: Boolean = false
    @Volatile private var legacyChannelsDeleted: Boolean = false
    @Volatile private var cachedValueBitmap: Bitmap? = null
    @Volatile private var cachedValueBitmapText: String = ""
    @Volatile private var cachedArrowBitmap: Bitmap? = null
    @Volatile private var cachedArrowKey: String = ""
    private val statusFlow = MutableStateFlow("")

    fun lastStatus(): String = lastStatus

    fun statusFlow(): StateFlow<String> = statusFlow

    private fun setStatus(value: String) {
        lastStatus = value
        statusFlow.value = value
    }

    @JvmStatic
    fun start(context: Context) {
        val app = context.applicationContext
        ensureChannel(app)
        clearLegacy(app)
        if (collectJob?.isActive == true) return
        collectJob = scope.launch {
            GlucoseUiSnapshotStore.snapshot
                .distinctUntilChangedBy { snap ->
                    listOf(
                        snap.readingTimeMillis,
                        snap.primaryText,
                        snap.rate,
                        snap.unitLabel,
                        snap.isMmol,
                        snap.targetLow,
                        snap.targetHigh,
                        snap.veryLow,
                        snap.veryHigh,
                    )
                }
                .collectLatest { snap ->
                    if (!HyperOsIslandSettings.isEnabled(app)) return@collectLatest
                    publish(app, snap, force = false)
                }
        }
        if (HyperOsIslandSettings.isEnabled(app)) {
            scope.launch {
                publish(app, GlucoseUiSnapshotStore.awaitRefresh(), force = true)
            }
        }
        Log.i(LOG_ID, "started enabled=${HyperOsIslandSettings.isEnabled(app)}")
    }

    fun onEnabled(context: Context) {
        val app = context.applicationContext
        HyperOsIslandCapability.invalidate()
        ensureChannel(app)
        lastContentKey = ""
        postedOnce = false
        start(app)
        scope.launch {
            publish(app, GlucoseUiSnapshotStore.awaitRefresh(), force = true)
        }
    }

    fun onDisabled(context: Context) {
        lastContentKey = ""
        postedOnce = false
        setStatus("disabled")
        cancel(context.applicationContext)
    }

    fun forceRepublish(context: Context) {
        HyperOsIslandCapability.invalidate()
        lastContentKey = ""
        postedOnce = false
        scope.launch {
            publish(context.applicationContext, GlucoseUiSnapshotStore.awaitRefresh(), force = true)
        }
    }

    private suspend fun publish(context: Context, snap: GlucoseUiSnapshot, force: Boolean) {
        if (!HyperOsIslandSettings.isEnabled(context)) {
            cancel(context)
            return
        }
        val showInShade = !HyperOsIslandSettings.hideShade(context)
        val frame = HyperOsIslandPayload.fromSnapshot(snap, showInShade = showInShade)
        if (frame == null) {
            setStatus("no-reading")
            Log.i(LOG_ID, "no reading — cancel island notification")
            cancel(context)
            return
        }
        if (!force && frame.contentKey == lastContentKey) return
        try {
            val posted = postMutex.withLock { post(context, frame, force) }
            if (posted) {
                lastContentKey = frame.contentKey
                postedOnce = true
                Log.i(LOG_ID, "posted ${frame.title} status=$lastStatus")
            }
        } catch (t: Throwable) {
            setStatus("error:${t.message}")
            Log.w(LOG_ID, "post failed: ${t.message}")
        }
    }

    private suspend fun post(
        context: Context,
        frame: HyperOsIslandPayload.Frame,
        force: Boolean,
    ): Boolean {
        ensureChannel(context)
        // Enable / republish already invalidate the probe cache. Routine posts
        // reuse it, and only refresh Shizuku / Live Update bits that can change.
        val cap = HyperOsIslandCapability.current(context, force = force)
        val hideShade = HyperOsIslandSettings.hideShade(context)
        val rebuild = force || !postedOnce
        clearLegacyOnce(context)

        if (!cap.xiaomiDevice) {
            setStatus("unsupported ${frame.title}")
            return false
        }

        // The requested left-number / right-arrow island is the Focus layout.
        // 1.2.110 already used this Focus post for hide-shade; use it whenever
        // Shizuku can gate, and keep the AOSP pill only as fallback.
        val needFocus = cap.shizukuReady

        return try {
            if (needFocus) {
                val notification = buildFocusNotification(context, frame)
                val (_, gate) = HyperOsIslandCnBypass.withBypass(context) {
                    deliver(context, notification, rebuild)
                }
                setStatus(
                    buildString {
                        append(if (gate.gated) "FOCUS ok gate=${gate.detail}" else "FOCUS no-gate ${gate.detail}")
                        append(if (hideShade) " shade=hide" else " shade=show")
                        append(' ').append(frame.valueText).append(' ').append(frame.arrowRotation)
                    },
                )
                if (!gate.gated && cap.aospPromotedReady) {
                    Log.w(LOG_ID, "Focus gate failed — restore AOSP pill")
                    deliver(context, buildAospNotification(context, frame), rebuild = true)
                    setStatus("AOSP-fallback need-gate shade=show ${frame.title}")
                }
                true
            } else {
                if (hideShade) {
                    Log.w(LOG_ID, "hide-shade needs Shizuku — AOSP pill, shade visible")
                }
                if (!cap.aospPromotedReady) {
                    setStatus("need-live-updates ${frame.title}")
                    Log.w(LOG_ID, "promoted island blocked: canPost=false")
                    return false
                }
                val aosp = buildAospNotification(context, frame)
                deliver(context, aosp, rebuild)
                setStatus(
                    buildString {
                        append("AOSP")
                        if (hideShade) append(" need-shizuku-for-hide")
                        append(" shade=show ")
                        append(promoDiag(context, aosp))
                        append(' ').append(frame.title)
                    },
                )
                true
            }
        } catch (t: SecurityException) {
            setStatus("notify-denied:${t.message}")
            Log.w(LOG_ID, "notify denied: ${t.message}")
            false
        }
    }

    private suspend fun deliver(context: Context, notification: Notification, rebuild: Boolean) {
        val nm = NotificationManagerCompat.from(context)
        if (rebuild) {
            nm.cancel(NOTIFICATION_ID)
            delay(20)
        }
        nm.notify(NOTIFICATION_ID, notification)
    }

    private fun promoDiag(context: Context, notification: Notification): String {
        if (Build.VERSION.SDK_INT < 36) return "api<36"
        val nm = context.getSystemService(NotificationManager::class.java)
        val canPost = runCatching { nm?.canPostPromotedNotifications() }.getOrNull()
        val promotable = runCatching { notification.hasPromotableCharacteristics() }.getOrNull()
        val short = runCatching { notification.shortCriticalText }.getOrNull()
        val req = runCatching { notification.isRequestPromotedOngoing }.getOrNull()
        return "canPost=$canPost promotable=$promotable req=$req short=${short ?: "-"}"
    }

    private fun openIntent(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** Focus engine from 1.2.110: no promoted extras and no shortCriticalText. */
    private fun buildFocusNotification(
        context: Context,
        frame: HyperOsIslandPayload.Frame,
    ): Notification {
        if (Build.VERSION.SDK_INT < 36) {
            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.novalue)
                .setContentTitle(frame.expandTitle)
                .setContentText(frame.expandSub.ifBlank { frame.unitLabel })
                .setContentIntent(openIntent(context))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setGroup(HyperOsIslandPayload.GROUP_KEY)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setShowWhen(false)
                .addExtras(focusExtras(context, frame))
                .build()
                .also { keepIslandOnPhone(it) }
        }
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.novalue)
            .setContentTitle(frame.expandTitle)
            .setContentText(frame.expandSub.ifBlank { frame.unitLabel })
            .setContentIntent(openIntent(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setGroup(HyperOsIslandPayload.GROUP_KEY)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setShowWhen(false)
        builder.addExtras(focusExtras(context, frame))
        Log.i(LOG_ID, "built FOCUS (no promoted / no shortCriticalText) ${frame.title}")
        return builder.build().also { keepIslandOnPhone(it) }
    }

    /** AOSP Live Update fallback from 1.2.110. Never attach Focus extras. */
    private fun buildAospNotification(
        context: Context,
        frame: HyperOsIslandPayload.Frame,
    ): Notification {
        if (Build.VERSION.SDK_INT < 36) {
            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.novalue)
                .setContentTitle(frame.title)
                .setContentText(frame.text)
                .setContentIntent(openIntent(context))
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setGroup(HyperOsIslandPayload.GROUP_KEY)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setShowWhen(false)
                .build()
                .also { keepIslandOnPhone(it) }
        }
        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.novalue)
            .setContentTitle(frame.title)
            .setContentText(frame.text)
            .setContentIntent(openIntent(context))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setGroup(HyperOsIslandPayload.GROUP_KEY)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setShowWhen(false)
        val builderClass = builder::class.java
        runCatching {
            builderClass.getMethod("setShortCriticalText", String::class.java)
                .invoke(builder, frame.title)
        }.onFailure {
            Log.w(LOG_ID, "setShortCriticalText failed: ${it.message}")
        }
        runCatching {
            builderClass.getMethod("setRequestPromotedOngoing", java.lang.Boolean.TYPE)
                .invoke(builder, true)
        }.onFailure {
            Log.w(LOG_ID, "setRequestPromotedOngoing failed: ${it.message}")
        }
        builder.addExtras(
            Bundle().apply {
                putBoolean(Notification.EXTRA_REQUEST_PROMOTED_ONGOING, true)
                putBoolean(HyperOsIslandPayload.EXTRA_MARKER, true)
                putString(HyperOsIslandPayload.EXTRA_VALUE, frame.valueText)
                putString(HyperOsIslandPayload.EXTRA_ARROW, frame.arrow)
                putString(HyperOsIslandPayload.EXTRA_UNIT, frame.unitLabel)
            },
        )
        val notification = builder.build()
        keepIslandOnPhone(notification)
        Log.i(LOG_ID, "built AOSP short=${notification.shortCriticalText}")
        return notification
    }

    /** Super Island updates carry title/text. Keep them off the band while band push is on. */
    private fun keepIslandOnPhone(notification: Notification) {
        if (WatchInterop.isWearOsEnabled()) return
        if (!XiaomiBandPushSettings.isEnabled()) return
        notification.flags = notification.flags or Notification.FLAG_LOCAL_ONLY
    }

    private fun focusExtras(
        context: Context,
        frame: HyperOsIslandPayload.Frame,
    ): Bundle = Bundle().apply {
        putBoolean(HyperOsIslandPayload.EXTRA_MARKER, true)
        putString(HyperOsIslandPayload.EXTRA_VALUE, frame.valueText)
        putString(HyperOsIslandPayload.EXTRA_ARROW, frame.arrow)
        putString(HyperOsIslandPayload.EXTRA_UNIT, frame.unitLabel)
        putString(HyperOsIslandPayload.FOCUS_PARAM, frame.focusParamJson)
        putBundle(HyperOsIslandPayload.FOCUS_PICS, focusPics(frame))
    }

    private fun focusPics(frame: HyperOsIslandPayload.Frame): Bundle =
        Bundle().apply {
            putParcelable(
                HyperOsIslandPayload.PIC_VALUE,
                Icon.createWithBitmap(valueBitmap(frame.valueText)),
            )
            putParcelable(
                HyperOsIslandPayload.PIC_ARROW,
                Icon.createWithBitmap(arrowBitmap(frame.rate)),
            )
        }

    /** Square digits for the small island, so that slot does not fall back to the app logo. */
    private fun valueBitmap(valueText: String): Bitmap {
        // Keep the previous bitmap alive: a posted notification may still hold it.
        val cached = cachedValueBitmap
        if (cached != null && !cached.isRecycled && cachedValueBitmapText == valueText) {
            return cached
        }
        val bmp = drawValueBitmap(valueText)
        cachedValueBitmap = bmp
        cachedValueBitmapText = valueText
        return bmp
    }

    private fun drawValueBitmap(valueText: String): Bitmap {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            // Same gray as the arrow, so the left reading is not brighter than the right icon.
            color = ISLAND_INK
            textAlign = Paint.Align.CENTER
            typeface = islandDigitTypeface()
            textSize = 200f
            // Slightly narrower cells pull the reading in, so the island can sit tighter.
            textScaleX = 0.92f
            style = Paint.Style.FILL_AND_STROKE
            strokeJoin = Paint.Join.ROUND
            strokeCap = Paint.Cap.ROUND
            isFakeBoldText = Build.VERSION.SDK_INT < 28
        }
        val bounds = Rect()
        // Fill more of the small-island slot, and keep a stroke margin so the digits stay whole.
        val maxWidth = size * 0.95f
        val maxHeight = size * 0.86f
        while (paint.textSize > 40f) {
            paint.strokeWidth = paint.textSize * 0.028f
            paint.getTextBounds("8", 0, 1, bounds)
            val inkWidth = tabularWidth(valueText, paint) + paint.strokeWidth
            val inkHeight = bounds.height() + paint.strokeWidth
            if (inkWidth <= maxWidth && inkHeight <= maxHeight) {
                break
            }
            paint.textSize -= 2f
        }
        paint.strokeWidth = paint.textSize * 0.028f
        paint.getTextBounds("8", 0, 1, bounds)
        val y = size / 2f - (bounds.top + bounds.bottom) / 2f
        val digitW = digitCellWidth(paint)
        val dotW = paint.textSize * 0.22f
        val total = tabularWidth(valueText, paint)
        var x = size / 2f - total / 2f
        for (ch in valueText) {
            if (ch == '.') {
                val radius = paint.textSize * 0.078f
                canvas.drawCircle(x + dotW / 2f, y + bounds.bottom - radius, radius, paint)
                x += dotW
            } else {
                canvas.drawText(ch.toString(), x + digitW / 2f, y, paint)
                x += digitW
            }
        }
        return bmp
    }

    /** Weight 800 on API 28+, otherwise the platform bold face. */
    private fun islandDigitTypeface(): android.graphics.Typeface =
        if (Build.VERSION.SDK_INT >= 28) {
            android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, 800, false)
        } else {
            android.graphics.Typeface.DEFAULT_BOLD
        }

    private fun tabularWidth(valueText: String, paint: Paint): Float {
        val digitW = digitCellWidth(paint)
        val dotW = paint.textSize * 0.22f
        var width = 0f
        for (ch in valueText) {
            width += if (ch == '.') dotW else digitW
        }
        return width
    }

    private fun digitCellWidth(paint: Paint): Float {
        var widest = 0f
        for (digit in '0'..'9') {
            widest = maxOf(widest, paint.measureText(digit.toString()))
        }
        return widest
    }

    /** Same continuous angle as the home arrow: about 9° at 0.6, 45° at 1.0, vertical at 2.0. */
    private fun arrowBitmap(rate: Float): Bitmap {
        val key = "${TrendArrowAngle.rotationDegrees(rate)}|${abs(rate) > 2f}"
        val cached = cachedArrowBitmap
        if (cached != null && !cached.isRecycled && cachedArrowKey == key) {
            return cached
        }
        val bmp = drawArrowBitmap(rate)
        cachedArrowBitmap = bmp
        cachedArrowKey = key
        return bmp
    }

    private fun drawArrowBitmap(rate: Float): Bitmap {
        val size = 192
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ISLAND_INK
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = size * 0.09f
        }
        val cx = size / 2f
        val cy = size / 2f
        val speed = abs(rate)
        val showDouble = speed > 2f
        val headSpan = size * 0.55f
        val headDepth = headSpan / 2f
        val gap = headDepth * 0.5f
        val arrowLen = size * if (showDouble) 0.35f else 0.6f
        val totalLen = if (showDouble) arrowLen + gap + headDepth else arrowLen
        canvas.save()
        canvas.rotate(TrendArrowAngle.rotationDegrees(rate), cx, cy)
        val startX = cx - totalLen / 2f
        val tipX = startX + arrowLen
        val wingX = tipX - headDepth
        val path = Path().apply {
            moveTo(startX, cy)
            lineTo(tipX, cy)
            moveTo(wingX, cy - headSpan / 2f)
            lineTo(tipX, cy)
            lineTo(wingX, cy + headSpan / 2f)
            if (showDouble) {
                val secondTipX = tipX + gap + headDepth
                val secondWingX = secondTipX - headDepth
                moveTo(secondWingX, cy - headSpan / 2f)
                lineTo(secondTipX, cy)
                lineTo(secondWingX, cy + headSpan / 2f)
            }
        }
        canvas.drawPath(path, paint)
        canvas.restore()
        return bmp
    }

    private fun clearLegacyOnce(context: Context) {
        if (legacyCleared) return
        clearLegacy(context)
        legacyCleared = true
    }

    private fun clearLegacy(context: Context) {
        runCatching {
            val nm = NotificationManagerCompat.from(context)
            nm.cancel(LEGACY_CHART_ID)
            HyperOsIslandShellNotify.cancel(NOTIFICATION_ID)
        }
    }

    private fun cancel(context: Context) {
        runCatching {
            val nm = NotificationManagerCompat.from(context)
            nm.cancel(NOTIFICATION_ID)
            nm.cancel(LEGACY_CHART_ID)
            HyperOsIslandShellNotify.cancel(NOTIFICATION_ID)
        }
        postedOnce = false
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (!legacyChannelsDeleted) {
            for (legacy in LEGACY_CHANNEL_IDS) {
                runCatching { manager.deleteNotificationChannel(legacy) }
            }
            legacyChannelsDeleted = true
        }
        val existing = manager.getNotificationChannel(CHANNEL_ID)
        if (existing == null || existing.importance < NotificationManager.IMPORTANCE_DEFAULT) {
            if (existing != null) {
                runCatching { manager.deleteNotificationChannel(CHANNEL_ID) }
            }
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.hyperos_island_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = context.getString(R.string.hyperos_island_channel_desc)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }
    }
}
