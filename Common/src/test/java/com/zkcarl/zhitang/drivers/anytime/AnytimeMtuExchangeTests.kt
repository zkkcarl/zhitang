package com.zkcarl.zhitang.drivers.anytime

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothProfile
import android.os.HandlerThread
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowBluetoothDevice
import org.robolectric.shadows.ShadowBluetoothGatt
import com.zkcarl.zhitang.Applic
import com.zkcarl.zhitang.SuperGattCallback

/** Android 12 trace: 247 from the sensor 5 ms after connecting, our own 211 about 0.8 s later. */
@RunWith(RobolectricTestRunner::class)
@Config(
    application = AnytimeMirrorTestApp::class,
    shadows = [AnytimeMirrorTestNatives::class, AnytimeMtuGattShadow::class],
)
class AnytimeMtuExchangeTests {
    private lateinit var manager: AnytimeBleManager
    private lateinit var gatt: BluetoothGatt
    private lateinit var radio: AnytimeMtuGattShadow

    @Before
    fun connect() {
        Applic.app = RuntimeEnvironment.getApplication() as Applic
        manager = AnytimeBleManager("AABBCCDDEE09", 0L)
        val device = ShadowBluetoothDevice.newInstance("AA:BB:CC:DD:EE:09")
        gatt = ShadowBluetoothGatt.newInstance(device)
        radio = Shadow.extract(gatt)
        radio.peer = device
        SuperGattCallback::class.java.getDeclaredField("mBluetoothGatt").apply { isAccessible = true }.set(manager, gatt)
        manager.onConnectionStateChange(gatt, 0, BluetoothProfile.STATE_CONNECTED)
    }

    @After
    fun quit() {
        manager.setPause(true)
        (AnytimeBleManager::class.java.getDeclaredField("handlerThread").apply { isAccessible = true }
            .get(manager) as HandlerThread).quit()
        Applic.app = null
    }

    @Test
    @Config(sdk = [33])
    fun theSensorsOwnExchangeDoesNotStartDiscovery() {
        manager.onMtuChanged(gatt, 247, 0)
        assertEquals(0, radio.discoveries.get())

        manager.onMtuChanged(gatt, AnytimeConstants.DEFAULT_MTU, 0)
        assertEquals(1, radio.discoveries.get())
    }

    @Test
    @Config(sdk = [33])
    fun aSmallerGrantIsOurOwnReply() {
        manager.onMtuChanged(gatt, 185, 0)
        assertEquals(1, radio.discoveries.get())
    }

    @Test
    @Config(sdk = [34])
    fun android14ReportsOneLargerValueAndDiscoversOnIt() {
        manager.onMtuChanged(gatt, 247, 0)
        assertEquals(1, radio.discoveries.get())
    }
}

@Implements(value = BluetoothGatt::class, callThroughByDefault = false)
class AnytimeMtuGattShadow {
    lateinit var peer: BluetoothDevice
    val discoveries = AtomicInteger()
    val writes = CopyOnWriteArrayList<ByteArray>()

    @Implementation fun getDevice(): BluetoothDevice = peer
    @Implementation fun requestMtu(mtu: Int): Boolean = true
    @Implementation fun discoverServices(): Boolean = discoveries.incrementAndGet() > 0
    @Implementation fun writeCharacteristic(ch: BluetoothGattCharacteristic): Boolean = writes.add(ch.value.copyOf())
    @Implementation fun disconnect() = Unit
    @Implementation fun close() = Unit
}
