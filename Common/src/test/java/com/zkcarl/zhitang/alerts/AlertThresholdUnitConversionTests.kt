package com.zkcarl.zhitang.alerts

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import com.zkcarl.zhitang.Applic

class AlertThresholdUnitConversionTests {

    @Test
    fun persistentHighAndFastDeltaKeepTheirClinicalMeaning() {
        assertEquals(180f, AlertThresholdUnits.convertDisplayValue(10.0f, fromMmol = true, toMmol = false))
        assertEquals(10.0f, AlertThresholdUnits.convertDisplayValue(180f, fromMmol = false, toMmol = true))
        assertEquals(11f, AlertThresholdUnits.convertDisplayValue(0.6f, fromMmol = true, toMmol = false))
        assertEquals(0.6f, AlertThresholdUnits.convertDisplayValue(10f, fromMmol = false, toMmol = true))
    }

    @Test
    fun zeroAndUnchangedUnitStayPut() {
        assertEquals(0f, AlertThresholdUnits.convertDisplayValue(0f, fromMmol = true, toMmol = false))
        assertEquals(10.0f, AlertThresholdUnits.convertDisplayValue(10.0f, fromMmol = true, toMmol = true))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = AlertVolumeTestApplication::class)
class AlertThresholdUnitPersistenceTests {
    @Before
    fun prepare() {
        Applic.app = RuntimeEnvironment.getApplication() as AlertVolumeTestApplication
        Applic.app.getSharedPreferences("com.zkcarl.zhitang.alerts", Context.MODE_PRIVATE)
            .edit().clear().commit()
        Applic.app.getSharedPreferences("com.zkcarl.zhitang.custom_alerts", Context.MODE_PRIVATE)
            .edit().clear().commit()
    }

    @Test
    fun switchingToMgdlRewritesComposeAndCustomThresholds() {
        val alerts = Applic.app.getSharedPreferences("com.zkcarl.zhitang.alerts", Context.MODE_PRIVATE)
        alerts.edit()
            .putFloat("alert_${AlertType.PERSISTENT_HIGH.id}_threshold", 10.0f)
            .putFloat("alert_${AlertType.FALLING_FAST.id}_deltaThreshold", 0.6f)
            .putFloat("alert_${AlertType.FALLING_FAST.id}_deltaBorder", 6.7f)
            .putFloat("alert_${AlertType.PERSISTENT_HIGH.id}_rearmMargin", 0.3f)
            .putFloat("alert_${AlertType.PERSISTENT_HIGH.id}_fallRateSuppress", 1.0f)
            .putFloat("alert_${AlertType.LOW.id}_rearmMargin", 0f)
            .commit()
        CustomAlertRepository.saveAll(
            listOf(CustomAlertConfig(id = "c1", name = "night", threshold = 10.0f)),
        )

        AlertRepository.convertDisplayUnit(fromMmol = true, toMmol = false)
        CustomAlertRepository.convertDisplayUnit(fromMmol = true, toMmol = false)

        assertEquals(180f, alerts.getFloat("alert_${AlertType.PERSISTENT_HIGH.id}_threshold", 0f))
        assertEquals(11f, alerts.getFloat("alert_${AlertType.FALLING_FAST.id}_deltaThreshold", 0f))
        assertEquals(121f, alerts.getFloat("alert_${AlertType.FALLING_FAST.id}_deltaBorder", 0f))
        assertEquals(5f, alerts.getFloat("alert_${AlertType.PERSISTENT_HIGH.id}_rearmMargin", -1f))
        assertEquals(1.0f, alerts.getFloat("alert_${AlertType.PERSISTENT_HIGH.id}_fallRateSuppress", 0f))
        assertEquals(0f, alerts.getFloat("alert_${AlertType.LOW.id}_rearmMargin", -1f))
        assertEquals(180f, CustomAlertRepository.getAll().single().threshold)
    }
}
