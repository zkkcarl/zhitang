package com.zkcarl.zhitang

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmLaunchStrategyTests {

    @Test
    fun reliableForegroundPathSkipsAlarmManagerBackup() {
        assertTrue(AlarmLaunchStrategy.shouldAttemptDirectStart())
        assertFalse(AlarmLaunchStrategy.shouldQueueBackup(true))
    }

    @Test
    fun unreliableBackgroundPathQueuesAlarmManagerBackup() {
        // Unlocked screen alone is not "reliable": BAL can swallow startActivity.
        assertTrue(AlarmLaunchStrategy.shouldAttemptDirectStart())
        assertTrue(AlarmLaunchStrategy.shouldQueueBackup(false))
    }

    @Test
    fun backgroundAlarmWindowIsNotTreatedAsShown() {
        assertFalse(AlarmLaunchStrategy.isWindowExpected(true, false, false))
        assertTrue(AlarmLaunchStrategy.isWindowExpected(true, true, false))
        assertTrue(AlarmLaunchStrategy.isWindowExpected(true, false, true))
        assertFalse(AlarmLaunchStrategy.isWindowExpected(false, true, false))
    }
}
