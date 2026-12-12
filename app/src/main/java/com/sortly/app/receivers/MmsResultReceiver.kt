package com.sortly.app.receivers

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Telephony
import com.sortly.app.Notifier
import com.sortly.app.core.Category
import com.sortly.app.core.MmsPdu
import com.sortly.app.data.MmsStore
import com.sortly.app.data.SmsRepository
import java.io.File

/** Receives the system's answer after an MMS download or send finishes. */
class MmsResultReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val app = ctx.applicationContext
        val code = resultCode
        val file = intent.getStringExtra(EXTRA_FILE)?.let(::File)
        val pending = goAsync()
        Thread {
            try {
                when (intent.action) {
                    ACTION_DOWNLOADED -> onDownloaded(app, code, file, intent)
                    ACTION_SENT -> onSent(app, code, file, intent)
                }
            } finally {
                runCatching { file?.delete() }
                pending.finish()
            }
        }.start()
    }

    private fun onDownloaded(app: Context, code: Int, file: File?, intent: Intent) {
        if (code != Activity.RESULT_OK || file == null || !file.exists()) return
        val msg = MmsPdu.parseMessage(file.readBytes()) ?: return
        val size = intent.getLongExtra(EXTRA_SIZE, file.length())
        val stored = MmsStore(app).storeIncoming(msg, intent.getStringExtra(EXTRA_FROM), size,
            intent.getStringExtra(EXTRA_TRANSACTION)) ?: return
        val (_, sender) = stored
        val text = msg.text
        if (text.isNotBlank() && SmsRepository(app).categorize(sender, text) == Category.SPAM) return
        val preview = text.ifBlank {
            when {
                msg.media.any { it.contentType.startsWith("image/") } -> "Photo"
                msg.media.any { it.contentType.startsWith("video/") } -> "Video"
                else -> "Multimedia message"
            }
        }
        Notifier.show(app, sender, preview)
    }

    private fun onSent(app: Context, code: Int, @Suppress("UNUSED_PARAMETER") file: File?, intent: Intent) {
        val uri = intent.getStringExtra(EXTRA_MESSAGE_URI)?.let(Uri::parse) ?: return
        val box = if (code == Activity.RESULT_OK) Telephony.Mms.MESSAGE_BOX_SENT else 5
        MmsStore(app).setBox(uri, box)
    }

    companion object {
        const val ACTION_DOWNLOADED = "com.sortly.app.MMS_DOWNLOADED"
        const val ACTION_SENT = "com.sortly.app.MMS_SENT"
        const val EXTRA_FILE = "file"
        const val EXTRA_TRANSACTION = "transaction"
        const val EXTRA_FROM = "from"
        const val EXTRA_SIZE = "size"
        const val EXTRA_MESSAGE_URI = "message_uri"
    }
}
