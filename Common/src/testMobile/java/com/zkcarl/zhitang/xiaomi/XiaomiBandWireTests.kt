package com.zkcarl.zhitang.xiaomi

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XiaomiBandWireTests {
    @Test
    fun sessionConfigMatchesPublishedCrc() {
        val frames = XiaomiBandWire.takeFrames(XiaomiBandWire.SESSION_CONFIG).first
        assertEquals(1, frames.size)
        assertEquals(XiaomiBandWire.TYPE_SESSION, frames[0].type)
        assertEquals(0x4d1d, XiaomiBandWire.crc16(frames[0].body))
    }

    @Test
    fun authKeyAcceptsPrefixAndRejectsShortValues() {
        assertEquals("00112233445566778899aabbccddeeff", XiaomiBandWire.normalizeAuthKey("0x00112233445566778899AABBCCDDEEFF"))
        assertEquals("", XiaomiBandWire.normalizeAuthKey("0011"))
        assertEquals("", XiaomiBandWire.normalizeAuthKey(""))
    }

    @Test
    fun hkdfMatchesBandAuthVector() {
        val phone = ByteArray(16) { it.toByte() }
        val watch = ByteArray(16) { (it + 16).toByte() }
        val auth = XiaomiBandWire.authKeyBytes("00112233445566778899aabbccddeeff")!!
        val keys = XiaomiBandWire.derive(auth, phone, watch)
        assertEquals("a2cf6c33c13b444edf33b4d1a3b3a4c1", keys.decKey.toHex())
        assertEquals("644de586a875a5817a40ba4a92361a46", keys.encKey.toHex())
    }

    @Test
    fun ccmMatchesRfc3610Vector1() {
        val key = hex("c0c1c2c3c4c5c6c7c8c9cacbcccdcecf")
        val nonce = hex("00000003020100a0a1a2a3a4a5")
        val aad = hex("0001020304050607")
        val plain = hex("08090a0b0c0d0e0f101112131415161718191a1b1c1d1e")
        val sealed = XiaomiBandWire.ccmEncrypt(key, nonce, plain, aad, 8)
        assertEquals("588c979a61c663d2f066d0c2c0f989806d5f6b61dac38417e8d12cfdf926e0", sealed.toHex())
    }

    @Test
    fun ctrRoundTripUsesTheSessionKeyAsIv() {
        val key = hex("644de586a875a5817a40ba4a92361a46")
        val plain = "glucose".toByteArray()
        val cipher = XiaomiBandWire.encrypt(key, plain)
        assertFalse(cipher.contentEquals(plain))
        assertArrayEquals(plain, XiaomiBandWire.decrypt(key, cipher))
    }

    @Test
    fun launchCommandCarriesPackageAndTarget() {
        val fingerprint = ByteArray(20) { it.toByte() }
        val command = XiaomiBandWire.launchCommand("com.zkcarl.zhitang", fingerprint, "/pages/index")
        val parsed = XiaomiBandWire.parseCommand(command)
        assertEquals(XiaomiBandWire.CMD_RPK, parsed!!.type)
        assertEquals(XiaomiBandWire.RPK_LAUNCH, parsed.subtype)
        assertTrue(command.toString(Charsets.ISO_8859_1).contains("com.zkcarl.zhitang"))
        assertTrue(command.toString(Charsets.ISO_8859_1).contains("/pages/index"))
    }

    @Test
    fun batteryAndDeviceInfoRepliesAreRead() {
        val battery = XiaomiBandWire.parseCommand(
            command(
                type = 2,
                subtype = 1,
                system = message(2, message(1, varint(1, 87) + varint(2, 1))),
            ),
        )
        assertEquals(87, battery!!.battery)
        assertEquals(true, battery.charging)

        val info = XiaomiBandWire.parseCommand(
            command(
                type = 2,
                subtype = 2,
                system = message(3, string(1, "SN1") + string(2, "1.2.3") + string(4, "Band 9 Pro")),
            ),
        )
        assertEquals("SN1", info!!.serial)
        assertEquals("1.2.3", info.firmware)
        assertEquals("Band 9 Pro", info.model)
    }

    @Test
    fun basicDeviceStateCarriesBatteryAndWear() {
        val state = XiaomiBandWire.parseCommand(
            command(
                type = 2,
                subtype = 78,
                system = message(48, varint(1, 0) + varint(2, 64) + varint(3, 1) + varint(4, 0)),
            ),
        )
        assertEquals(64, state!!.battery)
        assertEquals(false, state.charging)
        assertEquals(true, state.wearing)
        assertEquals(false, state.sleeping)
    }

    @Test
    fun deviceStateReportCarriesWearAndSleep() {
        val state = XiaomiBandWire.parseCommand(
            command(
                type = 2,
                subtype = 79,
                system = message(49, varint(1, 2) + varint(2, 1) + varint(3, 2)),
            ),
        )
        assertEquals(false, state!!.charging)
        assertEquals(true, state.wearing)
        assertEquals(false, state.sleeping)
    }

    @Test
    fun quietNotificationAsksTheBandToStayDark() {
        val screen = XiaomiBandWire.parseCommand(XiaomiBandWire.notificationScreenCommand(false))
        assertEquals(XiaomiBandWire.CMD_NOTIFY, screen!!.type)
        assertEquals(XiaomiBandWire.NOTIFY_SCREEN_SET, screen.subtype)

        val note = XiaomiBandWire.notificationCommand("6.1 mmol/L", "→  14:20", 1_700_000_000_000L)
        val parsed = XiaomiBandWire.parseCommand(note)
        assertEquals(XiaomiBandWire.CMD_NOTIFY, parsed!!.type)
        assertEquals(XiaomiBandWire.NOTIFY_SEND, parsed.subtype)
        val text = note.toString(Charsets.UTF_8)
        assertTrue(text.contains("6.1 mmol/L"))
        assertTrue(text.contains("com.zkcarl.zhitang"))
    }

    @Test
    fun frameParserKeepsPartialTail() {
        val frame = XiaomiBandWire.ack(7)
        val partial = frame.copyOf(4)
        val taken = XiaomiBandWire.takeFrames(partial)
        assertTrue(taken.first.isEmpty())
        assertEquals(4, taken.second.size)
        val full = XiaomiBandWire.takeFrames(frame)
        assertEquals(1, full.first.size)
        assertEquals(7, full.first[0].seq)
    }

    private fun command(type: Int, subtype: Int, system: ByteArray): ByteArray =
        varint(1, type) + varint(2, subtype) + message(4, system)

    private fun message(field: Int, value: ByteArray): ByteArray =
        tag(field, 2) + varintRaw(value.size) + value

    private fun string(field: Int, value: String): ByteArray = message(field, value.toByteArray())

    private fun varint(field: Int, value: Int): ByteArray = tag(field, 0) + varintRaw(value)

    private fun tag(field: Int, wire: Int): ByteArray = varintRaw((field shl 3) or wire)

    private fun varintRaw(value: Int): ByteArray {
        val out = ArrayList<Byte>()
        var left = value
        while (left >= 0x80) {
            out.add(((left and 0x7f) or 0x80).toByte())
            left = left ushr 7
        }
        out.add(left.toByte())
        return out.toByteArray()
    }

    private fun hex(text: String): ByteArray =
        text.chunked(2).map { it.toInt(16).toByte() }.toByteArray()

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }
}
