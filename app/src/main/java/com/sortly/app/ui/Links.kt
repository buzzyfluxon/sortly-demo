package com.sortly.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

private val phone = Regex("(?<![\\w.])(?:(?:\\+91[- ]?)?[6-9]\\d{9}|1800[- ]?\\d{3}[- ]?\\d{3,4})(?![\\w.])")

private val upi = Regex("(?i)\\bupi://pay\\S+")

private val link = Regex("(?i)\\b(https?://\\S+|www\\.\\S+|[a-z0-9-]+\\.(in|com|ly|io|co|gl)/\\S+)")

fun guardPrefs(ctx: Context) = ctx.getSharedPreferences("guard", Context.MODE_PRIVATE)

@Composable
fun Links(body: String, known: Boolean) {
    val ctx = LocalContext.current
    var pending by remember { mutableStateOf<String?>(null) }
    val open = { url: String ->
        val full = if (url.startsWith("http", ignoreCase = true) || url.startsWith("upi:", ignoreCase = true)) url else "https://$url"
        runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(full))) }
        pending = null
    }
    link.findAll(body).map { it.value.trimEnd('.', ',', ')') }.distinct().forEach { url ->
        TextButton(onClick = { if (!known && guardPrefs(ctx).getBoolean("warn", true)) pending = url else open(url) }) {
            Text("Open link")
        }
    }
    upi.findAll(body).map { it.value.trimEnd('.', ',', ')') }.distinct().forEach { url ->
        TextButton(onClick = { if (!known && guardPrefs(ctx).getBoolean("warn", true)) pending = url else open(url) }) {
            Text("Pay with UPI")
        }
    }
    phone.findAll(body).map { it.value }.distinct().forEach { number ->
        TextButton(onClick = {
            runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))) }
        }) { Text("Call $number") }
    }
    pending?.let { url ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Open this link?") },
            text = { Text("This sender is not in your contacts. The link goes to:\n\n$url") },
            confirmButton = { TextButton(onClick = { open(url) }) { Text("Open") } },
            dismissButton = { TextButton(onClick = { pending = null }) { Text("Cancel") } },
        )
    }
}
