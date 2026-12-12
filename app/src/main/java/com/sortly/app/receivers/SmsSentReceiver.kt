package com.sortly.app.receivers

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val uri = intent.data ?: return
        val ok = resultCode == Activity.RESULT_OK
        if (ok && !intent.getBooleanExtra(EXTRA_LAST, true)) return
        val type = if (ok) Telephony.Sms.MESSAGE_TYPE_SENT else Telephony.Sms.MESSAGE_TYPE_FAILED
        val values = ContentValues().apply { put(Telephony.Sms.TYPE, type) }
        val selection = if (ok) "${Telephony.Sms.TYPE} != ${Telephony.Sms.MESSAGE_TYPE_FAILED}" else null
        ctx.contentResolver.update(uri, values, selection, null)
    }

    companion object {
        const val EXTRA_LAST = "last"
    }
}
