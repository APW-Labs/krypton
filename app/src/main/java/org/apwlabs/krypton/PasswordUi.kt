@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package org.apwlabs.krypton

import android.os.Build
import android.view.View
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.apwlabs.krypton.ui.theme.KryptonTheme
import kotlin.math.log2

@Composable
fun PasswordTiles(text: String?, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        (text?.toList() ?: List(12) { '•' }).forEach { ch ->
            val (bg, fg) = when {
                text == null -> c.surfaceContainerHighest to c.onSurfaceVariant
                ch.isDigit() -> c.primaryContainer to c.onPrimaryContainer
                ch.isLetter() -> c.surfaceContainerHighest to c.onSurface
                else -> c.tertiaryContainer to c.onTertiaryContainer
            }
            val fill by animateColorAsState(bg, label = "tile")
            Box(
                modifier = Modifier
                    .size(36.dp, 44.dp)
                    .background(fill, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = ch.toString(),
                    color = fg,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 20.sp
                )
            }
        }
    }
}

fun strengthBits(pw: String): Double {
    var pool = 0
    if (pw.any { it.isLowerCase() }) pool += 26
    if (pw.any { it.isUpperCase() }) pool += 26
    if (pw.any { it.isDigit() }) pool += 10
    if (pw.any { !it.isLetterOrDigit() }) pool += 33
    return if (pool == 0) 0.0 else pw.length * log2(pool.toDouble())
}

fun strengthLabel(bits: Double) = when {
    bits < 50 -> "Weak"; bits < 75 -> "Fair"; bits < 100 -> "Good"; else -> "Excellent"
}

@Composable
internal fun NoAutofill() {
    val view = LocalView.current
    SideEffect {
        if (Build.VERSION.SDK_INT >= 26) {
            view.rootView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun PasswordTilesPreview() {
    KryptonTheme {
        PasswordTiles(text = "P4ssw0rd!")
    }
}