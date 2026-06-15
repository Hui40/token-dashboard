package com.codex.llmdashboard.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DashboardColors = darkColorScheme(
    primary = Color(0xFF67D3C0),
    onPrimary = Color(0xFF003731),
    secondary = Color(0xFFE5C16A),
    onSecondary = Color(0xFF3B2F00),
    tertiary = Color(0xFF9CCBFF),
    background = Color(0xFF111418),
    onBackground = Color(0xFFE4E8EE),
    surface = Color(0xFF181D23),
    onSurface = Color(0xFFE4E8EE),
    surfaceVariant = Color(0xFF242B33),
    onSurfaceVariant = Color(0xFFC1CAD5),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

@Composable
fun LlmDashboardTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DashboardColors,
        content = content,
    )
}
