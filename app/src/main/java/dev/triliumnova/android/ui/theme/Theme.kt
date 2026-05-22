package dev.triliumnova.android.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = NovaBlueDark,
    onPrimary = Color(0xFF0A1B5C),
    primaryContainer = Color(0xFF24357C),
    onPrimaryContainer = Color(0xFFE3E8FF),
    secondary = NovaGreenDark,
    background = NovaDark,
    surface = NovaDark,
    surfaceContainerLow = NovaDarkSurface,
    surfaceContainer = Color(0xFF202532),
    onSurface = Color(0xFFE8ECF5),
    onSurfaceVariant = Color(0xFFBBC2D2),
    outline = Color(0xFF646B7A),
)

private val LightColorScheme = lightColorScheme(
    primary = NovaBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4E8FF),
    onPrimaryContainer = Color(0xFF17266D),
    secondary = NovaGreen,
    background = NovaPaper,
    surface = NovaPaper,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEFF2F8),
    onSurface = NovaInk,
    onSurfaceVariant = Color(0xFF5A6475),
    outline = Color(0xFF8B94A5),
)

@Composable
fun TriliumAndroidTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
