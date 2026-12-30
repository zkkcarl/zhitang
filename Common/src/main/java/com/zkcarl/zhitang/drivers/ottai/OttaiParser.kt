// 知糖 — Ottai driver
// OttaiParser.kt — BLE live/history payload framing + 12-byte record parser.
//
// Faithful to CgmMonitor.java (framing) + a1.a.e()/b()/c() (record parse,
// validity, AVERAGE rule) in the 1.1.0 watch decompile. See
// AGENTS/ottai-phase0-confirmed.md.
//
// Decrypted+trimmed payload layout:
//   bytes 0..3   status/prefix (unused by the parser)
//   bytes 4..5   frontDataNo (LE16)
//   bytes 6..7   marker/count (LE16; history continuation)
//   bytes 8..N   8- or 9-byte records (the E1.1 version string is ambiguous)
// Each BLE record becomes a 12-byte parser input:
//   {0x00,0x00} || LE16(frontDataNo + recordIndex) || record8
// 12-byte record fields:
//   [2..3] dataNo LE16
//   [4]    voltage
//   [5..7] runtime = (b5<<16) | (b7<<8) | b6        (mixed-endian, confirmed)
//   [8..9] raw current LE16
//   [10..11] temperature*100 LE16  -> /100.0
//
// Live mode parses only the LAST record; history parses all records.
//
// The record size is NOT re-decided per payload once the driver has learned it. A
// minute live notify is header + one 9-byte record + padding, which is also a valid
// length for two 8-byte records, and one record is not enough evidence to tell them
// apart. See chooseRecordSize/decisiveRecordSize.

package com.zkcarl.zhitang.drivers.ottai

data class OttaiRecord(
    val dataNo: Int,
    val voltage: Int,
    val runtimeSec: Int,
    val rawCurrent: Int,
    val temperatureC: Double,
    /** The 12-byte parser input (00 00 ‖ dataNoLE ‖ 8-byte record). */
    val recordBytes: ByteArray,
    /** Seconds since activation in a 9-byte record. The glucose formula still uses runtimeSec. */
    val sensorElapsedSec: Int? = null,
) {
    val elapsedSec: Int get() = sensorElapsedSec ?: runtimeSec
    val gridOffsetMs: Long get() = if (sensorElapsedSec == null) 0L else (sensorElapsedSec - dataNo * 60) * 1000L
}

data class OttaiReading(
    val record: OttaiRecord,
    /** Formula output (adjustGlucose); 0.0 means below-floor / invalid. */
    val adjustGlucose: Double,
    /** Time of the reading in milliseconds, or zero if the start time is unknown. */
    val monitorTimeMs: Long,
    /** False when the record fails the vendor sanity gate (a1.a.b). */
    val valid: Boolean,
)

object OttaiParser {

    const val HEADER_SIZE = 8
    const val BLE_RECORD_SIZE = 8
    /** Several firmware versions use this 9-byte format. */
    const val BLE_RECORD_SIZE_E12 = 9
    const val PARSER_RECORD_SIZE = 12
    const val INVALID_DATA_NO = 65535

    /**
     * Two sensors with the same firmware name can send different record sizes.
     * Use the packet first, then the size we learned from this sensor.
     * A known firmware name is only a fallback.
     */
    internal fun chooseRecordSize(
        payload: ByteArray,
        deviceVersion: String,
        learned: Int? = null,
    ): Int {
        contentRecordSize(payload)?.let { return it }
        // A width that cannot hold even one record in this frame is not a candidate: a 16-byte
        // live notify has an 8-byte body, which no 9-byte record fits in.
        val bodyLen = payload.size - HEADER_SIZE
        learned?.takeIf { (it == BLE_RECORD_SIZE || it == BLE_RECORD_SIZE_E12) && bodyLen >= it }
            ?.let { return it }
        confirmedRecordSize(deviceVersion)?.takeIf { bodyLen >= it }?.let { return it }
        val (nine, eight) = recordSizeEvidence(payload)
        if (nine > eight) return BLE_RECORD_SIZE_E12

        // One 9-byte record and seven extra bytes take as much space as two
        // 8-byte records. The extra bytes can look like a second reading.
        if (bodyLen == 2 * BLE_RECORD_SIZE && nine == 1 && eight == 1 && onlyNineByteClockFits(payload)) {
            return BLE_RECORD_SIZE_E12
        }
        return BLE_RECORD_SIZE
    }

    // Use this result for this packet only. A single record cannot teach us the size.
    private fun onlyNineByteClockFits(payload: ByteArray): Boolean {
        val shortRecords = frameRecordsAtWidth(payload, BLE_RECORD_SIZE)
        if (shortRecords.any { isRecordSane(parseRecord(it)) }) return false
        val record = frameRecordsAtWidth(payload, BLE_RECORD_SIZE_E12).singleOrNull() ?: return false
        return parseFrameRecord(record, payload, BLE_RECORD_SIZE_E12).sensorElapsedSec != null
    }

    /**
     * Vendor-valid record counts for a payload read as 9-byte and as 8-byte, in that order.
     *
     * Exposed so the decision, the "is this decisive" test and the driver's diagnostics all
     * read one computation instead of three that could drift.
     */
    internal fun recordSizeEvidence(payload: ByteArray): Pair<Int, Int> = Pair(
        vendorValidCount(payload, BLE_RECORD_SIZE_E12, curLo = 0, tempLo = 7),
        vendorValidCount(payload, BLE_RECORD_SIZE, curLo = 4, tempLo = 6),
    )

    /**
     * Records the winning layout needs before its margin means anything. Two candidate
     * records — all a 24-byte live notify can offer — is noise; a history page or a polled
     * live read carries nine or more.
     */
    private const val MIN_DECISIVE_RECORDS = 3

    /** How far ahead the winner must be. One record of daylight can be padding luck. */
    private const val DECISIVE_MARGIN = 2

    /**
     * The layout this payload can prove, or null when it cannot prove one.
     *
     * A confirmed version string proves it without looking at content. Otherwise the winner
     * must have at least [MIN_DECISIVE_RECORDS] vendor-valid records and lead by
     * [DECISIVE_MARGIN], which a minute live notify can never do and a history page or a
     * nine-record live read always does.
     */
    internal fun decisiveRecordSize(payload: ByteArray, deviceVersion: String): Int? =
        contentRecordSize(payload) ?: confirmedRecordSize(deviceVersion)

    /**
     * The layout the payload's own records prove, or null when they cannot.
     *
     * This outranks the version string. A 2026-09-26 trace of a sensor whose version maps to
     * the 9-byte family sent 168-byte history pages that advance 20 dataNos per frame and
     * 16-byte live notifies: 8-byte records throughout. Trusting the version read them as
     * 9-byte, so every live notify framed to zero records and only every 8th history record
     * (where the two grids happen to coincide) survived, as a bogus constant glucose.
     */
    internal fun contentRecordSize(payload: ByteArray): Int? {
        val (nine, eight) = recordSizeEvidence(payload)
        return when {
            nine >= MIN_DECISIVE_RECORDS && nine - eight >= DECISIVE_MARGIN &&
                explainsMostRecords(payload, BLE_RECORD_SIZE_E12, nine) -> BLE_RECORD_SIZE_E12
            eight >= MIN_DECISIVE_RECORDS && eight - nine >= DECISIVE_MARGIN &&
                explainsMostRecords(payload, BLE_RECORD_SIZE, eight) -> BLE_RECORD_SIZE
            else -> null
        }
    }

    /**
     * A winning layout must explain most non-padding records, not just beat the other width.
     * The Nov 5 low-current page has 17 real nine-byte records that all fail the current gate;
     * four coincidental matches among 20 eight-byte slots cannot prove a different layout.
     */
    private fun explainsMostRecords(payload: ByteArray, recSize: Int, valid: Int): Boolean {
        var framed = 0
        for (i in 0 until (payload.size - HEADER_SIZE) / recSize) {
            val src = HEADER_SIZE + i * recSize
            if ((0 until recSize).any { payload[src + it].toInt() != 0 }) framed++
        }
        return valid * 2 > framed
    }

    /** E major.minor -> record size, only for families still unambiguous on hardware. */
    private val CONFIRMED_E_FAMILIES = mapOf(
        "1.2" to BLE_RECORD_SIZE_E12, // E1.2.3(V1.7.SH2542.1) — 9-byte
    )

    /** Leading E-number of a version string: `E1.1.4(...)`, `vE1.2.3(...)`. */
    private val E_NUMBER = Regex("""(?:^|[^0-9A-Za-z])v?e(\d+)\.(\d+)""", RegexOption.IGNORE_CASE)

    /** Record size for firmware whose live format we've directly confirmed; null = unknown. */
    private fun confirmedRecordSize(deviceVersion: String): Int? {
        E_NUMBER.find(deviceVersion)
            ?.let { CONFIRMED_E_FAMILIES["${it.groupValues[1]}.${it.groupValues[2]}"] }
            ?.let { return it }
        // Pre-E-number strings. V1.5 is unambiguous — no 9-byte V1.5 exists. V1.7 is the
        // ambiguous one and is deliberately absent: it falls through to the structural
        // inference rather than asserting a layout the V-number cannot tell us.
        return if (deviceVersion.contains("V1.5", ignoreCase = true)) BLE_RECORD_SIZE else null
    }

    /** Records that pass the vendor temp/current validity gate (a1.a.b) under [recSize]. */
    private fun vendorValidCount(payload: ByteArray, recSize: Int, curLo: Int, tempLo: Int): Int {
        val count = (payload.size - HEADER_SIZE) / recSize
        var valid = 0
        for (i in 0 until count) {
            val src = HEADER_SIZE + i * recSize
            if (src + tempLo + 1 >= payload.size) break
            val current = le16(payload[src + curLo], payload[src + curLo + 1])
            val temperature = le16(payload[src + tempLo], payload[src + tempLo + 1]) / 100.0
            if (current >= 1_000 && temperature <= 45.0) valid++
        }
        return valid
    }

    private fun le16(lo: Byte, hi: Byte): Int =
        (lo.toInt() and 0xFF) or ((hi.toInt() and 0xFF) shl 8)

    /** frontDataNo from a decrypted+trimmed payload (LE16 at bytes 4..5). */
    fun frontDataNo(payload: ByteArray): Int {
        if (payload.size < 6) return 0
        return le16(payload[4], payload[5])
    }

    /**
     * Split a decrypted+trimmed payload into 12-byte parser records
     * (`{0,0} || LE16(frontDataNo+idx) || record8`). Trailing partial bytes are
     * ignored. Returns empty if there is no record region.
     */
    fun frameRecords(
        payload: ByteArray,
        deviceVersion: String = "",
        learned: Int? = null,
    ): List<ByteArray> = frameRecordsAtWidth(payload, chooseRecordSize(payload, deviceVersion, learned))

    internal fun frameRecordsAtWidth(payload: ByteArray, bleSize: Int): List<ByteArray> {
        if (payload.size <= HEADER_SIZE) return emptyList()
        val front = frontDataNo(payload)
        val nineByte = bleSize == BLE_RECORD_SIZE_E12
        val bodyLen = payload.size - HEADER_SIZE
        val count = bodyLen / bleSize
        if (count <= 0) return emptyList()
        val out = ArrayList<ByteArray>(count)
        for (i in 0 until count) {
            val src = HEADER_SIZE + i * bleSize
            // 9-byte notifies pad the frame tail with zero records; skip them so the live
            // path's records.last() lands on the real sample.
            if (nineByte && (0 until bleSize).all { payload[src + it].toInt() == 0 }) continue
            val dataNo = (front + i) and 0xFFFF
            val rec = ByteArray(PARSER_RECORD_SIZE)
            rec[2] = (dataNo and 0xFF).toByte()
            rec[3] = ((dataNo ushr 8) and 0xFF).toByte()
            if (nineByte) {
                // Keep the same inputs for the glucose formula.
                // parseFrameRecord reads the time from the original packet.
                val runtime = dataNo * 60
                rec[4] = payload[src + 6]                       // voltage
                rec[5] = ((runtime ushr 16) and 0xFF).toByte() // runtime (parser: b5<<16)
                rec[6] = (runtime and 0xFF).toByte()           // runtime (parser: | b6)
                rec[7] = ((runtime ushr 8) and 0xFF).toByte()  // runtime (parser: | b7<<8)
                rec[8] = payload[src + 0]                       // current LE lo
                rec[9] = payload[src + 1]                       // current LE hi
                rec[10] = payload[src + 7]                      // temp*100 LE lo
                rec[11] = payload[src + 8]                      // temp*100 LE hi
            } else {
                System.arraycopy(payload, src, rec, 4, BLE_RECORD_SIZE)
            }
            out.add(rec)
        }
        return out
    }

    /** Count empty slots too, so we read the right bytes. See docs/ottai-syai-timing.md. */
    internal fun parseFrameRecord(rec: ByteArray, payload: ByteArray, width: Int): OttaiRecord {
        val record = parseRecord(rec)
        if (width != BLE_RECORD_SIZE_E12) return record
        val slot = (record.dataNo - frontDataNo(payload)) and 0xffff
        val pos = HEADER_SIZE + slot * width + 4
        if (pos + 2 >= payload.size) return record
        val packed = le16(payload[pos], payload[pos + 1]) or ((payload[pos + 2].toInt() and 0xff) shl 16)
        val elapsed = packed ushr 2
        // We saw record zero 60 to 73 seconds after activation.
        // Outside the second minute, keep the old time based on the record number.
        if (elapsed - record.dataNo * 60 !in 60 until 120) return record
        return record.copy(sensorElapsedSec = elapsed)
    }

    /** Parse a 12-byte parser record into typed fields (a1.a.e field extraction). */
    fun parseRecord(rec: ByteArray): OttaiRecord {
        require(rec.size >= PARSER_RECORD_SIZE) { "record too short" }
        val dataNo = le16(rec[2], rec[3])
        val voltage = rec[4].toInt() and 0xFF
        val b5 = rec[5].toInt() and 0xFF
        val b6 = rec[6].toInt() and 0xFF
        val b7 = rec[7].toInt() and 0xFF
        val runtime = (b5 shl 16) or (b7 shl 8) or b6
        val rawCurrent = le16(rec[8], rec[9])
        val temperature = le16(rec[10], rec[11]) / 100.0
        return OttaiRecord(dataNo, voltage, runtime, rawCurrent, temperature, rec.copyOf())
    }

    /**
     * Vendor sanity gate (a1.a.b numeric part): reject dataNo==65535, and once
     * dataNo>=60 reject if |dataNo - runtime/60| > 120 (data/time skew > ~2h).
     * The app also requires userId/mac/softVersion present — those are checked by
     * the driver, not here.
     */
    fun isRecordSane(rec: OttaiRecord): Boolean {
        if (rec.dataNo == INVALID_DATA_NO) return false
        if (rec.dataNo >= 60 && kotlin.math.abs(rec.dataNo - (rec.runtimeSec / 60)) > 120) return false
        return true
    }

    /** AVERAGE-record condition (a1.a.c): runtime>=warmup, dataNo>=5, dataNo%5==0. */
    fun isAverageTick(rec: OttaiRecord, warmupSec: Int = 3200): Boolean =
        rec.runtimeSec >= warmupSec && rec.dataNo >= 5 && rec.dataNo % 5 == 0

    /**
     * Full live parse: decrypt → frame → take last record → run formula.
     * Returns null if decryption/framing yields nothing.
     */
    fun parseLive(
        cipher: ByteArray,
        sessionKeyHex: String,
        method: String,
        coefficients: List<Double>,
        activeTimeMs: Long,
    ): OttaiReading? {
        val payload = OttaiCrypto.decryptPayload(cipher, sessionKeyHex) ?: return null
        val width = chooseRecordSize(payload, "")
        val last = frameRecordsAtWidth(payload, width).lastOrNull() ?: return null
        return toReading(parseFrameRecord(last, payload, width), method, coefficients, activeTimeMs)
    }

    /** Full history parse: decrypt → frame → all records → run formula each. */
    fun parseHistory(
        cipher: ByteArray,
        sessionKeyHex: String,
        method: String,
        coefficients: List<Double>,
        activeTimeMs: Long,
    ): List<OttaiReading> {
        val payload = OttaiCrypto.decryptPayload(cipher, sessionKeyHex) ?: return emptyList()
        val width = chooseRecordSize(payload, "")
        return frameRecordsAtWidth(payload, width).map {
            toReading(parseFrameRecord(it, payload, width), method, coefficients, activeTimeMs)
        }
    }

    /** Build a reading from a 12-byte parser record (no decryption). */
    fun toReading(
        rec12: ByteArray,
        method: String,
        coefficients: List<Double>,
        activeTimeMs: Long,
    ): OttaiReading = toReading(parseRecord(rec12), method, coefficients, activeTimeMs)

    internal fun toReading(
        record: OttaiRecord,
        method: String,
        coefficients: List<Double>,
        activeTimeMs: Long,
    ): OttaiReading {
        val adjust = if (method.isBlank()) {
            0.0
        } else {
            OttaiFormula.evaluate(
                methodText = method,
                coefficients = coefficients,
                v = OttaiFormula.buildVariables(
                    rawCurrent = record.rawCurrent,
                    temperature = record.temperatureC,
                    runtimeSec = record.runtimeSec,
                    dataNo = record.dataNo,
                    voltage = record.voltage,
                ),
                recordBytes = record.recordBytes,
            )
        }
        val monitorMs = if (activeTimeMs > 0L) activeTimeMs + record.elapsedSec * 1000L else 0L
        return OttaiReading(record, adjust, monitorMs, isRecordSane(record))
    }
}
