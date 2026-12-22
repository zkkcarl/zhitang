package com.zkcarl.zhitang.xiaomi

import com.zkcarl.zhitang.CurrentDisplaySource
import com.zkcarl.zhitang.data.GlucoseUiSnapshot
import com.zkcarl.zhitang.ui.DisplayValues
import com.zkcarl.zhitang.ui.GlucosePoint
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class XiaomiBandProtocolTests {
    @Test
    fun clearJson_hasType() {
        val o = JSONObject(XiaomiBandProtocol.clearJson())
        assertEquals("clear", o.getString("type"))
        assertEquals(1, o.getInt("v"))
    }

    @Test
    fun glucoseJson_fromSnapshot() {
        val snap = GlucoseUiSnapshot(
            current = sampleCurrent(mgdl = 108, rate = 0.2f, time = 1_700_000_000_000L),
            isMmol = true,
            unitLabel = "mmol/L",
            sensorName = "Ottai X1",
            targetLow = 3.9f,
            targetHigh = 10f,
        )
        val json = XiaomiBandProtocol.glucoseJsonFromSnapshot(
            snap,
            recentMgdl = listOf(100, 104, 108),
        )!!
        val o = JSONObject(json)
        assertEquals("glucose", o.getString("type"))
        assertEquals(108, o.getInt("mgdl"))
        assertEquals("mmol", o.getString("unit"))
        assertEquals("Flat", o.getString("trend"))
        assertTrue(o.getString("arrow").isNotEmpty())
        assertEquals(1_700_000_000_000L, o.getLong("ts"))
        assertEquals("Ottai", o.getString("sensor"))
        assertEquals(3, o.getJSONArray("pts").length())
        assertEquals(108, o.getJSONArray("pts").getInt(2))
        assertEquals(3, o.getJSONArray("ptimes").length())
        assertEquals(70, o.getInt("lo"))
        assertEquals(180, o.getInt("hi"))
    }

    @Test
    fun glucoseJson_nullWithoutReading() {
        assertNull(XiaomiBandProtocol.glucoseJsonFromSnapshot(GlucoseUiSnapshot.EMPTY))
        assertTrue(XiaomiBandProtocol.framesFromSnapshot(GlucoseUiSnapshot.EMPTY).isEmpty())
    }

    @Test
    fun recentMgdlFromPoints_downsamplesAndKeepsNewest() {
        val points = (1..100).map { i ->
            GlucosePoint(
                value = i.toFloat(),
                time = "",
                timestamp = 1_700_000_000_000L + i * 60_000L,
            )
        }
        val pts = XiaomiBandProtocol.recentMgdlFromPoints(points)
        assertEquals(XiaomiBandProtocol.MAX_RECENT_POINTS, pts.size)
        assertEquals(100, pts.last())
        val timed = XiaomiBandProtocol.recentTimedFromPoints(points)
        assertEquals(XiaomiBandProtocol.MAX_RECENT_POINTS, timed.size)
        assertEquals(100, timed.last().mgdl)
        assertTrue(timed.last().timeSec > timed.first().timeSec)
    }

    @Test
    fun mergeTimed_keepsNewestOnSameSecond() {
        val a = listOf(
            XiaomiBandProtocol.TimedMgdl(100, 10),
            XiaomiBandProtocol.TimedMgdl(110, 20),
        )
        val b = listOf(
            XiaomiBandProtocol.TimedMgdl(105, 20),
            XiaomiBandProtocol.TimedMgdl(120, 30),
        )
        val m = XiaomiBandProtocol.mergeTimed(a, b)
        assertEquals(listOf(100, 105, 120), m.map { it.mgdl })
        assertEquals(listOf(10L, 20L, 30L), m.map { it.timeSec })
    }

    @Test
    fun framesFromSnapshot_singleWhenSmall() {
        val snap = GlucoseUiSnapshot(
            current = sampleCurrent(mgdl = 120, rate = 0f, time = 1_700_000_000_000L),
            isMmol = true,
            unitLabel = "mmol/L",
            sensorName = "Ottai",
            targetLow = 3.9f,
            targetHigh = 10f,
        )
        val recent = (0 until 20).map { i ->
            XiaomiBandProtocol.TimedMgdl(100 + i, 1_700_000_000L + i * 60L)
        }
        val frames = XiaomiBandProtocol.framesFromSnapshot(snap, recent)
        assertEquals(1, frames.size)
        val o = JSONObject(frames[0])
        assertEquals("glucose", o.getString("type"))
        assertEquals(20, o.getJSONArray("pts").length())
        assertEquals(20, o.getJSONArray("ptimes").length())
        assertFalse(o.has("ephemeral"))

        val launched = XiaomiBandProtocol.framesFromSnapshot(snap, recent, ephemeral = true)
        assertTrue(JSONObject(launched[0]).optBoolean("ephemeral", false))
    }

    @Test
    fun histJson_type() {
        val o = JSONObject(
            XiaomiBandProtocol.histJson(
                listOf(XiaomiBandProtocol.TimedMgdl(99, 50)),
            ),
        )
        assertEquals("glucose_hist", o.getString("type"))
        assertEquals(1, o.getJSONArray("pts").length())
        assertEquals(50L, o.getJSONArray("ptimes").getLong(0))
    }

    @Test
    fun readingNotify_usesDisplayValueAndSkipsBlank() {
        val snap = GlucoseUiSnapshot(
            current = sampleCurrent(mgdl = 108, rate = 0f, time = 1_700_000_000_000L),
            isMmol = true,
            unitLabel = "mmol/L",
        )
        val note = XiaomiBandProtocol.readingNotify(snap)!!
        val current = snap.current!!
        val arrow = com.zkcarl.zhitang.ExchangeTrend
            .resolve(current.sensorId, current.timeMillis, current.rate)
            .arrow
            .trim()
            .takeUnless { it.isEmpty() || it == "·" }
            .orEmpty()
        assertEquals("6.0 mmol/L", note.title)
        assertTrue(note.message.isNotBlank())
        if (arrow.isNotEmpty()) assertTrue(note.message.startsWith(arrow))
        assertEquals("${note.title}|$arrow", note.key)
        assertNull(XiaomiBandProtocol.readingNotify(GlucoseUiSnapshot.EMPTY))
    }

    @Test
    fun shortSensorLabel_trims() {
        assertEquals("Ottai", XiaomiBandProtocol.shortSensorLabel("Ottai X1 ABC"))
        assertEquals("", XiaomiBandProtocol.shortSensorLabel("  "))
        assertFalse(XiaomiBandProtocol.shortSensorLabel("A".repeat(40)).length > 16)
    }

    private fun sampleCurrent(mgdl: Int, rate: Float, time: Long): CurrentDisplaySource.Snapshot {
        val display = DisplayValues(
            primaryValue = mgdl / 18f,
            primaryStr = String.format("%.1f", mgdl / 18f),
            secondaryStr = null,
            tertiaryStr = null,
            fullFormatted = String.format("%.1f", mgdl / 18f),
        )
        return CurrentDisplaySource.Snapshot(
            timeMillis = time,
            rate = rate,
            sensorId = "SENSOR1",
            sensorGen = 0,
            index = 0,
            viewMode = 0,
            source = "test",
            autoValue = mgdl.toFloat(),
            rawValue = mgdl.toFloat(),
            sharedDisplayValue = mgdl / 18f,
            sharedMgdl = mgdl,
            isMmol = true,
            displayValues = display,
        )
    }
}
