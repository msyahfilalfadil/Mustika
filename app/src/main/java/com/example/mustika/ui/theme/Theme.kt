package com.example.mustika.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val MustikaColors = lightColorScheme(
    primary = Color(0xFF1F5FA8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E8F8),
    onPrimaryContainer = Color(0xFF0B2E57),
    secondary = Color(0xFF4F6B8A),
    secondaryContainer = Color(0xFFDCE6F2),
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFF4F7FB),
    onSurface = Color(0xFF1A1C1E),
    surfaceContainer = Color.White,
    surfaceContainerHighest = Color.White,
    surfaceVariant = Color(0xFFE6ECF3),
    onSurfaceVariant = Color(0xFF4A5560),
    outlineVariant = Color(0xFFC9D3DF),
)

@Composable
fun MustikaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MustikaColors, content = content)
}
