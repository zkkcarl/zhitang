// AnytimeAlgorithm.kt — Glucose computation, pure Kotlin. No vendor `.so` for readings.
//
// Paths:
//
//  1. NATIVE_PORT: `AnytimeNativeAlgorithm`, the pure-Kotlin port of the SHIPPED
//     vendor `.so` CT3 kernel (`yqidui_PX3`). Used for the CT3 families.
//     Validated against a Unicorn oracle (AnytimeNativeCt3Tests); stateful and
//     per-sensor, state persisted via AnytimeRegistry.
//
//  2. MODEL: `AnytimeCalibrator`, the pure-Kotlin port of the Reference App's MK4
//     chain (see docs/MK4_FINAL_SUMMARY.md), used for CT4. Empirical CT-14 model
//     for CT2. Stateful and per-sensor: see `calibratorFor`/`restoreCalibratorState`.
//     Only advanced from the live path (`advanceModelFallback = true`);
//     history/backfill records are not guaranteed ascending (recent-tail-first
//     backfill can revisit older ids after newer ones), so backfill uses LINEAR.
//
//  3. LINEAR: Pure-Kotlin raw display lane. It is not a replacement for the
//     algorithm and stays separate from the Auto lane; Auto+Raw modes must never
//     copy the auto value into the raw lane.
//
// CT5 is transmitter-computed (`fromComputedRecord`) with a learned Iw→mg/dL scale
// (`AnytimeCt5RawScale`), and never calls `compute()`.
//
// No JNI: the vendor `libalgorithm-jni.so` is not packaged and is not consulted for
// readings or QR decoding (`AnytimeQr` is the pure-Kotlin parser).
//
// This module hides the choice from callers — `compute()` always returns a `Result`.

package com.zkcarl.zhitang.drivers.anytime

import com.zkcarl.zhitang.Log

object AnytimeAlgorithm {

    /** 15 minutes at one record every 3 minutes. */
    private const val REFERENCE_MAX_LAG_RECORDS = 5

    // When a CT3 value counts as independent of missing records; see [assumeMissingCt3].
    private const val CT3_AGREEMENT_MGDL = 5f
    private const val CT3_AGREEMENT_SHARE = 0.05f
    private const val CT3_ASSUMED_LOW_MGDL = 40f
    private const val CT3_ASSUMED_HIGH_MGDL = 400f
    private const val CT3_START_RECORDS = 3

    /** mg/dL per nA, times K. */
    private const val CT3_MGDL_K_PER_NA = 12f

    /** From 70 nA on, the algorithm reports a signal error instead. */
    private const val CT3_ASSUMED_HIGH_NA = 65f

    /**
     * What missing records may have held: the current at a position in a gap of a given size, from
     * the straight line across the gap and the lowest and highest current there could be. Either
     * extreme throughout, only at the start, only at the end, and changing over to the other one.
     */
    private val ct3AssumedGaps: List<(position: Int, size: Int, line: Float, low: Float, high: Float) -> Float> =
        listOf(true, false).flatMap { lowEnd ->
            fun end(low: Float, high: Float) = if (lowEnd) low else high
            fun other(low: Float, high: Float) = if (lowEnd) high else low
            listOf<(Int, Int, Float, Float, Float) -> Float>(
                { _, _, _, low, high -> end(low, high) },
                { position, _, line, low, high -> if (position < 5) end(low, high) else line },
            ) + listOf(2, 5).map<Int, (Int, Int, Float, Float, Float) -> Float> { last ->
                { position, size, line, low, high -> if (position >= size - last) end(low, high) else line }
            } + listOf(2, 5, 10).map<Int, (Int, Int, Float, Float, Float) -> Float> { last ->
                { position, size, _, low, high -> if (position >= size - last) end(low, high) else other(low, high) }
            }
        }

    private const val TAG = AnytimeConstants.TAG

    enum class Source { NATIVE, NATIVE_PORT, MODEL, LINEAR }

    /** One [AnytimeCalibrator] per sensor session, keyed by the persistent sensor id (SerialNumber). */
    private val calibrators = java.util.concurrent.ConcurrentHashMap<String, AnytimeCalibrator>()

    private fun calibratorFor(persistentSensorId: String, k0: Float): AnytimeCalibrator {
        val existing = calibrators[persistentSensorId]
        if (existing != null && existing.k0 == k0) return existing
        val created = AnytimeCalibrator(k0)
        calibrators[persistentSensorId] = created
        return created
    }

    /** Seed the pool from persisted state, e.g. in `restoreFromPersistence`, before any live call. */
    @JvmStatic
    fun restoreCalibratorState(persistentSensorId: String, k0: Float, state: AnytimeCalibrator.State) {
        if (persistentSensorId.isBlank() || k0 <= 0f) return
        val calibrator = AnytimeCalibrator(k0)
        calibrator.restoreState(state)
        calibrators[persistentSensorId] = calibrator
    }

    /** Read current continuity state for persistence, e.g. in `persistAlgorithmState`. */
    @JvmStatic
    fun snapshotCalibratorState(persistentSensorId: String): AnytimeCalibrator.State? =
        calibrators[persistentSensorId]?.snapshot()

    /** Drop pooled state for a sensor being removed/replaced. */
    @JvmStatic
    fun clearCalibratorState(persistentSensorId: String) {
        calibrators.remove(persistentSensorId)
    }

    // ---- CT3 native-port state (the vendored CT3 chain, pure Kotlin) ----

    private class NativePort(var state: AnytimeNativeState = AnytimeNativeState()) {
        /** The vendor `dynamic[0]`: the previous sample's glucose id. */
        var previousGlucoseId: Int = -1

        /** How many records this state has seen; 0 after a restore, where it is not known. */
        var recordsFed: Int = 0

        var previousRecord: AnytimeRawRecord? = null

        /** Fingersticks this state has used, by target id, and the record it used each on. */
        val usedReferences = HashMap<Int, Int>()

        /** It started after the session did, so nothing says how far off it is. */
        var missesStart: Boolean = false

        /** The same calculation for each of [ct3AssumedGaps]; none while no record is missing. */
        var assumed: List<NativePort> = emptyList()

        fun copy() = NativePort(state.copy()).also {
            it.previousGlucoseId = previousGlucoseId
            it.usedReferences += usedReferences
        }
    }

    private val nativePorts = java.util.concurrent.ConcurrentHashMap<String, NativePort>()

    /** Same algorithm, fed with pulled history; kept apart so it cannot disturb the live state. */
    private val historyPorts = java.util.concurrent.ConcurrentHashMap<String, NativePort>()

    private fun nativePortFor(persistentSensorId: String): NativePort =
        nativePorts.getOrPut(persistentSensorId) { NativePort() }

    /** Seed the pool from persisted state before the first live call. */
    @JvmStatic
    fun restoreNativePortState(persistentSensorId: String, encoded: String) {
        if (persistentSensorId.isBlank()) return
        AnytimeNativeState.decode(encoded)?.let { nativePorts[persistentSensorId] = NativePort(it) }
    }

    /** Read current continuity state for persistence; null when there is none. */
    @JvmStatic
    fun snapshotNativePortState(persistentSensorId: String): String? =
        nativePorts[persistentSensorId]?.state?.encode()

    @JvmStatic
    fun clearNativePortState(persistentSensorId: String) {
        nativePorts.remove(persistentSensorId)
        historyPorts.remove(persistentSensorId)
    }

    /** The record on which the CT3 port used the fingerstick for [targetGlucoseId]; 0 until it has, which may be never. */
    @JvmStatic
    fun ct3ReferenceUsedAt(persistentSensorId: String, targetGlucoseId: Int): Int =
        nativePorts[persistentSensorId]?.usedReferences?.get(targetGlucoseId)
            ?: historyPorts[persistentSensorId]?.usedReferences?.get(targetGlucoseId)
            ?: 0

    /** True when glucose comes from the CT3 port, which needs the factory K/R. */
    @JvmStatic
    fun usesCt3Port(qr: AnytimeQrCalibration?, family: AnytimeConstants.FamilyEntry): Boolean =
        qr?.isFactoryCalibration == true && isCt3Family(family)

    /**
     * Brings the live state up to date before the next live record.
     *
     * The CT3 algorithm settles over the sensor's first ~600 records and carries its state
     * from one to the next, so it has to see all of them in order, as in the vendor app.
     * Started mid-session it reads up to 43 % high. [earlier] holds every known record before
     * the live one; when the state has not seen them all, it is rebuilt from them. [references]
     * holds every fingerstick already applied and the latest one, as the rebuilt state needs them all.
     */
    @JvmStatic
    fun catchUpCt3(
        persistentSensorId: String,
        earlier: List<AnytimeRawRecord>,
        qr: AnytimeQrCalibration,
        family: AnytimeConstants.FamilyEntry,
        references: List<AnytimeReferenceCalibrationRecord>,
    ) {
        if (earlier.size <= nativePortFor(persistentSensorId).recordsFed) return
        val rebuilt = NativePort()
        runCatching {
            earlier.forEach { stepCt3(rebuilt, it, qr, family, references) }
        }.onSuccess { nativePorts[persistentSensorId] = rebuilt }
            .onFailure { Log.w(TAG, "CT3 replay failed: ${it.message}; keeping the current state") }
    }

    /**
     * CT3 results for the history records from [fromId] on, by glucose id. [records] holds
     * every known record up to the last one wanted, ascending. Continues from the previous
     * call when nothing older turned up since, and starts over otherwise.
     */
    @JvmStatic
    fun computeCt3History(
        persistentSensorId: String,
        records: List<AnytimeRawRecord>,
        fromId: Int,
        qr: AnytimeQrCalibration,
        family: AnytimeConstants.FamilyEntry,
        references: List<AnytimeReferenceCalibrationRecord>,
    ): Map<Int, Result> = runCatching {
        val previous = historyPorts[persistentSensorId]?.takeIf { port ->
            port.previousGlucoseId < fromId &&
                records.count { it.glucoseId <= port.previousGlucoseId } == port.recordsFed
        }
        val port = previous ?: NativePort().also { historyPorts[persistentSensorId] = it }
        val fedThrough = port.previousGlucoseId
        records.filter { it.glucoseId > fedThrough }
            .map { stepCt3(port, it, qr, family, references) }
            .filter { it.glucoseId >= fromId }
            .associateBy { it.glucoseId }
    }.getOrElse {
        Log.w(TAG, "CT3 history failed: ${it.message}; using linear fallback")
        historyPorts.remove(persistentSensorId)
        emptyMap()
    }

    /** CT3 families: the vendor kernel is the only source we port ourselves. */
    internal fun isCt3Family(family: AnytimeConstants.FamilyEntry): Boolean =
        when (family.family) {
            AnytimeConstants.Family.CT3,
            AnytimeConstants.Family.CT3_PLUS,
            AnytimeConstants.Family.CT3_YUWELL,
            AnytimeConstants.Family.CT3_ULTRASONIC,
            -> true
            else -> false
        }

    /**
     * Pure-Kotlin CT3 chain (`AnytimeNativeAlgorithm`), used when the vendor `.so`
     * is absent. Stateful and per sensor; only advance from the live path.
     */
    private fun stepCt3(
        port: NativePort,
        record: AnytimeRawRecord,
        calibration: AnytimeQrCalibration,
        family: AnytimeConstants.FamilyEntry,
        references: List<AnytimeReferenceCalibrationRecord>,
    ): Result {
        val rawMgdl = computeLinear(record, calibration.k, calibration.r, family, calibration.voltageFlag).rawMgdl
        if (record.glucoseId > port.previousGlucoseId + 1) assumeMissingCt3(port, record, calibration)
        val out = feedCt3(port, record, calibration, references)
        val possible = port.assumed.map { feedCt3(it, record, calibration, references) } + out
        val possibleMgdl = possible.minOf { it.mgdl }..possible.maxOf { it.mgdl }
        val needsMissing = port.missesStart ||
            possibleMgdl.last - possibleMgdl.first > maxOf(CT3_AGREEMENT_MGDL, out.mgdl * CT3_AGREEMENT_SHARE)

        val mmol = out.glucose.coerceAtLeast(AnytimeConstants.ALGO_MMOL_FLOOR.toFloat())
        val mgdlTimes10 = (out.mgdl * 10)
            .coerceIn(AnytimeConstants.ALGO_MGDL_MIN_TIMES10, AnytimeConstants.ALGO_MGDL_MAX_TIMES10)
        return Result(
            glucoseId = record.glucoseId,
            mmol = mmol,
            mgdlTimes10 = mgdlTimes10,
            ibNa = record.ibNa,
            iwNa = record.iwNa,
            temperatureC = record.temperatureC,
            trend = out.trend,
            errorCode = out.errorCode,
            warnCode = out.warn,
            source = Source.NATIVE_PORT,
            rawMgdl = rawMgdl,
            atFloor = out.isAtFloor(),
            needsMissing = needsMissing,
            possibleMgdl = possibleMgdl,
            possiblyAtFloor = possible.any { it.isAtFloor() } && !possible.all { it.isAtFloor() },
        )
    }

    private fun AnytimeNativeOutput.isAtFloor() = glucose <= AnytimeConstants.CT3_NATIVE_MMOL_FLOOR

    /** One record through one state. */
    private fun feedCt3(
        port: NativePort,
        record: AnytimeRawRecord,
        calibration: AnytimeQrCalibration,
        references: List<AnytimeReferenceCalibrationRecord>,
    ): AnytimeNativeOutput {
        // Once per fingerstick: the port takes the reference as this record's glucose, so
        // attached to every later record as well it would pin the output to that value.
        // One applied before goes on the same record again, or a replay ends up elsewhere.
        val due = references.lastOrNull {
            it.targetGlucoseId !in port.usedReferences && record.glucoseId >= it.appliedGlucoseId &&
                shouldAttachReferenceBg(record.glucoseId, it.targetGlucoseId, it.referenceMgdlTimes10)
        }
        fun input(reference: AnytimeReferenceCalibrationRecord?) = AnytimeNativeInput().apply {
            glucoseId = record.glucoseId
            iw = record.iwNa
            ib = record.ibNa
            temperatureC = record.temperatureC
            k0 = calibration.k
            r = calibration.r
            // Matches the JNI path: only the fingerstick fields are attached.
            flags = if (reference != null) 0x80 else 0
            newBgValue = if (reference != null) reference.referenceMgdlTimes10 / 10f else 0f
        }
        // Set at the floor, a fingerstick turns "low" into a steady, normal-looking value.
        val reference = due?.takeIf {
            AnytimeNativeAlgorithm.process(input(null), port.state.copy(), port.previousGlucoseId)
                .glucose > AnytimeConstants.CT3_NATIVE_MMOL_FLOOR
        }
        val out = AnytimeNativeAlgorithm.process(input(reference), port.state, port.previousGlucoseId)
        // It needs a settled trend, so after a signal error a later record within reach tries again.
        if (out.referenceUsed && reference != null) port.usedReferences[reference.targetGlucoseId] = record.glucoseId
        if (record.glucoseId > port.previousGlucoseId) port.recordsFed++
        port.previousGlucoseId = record.glucoseId
        port.previousRecord = record
        return out
    }

    /**
     * Records are missing before [next]. The vendor algorithm just carries on, and depending on
     * what they held the result is then right or up to 170 mg/dL off. What they held can't be
     * guessed: a dip in the gap may leave no trace in the records around it. So more states get
     * the most extreme gaps, see [ct3AssumedGaps]. Once all of them agree with the real state,
     * the missing records no longer matter.
     *
     * Without the start of the session this says nothing: all of them would settle on the same
     * wrong level. Up to [CT3_START_RECORDS] records there are compared like any other gap.
     */
    private fun assumeMissingCt3(port: NativePort, next: AnytimeRawRecord, calibration: AnytimeQrCalibration) {
        val before = port.previousRecord
        if (before == null && next.glucoseId > CT3_START_RECORDS) port.missesStart = true
        if (port.missesStart) return
        if (port.assumed.isEmpty()) port.assumed = ct3AssumedGaps.map { port.copy() }
        val from = before ?: next
        val first = port.previousGlucoseId + 1
        val size = next.glucoseId - first
        val low = CT3_ASSUMED_LOW_MGDL * calibration.k / CT3_MGDL_K_PER_NA
        val high = minOf(CT3_ASSUMED_HIGH_NA, CT3_ASSUMED_HIGH_MGDL * calibration.k / CT3_MGDL_K_PER_NA)
        for (position in 0 until size) {
            val share = (position + 1f) / (size + 1)
            fun line(value: (AnytimeRawRecord) -> Float) = value(from) + (value(next) - value(from)) * share
            port.assumed.zip(ct3AssumedGaps).forEach { (assumed, current) ->
                val record = next.copy(
                    glucoseId = first + position,
                    iwNa = current(position, size, line { it.iwNa }, low, high),
                    ibNa = line { it.ibNa },
                    temperatureC = line { it.temperatureC },
                )
                feedCt3(assumed, record, calibration, references = emptyList())
            }
        }
    }

    /** Algorithm output. Mirrors the native `DataOutput` where the bundled JNI provides it. */
    data class Result(
        val glucoseId: Int,
        val mmol: Float,
        val mgdlTimes10: Int,
        val ibNa: Float,
        val iwNa: Float,
        val temperatureC: Float,
        val trend: Int,
        val errorCode: Int,
        val warnCode: Int,
        val source: Source,
        /** Uncalibrated/simple K/R glucose estimate for raw-history view. */
        val rawMgdl: Float = Float.NaN,
        // Native-only diagnostics (NaN/-1 for linear path):
        val sensitivityCoefficient: Float = Float.NaN,
        val kBase: Float = Float.NaN,
        val kAuto: Float = Float.NaN,
        val iw30Iir: Float = Float.NaN,
        val iw48Iir: Float = Float.NaN,
        val beVoltageMv: Int = Int.MIN_VALUE,
        val weVoltageMv: Int = Int.MIN_VALUE,
        val reVoltageMv: Int = Int.MIN_VALUE,
        val ceVoltageMv: Int = Int.MIN_VALUE,
        val bVoltageMv: Int = Int.MIN_VALUE,
        /** Official native calibration status; -1 when the native path did not report it. */
        val calibrationStatus: Int = AnytimeCalibrationPolicy.CALIBRATION_STATUS_UNKNOWN,
        /**
         * CT3 only: the signal is below what the algorithm can report, so the value is the
         * output floor, not a measurement. It says "low" but carries no level to calibrate.
         */
        val atFloor: Boolean = false,
        /** CT3 only: earlier records are missing that could change this value, so it must not be shown or stored. */
        val needsMissing: Boolean = false,
        /** CT3 only: what this value could be, depending on the missing records. */
        val possibleMgdl: IntRange? = null,
        /** CT3 only: whether it is at the floor depends on the missing records. */
        val possiblyAtFloor: Boolean = false,
    ) {
        val mgdl: Float get() = mgdlTimes10 / 10f
    }

    /**
     * A fingerstick targets the next record. If that one is missing a slightly later one will
     * do, but not a record from a time the fingerstick says nothing about.
     */
    internal fun shouldAttachReferenceBg(
        recordGlucoseId: Int,
        referenceGlucoseId: Int,
        referenceMgdlTimes10: Int,
    ): Boolean =
        referenceGlucoseId > 0 && referenceMgdlTimes10 > 0 &&
            recordGlucoseId - referenceGlucoseId in 0 until REFERENCE_MAX_LAG_RECORDS

    /**
     * Run the algorithm on a single raw record.
     *
     * @param record   parsed `RX_PUSH_GLUCOSE` / `RX_PULL_GLUCOSE` record
     * @param qr       calibration from the QR (K/R + chemistry IDs)
     * @param family   sensor family + algorithm dispatch id
     * @param sensorIdName advertised name (the JNI uses it to re-detect family)
     * @param sampleTimeMs wall-clock ms for this sample
     * @param lastReferenceBgMgdlTimes10 last fingerstick (mg/dL × 10), 0 if none
     * @param lastReferenceBgGlucoseId   id of the record at which it was set
     * @param sessionPacketsSinceInit    packet count since session start (warmup gate)
     * @param sensorStartTimeMs          estimated time for glucose id 0
     */
    @JvmStatic
    fun compute(
        record: AnytimeRawRecord,
        qr: AnytimeQrCalibration?,
        family: AnytimeConstants.FamilyEntry,
        sensorIdName: String,
        sampleTimeMs: Long,
        lastReferenceBgMgdlTimes10: Int = 0,
        lastReferenceBgGlucoseId: Int = 0,
        sessionPacketsSinceInit: Int = 0,
        recentRecords: List<AnytimeRawRecord> = listOf(record),
        recentRecordsProvider: (() -> List<AnytimeRawRecord>)? = null,
        sensorStartTimeMs: Long = 0L,
        logNativeFallbackWarnings: Boolean = true,
        /** Stable per-sensor key for the MODEL calibrator pool; see `calibratorFor`. */
        persistentSensorId: String = sensorIdName,
        /**
         * Advance the stateful MODEL fallback for this call. Only the live push
         * path may set this true — backfill ids are not guaranteed ascending
         * (recent-tail-first), which would corrupt the calibrator's continuity.
         */
        advanceModelFallback: Boolean = false,
        /** CT3: every fingerstick already applied, and the latest one. */
        references: List<AnytimeReferenceCalibrationRecord> =
            listOf(AnytimeReferenceCalibrationRecord(lastReferenceBgGlucoseId, lastReferenceBgMgdlTimes10)),
    ): Result {
        val k = qr?.k ?: 0f
        val r = qr?.r ?: 0f
        val voltageFlag = qr?.voltageFlag ?: 0
        val linear = computeLinear(record, k, r, family, voltageFlag)
        val calibration = qr?.takeIf { it.isFactoryCalibration }
        if (family.family == AnytimeConstants.Family.CT2) {
            return computeCt14(record, sampleTimeMs, sensorStartTimeMs)
        }
        if (family.family == AnytimeConstants.Family.CT4) {
            return computeModel(record, k, persistentSensorId, linear.rawMgdl)
        }
        // No vendor `libalgorithm-jni.so` path: CT2 (empirical), CT4 (MK4) and CT5
        // (transmitter-computed + learned scale) are pure Kotlin, and CT3 runs the
        // pure-Kotlin port below. The vendor blob is never consulted for glucose.
        // CT3 has no reference model of its own: the pure-Kotlin native port is the
        // only calibrated path, and LINEAR the last resort. MODEL (MK4) is CT4-only,
        // so it is never used for CT3.
        if (isCt3Family(family)) {
            if (calibration != null && advanceModelFallback) {
                runCatching {
                    return stepCt3(
                        port = nativePortFor(persistentSensorId),
                        record = record,
                        calibration = calibration,
                        family = family,
                        references = references,
                    )
                }.onFailure { t ->
                    if (logNativeFallbackWarnings) {
                        Log.w(TAG, "CT3 native port failed: ${t.message}; using linear fallback")
                    }
                }
            }
            return linear
        }
        if (advanceModelFallback && k > 0f) {
            return computeModel(record, k, persistentSensorId, linear.rawMgdl)
        }
        return linear
    }

    /**
     * Reference App MK4 chain (see docs/MK4_FINAL_SUMMARY.md), stateful per
     * [persistentSensorId]. Only call with ascending [AnytimeRawRecord.glucoseId]
     * per sensor — see `advanceModelFallback` on [compute].
     */
    private fun computeModel(
        record: AnytimeRawRecord,
        k0: Float,
        persistentSensorId: String,
        rawMgdl: Float,
    ): Result {
        // CT4 has no factory QR, so k0 is usually 0. Fall back to the MK4
        // reference K0 (1.13); 0 would divide by zero in AnytimeCalibrator.
        val effectiveK0 = if (k0 > 0f) k0 else AnytimeConstants.CT4_DEFAULT_K0
        val calibrator = calibratorFor(persistentSensorId, effectiveK0)
        val filteredMmol = calibrator.computeNext(record)
        val mmol = filteredMmol.coerceAtLeast(AnytimeConstants.ALGO_MMOL_FLOOR.toFloat())
        val mgdlTimes10 = (mmol * 18.0f * 10f + 0.5f).toInt()
            .coerceIn(AnytimeConstants.ALGO_MGDL_MIN_TIMES10, AnytimeConstants.ALGO_MGDL_MAX_TIMES10)
        return Result(
            glucoseId = record.glucoseId,
            mmol = mmol,
            mgdlTimes10 = mgdlTimes10,
            ibNa = record.ibNa,
            iwNa = record.iwNa,
            temperatureC = record.temperatureC,
            trend = 6, // TREND_NONE — model path doesn't compute trend, same as linear
            errorCode = 0,
            warnCode = 0,
            source = Source.MODEL,
            rawMgdl = rawMgdl,
        )
    }

    /** Linear K/R fallback. */
    @JvmStatic
    fun computeLinear(
        record: AnytimeRawRecord,
        k: Float,
        r: Float,
        family: AnytimeConstants.FamilyEntry? = null,
        voltageFlag: Int = 0,
    ): Result {
        // Effective K/R defaults if the QR wasn't scanned: empirical CT3 averages.
        val kEff = if (k > 0f) k else 0.30f
        val rEff = if (r > 0f) r else 50f
        val rawIw = normalizedRawIw(record.iwNa, family, voltageFlag)
        val rawMmol = kEff * rawIw + rEff / 100f
        val mmol = rawMmol.coerceAtLeast(AnytimeConstants.ALGO_MMOL_FLOOR.toFloat())
        val mgdlTimes10 = (mmol * 18.0f * 10f + 0.5f).toInt()
            .coerceIn(AnytimeConstants.ALGO_MGDL_MIN_TIMES10, AnytimeConstants.ALGO_MGDL_MAX_TIMES10)
        return Result(
            glucoseId = record.glucoseId,
            mmol = mmol,
            mgdlTimes10 = mgdlTimes10,
            ibNa = record.ibNa,
            iwNa = record.iwNa,
            temperatureC = record.temperatureC,
            trend = 6, // TREND_NONE — linear path doesn't compute trend
            errorCode = 0,
            warnCode = 0,
            source = Source.LINEAR,
            rawMgdl = rawMmol * 18.0f,
            atFloor = family != null && isCt3Family(family) && rawMmol < AnytimeConstants.ALGO_MMOL_FLOOR,
        )
    }

    /** CT2 aging-compensated raw current, nA. Split out so the term is unit-testable. */
    @JvmStatic
    fun ct14RawNa(iwNa: Float, sampleTimeMs: Long, sensorStartTimeMs: Long): Float {
        val elapsedDays = if (sensorStartTimeMs > 0L && sampleTimeMs > sensorStartTimeMs) {
            (sampleTimeMs - sensorStartTimeMs).toFloat() / 86_400_000f
        } else {
            0f
        }
        return iwNa + AnytimeConstants.CT14_AGING_NA_PER_DAY * elapsedDays
    }

    /**
     * CT2/CT-14 empirical model (see [AnytimeConstants.CT14_AGING_NA_PER_DAY]):
     *
     *   raw        = Iw + 0.4 · elapsedDays      (aging drift of the sensor)
     *   stock_mmol = (raw − intercept) / slope   (default CT2 calibration)
     *
     * The user's fingerstick calibration is applied later by the caller
     * (`AnytimeBleManager.applyUserCalibration`), on top of this stock value.
     */
    @JvmStatic
    fun computeCt14(
        record: AnytimeRawRecord,
        sampleTimeMs: Long,
        sensorStartTimeMs: Long,
    ): Result {
        val rawNa = ct14RawNa(record.iwNa, sampleTimeMs, sensorStartTimeMs)
        val stockMmol = (rawNa - AnytimeConstants.CT14_DEFAULT_INTERCEPT) / AnytimeConstants.CT14_DEFAULT_SLOPE
        val mmol = stockMmol.coerceAtLeast(AnytimeConstants.ALGO_MMOL_FLOOR.toFloat())
        val mgdlTimes10 = (mmol * 18.0f * 10f + 0.5f).toInt()
            .coerceIn(AnytimeConstants.ALGO_MGDL_MIN_TIMES10, AnytimeConstants.ALGO_MGDL_MAX_TIMES10)
        return Result(
            glucoseId = record.glucoseId,
            mmol = mmol,
            mgdlTimes10 = mgdlTimes10,
            ibNa = record.ibNa,
            iwNa = record.iwNa,
            temperatureC = record.temperatureC,
            trend = 6, // TREND_NONE — this path does not compute a trend
            errorCode = 0,
            warnCode = 0,
            source = Source.LINEAR,
            rawMgdl = stockMmol * 18.0f,
        )
    }

    /** Use vendor-computed `0x0C` record directly (bypasses algorithm). */
    @JvmStatic
    fun fromComputedRecord(
        rec: AnytimeComputedRecord,
        qr: AnytimeQrCalibration? = null,
        family: AnytimeConstants.FamilyEntry? = null,
    ): Result {
        val rawLinear = computeLinear(
            AnytimeRawRecord(
                indexInPacket = 0,
                glucoseId = rec.glucoseId,
                ibNa = rec.ibNa,
                iwNa = rec.iwNa,
                temperatureC = rec.temperatureC,
                recordBytes = ByteArray(0),
            ),
            qr?.k ?: 0f,
            qr?.r ?: 0f,
            family,
            qr?.voltageFlag ?: 0,
        )
        val mgdlTimes10 = (rec.gluMgdl * 10).coerceIn(
            AnytimeConstants.ALGO_MGDL_MIN_TIMES10,
            AnytimeConstants.ALGO_MGDL_MAX_TIMES10,
        )
        return Result(
            glucoseId = rec.glucoseId,
            mmol = rec.gluMmol,
            mgdlTimes10 = mgdlTimes10,
            ibNa = rec.ibNa,
            iwNa = rec.iwNa,
            temperatureC = rec.temperatureC,
            trend = rec.trend,
            errorCode = rec.errorCode,
            warnCode = rec.warnCode,
            source = Source.NATIVE, // it's transmitter-native, even more authoritative
            rawMgdl = rawLinear.rawMgdl,
            beVoltageMv = rec.beVoltageMv,
            weVoltageMv = rec.weVoltageMv,
            reVoltageMv = rec.reVoltageMv,
            ceVoltageMv = rec.ceVoltageMv,
            bVoltageMv = rec.batteryRaw,
        )
    }

    /**
     * Decode the QR string with the pure-Kotlin parser (see [AnytimeQr], which ports
     * the vendor's own regex shapes). No JNI fallback: the vendor `decodeCT` is not
     * packaged and, on real labels, mis-reads some codes (a 15-day CT4 sticker comes
     * back with `lifeTime = 6`).
     */
    @JvmStatic
    fun decodeQr(qr: String): AnytimeQrCalibration? = AnytimeQr.parse(qr)

    private fun normalizedRawIw(
        iwNa: Float,
        family: AnytimeConstants.FamilyEntry?,
        voltageFlag: Int,
    ): Float {
        if (iwNa <= 0f || !iwNa.isFinite()) return iwNa
        return if (family?.family == AnytimeConstants.Family.CT4 && voltageFlag == 1) {
            iwNa / 2f
        } else {
            iwNa
        }
    }

}
