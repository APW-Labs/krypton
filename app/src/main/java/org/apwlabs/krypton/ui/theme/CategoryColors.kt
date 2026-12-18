package org.apwlabs.krypton.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import org.apwlabs.krypton.data.Kind

@Composable
fun Kind.colors(): Pair<Color, Color> {
    val (dark, light) = when (this) {
        Kind.Password -> Color(0xFF563E5C) to Color(0xFFF9D8FD)
        Kind.Card -> Color(0xFF1E4D3D) to Color(0xFFC0F0D8)
        Kind.Link -> Color(0xFF2C4678) to Color(0xFFD8E2FF)
        Kind.Document -> Color(0xFF5A4319) to Color(0xFFFFDEA6)
        Kind.Identity -> Color(0xFF1F4B55) to Color(0xFFC2EAF2)
    }
    return if (isSystemInDarkTheme()) dark to light else light to dark
}