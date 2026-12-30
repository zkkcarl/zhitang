package com.zkcarl.zhitang.ui.sensor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.data.sensor.CalibrationHealthKind
import com.zkcarl.zhitang.data.sensor.SensorLifecycleSnapshot
import com.zkcarl.zhitang.data.sensor.SignalNoiseKind
import com.zkcarl.zhitang.ui.theme.AppTokens
import com.zkcarl.zhitang.ui.theme.ShapesV3

/**
 * Compact sensor-health strip for the sensor card.
 *
 * Does not repeat identity / remaining wear already shown above. Only additive
 * signal + calibration metrics, plus at most one quiet tip.
 *
 * Sits inside the sensor card, so it uses a quiet well rather than another lifted
 * paper card.
 */
@Composable
fun SensorLifecycleCard(
    snapshot: SensorLifecycleSnapshot,
    modifier: Modifier = Modifier,
    /** When embedded in the wear/details stack, pass mid-stack corners (e.g. 4dp). */
    shape: Shape? = null,
) {
    val signal = snapshot.signalQualityPercent
    val mae = snapshot.meanAbsCalibrationErrorMgdl
    val tip = lifecycleTip(snapshot)
    val alertLine = when {
        snapshot.pastRatedWear -> stringResource(R.string.sensor_lifecycle_past_rated)
        snapshot.remainingHours != null && snapshot.remainingHours <= 0f &&
            snapshot.expiryBehaviourResId != 0 ->
            stringResource(snapshot.expiryBehaviourResId)
        else -> null
    }
    if (signal == null && mae == null && tip == null && alertLine == null) return

    val resolvedShape = shape ?: RoundedCornerShape(ShapesV3.control)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = resolvedShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = stringResource(R.string.sensor_lifecycle_title),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (signal != null) {
                    MetricColumn(
                        label = stringResource(R.string.sensor_lifecycle_signal_label),
                        value = "$signal%",
                        valueColor = signalTone(signal),
                        modifier = Modifier.weight(1f),
                    )
                }
                if (mae != null) {
                    MetricColumn(
                        label = stringResource(R.string.sensor_lifecycle_cal_label),
                        value = stringResource(R.string.sensor_lifecycle_cal_mae_short, mae.toInt()),
                        valueColor = calibrationTone(mae),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (signal != null) {
                Spacer(Modifier.height(8.dp))
                LinearProgressIndicator(
                    progress = { signal / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(50)),
                    color = signalTone(signal),
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                )
            }
            if (tip != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = tip,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (alertLine != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = alertLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MetricColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun lifecycleTip(snapshot: SensorLifecycleSnapshot): String? {
    // Prefer the worse actionable tip; never stack both noise + cal essays.
    when (snapshot.calibrationHealthKind) {
        CalibrationHealthKind.LARGE_ERROR ->
            return stringResource(R.string.sensor_lifecycle_cal_large_error)
        CalibrationHealthKind.DRIFT ->
            return stringResource(R.string.sensor_lifecycle_cal_drift)
        else -> Unit
    }
    return when (snapshot.signalNoiseKind) {
        SignalNoiseKind.WEAK -> stringResource(R.string.sensor_lifecycle_noise_weak)
        SignalNoiseKind.FAIR -> stringResource(R.string.sensor_lifecycle_noise_fair)
        null -> null
    }
}

@Composable
private fun signalTone(percent: Int): Color = when {
    percent >= 70 -> AppTokens.target
    percent >= 40 -> MaterialTheme.colorScheme.onSurface
    else -> MaterialTheme.colorScheme.error
}

@Composable
private fun calibrationTone(maeMgdl: Float): Color = when {
    maeMgdl < 15f -> AppTokens.target
    maeMgdl < 30f -> MaterialTheme.colorScheme.onSurface
    else -> MaterialTheme.colorScheme.error
}
