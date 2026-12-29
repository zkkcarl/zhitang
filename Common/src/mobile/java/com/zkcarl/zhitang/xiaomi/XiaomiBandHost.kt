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
 *
 * SPP v2 accepts data packets strictly in sequence. The band's transmit
 * window is often 3, and every data frame from the band needs an ACK or the
 * link is dropped.
 */
object XiaomiBandHost {
    private const val LOG_ID = "XiaomiBandHost"
    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    private const val APP_ID = "com.zkcarl.zhitang"
    private const val STATUS_CONNECTED = 1
    private const val KEEPALIVE_MS = 20_000L
    private const val DEFAULT_TX_WINDOW = 3
    private const val DEFAULT_SEND_TIMEOUT_MS = 10_000
    private const val MAX_SEND_TIMEOUTS = 3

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
    @Volatile var installProgress: String = ""
        private set

    private val wanted = AtomicBoolean(false)
    private val installActive = AtomicBoolean(false)
    private val writeLock = Object()
    private val windowLock = Object()
    private var worker: Thread? = null
    private var reader: Thread? = null
    private var keepalive: Thread? = null
    private var resender: Thread? = null
    private var socket: BluetoothSocket? = null
    private val sendWindow = XiaomiBandSendWindow()
    private var txWindow = DEFAULT_TX_WINDOW
    private var sendTimeoutMs = DEFAULT_SEND_TIMEOUT_MS
    private var maxPacketSize = 0
    private val installLock = Object()
    @Volatile private var installWait: CountDownLatch? = null
    @Volatile private var installReply: XiaomiBandWire.BandCommand? = null
    private var oldestUnackedAt = 0L
    private var sendTimeouts = 0
    private var keys: XiaomiBandWire.SessionKeys? = null
    @Volatile private var fingerprint = ByteArray(0)
    private var wearing: Boolean? = null
    private var sleeping: Boolean? = null
    private var sessionLatch: CountDownLatch? = null
    private var authLatch: CountDownLatch? = null
    private var authOk = false
    private var listLatch: CountDownLatch? = null
    private var appContext: Context? = null
    private var linkReceiver: BroadcastReceiver? = null
    private var bandMac: String = ""
    private var connectedAtElapsed = 0L
    private var lastRxElapsed = 0L
    private var lastTxElapsed = 0L
    private var rxFrames = 0
    private var txFrames = 0
    private var lastSystemReply = ""
    @Volatile private var readerFailure: Throwable? = null

    fun start(context: Context) {
        val app = context.applicationContext
        if ((!XiaomiBandPushSettings.isEnabled(app) || !XiaomiBandPushSettings.isAppHost(app)) &&
            !installActive.get()
        ) {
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
        stopResender()
        setState(LinkState.OFF, "")
    }

    fun isReady(): Boolean = state == LinkState.READY

    /**
     * Deliver one JSON frame to the band app. Automatic pushes leave 知糖 closed.
     */
    fun send(context: Context, frame: String): Boolean {
        start(context)
        if (!awaitReady(20_000L)) {
            Log.w(LOG_ID, "send skipped: band link not ready (${linkSummary()})")
            return false
        }
        return try {
            if (fingerprint.isEmpty() && !ensureFingerprint()) {
                Log.w(LOG_ID, "send skipped: 知糖 fingerprint missing ${linkSummary()}")
                return false
            }
            writeCommand(
                XiaomiBandWire.appMessageCommand(APP_ID, fingerprint, frame),
                encrypted = true,
            )
            true
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "send failed ${linkSummary()}", th)
            false
        }
    }

    data class InstallResult(val ok: Boolean, val detail: String)

    /**
     * Install one RPK or watch face. Success is the band install result.
     * Automatic glucose pushes keep 知糖 closed; this call does the same.
     */
    fun install(context: Context, bytes: ByteArray): InstallResult {
        val info = try {
            XiaomiBandPackage.inspect(bytes)
        } catch (th: Throwable) {
            return InstallResult(false, th.message ?: "file")
        }
        synchronized(installLock) {
            installActive.set(true)
            installProgress = "connecting"
            try {
                start(context)
                if (!awaitReady(20_000L)) {
                    return InstallResult(false, "link")
                }
                return installLocked(info)
            } catch (th: Throwable) {
                if (th is VirtualMachineError) throw th
                Log.stack(LOG_ID, "install failed ${linkSummary()}", th)
                return InstallResult(false, th.message ?: "install")
            } finally {
                installProgress = ""
                installActive.set(false)
                if (!XiaomiBandPushSettings.isEnabled(context)) stop()
            }
        }
    }

    fun refreshInfo(context: Context) {
        start(context)
        if (!isReady()) return
        try {
            requestBandInfo()
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "band info request failed ${linkSummary()}", th)
        }
    }

    private fun loop(context: Context) {
        var backoff = 2_000L
        while (wanted.get()) {
            if ((!XiaomiBandPushSettings.isEnabled(context) || !XiaomiBandPushSettings.isAppHost(context)) &&
                !installActive.get()
            ) {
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
                stopResender()
                reader?.interrupt()
                reader = null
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
        sendWindow.clear()
        txWindow = DEFAULT_TX_WINDOW
        sendTimeoutMs = DEFAULT_SEND_TIMEOUT_MS
        maxPacketSize = 0
        oldestUnackedAt = 0L
        sendTimeouts = 0
        keys = null
        fingerprint = ByteArray(0)
        wearing = null
        sleeping = null
        snapshot = BandSnapshot()
        authOk = false
        sessionLatch = CountDownLatch(1)
        authLatch = CountDownLatch(1)
        readerFailure = null
        connectedAtElapsed = SystemClock.elapsedRealtime()
        lastRxElapsed = connectedAtElapsed
        lastTxElapsed = connectedAtElapsed
        rxFrames = 0
        txFrames = 0
        val phoneNonce = ByteArray(16).also { java.security.SecureRandom().nextBytes(it) }
        startReader(input, authKey, phoneNonce)
        writeRaw(XiaomiBandWire.SESSION_CONFIG)
        if (sessionLatch?.await(15, TimeUnit.SECONDS) != true) {
            throw IllegalStateException("session config timed out")
        }
        writeCommand(XiaomiBandWire.phoneNonceCommand(phoneNonce), encrypted = false)
        if (authLatch?.await(15, TimeUnit.SECONDS) != true || !authOk) {
            throw IllegalStateException("auth failed")
        }
        setState(LinkState.READY, "")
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
        Log.i(LOG_ID, "band authenticated ${linkSummary()} window=$txWindow")
        startResender()
        startKeepalive()
        XiaomiBandGlucosePush.flush("reconnect")
        while (wanted.get() && reader?.isAlive == true) {
            sleep(200L)
        }
        readerFailure?.let { throw it }
        if (wanted.get()) {
            throw IllegalStateException("band socket no longer connected")
        }
    }

    private fun startReader(input: InputStream, authKey: ByteArray, phoneNonce: ByteArray) {
        reader = Thread({
            var pending = ByteArray(0)
            try {
                while (wanted.get() && socket?.isConnected == true) {
                    pending = readMore(input, pending)
                    val taken = XiaomiBandWire.takeFrames(pending)
                    pending = taken.second
                    for (frame in taken.first) {
                        handleFrame(frame, authKey, phoneNonce)
                    }
                }
            } catch (th: Throwable) {
                if (th is VirtualMachineError) throw th
                if (wanted.get()) readerFailure = th
            } finally {
                authLatch?.countDown()
                sessionLatch?.countDown()
                listLatch?.countDown()
                installWait?.countDown()
                synchronized(windowLock) { windowLock.notifyAll() }
            }
        }, "xiaomi-band-reader").also {
            it.isDaemon = true
            it.start()
        }
    }

    private fun handleFrame(
        frame: XiaomiBandWire.Frame,
        authKey: ByteArray,
        phoneNonce: ByteArray,
    ) {
        lastRxElapsed = SystemClock.elapsedRealtime()
        rxFrames++
        when (frame.type) {
            XiaomiBandWire.TYPE_ACK -> {
                onBandAck(frame.seq)
                return
            }
            XiaomiBandWire.TYPE_NACK -> {
                onBandNack(frame.seq)
                return
            }
            XiaomiBandWire.TYPE_SESSION -> {
                XiaomiBandWire.parseSessionConfig(frame.body)?.let { params ->
                    if (params.txWindow > 0) txWindow = params.txWindow.coerceIn(1, 32)
                    if (params.sendTimeoutMs > 0) sendTimeoutMs = params.sendTimeoutMs
                    if (params.maxPacketSize > 0) maxPacketSize = params.maxPacketSize
                    Log.i(
                        LOG_ID,
                        "session window=$txWindow timeout=${sendTimeoutMs}ms max=${params.maxPacketSize}",
                    )
                }
                sessionLatch?.countDown()
                return
            }
            XiaomiBandWire.TYPE_DATA -> Unit
            else -> {
                Log.i(LOG_ID, "rx type=${frame.type} seq=${frame.seq} len=${frame.body.size}")
                return
            }
        }
        if (frame.body.size < 2) {
            Log.i(LOG_ID, "rx type=${frame.type} seq=${frame.seq} len=${frame.body.size}")
            return
        }
        writeRaw(XiaomiBandWire.ack(frame.seq))
        val channel = frame.body[0].toInt() and 0xff
        val opcode = frame.body[1].toInt() and 0xff
        var payload = frame.body.copyOfRange(2, frame.body.size)
        if (channel == XiaomiBandWire.CHANNEL_MASS) {
            Log.i(LOG_ID, "mass channel seq=${frame.seq} opcode=$opcode bytes=${payload.size}")
            return
        }
        if (channel != XiaomiBandWire.CHANNEL_PROTO) {
            Log.i(LOG_ID, "rx channel=$channel seq=${frame.seq} bytes=${frame.body.size}")
            return
        }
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
            return
        }
        if (command.type == XiaomiBandWire.CMD_AUTH && command.subtype == XiaomiBandWire.AUTH_CONFIRM) {
            authOk = keys != null
            authLatch?.countDown()
            return
        }
        if (keys == null) return
        rememberInstallReply(command)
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
                rememberFingerprint(it.fingerprint)
                Log.i(LOG_ID, "found 知糖 on band, fingerprint ${it.fingerprint.size}B")
            }
            listLatch?.countDown()
        }
        if (command.type == XiaomiBandWire.CMD_RPK) {
            Log.i(
                LOG_ID,
                "rpk subtype=${command.subtype} status=${command.statusPackage.ifBlank { "-" }} " +
                    "from=${command.messagePackage.ifBlank { "-" }} sha=${fingerprint.size}B",
            )
        }
        // Opening 知糖 on the band sends 20/6. The band waits for 20/7 connected
        // before interconnect delivers messages, including the sync uplink.
        if (command.type == XiaomiBandWire.CMD_RPK &&
            command.subtype == XiaomiBandWire.RPK_LAUNCHED &&
            command.statusPackage == APP_ID
        ) {
            rememberFingerprint(command.statusFingerprint)
            replyStatus()
            XiaomiBandGlucosePush.flush("band-open")
        }
        if (command.subtype == XiaomiBandWire.RPK_FROM_BAND && command.messagePackage == APP_ID) {
            rememberFingerprint(command.messageFingerprint)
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

    private fun rememberFingerprint(sha: ByteArray) {
        if (sha.isNotEmpty()) fingerprint = sha
    }

    private fun onBandAck(sequence: Int) {
        val released = sendWindow.onAck(sequence)
        synchronized(windowLock) {
            if (sendWindow.unackedCount() == 0) {
                oldestUnackedAt = 0L
                sendTimeouts = 0
            } else if (released > 0) {
                oldestUnackedAt = SystemClock.elapsedRealtime()
                sendTimeouts = 0
            }
            windowLock.notifyAll()
        }
    }

    private fun onBandNack(expectedSequence: Int) {
        sendWindow.onNack(expectedSequence)
        Log.w(LOG_ID, "band nack, expects seq=$expectedSequence ${linkSummary()}")
        resendUnacked()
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

    private fun rememberInstallReply(command: XiaomiBandWire.BandCommand) {
        val waiting = installWait ?: return
        val interesting = command.type == XiaomiBandWire.CMD_WATCHFACE ||
            command.type == XiaomiBandWire.CMD_MASS ||
            (command.type == XiaomiBandWire.CMD_RPK &&
                (command.subtype == XiaomiBandWire.RPK_PREPARE ||
                    command.subtype == XiaomiBandWire.RPK_INSTALL_RESULT))
        if (!interesting) return
        installReply = command
        waiting.countDown()
    }

    private fun awaitInstallReply(
        timeoutMs: Long,
        match: (XiaomiBandWire.BandCommand) -> Boolean,
    ): XiaomiBandWire.BandCommand? {
        val end = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < end) {
            val latch = CountDownLatch(1)
            installReply = null
            installWait = latch
            val left = end - SystemClock.elapsedRealtime()
            if (left <= 0L) break
            latch.await(left, TimeUnit.MILLISECONDS)
            val reply = installReply
            installWait = null
            if (reply != null && match(reply)) return reply
            if (!isReady() && socket == null) return null
        }
        installWait = null
        return null
    }

    private fun installLocked(info: XiaomiBandPackage.Info): InstallResult {
        val md5 = XiaomiBandMass.md5(info.bytes)
        val massType = if (info.kind == XiaomiBandPackage.Kind.WATCHFACE) {
            XiaomiBandMass.TYPE_WATCHFACE
        } else {
            XiaomiBandMass.TYPE_QUICK_APP
        }
        installProgress = "preparing"
        val prepare = if (info.kind == XiaomiBandPackage.Kind.WATCHFACE) {
            XiaomiBandWire.watchfacePrepareCommand(info.id, info.bytes.size)
        } else {
            XiaomiBandWire.rpkPrepareCommand(info.id, info.versionCode, info.bytes.size)
        }
        val prepareReply = sendAndWait(prepare, 15_000L) { reply ->
            if (info.kind == XiaomiBandPackage.Kind.WATCHFACE) {
                reply.type == XiaomiBandWire.CMD_WATCHFACE && reply.subtype == XiaomiBandWire.FACE_PREPARE
            } else {
                reply.type == XiaomiBandWire.CMD_RPK && reply.subtype == XiaomiBandWire.RPK_PREPARE
            }
        } ?: return InstallResult(false, "prepare timeout")
        val prepareStatus = prepareReply.prepareStatus
        val ready = prepareStatus == null ||
            prepareStatus == XiaomiBandWire.PREPARE_READY ||
            prepareReply.canReplace
        if (!ready) return InstallResult(false, "prepare $prepareStatus")

        installProgress = "mass"
        val massReply = sendAndWait(
            XiaomiBandWire.massPrepareCommand(massType, md5, info.bytes.size),
            15_000L,
        ) { reply ->
            reply.type == XiaomiBandWire.CMD_MASS
        } ?: return InstallResult(false, "mass timeout")
        val massStatus = massReply.prepareStatus
        if (massStatus != null && massStatus != XiaomiBandWire.PREPARE_READY) {
            return InstallResult(false, "mass $massStatus")
        }
        val sentLength = if (massReply.remainLength in 1 until info.bytes.size) {
            info.bytes.size - massReply.remainLength
        } else {
            0
        }
        val slice = XiaomiBandMass.segmentLength(
            massReply.expectedSliceLength.takeIf { it > 6 } ?: prepareReply.expectedSliceLength,
            maxPacketSize,
        )
        val parts = XiaomiBandMass.parts(info.bytes, massType, md5, slice, sentLength)
        for ((index, part) in parts.withIndex()) {
            installProgress = "sending ${index + 1}/${parts.size}"
            writeMass(part)
        }

        installProgress = "installing"
        val result = awaitInstallReply(60_000L) { reply ->
            if (info.kind == XiaomiBandPackage.Kind.WATCHFACE) {
                reply.type == XiaomiBandWire.CMD_WATCHFACE &&
                    reply.subtype == XiaomiBandWire.FACE_INSTALL_RESULT &&
                    reply.installCode != null
            } else {
                reply.type == XiaomiBandWire.CMD_RPK &&
                    reply.subtype == XiaomiBandWire.RPK_INSTALL_RESULT &&
                    reply.installCode != null
            }
        } ?: return InstallResult(false, "install timeout")
        val code = result.installCode ?: return InstallResult(false, "install result")
        if (code != 0) return InstallResult(false, "install $code")
        if (info.kind == XiaomiBandPackage.Kind.WATCHFACE) {
            writeCommand(XiaomiBandWire.watchfaceSetCommand(info.id), encrypted = true)
        } else if (info.id == APP_ID) {
            fingerprint = ByteArray(0)
            ensureFingerprint()
        }
        Log.i(LOG_ID, "install ok kind=${info.kind} id=${info.id}")
        return InstallResult(true, info.id)
    }

    private fun sendAndWait(
        command: ByteArray,
        timeoutMs: Long,
        match: (XiaomiBandWire.BandCommand) -> Boolean,
    ): XiaomiBandWire.BandCommand? {
        var latch = CountDownLatch(1)
        installReply = null
        installWait = latch
        writeCommand(command, encrypted = true)
        val end = SystemClock.elapsedRealtime() + timeoutMs
        while (true) {
            val left = end - SystemClock.elapsedRealtime()
            if (left <= 0L) break
            latch.await(left, TimeUnit.MILLISECONDS)
            val reply = installReply
            if (reply != null && match(reply)) {
                installWait = null
                return reply
            }
            if (socket == null) break
            latch = CountDownLatch(1)
            installReply = null
            installWait = latch
        }
        installWait = null
        return null
    }

    private fun requestBandInfo() {
        writeCommand(XiaomiBandWire.deviceStateCommand(), encrypted = true)
        writeCommand(XiaomiBandWire.batteryCommand(), encrypted = true)
        writeCommand(XiaomiBandWire.deviceInfoCommand(), encrypted = true)
    }

    private fun startKeepalive() {
        stopKeepalive()
        keepalive = Thread({
            while (wanted.get() && isReady()) {
                sleep(KEEPALIVE_MS)
                if (!wanted.get() || !isReady()) break
                val idleRx = SystemClock.elapsedRealtime() - lastRxElapsed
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
        }, "xiaomi-band-keepalive").also {
            it.isDaemon = true
            it.start()
        }
    }

    private fun stopKeepalive() {
        keepalive?.interrupt()
        keepalive = null
    }

    private fun startResender() {
        stopResender()
        resender = Thread({
            while (wanted.get() && socket != null) {
                sleep(1_000L)
                val oldestAt = oldestUnackedAt
                if (oldestAt == 0L || sendWindow.unackedCount() == 0) continue
                val waited = SystemClock.elapsedRealtime() - oldestAt
                if (waited < sendTimeoutMs) continue
                val timeouts = ++sendTimeouts
                if (timeouts >= MAX_SEND_TIMEOUTS) {
                    noteDrop("no ack for seq=${sendWindow.oldestSequence()} after ${timeouts} timeouts", null)
                    closeSocket()
                    break
                }
                Log.w(LOG_ID, "resend unacked seq=${sendWindow.oldestSequence()} waited=${waited}ms")
                try {
                    resendUnacked()
                } catch (th: Throwable) {
                    if (th is VirtualMachineError) throw th
                    Log.stack(LOG_ID, "resend failed ${linkSummary()}", th)
                    closeSocket()
                    break
                }
            }
        }, "xiaomi-band-resend").also {
            it.isDaemon = true
            it.start()
        }
    }

    private fun stopResender() {
        resender?.interrupt()
        resender = null
    }

    private fun replyStatus() {
        // Auth finishes on this reader thread before the worker marks READY.
        // 知糖 can open in that gap, and the status reply still has to go out.
        if (keys == null || socket == null) return
        try {
            writeCommand(
                XiaomiBandWire.phoneStatusCommand(APP_ID, fingerprint, STATUS_CONNECTED),
                encrypted = true,
            )
            Log.i(LOG_ID, "phone status connected sha=${fingerprint.size}B")
        } catch (th: Throwable) {
            if (th is VirtualMachineError) throw th
            Log.stack(LOG_ID, "phone status reply failed ${linkSummary()}", th)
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
        writeChannel(XiaomiBandWire.CHANNEL_PROTO, opcode, payload)
    }

    private fun writeMass(part: ByteArray) {
        writeChannel(XiaomiBandWire.CHANNEL_MASS, XiaomiBandWire.OPCODE_PLAIN, part)
    }

    private fun writeChannel(channel: Int, opcode: Int, payload: ByteArray) {
        while (true) {
            if (Thread.currentThread() !== reader) waitForWindow()
            synchronized(writeLock) {
                if (Thread.currentThread() !== reader && sendWindow.unackedCount() >= txWindow && socket != null) {
                    return@synchronized
                }
                val sequence = sendWindow.nextSequence()
                val frame = XiaomiBandWire.dataFrame(sequence, channel, opcode, payload)
                writeRawLocked(frame)
                sendWindow.onSent(sequence, frame)
                synchronized(windowLock) {
                    if (oldestUnackedAt == 0L) oldestUnackedAt = SystemClock.elapsedRealtime()
                }
                return
            }
        }
    }

    private fun waitForWindow() {
        val deadline = SystemClock.elapsedRealtime() + sendTimeoutMs * MAX_SEND_TIMEOUTS
        synchronized(windowLock) {
            while (wanted.get() && socket != null && sendWindow.unackedCount() >= txWindow) {
                val left = deadline - SystemClock.elapsedRealtime()
                if (left <= 0L) throw IllegalStateException("band send window blocked")
                windowLock.wait(left.coerceAtMost(500L))
            }
        }
        if (socket == null) throw IllegalStateException("socket closed")
    }

    private fun resendUnacked() {
        val frames = sendWindow.unackedFrames()
        if (frames.isEmpty()) return
        synchronized(writeLock) {
            for (frame in frames) writeRawLocked(frame.bytes)
        }
        synchronized(windowLock) {
            oldestUnackedAt = SystemClock.elapsedRealtime()
        }
    }

    private fun writeRaw(bytes: ByteArray) {
        synchronized(writeLock) { writeRawLocked(bytes) }
    }

    private fun writeRawLocked(bytes: ByteArray) {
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
        sessionLatch?.countDown()
        listLatch?.countDown()
        installWait?.countDown()
        synchronized(windowLock) { windowLock.notifyAll() }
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
            "lastSystem=${lastSystemReply.ifBlank { "-" }} window=$txWindow unacked=${sendWindow.unackedCount()}"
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
