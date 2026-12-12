package com.sortly.app

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.RemoteViews
import androidx.core.app.RemoteInput
import android.os.Build
import androidx.core.app.NotificationCompat
import com.sortly.app.core.OtpDisplay
import com.sortly.app.receivers.OtpActionReceiver

object Notifier {
    const val ACTION_COPY = "com.sortly.app.COPY_CODE"
    const val ACTION_READ = "com.sortly.app.MARK_READ"
    const val ACTION_REPLY = "com.sortly.app.REPLY"
    const val KEY_REPLY = "reply"
    const val EXTRA_CODE = "code"
    const val EXTRA_ADDRESS = "address"
    const val EXTRA_ID = "notification_id"

    private const val CHANNEL_MESSAGES = "messages"
    private const val CHANNEL_OTP = "otp"
    private const val CHANNEL_REMINDERS = "reminders"
    private const val REMINDER_ID_BASE = 1_000_000
    private const val OTP_TIMEOUT_MS = 10 * 60 * 1000L

    private const val REPLY_TIMEOUT_MS = 3000L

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

    private fun openChat(ctx: Context, address: String): PendingIntent = PendingIntent.getActivity(
        ctx, address.hashCode(),
        Intent(ctx, MainActivity::class.java)
            .setData(Uri.fromParts("smsto", address, null))
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

    private fun action(
        ctx: Context, name: String, id: Int, code: String?, address: String,
        flag: Int = PendingIntent.FLAG_IMMUTABLE,
    ): PendingIntent {
        val intent = Intent(ctx, OtpActionReceiver::class.java).setAction(name)
            .putExtra(EXTRA_ID, id).putExtra(EXTRA_ADDRESS, address)
        if (code != null) intent.putExtra(EXTRA_CODE, code)
        return PendingIntent.getBroadcast(ctx, id, intent, flag or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun replyAction(ctx: Context, id: Int, address: String): NotificationCompat.Action {
        val flag = if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0
        return NotificationCompat.Action.Builder(0, "Reply", action(ctx, ACTION_REPLY, id, null, address, flag))
            .addRemoteInput(RemoteInput.Builder(KEY_REPLY).setLabel("Message").build())
            .build()
    }

    fun show(ctx: Context, sender: String, body: String) {
        val nm = manager(ctx) ?: return
        val id = sender.hashCode()
        val builder = NotificationCompat.Builder(ctx, CHANNEL_MESSAGES)
            .setSmallIcon(android.R.drawable.sym_action_email)
            .setContentTitle(sender).setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(openChat(ctx, sender)).setAutoCancel(true)
        if (sender.none { it.isLetter() }) builder.addAction(replyAction(ctx, id, sender))
        builder.addAction(0, "Mark as read", action(ctx, ACTION_READ, id, null, sender))
        nm.notify(id, builder.build())
    }

    fun showReplyResult(ctx: Context, id: Int, address: String, sent: Boolean) {
        val nm = manager(ctx) ?: return
        val builder = NotificationCompat.Builder(ctx, CHANNEL_MESSAGES)
            .setSmallIcon(android.R.drawable.sym_action_email)
            .setContentTitle(address)
            .setContentText(if (sent) "Reply sent" else "Reply not sent. Tap to open the chat.")
            .setContentIntent(openChat(ctx, address)).setAutoCancel(true)
            .setOnlyAlertOnce(true)
        if (sent) builder.setTimeoutAfter(REPLY_TIMEOUT_MS)
        nm.notify(id, builder.build())
    }

    private fun otpView(ctx: Context, layout: Int, code: String, copy: PendingIntent): RemoteViews =
        RemoteViews(ctx.packageName, layout).apply {
            setTextViewText(R.id.otp_code, OtpDisplay.format(code))
            setOnClickPendingIntent(R.id.otp_copy, copy)
        }

    fun showOtp(ctx: Context, sender: String, code: String, body: String) {
        val nm = manager(ctx) ?: return
        val id = sender.hashCode()
        val hidden = NotificationCompat.Builder(ctx, CHANNEL_OTP)
            .setSmallIcon(android.R.drawable.sym_action_email)
            .setContentTitle("New verification code").build()
        val copy = action(ctx, ACTION_COPY, id, code, sender)
        val small = otpView(ctx, R.layout.notification_otp, code, copy)
        val big = otpView(ctx, R.layout.notification_otp_big, code, copy)
        big.setTextViewText(R.id.otp_body, body)
        val n = NotificationCompat.Builder(ctx, CHANNEL_OTP)
            .setSmallIcon(android.R.drawable.sym_action_email)
            .setSubText(sender)
            .setContentTitle(OtpDisplay.format(code))
            .setContentText(body)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(small)
            .setCustomHeadsUpContentView(small)
            .setCustomBigContentView(big)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(hidden)
            .setTimeoutAfter(OTP_TIMEOUT_MS)
            .setContentIntent(openChat(ctx, sender)).setAutoCancel(true)
            .addAction(0, "Mark as read", action(ctx, ACTION_READ, id, null, sender))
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
