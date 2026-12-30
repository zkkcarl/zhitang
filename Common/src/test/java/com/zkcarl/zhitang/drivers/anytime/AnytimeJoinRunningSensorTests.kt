package com.zkcarl.zhitang.drivers.anytime

import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.os.HandlerThread
import android.os.SystemClock
import java.util.UUID
import java.util.concurrent.TimeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBluetoothDevice
import org.robolectric.shadows.ShadowBluetoothGatt
import com.zkcarl.zhitang.Applic
import com.zkcarl.zhitang.IntegratedStockBaseline
import com.zkcarl.zhitang.SensorBluetooth
import com.zkcarl.zhitang.SuperGattCallback

private const val ID = "AABBCCDDEE0A"
private const val ADDRESS = "AA:BB:CC:DD:EE:0A"
private const val NAME = "SN9900000001"
private const val CODE = "B120900000000128070X9"
private const val CT5_NAME = "Anytime5252037585"

/** What a running SN99 (V1300) answered to 11 55 AA 10. */
private val RUNNING_REPLY = intArrayOf(0x11, 0, 1, 0, 0, 0, 0, 0, 0, 0x04, 0x1A, 0, 0x22, 0x52)

/** The same with 0 for "not bound". No sensor has been seen sending it. */
private val NOT_RUNNING_REPLY = intArrayOf(0x11, 0, 0, 0, 0, 0, 0, 0, 0, 0x04, 0x1A, 0, 0x22, 0x51)

/** Init restarts a worn SN99 at record 0; a sensor the user says is running must not get it. */
@RunWith(RobolectricTestRunner::class)
@Config(
    sdk = [34],
    application = AnytimeMirrorTestApp::class,
    shadows = [AnytimeMirrorTestNatives::class, AnytimeMtuGattShadow::class],
)
class AnytimeJoinRunningSensorTests {
    private lateinit var manager: AnytimeBleManager
    private lateinit var gatt: BluetoothGatt
    private lateinit var radio: AnytimeMtuGattShadow
    private val tx = BluetoothGattCharacteristic(UUID.randomUUID(), BluetoothGattCharacteristic.PROPERTY_WRITE, 0)

    @Before
    fun setUp() {
        Applic.app = RuntimeEnvironment.getApplication() as Applic
        SystemClock.setCurrentTimeMillis(1_800_000_000_000L)
    }

    @After
    fun quit() {
        manager.setPause(true)
        (field("handlerThread").get(manager) as HandlerThread).quit()
        AnytimeRegistry.removeSensor(Applic.app, ID)
        Applic.app = null
    }

    private fun field(name: String) = AnytimeBleManager::class.java.getDeclaredField(name).apply { isAccessible = true }

    private fun settle() = shadowOf((field("handlerThread").get(manager) as HandlerThread).looper)
        .idleFor(1500, TimeUnit.MILLISECONDS)

    private fun handshake(joinRunning: Boolean) {
        AnytimeRegistry.addSensor(Applic.app, NAME, ADDRESS, NAME, connectNow = false, joinRunning = joinRunning)
        connect()
    }

    private fun connect() {
        manager = AnytimeBleManager(ID, 0L)
        manager.restoreFromPersistence(Applic.app)
        val device = ShadowBluetoothDevice.newInstance(ADDRESS)
        gatt = ShadowBluetoothGatt.newInstance(device)
        radio = Shadow.extract(gatt)
        radio.peer = device
        SuperGattCallback::class.java.getDeclaredField("mBluetoothGatt").apply { isAccessible = true }.set(manager, gatt)
        field("charWrite").set(manager, tx)
        field("charNotify").set(manager, tx)
        AnytimeBleManager::class.java.getDeclaredMethod("beginHandshake", BluetoothGatt::class.java, String::class.java)
            .apply { isAccessible = true }.invoke(manager, gatt, "test")
        settle()
    }

    private fun answer(vararg bytes: Int) {
        manager.onCharacteristicWrite(gatt, tx, BluetoothGatt.GATT_SUCCESS)
        manager.onCharacteristicChanged(gatt, tx, ByteArray(bytes.size) { bytes[it].toByte() })
        settle()
    }

    private fun opcodes() = radio.writes.map { it[0].toInt() and 0xFF }

    @Test
    fun aRunningSensorIsJoinedWithoutInitAndItsHistoryWaitsForALiveId() {
        handshake(joinRunning = true)
        assertEquals(listOf(0x11), opcodes())

        answer(*RUNNING_REPLY)

        assertEquals("query, then low power", listOf(0x11, 0x0F), opcodes())
        assertEquals("STREAMING", field("phase").get(manager).toString())
        assertFalse(field("historyBackfillActive").getBoolean(manager))
    }

    @Test
    fun theFirstLiveIdDatesTheJoinedSessionAndFetchesItsHistory() {
        handshake(joinRunning = true)
        answer(*RUNNING_REPLY)
        val receivedAt = System.currentTimeMillis()

        answer(0x07, 40, 0, 0x00, 0x08, 0x02, 0x63, 0x49, 0x0A, 0x04, 0x1B, 0x27)

        val start = field("glucoseTimelineStartAtMs").getLong(manager)
        assertEquals((receivedAt - 40 * 180_000L).toDouble(), start.toDouble(), 5_000.0)
        assertTrue("asks for the earlier records", 0x22 in opcodes())
        assertFalse("never sends init", 0x06 in opcodes())
    }

    @Test
    fun aSensorThatSaysItIsNotRunningIsStartedAsNew() {
        handshake(joinRunning = true)
        answer(*NOT_RUNNING_REPLY)
        assertEquals(listOf(0x11, 0x20), opcodes())
    }

    /** Starting a session restarts the sensor, so anything but a clear "not running" must not. */
    @Test
    fun anUnclearAnswerLeavesTheSensorAlone() {
        val unclear = listOf(
            intArrayOf(0x11, 0x00, 0x00),
            intArrayOf(0x11, 0x00, 0x00, 0x11),
            NOT_RUNNING_REPLY.copyOf(13),
            NOT_RUNNING_REPLY + 0,
            NOT_RUNNING_REPLY.copyOf().also { it[13] += 1 },
            intArrayOf(0x11),
        )
        for (reply in unclear) {
            handshake(joinRunning = true)
            answer(*reply)
            assertEquals(reply.joinToString(), listOf(0x11), opcodes())
            assertTrue("asked again next time", field("bound").getBoolean(manager) && AnytimeRegistry.loadBound(Applic.app, ID))
            assertFalse("STREAMING" == field("phase").get(manager).toString())
            (field("handlerThread").get(manager) as HandlerThread).quit()
        }
    }

    @Test
    fun anUnknownBindValueCountsAsRunning() {
        handshake(joinRunning = true)
        answer(*RUNNING_REPLY.copyOf().also { it[2] = 2; it[13] += 1 })
        assertEquals(listOf(0x11, 0x0F), opcodes())
    }

    @Test
    fun noAnswerLeavesTheSensorAlone() {
        handshake(joinRunning = true)
        manager.onCharacteristicWrite(gatt, tx, BluetoothGatt.GATT_SUCCESS)
        shadowOf((field("handlerThread").get(manager) as HandlerThread).looper).idleFor(60, TimeUnit.SECONDS)
        assertEquals(setOf(0x11), opcodes().toSet())
        assertTrue(field("bound").getBoolean(manager) && AnytimeRegistry.loadBound(Applic.app, ID))
    }

    @Test
    fun aNewSensorIsStartedAsBefore() {
        handshake(joinRunning = false)
        assertEquals(listOf(0x20), opcodes())
    }

    /** Disconnecting keeps all of this; only deleting the history clears it. */
    private fun leaveAnEarlierSessionBehind() {
        AnytimeRegistry.saveTimelineStartAt(Applic.app, ID, 1_000L)
        AnytimeRegistry.saveSensorStartAt(Applic.app, ID, 1_000L)
        AnytimeRegistry.saveLastGlucoseId(Applic.app, ID, 230)
        AnytimeRegistry.saveBound(Applic.app, ID, true)
        AnytimeRegistry.saveQrContent(Applic.app, ID, CODE)
    }

    @Test
    fun joiningDropsWhatAnEarlierSessionLeftButKeepsTheCode() {
        leaveAnEarlierSessionBehind()
        handshake(joinRunning = true)
        answer(*RUNNING_REPLY)

        assertEquals(listOf(0x11, 0x0F), opcodes())
        assertEquals(0L, field("glucoseTimelineStartAtMs").getLong(manager))
        assertEquals(-1, field("lastGlucoseId").getInt(manager))
        assertFalse("nothing is dated from the old start", field("historyBackfillActive").getBoolean(manager))
        assertEquals(CODE, AnytimeRegistry.loadQrContent(Applic.app, ID))
        assertTrue("stored readings are still known", AnytimeRegistry.hasStoredHistory(Applic.app, ID))
    }

    @Test
    fun aNewSensorOnATransmitterUsedBeforeIsStarted() {
        leaveAnEarlierSessionBehind()
        handshake(joinRunning = false)
        assertEquals(listOf(0x20), opcodes())
        assertEquals("the code was the previous sensor's", "", AnytimeRegistry.loadQrContent(Applic.app, ID))
    }

    @Test
    fun aFingerstickIsNotSentToTheSensorWhileItIsAtItsFloor() {
        handshake(joinRunning = true)
        answer(*RUNNING_REPLY)
        answer(0x0F, 0x00, 0x0F)
        field("lastGlucoseId").setInt(manager, 700)
        field("sensorStartAtMs").setLong(manager, System.currentTimeMillis() - 700 * 180_000L)
        val at = System.currentTimeMillis()
        IntegratedStockBaseline.recordFloor(ID, at)

        assertFalse(manager.calibrateSensor(120))
        settle()
        assertFalse("nothing sent", 0x09 in opcodes())
        assertEquals(-1, field("pendingFingerstickMgdl").getInt(manager))

        IntegratedStockBaseline.record(ID, at, 90f)
        assertTrue(manager.calibrateSensor(120))
        settle()
        assertTrue(0x09 in opcodes())
    }

    @Test
    fun aCodeScannedForABoundCt5IsSentUntilTheSensorAcceptsIt() {
        fun add(code: String?) =
            AnytimeRegistry.addSensor(Applic.app, CT5_NAME, ADDRESS, CT5_NAME, qrCodeContent = code, connectNow = false)
        add(null)
        AnytimeRegistry.saveBound(Applic.app, ID, true)
        AnytimeRegistry.saveCt5CipherKey(Applic.app, ID, 0x5A)
        add(CODE)

        connect()
        assertEquals("K and R", 1, opcodes().count { it == 0x38 })
        // Not answered: the next connection sends them again, also after a restart.
        (field("handlerThread").get(manager) as HandlerThread).quit()
        connect()
        assertEquals(1, opcodes().count { it == 0x38 })

        answer(0x38, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0x38)
        assertFalse(field("pendingKrPush").getBoolean(manager))
        (field("handlerThread").get(manager) as HandlerThread).quit()
        connect()
        assertEquals("accepted before", 0, opcodes().count { it == 0x38 })

        add(CODE)
        assertFalse("the same code again", AnytimeRegistry.loadPendingKrPush(Applic.app, ID))
    }

    @Test
    fun onlyASensorThisPhoneIsRunningCountsAsRunningHere() {
        handshake(joinRunning = true)
        assertFalse(AnytimeRegistry.isRunningHere(ID))
        SensorBluetooth.gattcallbacks.add(manager)
        try {
            assertTrue(AnytimeRegistry.isRunningHere(ID))
        } finally {
            SensorBluetooth.gattcallbacks.remove(manager)
        }
    }
}
