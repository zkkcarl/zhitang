package com.zkcarl.zhitang.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import com.zkcarl.zhitang.CurrentDisplaySource
import com.zkcarl.zhitang.DisplayDataState

/** The dashboard header's split between the reading card and the sensor panel (#918). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33], application = Application::class, qualifiers = "en-w360dp-h800dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DashboardHeaderLayoutTests {
    @get:Rule val compose = createComposeRule()

    @Test fun baseSplitIsEvenAndUsesEveryPixel() {
        assertEquals(326 to 326, heroSensorBaseSplit(652))
        for (available in 0..1200) {
            val (hero, sensor) = heroSensorBaseSplit(available)
            assertEquals(available, hero + sensor)
            assertTrue("hero $hero of $available", kotlin.math.abs(hero - available * 0.5f) <= 1f)
        }
    }

    @Test fun panelKeepsItsShareWhileItsLinesFit() {
        assertEquals(326, sensorPanelWidth(availablePx = 652, preferredPx = 150, heroNeedPx = 300, stepPx = 16))
        assertEquals(326, sensorPanelWidth(availablePx = 652, preferredPx = 326, heroNeedPx = 300, stepPx = 16))
    }

    @Test fun panelDoesNotGrowPastHalfTheRow() {
        assertEquals(326, sensorPanelWidth(availablePx = 652, preferredPx = 400, heroNeedPx = 100, stepPx = 16))
    }

    @Test fun panelNeverTakesWidthTheReadingNeeds() {
        // The reading needs 440 of 652, so 212 is all there is, however much the panel asks for.
        assertEquals(212, sensorPanelWidth(availablePx = 652, preferredPx = 400, heroNeedPx = 440, stepPx = 16))
        // A reading with nothing to spare, or one that cannot say, keeps the split where it was.
        assertEquals(326, sensorPanelWidth(availablePx = 652, preferredPx = 400, heroNeedPx = 460, stepPx = 16))
        assertEquals(326, sensorPanelWidth(availablePx = 652, preferredPx = 400, heroNeedPx = null, stepPx = 16))
    }

    @Test fun panelNeverBecomesTheLargerCard() {
        assertEquals(326, sensorPanelWidth(availablePx = 652, preferredPx = 600, heroNeedPx = 100, stepPx = 16))
    }

    @Test fun crowdedOnlyWhenTheRoomyReadingLeavesTooLittle() {
        assertFalse(isSensorPanelCrowded(availablePx = 652, preferredPx = 326, heroRoomyNeedPx = 440))
        assertTrue(isSensorPanelCrowded(availablePx = 652, preferredPx = 327, heroRoomyNeedPx = 440))
        // No tighter arrangement to fall back on: nothing to ask of the reading card.
        assertFalse(isSensorPanelCrowded(availablePx = 652, preferredPx = 400, heroRoomyNeedPx = null))
    }

    @Test fun splitLaysOutBothCardsAtOneHeightAndFollowsThePanel() {
        var panelWidth by mutableStateOf(40)
        var crowded: Boolean? = null
        compose.setContent {
            CompositionLocalProvider(LocalDensity provides Density(1f)) {
                HeroSensorSplit(
                    heroNeedPx = 100,
                    heroRoomyNeedPx = 150,
                    onPanelCrowded = { crowded = it },
                    modifier = Modifier.width(304.dp)
                ) {
                    Box(Modifier.height(80.dp).testTag("hero"))
                    Box(Modifier.width(panelWidth.dp).height(50.dp).testTag("panel"))
                }
            }
        }
        // 296 after the 8dp gap: 148 / 148.
        fun bounds(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
        assertEquals(148f, bounds("hero").width, 0f)
        assertEquals(156f, bounds("panel").left, 0f)
        assertEquals(148f, bounds("panel").width, 0f)
        assertEquals(80f, bounds("panel").height, 0f)
        assertEquals(false, crowded)

        compose.runOnIdle { panelWidth = 170 }
        compose.waitForIdle()
        assertEquals(148f, bounds("panel").width, 0f)
        assertEquals(true, crowded)
    }

    private fun header(showReadingAge: Boolean) {
        val now = System.currentTimeMillis()
        val at = now - 20_000L
        val history = (0 until 16).map { i ->
            GlucosePoint(
                value = 8.2f - i * 0.03f + (if (i % 2 == 0) 0.35f else -0.3f) + (i % 5) * 0.07f,
                time = "",
                timestamp = at - (15 - i) * 60_000L,
                rawValue = 8f,
                sensorSerial = SENSOR
            )
        }.let { it.dropLast(1) + it.last().copy(value = 7.8f) }
        val snapshot = CurrentDisplaySource.Snapshot(
            timeMillis = at, rate = -0.4f, sensorId = SENSOR, sensorGen = 0, index = 0, viewMode = 0,
            source = "test", autoValue = 7.8f, rawValue = 7.8f, sharedDisplayValue = 7.8f, sharedMgdl = 140,
            isMmol = true,
            displayValues = DisplayValues(primaryValue = 7.8f, primaryStr = "7,8", fullFormatted = "7,8")
        )
        compose.setContent {
            ZhitangTheme(ThemeMode.LIGHT) {
                CompositionLocalProvider(LocalDensity provides Density(2f)) {
                    Box(Modifier.width(HEADER_WIDTH_DP.dp)) {
                        DashboardCombinedHeader(
                            currentGlucose = "7,8",
                            currentRate = -0.4f,
                            viewMode = 0,
                            latestPoint = history.last(),
                            sensorName = SENSOR,
                            daysRemaining = "5 / 15",
                            sensorStatus = "",
                            sensorProgress = 0.33f,
                            currentDay = 5,
                            history = history,
                            currentSnapshot = snapshot,
                            dataState = DisplayDataState.Status(DisplayDataState.Kind.FRESH, true, at, now - at),
                            isMmol = true,
                            showDelta = true,
                            showReadingAge = showReadingAge
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun left(text: String) =
        compose.onNodeWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left

    private fun right(text: String) =
        compose.onNodeWithText(text, substring = true, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.right

    /** Where the sensor panel's text starts at the default 50 / 50: after the reading card, the gap and its padding. */
    private val defaultPanelTextLeft: Float
        get() = heroSensorBaseSplit(HEADER_WIDTH_DP * 2 - 8 * 2).first + (8 + 16) * 2f

    @Test fun headerKeepsItsSplitWhenThePanelFits() {
        header(showReadingAge = false)
        assertEquals(defaultPanelTextLeft, left("3MH01"), 0f)
    }

    @Test fun headerKeepsEqualSplitWithReadingAge() {
        header(showReadingAge = true)
        val panelTextLeft = left("3MH01")
        assertEquals(defaultPanelTextLeft, panelTextLeft, 0f)
        assertTrue("reading stays whole", right("7,8") < panelTextLeft - (8 + 16) * 2f)
    }

    @Test fun lifetimeIconComesBeforeTheLifetime() {
        header(showReadingAge = false)
        // The name starts at the panel's padding; the lifetime starts an icon and a gap further in.
        assertEquals(left("3MH01") + (14 + 8) * 2f, left("5 / 15"), 0f)
    }

    @Test fun spotlightPairWrapsTheReadingAndLeavesTheHomeBodyItsHeight() {
        val now = System.currentTimeMillis()
        val at = now - 20_000L
        val history = listOf(
            GlucosePoint(
                value = 4.9f,
                time = "",
                timestamp = at,
                rawValue = 4.9f,
                sensorSerial = SENSOR
            )
        )
        val snapshot = CurrentDisplaySource.Snapshot(
            timeMillis = at, rate = 0.4f, sensorId = SENSOR, sensorGen = 0, index = 0, viewMode = 0,
            source = "test", autoValue = 4.9f, rawValue = 4.9f, sharedDisplayValue = 4.9f, sharedMgdl = 88,
            isMmol = true,
            displayValues = DisplayValues(primaryValue = 4.9f, primaryStr = "4.9", fullFormatted = "4.9", secondaryStr = "3.6")
        )
        compose.setContent {
            ZhitangTheme(ThemeMode.LIGHT) {
                CompositionLocalProvider(LocalDensity provides Density(2f)) {
                    Box(Modifier.fillMaxSize().testTag("viewport")) {
                        Box(Modifier.width(HEADER_WIDTH_DP.dp).testTag("header")) {
                            DashboardCombinedHeader(
                                currentGlucose = "4.9",
                                currentRate = 0.4f,
                                viewMode = 0,
                                latestPoint = history.last(),
                                sensorName = SENSOR,
                                daysRemaining = "5 / 15",
                                sensorStatus = "",
                                activeSensors = listOf(SENSOR, PEER),
                                sensorProgress = 0.33f,
                                currentDay = 5,
                                history = history,
                                currentSnapshot = snapshot,
                                dataState = DisplayDataState.Status(DisplayDataState.Kind.FRESH, true, at, now - at),
                                isMmol = true,
                                peerReadings = listOf(
                                    PeerCurrentReading(PEER, "4.6", "5.4", 0.3f, at)
                                ),
                                showSensorPanel = false,
                                spotlight = true,
                            )
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("4.9").assertExists()
        compose.onNodeWithText("4.6").assertExists()
        val headerHeight = compose.onNodeWithTag("header").fetchSemanticsNode().boundsInRoot.height
        val viewportHeight = compose.onNodeWithTag("viewport").fetchSemanticsNode().boundsInRoot.height
        val readingTop = compose.onNodeWithText("4.9").fetchSemanticsNode().boundsInRoot.top
        assertTrue("paired spotlight stays a short header, height=$headerHeight viewport=$viewportHeight", headerHeight < viewportHeight / 3f)
        assertTrue("paired reading stays at the top of the header, top=$readingTop", readingTop < 80f * 2f)
    }

    private companion object {
        const val SENSOR = "3MH01MABCDE"
        const val PEER = "OTTAIPEER01"
        const val HEADER_WIDTH_DP = 328
    }
}
