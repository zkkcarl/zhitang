package com.zkcarl.zhitang.glucosemeter

import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GlucoseProfileMeasurementTests {
    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun kgPerLitreMeasurementBecomesMgdl() {
        // 0.001 kg/L = 100 mg/dL: mantissa 1, exponent -3 → 0xD001
        val packet = packet(
            flags = 0x02,
            sequence = 7,
            year = 2026,
            month = 12,
            day = 22,
            hour = 8,
            minute = 15,
            second = 0,
            concentration = 0xD001,
        )
        val reading = GlucoseProfileMeasurement.parse(packet, utc)
        assertNotNull(reading)
        assertEquals(7, reading!!.sequence)
        assertEquals(100f, reading.mgdl, 0.05f)
        assertEquals(1000, GlucoseProfileMeasurement.mgdlTenths(reading))
    }

    @Test
    fun molPerLitreMeasurementBecomesMgdl() {
        // 0.0055 mol/L = 5.5 mmol/L = 99 mg/dL: mantissa 55, exponent -4 → 0xC037
        val packet = packet(
            flags = 0x06,
            sequence = 3,
            year = 2026,
            month = 1,
            day = 2,
            hour = 3,
            minute = 4,
            second = 5,
            concentration = 0xC037,
        )
        val reading = GlucoseProfileMeasurement.parse(packet, utc)
        assertNotNull(reading)
        assertEquals(99f, reading!!.mgdl, 0.2f)
    }

    @Test
    fun timeOffsetShiftsTheRecordClock() {
        val packet = packet(
            flags = 0x03,
            sequence = 1,
            year = 2026,
            month = 12,
            day = 22,
            hour = 8,
            minute = 0,
            second = 0,
            offsetMinutes = 30,
            concentration = 0xD001,
        )
        val reading = GlucoseProfileMeasurement.parse(packet, utc)!!
        val base = GlucoseProfileMeasurement.parse(
            packet(
                flags = 0x02,
                sequence = 1,
                year = 2026,
                month = 12,
                day = 22,
                hour = 8,
                minute = 0,
                second = 0,
                concentration = 0xD001,
            ),
            utc,
        )!!
        assertEquals(30, reading.timeOffsetMinutes)
        assertEquals(base.timestampMillis + 30 * 60_000L, reading.timestampMillis)
    }

    @Test
    fun truncatedOrEmptyPacketsAreRejected() {
        assertNull(GlucoseProfileMeasurement.parse(byteArrayOf(0x02, 0x01), utc))
        assertNull(GlucoseProfileMeasurement.parse(packet(
            flags = 0x00,
            sequence = 1,
            year = 2026,
            month = 12,
            day = 22,
            hour = 8,
            minute = 0,
            second = 0,
            concentration = 0xD001,
        ), utc))
    }

    @Test
    fun racpReportAllAndSuccessMatchThePublicOpcodes() {
        assertTrue(GlucoseProfileRacp.REPORT_ALL.contentEquals(byteArrayOf(0x01, 0x01)))
        assertTrue(GlucoseProfileRacp.isSuccess(byteArrayOf(0x06, 0x00, 0x01, 0x01)))
        assertTrue(GlucoseProfileRacp.isEmpty(byteArrayOf(0x06, 0x00, 0x01, 0x06)))
    }

    private fun packet(
        flags: Int,
        sequence: Int,
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int,
        concentration: Int,
        offsetMinutes: Int? = null,
    ): ByteArray {
        val extra = if (offsetMinutes != null) 2 else 0
        val out = ByteArray(10 + extra + 3)
        out[0] = flags.toByte()
        put16(out, 1, sequence)
        put16(out, 3, year)
        out[5] = month.toByte()
        out[6] = day.toByte()
        out[7] = hour.toByte()
        out[8] = minute.toByte()
        out[9] = second.toByte()
        var cursor = 10
        if (offsetMinutes != null) {
            put16(out, cursor, offsetMinutes)
            cursor += 2
        }
        put16(out, cursor, concentration)
        out[cursor + 2] = 0x11
        return out
    }

    private fun put16(out: ByteArray, offset: Int, value: Int) {
        out[offset] = (value and 0xFF).toByte()
        out[offset + 1] = ((value shr 8) and 0xFF).toByte()
    }
}
