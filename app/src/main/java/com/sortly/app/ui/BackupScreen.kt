package com.sortly.app.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.Alignment
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun BackupScreen(
    folder: String?,
    lastBackup: String?,
    busy: Boolean,
    status: String?,
    onPickFolder: () -> Unit,
    onBackUp: () -> Unit,
    onRestore: () -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Title("Backup")
        Text(
            "Your texts are saved as one file in a folder you choose. Nothing leaves this phone unless that folder syncs elsewhere.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
            Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                FlowerBadge(Icons.Rounded.Folder, size = 80.dp)
                Column(Modifier.padding(start = 20.dp)) {
                    Text("Folder", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(folder ?: "Not chosen yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(12.dp))
                    Text("Last backup", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(lastBackup ?: "Never", style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        WideButton(if (folder == null) "Choose folder" else "Change folder", Icons.Rounded.Folder, onPickFolder, !busy, folder == null)
        WideButton(if (busy) "Working..." else "Back up now", Icons.Rounded.Sync, onBackUp, !busy && folder != null, folder != null)
        WideButton("Restore from a backup file", Icons.Rounded.History, onRestore, !busy)
        if (status != null) Text(status, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        EmptyState(Icons.Rounded.CloudUpload, "Keep your messages safe", "Back up whenever you want.")
    }
}
