package com.sortly.app.receivers

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import com.sortly.app.core.MmsNotification
import com.sortly.app.core.MmsPdu
import com.sortly.app.data.MmsFiles
import java.io.File

/** Gets the WAP push that announces an MMS, then asks the system to download it. */
class MmsReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return
        val pdu = intent.getByteArrayExtra("data") ?: return
        val n = MmsPdu.parseNotification(pdu) ?: return
        runCatching { download(ctx.applicationContext, n) }
    }

    private fun download(app: Context, n: MmsNotification) {
        MmsFiles.clean(app)
        val safe = n.transactionId.filter { it.isLetterOrDigit() }.ifEmpty { System.nanoTime().toString() }
        val file = File(MmsFiles.dir(app), "dl_$safe.pdu")
        if (file.exists()) return // this notification is already being downloaded
        file.createNewFile()
        val uri = MmsFiles.uriFor(app, file, write = true)
        val intent = Intent(app, MmsResultReceiver::class.java).setAction(MmsResultReceiver.ACTION_DOWNLOADED)
            .putExtra(MmsResultReceiver.EXTRA_FILE, file.path)
            .putExtra(MmsResultReceiver.EXTRA_TRANSACTION, n.transactionId)
            .putExtra(MmsResultReceiver.EXTRA_FROM, n.from)
            .putExtra(MmsResultReceiver.EXTRA_SIZE, n.size)
        val pi = PendingIntent.getBroadcast(app, (System.nanoTime() and 0x7FFFFFFF).toInt(), intent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val sms = if (Build.VERSION.SDK_INT >= 31) app.getSystemService(SmsManager::class.java)
        else @Suppress("DEPRECATION") SmsManager.getDefault()
        sms.downloadMultimediaMessage(app, n.contentLocation, uri, null, pi)
    }
}
