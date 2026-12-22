package com.zkcarl.zhitang.glucosemeter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MeterScanMatchTests {
    @Test
    fun advertisementNameFallsBackToTheScanRecord() {
        assertEquals("Contour7802H", MeterScanMatch.advertisedName(null, "Contour7802H"))
        assertEquals("Contour7802H", MeterScanMatch.advertisedName("  ", "Contour7802H"))
        assertEquals("Contour7802H", MeterScanMatch.advertisedName("Contour7802H", "other"))
        assertNull(MeterScanMatch.advertisedName(null, null))
        assertNull(MeterScanMatch.advertisedName("", " "))
    }

    @Test
    fun savedAddressMatchesEvenWhenTheNameIsMissing() {
        assertTrue(
            MeterScanMatch.matches(
                savedAddress = "AA:BB:CC:DD:EE:FF",
                savedName = "Contour7802H",
                scanAddress = "aa:bb:cc:dd:ee:ff",
                scanName = null,
            )
        )
    }

    @Test
    fun savedNameMatchesWhenTheAddressIsNotStoredYet() {
        assertTrue(
            MeterScanMatch.matches(
                savedAddress = null,
                savedName = "Contour7802H",
                scanAddress = "AA:BB:CC:DD:EE:FF",
                scanName = "Contour7802H",
            )
        )
        assertFalse(
            MeterScanMatch.matches(
                savedAddress = null,
                savedName = "Contour7802H",
                scanAddress = "AA:BB:CC:DD:EE:FF",
                scanName = "meter+08003459",
            )
        )
    }
}
