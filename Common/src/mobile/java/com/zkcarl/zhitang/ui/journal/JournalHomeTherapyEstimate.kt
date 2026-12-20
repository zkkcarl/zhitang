package com.zkcarl.zhitang.ui.journal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.R
import com.zkcarl.zhitang.data.prediction.HomeTherapyEstimate
import com.zkcarl.zhitang.ui.DashboardHomeTileMinHeight
import com.zkcarl.zhitang.ui.formatCarbRatio
import com.zkcarl.zhitang.ui.theme.AppSpace
import com.zkcarl.zhitang.ui.theme.ShapesV3
import com.zkcarl.zhitang.ui.theme.v3GlassChrome
import com.zkcarl.zhitang.ui.symbols.Symbols
import com.zkcarl.zhitang.ui.util.GlucoseFormatter
import java.util.Locale

@Composable
internal fun JournalHomeTherapyEstimateTile(
    estimate: HomeTherapyEstimate,
    isMmol: Boolean,
    expanded: Boolean,
    quiet: Boolean,
    edged: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(if (quiet || !edged) ShapesV3.card else 16.dp)
    val missing = stringResource(R.string.journal_home_estimate_missing)
    val carb = estimate.carbRatioGramsPerUnit?.let { formatCarbRatio(it) } ?: missing
    val sensitivity = estimate.insulinSensitivityMgDlPerUnit?.let {
        val shown = GlucoseFormatter.displayFromMgDl(it, isMmol)
        if (isMmol) String.format(java.util.Locale.getDefault(), "%.1f", shown)
        else String.format(java.util.Locale.getDefault(), "%.0f", shown)
    } ?: missing
    val basal = estimate.basalUnitsPerHour?.let { formatBasal(it) } ?: missing
    val v3QuietGlass = quiet || !edged
    Surface(
        modifier = modifier
            .heightIn(min = DashboardHomeTileMinHeight)
            .fillMaxHeight()
            .then(if (v3QuietGlass) Modifier.v3GlassChrome(shape) else Modifier)
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = if (v3QuietGlass) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = if (edged && !v3QuietGlass) {
            BorderStroke(AppSpace.stroke, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
        } else {
            null
        },
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpace.tile, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpace.tile),
        ) {
            val tint = Color(0xFF4F5BD5)
            Surface(
                modifier = Modifier.size(24.dp),
                shape = RoundedCornerShape(ShapesV3.control),
                color = tint.copy(alpha = 0.18f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Symbols.CalculateFilled,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                EstimateTileRow(
                    label = stringResource(R.string.journal_home_estimate_carb_short),
                    value = carb,
                    expanded = expanded,
                )
                EstimateTileRow(
                    label = stringResource(R.string.journal_home_estimate_sensitivity_short),
                    value = sensitivity,
                    expanded = expanded,
                )
                EstimateTileRow(
                    label = stringResource(R.string.journal_home_estimate_basal_short),
                    value = basal,
                    expanded = expanded,
                )
            }
        }
    }
}

@Composable
internal fun JournalHomeTherapyEstimatePanel(
    estimate: HomeTherapyEstimate,
    isMmol: Boolean,
) {
    Column(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.journal_home_estimate_title),
            style = MaterialTheme.typography.titleSmall,
        )
        val missingHint = when (estimate.missingEstimate) {
            HomeTherapyEstimate.MissingEstimate.NONE -> null
            HomeTherapyEstimate.MissingEstimate.EVERYTHING ->
                R.string.journal_home_estimate_waiting
            HomeTherapyEstimate.MissingEstimate.RATIOS ->
                R.string.journal_home_estimate_waiting_ratios
            HomeTherapyEstimate.MissingEstimate.CARB ->
                R.string.journal_home_estimate_waiting_carb
            HomeTherapyEstimate.MissingEstimate.SENSITIVITY ->
                R.string.journal_home_estimate_waiting_sensitivity
        }
        if (missingHint != null) {
            Text(
                text = stringResource(missingHint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        estimate.carbRatioGramsPerUnit?.let { ratio ->
            Text(
                text = stringResource(
                    when {
                        estimate.carbRatioFromGlucose -> R.string.predictive_estimate_carb_ratio_glucose
                        estimate.carbRatioFromMeals -> R.string.predictive_estimate_carb_ratio_meals
                        else -> R.string.predictive_estimate_carb_ratio_rule
                    },
                    formatCarbRatio(ratio),
                    estimate.mealPairs,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        estimate.insulinSensitivityMgDlPerUnit?.let { sensitivity ->
            val display = GlucoseFormatter.displayFromMgDl(sensitivity, isMmol)
            Text(
                text = stringResource(
                    when {
                        estimate.sensitivityFromGlucose && isMmol ->
                            R.string.predictive_estimate_sensitivity_mmol_glucose
                        estimate.sensitivityFromGlucose ->
                            R.string.predictive_estimate_sensitivity_mgdl_glucose
                        isMmol -> R.string.predictive_estimate_sensitivity_mmol
                        else -> R.string.predictive_estimate_sensitivity_mgdl
                    },
                    if (isMmol) display else sensitivity,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        estimate.basalUnitsPerHour?.let { rate ->
            Text(
                text = stringResource(
                    if (estimate.basalFromProfile) {
                        R.string.journal_home_estimate_basal_profile
                    } else {
                        R.string.journal_home_estimate_basal
                    }
                ) + " · " + stringResource(
                    R.string.journal_home_estimate_rate,
                    formatBasal(rate),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        estimate.basalDailyUnits?.let { daily ->
            Text(
                text = stringResource(R.string.journal_home_estimate_basal_daily, formatBasal(daily)),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        val bolus = estimate.bolusDailyUnits
        val basal = estimate.basalDailyUnits
        if (bolus != null && basal != null && !estimate.basalFromProfile) {
            Text(
                text = stringResource(
                    R.string.journal_home_estimate_split,
                    formatBasal(bolus),
                    formatBasal(basal),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(R.string.predictive_estimate_disclaimer),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun EstimateTileRow(
    label: String,
    value: String,
    expanded: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (expanded) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun formatBasal(value: Float): String =
    String.format(Locale.getDefault(), if (value >= 10f) "%.1f" else "%.2f", value)
        .trimEnd('0')
        .trimEnd('.')
        .ifEmpty { "0" }
