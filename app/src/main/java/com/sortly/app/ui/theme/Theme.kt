package com.sortly.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Light = lightColorScheme(
    primary = Color(0xFF127A72), onPrimary = Color(0xFFFFFFFF), secondary = Amber, onSecondary = Ink,
    secondaryContainer = Color(0xFFD5EFEB), onSecondaryContainer = Color(0xFF0B2B2A),
    background = Color(0xFFEAF8F6), onBackground = Color(0xFF0B2B2A), surface = Color(0xFFFFFFFF), onSurface = Color(0xFF0B2B2A),
    surfaceVariant = Color(0xFFD5EFEB), onSurfaceVariant = Color(0xFF566A69),
    surfaceContainer = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFFFFFFF), surfaceContainerHighest = Color(0xFFFFFFFF),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF5ED9B8), onPrimary = Color(0xFF04211B), secondary = Amber, onSecondary = Ink,
    secondaryContainer = Color(0xFF12473C), onSecondaryContainer = Color(0xFFF1FBF8),
    background = Color(0xFF031815), onBackground = Color(0xFFF1FBF8), surface = Color(0xFF0F302A), onSurface = Color(0xFFF1FBF8),
    surfaceVariant = Color(0xFF12473C), onSurfaceVariant = Color(0xFFA3B9B4),
    surfaceContainer = Color(0xFF0F302A), surfaceContainerHigh = Color(0xFF0F302A), surfaceContainerHighest = Color(0xFF0F302A),
)

@Composable
fun SortlyTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) Dark else Light, typography = SortlyTypography, content = content)
}
