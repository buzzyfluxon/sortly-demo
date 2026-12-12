package com.sortly.app.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.luminance

val LocalThemeToggle = compositionLocalOf<() -> Unit> { {} }

@Composable
fun ThemeSwitch() {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val toggle = LocalThemeToggle.current
    IconButton(onClick = toggle) {
        Icon(if (dark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
            if (dark) "Switch to light mode" else "Switch to dark mode")
    }
}
