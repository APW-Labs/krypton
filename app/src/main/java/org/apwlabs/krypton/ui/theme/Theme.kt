@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package org.apwlabs.krypton.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.expressiveLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

const val DARK_AUTO = 0
const val DARK_PURE = 1
const val DARK_TINTED = 2

private fun ColorScheme.pureBlack() = copy(
    background = Color.Black, surface = Color.Black, surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF141414),
    surfaceContainer = Color(0xFF1B1B1B),
    surfaceContainerHigh = Color(0xFF222222),
    surfaceContainerHighest = Color(0xFF2A2A2A),
)

private fun ColorScheme.tinted(): ColorScheme {
    fun over(amount: Float) = lerp(background, onSurface, amount)
    return copy(
        surfaceContainerLowest = background,
        surfaceContainerLow = over(0.06f),
        surfaceContainer = over(0.09f),
        surfaceContainerHigh = over(0.12f),
        surfaceContainerHighest = over(0.15f),
    )
}

@Composable
fun KryptonTheme(
    dark: Boolean = isSystemInDarkTheme(),
    dynamic: Boolean = true,
    darkStyle: Int = DARK_AUTO,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val base = when {
        dynamic && Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(
            context
        )

        dark -> darkColorScheme()
        else -> expressiveLightColorScheme()
    }
    val nearBlack = base.background.luminance() < 0.004f
    val colors = if (!dark) base else when (darkStyle) {
        DARK_PURE -> base.pureBlack()
        DARK_TINTED -> if (nearBlack) base.tinted() else base
        else -> if (nearBlack) base.pureBlack() else base
    }
    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        typography = AppTypography,
        content = content
    )
}