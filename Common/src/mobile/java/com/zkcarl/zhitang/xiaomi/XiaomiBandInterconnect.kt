package com.zkcarl.zhitang.xiaomi

import android.content.Context
import android.os.Handler
import android.os.Looper
import com.xiaomi.xms.wearable.Wearable
import com.xiaomi.xms.wearable.auth.AuthApi
import com.xiaomi.xms.wearable.auth.Permission
import com.xiaomi.xms.wearable.message.MessageApi
import com.xiaomi.xms.wearable.message.OnMessageReceivedListener
import com.xiaomi.xms.wearable.node.Node
import com.xiaomi.xms.wearable.node.NodeApi
import com.xiaomi.xms.wearable.notify.NotifyApi
import com.xiaomi.xms.wearable.service.OnServiceConnectionListener
import com.xiaomi.xms.wearable.service.ServiceApi
import com.zkcarl.zhitang.Log
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Thin wrapper around Xiaomi `xms-wearable-lib` MessageApi.
 *
 * Flow (same as community Vela companions): connectedNodes → DEVICE_MANAGER auth →
 * optional launchWearApp → sendMessage(UTF-8 JSON bytes).
 * When the band app must stay closed, sendNotify delivers the reading instead.
 *
 * Package name + signing cert of the phone APK must match the band RPK or the
 * SDK fails with fingerprint / signature verify errors.
 *
 * Also listens for band → phone `{"type":"sync"}` so a manually opened RPK can
 * pull the latest reading without phone-side `launchWearApp`.
 */
class XiaomiBandInterconnect private constructor() {
    companion object {
    private const val LOG_ID = "XiaomiBandIC"
    /** WatchDrip waits 1s after launchWearApp before the first glucose message. */
    private const val LAUNCH_SETTLE_MS = 1_000L
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile private var appContext: Context? = null
    @Volatile private var nodeApi: NodeApi? = null
    @Volatile private var authApi: AuthApi? = null
    @Volatile private var messageApi: MessageApi? = null
    @Volatile private var notifyApi: NotifyApi? = null
    @Volatile private var serviceApi: ServiceApi? = null
    @Volatile private var currentNode: Node? = null
    @Volatile private var sdkReady: Boolean = false
    @Volatile private var listenerNodeId: String? = null

    private val connecting = AtomicBoolean(false)
    private val authRequested = AtomicBoolean(false)
    private val notifyAuthRequested = AtomicBoolean(false)
    private val serviceListenerRegistered = AtomicBoolean(false)

    /** Latest frame to send once discover finishes (discover used to drop frames). */
    @Volatile private var pendingDuringDiscover: Pending? = null

    /** Invoked when Mi Fitness bridge reconnects (node cache cleared → flush). */
    @Volatile var onBridgeReady: (() -> Unit)? = null

    /** Invoked when the band RPK asks for a catch-up (`type=sync`). */
    @Volatile var onBandSyncRequest: (() -> Unit)? = null

    /** Last time the band reported silent-audio keepalive in the play state. */
    @Volatile private var keepalivePlayUntil = 0L

    fun isKeepaliveFresh(): Boolean = keepalivePlayUntil > System.currentTimeMillis()

    private data class Pending(
        val frame: String,
        val launchApp: Boolean,
        val onResult: ((Boolean) -> Unit)?,
    )

    private val bandMessageListener = OnMessageReceivedListener { _, data ->
        try {
            val text = String(data, StandardCharsets.UTF_8).trim()
            if (text.isEmpty()) return@OnMessageReceivedListener
            val type = JSONObject(text).optString("type")
            if (type == "sync") {
                Log.i(LOG_ID, "band sync request ${data.size}B")
                onBandSyncRequest?.invoke()
            } else if (type == "keepalive") {
                val play = JSONObject(text).optString("state") == "play"
                keepalivePlayUntil = if (play) System.currentTimeMillis() + 150_000L else 0L
                Log.i(LOG_ID, "band keepalive play=$play")
            } else {
                Log.i(LOG_ID, "band message ignored type=$type")
            }
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "band message parse failed", th)
        }
    }

    private val serviceListener = object : OnServiceConnectionListener {
        override fun onServiceConnected() {
            Log.i(LOG_ID, "Mi Fitness service connected")
            clearNodeState()
            onBridgeReady?.invoke()
        }

        override fun onServiceDisconnected() {
            Log.i(LOG_ID, "Mi Fitness service disconnected")
            clearNodeState()
        }
    }

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        if (sdkReady) {
            ensureServiceListener()
            return
        }
        try {
            nodeApi = Wearable.getNodeApi(app)
            authApi = Wearable.getAuthApi(app)
            messageApi = Wearable.getMessageApi(app)
            notifyApi = Wearable.getNotifyApi(app)
            serviceApi = Wearable.getServiceApi(app)
            sdkReady = true
            Log.i(LOG_ID, "xms-wearable init ok")
            ensureServiceListener()
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            sdkReady = false
            Log.stack(LOG_ID, "xms-wearable init failed", th)
        }
    }

    private fun ensureServiceListener() {
        val api = serviceApi ?: return
        if (!serviceListenerRegistered.compareAndSet(false, true)) return
        try {
            api.registerServiceConnectionListener(serviceListener)
            Log.i(LOG_ID, "service connection listener registered")
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            serviceListenerRegistered.set(false)
            Log.stack(LOG_ID, "registerServiceConnectionListener failed", th)
        }
    }

    fun isReady(): Boolean = sdkReady && messageApi != null

    /** Wearing / sleep from the official node query. Null means the query did not answer. */
    data class BandPresence(
        val wearing: Boolean?,
        val sleeping: Boolean?,
    )

    fun queryPresence(onResult: (BandPresence) -> Unit) {
        val nodeApi = nodeApi
        val node = currentNode
        if (nodeApi == null || node == null) {
            onResult(BandPresence(null, null))
            return
        }
        try {
            nodeApi.query(node.id, com.xiaomi.xms.wearable.node.DataItem.ITEM_WEARING)
                .addOnSuccessListener { wear ->
                    val wearing = wear?.isWearing
                    nodeApi.query(node.id, com.xiaomi.xms.wearable.node.DataItem.ITEM_SLEEP)
                        .addOnSuccessListener { sleep ->
                            onResult(BandPresence(wearing, sleep?.isSleeping))
                        }
                        .addOnFailureListener {
                            onResult(BandPresence(wearing, null))
                        }
                }
                .addOnFailureListener {
                    onResult(BandPresence(null, null))
                }
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "queryPresence threw", th)
            onResult(BandPresence(null, null))
        }
    }

    /** Drop cached node so the next send re-discovers (e.g. after send failure). */
    fun invalidateNode(reason: String) {
        if (currentNode != null) {
            Log.i(LOG_ID, "invalidate node ($reason)")
        }
        clearNodeState()
    }

    private fun clearNodeState() {
        val listened = listenerNodeId
        listenerNodeId = null
        currentNode = null
        authRequested.set(false)
        notifyAuthRequested.set(false)
        val msgApi = messageApi
        if (listened != null && msgApi != null) {
            try {
                msgApi.removeListener(listened)
            } catch (th: Throwable) {
                if (th is VirtualMachineError) throw th
            }
        }
    }

    /**
     * Discover a Mi Fitness–connected node, request auth if needed, then send.
     * @param launchApp when true, try to bring the band RPK to the foreground first.
     * @param onResult true only when sendMessage succeeded.
     */
    fun sendJson(
        frame: String,
        launchApp: Boolean = false,
        onResult: ((Boolean) -> Unit)? = null,
    ) {
        if (!sdkReady) {
            appContext?.let { init(it) }
        }
        val nodeApi = nodeApi
        val messageApi = messageApi
        if (nodeApi == null || messageApi == null) {
            Log.i(LOG_ID, "send skipped: sdk not ready")
            onResult?.invoke(false)
            return
        }
        val existing = currentNode
        if (existing != null) {
            ensureBandMessageListener(existing)
            maybeAuthAndSend(existing, frame, launchApp, onResult)
            return
        }
        pendingDuringDiscover = Pending(frame, launchApp, onResult)
        if (!connecting.compareAndSet(false, true)) {
            // Another discover in flight; pendingDuringDiscover keeps the newest frame.
            Log.i(LOG_ID, "discover in flight; queued latest frame")
            return
        }
        try {
            nodeApi.connectedNodes
                .addOnSuccessListener { nodes ->
                    connecting.set(false)
                    val pending = pendingDuringDiscover
                    pendingDuringDiscover = null
                    if (nodes.isNullOrEmpty()) {
                        currentNode = null
                        Log.i(LOG_ID, "no connected Xiaomi wear node (is Mi Fitness paired?)")
                        pending?.onResult?.invoke(false)
                        return@addOnSuccessListener
                    }
                    val node = nodes[0]
                    currentNode = node
                    Log.i(LOG_ID, "node ${node.name} / ${node.id}")
                    ensureBandMessageListener(node)
                    if (pending != null) {
                        maybeAuthAndSend(node, pending.frame, pending.launchApp, pending.onResult)
                    }
                }
                .addOnFailureListener { e ->
                    connecting.set(false)
                    val pending = pendingDuringDiscover
                    pendingDuringDiscover = null
                    Log.stack(LOG_ID, "connectedNodes failed", e)
                    pending?.onResult?.invoke(false)
                }
        } catch (th: Throwable) {
            connecting.set(false)
            val pending = pendingDuringDiscover
            pendingDuringDiscover = null
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "connectedNodes threw", th)
            pending?.onResult?.invoke(false)
        }
    }

    private fun maybeAuthAndSend(
        node: Node,
        frame: String,
        launchApp: Boolean,
        onResult: ((Boolean) -> Unit)?,
    ) {
        val authApi = authApi
        if (authApi == null) {
            doSend(node, frame, launchApp, onResult)
            return
        }
        try {
            authApi.checkPermission(node.id, Permission.DEVICE_MANAGER)
                .addOnSuccessListener { granted ->
                    if (granted == true) {
                        doSend(node, frame, launchApp, onResult)
                    } else if (authRequested.compareAndSet(false, true)) {
                        Log.i(LOG_ID, "requesting DEVICE_MANAGER via Mi Fitness")
                        authApi.requestPermission(node.id, Permission.DEVICE_MANAGER)
                            .addOnSuccessListener {
                                doSend(node, frame, launchApp, onResult)
                            }
                            .addOnFailureListener { e ->
                                Log.stack(LOG_ID, "requestPermission failed", e)
                                // Still try send — some firmware allows after partial auth.
                                doSend(node, frame, launchApp, onResult)
                            }
                    } else {
                        doSend(node, frame, launchApp, onResult)
                    }
                }
                .addOnFailureListener { e ->
                    Log.stack(LOG_ID, "checkPermission failed", e)
                    doSend(node, frame, launchApp, onResult)
                }
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "auth threw", th)
            doSend(node, frame, launchApp, onResult)
        }
    }

    private fun ensureBandMessageListener(node: Node) {
        val messageApi = messageApi ?: return
        val already = listenerNodeId
        if (already == node.id) return
        if (already != null) {
            try {
                messageApi.removeListener(already)
            } catch (th: Throwable) {
                if (th is VirtualMachineError) throw th
            }
            listenerNodeId = null
        }
        try {
            messageApi.addListener(node.id, bandMessageListener)
                .addOnSuccessListener {
                    listenerNodeId = node.id
                    Log.i(LOG_ID, "band message listener ok")
                }
                .addOnFailureListener { e ->
                    val msg = e.message.orEmpty()
                    if (msg.contains("You have registered", ignoreCase = true)) {
                        listenerNodeId = node.id
                        Log.i(LOG_ID, "band message listener already registered")
                    } else {
                        Log.stack(LOG_ID, "addListener failed", e)
                    }
                }
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "addListener threw", th)
        }
    }

    private fun doSend(
        node: Node,
        frame: String,
        launchApp: Boolean,
        onResult: ((Boolean) -> Unit)?,
    ) {
        val nodeApi = nodeApi
        val messageApi = messageApi ?: run {
            onResult?.invoke(false)
            return
        }
        ensureBandMessageListener(node)
        if (launchApp && nodeApi != null) {
            try {
                nodeApi.launchWearApp(node.id, XiaomiBandProtocol.WEAR_ENTRY_ROUTE)
                    .addOnSuccessListener {
                        Log.i(LOG_ID, "launchWearApp ok → send after ${LAUNCH_SETTLE_MS}ms")
                        mainHandler.postDelayed({
                            sendBytes(node, frame, messageApi, onResult)
                        }, LAUNCH_SETTLE_MS)
                    }
                    .addOnFailureListener { e ->
                        // RPK may already be reachable; still attempt send.
                        Log.i(LOG_ID, "launchWearApp failed (${e.message}); send anyway")
                        sendBytes(node, frame, messageApi, onResult)
                    }
                return
            } catch (th: Throwable) {
                if (th is VirtualMachineError) throw th
                Log.stack(LOG_ID, "launchWearApp threw", th)
            }
        }
        sendBytes(node, frame, messageApi, onResult)
    }

    private fun sendBytes(
        node: Node,
        frame: String,
        messageApi: MessageApi,
        onResult: ((Boolean) -> Unit)?,
    ) {
        val bytes = frame.toByteArray(StandardCharsets.UTF_8)
        try {
            messageApi.sendMessage(node.id, bytes)
                .addOnSuccessListener {
                    Log.i(LOG_ID, "send ok ${bytes.size}B")
                    onResult?.invoke(true)
                }
                .addOnFailureListener { e ->
                    val msg = e.message.orEmpty()
                    if (msg.contains("fingerprint", ignoreCase = true) ||
                        msg.contains("Signature", ignoreCase = true)
                    ) {
                        Log.e(
                            LOG_ID,
                            "signature mismatch: APK and band RPK must share package " +
                                "com.zkcarl.zhitang AND the same signing cert. " +
                                "Re-sign/rebuild RPK from everyone.keystore (see vela-band9pro README)."
                        )
                    }
                    Log.stack(LOG_ID, "sendMessage failed", e)
                    // Drop cached node so the next push re-discovers.
                    currentNode = null
                    onResult?.invoke(false)
                }
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "sendMessage threw", th)
            currentNode = null
            onResult?.invoke(false)
        }
    }

    /**
     * Show [title] / [message] on the band. Does not open the 知糖 RPK.
     * Official NotifyApi: the band shows the text; the wear app is not notified.
     */
    fun sendNotify(
        title: String,
        message: String,
        onResult: ((Boolean) -> Unit)? = null,
    ) {
        if (!sdkReady) {
            appContext?.let { init(it) }
        }
        val nodeApi = nodeApi
        val notifyApi = notifyApi
        if (nodeApi == null || notifyApi == null) {
            Log.i(LOG_ID, "notify skipped: sdk not ready")
            onResult?.invoke(false)
            return
        }
        val existing = currentNode
        if (existing != null) {
            maybeNotify(existing, title, message, notifyApi, onResult)
            return
        }
        try {
            nodeApi.connectedNodes
                .addOnSuccessListener { nodes ->
                    if (nodes.isNullOrEmpty()) {
                        Log.i(LOG_ID, "notify skipped: no connected Xiaomi wear node")
                        onResult?.invoke(false)
                        return@addOnSuccessListener
                    }
                    val node = nodes[0]
                    currentNode = node
                    maybeNotify(node, title, message, notifyApi, onResult)
                }
                .addOnFailureListener { e ->
                    Log.stack(LOG_ID, "notify connectedNodes failed", e)
                    onResult?.invoke(false)
                }
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "notify connectedNodes threw", th)
            onResult?.invoke(false)
        }
    }

    private fun maybeNotify(
        node: Node,
        title: String,
        message: String,
        notifyApi: NotifyApi,
        onResult: ((Boolean) -> Unit)?,
    ) {
        val authApi = authApi
        if (authApi == null) {
            postNotify(node, title, message, notifyApi, onResult)
            return
        }
        try {
            authApi.checkPermission(node.id, Permission.NOTIFY)
                .addOnSuccessListener { granted ->
                    if (granted == true) {
                        postNotify(node, title, message, notifyApi, onResult)
                    } else if (notifyAuthRequested.compareAndSet(false, true)) {
                        Log.i(LOG_ID, "requesting NOTIFY via Mi Fitness")
                        authApi.requestPermission(node.id, Permission.DEVICE_MANAGER, Permission.NOTIFY)
                            .addOnSuccessListener {
                                postNotify(node, title, message, notifyApi, onResult)
                            }
                            .addOnFailureListener { e ->
                                Log.stack(LOG_ID, "NOTIFY permission failed", e)
                                postNotify(node, title, message, notifyApi, onResult)
                            }
                    } else {
                        postNotify(node, title, message, notifyApi, onResult)
                    }
                }
                .addOnFailureListener { e ->
                    Log.stack(LOG_ID, "check NOTIFY failed", e)
                    postNotify(node, title, message, notifyApi, onResult)
                }
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "notify auth threw", th)
            postNotify(node, title, message, notifyApi, onResult)
        }
    }

    private fun postNotify(
        node: Node,
        title: String,
        message: String,
        notifyApi: NotifyApi,
        onResult: ((Boolean) -> Unit)?,
    ) {
        try {
            notifyApi.sendNotify(node.id, title, message)
                .addOnSuccessListener { status ->
                    val ok = status?.isSuccess == true
                    Log.i(LOG_ID, "notify ${if (ok) "ok" else "rejected"} code=${status?.code}")
                    onResult?.invoke(ok)
                }
                .addOnFailureListener { e ->
                    Log.stack(LOG_ID, "sendNotify failed", e)
                    onResult?.invoke(false)
                }
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "sendNotify threw", th)
            onResult?.invoke(false)
        }
    }

    fun release() {
        connecting.set(false)
        pendingDuringDiscover = null
        onBridgeReady = null
        onBandSyncRequest = null
        keepalivePlayUntil = 0L
        clearNodeState()
        val api = serviceApi
        if (serviceListenerRegistered.compareAndSet(true, false) && api != null) {
            try {
                api.unregisterServiceConnectionListener(serviceListener)
            } catch (th: Throwable) {
                if (th is VirtualMachineError) throw th
            }
        }
    }
    }
}
