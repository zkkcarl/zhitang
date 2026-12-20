package com.zkcarl.zhitang.hyperos

import com.zkcarl.zhitang.ExchangeTrend
import com.zkcarl.zhitang.data.GlucoseUiSnapshot
import com.zkcarl.zhitang.logic.TrendEngine
import com.zkcarl.zhitang.ui.util.GlucoseFormatter
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Formats [GlucoseUiSnapshot] for HyperOS Island.
 *
 * Collapsed island stays narrow: glucose digits on the left, trend arrow on the
 * right, no app logo. Expand card shows the value, unit, and trend line.
 */
object HyperOsIslandPayload {
    /**
     * Fresh channel so installs coming from later Focus experiments drop a
     * sticky HIGH / silent channel. Importance stays DEFAULT, same as 1.2.110.
     */
    const val CHANNEL_ID = "hyperos_island_v15"
    const val EXTRA_MARKER = "com.zkcarl.zhitang.island"
    const val EXTRA_VALUE = "com.zkcarl.zhitang.island.value"
    const val EXTRA_ARROW = "com.zkcarl.zhitang.island.arrow"
    const val EXTRA_UNIT = "com.zkcarl.zhitang.island.unit"
    const val FOCUS_PARAM = "miui.focus.param"
    const val FOCUS_PICS = "miui.focus.pics"
    /** Icon key kept for the foreground-service hide path. */
    const val PIC_GLUCOSE = "miui.focus.pic_glucose"
    /** Digit picture for the small island and the big-island left reading. */
    const val PIC_VALUE = "miui.focus.pic_value"
    /** Rotated trend arrow for the big island, matching the home-page angle. */
    const val PIC_ARROW = "miui.focus.pic_arrow"
    const val GROUP_KEY = "com.zkcarl.zhitang.hyperos_island"
    const val EXTRA_SHORT_CRITICAL_TEXT = "android.shortCriticalText"

    data class Frame(
        val valueText: String,
        val arrow: String,
        /** Snapshot rate in mg/dL per minute, the same input the home arrow uses. */
        val rate: Float,
        /** [TrendArrowAngle] rotation: negative rises, positive falls, 0 is flat. */
        val arrowRotation: Float,
        val unitLabel: String,
        /** Compact pill line: `6.0 →`. */
        val title: String,
        val text: String,
        val expandTitle: String,
        val expandContent: String,
        val expandSub: String,
        val focusParamJson: String,
        val contentKey: String,
        val displayValue: Float,
        val targetLow: Float,
        val targetHigh: Float,
        val veryLow: Float,
        val veryHigh: Float,
        val isMmol: Boolean,
    )

    fun fromSnapshot(
        snapshot: GlucoseUiSnapshot,
        showInShade: Boolean = false,
        locale: Locale = Locale.getDefault(),
        nowMillis: Long = System.currentTimeMillis(),
    ): Frame? {
        val current = snapshot.current ?: return null
        if (current.sharedMgdl <= 0) return null
        val valueText = islandNumber(
            current.primaryStr.ifBlank {
                GlucoseFormatter.format(current.primaryValue, snapshot.isMmol)
            },
        )
        if (valueText.isBlank() || valueText == "---") return null
        // Home hero classifies the snapshot rate with TrendEngine, including the
        // ±0.5 mg/dL/min flat band. Island used ExchangeTrend, whose flat band is
        // ±1.0 and whose native trend byte can flatten a slow rise or fall.
        val trendState = if (current.rate.isFinite()) {
            TrendEngine.stateFor(current.rate)
        } else {
            TrendEngine.TrendState.Unknown
        }
        val arrow = arrowFor(trendState)
        val rate = if (current.rate.isFinite()) current.rate else 0f
        val arrowRotation = com.zkcarl.zhitang.TrendArrowAngle.rotationDegrees(rate)
        val unit = snapshot.unitLabel.ifBlank {
            if (snapshot.isMmol) "mmol/L" else "mg/dL"
        }
        val title = "$valueText $arrow"
        val expandSub = expandSubtitle(
            arrow = arrow,
            trendIndex = trendIndex(trendState),
            value = current.primaryValue,
            snapshot = snapshot,
            readingMillis = current.timeMillis,
            locale = locale,
            nowMillis = nowMillis,
        )
        return Frame(
            valueText = valueText,
            arrow = arrow,
            rate = rate,
            arrowRotation = arrowRotation,
            unitLabel = unit,
            title = title,
            text = unit,
            expandTitle = valueText,
            expandContent = unit,
            expandSub = expandSub,
            focusParamJson = buildFocusParam(
                valueText = valueText,
                arrow = arrow,
                unitLabel = unit,
                expandSub = expandSub,
                showInShade = showInShade,
            ),
            contentKey = listOf(
                valueText,
                arrow,
                arrowRotation,
                unit,
                current.timeMillis,
                snapshot.isMmol,
                showInShade,
                snapshot.targetLow,
                snapshot.targetHigh,
                snapshot.veryLow,
                snapshot.veryHigh,
            ).joinToString("|"),
            displayValue = current.primaryValue,
            targetLow = snapshot.targetLow,
            targetHigh = snapshot.targetHigh,
            veryLow = snapshot.veryLow,
            veryHigh = snapshot.veryHigh,
            isMmol = snapshot.isMmol,
        )
    }

    /**
     * Official `param_v2` from the 1.2.110 Focus island, with the logo removed.
     * Left area is the glucose number picture, right area is the rotated arrow picture.
     * [showInShade]=false → `isShowNotification:false`.
     */
    fun buildFocusParam(
        valueText: String,
        arrow: String,
        unitLabel: String,
        expandSub: String = "",
        showInShade: Boolean = false,
    ): String {
        val pill = "$valueText $arrow"
        val valuePic = JSONObject()
            .put("type", 1)
            .put("pic", PIC_VALUE)
        val island = JSONObject()
            .put("islandProperty", 1)
            .put("islandTimeout", 12 * 60 * 60)
            .put("dismissIsland", false)
            .put("smallIslandArea", JSONObject().put("picInfo", valuePic))
            .put(
                "bigIslandArea",
                JSONObject()
                    .put(
                        "imageTextInfoLeft",
                        JSONObject()
                            .put("type", 1)
                            .put("picInfo", valuePic),
                    )
                    .put(
                        "picInfo",
                        JSONObject()
                            .put("type", 1)
                            .put("pic", PIC_ARROW),
                    ),
            )
        val iconText = JSONObject()
            .put("title", valueText)
            .put("content", unitLabel)
            .put(
                "animIconInfo",
                JSONObject()
                    .put("type", 0)
                    .put("src", PIC_VALUE),
            )
        if (expandSub.isNotBlank()) {
            iconText.put("subContent", expandSub)
        }
        val param = JSONObject()
            .put("protocol", 1)
            .put("business", "zhitang_glucose")
            .put("enableFloat", false)
            .put("islandFirstFloat", false)
            .put("updatable", true)
            .put("reopen", "reopen")
            .put("isShowNotification", showInShade)
            .put("timeout", 720)
            .put("filterWhenNoPermission", false)
            .put("ticker", pill)
            .put("tickerPic", PIC_VALUE)
            .put("aodTitle", pill)
            .put("aodPic", PIC_VALUE)
            .put("param_island", island)
            .put("iconTextInfo", iconText)
        return JSONObject().put("param_v2", param).toString()
    }

    fun expandSubtitle(
        arrow: String,
        trendIndex: Int,
        value: Float,
        snapshot: GlucoseUiSnapshot,
        readingMillis: Long,
        locale: Locale = Locale.getDefault(),
        nowMillis: Long = System.currentTimeMillis(),
    ): String {
        val parts = mutableListOf<String>()
        val trend = trendLabel(trendIndex, locale)
        parts += if (trend.isBlank()) arrow else "$arrow $trend"
        rangeLabel(value, snapshot, locale)?.let { parts += it }
        readingAge(readingMillis, locale, nowMillis)?.let { parts += it }
        return parts.joinToString(" · ")
    }

    /** Same seven arrows the home hero uses for each [TrendEngine.TrendState]. */
    fun arrowFor(state: TrendEngine.TrendState): String = when (state) {
        TrendEngine.TrendState.DoubleUp -> "↑↑"
        TrendEngine.TrendState.SingleUp -> "↑"
        TrendEngine.TrendState.FortyFiveUp -> "↗"
        TrendEngine.TrendState.Flat -> "→"
        TrendEngine.TrendState.FortyFiveDown -> "↘"
        TrendEngine.TrendState.SingleDown -> "↓"
        TrendEngine.TrendState.DoubleDown -> "↓↓"
        TrendEngine.TrendState.Unknown -> "→"
    }

    fun trendIndex(state: TrendEngine.TrendState): Int = when (state) {
        TrendEngine.TrendState.DoubleUp -> ExchangeTrend.DOUBLE_UP
        TrendEngine.TrendState.SingleUp -> ExchangeTrend.SINGLE_UP
        TrendEngine.TrendState.FortyFiveUp -> ExchangeTrend.FORTY_FIVE_UP
        TrendEngine.TrendState.Flat -> ExchangeTrend.FLAT
        TrendEngine.TrendState.FortyFiveDown -> ExchangeTrend.FORTY_FIVE_DOWN
        TrendEngine.TrendState.SingleDown -> ExchangeTrend.SINGLE_DOWN
        TrendEngine.TrendState.DoubleDown -> ExchangeTrend.DOUBLE_DOWN
        TrendEngine.TrendState.Unknown -> ExchangeTrend.UNKNOWN
    }

    fun trendLabel(trendIndex: Int, locale: Locale = Locale.getDefault()): String {
        val zh = locale.language.startsWith("zh")
        return when (trendIndex) {
            ExchangeTrend.DOUBLE_UP -> if (zh) "快速上升" else "Rising fast"
            ExchangeTrend.SINGLE_UP -> if (zh) "上升" else "Rising"
            ExchangeTrend.FORTY_FIVE_UP -> if (zh) "缓慢上升" else "Rising slowly"
            ExchangeTrend.FLAT -> if (zh) "平稳" else "Steady"
            ExchangeTrend.FORTY_FIVE_DOWN -> if (zh) "缓慢下降" else "Falling slowly"
            ExchangeTrend.SINGLE_DOWN -> if (zh) "下降" else "Falling"
            ExchangeTrend.DOUBLE_DOWN -> if (zh) "快速下降" else "Falling fast"
            else -> ""
        }
    }

    fun rangeLabel(
        value: Float,
        snapshot: GlucoseUiSnapshot,
        locale: Locale = Locale.getDefault(),
    ): String? {
        if (!value.isFinite() || value <= 0f) return null
        val zh = locale.language.startsWith("zh")
        val low = snapshot.targetLow
        val high = snapshot.targetHigh
        val veryLow = snapshot.veryLow
        val veryHigh = snapshot.veryHigh
        return when {
            veryLow.isFinite() && veryLow > 0f && value < veryLow ->
                if (zh) "很低" else "Very low"
            low.isFinite() && low > 0f && value < low ->
                if (zh) "偏低" else "Low"
            veryHigh.isFinite() && veryHigh > 0f && value > veryHigh ->
                if (zh) "很高" else "Very high"
            high.isFinite() && high > 0f && value > high ->
                if (zh) "偏高" else "High"
            else -> if (zh) "范围内" else "In range"
        }
    }

    /** Island text must keep an ASCII decimal point. Narrow island fonts draw '.' as ':'. */
    fun islandNumber(raw: String): String =
        raw.trim()
            .replace(',', '.')
            .replace('，', '.')
            .replace('．', '.')
            .replace(':', '.')
            .replace('：', '.')

    private fun readingAge(readingMillis: Long, locale: Locale, nowMillis: Long): String? {
        if (readingMillis <= 0L) return null
        val zh = locale.language.startsWith("zh")
        val age = nowMillis - readingMillis
        if (age in 0 until 60_000L) return if (zh) "刚刚" else "Just now"
        return DateFormat.getTimeInstance(DateFormat.SHORT, locale).format(Date(readingMillis))
    }
}
