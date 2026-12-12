package com.sortly.app.ui

import android.text.format.DateUtils
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sortly.app.data.Trash
import com.sortly.app.data.Trashed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun TrashScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf(emptyList<Trashed>()) }
    var version by remember { mutableIntStateOf(0) }
    LaunchedEffect(version) { items = withContext(Dispatchers.IO) { Trash.all(app) } }
    fun change(block: () -> Unit) {
        scope.launch {
            withContext(Dispatchers.IO) { runCatching(block) }
            version++
        }
    }
    Column(Modifier.fillMaxSize()) {
        BackHeader("Recycle bin", onBack)
        if (items.isEmpty()) EmptyState(Icons.Rounded.Delete, "Bin is empty", "Deleted SMS stay here for 30 days.")
        LazyColumn(Modifier.weight(1f)) {
            items(items, key = { it.key }) { item ->
                Card(Modifier.animateItem().fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("${item.address} \u00B7 ${DateUtils.getRelativeTimeSpanString(item.date)}",
                            style = MaterialTheme.typography.labelLarge)
                        Text(item.body, maxLines = 3)
                        Row {
                            TextButton(onClick = { change { Trash.restore(app, listOf(item.key)) } }) { Text("Restore") }
                            TextButton(onClick = { change { Trash.remove(app, listOf(item.key)) } }) { Text("Delete forever") }
                        }
                    }
                }
            }
        }
    }
}
