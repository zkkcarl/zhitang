package com.zkcarl.zhitang.ui

import com.zkcarl.zhitang.data.journal.JournalChartMarker
import com.zkcarl.zhitang.data.journal.JournalEntryType

/** Doses of different insulins must never share a pile, even when their amounts match. */
internal fun journalChipKind(marker: JournalChartMarker): Any =
    if (marker.type == JournalEntryType.INSULIN) marker.title to marker.accentColor else marker.type

/**
 * Folds additive labels whose preferred rectangles overlap.
 * No time-range cutoff: sparse days keep their chips, busy hours can share a pile.
 */
internal object JournalChipDensity {
    internal data class Entry(val timestamp: Long, val width: Float, val mergeKey: Any?, val top: Float = 0f)

    /**
     * Entries are in time order. Compare the measured labels where they would actually sit,
     * before the chip solver spreads them across the glucose curve. Empty chart space above
     * a busy insulin band cannot make that band less crowded. Different insulins and labels
     * at separate heights remain independent. Each group is bounded by its first label's
     * rectangle, so a continuous run of doses cannot chain into one huge total.
     *
     * Run over the whole journal at the settled zoom. Horizontal membership does not depend
     * on the viewport's pan position. Returns each entry's pile leader.
     */
    fun leaders(
        entries: List<Entry>,
        durationMillis: Long,
        chartWidth: Float,
        chipHeight: Float,
        gap: Float
    ): IntArray {
        val leaders = IntArray(entries.size) { it }
        if (entries.isEmpty() || durationMillis <= 0 || chartWidth <= 0f || chipHeight <= 0f) return leaders
        val openByKey = HashMap<Any, MutableList<Int>>()
        entries.forEachIndexed { index, entry ->
            val key = entry.mergeKey ?: return@forEachIndexed
            val open = openByKey.getOrPut(key) { ArrayList() }
            fun distanceX(first: Int) = (entry.timestamp - entries[first].timestamp).toDouble() * chartWidth / durationMillis
            open.removeAll { distanceX(it) >= entries[it].width + gap }
            val host = open.filter { kotlin.math.abs(entry.top - entries[it].top) < chipHeight + gap }
                .minByOrNull { kotlin.math.abs(entry.top - entries[it].top) }
            if (host == null) open += index else leaders[index] = host
        }
        return leaders
    }

    /**
     * Returns the `[start, endExclusive)` index range in time-sorted [timestamps] needed to
     * compute exact pile leaders for every entry in `[windowStart, windowEnd]`.
     *
     * Because [leaders] evicts any open host once its horizontal distance exceeds `width + gap`,
     * no entry before a time gap of at least [maxFoldMillis] can remain open when later entries
     * are processed. Walking backwards stops only at such a gap (or index `0`) so panning never
     * restarts [leaders] mid-group.
     */
    fun windowSliceRange(
        timestamps: LongArray,
        windowStart: Long,
        windowEnd: Long,
        maxFoldMillis: Long,
    ): IntRange {
        val size = timestamps.size
        if (size == 0 || windowEnd < windowStart) return IntRange.EMPTY
        var lo = 0
        var hi = size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (timestamps[mid] < windowStart) lo = mid + 1 else hi = mid
        }
        val firstInWindow = lo
        lo = firstInWindow
        hi = size
        while (lo < hi) {
            val mid = (lo + hi) ushr 1
            if (timestamps[mid] <= windowEnd) lo = mid + 1 else hi = mid
        }
        val endExclusive = lo
        if (firstInWindow >= endExclusive) return IntRange.EMPTY

        val foldGap = maxFoldMillis.coerceAtLeast(1L)
        var sliceStart = firstInWindow
        while (sliceStart > 0) {
            if (timestamps[sliceStart] - timestamps[sliceStart - 1] >= foldGap) break
            sliceStart--
        }
        return sliceStart until endExclusive
    }

    /**
     * Incrementally computes and caches full-history-equivalent pile leaders across pan positions
     * for a fixed zoom and layout.
     */
    internal class LeaderCache(
        private val durationMillis: Long,
        private val chartWidth: Float,
        private val chipHeight: Float,
        private val gap: Float,
    ) {
        private class OpenHost(
            val id: Long,
            val entry: Entry,
        )

        private var cachedStart = Int.MAX_VALUE
        private var cachedEndExclusive = 0
        private val openByKey = HashMap<Any, ArrayList<OpenHost>>()
        private val leaderOf = HashMap<Long, Long>()

        fun resolve(
            sliceRange: IntRange,
            idAt: (Int) -> Long,
            entryAt: (Int) -> Entry,
        ): Map<Long, Long> {
            if (sliceRange.isEmpty()) return emptyMap()
            val start = sliceRange.first
            val endExclusive = sliceRange.last + 1
            if (cachedStart == Int.MAX_VALUE || start < cachedStart || start > cachedEndExclusive) {
                cachedStart = start
                cachedEndExclusive = start
                openByKey.clear()
                leaderOf.clear()
            }
            if (endExclusive > cachedEndExclusive) {
                for (i in cachedEndExclusive until endExclusive) {
                    add(idAt(i), entryAt(i))
                }
                cachedEndExclusive = endExclusive
            }
            return leaderOf
        }

        private fun add(id: Long, entry: Entry) {
            val key = entry.mergeKey
            if (key == null || durationMillis <= 0 || chartWidth <= 0f || chipHeight <= 0f) {
                leaderOf[id] = id
                return
            }
            val open = openByKey.getOrPut(key) { ArrayList() }
            open.removeAll { candidate ->
                val first = candidate.entry
                val distanceX = (entry.timestamp - first.timestamp).toDouble() * chartWidth / durationMillis
                distanceX >= first.width + gap
            }
            var bestHost: OpenHost? = null
            var bestDist = Float.POSITIVE_INFINITY
            for (i in open.indices) {
                val candidate = open[i]
                val first = candidate.entry
                if (kotlin.math.abs(entry.top - first.top) < chipHeight + gap) {
                    val dist = kotlin.math.abs(entry.top - first.top)
                    if (bestHost == null || dist < bestDist) {
                        bestHost = candidate
                        bestDist = dist
                    }
                }
            }
            if (bestHost == null) {
                open.add(OpenHost(id, entry))
                leaderOf[id] = id
            } else {
                leaderOf[id] = bestHost.id
            }
        }
    }

    /** Keep the first visible member independent when the original leader has scrolled away. */
    fun foldInViewport(pileKeys: List<Long>, anchorXs: List<Float>, foldInto: Array<Int?>) {
        pileKeys.indices.groupBy { pileKeys[it] }.values.forEach { group ->
            if (group.size < 2) return@forEach
            val front = group.firstOrNull { anchorXs[it] >= 0f } ?: group.first()
            foldInto[front] = null
            // Folded entries must follow their host in JournalChipLayout's request order.
            group.forEach { index -> if (index > front) foldInto[index] = front }
        }
    }
}

/** How far a carb entry may be from a reading and still be pinned to the curve there. */
internal const val JOURNAL_TRACE_MAX_GAP_MILLIS = 15L * 60_000L
