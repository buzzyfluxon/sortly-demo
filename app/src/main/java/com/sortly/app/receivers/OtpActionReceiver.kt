package com.sortly.app.receivers

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import android.widget.Toast
import androidx.core.app.RemoteInput
import com.sortly.app.Notifier
import com.sortly.app.data.SmsRepository

class OtpActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val id = intent.getIntExtra(Notifier.EXTRA_ID, 0)
        when (intent.action) {
            Notifier.ACTION_COPY -> copy(ctx, intent.getStringExtra(Notifier.EXTRA_CODE) ?: return)
            Notifier.ACTION_READ -> {
                val address = intent.getStringExtra(Notifier.EXTRA_ADDRESS) ?: return
                val pending = goAsync()
                Thread {
                    try { SmsRepository(ctx.applicationContext).markReadByAddress(address) } finally { pending.finish() }
                }.start()
            }
            Notifier.ACTION_REPLY -> {
                reply(ctx, intent, id)
                return
            }
            else -> return
        }
        ctx.getSystemService(NotificationManager::class.java).cancel(id)
    }

    private fun reply(ctx: Context, intent: Intent, id: Int) {
        val address = intent.getStringExtra(Notifier.EXTRA_ADDRESS) ?: return
        val text = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(Notifier.KEY_REPLY)?.toString()?.trim().orEmpty()
        if (text.isEmpty()) return
        val pending = goAsync()
        Thread {
            try {
                val app = ctx.applicationContext
                val repo = SmsRepository(app)
                val sent = runCatching { repo.send(address, text) }.isSuccess
                if (sent) runCatching { repo.markReadByAddress(address) }
                Notifier.showReplyResult(app, id, address, sent)
            } finally { pending.finish() }
        }.start()
    }

    private fun copy(ctx: Context, code: String) {
        val clip = ClipData.newPlainText("OTP", code)
        if (Build.VERSION.SDK_INT >= 33) {
            clip.description.extras = PersistableBundle().apply { putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true) }
        }
        ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(clip)
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(ctx, "Code copied", Toast.LENGTH_SHORT).show()
    }
}
