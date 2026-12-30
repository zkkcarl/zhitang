package com.zkcarl.zhitang

import android.content.Context

/**
 * Watch-side prepared-lane helpers. The phone never prepares a standby Wear lane,
 * so removal only needs a no-op that keeps shared registry code compiling.
 */
object WearDirectSetup {
    @JvmStatic
    fun forgetPreparedLane(context: Context?, sensorId: String?) {
        // Phone builds have no Wear-prepared collector to drop.
    }
}
