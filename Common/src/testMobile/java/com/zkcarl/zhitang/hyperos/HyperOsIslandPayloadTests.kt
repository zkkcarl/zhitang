package com.zkcarl.zhitang.hyperos

import com.zkcarl.zhitang.CurrentDisplaySource
import com.zkcarl.zhitang.ExchangeTrend
import com.zkcarl.zhitang.data.GlucoseUiSnapshot
import com.zkcarl.zhitang.ui.DisplayValues
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class HyperOsIslandPayloadTests {
    @Test
    fun fromSnapshot_mmolOneDecimalAndArrow() {
        val frame = HyperOsIslandPayload.fromSnapshot(
            mmolSnapshot(rate = 0.2f),
            locale = Locale.SIMPLIFIED_CHINESE,
            nowMillis = 1_700_000_000_000L,
        )
        assertNotNull(frame)
        assertEquals("6.0", frame!!.valueText)
        assertTrue(frame.arrow.isNotBlank())
        assertEquals("mmol/L", frame.unitLabel)
        assertTrue(frame.title.startsWith("6.0 "))
        assertTrue(frame.title.contains(frame.arrow))
        assertEquals("→", frame.arrow)
        assertEquals("mmol/L", frame.text)
        assertEquals("6.0", frame.expandTitle)
        assertEquals("mmol/L", frame.expandContent)
        assertTrue(frame.expandSub.contains("平稳"))
        assertTrue(frame.expandSub.contains("范围内"))
    }

    @Test
    fun fromSnapshot_usesHomeMagnitudeArrows() {
        assertEquals("→", arrowForRate(0.4f))
        assertEquals("↗", arrowForRate(0.6f))
        assertEquals("↑", arrowForRate(1.1f))
        assertEquals("↑↑", arrowForRate(2.1f))
        assertEquals("↘", arrowForRate(-0.6f))
        assertEquals("↓", arrowForRate(-1.1f))
        assertEquals("↓↓", arrowForRate(-2.1f))
        val slowFall = HyperOsIslandPayload.fromSnapshot(
            mmolSnapshot(rate = -0.6f),
            locale = Locale.SIMPLIFIED_CHINESE,
            nowMillis = 1_700_000_000_000L,
        )
        assertEquals("↘", slowFall!!.arrow)
        assertEquals(9f, slowFall.arrowRotation, 0.001f)
        assertTrue(slowFall.expandSub.contains("缓慢下降"))
        assertTrue(slowFall.focusParamJson.contains(HyperOsIslandPayload.PIC_ARROW))
    }

    @Test
    fun fromSnapshot_usesHomeArrowAngles() {
        assertEquals(0f, rotationForRate(0.4f), 0.001f)
        assertEquals(-9f, rotationForRate(0.6f), 0.001f)
        assertEquals(9f, rotationForRate(-0.6f), 0.001f)
        assertEquals(-27f, rotationForRate(0.8f), 0.001f)
        assertEquals(27f, rotationForRate(-0.8f), 0.001f)
        assertEquals(-45f, rotationForRate(1.0f), 0.001f)
        assertEquals(-67.5f, rotationForRate(1.5f), 0.001f)
        assertEquals(-90f, rotationForRate(2.0f), 0.001f)
    }

    @Test
    fun fromSnapshot_mgdlInteger() {
        val frame = HyperOsIslandPayload.fromSnapshot(
            GlucoseUiSnapshot(
                current = sampleCurrent(mgdl = 108, rate = 0f, time = 1_700_000_000_000L, isMmol = false),
                isMmol = false,
                unitLabel = "mg/dL",
                targetLow = 70f,
                targetHigh = 180f,
            ),
        )
        assertNotNull(frame)
        assertEquals("108", frame!!.valueText)
        assertEquals("mg/dL", frame.unitLabel)
    }

    @Test
    fun fromSnapshot_nullWithoutReading() {
        assertNull(HyperOsIslandPayload.fromSnapshot(GlucoseUiSnapshot.EMPTY))
    }

    @Test
    fun rangeLabel_marksLowAndHigh() {
        val snapshot = mmolSnapshot(rate = 0f)
        assertEquals("偏低", HyperOsIslandPayload.rangeLabel(3.5f, snapshot, Locale.SIMPLIFIED_CHINESE))
        assertEquals("范围内", HyperOsIslandPayload.rangeLabel(6.0f, snapshot, Locale.SIMPLIFIED_CHINESE))
        assertEquals("偏高", HyperOsIslandPayload.rangeLabel(11.2f, snapshot, Locale.SIMPLIFIED_CHINESE))
        assertEquals("很低", HyperOsIslandPayload.rangeLabel(2.6f, snapshot, Locale.SIMPLIFIED_CHINESE))
        assertEquals("很高", HyperOsIslandPayload.rangeLabel(15.0f, snapshot, Locale.SIMPLIFIED_CHINESE))
    }

    @Test
    fun trendLabel_matchesMagnitude() {
        assertEquals("快速上升", HyperOsIslandPayload.trendLabel(ExchangeTrend.DOUBLE_UP, Locale.SIMPLIFIED_CHINESE))
        assertEquals("Steady", HyperOsIslandPayload.trendLabel(ExchangeTrend.FLAT, Locale.US))
    }

    @Test
    fun contentKey_staysPutWhenReadingUnchangedAndMovesWhenValueOrTimeChanges() {
        val first = HyperOsIslandPayload.fromSnapshot(
            mmolSnapshot(rate = 0.2f),
            locale = Locale.SIMPLIFIED_CHINESE,
            nowMillis = 1_700_000_000_000L,
        )!!
        val same = HyperOsIslandPayload.fromSnapshot(
            mmolSnapshot(rate = 0.2f),
            locale = Locale.SIMPLIFIED_CHINESE,
            nowMillis = 1_700_000_000_000L,
        )!!
        val later = HyperOsIslandPayload.fromSnapshot(
            mmolSnapshot(rate = 0.2f, time = 1_700_000_300_000L),
            locale = Locale.SIMPLIFIED_CHINESE,
            nowMillis = 1_700_000_300_000L,
        )!!
        val higher = HyperOsIslandPayload.fromSnapshot(
            GlucoseUiSnapshot(
                current = sampleCurrent(mgdl = 126, rate = 0.2f, time = 1_700_000_000_000L, isMmol = true),
                isMmol = true,
                unitLabel = "mmol/L",
                targetLow = 3.9f,
                targetHigh = 10f,
                veryLow = 3.0f,
                veryHigh = 13.9f,
            ),
            locale = Locale.SIMPLIFIED_CHINESE,
            nowMillis = 1_700_000_000_000L,
        )!!
        val aged = HyperOsIslandPayload.fromSnapshot(
            mmolSnapshot(rate = 0.2f),
            locale = Locale.SIMPLIFIED_CHINESE,
            nowMillis = 1_700_000_000_000L + 3 * 60_000L,
        )!!
        assertEquals(first.contentKey, same.contentKey)
        assertEquals(first.contentKey, aged.contentKey)
        assertTrue(first.expandSub != aged.expandSub)
        assertTrue(first.contentKey != later.contentKey)
        assertTrue(first.contentKey != higher.contentKey)
        assertEquals("6.0", first.valueText)
        assertEquals(first.valueText, later.valueText)
        assertEquals("7.0", higher.valueText)
    }

    @Test
    fun islandJson_putsValueLeftAndArrowRightWithoutLogo() {
        val frame = HyperOsIslandPayload.fromSnapshot(
            mmolSnapshot(rate = 0.2f),
            locale = Locale.SIMPLIFIED_CHINESE,
            nowMillis = 1_700_000_000_000L,
        )
        assertEquals("6.0 →", frame!!.title)
        assertEquals("hyperos_island_v15", HyperOsIslandPayload.CHANNEL_ID)
        val json = frame.focusParamJson
        assertTrue(json.contains("\"title\":\"6.0\""))
        assertTrue(json.contains("\"pic\":\"${HyperOsIslandPayload.PIC_VALUE}\""))
        assertTrue(json.contains(HyperOsIslandPayload.PIC_ARROW))
        assertTrue(json.contains("\"pic\":\"${HyperOsIslandPayload.PIC_ARROW}\""))
        assertTrue(!json.contains("\"imageTextInfoLeft\":{\"type\":1,\"textInfo\""))
        assertTrue(!json.contains("narrowFont"))
        assertEquals("6.3", HyperOsIslandPayload.islandNumber("6,3"))
        assertEquals("6.3", HyperOsIslandPayload.islandNumber("6:3"))
        assertTrue(json.contains(HyperOsIslandPayload.PIC_VALUE))
        assertTrue(!json.contains("pic_glucose"))
        assertTrue(!json.contains("picInfo\",\"type\":3") && !json.contains("\"type\":3"))
        assertTrue(json.contains("iconTextInfo"))
        assertTrue(json.contains("平稳"))
    }

    private fun arrowForRate(rate: Float): String {
        val frame = HyperOsIslandPayload.fromSnapshot(mmolSnapshot(rate = rate))
        return frame!!.arrow
    }

    private fun rotationForRate(rate: Float): Float {
        val frame = HyperOsIslandPayload.fromSnapshot(mmolSnapshot(rate = rate))
        return frame!!.arrowRotation
    }

    private fun mmolSnapshot(
        rate: Float,
        time: Long = 1_700_000_000_000L,
    ): GlucoseUiSnapshot =
        GlucoseUiSnapshot(
            current = sampleCurrent(mgdl = 108, rate = rate, time = time, isMmol = true),
            isMmol = true,
            unitLabel = "mmol/L",
            targetLow = 3.9f,
            targetHigh = 10f,
            veryLow = 3.0f,
            veryHigh = 13.9f,
        )

    private fun sampleCurrent(
        mgdl: Int,
        rate: Float,
        time: Long,
        isMmol: Boolean,
    ): CurrentDisplaySource.Snapshot {
        val primary = if (isMmol) mgdl / 18f else mgdl.toFloat()
        val primaryStr = if (isMmol) {
            String.format("%.1f", primary)
        } else {
            mgdl.toString()
        }
        val display = DisplayValues(
            primaryValue = primary,
            primaryStr = primaryStr,
            secondaryStr = null,
            tertiaryStr = null,
            fullFormatted = primaryStr,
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
            sharedDisplayValue = primary,
            sharedMgdl = mgdl,
            isMmol = isMmol,
            displayValues = display,
        )
    }
}
