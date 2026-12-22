package com.zkcarl.zhitang.glucosemeter

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.pow
import kotlin.math.roundToInt

data class GlucoseProfileReading(
    val sequence: Int,
    val timestampMillis: Long,
    val timeOffsetMinutes: Int,
    val mgdl: Float,
    val contextFollows: Boolean,
)

/**
 * Decodes a Bluetooth SIG Glucose Measurement (0x2A18) notification.
 * Field order and units follow the public Glucose Service specification.
 */
object GlucoseProfileMeasurement {
    private const val FLAG_TIME_OFFSET = 0x01
    private const val FLAG_CONCENTRATION = 0x02
    private const val FLAG_MOL_PER_L = 0x04
    private const val FLAG_STATUS = 0x08
    private const val FLAG_CONTEXT = 0x10
    private const val BASE_LENGTH = 10
    private const val MMOL_TO_MGDL = 18f

    fun parse(packet: ByteArray, timeZone: TimeZone = TimeZone.getDefault()): GlucoseProfileReading? {
        if (packet.size < BASE_LENGTH) return null
        val flags = packet[0].toInt() and 0xFF
        val hasOffset = flags and FLAG_TIME_OFFSET != 0
        val hasConcentration = flags and FLAG_CONCENTRATION != 0
        val molPerL = flags and FLAG_MOL_PER_L != 0
        val hasStatus = flags and FLAG_STATUS != 0
        val expected = BASE_LENGTH +
            (if (hasOffset) 2 else 0) +
            (if (hasConcentration) 3 else 0) +
            (if (hasStatus) 2 else 0)
        if (packet.size < expected) return null
        val sequence = u16(packet, 1)
        val year = u16(packet, 3)
        val month = packet[5].toInt() and 0xFF
        val day = packet[6].toInt() and 0xFF
        val hour = packet[7].toInt() and 0xFF
        val minute = packet[8].toInt() and 0xFF
        val second = packet[9].toInt() and 0xFF
        val timestamp = localMillis(year, month, day, hour, minute, second, timeZone) ?: return null
        var cursor = BASE_LENGTH
        var offsetMinutes = 0
        if (hasOffset) {
            offsetMinutes = s16(packet, cursor)
            cursor += 2
        }
        if (!hasConcentration) return null
        val raw = u16(packet, cursor)
        val concentration = sfloat(raw) ?: return null
        val mgdl = if (molPerL) concentration * 1000f * MMOL_TO_MGDL else concentration * 100_000f
        if (!mgdl.isFinite() || mgdl <= 0f) return null
        return GlucoseProfileReading(
            sequence = sequence,
            timestampMillis = timestamp + offsetMinutes * 60_000L,
            timeOffsetMinutes = offsetMinutes,
            mgdl = mgdl,
            contextFollows = flags and FLAG_CONTEXT != 0,
        )
    }

    fun mgdlTenths(reading: GlucoseProfileReading): Int = (reading.mgdl * 10f).roundToInt()

    private fun sfloat(raw: Int): Float? {
        when (raw) {
            0x07FE -> return Float.POSITIVE_INFINITY
            0x0802 -> return Float.NEGATIVE_INFINITY
            0x07FF, 0x0800, 0x0801 -> return null
        }
        var mantissa = raw and 0x0FFF
        if (mantissa >= 0x0800) mantissa -= 0x1000
        var exponent = raw shr 12
        if (exponent >= 0x0008) exponent -= 0x0010
        return (mantissa * 10.0.pow(exponent.toDouble())).toFloat()
    }

    private fun localMillis(
        year: Int,
        month: Int,
        day: Int,
        hour: Int,
        minute: Int,
        second: Int,
        timeZone: TimeZone,
    ): Long? {
        if (year < 1582 || month !in 1..12 || day !in 1..31) return null
        if (hour !in 0..23 || minute !in 0..59 || second !in 0..59) return null
        val calendar = Calendar.getInstance(timeZone)
        calendar.clear()
        calendar.set(year, month - 1, day, hour, minute, second)
        if (calendar.get(Calendar.YEAR) != year ||
            calendar.get(Calendar.MONTH) != month - 1 ||
            calendar.get(Calendar.DAY_OF_MONTH) != day
        ) {
            return null
        }
        return calendar.timeInMillis
    }

    private fun u16(packet: ByteArray, offset: Int): Int =
        (packet[offset].toInt() and 0xFF) or ((packet[offset + 1].toInt() and 0xFF) shl 8)

    private fun s16(packet: ByteArray, offset: Int): Int {
        val value = u16(packet, offset)
        return if (value >= 0x8000) value - 0x10000 else value
    }
}
