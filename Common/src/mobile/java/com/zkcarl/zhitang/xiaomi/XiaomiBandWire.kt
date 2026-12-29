package com.zkcarl.zhitang.xiaomi

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Xiaomi Band 9 Pro SPP v2 framing, session authentication, and the small
 * protobuf commands needed to open 知糖 on the band and deliver a reading.
 *
 * Frame, auth, and RPK field numbers follow the published Band 9 / Band 10
 * interconnect captures. The band auth key never leaves this process except
 * as the HMAC input during the handshake.
 */
object XiaomiBandWire {
    const val TYPE_NACK = 0
    const val TYPE_ACK = 1
    const val TYPE_SESSION = 2
    const val TYPE_DATA = 3
    const val SESSION_RESPONSE = 2
    const val SESSION_KEY_TX_WIN = 3
    const val SESSION_KEY_SEND_TIMEOUT = 4
    const val SESSION_KEY_MAX_PACKET = 2
    const val CHANNEL_PROTO = 1
    const val CHANNEL_MASS = 2
    const val OPCODE_PLAIN = 1
    const val OPCODE_ENCRYPTED = 2

    const val CMD_AUTH = 1
    const val AUTH_NONCE = 26
    const val AUTH_CONFIRM = 27
    const val CMD_SYSTEM = 2
    const val SYS_BATTERY = 1
    const val SYS_DEVICE_INFO = 2
    const val SYS_CLOCK = 3
    const val SYS_STATE_GET = 78
    const val SYS_MISC_SET = 15
    const val CMD_NOTIFY = 7
    const val NOTIFY_SEND = 0
    const val NOTIFY_SCREEN_SET = 7
    const val GLUCOSE_NOTIFY_ID = 0x5A17
    const val CMD_WATCHFACE = 4
    const val FACE_SET = 1
    const val FACE_PREPARE = 4
    const val FACE_INSTALL_RESULT = 5
    const val CMD_RPK = 20
    const val RPK_LIST = 0
    const val RPK_PREPARE = 1
    const val RPK_INSTALL_RESULT = 2
    const val RPK_LAUNCH = 4
    const val RPK_LAUNCHED = 6
    const val RPK_SESSION = 7
    const val RPK_MESSAGE = 8
    const val RPK_FROM_BAND = 9
    const val CMD_MASS = 22
    const val MASS_PREPARE = 0
    const val PREPARE_READY = 0

    /** Documented phone capability sent during Band 9 authentication. */
    const val PHONE_CAPABILITY = 25_171_686

    val SESSION_CONFIG: ByteArray = hex(
        "a5a5020016001d4d0101030001000002020000fc03020020000402001027",
    )

    data class Frame(val type: Int, val seq: Int, val body: ByteArray)

    data class SessionParams(
        val txWindow: Int,
        val sendTimeoutMs: Int,
        val maxPacketSize: Int,
    )

    data class SessionKeys(
        val decKey: ByteArray,
        val encKey: ByteArray,
        val decNonce: ByteArray,
        val encNonce: ByteArray,
    )

    data class WatchNonce(val nonce: ByteArray, val hmac: ByteArray)

    data class InstalledApp(val packageName: String, val fingerprint: ByteArray)

    data class BandCommand(
        val type: Int,
        val subtype: Int,
        val watchNonce: WatchNonce? = null,
        val apps: List<InstalledApp> = emptyList(),
        val launchedPackage: String = "",
        val messagePackage: String = "",
        val message: String = "",
        val messageFingerprint: ByteArray = ByteArray(0),
        val statusPackage: String = "",
        val statusFingerprint: ByteArray = ByteArray(0),
        val wearing: Boolean? = null,
        val sleeping: Boolean? = null,
        val battery: Int? = null,
        val charging: Boolean? = null,
        val firmware: String = "",
        val model: String = "",
        val serial: String = "",
        val systemFields: String = "",
        val prepareStatus: Int? = null,
        val expectedSliceLength: Int = 0,
        val remainLength: Int = 0,
        val canReplace: Boolean = false,
        val installCode: Int? = null,
        val installId: String = "",
    )

    fun normalizeAuthKey(raw: String): String {
        var hex = raw.trim()
        if (hex.startsWith("0x", ignoreCase = true)) hex = hex.substring(2)
        hex = hex.replace(" ", "").replace(":", "").lowercase()
        return if (hex.length == 32 && hex.all { it in '0'..'9' || it in 'a'..'f' }) hex else ""
    }

    fun authKeyBytes(raw: String): ByteArray? {
        val hex = normalizeAuthKey(raw)
        if (hex.isEmpty()) return null
        return hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    fun crc16(data: ByteArray): Int {
        var crc = 0
        for (b in data) {
            crc = crc xor (b.toInt() and 0xff)
            repeat(8) {
                crc = if (crc and 1 != 0) (crc ushr 1) xor 0xA001 else crc ushr 1
            }
        }
        return crc and 0xffff
    }

    fun encode(type: Int, seq: Int, body: ByteArray): ByteArray {
        val out = ByteArray(8 + body.size)
        out[0] = 0xA5.toByte()
        out[1] = 0xA5.toByte()
        out[2] = type.toByte()
        out[3] = seq.toByte()
        out[4] = (body.size and 0xff).toByte()
        out[5] = ((body.size ushr 8) and 0xff).toByte()
        val crc = crc16(body)
        out[6] = (crc and 0xff).toByte()
        out[7] = ((crc ushr 8) and 0xff).toByte()
        body.copyInto(out, 8)
        return out
    }

    fun ack(seq: Int): ByteArray = encode(TYPE_ACK, seq, ByteArray(0))

    /**
     * Band session response: opcode, then TLV entries of key, little-endian size, value.
     * Band 9 class devices often advertise a transmit window of 3.
     */
    fun parseSessionConfig(body: ByteArray): SessionParams? {
        if (body.isEmpty()) return null
        val opcode = body[0].toInt() and 0xff
        if (opcode != SESSION_RESPONSE && opcode != 1) return null
        var txWindow = 0
        var sendTimeoutMs = 0
        var maxPacketSize = 0
        var i = 1
        while (i + 3 <= body.size) {
            val key = body[i].toInt() and 0xff
            val size = (body[i + 1].toInt() and 0xff) or ((body[i + 2].toInt() and 0xff) shl 8)
            i += 3
            if (size < 0 || i + size > body.size) break
            if (size >= 2) {
                val value = (body[i].toInt() and 0xff) or ((body[i + 1].toInt() and 0xff) shl 8)
                when (key) {
                    SESSION_KEY_TX_WIN -> txWindow = value
                    SESSION_KEY_SEND_TIMEOUT -> sendTimeoutMs = value
                    SESSION_KEY_MAX_PACKET -> maxPacketSize = value
                }
            }
            i += size
        }
        if (txWindow <= 0 && sendTimeoutMs <= 0 && maxPacketSize <= 0) return null
        return SessionParams(txWindow, sendTimeoutMs, maxPacketSize)
    }

    fun dataFrame(seq: Int, channel: Int, opcode: Int, payload: ByteArray): ByteArray {
        val body = ByteArray(2 + payload.size)
        body[0] = channel.toByte()
        body[1] = opcode.toByte()
        payload.copyInto(body, 2)
        return encode(TYPE_DATA, seq, body)
    }

    /**
     * Pull complete frames out of [buffer]. Returns the frames and the unused tail.
     * A bad CRC drops that candidate and keeps scanning, so one corrupt length
     * cannot stall the stream forever.
     */
    fun takeFrames(buffer: ByteArray): Pair<List<Frame>, ByteArray> {
        val frames = ArrayList<Frame>()
        var i = 0
        while (i + 8 <= buffer.size) {
            if (buffer[i] != 0xA5.toByte() || buffer[i + 1] != 0xA5.toByte()) {
                i++
                continue
            }
            val len = (buffer[i + 4].toInt() and 0xff) or ((buffer[i + 5].toInt() and 0xff) shl 8)
            if (len > 40_000) {
                i++
                continue
            }
            if (i + 8 + len > buffer.size) break
            val body = buffer.copyOfRange(i + 8, i + 8 + len)
            val crc = (buffer[i + 6].toInt() and 0xff) or ((buffer[i + 7].toInt() and 0xff) shl 8)
            if (crc16(body) != crc) {
                i++
                continue
            }
            // Low 4 bits are the packet type. Bit 4 is the FRX flag; Gadgetbridge
            // and AstroBox both mask it before deciding whether to ACK the frame.
            frames.add(Frame(buffer[i + 2].toInt() and 0x0f, buffer[i + 3].toInt() and 0xff, body))
            i += 8 + len
        }
        return frames to buffer.copyOfRange(i, buffer.size)
    }

    fun phoneNonceCommand(nonce: ByteArray): ByteArray {
        val phone = ProtoWriter().bytes(1, nonce).toByteArray()
        val auth = ProtoWriter().message(30, phone).toByteArray()
        return ProtoWriter()
            .varint(1, CMD_AUTH)
            .varint(2, AUTH_NONCE)
            .message(3, auth)
            .toByteArray()
    }

    fun derive(authKey: ByteArray, phoneNonce: ByteArray, watchNonce: ByteArray): SessionKeys {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(phoneNonce + watchNonce, "HmacSHA256"))
        val prk = mac.doFinal(authKey)
        val okm = hkdfExpand(prk, "miwear-auth".toByteArray(Charsets.US_ASCII), 64)
        return SessionKeys(
            decKey = okm.copyOfRange(0, 16),
            encKey = okm.copyOfRange(16, 32),
            decNonce = okm.copyOfRange(32, 36),
            encNonce = okm.copyOfRange(36, 40),
        )
    }

    fun watchHmacMatches(keys: SessionKeys, watch: WatchNonce, phoneNonce: ByteArray): Boolean {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(keys.decKey, "HmacSHA256"))
        val expect = mac.doFinal(watch.nonce + phoneNonce)
        return MessageDigest.isEqual(expect, watch.hmac)
    }

    fun authConfirmCommand(
        keys: SessionKeys,
        phoneNonce: ByteArray,
        watchNonce: ByteArray,
        phoneModel: String,
        region: String,
    ): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(keys.encKey, "HmacSHA256"))
        val encryptedNonces = mac.doFinal(phoneNonce + watchNonce)
        val device = ProtoWriter()
            .varint(1, 0)
            .fixed32(2, java.lang.Float.floatToIntBits(36.0f))
            .string(3, phoneModel.ifBlank { "Android" })
            .varint(4, PHONE_CAPABILITY)
            .string(5, region.ifBlank { "CN" })
            .toByteArray()
        val ccmNonce = keys.encNonce + ByteArray(8)
        val encryptedDevice = ccmEncrypt(keys.encKey, ccmNonce, device, ByteArray(0), 4)
        val step = ProtoWriter()
            .bytes(1, encryptedNonces)
            .bytes(2, encryptedDevice)
            .toByteArray()
        val auth = ProtoWriter().message(32, step).toByteArray()
        return ProtoWriter()
            .varint(1, CMD_AUTH)
            .varint(2, AUTH_CONFIRM)
            .message(3, auth)
            .toByteArray()
    }

    fun clockCommand(now: java.util.Calendar, zoneId: String, hour24: Boolean): ByteArray {
        val time = ProtoWriter()
            .varint(1, now.get(java.util.Calendar.HOUR_OF_DAY))
            .varint(2, now.get(java.util.Calendar.MINUTE))
            .varint(3, now.get(java.util.Calendar.SECOND))
            .varint(4, now.get(java.util.Calendar.MILLISECOND))
            .toByteArray()
        val date = ProtoWriter()
            .varint(1, now.get(java.util.Calendar.YEAR))
            .varint(2, now.get(java.util.Calendar.MONTH) + 1)
            .varint(3, now.get(java.util.Calendar.DAY_OF_MONTH))
            .toByteArray()
        val zoneOffset = ((now.get(java.util.Calendar.ZONE_OFFSET) / 1000) / 60) / 15
        val dstOffset = ((now.get(java.util.Calendar.DST_OFFSET) / 1000) / 60) / 15
        val zone = ProtoWriter()
            .sint(1, zoneOffset)
            .sint(2, dstOffset)
            .string(3, zoneId)
            .toByteArray()
        val clock = ProtoWriter()
            .message(1, date)
            .message(2, time)
            .message(3, zone)
            .varint(4, if (hour24) 0 else 1)
            .toByteArray()
        val system = ProtoWriter().message(4, clock).toByteArray()
        return ProtoWriter()
            .varint(1, CMD_SYSTEM)
            .varint(2, SYS_CLOCK)
            .message(4, system)
            .toByteArray()
    }

    fun deviceStateCommand(): ByteArray =
        ProtoWriter().varint(1, CMD_SYSTEM).varint(2, SYS_STATE_GET).toByteArray()

    fun batteryCommand(): ByteArray =
        ProtoWriter().varint(1, CMD_SYSTEM).varint(2, SYS_BATTERY).toByteArray()

    fun deviceInfoCommand(): ByteArray =
        ProtoWriter().varint(1, CMD_SYSTEM).varint(2, SYS_DEVICE_INFO).toByteArray()

    /** Ask the band to keep the screen off when a notification arrives. */
    fun notificationScreenCommand(screenOn: Boolean): ByteArray {
        val notification = ProtoWriter().varint(7, if (screenOn) 1 else 0).toByteArray()
        return ProtoWriter()
            .varint(1, CMD_NOTIFY)
            .varint(2, NOTIFY_SCREEN_SET)
            .message(9, notification)
            .toByteArray()
    }

    /** Band-side notification wake switch. 0 asks the band not to light the screen. */
    fun notificationWakeCommand(wakeScreen: Boolean): ByteArray {
        val notify = ProtoWriter().varint(1, if (wakeScreen) 1 else 0).toByteArray()
        val misc = ProtoWriter().message(1, notify).toByteArray()
        val system = ProtoWriter().message(35, misc).toByteArray()
        return ProtoWriter()
            .varint(1, CMD_SYSTEM)
            .varint(2, SYS_MISC_SET)
            .message(4, system)
            .toByteArray()
    }

    fun notificationCommand(title: String, body: String, whenMillis: Long): ByteArray {
        val stamp = java.text.SimpleDateFormat("yyyyMMdd'T'HHmmss", java.util.Locale.US)
            .format(java.util.Date(whenMillis))
        val detail = ProtoWriter()
            .string(1, "com.zkcarl.zhitang")
            .string(2, "知糖")
            .string(3, title)
            .string(4, "")
            .string(5, body.ifBlank { title })
            .string(6, stamp)
            .varint(7, GLUCOSE_NOTIFY_ID)
            .toByteArray()
        val wrapper = ProtoWriter().message(1, detail).toByteArray()
        val notification = ProtoWriter().message(3, wrapper).toByteArray()
        return ProtoWriter()
            .varint(1, CMD_NOTIFY)
            .varint(2, NOTIFY_SEND)
            .message(9, notification)
            .toByteArray()
    }

    fun rpkListCommand(): ByteArray =
        ProtoWriter().varint(1, CMD_RPK).varint(2, RPK_LIST).toByteArray()

    fun watchfacePrepareCommand(faceId: String, fileSize: Int): ByteArray {
        val info = ProtoWriter().string(1, faceId).varint(2, fileSize).toByteArray()
        val face = ProtoWriter().message(6, info).toByteArray()
        return ProtoWriter().varint(1, CMD_WATCHFACE).varint(2, FACE_PREPARE).message(6, face).toByteArray()
    }

    fun watchfaceSetCommand(faceId: String): ByteArray {
        val face = ProtoWriter().string(2, faceId).toByteArray()
        return ProtoWriter().varint(1, CMD_WATCHFACE).varint(2, FACE_SET).message(6, face).toByteArray()
    }

    fun rpkPrepareCommand(packageName: String, versionCode: Int, packageSize: Int): ByteArray {
        val request = ProtoWriter()
            .string(1, packageName)
            .varint(2, versionCode)
            .varint(3, packageSize)
            .toByteArray()
        val rpk = ProtoWriter().message(2, request).toByteArray()
        return ProtoWriter().varint(1, CMD_RPK).varint(2, RPK_PREPARE).message(22, rpk).toByteArray()
    }

    fun massPrepareCommand(dataType: Int, fileMd5: ByteArray, fileLength: Int): ByteArray {
        val request = ProtoWriter()
            .varint(1, dataType)
            .bytes(2, fileMd5)
            .varint(3, fileLength)
            .varint(4, 0)
            .toByteArray()
        val mass = ProtoWriter().message(1, request).toByteArray()
        return ProtoWriter().varint(1, CMD_MASS).varint(2, MASS_PREPARE).message(24, mass).toByteArray()
    }

    fun launchCommand(packageName: String, fingerprint: ByteArray, target: String): ByteArray {
        val basic = basicInfo(packageName, fingerprint)
        val launch = ProtoWriter().message(1, basic).string(2, target).toByteArray()
        val rpk = ProtoWriter().message(6, launch).toByteArray()
        return ProtoWriter().varint(1, CMD_RPK).varint(2, RPK_LAUNCH).message(22, rpk).toByteArray()
    }

    fun appMessageCommand(packageName: String, fingerprint: ByteArray, payload: String): ByteArray {
        val content = ProtoWriter()
            .message(1, basicInfo(packageName, fingerprint))
            .bytes(2, payload.toByteArray(Charsets.UTF_8))
            .toByteArray()
        val rpk = ProtoWriter().message(9, content).toByteArray()
        return ProtoWriter().varint(1, CMD_RPK).varint(2, RPK_MESSAGE).message(22, rpk).toByteArray()
    }

    fun phoneStatusCommand(packageName: String, fingerprint: ByteArray, status: Int): ByteArray {
        val body = ProtoWriter()
            .message(1, basicInfo(packageName, fingerprint))
            .varint(2, status)
            .toByteArray()
        val rpk = ProtoWriter().message(8, body).toByteArray()
        return ProtoWriter().varint(1, CMD_RPK).varint(2, RPK_SESSION).message(22, rpk).toByteArray()
    }

    fun parseCommand(bytes: ByteArray): BandCommand? {
        val fields = ProtoReader(bytes).fields() ?: return null
        val type = fields.varint(1) ?: return null
        val subtype = fields.varint(2) ?: 0
        var watch: WatchNonce? = null
        val apps = ArrayList<InstalledApp>()
        var launched = ""
        var messagePackage = ""
        var message = ""
        var messageFingerprint = ByteArray(0)
        var statusPackage = ""
        var statusFingerprint = ByteArray(0)
        var wearing: Boolean? = null
        var sleeping: Boolean? = null
        var battery: Int? = null
        var charging: Boolean? = null
        var firmware = ""
        var model = ""
        var serial = ""
        var systemFields = ""
        var prepareStatus: Int? = null
        var expectedSliceLength = 0
        var remainLength = 0
        var canReplace = false
        var installCode: Int? = null
        var installId = ""
        fields.bytes(3)?.let { authBytes ->
            val auth = ProtoReader(authBytes).fields() ?: return@let
            auth.bytes(31)?.let { watchBytes ->
                val w = ProtoReader(watchBytes).fields() ?: return@let
                val nonce = w.bytes(1)
                val hmac = w.bytes(2)
                if (nonce != null && hmac != null) watch = WatchNonce(nonce, hmac)
            }
        }
        fields.bytes(4)?.let { systemBytes ->
            val system = ProtoReader(systemBytes).fields() ?: return@let
            systemFields = (system.varints.keys + system.blobs.keys).sorted().joinToString(",")
            system.bytes(48)?.let { stateBytes ->
                val state = ProtoReader(stateBytes).fields() ?: return@let
                state.varint(1)?.let { charging = it != 0 }
                state.varint(2)?.let { battery = it }
                state.varint(3)?.let { wearing = it != 0 }
                state.varint(4)?.let { sleeping = it != 0 }
            }
            // Some bands answer the status request with DeviceState instead of BasicDeviceState.
            // wearingState: 1 worn, 2 not worn. sleepState: 1 asleep, 2 awake.
            system.bytes(49)?.let { stateBytes ->
                val state = ProtoReader(stateBytes).fields() ?: return@let
                state.varint(1)?.let { charging = it == 1 }
                when (state.varint(2)) {
                    1 -> wearing = true
                    2 -> wearing = false
                }
                when (state.varint(3)) {
                    1 -> sleeping = true
                    2 -> sleeping = false
                }
            }
            system.bytes(2)?.let { powerBytes ->
                val power = ProtoReader(powerBytes).fields() ?: return@let
                power.bytes(1)?.let { batteryBytes ->
                    val cell = ProtoReader(batteryBytes).fields() ?: return@let
                    battery = cell.varint(1)
                    cell.varint(2)?.let { charging = it == 1 }
                }
            }
            system.bytes(3)?.let { infoBytes ->
                val info = ProtoReader(infoBytes).fields() ?: return@let
                serial = info.bytes(1)?.toString(Charsets.UTF_8).orEmpty()
                firmware = info.bytes(2)?.toString(Charsets.UTF_8).orEmpty()
                model = info.bytes(4)?.toString(Charsets.UTF_8).orEmpty()
            }
        }
        fields.bytes(22)?.let { rpkBytes ->
            val rpk = ProtoReader(rpkBytes).fields() ?: return@let
            rpk.bytes(1)?.let { listBytes ->
                val list = ProtoReader(listBytes).fields() ?: return@let
                for (item in list.allBytes(1)) {
                    parseApp(item)?.let { apps.add(it) }
                }
            }
            rpk.bytes(5)?.let { statusBytes ->
                parseApp(statusBytes)?.let { app ->
                    statusPackage = app.packageName
                    statusFingerprint = app.fingerprint
                }
            }
            if (subtype == RPK_LAUNCHED) launched = statusPackage
            rpk.bytes(9)?.let { msgBytes ->
                val msg = ProtoReader(msgBytes).fields() ?: return@let
                msg.bytes(1)?.let { parseApp(it) }?.let { app ->
                    messagePackage = app.packageName
                    messageFingerprint = app.fingerprint
                }
                message = msg.bytes(2)?.toString(Charsets.UTF_8).orEmpty()
            }
            rpk.bytes(3)?.let { prepareBytes ->
                val prepare = ProtoReader(prepareBytes).fields() ?: return@let
                prepare.varint(1)?.let { prepareStatus = it }
                prepare.varint(2)?.let { expectedSliceLength = it }
            }
            rpk.bytes(4)?.let { resultBytes ->
                val result = ProtoReader(resultBytes).fields() ?: return@let
                result.varint(1)?.let { installCode = it }
                installId = result.bytes(2)?.toString(Charsets.UTF_8).orEmpty()
                result.bytes(3)?.let { appBytes ->
                    val app = ProtoReader(appBytes).fields()
                    val name = app?.bytes(1)?.toString(Charsets.UTF_8).orEmpty()
                    if (name.isNotEmpty()) installId = name
                }
            }
        }
        fields.bytes(6)?.let { faceBytes ->
            val face = ProtoReader(faceBytes).fields() ?: return@let
            face.varint(5)?.let {
                if (subtype == FACE_INSTALL_RESULT) installCode = it else prepareStatus = it
            }
            face.bytes(9)?.let { replyBytes ->
                val reply = ProtoReader(replyBytes).fields() ?: return@let
                reply.bytes(1)?.toString(Charsets.UTF_8)?.let { if (it.isNotEmpty()) installId = it }
                reply.varint(2)?.let { prepareStatus = it }
                reply.varint(4)?.let { expectedSliceLength = it }
                reply.varint(5)?.let { canReplace = it != 0 }
            }
            face.bytes(7)?.let { resultBytes ->
                val result = ProtoReader(resultBytes).fields() ?: return@let
                installId = result.bytes(1)?.toString(Charsets.UTF_8).orEmpty()
                result.varint(2)?.let { installCode = it }
            }
        }
        fields.bytes(24)?.let { massBytes ->
            val mass = ProtoReader(massBytes).fields() ?: return@let
            mass.bytes(2)?.let { replyBytes ->
                val reply = ProtoReader(replyBytes).fields() ?: return@let
                reply.varint(2)?.let { prepareStatus = it }
                reply.varint(4)?.let { remainLength = it }
                reply.varint(5)?.let { expectedSliceLength = it }
            }
        }
        return BandCommand(
            type = type,
            subtype = subtype,
            watchNonce = watch,
            apps = apps,
            launchedPackage = launched,
            messagePackage = messagePackage,
            message = message,
            messageFingerprint = messageFingerprint,
            statusPackage = statusPackage,
            statusFingerprint = statusFingerprint,
            wearing = wearing,
            sleeping = sleeping,
            battery = battery,
            charging = charging,
            firmware = firmware,
            model = model,
            serial = serial,
            systemFields = systemFields,
            prepareStatus = prepareStatus,
            expectedSliceLength = expectedSliceLength,
            remainLength = remainLength,
            canReplace = canReplace,
            installCode = installCode,
            installId = installId,
        )
    }

    fun encrypt(key: ByteArray, plain: ByteArray): ByteArray = ctr(key, plain)

    fun decrypt(key: ByteArray, cipher: ByteArray): ByteArray = ctr(key, cipher)

    fun hkdfExpand(prk: ByteArray, info: ByteArray, length: Int): ByteArray {
        val out = ByteArray(length)
        var previous = ByteArray(0)
        var offset = 0
        var counter = 1
        while (offset < length) {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(prk, "HmacSHA256"))
            mac.update(previous)
            mac.update(info)
            mac.update(counter.toByte())
            previous = mac.doFinal()
            val n = minOf(previous.size, length - offset)
            previous.copyInto(out, offset, 0, n)
            offset += n
            counter++
        }
        return out
    }

    fun ccmEncrypt(
        key: ByteArray,
        nonce: ByteArray,
        plain: ByteArray,
        aad: ByteArray,
        tagLen: Int,
    ): ByteArray {
        val l = 15 - nonce.size
        require(nonce.size in 7..13 && tagLen in 4..16 && tagLen % 2 == 0 && l in 2..8)
        val flags = ((if (aad.isNotEmpty()) 1 else 0) shl 6) or (((tagLen - 2) / 2) shl 3) or (l - 1)
        val b0 = ByteArray(16)
        b0[0] = flags.toByte()
        nonce.copyInto(b0, 1)
        writeLength(b0, plain.size, l)
        var x = aesBlock(key, b0)
        if (aad.isNotEmpty()) {
            val header = ByteArray(2)
            header[0] = ((aad.size ushr 8) and 0xff).toByte()
            header[1] = (aad.size and 0xff).toByte()
            x = cbcMac(key, x, header + aad)
        }
        x = cbcMac(key, x, plain)
        val s0 = aesBlock(key, ctrBlock(nonce, l, 0))
        val out = ByteArray(plain.size + tagLen)
        var counter = 1
        var offset = 0
        while (offset < plain.size) {
            val stream = aesBlock(key, ctrBlock(nonce, l, counter++))
            val n = minOf(16, plain.size - offset)
            for (i in 0 until n) {
                out[offset + i] = (plain[offset + i].toInt() xor stream[i].toInt()).toByte()
            }
            offset += n
        }
        for (i in 0 until tagLen) {
            out[plain.size + i] = (x[i].toInt() xor s0[i].toInt()).toByte()
        }
        return out
    }

    private fun cbcMac(key: ByteArray, start: ByteArray, data: ByteArray): ByteArray {
        var x = start
        var offset = 0
        if (data.isEmpty()) return x
        while (offset < data.size) {
            val block = ByteArray(16)
            val n = minOf(16, data.size - offset)
            data.copyInto(block, 0, offset, offset + n)
            for (i in 0 until 16) block[i] = (block[i].toInt() xor x[i].toInt()).toByte()
            x = aesBlock(key, block)
            offset += n
        }
        return x
    }

    private fun ctrBlock(nonce: ByteArray, l: Int, counter: Int): ByteArray {
        val block = ByteArray(16)
        block[0] = (l - 1).toByte()
        nonce.copyInto(block, 1)
        writeLength(block, counter, l)
        return block
    }

    private fun writeLength(block: ByteArray, value: Int, l: Int) {
        var left = value
        for (i in 0 until l) {
            block[15 - i] = (left and 0xff).toByte()
            left = left ushr 8
        }
    }

    private fun aesBlock(key: ByteArray, block: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"))
        return cipher.doFinal(block)
    }

    private fun ctr(key: ByteArray, input: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CTR/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), IvParameterSpec(key))
        return cipher.doFinal(input)
    }

    private fun basicInfo(packageName: String, fingerprint: ByteArray): ByteArray {
        val info = ProtoWriter().string(1, packageName)
        // The band accepts a status or message that names the package. An empty
        // fingerprint field is worse than leaving the sha out.
        if (fingerprint.isNotEmpty()) info.bytes(2, fingerprint)
        return info.toByteArray()
    }

    private fun parseApp(bytes: ByteArray): InstalledApp? {
        val fields = ProtoReader(bytes).fields() ?: return null
        val name = fields.bytes(1)?.toString(Charsets.UTF_8).orEmpty()
        if (name.isEmpty()) return null
        return InstalledApp(name, fields.bytes(2) ?: ByteArray(0))
    }

    private fun hex(text: String): ByteArray =
        text.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private class ProtoWriter {
        private val out = ArrayList<Byte>()

        fun varint(field: Int, value: Int): ProtoWriter {
            tag(field, 0)
            writeVarint(value.toLong() and 0xffffffffL)
            return this
        }

        fun sint(field: Int, value: Int): ProtoWriter {
            val zigzag = (value shl 1) xor (value shr 31)
            return varint(field, zigzag)
        }

        fun fixed32(field: Int, value: Int): ProtoWriter {
            tag(field, 5)
            out.add((value and 0xff).toByte())
            out.add(((value ushr 8) and 0xff).toByte())
            out.add(((value ushr 16) and 0xff).toByte())
            out.add(((value ushr 24) and 0xff).toByte())
            return this
        }

        fun bytes(field: Int, value: ByteArray): ProtoWriter {
            tag(field, 2)
            writeVarint(value.size.toLong())
            value.forEach { out.add(it) }
            return this
        }

        fun string(field: Int, value: String): ProtoWriter = bytes(field, value.toByteArray(Charsets.UTF_8))

        fun message(field: Int, value: ByteArray): ProtoWriter = bytes(field, value)

        fun toByteArray(): ByteArray = out.toByteArray()

        private fun tag(field: Int, wire: Int) = writeVarint(((field shl 3) or wire).toLong())

        private fun writeVarint(value: Long) {
            var left = value
            while (left >= 0x80) {
                out.add(((left and 0x7f) or 0x80).toByte())
                left = left ushr 7
            }
            out.add(left.toByte())
        }
    }

    private class ProtoFields {
        val varints = HashMap<Int, Int>()
        val blobs = HashMap<Int, MutableList<ByteArray>>()

        fun varint(field: Int): Int? = varints[field]
        fun bytes(field: Int): ByteArray? = blobs[field]?.lastOrNull()
        fun allBytes(field: Int): List<ByteArray> = blobs[field].orEmpty()
    }

    private class ProtoReader(private val data: ByteArray) {
        fun fields(): ProtoFields? {
            val fields = ProtoFields()
            var i = 0
            while (i < data.size) {
                val key = readVarint(data, i) ?: return null
                i = key.second
                val field = (key.first ushr 3).toInt()
                when ((key.first and 7).toInt()) {
                    0 -> {
                        val value = readVarint(data, i) ?: return null
                        i = value.second
                        fields.varints[field] = value.first.toInt()
                    }
                    1 -> i += 8
                    2 -> {
                        val len = readVarint(data, i) ?: return null
                        i = len.second
                        val size = len.first.toInt()
                        if (size < 0 || i + size > data.size) return null
                        fields.blobs.getOrPut(field) { ArrayList() }.add(data.copyOfRange(i, i + size))
                        i += size
                    }
                    5 -> {
                        if (i + 4 > data.size) return null
                        val bits = ByteBuffer.wrap(data, i, 4).order(ByteOrder.LITTLE_ENDIAN).int
                        fields.varints[field] = bits
                        i += 4
                    }
                    else -> return null
                }
                if (i > data.size) return null
            }
            return fields
        }

        private fun readVarint(data: ByteArray, start: Int): Pair<Long, Int>? {
            var result = 0L
            var shift = 0
            var i = start
            while (i < data.size && shift <= 63) {
                val b = data[i].toInt() and 0xff
                result = result or ((b and 0x7f).toLong() shl shift)
                i++
                if (b and 0x80 == 0) return result to i
                shift += 7
            }
            return null
        }
    }
}
