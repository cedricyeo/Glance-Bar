package com.ataglance.widget.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF8F4A44),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDAD5),
    onPrimaryContainer = Color(0xFF3B0907),
    secondary = Color(0xFF3F5C72),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E5F8),
    onSecondaryContainer = Color(0xFF0B1E2C),
    tertiary = Color(0xFF5C6B3F),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE0F0BE),
    onTertiaryContainer = Color(0xFF1A2504),
    background = Color(0xFFF8F3EF),
    onBackground = Color(0xFF201A18),
    surface = Color(0xFFFFFBF8),
    onSurface = Color(0xFF201A18),
    surfaceVariant = Color(0xFFF1E5E0),
    onSurfaceVariant = Color(0xFF504440),
    outline = Color(0xFF82746F),
    outlineVariant = Color(0xFFD8C2BC),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFFFB4AB),
    onPrimary = Color(0xFF561E1A),
    primaryContainer = Color(0xFF73332E),
    onPrimaryContainer = Color(0xFFFFDAD5),
    secondary = Color(0xFFB7C9DD),
    onSecondary = Color(0xFF213242),
    secondaryContainer = Color(0xFF2B4257),
    onSecondaryContainer = Color(0xFFD3E5F8),
    tertiary = Color(0xFFC4D5A2),
    onTertiary = Color(0xFF2E3A16),
    tertiaryContainer = Color(0xFF45522B),
    onTertiaryContainer = Color(0xFFE0F0BE),
    background = Color(0xFF1B1513),
    onBackground = Color(0xFFF0DFDB),
    surface = Color(0xFF251C1A),
    onSurface = Color(0xFFF0DFDB),
    surfaceVariant = Color(0xFF3B2F2C),
    onSurfaceVariant = Color(0xFFD5C2BC),
    outline = Color(0xFF9F8D87),
    outlineVariant = Color(0xFF504440),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun AtAGlanceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
