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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.unit.sp

@Composable
fun OtpCard(code: String, body: String, time: String) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    val minutes = Regex("(?i)valid\\D{0,20}?(\\d{1,3})\\s*min").find(body)?.groupValues?.get(1)
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp)) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(listOfNotNull("OTP", time, minutes?.let { "valid for $it min" }).joinToString(", "), color = muted)
            Text(code, fontSize = 44.sp, lineHeight = 52.sp, letterSpacing = 6.sp, fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary)
            Button(onClick = { clipboard.setText(AnnotatedString(code)); copied = true }, modifier = Modifier.pressScale()) {
                Icon(Icons.Rounded.ContentCopy, null)
                Text(if (copied) "Copied" else "Copy code", Modifier.padding(start = 8.dp))
            }
            Text(body, style = MaterialTheme.typography.bodySmall, color = muted)
        }
    }
}
