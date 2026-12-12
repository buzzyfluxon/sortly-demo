package com.sortly.app

import com.sortly.app.data.Trash
import com.sortly.app.ui.enter
import com.sortly.app.ui.AppLock
import com.sortly.app.ui.GuardScreen
import com.sortly.app.ui.LocalTheme
import com.sortly.app.ui.Onboarding
import androidx.core.view.WindowCompat
import androidx.compose.foundation.isSystemInDarkTheme
import com.sortly.app.data.ConversationCache
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.ui.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.activity.enableEdgeToEdge
import com.sortly.app.ui.FloatingBar
import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.widget.Toast
import android.os.Looper
import android.provider.Telephony
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.sortly.app.core.Category
import com.sortly.app.core.SpendSummary
import com.sortly.app.core.Transaction
import com.sortly.app.data.BackupManager
import com.sortly.app.data.Conversation
import com.sortly.app.data.ItemIndexer
import com.sortly.app.data.ItemUpdateEntity
import com.sortly.app.data.Message
import com.sortly.app.data.SmsRepository
import com.sortly.app.data.SortlyDatabase
import com.sortly.app.data.buildTodayItems
import com.sortly.app.data.loadTransactions
import com.sortly.app.ui.BackupScreen
import com.sortly.app.ui.CrashScreen
import com.sortly.app.ui.ConversationListScreen
import com.sortly.app.ui.MoneyScreen
import com.sortly.app.ui.NewMessageScreen
import com.sortly.app.ui.SettingsScreen
import com.sortly.app.ui.LocalOpenSettings
import com.sortly.app.ui.RemindersScreen
import com.sortly.app.ui.SetupScreen
import com.sortly.app.ui.SpamScreen
import com.sortly.app.ui.ThreadScreen
import com.sortly.app.ui.TripScreen
import com.sortly.app.ui.calendarIntent
import com.sortly.app.ui.theme.SortlyTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

private val PERMISSIONS = arrayOf(
    Manifest.permission.READ_SMS, Manifest.permission.SEND_SMS, Manifest.permission.RECEIVE_SMS,
    Manifest.permission.READ_CONTACTS, Manifest.permission.READ_PHONE_STATE, Manifest.permission.POST_NOTIFICATIONS,
)

private fun isReady(ctx: Context): Boolean =
    ctx.checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED &&
        ctx.getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_SMS)

private enum class HomeTab { MESSAGES, REMINDERS, MONEY, GUARD, BACKUP }

class MainActivity : ComponentActivity() {
    private var incoming by mutableStateOf<Incoming?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val previousCrash = CrashLog.read(this)
        CrashLog.install(this)
        incoming = incomingFrom(intent)
        setContent {
            val prefs = remember { getSharedPreferences("appearance", MODE_PRIVATE) }
            var chosen by remember { mutableStateOf(if (prefs.contains("dark")) prefs.getBoolean("dark", false) else null) }
            val dark = chosen ?: isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            CompositionLocalProvider(LocalTheme provides (chosen to { value: Boolean? ->
                chosen = value
                if (value == null) prefs.edit().remove("dark").apply() else prefs.edit().putBoolean("dark", value).apply()
            })) { SortlyTheme(dark) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    var crash by remember { mutableStateOf(previousCrash) }
                    val report = crash
                    if (report != null) Box(Modifier.systemBarsPadding()) { CrashScreen(report) { CrashLog.clear(this@MainActivity); crash = null } }
                    else AppLock { App(incoming) { incoming = null } }
                }
            } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        incoming = incomingFrom(intent)
    }

    private fun incomingFrom(i: Intent?): Incoming? {
        val address = i?.data?.takeIf { it.scheme in listOf("sms", "smsto", "mms", "mmsto") }
            ?.schemeSpecificPart?.substringBefore('?').orEmpty()
        val body = i?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        return if (address.isBlank() && body.isBlank()) null else Incoming(address, body)
    }
}

private data class Incoming(val address: String, val body: String)

@Composable
private fun App(incoming: Incoming?, onConsumed: () -> Unit) {
    val ctx = LocalContext.current
    var ready by remember { mutableStateOf(isReady(ctx)) }

    val roleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        ready = isReady(ctx)
    }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val rm = ctx.getSystemService(RoleManager::class.java)
        if (!rm.isRoleHeld(RoleManager.ROLE_SMS)) roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_SMS))
        else ready = isReady(ctx)
    }

    if (!ready) { SetupScreen { permLauncher.launch(PERMISSIONS) }; return }

    val repo = remember { SmsRepository(ctx.applicationContext) }
    val db = remember { SortlyDatabase.get(ctx.applicationContext) }
    val scope = rememberCoroutineScope()
    val reminders by remember { db.reminders().observeAll() }.collectAsState(initial = emptyList())
    val todayItems = remember(reminders) { buildTodayItems(reminders, LocalDate.now()) }
    var tab by remember { mutableStateOf(HomeTab.MESSAGES) }
    val backup = remember { BackupManager(ctx.applicationContext, repo) }
    var folderLabel by remember { mutableStateOf(backup.folderLabel()) }
    var lastBackup by remember { mutableStateOf(backup.lastBackupLabel()) }
    var backupBusy by remember { mutableStateOf(false) }
    var backupStatus by remember { mutableStateOf<String?>(null) }
    var transactions by remember { mutableStateOf<List<Transaction>>(emptyList()) }
    var moneyMonth by remember { mutableStateOf(YearMonth.now()) }
    var tick by remember { mutableIntStateOf(0) }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { tree ->
        if (tree != null) { backup.setFolder(tree); folderLabel = backup.folderLabel() }
    }
    val restorePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { file ->
        if (file != null) {
            backupBusy = true
            backupStatus = null
            scope.launch {
                val result = withContext(Dispatchers.IO) { backup.restore(file) }
                backupStatus = result.fold({ "Restored $it new messages" }, { it.message ?: "Restore failed" })
                backupBusy = false
                tick++
            }
        }
    }
    var composing by remember { mutableStateOf(false) }
    var settingsOpen by remember { mutableStateOf(false) }
    var draftText by remember { mutableStateOf("") }
    var spamOpen by remember { mutableStateOf(false) }
    var tripId by remember { mutableStateOf<Long?>(null) }
    var tripUpdates by remember { mutableStateOf<List<ItemUpdateEntity>>(emptyList()) }
    var conversations by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var open by remember { mutableStateOf<Pair<Long, String>?>(null) }
    var address by remember { mutableStateOf("") }
    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }

    DisposableEffect(Unit) {
        val obs = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) { tick++ }
        }
        ctx.contentResolver.registerContentObserver(Uri.parse("content://sms"), true, obs)
        ctx.contentResolver.registerContentObserver(Uri.parse("content://mms"), true, obs)
        onDispose { ctx.contentResolver.unregisterContentObserver(obs) }
    }
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { ItemIndexer(ctx.applicationContext).indexExistingOnce(repo) } }
    val spam = remember(conversations) { conversations.filter { it.category == Category.SPAM } }
    LaunchedEffect(spam.isEmpty()) { if (spam.isEmpty()) spamOpen = false }
    val cache = remember { ConversationCache(ctx.applicationContext) }
    LaunchedEffect(tick) {
        if (conversations.isEmpty()) conversations = withContext(Dispatchers.IO) { cache.load() }
        conversations = withContext(Dispatchers.IO) { repo.conversations().also(cache::save) }
    }
    LaunchedEffect(tick, tab) {
        if (tab == HomeTab.MONEY) transactions = withContext(Dispatchers.IO) { loadTransactions(repo) }
    }
    LaunchedEffect(tripId, reminders) {
        val id = tripId ?: return@LaunchedEffect
        tripUpdates = withContext(Dispatchers.IO) {
            db.reminders().byId(id)?.let { db.itemUpdates().forItem(it.itemKey) } ?: emptyList()
        }
    }
    LaunchedEffect(open, tick) {
        val o = open ?: return@LaunchedEffect
        messages = withContext(Dispatchers.IO) { repo.markRead(o.first); repo.messages(o.first) }
    }
    LaunchedEffect(incoming) {
        val request = incoming ?: return@LaunchedEffect
        draftText = request.body
        settingsOpen = false
        tripId = null
        val a = request.address
        if (a.isBlank()) { open = null; composing = true; onConsumed(); return@LaunchedEffect }
        composing = false
        val tid = withContext(Dispatchers.IO) { Telephony.Threads.getOrCreateThreadId(ctx, a) }
        address = a; open = tid to a; onConsumed()
    }
    BackHandler(spamOpen) { spamOpen = false }
    BackHandler(open != null) { open = null; draftText = "" }
    BackHandler(composing) { composing = false; draftText = "" }
    BackHandler(settingsOpen) { settingsOpen = false }
    BackHandler(tripId != null) { tripId = null }

    val setup = remember { ctx.getSharedPreferences("setup", android.content.Context.MODE_PRIVATE) }
    var onboarded by remember { mutableStateOf(setup.getBoolean("done", false)) }
    if (!onboarded) {
        Box(Modifier.statusBarsPadding()) {
            Onboarding(conversations) { setup.edit().putBoolean("done", true).apply(); onboarded = true }
        }
        return
    }

    var blocked by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(tick) { blocked = withContext(Dispatchers.IO) { repo.blocked() } }

    val undo = remember { SnackbarHostState() }
    val deleted by Trash.lastDeleted.collectAsState()
    LaunchedEffect(deleted) {
        if (deleted.isEmpty()) return@LaunchedEffect
        val result = undo.showSnackbar("Moved to recycle bin", "Undo", duration = SnackbarDuration.Short)
        if (result == SnackbarResult.ActionPerformed) {
            withContext(Dispatchers.IO) { runCatching { Trash.restore(ctx.applicationContext, deleted) } }
            tick++
        }
        Trash.lastDeleted.value = emptyList()
    }

    val current = open
    val trip = tripId?.let { id -> reminders.firstOrNull { it.id == id } }
    CompositionLocalProvider(LocalOpenSettings provides { settingsOpen = true }) { Column(Modifier.fillMaxSize()) {
        val screen = listOf(tab, open?.first, trip?.id, composing, settingsOpen, spamOpen)
        Box(Modifier.weight(1f).statusBarsPadding().enter(screen)
            .then(if (current != null || trip != null || composing || settingsOpen) Modifier.navigationBarsPadding() else Modifier)) {
            when {
                settingsOpen -> SettingsScreen { settingsOpen = false }
                composing -> NewMessageScreen(onPick = { number, name ->
                    scope.launch {
                        val tid = withContext(Dispatchers.IO) { Telephony.Threads.getOrCreateThreadId(ctx, number) }
                        messages = emptyList()
                        address = number
                        open = tid to name
                        composing = false
                    }
                }, onBack = { composing = false; draftText = "" })
                trip != null -> TripScreen(
                    trip = trip,
                    updates = tripUpdates,
                    onBack = { tripId = null },
                    onAddToCalendar = { calendarIntent(trip)?.let { runCatching { ctx.startActivity(it) } } },
                    onViewSms = {
                        scope.launch {
                            val ref = withContext(Dispatchers.IO) { repo.threadFor(trip.sourceMessageId) }
                            if (ref != null) {
                                address = ref.address
                                open = ref.threadId to ref.name
                                tripId = null
                            }
                        }
                    },
                )
                current != null -> ThreadScreen(current.second, messages, onSend = { text ->
                    scope.launch(Dispatchers.IO) { runCatching { repo.send(address, text) }; tick++ }
                }, onSendMms = { text, file ->
                    scope.launch {
                        val result = withContext(Dispatchers.IO) { repo.sendMms(address, text, file) }
                        result.onFailure { Toast.makeText(ctx, it.message ?: "Could not send MMS", Toast.LENGTH_LONG).show() }
                        tick++
                    }
                }, onBack = { open = null; draftText = "" }, known = current.second != address, initialDraft = draftText, address = address, onForward = { text ->
                    draftText = text
                    open = null
                    composing = true
                })
                spamOpen -> SpamScreen(
                    conversations = spam,
                    onOpen = { c -> address = c.address; open = c.threadId to c.name },
                    onNotSpam = { c -> scope.launch(Dispatchers.IO) { repo.markNotSpam(c.address, c.snippet); tick++ } },
                    onBack = { spamOpen = false },
                )
                tab == HomeTab.REMINDERS -> RemindersScreen(reminders) { tripId = it }
                tab == HomeTab.MONEY -> MoneyScreen(
                    summary = remember(transactions, moneyMonth) { SpendSummary.forMonth(transactions, moneyMonth) },
                    canGoNext = moneyMonth < YearMonth.now(),
                    onPrevious = { moneyMonth = moneyMonth.minusMonths(1) },
                    onNext = { moneyMonth = moneyMonth.plusMonths(1) },
                )
                tab == HomeTab.GUARD -> GuardScreen(spam, { spamOpen = true }, blocked) { a -> scope.launch { withContext(Dispatchers.IO) { repo.unblock(a) }; tick++ } }
                tab == HomeTab.BACKUP -> BackupScreen(
                    folder = folderLabel,
                    lastBackup = lastBackup,
                    busy = backupBusy,
                    status = backupStatus,
                    onPickFolder = { folderPicker.launch(null) },
                    onBackUp = {
                        backupBusy = true
                        backupStatus = null
                        scope.launch {
                            val result = withContext(Dispatchers.IO) { backup.backUp() }
                            backupStatus = result.fold({ "Backed up $it messages" }, { it.message ?: "Backup failed" })
                            lastBackup = backup.lastBackupLabel()
                            backupBusy = false
                        }
                    },
                    onRestore = { restorePicker.launch(arrayOf("*/*")) },
                )
                else -> ConversationListScreen(
                    conversations = conversations,
                    onOpen = { c -> address = c.address; open = c.threadId to c.name },
                    onMove = { c, category -> scope.launch(Dispatchers.IO) { repo.setOverride(c.address, category); tick++ } },
                    onMarkAllRead = { scope.launch(Dispatchers.IO) { repo.markAllRead() } },
                    onReportSpam = { c -> scope.launch(Dispatchers.IO) { repo.setOverride(c.address, Category.SPAM); tick++ } },
                    spamCount = spam.size,
                    onOpenSpam = { spamOpen = true },
                    today = todayItems,
                    onMarkRead = { c -> scope.launch(Dispatchers.IO) { repo.markRead(c.threadId); tick++ } },
                    onDelete = { c -> scope.launch(Dispatchers.IO) { repo.delete(c.threadId); tick++ } },
                )
            }
            SnackbarHost(undo, Modifier.align(Alignment.BottomStart).padding(bottom = 90.dp))
            androidx.compose.animation.AnimatedVisibility(
                visible = tab == HomeTab.MESSAGES && current == null && trip == null && !spamOpen && !composing && !settingsOpen,
                modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
                enter = androidx.compose.animation.scaleIn(),
                exit = androidx.compose.animation.scaleOut(),
            ) {
                ExtendedFloatingActionButton(onClick = { draftText = ""; composing = true },
                    icon = { Icon(Icons.Rounded.Edit, null) }, text = { Text("New chat") })
            }
        }
        if (current == null && trip == null && !composing && !settingsOpen) {
            FloatingBar(
                listOf(Icons.Rounded.ChatBubble to "Messages", Icons.Rounded.Alarm to "Reminders",
                    Icons.Rounded.CurrencyRupee to "Money", Icons.Rounded.VerifiedUser to "Guard",
                    Icons.Rounded.Download to "Backup"),
                tab.ordinal,
            ) { tab = HomeTab.entries[it] }
        }
    } }
}
