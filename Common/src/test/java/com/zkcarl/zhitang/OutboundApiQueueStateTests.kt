package com.zkcarl.zhitang

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.concurrent.thread

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = OutboundApiQueueTestApplication::class)
class OutboundApiQueueStateTests {
    private lateinit var context: Context
    private lateinit var destination: OutboundApiSettings.Destination

    @Before
    fun prepare() {
        val app = RuntimeEnvironment.getApplication() as OutboundApiQueueTestApplication
        Applic.app = app
        context = app
        app.getSharedPreferences("outbound_api", Context.MODE_PRIVATE).edit().clear().commit()
        clearCache()
        destination = OutboundApiSettings.createDestination(OutboundApiSettings.PRESET_CUSTOM_JSON)
            .copy(url = "https://example.invalid/hook", minIntervalMinutes = 5)
        OutboundApiSettings.save(
            context,
            OutboundApiSettings.Config(enabled = true, destinations = listOf(destination)),
        )
    }

    @Test
    fun releasingAReservationLeavesTheNextReadingEligible() {
        val first = OutboundApiSettings.reserveQueue(context, destination.id, "event-1", 1_000L)
        assertNotNull(first)
        assertEquals("event-1", loaded().lastQueuedEventId)

        OutboundApiSettings.releaseQueueReservation(context, first!!)

        assertEquals("", loaded().lastQueuedEventId)
        assertEquals(0L, loaded().lastQueuedAtMs)
        assertNotNull(OutboundApiSettings.reserveQueue(context, destination.id, "event-2", 2_000L))
    }

    @Test
    fun aSecondReservationIsRejectedUntilTheIntervalPasses() {
        assertNotNull(OutboundApiSettings.reserveQueue(context, destination.id, "event-1", 1_000L))
        assertNull(OutboundApiSettings.reserveQueue(context, destination.id, "event-2", 2_000L))
        assertEquals("event-1", loaded().lastQueuedEventId)
    }

    @Test
    fun aStaleSettingsSaveKeepsTheLatestMessageId() {
        OutboundApiSettings.recordBubbleSent(
            context = context,
            destinationId = destination.id,
            recipient = "",
            messageId = 42L,
            sentAtMs = 5_000L,
            mgdl = 120,
        )
        val stale = OutboundApiSettings.Config(
            enabled = true,
            destinations = listOf(destination.copy(name = "renamed")),
        )
        OutboundApiSettings.save(context, stale)

        val saved = loaded()
        assertEquals("renamed", saved.name)
        assertEquals(42L, saved.lastMessageIdByRecipient[""])
        assertEquals(120, saved.lastSentMgdlByRecipient[""])
    }

    @Test
    fun concurrentQueueAndBubbleUpdatesBothSurvive() {
        val queue = thread {
            repeat(40) { index ->
                OutboundApiSettings.recordQueued(context, destination.id, "event-$index", 10_000L + index)
            }
        }
        val bubble = thread {
            repeat(40) { index ->
                OutboundApiSettings.recordBubbleSent(
                    context = context,
                    destinationId = destination.id,
                    recipient = "chat",
                    messageId = 100L + index,
                    sentAtMs = 20_000L + index,
                    mgdl = 110 + index,
                )
            }
        }
        queue.join()
        bubble.join()

        val saved = loaded()
        assertEquals("event-39", saved.lastQueuedEventId)
        assertEquals(139L, saved.lastMessageIdByRecipient["chat"])
        assertEquals(149, saved.lastSentMgdlByRecipient["chat"])
    }

    private fun loaded(): OutboundApiSettings.Destination =
        OutboundApiSettings.load(context).findDestination(destination.id)!!

    private fun clearCache() {
        val field = OutboundApiSettings::class.java.getDeclaredField("cachedConfig")
        field.isAccessible = true
        field.set(OutboundApiSettings, null)
    }
}

class OutboundApiQueueTestApplication : Applic() {
    override fun onCreate() {}
}
