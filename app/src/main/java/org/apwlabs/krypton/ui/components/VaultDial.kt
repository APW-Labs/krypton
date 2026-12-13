package org.apwlabs.krypton.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.*
import org.apwlabs.krypton.ui.theme.Steel

@Composable
fun VaultDial(modifier: Modifier, turn: Float, lit: Float, accent: Color) = Canvas(modifier) {
    val r = size.minDimension / 2
    repeat(60) { i ->
        rotate(i * 6f) {
            drawLine(
                if (i < lit * 60) accent else Steel.copy(alpha = .35f),
                Offset(center.x, center.y - r),
                Offset(center.x, center.y - r * if (i % 5 == 0) .84f else .9f),
                r * .022f
            )
        }
    }
    drawCircle(Steel, r * .72f, style = Stroke(r * .035f))
    rotate(turn) {
        drawCircle(accent, r * .48f, style = Stroke(r * .08f))
        repeat(3) {
            rotate(it * 120f) {
                drawLine(
                    accent, center, Offset(center.x, center.y - r * .48f), r * .08f
                )
            }
        }
    }
    drawCircle(accent, r * .15f)
}