package com.zkcarl.zhitang.xiaomi

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.SystemClock
import android.text.format.DateFormat
import com.zkcarl.zhitang.Log
import org.json.JSONObject
import java.io.InputStream
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 知糖 holds the Band 9 Pro Bluetooth Classic link itself.
 *
 * The band accepts one host. Mi Fitness and Gadgetbridge must release it
 * before this link can authenticate with the user's own auth key.
 */
object XiaomiBandHost {
    private const val LOG_ID = "XiaomiBandHost"
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private const val APP_ID = "com.zkcarl.zhitang"
    private const val LAUNCH_TARGET = "/pages/index"
    private const val STATUS_CONNECTED = 1
    private const val KEEPALIVE_MS = 20_000L

    enum class LinkState { OFF, CONNECTING, READY, FAILED }

    data class BandSnapshot(
        val battery: Int? = null,
        val charging: Boolean? = null,
        val firmware: String = "",
        val model: String = "",
        val serial: String = "",
        val wearing: Boolean? = null,
        val sleeping: Boolean? = null,
        val updatedAt: Long = 0L,
    )

    @Volatile var state: LinkState = LinkState.OFF
        private set
    @Volatile var detail: String = ""
        private set
    @Volatile var snapshot: BandSnapshot = BandSnapshot()
        private set
    @Volatile var lastDrop: String = ""
        private set

    private val wanted = AtomicBoolean(false)
    private val lock = Object()
    private var worker: Thread? = null
    private var keepalive: Thread? = null
    private var socket: BluetoothSocket? = null
    private var seq = 0
    private var keys: XiaomiBandWire.SessionKeys? = null
    private var fingerprint = ByteArray(0)
    private var wearing: Boolean? = null
    private var sleeping: Boolean? = null
    private var authLatch: CountDownLatch? = null
    private var authOk = false
    private var listLatch: CountDownLatch? = null
    private var launchLatch: CountDownLatch? = null
    private var launched = false
    private var appContext: Context? = null
    private var linkReceiver: BroadcastReceiver? = null
    private var bandMac: String = ""
    private var connectedAtElapsed = 0L
    private var lastRxElapsed = 0L
    private var lastTxElapsed = 0L
    private var rxFrames = 0
    private var txFrames = 0
    private var quietNotifyReady = false
    private var lastSystemReply = ""

    fun start(context: Context) {
        val app = context.applicationContext
        if (!XiaomiBandPushSettings.isAppHost(app)) {
            stop()
            return
        }
        appContext = app
        watchLink(app)
        if (!wanted.compareAndSet(false, true)) return
        Log.i(LOG_ID, "host start")
        worker = Thread({ loop(app) }, "xiaomi-band-host").also {
            it.isDaemon = true
            it.start()
        }
    }

    fun stop() {
        if (wanted.get() || state != LinkState.OFF) {
            noteDrop("local stop", null)
        }
        wanted.set(false)
        closeSocket()
        worker?.interrupt()
        worker = null
        stopKeepalive()
        setState(LinkState.OFF, "")
    }

    fun isReady(): Boolean = state == LinkState.READY

    fun wearingNow(): Boolean? = wearing

    fun sleepingNow(): Boolean? = sleeping

    /**
     * Deliver one JSON frame to the band app. [launch] opens 知糖 first so the
     * app can write the watch-face file. Automatic pushes pass false.
     */
    fun send(context: Context, frame: String, launch: Boolean): Boolean {
        start(context)
        if (!awaitReady(20_000L)) {
            Log.w(LOG_ID, "send skipped: band link not ready (${linkSummary()})")
            return false
        }
        return synchronized(lock) {
            try {
                if (launch) {
                    if (!ensureFingerprint()) return false
                    launched = false
                    launchLatch = CountDownLatch(1)
                    writeCommand(
                        XiaomiBandWire.launchCommand(APP_ID, fingerprint, LAUNCH_TARGET),
                        encrypted = true,
                    )
                    val opened = launchLatch?.await(4, TimeUnit.SECONDS) == true && launched
                    if (!opened) Log.w(LOG_ID, "band did not confirm 知糖 launch; sending anyway")
                    Thread.sleep(1_000L)
                } else if (fingerprint.isEmpty()) {
                    ensureFingerprint()
                }
                writeCommand(
                    XiaomiBandWire.appMessageCommand(APP_ID, fingerprint, frame),
                    encrypted = true,
                )
                if (launch) {
                    writeCommand(
                        XiaomiBandWire.phoneStatusCommand(APP_ID, fingerprint, STATUS_CONNECTED),
                        encrypted = true,
                    )
                }
                true
            } catch (th: Throwable) {
                if (th is VirtualMachineError) throw th
                Log.stack(LOG_ID, "send failed ${linkSummary()}", th)
                noteDrop("send failed: ${th.javaClass.simpleName}", th)
                closeSocket()
                false
            }
        }
    }

    /** Band notifications are not used to carry the glucose reading. */
    fun notifyReading(context: Context, title: String, body: String): Boolean {
        Log.i(LOG_ID, "band notification skipped")
        return false
    }

    fun refreshState(context: Context) {
        refreshInfo(context)
    }

    fun refreshInfo(context: Context) {
        start(context)
        if (!isReady()) return
        synchronized(lock) {
            try {
                requestBandInfo()
            } catch (th: Throwable) {
                if (th is VirtualMachineError) throw th
                Log.stack(LOG_ID, "band info request failed ${linkSummary()}", th)
            }
        }
    }

    private fun loop(context: Context) {
        var backoff = 2_000L
        while (wanted.get()) {
            if (!XiaomiBandPushSettings.isEnabled(context) || !XiaomiBandPushSettings.isAppHost(context)) {
                Log.i(LOG_ID, "host loop exit: push or host switch is off")
                break
            }
            val mac = XiaomiBandPushSettings.bandMac(context)
            val key = XiaomiBandWire.authKeyBytes(XiaomiBandPushSettings.authKey(context))
            bandMac = mac
            if (mac.isEmpty() || key == null) {
                setState(LinkState.FAILED, "missing")
                Log.w(LOG_ID, "host waiting: address or key missing")
                sleep(3_000L)
                continue
            }
            try {
                setState(LinkState.CONNECTING, "")
                Log.i(LOG_ID, "connecting mac=$mac backoff=${backoff}ms ${bluetoothSummary(context)}")
                connectAndServe(context, mac, key)
                backoff = 2_000L
            } catch (th: Throwable) {
                if (th is VirtualMachineError) throw th
                val why = th.message?.take(160).orEmpty().ifBlank { th.javaClass.simpleName }
                noteDrop("link ended: ${th.javaClass.simpleName}: $why", th)
                Log.stack(LOG_ID, "band link ended ${linkSummary()}", th)
                setState(LinkState.FAILED, "link")
            } finally {
                closeSocket()
                keys = null
                stopKeepalive()
            }
            if (!wanted.get()) break
            Log.i(LOG_ID, "reconnect in ${backoff}ms lastDrop=$lastDrop")
            sleep(backoff)
            backoff = (backoff * 2).coerceAtMost(30_000L)
        }
        wanted.set(false)
        if (state != LinkState.OFF) setState(LinkState.OFF, "")
    }

    @SuppressLint("MissingPermission")
    private fun connectAndServe(context: Context, mac: String, authKey: ByteArray) {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
            ?: throw IllegalStateException("no bluetooth adapter")
        if (!adapter.isEnabled) throw IllegalStateException("bluetooth off")
        try {
            adapter.cancelDiscovery()
        } catch (_: SecurityException) {
        }
        val device = adapter.getRemoteDevice(mac)
        val connected = openSocket(device)
        socket = connected
        val input = connected.inputStream
        seq = 0
        keys = null
        fingerprint = ByteArray(0)
        wearing = null
        sleeping = null
        snapshot = BandSnapshot()
        quietNotifyReady = false
        authOk = false
        authLatch = CountDownLatch(1)
        connectedAtElapsed = SystemClock.elapsedRealtime()
        lastRxElapsed = connectedAtElapsed
        lastTxElapsed = connectedAtElapsed
        rxFrames = 0
        txFrames = 0
        synchronized(lock) { writeRaw(XiaomiBandWire.SESSION_CONFIG) }
        val phoneNonce = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
        var pending = ByteArray(0)
        var nonceSent = false
        val deadline = System.currentTimeMillis() + 15_000L
        while (wanted.get() && System.currentTimeMillis() < deadline && !authOk) {
            pending = readMore(input, pending)
            val taken = XiaomiBandWire.takeFrames(pending)
            pending = taken.second
            for (frame in taken.first) {
                handleFrame(frame, authKey, phoneNonce, nonceSent)
                if (frame.type == XiaomiBandWire.TYPE_SESSION && !nonceSent) {
                    synchronized(lock) {
                        writeCommand(XiaomiBandWire.phoneNonceCommand(phoneNonce), encrypted = false)
                    }
                    nonceSent = true
                }
            }
            if (nonceSent && authLatch?.count == 0L) break
        }
        if (!authOk) throw IllegalStateException("auth failed")
        setState(LinkState.READY, "")
        synchronized(lock) {
            writeCommand(
                XiaomiBandWire.clockCommand(
                    Calendar.getInstance(),
                    java.util.TimeZone.getDefault().id,
                    DateFormat.is24HourFormat(context),
                ),
                encrypted = true,
            )
            requestBandInfo()
            writeCommand(XiaomiBandWire.rpkListCommand(), encrypted = true)
        }
        Log.i(LOG_ID, "band authenticated ${linkSummary()}")
        startKeepalive()
        XiaomiBandGlucosePush.flush("reconnect")
        while (wanted.get() && connected.isConnected) {
            pending = readMore(input, pending)
            val taken = XiaomiBandWire.takeFrames(pending)
            pending = taken.second
            if (taken.first.isEmpty() && pending.isEmpty() && !connected.isConnected) break
            for (frame in taken.first) {
                handleFrame(frame, authKey, phoneNonce, true)
            }
        }
        if (wanted.get()) {
            throw IllegalStateException("band socket no longer connected")
        }
    }

    private fun handleFrame(
        frame: XiaomiBandWire.Frame,
        authKey: ByteArray,
        phoneNonce: ByteArray,
        nonceAlreadySent: Boolean,
    ) {
        lastRxElapsed = SystemClock.elapsedRealtime()
        rxFrames++
        if (frame.type == XiaomiBandWire.TYPE_ACK) return
        if (frame.type != XiaomiBandWire.TYPE_DATA || frame.body.size < 2) {
            Log.i(LOG_ID, "rx type=${frame.type} seq=${frame.seq} len=${frame.body.size}")
            return
        }
        synchronized(lock) { writeRaw(XiaomiBandWire.ack(frame.seq)) }
        val opcode = frame.body[1].toInt() and 0xff
        var payload = frame.body.copyOfRange(2, frame.body.size)
        val session = keys
        if (opcode == XiaomiBandWire.OPCODE_ENCRYPTED) {
            if (session == null) {
                Log.w(LOG_ID, "encrypted frame before session key seq=${frame.seq}")
                return
            }
            payload = XiaomiBandWire.decrypt(session.decKey, payload)
        }
        val command = XiaomiBandWire.parseCommand(payload) ?: run {
            Log.w(LOG_ID, "unparsed band command seq=${frame.seq} bytes=${payload.size}")
            return
        }
        if (command.type == XiaomiBandWire.CMD_AUTH && command.subtype == XiaomiBandWire.AUTH_NONCE) {
            val watch = command.watchNonce ?: return
            val derived = XiaomiBandWire.derive(authKey, phoneNonce, watch.nonce)
            if (!XiaomiBandWire.watchHmacMatches(derived, watch, phoneNonce)) {
                Log.w(LOG_ID, "band auth rejected the saved key")
                authOk = false
                authLatch?.countDown()
                return
            }
            keys = derived
            val region = Locale.getDefault().country.ifBlank { "CN" }
            synchronized(lock) {
                writeCommand(
                    XiaomiBandWire.authConfirmCommand(
                        derived,
                        phoneNonce,
                        watch.nonce,
                        Build.MODEL ?: "Android",
                        region,
                    ),
                    encrypted = false,
                )
            }
            return
        }
        if (command.type == XiaomiBandWire.CMD_AUTH && command.subtype == XiaomiBandWire.AUTH_CONFIRM) {
            authOk = keys != null
            authLatch?.countDown()
            return
        }
        if (!nonceAlreadySent) return
        if (command.type == XiaomiBandWire.CMD_SYSTEM) {
            lastSystemReply = "subtype=${command.subtype} fields=${command.systemFields.ifBlank { "-" }}"
            Log.i(
                LOG_ID,
                "system reply $lastSystemReply worn=${command.wearing} sleep=${command.sleeping} " +
                    "battery=${command.battery} fw=${command.firmware.ifBlank { "-" }}",
            )
        }
        rememberBandInfo(command)
        if (command.apps.isNotEmpty()) {
            command.apps.firstOrNull { it.packageName == APP_ID }?.let {
                fingerprint = it.fingerprint
                Log.i(LOG_ID, "found 知糖 on band, fingerprint ${it.fingerprint.size}B")
            }
            listLatch?.countDown()
        }
        if (command.subtype == XiaomiBandWire.RPK_LAUNCHED &&
            (command.launchedPackage.isEmpty() || command.launchedPackage == APP_ID)
        ) {
            launched = true
            launchLatch?.countDown()
        }
        if (command.subtype == XiaomiBandWire.RPK_LAUNCHED && command.statusPackage == APP_ID) {
            replyStatus(command.statusPackage)
        }
        if (command.type == XiaomiBandWire.CMD_RPK && command.subtype == 6 &&
            command.statusPackage == APP_ID
        ) {
            replyStatus(APP_ID)
        }
        if (command.subtype == XiaomiBandWire.RPK_FROM_BAND && command.messagePackage == APP_ID) {
            val type = try {
                JSONObject(command.message).optString("type")
            } catch (_: Throwable) {
                ""
            }
            if (type == "sync") {
                Log.i(LOG_ID, "band sync")
                XiaomiBandGlucosePush.flush("band-sync")
            }
        }
    }

    private fun rememberBandInfo(command: XiaomiBandWire.BandCommand) {
        var changed = false
        if (command.wearing != null) {
            wearing = command.wearing
            changed = true
        }
        if (command.sleeping != null) {
            sleeping = command.sleeping
            changed = true
        }
        val current = snapshot
        val next = current.copy(
            battery = command.battery ?: current.battery,
            charging = command.charging ?: current.charging,
            firmware = command.firmware.ifBlank { current.firmware },
            model = command.model.ifBlank { current.model },
            serial = command.serial.ifBlank { current.serial },
            wearing = wearing,
            sleeping = sleeping,
            updatedAt = if (changed || command.battery != null || command.firmware.isNotEmpty() ||
                command.model.isNotEmpty() || command.serial.isNotEmpty()
            ) {
                System.currentTimeMillis()
            } else {
                current.updatedAt
            },
        )
        if (next != current) {
            snapshot = next
            if (command.battery != null || command.firmware.isNotEmpty() || command.model.isNotEmpty()) {
                Log.i(
                    LOG_ID,
                    "band info battery=${next.battery} charging=${next.charging} " +
                        "fw=${next.firmware} model=${next.model} worn=${next.wearing} sleep=${next.sleeping}",
                )
            }
        }
    }

    private fun requestBandInfo() {
        writeCommand(XiaomiBandWire.deviceStateCommand(), encrypted = true)
        writeCommand(XiaomiBandWire.batteryCommand(), encrypted = true)
        writeCommand(XiaomiBandWire.deviceInfoCommand(), encrypted = true)
    }

    private fun askQuietScreen() {
        writeCommand(XiaomiBandWire.notificationScreenCommand(false), encrypted = true)
        writeCommand(XiaomiBandWire.notificationWakeCommand(false), encrypted = true)
        if (!quietNotifyReady) {
            quietNotifyReady = true
            Log.i(LOG_ID, "asked band to keep the screen off for notifications")
        }
    }

    private fun startKeepalive() {
        stopKeepalive()
        keepalive = Thread({
            while (wanted.get() && isReady()) {
                sleep(KEEPALIVE_MS)
                if (!wanted.get() || !isReady()) break
                val idleRx = SystemClock.elapsedRealtime() - lastRxElapsed
                synchronized(lock) {
                    try {
                        requestBandInfo()
                        Log.i(LOG_ID, "keepalive ${linkSummary()} idleRx=${idleRx}ms")
                    } catch (th: Throwable) {
                        if (th is VirtualMachineError) throw th
                        noteDrop("keepalive failed: ${th.javaClass.simpleName}", th)
                        Log.stack(LOG_ID, "keepalive failed ${linkSummary()}", th)
                        closeSocket()
                    }
                }
            }
        }, "xiaomi-band-keepalive").also {
            it.isDaemon = true
            it.start()
        }
    }

    private fun stopKeepalive() {
        keepalive?.interrupt()
        keepalive = null
    }

    private fun replyStatus(packageName: String) {
        if (packageName != APP_ID || !isReady()) return
        synchronized(lock) {
            try {
                writeCommand(
                    XiaomiBandWire.phoneStatusCommand(APP_ID, fingerprint, STATUS_CONNECTED),
                    encrypted = true,
                )
            } catch (th: Throwable) {
                if (th is VirtualMachineError) throw th
                Log.stack(LOG_ID, "phone status reply failed ${linkSummary()}", th)
            }
        }
    }

    private fun ensureFingerprint(): Boolean {
        if (fingerprint.isNotEmpty()) return true
        listLatch = CountDownLatch(1)
        writeCommand(XiaomiBandWire.rpkListCommand(), encrypted = true)
        listLatch?.await(4, TimeUnit.SECONDS)
        if (fingerprint.isEmpty()) {
            Log.w(LOG_ID, "知糖 is not installed on the band")
            return false
        }
        return true
    }

    private fun awaitReady(timeoutMs: Long): Boolean {
        val end = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < end) {
            if (isReady()) return true
            if (!wanted.get()) return false
            Thread.sleep(200L)
        }
        return isReady()
    }

    private fun writeCommand(command: ByteArray, encrypted: Boolean) {
        val session = keys
        val payload = if (encrypted) {
            val key = session?.encKey ?: throw IllegalStateException("session key missing")
            XiaomiBandWire.encrypt(key, command)
        } else {
            command
        }
        val opcode = if (encrypted) XiaomiBandWire.OPCODE_ENCRYPTED else XiaomiBandWire.OPCODE_PLAIN
        val frame = XiaomiBandWire.dataFrame(seq and 0xff, XiaomiBandWire.CHANNEL_PROTO, opcode, payload)
        seq = (seq + 1) and 0xff
        writeRaw(frame)
    }

    private fun writeRaw(bytes: ByteArray) {
        val out = socket?.outputStream ?: throw IllegalStateException("socket closed")
        out.write(bytes)
        out.flush()
        lastTxElapsed = SystemClock.elapsedRealtime()
        txFrames++
    }

    private fun readMore(input: InputStream, pending: ByteArray): ByteArray {
        val buf = ByteArray(2048)
        val n = input.read(buf)
        if (n < 0) throw IllegalStateException("band closed the link")
        if (n == 0) return pending
        return pending + buf.copyOf(n)
    }

    @SuppressLint("MissingPermission")
    private fun openSocket(device: BluetoothDevice): BluetoothSocket {
        val attempts = ArrayList<BluetoothSocket>()
        try {
            attempts.add(device.createRfcommSocketToServiceRecord(SPP_UUID))
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.w(LOG_ID, "spp uuid socket unavailable: ${th.javaClass.simpleName}")
        }
        try {
            val method = device.javaClass.getMethod("createRfcommSocket", Int::class.javaPrimitiveType)
            attempts.add(method.invoke(device, 5) as BluetoothSocket)
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.w(LOG_ID, "rfcomm channel 5 unavailable: ${th.javaClass.simpleName}")
        }
        var last: Throwable? = null
        for ((index, candidate) in attempts.withIndex()) {
            try {
                candidate.connect()
                attempts.filter { it !== candidate }.forEach { runCatching { it.close() } }
                Log.i(LOG_ID, "socket connected attempt=$index")
                return candidate
            } catch (th: Throwable) {
                if (th is VirtualMachineError) throw th
                last = th
                Log.w(LOG_ID, "socket attempt=$index failed: ${th.javaClass.simpleName}: ${th.message?.take(120)}")
                runCatching { candidate.close() }
            }
        }
        throw last ?: IllegalStateException("band socket failed")
    }

    private fun closeSocket() {
        val current = socket
        socket = null
        if (current != null) runCatching { current.close() }
        authLatch?.countDown()
        listLatch?.countDown()
        launchLatch?.countDown()
    }

    private fun watchLink(context: Context) {
        if (linkReceiver != null) return
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val action = intent?.action ?: return
                val device = if (Build.VERSION.SDK_INT >= 33) {
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                }
                val address = device?.address.orEmpty()
                if (bandMac.isNotEmpty() && address.isNotEmpty() && !address.equals(bandMac, ignoreCase = true)) {
                    return
                }
                Log.w(LOG_ID, "bluetooth $action address=$address ${linkSummary()}")
                if (action == BluetoothDevice.ACTION_ACL_DISCONNECTED) {
                    noteDrop("bluetooth acl disconnected", null)
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(android.bluetooth.BluetoothAdapter.ACTION_STATE_CHANGED)
        }
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        linkReceiver = receiver
    }

    private fun noteDrop(reason: String, th: Throwable?) {
        val line = "$reason | ${linkSummary()}"
        lastDrop = line
        if (th == null) Log.w(LOG_ID, "drop $line")
    }

    private fun linkSummary(): String {
        val now = SystemClock.elapsedRealtime()
        val up = if (connectedAtElapsed == 0L) 0L else now - connectedAtElapsed
        val rxAge = if (lastRxElapsed == 0L) -1L else now - lastRxElapsed
        val txAge = if (lastTxElapsed == 0L) -1L else now - lastTxElapsed
        val connected = socket?.isConnected == true
        return "state=$state detail=$detail up=${up}ms rxAge=${rxAge}ms txAge=${txAge}ms " +
            "rx=$rxFrames tx=$txFrames socket=$connected mac=${bandMac.ifBlank { "-" }} " +
            "lastSystem=${lastSystemReply.ifBlank { "-" }}"
    }

    private fun bluetoothSummary(context: Context): String {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        return "bt=${adapter?.isEnabled} bonded=${runCatching { adapter?.bondedDevices?.size }.getOrNull()}"
    }

    private fun setState(next: LinkState, why: String) {
        if (state != next || detail != why) {
            Log.i(LOG_ID, "state $state -> $next ${why.ifBlank { "" }}".trim())
        }
        state = next
        detail = why
    }

    private fun sleep(ms: Long) {
        try {
            Thread.sleep(ms)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }
}
