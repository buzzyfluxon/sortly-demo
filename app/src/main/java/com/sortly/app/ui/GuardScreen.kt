package com.sortly.app.ui

import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sortly.app.data.Conversation
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

@Composable
fun GuardScreen(spam: List<Conversation>, onOpenSpam: () -> Unit, blocked: List<String>, onUnblock: (String) -> Unit) {
    val prefs = guardPrefs(LocalContext.current)
    var warn by remember { mutableStateOf(prefs.getBoolean("warn", true)) }
    val caught = spam.count {
        YearMonth.from(Instant.ofEpochMilli(it.date).atZone(ZoneId.systemDefault())) == YearMonth.now()
    }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Title("Guard")
        Text("Scam checks run on this phone", color = muted)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                FlowerBadge(Icons.Rounded.VerifiedUser, size = 88.dp)
                Column(Modifier.padding(start = 20.dp)) {
                    Text("$caught", style = MaterialTheme.typography.displayLarge)
                    Text("suspicious senders this month", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        WideButton("Open spam folder (${spam.size})", Icons.Rounded.Folder, onOpenSpam, spam.isNotEmpty())
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Warn before opening links", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(warn, { warn = it; prefs.edit().putBoolean("warn", it).apply() })
        }
        Text("Blocked senders", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (blocked.isEmpty()) Text("No one. Long press a chat to block it.", color = muted)
        blocked.forEach { address ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(address, Modifier.weight(1f))
                TextButton(onClick = { onUnblock(address) }) { Text("Unblock") }
            }
        }
        Text("Stay safe", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Tip(Icons.Rounded.Password, "Never share an OTP", "Banks and delivery agents should not ask for it in a call or chat.")
        Tip(Icons.Rounded.Link, "Check links first", "Don't open links from numbers you don't know.")
        Tip(Icons.Rounded.Block, "Ignore urgent threats", "Confirm KYC or bill warnings in the official app.")
    }
}

@Composable
private fun Tip(icon: ImageVector, title: String, detail: String) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            FlowerBadge(icon, size = 48.dp)
            Column(Modifier.padding(start = 14.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
