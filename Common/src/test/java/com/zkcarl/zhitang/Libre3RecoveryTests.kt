package com.zkcarl.zhitang

import com.zkcarl.zhitang.drivers.libre3.Libre3Bytes
import com.zkcarl.zhitang.drivers.libre3.Libre3Nfc
import java.io.File
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Libre3RecoveryTests {
    private fun regression(script: String) {
        val root = generateSequence(File(System.getProperty("user.dir"))) { it.parentFile }
            .first { File(it, "tools/$script").isFile }
        val output = File.createTempFile("libre3-recovery-", ".log")
        try {
            val process = ProcessBuilder(pythonExecutable(), File(root, "tools/$script").path)
                .directory(root).redirectErrorStream(true).redirectOutput(output).start()
            val finished = process.waitFor(60, TimeUnit.SECONDS)
            if (!finished) process.destroyForcibly()
            assertTrue("$script timed out: ${output.readText()}", finished)
            assertEquals(output.readText(), 0, process.exitValue())
        } finally {
            output.delete()
        }
    }

    private fun root(): File = generateSequence(File(System.getProperty("user.dir")).absoluteFile) { it.parentFile }
        .first { File(it, "Common/src/main/cpp/g.cpp").isFile }

    private fun hex(value: String) = Libre3Bytes.parseHex(value)!!

    @Test fun silentConnectionRecoversWithoutResurrectingStoppedSensors() =
        regression("test-libre3-connect.py")

    @Test fun nfcResponseParsingIsDeterministicAndBounded() {
        val valid = hex("00A500010001000000C04E1E0D0101040C043036385A4D524631382F97")
        assertNotNull(Libre3Nfc.parsePatchInfo(valid))
        val padded = hex("00A5A5A5A5A5A5A5A50001000200010060541E020401040C04305252433938394151C6CA")
        assertNotNull(Libre3Nfc.parsePatchInfo(padded))
        assertEquals(-1, Libre3Nfc.payloadOffset(null, Libre3Nfc.PATCH_INFO_PAYLOAD_SIZE))
        for (n in 0 until valid.size) {
            assertNull("truncated at $n", Libre3Nfc.parsePatchInfo(valid.copyOf(n)))
        }
        val badStatus = valid.copyOf().also { it[0] = 1 }
        assertNull(Libre3Nfc.parsePatchInfo(badStatus))
        val badMagic = valid.copyOf().also { it[1] = 0 }
        assertNull(Libre3Nfc.parsePatchInfo(badMagic))
        val runaway = ByteArray(76) { 0xA5.toByte() }.also { it[0] = 0 }
        assertEquals(-1, Libre3Nfc.payloadOffset(runaway, Libre3Nfc.PATCH_INFO_PAYLOAD_SIZE))
        val tooLarge = ByteArray(4096).also { it[1] = 0xA5.toByte() }
        assertNull(Libre3Nfc.parsePatchInfo(tooLarge))
    }

    @Test fun finishedBackfillCopiesTheGapIntoRoom() {
        val manager = File(root(), "Common/src/main/java/com/zkcarl/zhitang/drivers/libre3/Libre3BleManager.kt").readText()
        val plan = manager.substringAfter("private fun planBackfill(").substringBefore("private fun sendNextControl(")
        assertTrue(plan.contains("lastLifeCount < currentLifeCount - 1"))
        assertTrue(plan.contains("lastHistoricLifeCount < committed"))
        assertTrue(plan.contains("Libre3ControlCommand.historicalFrom(from, linkIsLingo)"))
        val flush = manager.substringAfter("private fun flushBackfill()").substringBefore("private fun storedTimestamps(")
        assertTrue(flush.contains("storeBackfill(minutes, history, beforeMs)"))
        assertTrue(flush.contains("if (stored) {\n            persistMarks()"))
        val store = manager.substringAfter("private fun storeBackfill(").substringBefore("private fun exportHistoryToHealthConnect(")
        assertTrue(store.contains("VirtualGlucoseSensorBridge.importHistory("))
        assertTrue(store.contains("backfill = true"))
        assertTrue(store.contains("failOnStorageError = true"))
    }
}
