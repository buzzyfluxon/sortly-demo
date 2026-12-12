package com.sortly.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.sortly.app.data.Attachment
import com.sortly.app.data.MmsFiles
import com.sortly.app.data.MmsMedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun AttachmentView(a: Attachment) {
    val ctx = LocalContext.current
    val open = Modifier.clickable { openAttachment(ctx, a) }
    if (a.isImage) {
        val bmp by produceState<ImageBitmap?>(null, a.uri) {
            value = withContext(Dispatchers.IO) { MmsMedia.decodeSampled(ctx, a.uri, 720)?.asImageBitmap() }
        }
        bmp?.let {
            Image(it, contentDescription = "Photo", contentScale = ContentScale.Fit,
                modifier = open.widthIn(max = 240.dp).clip(RoundedCornerShape(14.dp)))
        } ?: Text("Loading photo...", color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Text(if (a.mime.startsWith("video/")) "Video - tap to open" else "Attachment - tap to open",
            modifier = open, color = MaterialTheme.colorScheme.primary)
    }
}

/** The MMS provider is private to us, so hand other apps a copy through our FileProvider. */
private fun openAttachment(ctx: Context, a: Attachment) {
    runCatching {
        val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(a.mime) ?: "bin"
        val copy = File(MmsFiles.dir(ctx), "view_${a.partId}.$ext")
        ctx.contentResolver.openInputStream(a.uri)?.use { input -> copy.outputStream().use { input.copyTo(it) } }
        val uri: Uri = FileProvider.getUriForFile(ctx, MmsFiles.authority(ctx), copy)
        ctx.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, a.mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
