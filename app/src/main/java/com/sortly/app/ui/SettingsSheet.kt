package com.sortly.app.ui

import android.content.*
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*

val LocalTheme = compositionLocalOf<Pair<Boolean?, (Boolean?) -> Unit>> { null to {} }

fun Context.openSettings(action: String) {
    runCatching {
        startActivity(Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsButton() {
    var open by remember { mutableStateOf(false) }
    IconButton(onClick = { open = true }, modifier = Modifier.pressScale()) { Icon(Icons.Rounded.Settings, "Settings") }
    if (!open) return
    val ctx = LocalContext.current
    val (chosen, choose) = LocalTheme.current
    ModalBottomSheet(onDismissRequest = { open = false }) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Title("Settings")
            Text("Theme", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("System" to null, "Light" to false, "Dark" to true).forEach { (label, value) ->
                    Pill(label, chosen == value) { choose(value) }
                }
            }
            LockSetting()
            WideButton("Default SMS app", Icons.Rounded.ChatBubble, { ctx.openSettings(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS) }, true)
            WideButton("Notifications", Icons.Rounded.Notifications, { ctx.openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS) }, true)
            WideButton("Battery settings", Icons.Rounded.BatteryFull, { ctx.openSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) }, true)
        }
    }
}
