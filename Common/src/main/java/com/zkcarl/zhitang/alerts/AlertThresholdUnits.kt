package com.zkcarl.zhitang.alerts

import com.zkcarl.zhitang.GlucoseUnits
import kotlin.math.round

/**
 * Compose alert thresholds are stored in the unit the user is looking at.
 * Switching mmol/L ↔ mg/dL therefore has to rewrite those numbers; otherwise
 * 10.0 mmol/L is read back as 10 mg/dL.
 *
 * The factor is the display factor (÷18), the same one the threshold editor
 * shows. Values are rounded to that editor's precision: one decimal in mmol/L,
 * a whole number in mg/dL.
 */
object AlertThresholdUnits {
    @JvmStatic
    fun convertDisplayValue(value: Float, fromMmol: Boolean, toMmol: Boolean): Float {
        if (fromMmol == toMmol || !value.isFinite() || value <= 0f) return value
        val converted = if (fromMmol) {
            value * GlucoseUnits.MMOL_PER_MGDL_DISPLAY
        } else {
            value / GlucoseUnits.MMOL_PER_MGDL_DISPLAY
        }
        return if (toMmol) round(converted * 10f) / 10f else round(converted)
    }
}
