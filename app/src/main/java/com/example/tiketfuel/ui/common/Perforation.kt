package com.example.tiketfuel.ui.common

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Draws a dashed perforation over the content with a half-circle notch at each end,
 * as if the ticket were cut. [color] must be the page background so the notches look like holes.
 * [position] is the distance from the start (vertical line) or from the top (horizontal line).
 */
fun Modifier.perforation(
    position: Dp,
    color: Color,
    vertical: Boolean = true,
    notchRadius: Dp = 10.dp,
): Modifier = drawWithContent {
    drawContent()
    val p = position.toPx()
    val r = notchRadius.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))
    val width = 2.dp.toPx()
    if (vertical) {
        drawLine(color, Offset(p, r), Offset(p, size.height - r), strokeWidth = width, pathEffect = dash)
        drawCircle(color, r, Offset(p, 0f))
        drawCircle(color, r, Offset(p, size.height))
    } else {
        drawLine(color, Offset(r, p), Offset(size.width - r, p), strokeWidth = width, pathEffect = dash)
        drawCircle(color, r, Offset(0f, p))
        drawCircle(color, r, Offset(size.width, p))
    }
}
