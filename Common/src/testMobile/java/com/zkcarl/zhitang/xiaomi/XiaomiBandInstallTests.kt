package com.zkcarl.zhitang.xiaomi

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class XiaomiBandInstallTests {
    @Test
    fun crc32MatchesThePublishedCheckValue() {
        assertEquals(0xCBF43926.toInt(), XiaomiBandMass.crc32("123456789".toByteArray()))
    }

    @Test
    fun massSegmentLeavesRoomForTheChannelHeader() {
        assertEquals(2046, XiaomiBandMass.segmentLength(2048, 32768))
        assertEquals(4094, XiaomiBandMass.segmentLength(0, 0))
        assertEquals(100, XiaomiBandMass.segmentLength(4096, 102))
    }

    @Test
    fun massPartsCarryHeaderCountAndCrc() {
        val file = ByteArray(40) { it.toByte() }
        val md5 = XiaomiBandMass.md5(file)
        val parts = XiaomiBandMass.parts(file, XiaomiBandMass.TYPE_WATCHFACE, md5, 32)
        assertTrue(parts.size > 1)
        val joined = parts.fold(ByteArray(0)) { acc, part ->
            val total = (part[0].toInt() and 0xff) or ((part[1].toInt() and 0xff) shl 8)
            val index = (part[2].toInt() and 0xff) or ((part[3].toInt() and 0xff) shl 8)
            assertEquals(parts.size, total)
            assertEquals(acc.size / 28 + 1, index)
            acc + part.copyOfRange(4, part.size)
        }
        assertEquals(0, joined[0].toInt())
        assertEquals(XiaomiBandMass.TYPE_WATCHFACE, joined[1].toInt() and 0xff)
        assertArrayEquals(md5, joined.copyOfRange(2, 18))
        assertArrayEquals(file, joined.copyOfRange(22, 22 + file.size))
        val crc = XiaomiBandMass.crc32(joined, 0, joined.size - 4)
        val tail = joined.copyOfRange(joined.size - 4, joined.size)
        val stored = (tail[0].toInt() and 0xff) or
            ((tail[1].toInt() and 0xff) shl 8) or
            ((tail[2].toInt() and 0xff) shl 16) or
            ((tail[3].toInt() and 0xff) shl 24)
        assertEquals(crc, stored)
    }

    @Test
    fun prepareCommandsNameTheFaceAndPackage() {
        val face = XiaomiBandWire.parseCommand(XiaomiBandWire.watchfacePrepareCommand("591431602", 172588))
        assertEquals(XiaomiBandWire.CMD_WATCHFACE, face!!.type)
        assertEquals(XiaomiBandWire.FACE_PREPARE, face.subtype)

        val rpk = XiaomiBandWire.parseCommand(XiaomiBandWire.rpkPrepareCommand("com.zkcarl.zhitang", 18, 48877))
        assertEquals(XiaomiBandWire.CMD_RPK, rpk!!.type)
        assertEquals(XiaomiBandWire.RPK_PREPARE, rpk.subtype)

        val mass = XiaomiBandWire.parseCommand(
            XiaomiBandWire.massPrepareCommand(XiaomiBandMass.TYPE_QUICK_APP, ByteArray(16) { 1 }, 48877),
        )
        assertEquals(XiaomiBandWire.CMD_MASS, mass!!.type)
        assertEquals(XiaomiBandWire.MASS_PREPARE, mass.subtype)
    }

    @Test
    fun prepareRepliesExposeStatusAndSlice() {
        val rpkReply = XiaomiBandWire.parseCommand(
            varint(1, 20) + varint(2, 1) + message(22, message(3, varint(1, 0) + varint(2, 4096))),
        )
        assertEquals(0, rpkReply!!.prepareStatus)
        assertEquals(4096, rpkReply.expectedSliceLength)

        val faceReply = XiaomiBandWire.parseCommand(
            varint(1, 4) + varint(2, 4) + message(6, message(9, string(1, "591431602") + varint(2, 0) + varint(4, 2048))),
        )
        assertEquals(0, faceReply!!.prepareStatus)
        assertEquals(2048, faceReply.expectedSliceLength)
        assertEquals("591431602", faceReply.installId)

        val massReply = XiaomiBandWire.parseCommand(
            varint(1, 22) + varint(2, 0) + message(24, message(2, varint(2, 0) + varint(4, 100) + varint(5, 1024))),
        )
        assertEquals(0, massReply!!.prepareStatus)
        assertEquals(100, massReply.remainLength)
        assertEquals(1024, massReply.expectedSliceLength)
    }

    @Test
    fun faceAndRpkIdentityComeFromTheFile() {
        val face = ByteArray(0x40)
        face[0] = 0x5A
        face[1] = 0xA5.toByte()
        face[2] = 0x34
        face[3] = 0x12
        "591431602".toByteArray().copyInto(face, 0x28)
        val faceInfo = XiaomiBandPackage.inspect(face)
        assertEquals(XiaomiBandPackage.Kind.WATCHFACE, faceInfo.kind)
        assertEquals("591431602", faceInfo.id)

        val rpk = zipManifest("""{"package":"com.zkcarl.zhitang","versionCode":18}""")
        val rpkInfo = XiaomiBandPackage.inspect(rpk)
        assertEquals(XiaomiBandPackage.Kind.RPK, rpkInfo.kind)
        assertEquals("com.zkcarl.zhitang", rpkInfo.id)
        assertEquals(18, rpkInfo.versionCode)
    }

    private fun zipManifest(text: String): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.putNextEntry(ZipEntry("manifest.json"))
            zip.write(text.toByteArray())
            zip.closeEntry()
        }
        return out.toByteArray()
    }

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
}
