package com.sortly.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.sortly.app.core.OtpDisplay
import com.sortly.app.receivers.OtpActionReceiver

object Notifier {
    const val ACTION_COPY = "com.sortly.app.COPY_CODE"
    const val ACTION_READ = "com.sortly.app.MARK_READ"
    const val EXTRA_CODE = "code"
    const val EXTRA_ADDRESS = "address"
    const val EXTRA_ID = "notification_id"

    private const val CHANNEL_MESSAGES = "messages"
    private const val CHANNEL_OTP = "otp"
    private const val CHANNEL_REMINDERS = "reminders"
    private const val REMINDER_ID_BASE = 1_000_000
    private const val OTP_TIMEOUT_MS = 10 * 60 * 1000L

    private fun manager(ctx: Context): NotificationManager? {
        if (Build.VERSION.SDK_INT >= 33 &&
            ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return null
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= 26) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL_MESSAGES, "Messages", NotificationManager.IMPORTANCE_HIGH))
            nm.createNotificationChannel(NotificationChannel(CHANNEL_OTP, "OTP", NotificationManager.IMPORTANCE_HIGH))
            nm.createNotificationChannel(NotificationChannel(CHANNEL_REMINDERS, "Reminders", NotificationManager.IMPORTANCE_DEFAULT))
        }
        return nm
    }

    private fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private fun action(ctx: Context, name: String, id: Int, requestCode: Int, code: String?, address: String): PendingIntent {
        val intent = Intent(ctx, OtpActionReceiver::class.java).setAction(name)
            .putExtra(EXTRA_ID, id).putExtra(EXTRA_ADDRESS, address)
        if (code != null) intent.putExtra(EXTRA_CODE, code)
        return PendingIntent.getBroadcast(ctx, requestCode, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    fun show(ctx: Context, sender: String, body: String) {
        val nm = manager(ctx) ?: return
        val n = NotificationCompat.Builder(ctx, CHANNEL_MESSAGES)
            .setSmallIcon(android.R.drawable.sym_action_email)
            .setContentTitle(sender).setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(openApp(ctx)).setAutoCancel(true).build()
        nm.notify(sender.hashCode(), n)
    }

    fun showOtp(ctx: Context, sender: String, code: String, body: String) {
        val nm = manager(ctx) ?: return
        val id = sender.hashCode()
        val hidden = NotificationCompat.Builder(ctx, CHANNEL_OTP)
            .setSmallIcon(android.R.drawable.sym_action_email)
            .setContentTitle("New verification code").build()
        val n = NotificationCompat.Builder(ctx, CHANNEL_OTP)
            .setSmallIcon(android.R.drawable.sym_action_email)
            .setSubText(sender)
            .setContentTitle(OtpDisplay.format(code))
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(hidden)
            .setTimeoutAfter(OTP_TIMEOUT_MS)
            .setContentIntent(openApp(ctx)).setAutoCancel(true)
            .addAction(0, "Copy code", action(ctx, ACTION_COPY, id, id * 2, code, sender))
            .addAction(0, "Mark read", action(ctx, ACTION_READ, id, id * 2 + 1, null, sender))
            .build()
        nm.notify(id, n)
    }

    fun showReminder(ctx: Context, itemId: Long, title: String, text: String) {
        val nm = manager(ctx) ?: return
        val n = NotificationCompat.Builder(ctx, CHANNEL_REMINDERS)
            .setSmallIcon(android.R.drawable.sym_action_email)
            .setContentTitle(title).setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openApp(ctx)).setAutoCancel(true).build()
        nm.notify(REMINDER_ID_BASE + itemId.toInt(), n)
    }
}
