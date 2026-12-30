package com.zkcarl.zhitang.ui.stats

import com.zkcarl.zhitang.Natives
import com.zkcarl.zhitang.UiRefreshBus

internal fun writeTargetRange(low: Float, high: Float) {
    Natives.setTargetRange(low, high)
    UiRefreshBus.requestDataRefresh()
}

internal fun writeVeryRange(veryLow: Float, veryHigh: Float) {
    Natives.setAdvancedAlarms(
        veryLow, veryHigh,
        Natives.hasalarmverylow(), Natives.hasalarmveryhigh(),
        Natives.hasalarmprelow(), Natives.hasalarmprehigh(),
        Natives.alarmprelow(), Natives.alarmprehigh()
    )
    UiRefreshBus.requestDataRefresh()
}
