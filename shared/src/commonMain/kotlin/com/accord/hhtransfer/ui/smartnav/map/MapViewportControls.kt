package com.accord.hhtransfer.ui.smartnav.map

import com.accord.hhtransfer.ui.theme.cardBorder
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.accord.hhtransfer.ui.theme.CodeTextStyle
import kotlin.math.abs
import kotlin.math.roundToLong

@Composable
internal fun MapControlGroup(content: @Composable () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = cardBorder(),
        shadowElevation = 2.dp,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) { content() }
    }
}

@Composable
internal fun MapLabel(text: String, modifier: Modifier, code: Boolean = true) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.9f),
        border = cardBorder(),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            Text(
                text,
                style = if (code) CodeTextStyle.copy(fontSize = 12.sp, lineHeight = 16.sp) else MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

internal fun formatLatitude(value: Double) = "${fiveDecimals(abs(value))}° ${if (value >= 0) "N" else "S"}"

internal fun formatLongitude(value: Double) = "${fiveDecimals(abs(value))}° ${if (value >= 0) "E" else "W"}"

private fun fiveDecimals(value: Double): String {
    val scaled = (value * 100_000).roundToLong()
    return "${scaled / 100_000}.${(scaled % 100_000).toString().padStart(5, '0')}"
}

internal fun oneDecimal(value: Double): String {
    val scaled = (value * 10).roundToLong()
    return "${scaled / 10}.${abs(scaled % 10)}"
}
