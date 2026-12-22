package com.zkcarl.zhitang.xiaomi

import android.content.Context
import com.zkcarl.zhitang.Applic
import com.zkcarl.zhitang.Log
import com.zkcarl.zhitang.data.GlucoseUiSnapshot
import com.zkcarl.zhitang.data.GlucoseUiSnapshotStore
import com.zkcarl.zhitang.data.HistoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

/**
 * Pushes the latest [GlucoseUiSnapshot] (plus recent history for the band
 * sparkline / Lua face curve) to the Xiaomi Band 9 Pro RPK.
 *
 * Triggers: new reading, settings enable, app foreground, Mi Fitness reconnect,
 * heartbeat, and failed-send retry/backoff.
 */
class XiaomiBandGlucosePush private constructor() {
    companion object {
    private const val LOG_ID = "XiaomiBandPush"
    private const val RECENT_WINDOW_MS = 4L * 60 * 60 * 1000
    /** Heartbeat so a quiet sensor / failed push still refreshes the face. */
    private const val HEARTBEAT_MS = 90_000L
    private val RETRY_BACKOFF_MS = longArrayOf(2_000L, 5_000L, 15_000L, 30_000L, 60_000L)

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = AtomicBoolean(false)
    private var collectJob: Job? = null
    private var heartbeatJob: Job? = null
    private var retryJob: Job? = null

    @Volatile private var lastSentKey: String = ""
    @Volatile private var lastSuccessAt: Long = 0L
    private val retryAttempt = AtomicInteger(0)
    private val pushing = AtomicBoolean(false)
    /** Coalesce flush requests that arrive while a send is in flight. */
    @Volatile private var pendingForceReason: String? = null

    @JvmStatic
    fun start(context: Context) {
        val app = context.applicationContext
        XiaomiBandInterconnect.init(app)
        if (XiaomiBandPushSettings.isAppHost(app)) XiaomiBandHost.start(app)
        bindInterconnectCallbacks()
        if (!started.compareAndSet(false, true)) return
        collectJob = scope.launch {
            GlucoseUiSnapshotStore.snapshot
                .distinctUntilChangedBy { contentKey(it) }
                .collectLatest { snap ->
                    pushSnapshot(snap, reason = "reading", force = false)
                }
        }
        heartbeatJob = scope.launch {
            while (true) {
                delay(HEARTBEAT_MS)
                val ctx = Applic.app ?: continue
                if (!XiaomiBandPushSettings.isEnabled(ctx)) continue
                pushSnapshot(
                    GlucoseUiSnapshotStore.current(),
                    reason = "heartbeat",
                    force = true,
                )
            }
        }
        Log.i(LOG_ID, "started (enabled=${XiaomiBandPushSettings.isEnabled(app)})")
    }

    private fun bindInterconnectCallbacks() {
        XiaomiBandInterconnect.onBridgeReady = {
            Log.i(LOG_ID, "bridge ready → flush")
            flush("reconnect")
        }
        // Band RPK opened by hand → sync request → push without needing launchWearApp.
        XiaomiBandInterconnect.onBandSyncRequest = {
            Log.i(LOG_ID, "band sync request → flush")
            flush("band-sync")
        }
    }

    /** Settings toggle turned on — rediscover node and push once. */
    fun onEnabled(context: Context) {
        XiaomiBandInterconnect.init(context.applicationContext)
        bindInterconnectCallbacks()
        lastSentKey = ""
        retryAttempt.set(0)
        scope.launch {
            GlucoseUiSnapshotStore.awaitRefresh()
            pushSnapshot(GlucoseUiSnapshotStore.current(), reason = "enabled", force = true)
        }
    }

    /** App returned to foreground — catch up history even if the reading key is unchanged. */
    @JvmStatic
    fun onAppForegrounded() {
        flush("foreground")
    }

    /** Reconnect / manual catch-up: push latest + history window. */
    fun flush(reason: String) {
        val ctx = Applic.app ?: return
        if (!XiaomiBandPushSettings.isEnabled(ctx)) return
        scope.launch {
            pushSnapshot(GlucoseUiSnapshotStore.current(), reason = reason, force = true)
        }
    }

    /** Content that should trigger a band redraw (ignore revision-only churn). */
    private fun contentKey(snap: GlucoseUiSnapshot): String {
        val c = snap.current
        return listOf(
            c?.sharedMgdl ?: 0,
            c?.timeMillis ?: 0L,
            c?.rate ?: 0f,
            snap.isMmol,
            snap.sensorName,
            snap.targetLow,
            snap.targetHigh,
        ).joinToString("|")
    }

    private suspend fun pushSnapshot(
        snap: GlucoseUiSnapshot,
        reason: String,
        force: Boolean,
    ) {
        val ctx = Applic.app ?: return
        if (!XiaomiBandPushSettings.isEnabled(ctx)) return
        if (XiaomiBandPushSettings.isAppHost(ctx)) {
            XiaomiBandHost.start(ctx)
        } else if (!XiaomiBandInterconnect.isReady()) {
            XiaomiBandInterconnect.init(ctx)
        }
        val key = contentKey(snap)
        if (!force && key == lastSentKey) return

        if (!pushing.compareAndSet(false, true)) {
            // In flight: remember a force flush so we don't lose reconnect/foreground.
            if (force) pendingForceReason = reason
            Log.i(LOG_ID, "push busy; coalesce reason=$reason")
            return
        }
        try {
            doPush(snap, key, reason)
            val again = pendingForceReason
            pendingForceReason = null
            if (again != null) {
                doPush(GlucoseUiSnapshotStore.current(), contentKey(GlucoseUiSnapshotStore.current()), again)
            }
        } finally {
            pushing.set(false)
        }
    }

    private suspend fun doPush(snap: GlucoseUiSnapshot, key: String, reason: String) {
        val ctx = Applic.app
        val viaAppHost = ctx != null && XiaomiBandPushSettings.isAppHost(ctx)
        val recent = loadRecentTimed(snap)
        // Leave 知糖 closed and send no band notification. A running band app
        // can still write cgm.txt. A closed band app drops the frame, and the
        // watch face then keeps the last file it already has.
        val frames = XiaomiBandProtocol.framesFromSnapshot(snap, recent, ephemeral = false)
        if (frames.isEmpty()) {
            Log.i(LOG_ID, "skip empty frame reason=$reason")
            return
        }
        Log.i(
            LOG_ID,
            "push reason=$reason frames=${frames.size} pts=${recent.size} " +
                "key=${key.take(48)} ${frames[0].take(120)}",
        )
        var framesOk = true
        for ((index, frame) in frames.withIndex()) {
            val ok = if (viaAppHost) {
                sendViaAppHost(frame)
            } else {
                sendOne(frame)
            }
            if (!ok) {
                framesOk = false
                Log.w(LOG_ID, "frame $index/${frames.size} failed reason=$reason")
                break
            }
            if (viaAppHost && index < frames.lastIndex) {
                delay(1_200L)
            }
        }
        val delivered = framesOk
        if (delivered) {
            lastSentKey = key
            lastSuccessAt = System.currentTimeMillis()
            retryAttempt.set(0)
            retryJob?.cancel()
            retryJob = null
            Log.i(LOG_ID, "push ok reason=$reason pts=${recent.size}")
        } else {
            if (!viaAppHost) XiaomiBandInterconnect.invalidateNode("send-failed")
            // Allow the same reading to retry (do not keep lastSentKey).
            if (lastSentKey == key) lastSentKey = ""
            scheduleRetry(reason)
        }
    }

    private suspend fun sendOne(frame: String): Boolean =
        suspendCancellableCoroutine { cont ->
            XiaomiBandInterconnect.sendJson(frame) { ok ->
                if (cont.isActive) cont.resume(ok)
            }
        }

    private fun sendViaAppHost(frame: String): Boolean {
        val ctx = Applic.app ?: return false
        return XiaomiBandHost.send(ctx, frame)
    }

    private fun scheduleRetry(fromReason: String) {
        val attempt = retryAttempt.getAndIncrement()
        val delayMs = RETRY_BACKOFF_MS[attempt.coerceAtMost(RETRY_BACKOFF_MS.lastIndex)]
        Log.i(LOG_ID, "retry scheduled in ${delayMs}ms attempt=${attempt + 1} after=$fromReason")
        retryJob?.cancel()
        retryJob = scope.launch {
            delay(delayMs)
            pushSnapshot(
                GlucoseUiSnapshotStore.current(),
                reason = "retry",
                force = true,
            )
        }
    }

    private suspend fun loadRecentTimed(
        snap: GlucoseUiSnapshot,
    ): List<XiaomiBandProtocol.TimedMgdl> {
        return try {
            val end = System.currentTimeMillis()
            val start = end - RECENT_WINDOW_MS
            val points = HistoryRepository().getDisplayHistory(snap.preferredSensorId, start)
            XiaomiBandProtocol.recentTimedFromPoints(points)
        } catch (e: Exception) {
            Log.w(LOG_ID, "recent history unavailable: ${e.message}")
            emptyList()
        }
    }
    }
}
