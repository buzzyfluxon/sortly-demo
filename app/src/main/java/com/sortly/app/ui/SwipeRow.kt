package com.sortly.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SwipeRow(onRead: () -> Unit, onDelete: () -> Unit, content: @Composable () -> Unit) {
    val state = rememberSwipeToDismissBoxState(confirmValueChange = {
        if (it == SwipeToDismissBoxValue.StartToEnd) onRead()
        if (it == SwipeToDismissBoxValue.EndToStart) onDelete()
        false
    })
    SwipeToDismissBox(
        state = state,
        modifier = Modifier.padding(bottom = 8.dp),
        backgroundContent = {
            val delete = state.dismissDirection == SwipeToDismissBoxValue.EndToStart
            Box(Modifier.fillMaxSize().padding(horizontal = 24.dp),
                contentAlignment = if (delete) Alignment.CenterEnd else Alignment.CenterStart) {
                if (state.dismissDirection != SwipeToDismissBoxValue.Settled) {
                    Icon(if (delete) Icons.Rounded.Delete else Icons.Rounded.DoneAll, if (delete) "Delete" else "Mark read",
                        tint = if (delete) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                }
            }
        },
    ) { content() }
}
