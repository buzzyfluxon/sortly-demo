package com.sortly.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telephony.SubscriptionManager
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.sortly.app.data.Message
import com.sortly.app.data.SimChoice
import com.sortly.app.data.SmsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

fun draftPrefs(ctx: Context) = ctx.getSharedPreferences("drafts", Context.MODE_PRIVATE)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageActions(message: Message, address: String, onForward: (String) -> Unit, content: @Composable () -> Unit) {
    val app = LocalContext.current.applicationContext
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    Box(Modifier.combinedClickable(onClick = { if (message.failed) open = true }, onLongClick = { open = true })) {
        content()
        DropdownMenu(open, { open = false }) {
            fun done() { open = false }
            if (message.failed && message.id > 0) DropdownMenuItem({ Text("Retry") }, {
                scope.launch(Dispatchers.IO) {
                    val repo = SmsRepository(app)
                    if (runCatching { repo.send(address, message.body) }.isSuccess) repo.deleteMessage(message.id, keep = false)
                }
                done()
            })
            if (message.body.isNotEmpty()) {
                DropdownMenuItem({ Text("Copy") }, { clipboard.setText(AnnotatedString(message.body)); done() })
                DropdownMenuItem({ Text("Forward") }, { onForward(message.body); done() })
            }
            DropdownMenuItem({ Text("Delete") }, {
                scope.launch(Dispatchers.IO) { runCatching { SmsRepository(app).deleteMessage(message.id) } }
                done()
            })
        }
    }
}

@Composable
fun ThreadHeader(title: String, address: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f)) { BackHeader(title, onBack) }
        if (address.length > 6 && address.none { it.isLetter() }) {
            IconButton(onClick = {
                runCatching { ctx.startActivity(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", address, null))) }
            }, modifier = Modifier.padding(end = 8.dp)) { Icon(Icons.Rounded.Call, "Call") }
        }
    }
}

@Composable
fun SimButton(address: String) {
    val ctx = LocalContext.current
    val sims = remember { SimChoice.active(ctx) }
    if (sims.size < 2) return
    var chosen by remember(address) {
        mutableIntStateOf(SimChoice.get(ctx, address) ?: SubscriptionManager.getDefaultSmsSubscriptionId())
    }
    TextButton(onClick = {
        chosen = sims[(sims.indexOf(chosen) + 1) % sims.size]
        SimChoice.set(ctx, address, chosen)
    }) { Text("SIM ${sims.indexOf(chosen).coerceAtLeast(0) + 1}") }
}
