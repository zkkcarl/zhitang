package com.zkcarl.zhitang.drivers.icanhealth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ICanHealthNearbyScanTests {

    @Test
    fun familyNamesAreNearbyCandidates() {
        assertTrue(ICanHealthConstants.looksLikeNearbyICanAdvertisement("Sinocare CGM", false))
        assertTrue(ICanHealthConstants.looksLikeNearbyICanAdvertisement("iCGM-t3", false))
        assertTrue(ICanHealthConstants.looksLikeNearbyICanAdvertisement("Sinocare i6", true))
        assertTrue(ICanHealthConstants.looksLikeNearbyICanAdvertisement("CGM", false))
    }

    @Test
    fun unnamedCgmAdvertisementIsANearbyCandidate() {
        assertTrue(ICanHealthConstants.looksLikeNearbyICanAdvertisement(null, true))
        assertTrue(ICanHealthConstants.looksLikeNearbyICanAdvertisement("  ", true))
    }

    @Test
    fun opaqueAdvertisedSerialNamesAreNearbyCandidates() {
        assertTrue(ICanHealthConstants.looksLikeNearbyICanAdvertisement("NZ8MMHGwfA6m1eanhnf7jQzyM", false))
        assertTrue(ICanHealthConstants.looksLikeNearbyICanAdvertisement("NGNOBc52Xks3Umxzezt0wJOU0", false))
        assertTrue(ICanHealthConstants.isICanHealthDevice("NZ8MMHGwfA6m1eanhnf7jQzyM"))
    }

    @Test
    fun unrelatedAdvertisementsStayOffTheDefaultList() {
        assertFalse(ICanHealthConstants.looksLikeNearbyICanAdvertisement("Pixel Buds", false))
        assertFalse(ICanHealthConstants.looksLikeNearbyICanAdvertisement("Ottai CGM", true))
        assertFalse(ICanHealthConstants.looksLikeNearbyICanAdvertisement(null, false))
    }
}
