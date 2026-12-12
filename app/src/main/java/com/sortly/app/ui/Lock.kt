package com.sortly.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

private fun lockPrefs(ctx: Context) = ctx.getSharedPreferences("lock", Context.MODE_PRIVATE)

@Composable
fun LockSetting() {
    val ctx = LocalContext.current
    val secure = ctx.getSystemService(KeyguardManager::class.java).isDeviceSecure
    var on by remember { mutableStateOf(lockPrefs(ctx).getBoolean("on", false)) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(if (secure) "App lock" else "App lock (set a screen lock first)", Modifier.weight(1f))
        Switch(on, { on = it; lockPrefs(ctx).edit().putBoolean("on", it).apply() }, enabled = secure)
    }
}

@Suppress("DEPRECATION")
@Composable
fun AppLock(content: @Composable () -> Unit) {
    val activity = LocalContext.current as ComponentActivity
    val keyguard = activity.getSystemService(KeyguardManager::class.java)
    fun wanted() = lockPrefs(activity).getBoolean("on", false) && keyguard.isDeviceSecure
    var locked by remember { mutableStateOf(wanted()) }
    val unlock = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (it.resultCode == Activity.RESULT_OK) locked = false
    }
    val ask = { keyguard.createConfirmDeviceCredentialIntent("Unlock Sortly", null)?.let { unlock.launch(it) } }
    DisposableEffect(Unit) {
        var stopped = 0L
        val observer = object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) { stopped = SystemClock.elapsedRealtime() }
            override fun onStart(owner: LifecycleOwner) {
                if (stopped > 0 && SystemClock.elapsedRealtime() - stopped > 30_000 && wanted()) locked = true
            }
        }
        activity.lifecycle.addObserver(observer)
        onDispose { activity.lifecycle.removeObserver(observer) }
    }
    content()
    if (locked) {
        LaunchedEffect(Unit) { ask() }
        BackHandler { activity.moveTaskToBack(true) }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                FlowerBadge(Icons.Rounded.Lock, size = 112.dp)
                Spacer(Modifier.height(24.dp))
                Button(onClick = { ask() }) { Text("Unlock") }
            }
        }
    }
}
