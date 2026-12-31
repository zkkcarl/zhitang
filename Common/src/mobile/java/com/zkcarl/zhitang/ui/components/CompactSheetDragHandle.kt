package com.zkcarl.zhitang.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zkcarl.zhitang.ui.isAppInDarkTheme
import com.zkcarl.zhitang.ui.theme.AppTokensV3

@Composable
fun CompactSheetDragHandle(
    modifier: Modifier = Modifier
) {
    val dark = isAppInDarkTheme()
    val color = (if (dark) AppTokensV3.hairlineDark else AppTokensV3.hairlineLight)
        .copy(alpha = 0.65f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp)
                .background(color, RoundedCornerShape(2.dp)),
        )
    }
}
