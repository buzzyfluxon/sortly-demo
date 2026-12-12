package com.sortly.app.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

@Composable
fun CrashScreen(report: String, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Sortly crashed last time", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("Copy this and send it to get it fixed.", style = MaterialTheme.typography.bodyMedium)
        Row(Modifier.padding(vertical = 8.dp)) {
            Button(onClick = {
                ctx.getSystemService(Context.CLIPBOARD_SERVICE).let { it as ClipboardManager }
                    .setPrimaryClip(ClipData.newPlainText("Sortly crash", report))
            }) { Text("Copy") }
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onDismiss) { Text("Continue") }
        }
        Text(report.take(6000), Modifier.weight(1f).verticalScroll(rememberScrollState()),
            style = MaterialTheme.typography.bodySmall)
    }
}
