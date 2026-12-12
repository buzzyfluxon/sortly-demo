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
import com.sortly.app.core.Category
import com.sortly.app.data.Conversation

@Composable
fun StepDots(step: Int) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
        repeat(3) {
            Box(Modifier.size(if (it == step) 28.dp else 8.dp, 8.dp).clip(CircleShape)
                .background(if (it == step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant))
        }
    }
}

@Composable
fun Onboarding(conversations: List<Conversation>, onDone: () -> Unit) {
    var battery by remember { mutableStateOf(false) }
    val ctx = LocalContext.current
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxSize().navigationBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        StepDots(if (battery) 2 else 1)
        Spacer(Modifier.weight(1f))
        FlowerBadge(if (battery) Icons.Rounded.BatteryFull else Icons.Rounded.DoneAll, size = 112.dp)
        Title(if (battery) "Never miss a text" else "All sorted")
        if (battery) {
            Text("Battery saver can delay messages. Allow Sortly to run without restrictions.", color = muted)
        } else {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(Category.PERSONAL, Category.OTP, Category.TRANSACTIONS, Category.BILLS, Category.OFFERS).forEach { cat ->
                        Row {
                            Text(cat.label, Modifier.weight(1f))
                            Text("${conversations.count { it.category == cat }}", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        WideButton(if (battery) "Open battery settings" else "Continue", Icons.Rounded.ChevronRight, {
            if (battery) ctx.openSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) else battery = true
        }, true, true)
        if (battery) TextButton(onClick = onDone) { Text("Done") }
    }
}
