package org.elifba.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B6B57),
    onPrimary = Color.White,
    background = Color(0xFFFBFAF5),
    onBackground = Color(0xFF1A1C1A),
    surface = Color(0xFFFBFAF5),
    onSurface = Color(0xFF1A1C1A),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FD8C0),
    onPrimary = Color(0xFF00382C),
    background = Color(0xFF111412),
    onBackground = Color(0xFFE2E3DF),
    surface = Color(0xFF111412),
    onSurface = Color(0xFFE2E3DF),
)

@Composable
fun ElifBaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
