package com.sortly.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Teal, onPrimary = Color.White,
    secondary = Amber, onSecondary = Ink,
    background = MintBg, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceVariant = Mint, onSurfaceVariant = Muted,
)
private val Dark = darkColorScheme(
    primary = TealLight, onPrimary = Ink,
    secondary = Amber, onSecondary = Ink,
    background = Color(0xFF0B1513), onBackground = Color(0xFFE6F4F1),
    surface = Color(0xFF12201D), onSurface = Color(0xFFE6F4F1),
)

@Composable
fun SortlyTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = SortlyTypography, content = content)
}
