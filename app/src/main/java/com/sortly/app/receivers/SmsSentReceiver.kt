package com.sortly.app.receivers

import android.telephony.SmsMessage
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsSentReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val uri = intent.data ?: return
        if (intent.action == ACTION_DELIVERED) {
            val pdu = intent.getByteArrayExtra("pdu") ?: return
            val report = SmsMessage.createFromPdu(pdu, intent.getStringExtra("format")) ?: return
            if (report.status != 0) return
            val done = ContentValues().apply { put(Telephony.Sms.STATUS, Telephony.Sms.STATUS_COMPLETE) }
            ctx.contentResolver.update(uri, done, null, null)
            return
        }
        val ok = resultCode == Activity.RESULT_OK
        if (ok && !intent.getBooleanExtra(EXTRA_LAST, true)) return
        val type = if (ok) Telephony.Sms.MESSAGE_TYPE_SENT else Telephony.Sms.MESSAGE_TYPE_FAILED
        val values = ContentValues().apply { put(Telephony.Sms.TYPE, type) }
        val selection = if (ok) "${Telephony.Sms.TYPE} != ${Telephony.Sms.MESSAGE_TYPE_FAILED}" else null
        ctx.contentResolver.update(uri, values, selection, null)
    }

    companion object {
        const val ACTION_DELIVERED = "com.sortly.app.DELIVERED"
        const val EXTRA_LAST = "last"
    }
}
