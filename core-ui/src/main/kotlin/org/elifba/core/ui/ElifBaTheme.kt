package org.elifba.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF0B6B57),
    onPrimary = Color.White,
    background = Color(0xFFFBFAF5),
    onBackground = Color(0xFF1A1C1A),
    surface = Color(0xFFFBFAF5),
    onSurface = Color(0xFF1A1C1A),
    surfaceContainer = Color(0xFFE6EFEA),
    secondaryContainer = Color(0xFFCFE3DA),
    onSecondaryContainer = Color(0xFF0B2A21),
    onSurfaceVariant = Color(0xFF404945),
    tertiaryContainer = Color(0xFFFFE9B8),
    onTertiaryContainer = Color(0xFF3D2E00),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FD8C0),
    onPrimary = Color(0xFF00382C),
    background = Color(0xFF111412),
    onBackground = Color(0xFFE2E3DF),
    surface = Color(0xFF111412),
    onSurface = Color(0xFFE2E3DF),
    surfaceContainer = Color(0xFF1E2A25),
    secondaryContainer = Color(0xFF2F4A40),
    onSecondaryContainer = Color(0xFFD5EBE1),
    onSurfaceVariant = Color(0xFFC0C9C4),
    tertiaryContainer = Color(0xFF4A3A12),
    onTertiaryContainer = Color(0xFFFFE9B8),
)

// Çocuklar ve yaşlılar için Material varsayılanlarından büyük.
private val LargeTypography = Typography(
    headlineLarge = TextStyle(fontSize = 34.sp, lineHeight = 44.sp, fontWeight = FontWeight.Bold),
    headlineSmall = TextStyle(fontSize = 26.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 20.sp, lineHeight = 30.sp),
    bodyMedium = TextStyle(fontSize = 17.sp, lineHeight = 25.sp),
)

/** [textScale], telefonun yazı boyutu ayarıyla çarpılır. */
@Composable
fun ElifBaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    textScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale * textScale),
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = LargeTypography,
            content = content,
        )
    }
}
