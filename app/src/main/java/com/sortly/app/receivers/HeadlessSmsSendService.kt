package com.sortly.app.receivers

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.sortly.app.data.SmsRepository

class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val address = intent?.data?.schemeSpecificPart?.substringBefore('?')
        val text = intent?.getStringExtra(Intent.EXTRA_TEXT)
        if (address.isNullOrBlank() || text.isNullOrBlank()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        Thread {
            runCatching { SmsRepository(applicationContext).send(address, text) }
            stopSelf(startId)
        }.start()
        return START_NOT_STICKY
    }
}
