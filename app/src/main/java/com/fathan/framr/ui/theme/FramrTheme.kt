package com.fathan.framr.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.fathan.framr.data.ThemeMode

private val DarkColors = darkColorScheme(
    primary = Color(0xFFF5F5F2),
    onPrimary = Color(0xFF161616),
    background = Color(0xFF0A0A0B),
    onBackground = Color(0xFFF5F5F2),
    surface = Color(0xFF161618),
    onSurface = Color(0xFFF5F5F2),
    surfaceVariant = Color(0xFF232326),
    onSurfaceVariant = Color(0xFFA1A1A6)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF161616),
    onPrimary = Color(0xFFFFFFFF),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF161616),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF161616),
    surfaceVariant = Color(0xFFEEEEF0),
    onSurfaceVariant = Color(0xFF636366)
)

@Composable
fun FramrTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
