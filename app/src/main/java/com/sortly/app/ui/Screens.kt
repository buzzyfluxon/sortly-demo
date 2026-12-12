package com.sortly.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.sortly.app.data.SmsRepository
import com.sortly.app.core.OtpExtractor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.ui.*
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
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

private fun unreadIn(list: List<Conversation>, category: Category?): Int =
    list.count { it.unread > 0 && it.category != Category.SPAM && (category == null || it.category == category) }

private fun chipLabel(base: String, unread: Int): String = if (unread > 0) "$base $unread" else base

private fun look(c: Category): Pair<ImageVector, Color> = when (c) {
    Category.PERSONAL -> Icons.Rounded.Person to Color(0xFFCFE3FF)
    Category.OTP -> Icons.Rounded.Password to Color(0xFFE4E0F7)
    Category.TRANSACTIONS -> Icons.Rounded.CurrencyRupee to Color(0xFFBDEBCB)
    Category.BILLS -> Icons.Rounded.Receipt to Color(0xFFFFD98A)
    Category.TRAVEL -> Icons.Rounded.Flight to Color(0xFFFFC2CF)
    Category.DELIVERIES -> Icons.Rounded.LocalShipping to Color(0xFFD9D2FF)
    Category.OFFERS -> Icons.Rounded.LocalOffer to Color(0xFFFFD3B5)
    Category.SPAM -> Icons.Rounded.Shield to Color(0xFFFF9FA3)
}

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
    onMarkRead: (Conversation) -> Unit = {},
    onDelete: (Conversation) -> Unit = {},
) {
    val appContext = LocalContext.current.applicationContext
    val pinStore = LocalContext.current.getSharedPreferences("pins", android.content.Context.MODE_PRIVATE)
    var pins by remember { mutableStateOf(pinStore.getStringSet("ids", emptySet())!!.toSet()) }
    var deleting by remember { mutableStateOf<Conversation?>(null) }
    deleting?.let { target ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this chat?") },
            text = { Text("SMS from ${target.name} move to the recycle bin for 30 days. Photo messages are deleted for good.") },
            confirmButton = { TextButton(onClick = { onDelete(target); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
    var query by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var allCategories by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Category?>(null) }
    var unreadOnly by remember { mutableStateOf(false) }
    var menuFor by remember { mutableStateOf<Long?>(null) }
    var found by remember { mutableStateOf(emptyMap<Long, String>()) }
    LaunchedEffect(query, conversations) {
        found = if (query.length < 2) emptyMap()
            else withContext(Dispatchers.IO) { runCatching { SmsRepository(appContext).search(query) }.getOrDefault(emptyMap()) }
    }
    val c0 = MaterialTheme.colorScheme
    val tabs = remember { Category.entries.filter { it != Category.SPAM } }
    val inbox = conversations.filter { it.category != Category.SPAM }
    val visible = remember(conversations, selected, unreadOnly, query, pins, found) { inbox.filter { c ->
        (selected == null || c.category == selected) &&
            (!unreadOnly || c.unread > 0) &&
            (query.isBlank() || c.name.contains(query, ignoreCase = true) || c.snippet.contains(query, ignoreCase = true) || c.threadId in found)
    }.sortedByDescending { it.threadId.toString() in pins } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Title("Sortly")
                    Text("organize your sms, effortlessly", color = c0.onSurfaceVariant)
                }
                IconButton(onClick = { searching = !searching; query = "" }) { Icon(Icons.Rounded.Search, "Search") }
                SettingsButton()
                IconButton(onClick = onMarkAllRead) { Icon(Icons.Rounded.DoneAll, "Mark all read") }
            }
            androidx.compose.animation.AnimatedVisibility(searching) {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(top = 8.dp),
                    placeholder = { Text("Search messages") }, shape = CircleShape, singleLine = true)
            }
            Card(Modifier.fillMaxWidth().padding(vertical = 16.dp), shape = RoundedCornerShape(28.dp)) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    FlowerBadge(Icons.Rounded.ChatBubble, size = 72.dp)
                    listOf(inbox.size to "chats", unreadIn(conversations, null) to "unread").forEach { (n, label) ->
                        Column(Modifier.weight(1f)) {
                            Text("$n", style = MaterialTheme.typography.headlineLarge)
                            Text(label, color = c0.onSurfaceVariant)
                        }
                    }
                }
            }
            TodayStrip(today)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("All", selected == null && !unreadOnly) { selected = null; unreadOnly = false }
                Pill("Unread", unreadOnly) { unreadOnly = !unreadOnly }
                tabs.forEach { cat -> Pill(chipLabel(cat.label, unreadIn(conversations, cat)), selected == cat) { selected = cat } }
                if (spamCount > 0) Pill("Spam $spamCount", false, onOpenSpam)
            }
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("categories", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                TextButton(onClick = { allCategories = !allCategories }) { Text(if (allCategories) "see less" else "see all") }
            }
            val shownCats = if (allCategories) tabs
                else listOf(Category.TRAVEL, Category.TRANSACTIONS, Category.BILLS, Category.OTP)
            Column(Modifier.animateContentSize()) { shownCats.chunked(2).forEach { pair ->
                Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { cat ->
                        val (icon, color) = look(cat)
                        Card(onClick = { selected = cat }, modifier = Modifier.weight(1f).pressScale(), shape = RoundedCornerShape(24.dp)) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                FlowerBadge(icon, color, 48.dp, Color(0xFF15302D))
                                Column(Modifier.padding(start = 10.dp)) {
                                    Text(cat.label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                    Text("${inbox.count { it.category == cat }} chats", style = MaterialTheme.typography.bodySmall, color = c0.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            }
            Text("recent messages", Modifier.padding(vertical = 10.dp), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        items(visible, key = { it.threadId }, contentType = { "chat" }) { c ->
            val (icon, color) = look(c.category)
            Box(Modifier.animateItem()) { SwipeRow({ onMarkRead(c) }, { deleting = c }) { Card(Modifier.fillMaxWidth().pressScale(), shape = RoundedCornerShape(24.dp)) {
                Box {
                    Row(Modifier.fillMaxWidth()
                        .combinedClickable(onClick = { onOpen(c) }, onLongClick = { menuFor = c.threadId })
                        .padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        FlowerBadge(icon, color, 48.dp, Color(0xFF15302D))
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(if (c.threadId.toString() in pins) "\uD83D\uDCCC ${c.name}" else c.name, style = MaterialTheme.typography.titleMedium, maxLines = 1,
                                fontWeight = if (c.unread > 0) FontWeight.Bold else FontWeight.SemiBold)
                            val saved = draftPrefs(appContext).getString(c.address, null)
                            Text(found[c.threadId] ?: saved?.let { "Draft: $it" } ?: c.snippet, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, color = c0.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(remember(c.date) { DateUtils.getRelativeTimeSpanString(c.date, System.currentTimeMillis(),
                                DateUtils.MINUTE_IN_MILLIS, DateUtils.FORMAT_ABBREV_RELATIVE).toString() },
                                style = MaterialTheme.typography.bodySmall, color = c0.onSurfaceVariant)
                            if (c.unread > 0) Box(Modifier.padding(top = 4.dp).size(10.dp).clip(CircleShape).background(c0.primary))
                        }
                    }
                    DropdownMenu(expanded = menuFor == c.threadId, onDismissRequest = { menuFor = null }) {
                        tabs.forEach { cat ->
                            DropdownMenuItem(text = { Text("Move to ${cat.label}") }, onClick = { onMove(c, cat); menuFor = null })
                        }
                        val id = c.threadId.toString()
                        DropdownMenuItem(text = { Text(if (id in pins) "Unpin" else "Pin to top") }, onClick = {
                            pins = if (id in pins) pins - id else pins + id
                            pinStore.edit().putStringSet("ids", pins).apply()
                            menuFor = null
                        })
                        DropdownMenuItem(text = { Text("Block sender") }, onClick = { onReportSpam(c); menuFor = null })
                    }
                }
            } } }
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
    known: Boolean = false,
    initialDraft: String = "",
    address: String = "",
    onForward: (String) -> Unit = {},
) {
    val drafts = draftPrefs(LocalContext.current)
    var draft by remember(address, initialDraft) {
        mutableStateOf(initialDraft.ifEmpty { drafts.getString(address, "").orEmpty() })
    }
    LaunchedEffect(address, draft) {
        drafts.edit().apply { if (draft.isBlank()) remove(address) else putString(address, draft) }.apply()
    }
    var attachment by remember { mutableStateOf<Uri?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { attachment = it }
    val listState = rememberLazyListState()
    val context = LocalContext.current
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex) }
    Column(Modifier.fillMaxSize().imePadding()) {
        ThreadHeader(title, address, onBack)
        LazyColumn(Modifier.weight(1f).padding(horizontal = 16.dp), state = listState,
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            itemsIndexed(messages, key = { _, it -> it.id }) { index, m ->
                Column(Modifier.animateItem().fillMaxWidth()) {
                val day = DateUtils.formatDateTime(context, m.date, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)
                val previous = messages.getOrNull(index - 1)?.let {
                    DateUtils.formatDateTime(context, it.date, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH)
                }
                if (day != previous) Surface(Modifier.align(Alignment.CenterHorizontally).padding(vertical = 8.dp),
                    shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                    Text(day, Modifier.padding(horizontal = 12.dp, vertical = 4.dp), style = MaterialTheme.typography.labelMedium)
                }
                val code = if (m.outgoing) null else OtpExtractor.extract(m.body)
                if (code != null) Column {
                    MessageActions(m, address, onForward) { OtpCard(code, m.body, DateUtils.formatDateTime(context, m.date, DateUtils.FORMAT_SHOW_TIME)) }
                    Links(m.body, known)
                }
                else
                Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.outgoing) Arrangement.End else Arrangement.Start) {
                    Column(horizontalAlignment = if (m.outgoing) Alignment.End else Alignment.Start) {
                        m.attachments.forEach { a ->
                            Box(Modifier.padding(bottom = 4.dp)) { AttachmentView(a) }
                        }
                        if (m.body.isNotEmpty() || m.attachments.isEmpty()) {
                            MessageActions(m, address, onForward) {
                            Box(Modifier.widthIn(max = 280.dp).animateContentSize().clip(RoundedCornerShape(
                                topStart = 22.dp, topEnd = 22.dp,
                                bottomStart = if (m.outgoing) 22.dp else 6.dp,
                                bottomEnd = if (m.outgoing) 6.dp else 22.dp))
                                .background(if (m.outgoing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(m.body, color = if (m.outgoing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                            }
                            }
                        }
                        if (!m.outgoing) Links(m.body, known)
                        val time = DateUtils.formatDateTime(context, m.date, DateUtils.FORMAT_SHOW_TIME)
                        Text(if (m.failed) "$time - not sent" else if (m.sending) "$time - sending" else if (m.delivered) "$time \u2713\u2713" else if (m.outgoing) "$time \u2713" else time,
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } }
        if (attachment != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Photo attached", Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
                TextButton(onClick = { attachment = null }) { Text("Remove") }
            }
        }
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            }) { Icon(Icons.Rounded.AddPhotoAlternate, "Attach photo") }
            SimButton(address)
            OutlinedTextField(draft, { draft = it }, Modifier.weight(1f), placeholder = { Text("Message") },
                shape = RoundedCornerShape(24.dp), maxLines = 4)
            Spacer(Modifier.width(8.dp))
            val pop by animateFloatAsState(if (draft.isBlank() && attachment == null) 0.85f else 1f,
                spring(dampingRatio = 0.4f), label = "send")
            FilledIconButton(modifier = Modifier.size(52.dp).graphicsLayer { scaleX = pop; scaleY = pop }, onClick = {
                val a = attachment
                if (a != null) { onSendMms(draft.trim(), a); attachment = null; draft = "" }
                else if (draft.isNotBlank()) { onSend(draft.trim()); draft = "" }
            }) { Icon(Icons.AutoMirrored.Rounded.Send, "Send") }
        }
    }
}
