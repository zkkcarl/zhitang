package com.zkcarl.zhitang.xiaomi

import com.zkcarl.zhitang.ExchangeTrend
import com.zkcarl.zhitang.data.GlucoseUiSnapshot
import com.zkcarl.zhitang.ui.GlucosePoint
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * Phone → band JSON frames matching `vela-band9pro/src/common/protocol.js`.
 *
 * v1 stays the wire version. Optional fields (`ptimes`, `type=glucose_hist`) are
 * ignored by older RPKs; newer RPKs merge history shards into `cgm.txt`.
 */
object XiaomiBandProtocol {
    const val PROTOCOL_VERSION = 1
    const val WEAR_ENTRY_ROUTE = "/pages/index"
    /** Cap recent sparkline / face points so interconnect payloads stay small. */
    const val MAX_RECENT_POINTS = 72
    /** Soft UTF-8 char budget per MessageApi frame (shards if exceeded). */
    const val MAX_FRAME_CHARS = 2800
    /** Points per glucose_hist shard after the primary glucose frame. */
    const val HIST_CHUNK = 36

    data class TimedMgdl(val mgdl: Int, val timeSec: Long)

    /** Band notification text for a reading that must arrive without opening 知糖. */
    data class BandReadingNotify(
        val title: String,
        val message: String,
        /** Value and trend only. A newer timestamp of the same display does not re-alert. */
        val key: String,
    )

    fun clearJson(): String =
        JSONObject()
            .put("type", "clear")
            .put("v", PROTOCOL_VERSION)
            .toString()

    /**
     * Build one or more frames: a primary `glucose` plus optional `glucose_hist`
     * shards when the timed history would blow [MAX_FRAME_CHARS].
     *
     * @param ephemeral when true, mark the primary frame so the RPK can
     *   `terminate` after writing `cgm.txt` (phone-launched face refresh).
     *
     * Returns empty when there is no usable reading.
     */
    fun framesFromSnapshot(
        snapshot: GlucoseUiSnapshot,
        recent: List<TimedMgdl> = emptyList(),
        ephemeral: Boolean = false,
    ): List<String> {
        val current = snapshot.current ?: return emptyList()
        val mgdl = current.sharedMgdl
        if (mgdl <= 0) return emptyList()
        val trend = ExchangeTrend.resolve(current.sensorId, current.timeMillis, current.rate)
        val unit = if (snapshot.isMmol) "mmol" else "mgdl"
        val sensor = shortSensorLabel(snapshot.sensorName.ifBlank { current.sensorId.orEmpty() })
        val (loMgdl, hiMgdl) = targetsAsMgdl(snapshot)
        val pts = downsampleTimed(recent, MAX_RECENT_POINTS)

        val primary = JSONObject()
            .put("type", "glucose")
            .put("v", PROTOCOL_VERSION)
            .put("mgdl", mgdl)
            .put("unit", unit)
            .put("trend", trend.name.ifBlank { "None" })
            .put("arrow", trend.arrow.ifBlank { "·" })
            .put("ts", current.timeMillis)
            .put("sensor", sensor)
            .put("lo", loMgdl)
            .put("hi", hiMgdl)
        if (ephemeral) {
            primary.put("ephemeral", true)
        }

        if (pts.isEmpty()) {
            return listOf(primary.toString())
        }

        val full = primary
            .put("pts", JSONArray(pts.map { it.mgdl }))
            .put("ptimes", JSONArray(pts.map { it.timeSec }))
            .toString()
        if (full.length <= MAX_FRAME_CHARS) {
            return listOf(full)
        }

        // Shard: glucose carries the newest chunk; older points follow as hist merges.
        val head = pts.takeLast(HIST_CHUNK.coerceAtMost(pts.size))
        val older = pts.dropLast(head.size)
        val first = primary
            .put("pts", JSONArray(head.map { it.mgdl }))
            .put("ptimes", JSONArray(head.map { it.timeSec }))
            .toString()
        val frames = ArrayList<String>(1 + (older.size + HIST_CHUNK - 1) / HIST_CHUNK)
        frames.add(first)
        var i = 0
        while (i < older.size) {
            val chunk = older.subList(i, minOf(i + HIST_CHUNK, older.size))
            frames.add(histJson(chunk))
            i += HIST_CHUNK
        }
        return frames
    }

    /**
     * Build a glucose frame from the coherent UI snapshot. Returns null when there
     * is no usable reading (band should keep showing「等待手机」).
     *
     * @param recentMgdl optional recent history in mg/dL (oldest → newest). When
     *   empty, the band still shows the latest reading without a sparkline.
     */
    fun glucoseJsonFromSnapshot(
        snapshot: GlucoseUiSnapshot,
        recentMgdl: List<Int> = emptyList(),
    ): String? {
        val endSec = (snapshot.current?.timeMillis ?: System.currentTimeMillis()) / 1000L
        val timed = recentMgdl.mapIndexed { idx, v ->
            val t = if (recentMgdl.size == 1) {
                endSec
            } else {
                endSec - (4L * 60 * 60) + (4L * 60 * 60) * idx / (recentMgdl.size - 1)
            }
            TimedMgdl(v, t)
        }
        return framesFromSnapshot(snapshot, timed).firstOrNull()
    }

    fun histJson(points: List<TimedMgdl>): String {
        val o = JSONObject()
            .put("type", "glucose_hist")
            .put("v", PROTOCOL_VERSION)
            .put("pts", JSONArray(points.map { it.mgdl }))
            .put("ptimes", JSONArray(points.map { it.timeSec }))
        return o.toString()
    }

    /**
     * Notification shown on the band when 知糖 is not launched.
     * Title carries the reading; message carries the arrow and reading time.
     */
    fun readingNotify(snapshot: GlucoseUiSnapshot): BandReadingNotify? {
        val current = snapshot.current ?: return null
        if (current.sharedMgdl <= 0) return null
        val value = snapshot.primaryText.trim()
        if (value.isEmpty() || value == "---") return null
        val unit = snapshot.unitLabel.ifBlank { if (snapshot.isMmol) "mmol/L" else "mg/dL" }
        val trend = ExchangeTrend.resolve(current.sensorId, current.timeMillis, current.rate)
        val arrow = trend.arrow.trim().takeUnless { it.isEmpty() || it == "·" }.orEmpty()
        val time = if (current.timeMillis > 0L) {
            java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(current.timeMillis))
        } else {
            ""
        }
        val title = "$value $unit"
        val message = listOf(arrow, time).filter { it.isNotEmpty() }.joinToString("  ")
            .ifBlank { "血糖" }
        return BandReadingNotify(
            title = title,
            message = message,
            key = "$title|$arrow",
        )
    }

    /** Convert display-unit thresholds on the snapshot to integer mg/dL. */
    fun targetsAsMgdl(snapshot: GlucoseUiSnapshot): Pair<Int, Int> {
        val lo = snapshot.targetLow
        val hi = snapshot.targetHigh
        return if (snapshot.isMmol) {
            (lo * 18f).roundToInt().coerceAtLeast(1) to
                (hi * 18f).roundToInt().coerceAtLeast(2)
        } else {
            lo.roundToInt().coerceAtLeast(1) to hi.roundToInt().coerceAtLeast(2)
        }
    }

    /**
     * Map history points (values already in mg/dL) to capped timed mg/dL list.
     * Ensures the newest reading is retained when downsampling.
     */
    fun recentTimedFromPoints(points: List<GlucosePoint>): List<TimedMgdl> {
        if (points.isEmpty()) return emptyList()
        val timed = points.mapNotNull { p ->
            val v = p.value
            if (!v.isFinite() || v <= 0f) return@mapNotNull null
            val sec = when {
                p.timestamp > 1_000_000_000_000L -> p.timestamp / 1000L
                p.timestamp > 1_000_000_000L -> p.timestamp
                else -> 0L
            }
            TimedMgdl(v.roundToInt(), sec)
        }
        if (timed.isEmpty()) return emptyList()
        // Fill missing timestamps by spreading across the known end.
        val end = timed.last().timeSec.takeIf { it > 0 }
            ?: (System.currentTimeMillis() / 1000L)
        val start = timed.first().timeSec.takeIf { it > 0 }
            ?: (end - 4L * 60 * 60)
        val filled = timed.mapIndexed { idx, t ->
            if (t.timeSec > 0) t
            else {
                val sec = if (timed.size == 1) end
                else start + (end - start) * idx / (timed.size - 1)
                TimedMgdl(t.mgdl, sec)
            }
        }
        return downsampleTimed(filled, MAX_RECENT_POINTS)
    }

    /** Legacy helper: mg/dL only (oldest → newest). */
    fun recentMgdlFromPoints(points: List<GlucosePoint>): List<Int> =
        recentTimedFromPoints(points).map { it.mgdl }

    /**
     * Merge two timed series by second; later values win on the same second.
     * Used by tests and mirrors band-side merge.
     */
    fun mergeTimed(base: List<TimedMgdl>, add: List<TimedMgdl>): List<TimedMgdl> {
        if (base.isEmpty()) return add
        if (add.isEmpty()) return base
        val map = LinkedHashMap<Long, Int>()
        for (p in base) map[p.timeSec] = p.mgdl
        for (p in add) map[p.timeSec] = p.mgdl
        return map.entries
            .sortedBy { it.key }
            .map { TimedMgdl(it.value, it.key) }
    }

    internal fun downsampleTimed(values: List<TimedMgdl>, max: Int): List<TimedMgdl> {
        if (values.isEmpty() || values.size <= max) return values
        if (max <= 1) return listOf(values.last())
        val step = values.size.toDouble() / max
        val out = ArrayList<TimedMgdl>(max)
        for (i in 0 until max - 1) {
            out.add(values[kotlin.math.floor(i * step).toInt()])
        }
        out.add(values.last())
        return out
    }

    internal fun downsampleMgdl(values: List<Int>, max: Int): List<Int> {
        if (values.isEmpty() || values.size <= max) return values
        if (max <= 1) return listOf(values.last())
        val step = values.size.toDouble() / max
        val out = ArrayList<Int>(max)
        for (i in 0 until max - 1) {
            out.add(values[kotlin.math.floor(i * step).toInt()])
        }
        out.add(values.last())
        return out
    }

    /** Keep the band meta line short (≈ one short name). */
    internal fun shortSensorLabel(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        // Prefer a human brand-ish token before a long serial.
        val space = trimmed.indexOf(' ')
        if (space in 1..12) return trimmed.substring(0, space)
        return if (trimmed.length <= 16) trimmed else trimmed.take(14) + "…"
    }
}
