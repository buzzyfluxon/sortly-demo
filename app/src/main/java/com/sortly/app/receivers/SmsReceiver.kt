package com.sortly.app.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.sortly.app.Notifier
import com.sortly.app.core.Category
import com.sortly.app.core.Classifier
import com.sortly.app.core.OtpExtractor
import com.sortly.app.data.ItemIndexer
import com.sortly.app.data.SmsRepository

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_DELIVER_ACTION) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        val bySender = LinkedHashMap<String, StringBuilder>()
        for (p in parts) bySender.getOrPut(p.originatingAddress ?: "Unknown") { StringBuilder() }.append(p.messageBody ?: "")
        val pending = goAsync()
        Thread {
            try {
                val app = ctx.applicationContext
                val repo = SmsRepository(app)
                for ((sender, builder) in bySender) {
                    val body = builder.toString()
                    val now = System.currentTimeMillis()
                    val messageId = repo.storeIncoming(sender, body, now)
                    runCatching { ItemIndexer(app).indexMessage(messageId, sender, body, now) }
                    if (repo.categorize(sender, body) == Category.SPAM) continue
                    val code = OtpExtractor.extract(body)
                    if (code != null && Classifier.classify(sender, body) == Category.OTP) {
                        Notifier.showOtp(app, sender, code, body)
                    } else {
                        Notifier.show(app, sender, body)
                    }
                }
            } finally { pending.finish() }
        }.start()
    }
}
