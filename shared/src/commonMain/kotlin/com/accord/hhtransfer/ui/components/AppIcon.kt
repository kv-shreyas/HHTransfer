package com.accord.hhtransfer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics

private val IconGround = Color(0xFF0F2A26)
private val IconMint = Color(0xFF5FD3B5)

/** The app icon: a computer sending to a handheld, on a dark teal tile with faint contours. Drawn in a 92×92 box. */
@Composable
internal fun HHTransferIcon(modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = "HHTransfer" }) {
        val s = size.minDimension / 92f
        withTransform({
            scale(s, s, pivot = Offset.Zero)
            translate(-4f, -4f)
        }) {
            val tile = Path().apply {
                addRoundRect(RoundRect(4f, 4f, 96f, 96f, CornerRadius(22f)))
            }
            drawPath(tile, Brush.linearGradient(listOf(Color(0xFF17493F), Color(0xFF0B1F1C)), start = Offset(4f, 4f), end = Offset(96f, 96f)))
            clipPath(tile) {
                for (i in 0 until 6) {
                    val rx = 14f + 11f * i
                    val ry = 9f + 8f * i
                    drawOval(Color.White.copy(alpha = 0.06f), Offset(72f - rx, 78f - ry), Size(rx * 2, ry * 2), style = Stroke(width = 1.2f))
                }
                val line = Stroke(width = 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                // The computer.
                drawRoundRect(Color.White, Offset(20f, 30f), Size(38f, 28f), CornerRadius(4f), style = Stroke(width = 3f))
                drawLine(Color.White, Offset(30f, 66f), Offset(48f, 66f), strokeWidth = 3f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(39f, 58f), Offset(39f, 66f), strokeWidth = 3f, cap = StrokeCap.Round)
                // The handheld.
                drawRoundRect(IconGround, Offset(64f, 36f), Size(18f, 32f), CornerRadius(4f))
                drawRoundRect(IconMint, Offset(64f, 36f), Size(18f, 32f), CornerRadius(4f), style = Stroke(width = 3f))
                drawCircle(IconMint, radius = 1.8f, center = Offset(73f, 62f))
                // Data on its way: dots, then an arrowhead.
                for (x in listOf(30f, 36f, 42f, 48f)) drawCircle(IconMint, radius = 1.5f, center = Offset(x, 44f))
                val arrow = Path().apply {
                    moveTo(44f, 40f)
                    lineTo(49f, 44f)
                    lineTo(44f, 48f)
                }
                drawPath(arrow, IconMint, style = line)
            }
            drawRoundRect(Color.White.copy(alpha = 0.14f), Offset(4.5f, 4.5f), Size(91f, 91f), CornerRadius(21.5f), style = Stroke(width = 1f))
        }
    }
}
