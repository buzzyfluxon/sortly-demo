package com.sortly.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import com.sortly.app.reminders.otpKeepHours
import com.sortly.app.reminders.setOtpKeepHours
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

val LocalTheme = compositionLocalOf<Pair<Boolean?, (Boolean?) -> Unit>> { null to {} }
val LocalOpenSettings = compositionLocalOf<() -> Unit> { {} }

fun Context.openSettings(action: String) {
    runCatching {
        startActivity(Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
    }
}

@Composable
fun SettingsButton() {
    val open = LocalOpenSettings.current
    IconButton(onClick = open, modifier = Modifier.pressScale()) { Icon(Icons.Rounded.Settings, "Settings") }
}

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val (chosen, choose) = LocalTheme.current
    var warn by remember { mutableStateOf(guardPrefs(ctx).getBoolean("warn", true)) }
    var bin by remember { mutableStateOf(false) }
    var keep by remember { mutableIntStateOf(otpKeepHours(ctx)) }
    if (bin) {
        BackHandler { bin = false }
        TrashScreen { bin = false }
        return
    }
    Column(Modifier.fillMaxSize()) {
        BackHeader("Settings", onBack)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Section("Appearance") {
                Row(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("System" to null, "Light" to false, "Dark" to true).forEach { (label, value) ->
                        Pill(label, chosen == value) { choose(value) }
                    }
                }
            }
            Section("Privacy and safety") {
                LockSetting()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Warn before opening links", Modifier.weight(1f))
                    Switch(warn, { warn = it; guardPrefs(ctx).edit().putBoolean("warn", it).apply() })
                }
            }
            Section("Auto-delete OTPs") {
                Row(Modifier.padding(vertical = 8.dp).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Never" to 0, "24 hours" to 24, "3 days" to 72, "7 days" to 168).forEach { (label, hours) ->
                        Pill(label, keep == hours) { keep = hours; setOtpKeepHours(ctx.applicationContext, hours) }
                    }
                }
                Text("Old OTP texts move to the recycle bin.", style = MaterialTheme.typography.bodySmall)
            }
            Section("Messages and system") {
                Entry("Recycle bin", Icons.Rounded.Delete) { bin = true }
                Entry("Default SMS app", Icons.Rounded.ChatBubble) { ctx.openSettings(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS) }
                Entry("Notifications", Icons.Rounded.Notifications) { ctx.openSettings(Settings.ACTION_APP_NOTIFICATION_SETTINGS) }
                Entry("Battery settings", Icons.Rounded.BatteryFull) { ctx.openSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) }
            }
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary)
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), content = content)
    }
}

@Composable
private fun Entry(label: String, icon: ImageVector, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Icon(icon, null)
        Text(label, Modifier.weight(1f).padding(start = 12.dp), color = MaterialTheme.colorScheme.onSurface)
        Icon(Icons.Rounded.ChevronRight, null)
    }
}
