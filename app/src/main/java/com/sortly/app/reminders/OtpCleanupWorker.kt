package com.sortly.app.reminders

import android.content.Context
import android.provider.Telephony
import androidx.work.*
import com.sortly.app.core.Category
import com.sortly.app.core.Classifier
import com.sortly.app.core.OtpExtractor
import com.sortly.app.data.Trash
import java.util.concurrent.TimeUnit

private fun prefs(ctx: Context) = ctx.getSharedPreferences("otp", Context.MODE_PRIVATE)

fun otpKeepHours(ctx: Context): Int = prefs(ctx).getInt("hours", 0)

fun setOtpKeepHours(ctx: Context, hours: Int) {
    prefs(ctx).edit().putInt("hours", hours).apply()
    val work = WorkManager.getInstance(ctx)
    if (hours == 0) {
        work.cancelUniqueWork("otp-cleanup")
        return
    }
    work.enqueueUniquePeriodicWork("otp-cleanup", ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE,
        PeriodicWorkRequestBuilder<OtpCleanupWorker>(1, TimeUnit.HOURS).build())
}

class OtpCleanupWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {
    override fun doWork(): Result {
        val hours = otpKeepHours(applicationContext)
        if (hours == 0) return Result.success()
        val cutoff = System.currentTimeMillis() - TimeUnit.HOURS.toMillis(hours.toLong())
        val ids = ArrayList<Long>()
        val columns = arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY)
        applicationContext.contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI, columns,
            "date < ?", arrayOf(cutoff.toString()), null)?.use { c ->
            while (c.moveToNext()) {
                val address = c.getString(1).orEmpty()
                val body = c.getString(2).orEmpty()
                if (OtpExtractor.extract(body) != null && Classifier.classify(address, body) == Category.OTP) ids += c.getLong(0)
            }
        }
        ids.chunked(200).forEach {
            Trash.move(applicationContext, "_id IN (${it.joinToString(",")})", null, undoable = false)
        }
        return Result.success()
    }
}
