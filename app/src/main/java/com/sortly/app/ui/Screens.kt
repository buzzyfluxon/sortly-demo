package com.sortly.app.ui

import android.text.format.DateUtils
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sortly.app.core.Category
import com.sortly.app.data.Conversation
import com.sortly.app.data.Message
import com.sortly.app.data.TodayItem

@Composable
fun SetupScreen(onStart: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), verticalArrangement = Arrangement.Center) {
        Text("Sortly", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(8.dp))
        Text("To sort your messages, Sortly needs to be your default SMS app and read your texts. " +
            "Everything stays on this phone.", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onStart) { Text("Get started") }
    }
}

private fun unreadIn(list: List<Conversation>, category: Category?): Int =
    list.count { it.unread > 0 && it.category != Category.SPAM && (category == null || it.category == category) }

private fun chipLabel(base: String, unread: Int): String = if (unread > 0) "$base $unread" else base

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConversationListScreen(
    conversations: List<Conversation>,
    onOpen: (Conversation) -> Unit,
    onMove: (Conversation, Category) -> Unit,
    onMarkAllRead: () -> Unit,
    onReportSpam: (Conversation) -> Unit,
    spamCount: Int,
    onOpenSpam: () -> Unit,
    today: List<TodayItem> = emptyList(),
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf<Category?>(null) }
    var unreadOnly by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<Long?>(null) }
    val tabs = remember { Category.entries.filter { it != Category.SPAM } }
    val visible = conversations.filter { c ->
        c.category != Category.SPAM &&
            (selected == null || c.category == selected) &&
            (!unreadOnly || c.unread > 0) &&
            (query.isBlank() || c.name.contains(query, ignoreCase = true) || c.snippet.contains(query, ignoreCase = true))
    }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            placeholder = { Text("Search messages") }, shape = RoundedCornerShape(28.dp), singleLine = true,
        )
        TodayStrip(today)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = selected == null, onClick = { selected = null },
                label = { Text(chipLabel("All", unreadIn(conversations, null))) })
            tabs.forEach { cat ->
                FilterChip(selected = selected == cat, onClick = { selected = cat },
                    label = { Text(chipLabel(cat.label, unreadIn(conversations, cat))) })
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            FilterChip(selected = unreadOnly, onClick = { unreadOnly = !unreadOnly }, label = { Text("Unread") })
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (spamCount > 0) TextButton(onClick = onOpenSpam) { Text("Spam $spamCount") }
                TextButton(onClick = onMarkAllRead) { Text("Mark all read") }
            }
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(visible, key = { it.threadId }) { c ->
                Box {
                    Row(Modifier.fillMaxWidth()
                        .combinedClickable(onClick = { onOpen(c) }, onLongClick = { menuFor = c.threadId })
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center) {
                            Text(c.name.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "#",
                                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.name, style = MaterialTheme.typography.titleMedium, maxLines = 1,
                                fontWeight = if (c.unread > 0) FontWeight.Bold else FontWeight.SemiBold)
                            Text(c.snippet, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(DateUtils.getRelativeTimeSpanString(c.date, System.currentTimeMillis(),
                                DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString(),
                                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (c.unread > 0) Box(Modifier.padding(top = 4.dp).size(10.dp).clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary))
                        }
                    }
                    DropdownMenu(expanded = menuFor == c.threadId, onDismissRequest = { menuFor = null }) {
                        tabs.forEach { cat ->
                            DropdownMenuItem(text = { Text("Move to ${cat.label}") },
                                onClick = { onMove(c, cat); menuFor = null })
                        }
                        DropdownMenuItem(text = { Text("Report spam") },
                            onClick = { onReportSpam(c); menuFor = null })
                    }
                }
            }
        }
    }
}

@Composable
fun ThreadScreen(
    title: String,
    messages: List<Message>,
    onSend: (String) -> Unit,
    onSendMms: (String, Uri) -> Unit,
    onBack: () -> Unit,
) {
    var draft by remember { mutableStateOf("") }
    var attachment by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { attachment = it }
    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex) }
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back") }
            Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        }
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), state = listState,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(messages, key = { i, m -> "$i:${m.id}" }) { _, m ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.outgoing) Arrangement.End else Arrangement.Start) {
                    Column(horizontalAlignment = if (m.outgoing) Alignment.End else Alignment.Start) {
                        m.attachments.forEach { a ->
                            Box(Modifier.padding(bottom = 4.dp)) { AttachmentView(a) }
                        }
                        if (m.body.isNotEmpty() || m.attachments.isEmpty()) {
                            Box(Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(20.dp))
                                .background(if (m.outgoing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(m.body, color = if (m.outgoing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        val time = DateUtils.formatDateTime(null, m.date, DateUtils.FORMAT_SHOW_TIME)
                        Text(if (m.failed) "$time - not sent" else if (m.sending) "$time - sending" else time,
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        if (attachment != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Photo attached", Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = { attachment = null }) { Text("Remove") }
            }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) { Text("+") }
            OutlinedTextField(draft, { draft = it }, Modifier.weight(1f), placeholder = { Text("Message") },
                shape = RoundedCornerShape(24.dp), maxLines = 4)
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                val a = attachment
                if (a != null) { onSendMms(draft.trim(), a); attachment = null; draft = "" }
                else if (draft.isNotBlank()) { onSend(draft.trim()); draft = "" }
            }) { Text("Send") }
        }
    }
}
