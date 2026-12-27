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
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

const val DARK_AUTO = 0
const val DARK_PURE = 1
const val DARK_TINTED = 2

private val BrandDark = darkColorScheme(
    primary = Color(0xFFFFB4A9), onPrimary = Color(0xFF690003),
    primaryContainer = Color(0xFF9A1F1A), onPrimaryContainer = Color(0xFFFFDAD5),
    secondary = Color(0xFFE7BDB6), onSecondary = Color(0xFF442925),
    secondaryContainer = Color(0xFF5D3F3B), onSecondaryContainer = Color(0xFFFFDAD5),
    tertiary = Color(0xFFFFB690), onTertiary = Color(0xFF512400),
    tertiaryContainer = Color(0xFF703800), onTertiaryContainer = Color(0xFFFFDBC8),
    background = Color(0xFF130B0B), onBackground = Color(0xFFF1DFDC),
    surface = Color(0xFF130B0B), onSurface = Color(0xFFF1DFDC),
    surfaceVariant = Color(0xFF534341), onSurfaceVariant = Color(0xFFD8C2BE),
    outline = Color(0xFFA08C89), outlineVariant = Color(0xFF534341),
    error = Color(0xFFFFB4AB), onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A), onErrorContainer = Color(0xFFFFDAD6),
    surfaceContainerLowest = Color(0xFF0D0606), surfaceContainerLow = Color(0xFF1B1313),
    surfaceContainer = Color(0xFF221A19), surfaceContainerHigh = Color(0xFF2D2423),
    surfaceContainerHighest = Color(0xFF382E2D),
)

private val BrandLight = lightColorScheme(
    primary = Color(0xFFA9201B), onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD5), onPrimaryContainer = Color(0xFF410002),
    secondary = Color(0xFF77574F), onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD5), onSecondaryContainer = Color(0xFF2C1511),
    tertiary = Color(0xFF8D4F00), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDCC1), onTertiaryContainer = Color(0xFF2E1500),
    background = Color(0xFFFFF8F6), onBackground = Color(0xFF231918),
    surface = Color(0xFFFFF8F6), onSurface = Color(0xFF231918),
    surfaceVariant = Color(0xFFF5DDD9), onSurfaceVariant = Color(0xFF534341),
    outline = Color(0xFF85736F), outlineVariant = Color(0xFFD8C2BE),
    error = Color(0xFFBA1A1A), onError = Color.White,
    errorContainer = Color(0xFFFFDAD6), onErrorContainer = Color(0xFF410002),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFFFF0ED),
    surfaceContainer = Color(0xFFFCEAE6), surfaceContainerHigh = Color(0xFFF6E4E0),
    surfaceContainerHighest = Color(0xFFF0DEDA),
)

private fun ColorScheme.pureBlack() = copy(
    background = Color.Black, surface = Color.Black, surfaceDim = Color.Black,
    surfaceContainerLowest = Color.Black, surfaceContainerLow = Color(0xFF141414),
    surfaceContainer = Color(0xFF1B1B1B), surfaceContainerHigh = Color(0xFF222222),
    surfaceContainerHighest = Color(0xFF2A2A2A),
)

private fun ColorScheme.tinted(): ColorScheme {
    fun over(amount: Float) = lerp(background, onSurface, amount)
    return copy(
        surfaceContainerLowest = background,
        surfaceContainerLow = over(0.06f),
        surfaceContainer = over(0.09f),
        surfaceContainerHigh = over(0.12f),
        surfaceContainerHighest = over(0.15f)
    )
}

@Composable
fun KryptonTheme(
    dark: Boolean = isSystemInDarkTheme(),
    dynamic: Boolean = false,
    darkStyle: Int = DARK_AUTO,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val useWallpaper = dynamic && Build.VERSION.SDK_INT >= 31
    val base = when {
        useWallpaper -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(
            context
        )

        dark -> BrandDark
        else -> BrandLight
    }
    val nearBlack = useWallpaper && base.background.luminance() < 0.004f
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