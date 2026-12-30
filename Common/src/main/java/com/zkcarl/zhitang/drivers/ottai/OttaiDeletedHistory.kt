package com.zkcarl.zhitang.drivers.ottai

import kotlin.math.abs
import com.zkcarl.zhitang.HistoryRepositoryAccess
import com.zkcarl.zhitang.Log

/**
 * Keeps readings the user deleted (one by one or with Clear history) from coming back.
 *
 * Ottai re-reads its history over BLE and dates every record from the stream anchor, which can
 * have moved since the deleted row was stored. The store's tombstone check compares exact
 * milliseconds, so a re-read record slipped past it and the deletion was undone on the next
 * reconnect; after Clear history the whole sensor history returned. A deleted row is matched to
 * the record it held through the start that dated it ([OttaiDatingJournal]), not by its minute,
 * which after the anchor moves across a minute boundary is the neighbour's.
 */
internal object OttaiDeletedHistory {
    private const val TAG = "OttaiDeletedHistory"

    /**
     * Records in [fromDataNo]..[toDataNo] whose stored row the user deleted. A tombstone maps
     * through a journaled start whose minute grid it sits on, inside the records that start
     * dated; one that two starts could map matches nothing, so a reading the user kept is not
     * hidden for it. A row that was in the future when it was deleted is left out: an older
     * build dated it from a wrong start, so its time names no record. A failed lookup only
     * loses the protection.
     */
    fun deletedDataNos(sensorId: String, journal: OttaiDatingJournal, fromDataNo: Int, toDataNo: Int): Set<Int> {
        val span = journal.spanMs(fromDataNo, toDataNo) ?: return emptySet()
        val deleted = HistoryRepositoryAccess.getDeletedPastHistoryTimestampsForSensorOrNull(sensorId, span.first, span.last)
            ?: return emptySet()
        return deleted.asList().mapNotNullTo(HashSet()) { timestamp ->
            journal.dataNoOf(timestamp)?.takeIf { it in fromDataNo..toDataNo }
        }
    }

    /** History [readings] without the records the user deleted. */
    fun <T> withoutDeleted(sensorId: String, journal: OttaiDatingJournal, readings: List<T>, dataNo: (T) -> Int): List<T> {
        if (readings.isEmpty()) return readings
        val deleted = deletedDataNos(sensorId, journal, readings.minOf(dataNo), readings.maxOf(dataNo))
        if (deleted.isEmpty()) return readings
        val kept = readings.filter { dataNo(it) !in deleted }
        if (kept.size < readings.size) Log.i(TAG, "skipped ${readings.size - kept.size} readings the user deleted")
        return kept
    }
}

/**
 * Which start dated which stored records. A reading is stored at start + dataNo minutes, its
 * arrival standing in when that came first, so sampleMs - dataNo minutes is the start it was
 * dated from, wherever the anchor went since. A stored row maps back to its record through that
 * start, to the second, or not at all. Starts within a second share an epoch for deletion
 * matching and eviction. Replay needs the exact start even when it differs by a millisecond.
 */
internal class OttaiDatingJournal private constructor(
    private val epochs: ArrayList<Epoch>,
    private var activationMs: Long,
) {
    // [sinceActivation]: first journaled while an activation waited for its first live record.
    private class Epoch(val startMs: Long, var fromDataNo: Int, var toDataNo: Int, var sinceActivation: Boolean = false) {
        // Each start applies until the next change or toDataNo. A null marks a gap so a
        // later record on this grid cannot claim an intervening record on another grid.
        val starts = java.util.TreeMap<Int, Long?>().apply { put(fromDataNo, startMs) }

        fun note(dataNo: Int, exactStartMs: Long): Boolean {
            if (dataNo <= toDataNo && starts.floorEntry(dataNo)?.value == exactStartMs) return false
            // Change only this record, preserving the run on either side of a backfill.
            if (dataNo > toDataNo + 1) starts[toDataNo + 1] = null
            if (dataNo < toDataNo) {
                val following = starts.floorEntry(dataNo + 1)?.value
                if (following == exactStartMs) starts.remove(dataNo + 1) else starts[dataNo + 1] = following
            }
            if (starts.lowerEntry(dataNo)?.value == exactStartMs) starts.remove(dataNo) else starts[dataNo] = exactStartMs
            fromDataNo = minOf(fromDataNo, dataNo)
            toDataNo = maxOf(toDataNo, dataNo)
            return true
        }
    }

    constructor() : this(ArrayList(), 0L)

    /**
     * An activation was written at [atMs]. Its counter may start over or go on; the first live record
     * stored after it tells ([settleActivation]), and until then every start stays. An earlier
     * activation not settled yet is kept: a counter restarted at either one dates its start after
     * it. True when that changed the journal.
     */
    @Synchronized
    fun noteActivation(atMs: Long): Boolean {
        if (atMs <= 0L || activationMs > 0L || epochs.isEmpty()) return false
        activationMs = atMs
        return true
    }

    /**
     * Record [liveDataNo], stored at [liveSampleMs], is the first live record stored since an
     * activation. Counted from that activation, the counter started over: the starts before it
     * dated the old activation's records, whose numbers the new ones reuse, so they go (history
     * of the new counter stored meanwhile keeps its own). Counted from an earlier start, it went
     * on: those stay, and the starts first journaled meanwhile go unless they are that record's
     * own, since only the provisional start (the activation time, or what cgm-info moved it to)
     * dated history then, and it dated none of this counter's records. True when that changed the
     * journal.
     */
    @Synchronized
    fun settleActivation(liveDataNo: Int, liveSampleMs: Long): Boolean {
        if (activationMs <= 0L) return false
        val sinceMs = activationMs - ACTIVATION_SLACK_MS
        val liveStartMs = liveSampleMs - liveDataNo * MINUTE_MS
        if (liveStartMs >= sinceMs) {
            epochs.removeAll { it.startMs < sinceMs }
        } else {
            epochs.removeAll { it.sinceActivation && abs(it.startMs - liveStartMs) > ACTIVATION_SLACK_MS }
        }
        epochs.forEach { it.sinceActivation = false }
        activationMs = 0L
        return true
    }

    /** An activation waits for its first live record: until then the starts may be another counter's. */
    @Synchronized
    fun activationPending(): Boolean = activationMs > 0L

    /** Note that record [dataNo] was stored at [sampleMs]; true when that changed the journal. */
    @Synchronized
    fun note(dataNo: Int, sampleMs: Long): Boolean {
        if (dataNo < 0 || sampleMs <= 0L) return false
        val startMs = sampleMs - dataNo * MINUTE_MS
        val index = epochs.indexOfFirst { it.startMs == startMs }
            .takeIf { it >= 0 } ?: epochs.indexOfFirst { abs(it.startMs - startMs) <= TOLERANCE_MS }
        val epoch = if (index >= 0) epochs.removeAt(index) else Epoch(startMs, dataNo, dataNo, activationMs > 0L)
        val changed = index < 0 || epoch.note(dataNo, startMs)
        // The start in use stays last, so eviction takes the one unused longest.
        epochs += epoch
        // shortcut: past MAX_EPOCHS the rows of the oldest start are no longer journaled, so their
        // deletions can come back (or, in phase with a start still journaled, map through it);
        // upgrade to a Room column only if that is seen to happen.
        while (epochs.size > MAX_EPOCHS) epochs.removeAt(0)
        return changed
    }

    // For a gap before an update, count back from the next saved record.
    // Only do this if it used the old start minute.
    @Synchronized
    fun sampleTimeMs(dataNo: Int, oldStartMs: Long = 0L): Long? {
        if (activationMs > 0L || dataNo < 0) return null
        val elapsedMs = dataNo * MINUTE_MS
        var next: Map.Entry<Int, Long?>? = null
        for (i in epochs.indices.reversed()) {
            val epoch = epochs[i]
            if (epoch.toDataNo < dataNo) continue
            epoch.starts.floorEntry(dataNo)?.value?.let { return it + elapsedMs }
            val following = epoch.starts.higherEntry(dataNo) ?: continue
            if (next == null || following.key < next.key) next = following
        }
        val startMs = next?.value ?: return null
        if (oldStartMs <= 0L || startMs / MINUTE_MS != oldStartMs / MINUTE_MS) return null
        return startMs + elapsedMs
    }

    /** The record a row stored at [timestampMs] held, or null when no start dated it or two could have. */
    @Synchronized
    fun dataNoOf(timestampMs: Long): Int? {
        var found = -1L
        for (epoch in epochs) {
            val dataNo = Math.floorDiv(timestampMs - epoch.startMs + MINUTE_MS / 2, MINUTE_MS)
            if (dataNo < epoch.fromDataNo || dataNo > epoch.toDataNo) continue
            if (abs(timestampMs - epoch.startMs - dataNo * MINUTE_MS) > TOLERANCE_MS) continue
            if (found >= 0L && found != dataNo) return null
            found = dataNo
        }
        return found.takeIf { it >= 0L }?.toInt()
    }

    /** Earliest to latest time a record in [fromDataNo]..[toDataNo] was stored at, or null when none was. */
    @Synchronized
    fun spanMs(fromDataNo: Int, toDataNo: Int): LongRange? {
        var first = Long.MAX_VALUE
        var last = Long.MIN_VALUE
        for (epoch in epochs) {
            val from = maxOf(fromDataNo, epoch.fromDataNo)
            val to = minOf(toDataNo, epoch.toDataNo)
            if (from > to) continue
            first = minOf(first, epoch.startMs + from * MINUTE_MS - TOLERANCE_MS)
            last = maxOf(last, epoch.startMs + to * MINUTE_MS + TOLERANCE_MS)
        }
        return if (first <= last) first..last else null
    }

    @Synchronized
    fun serialize(): String = buildString {
        if (activationMs > 0L) append("$ACTIVATION:$activationMs")
        for (epoch in epochs) {
            if (isNotEmpty()) append(';')
            append("${epoch.startMs}:${epoch.fromDataNo}:${epoch.toDataNo}")
            if (epoch.sinceActivation) append(":$ACTIVATION")
            // Separate entries let older builds keep reading the deletion journal.
            for ((no, start) in epoch.starts) {
                if (no == epoch.fromDataNo && start == epoch.startMs) continue
                append(";D:$no:").append(start?.minus(epoch.startMs) ?: "gap")
            }
        }
    }

    companion object {
        private const val MINUTE_MS = 60_000L
        // Rows keep their time to the millisecond; a second covers a store that keeps seconds.
        private const val TOLERANCE_MS = 1_000L
        internal const val MAX_EPOCHS = 256
        // An activation, written as "A:<ms>", and a start journaled since, as "<start>:<from>:<to>:A"
        // (two and four fields, so an older build drops both as malformed).
        private const val ACTIVATION = "A"
        // A restarted counter starts at its activation, give or take the lag of the record that
        // anchored it. One that went on had a record journaled, so it started at least warmup (ten
        // minutes) before. A start journaled since that is the live record's own is within it too.
        private const val ACTIVATION_SLACK_MS = 5 * MINUTE_MS

        /** The journal [serialize] wrote; malformed entries are dropped (the activation has two fields, a start journaled since it four). */
        fun parse(raw: String?): OttaiDatingJournal {
            val entries = raw.orEmpty().split(';')
            val activationMs = entries.firstOrNull { it.startsWith("$ACTIVATION:") }
                ?.substringAfter(':')?.toLongOrNull()?.takeIf { it > 0L } ?: 0L
            val epochs = ArrayList<Epoch>()
            var current: Epoch? = null
            for (entry in entries) {
                val parts = entry.split(':')
                if (parts[0] == "D") {
                    val epoch = current ?: continue
                    if (parts.size != 3) continue
                    val no = parts[1].toIntOrNull() ?: continue
                    if (no !in epoch.fromDataNo..epoch.toDataNo) continue
                    if (parts[2] == "gap" && no > epoch.fromDataNo && no < epoch.toDataNo) {
                        epoch.starts[no] = null
                    } else {
                        val delta = parts[2].toLongOrNull() ?: continue
                        if (delta in -TOLERANCE_MS..TOLERANCE_MS) epoch.starts[no] = epoch.startMs + delta
                    }
                    continue
                }
                current = null
                val startMs = parts[0].toLongOrNull() ?: continue
                val from = parts.getOrNull(1)?.toIntOrNull() ?: continue
                val to = parts.getOrNull(2)?.toIntOrNull() ?: continue
                val since = parts.size == 4 && parts[3] == ACTIVATION
                if ((parts.size != 3 && !since) || from < 0 || to < from) continue
                current = Epoch(startMs, from, to, since && activationMs > 0L)
                epochs += current
            }
            return OttaiDatingJournal(ArrayList(epochs.takeLast(MAX_EPOCHS)), activationMs)
        }
    }
}
