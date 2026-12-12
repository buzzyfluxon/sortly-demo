package com.sortly.app.ui

import android.content.Context
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun contacts(ctx: Context): List<Pair<String, String>> = runCatching {
    ctx.contentResolver.query(Phone.CONTENT_URI, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, Phone.DISPLAY_NAME)
        ?.use { c ->
            buildList { while (c.moveToNext()) add((c.getString(0) ?: "") to (c.getString(1) ?: "")) }
        }.orEmpty().distinctBy { it.second.filter(Char::isDigit).takeLast(10) }
}.getOrDefault(emptyList())

@Composable
fun NewMessageScreen(onPick: (String, String) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    var all by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    LaunchedEffect(Unit) { all = withContext(Dispatchers.IO) { contacts(ctx) } }
    val typed = query.trim()
    val shown = all.filter { it.first.contains(typed, ignoreCase = true) || it.second.contains(typed) }
    val number = typed.length >= 3 && typed.all { it.isDigit() || it in "+ -" }
    Column(Modifier.fillMaxSize().imePadding()) {
        BackHeader("New message", onBack)
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            placeholder = { Text("Name or number") }, shape = CircleShape, singleLine = true)
        LazyColumn(Modifier.weight(1f)) {
            if (number) item {
                ListItem(headlineContent = { Text("Send to $typed") }, modifier = Modifier.clickable { onPick(typed, typed) })
            }
            items(shown) { (name, phone) ->
                ListItem(headlineContent = { Text(name) }, supportingContent = { Text(phone) },
                    modifier = Modifier.clickable { onPick(phone, name) })
            }
        }
    }
}
