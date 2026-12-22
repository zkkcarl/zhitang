package com.zkcarl.zhitang.xiaomi

import org.junit.Assert.assertEquals
import org.junit.Test

class XiaomiBandGadgetbridgeTests {
    @Test
    fun normalizeMac_acceptsColonAndDash() {
        assertEquals("AA:BB:CC:DD:EE:FF", XiaomiBandGadgetbridge.normalizeMac("aa:bb:cc:dd:ee:ff"))
        assertEquals("AA:BB:CC:DD:EE:FF", XiaomiBandGadgetbridge.normalizeMac("aa-bb-cc-dd-ee-ff"))
    }

    @Test
    fun normalizeMac_rejectsIncompleteAddress() {
        assertEquals("", XiaomiBandGadgetbridge.normalizeMac("AA:BB:CC"))
        assertEquals("", XiaomiBandGadgetbridge.normalizeMac(""))
    }
}
