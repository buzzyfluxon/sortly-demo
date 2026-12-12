package com.sortly.app.data

import android.app.PendingIntent
import android.content.Intent
import com.sortly.app.receivers.SmsSentReceiver
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsManager
import com.sortly.app.core.MmsPdu
import com.sortly.app.receivers.MmsResultReceiver
import java.io.File
import com.sortly.app.core.BackupMessage
import com.sortly.app.core.Category
import com.sortly.app.core.Classifier

class SmsRepository(private val ctx: Context) {
    private val cr = ctx.contentResolver
    private val names = ContactNames(ctx)
    private val overrides = CategoryOverrides(ctx)

    private val mms = MmsStore(ctx)

    private fun smsManager(): SmsManager =
        if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(SmsManager::class.java) else @Suppress("DEPRECATION") SmsManager.getDefault()

    private class Acc(val address: String, val name: String, var snippet: String, var date: Long) {
        var unread = 0
        var incoming: String? = null
    }

    fun conversations(): List<Conversation> {
        val map = LinkedHashMap<Long, Acc>()
        val projection = arrayOf(
            Telephony.Sms.THREAD_ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY,
            Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.READ,
        )
        cr.query(Telephony.Sms.CONTENT_URI, projection, null, null, "date DESC")?.use { c ->
            while (c.moveToNext()) {
                val threadId = c.getLong(0)
                val body = c.getString(2) ?: ""
                val inbox = c.getInt(4) == Telephony.Sms.MESSAGE_TYPE_INBOX
                val acc = map[threadId] ?: run {
                    val address = c.getString(1) ?: ""
                    Acc(address, names.nameFor(address), body, c.getLong(3)).also { map[threadId] = it }
                }
                if (inbox && c.getInt(5) == 0) acc.unread++
                if (inbox && acc.incoming == null) acc.incoming = body
            }
        }
        runCatching { mergeMms(map) }
        val saved = overrides.all()
        return map.map { (threadId, a) ->
            Conversation(threadId, a.address, a.name, a.snippet.take(100).replace('\n', ' '), a.date, a.unread, categoryOf(a, saved))
        }.sortedByDescending { it.date }
    }

    private fun mergeMms(map: LinkedHashMap<Long, Acc>) {
        val projection = arrayOf(Telephony.Mms._ID, Telephony.Mms.THREAD_ID, Telephony.Mms.DATE, Telephony.Mms.MESSAGE_BOX, Telephony.Mms.READ)
        cr.query(Telephony.Mms.CONTENT_URI, projection, null, null, "date DESC")?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val threadId = c.getLong(1)
                val dateMs = c.getLong(2) * 1000
                val inbox = c.getInt(3) == Telephony.Mms.MESSAGE_BOX_INBOX
                var acc = map[threadId]
                if (acc == null) {
                    val address = mms.addressOf(id, inbox)
                    acc = Acc(address, names.nameFor(address), mms.preview(id), dateMs)
                    map[threadId] = acc
                } else if (dateMs > acc.date) {
                    acc.snippet = mms.preview(id)
                    acc.date = dateMs
                }
                if (inbox && c.getInt(4) == 0) acc.unread++
                if (inbox && acc.incoming == null) acc.incoming = mms.preview(id)
            }
        }
    }

    private fun categoryOf(a: Acc, saved: Map<String, Category>): Category =
        saved[a.address] ?: a.incoming?.let { Classifier.classify(a.address, it, knownContact = a.name != a.address) } ?: Category.PERSONAL

    fun setOverride(address: String, category: Category) = overrides.set(address, category)

    fun categorize(address: String, body: String): Category =
        overrides.all()[address] ?: Classifier.classify(address, body, knownContact = names.nameFor(address) != address)

    fun blocked(): List<String> = overrides.all().filterValues { it == Category.SPAM }.keys.sorted()

    fun unblock(address: String) = overrides.remove(address)

    fun markNotSpam(address: String, body: String) =
        overrides.set(address, Classifier.classify(address, body, knownContact = true))

    fun markReadByAddress(address: String) {
        val v = ContentValues().apply { put(Telephony.Sms.READ, 1); put(Telephony.Sms.SEEN, 1) }
        cr.update(Telephony.Sms.CONTENT_URI, v, "address = ? AND read = 0", arrayOf(address))
    }

    fun markAllRead() {
        val v = ContentValues().apply { put(Telephony.Sms.READ, 1); put(Telephony.Sms.SEEN, 1) }
        cr.update(Telephony.Sms.CONTENT_URI, v, "read = 0", null)
        runCatching { cr.update(Telephony.Mms.CONTENT_URI, v, "read = 0", null) }
    }

    fun messages(threadId: Long): List<Message> {
        val out = ArrayList<Message>()
        val projection = arrayOf(Telephony.Sms._ID, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.STATUS)
        cr.query(Telephony.Sms.CONTENT_URI, projection, "thread_id = ?", arrayOf(threadId.toString()), "date ASC")?.use { c ->
            while (c.moveToNext()) {
                out += Message(c.getLong(0), c.getString(1) ?: "", c.getLong(2),
                    outgoing = c.getInt(3) != Telephony.Sms.MESSAGE_TYPE_INBOX,
                    sending = c.getInt(3) == Telephony.Sms.MESSAGE_TYPE_OUTBOX,
                    failed = c.getInt(3) == Telephony.Sms.MESSAGE_TYPE_FAILED,
                    delivered = c.getInt(3) == Telephony.Sms.MESSAGE_TYPE_SENT && c.getInt(4) == Telephony.Sms.STATUS_COMPLETE)
            }
        }
        val projectionMms = arrayOf(Telephony.Mms._ID, Telephony.Mms.DATE, Telephony.Mms.MESSAGE_BOX)
        runCatching { cr.query(Telephony.Mms.CONTENT_URI, projectionMms, "thread_id = ?", arrayOf(threadId.toString()), "date ASC")?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val box = c.getInt(2)
                val (text, files) = mms.attachmentsAndText(id)
                out += Message(-id, text, c.getLong(1) * 1000, outgoing = box != Telephony.Mms.MESSAGE_BOX_INBOX,
                    attachments = files, sending = box == Telephony.Mms.MESSAGE_BOX_OUTBOX, failed = box == MESSAGE_BOX_FAILED)
            }
        } }
        out.sortBy { it.date }
        return out
    }

    fun search(query: String): Map<Long, String> {
        val found = LinkedHashMap<Long, String>()
        val pattern = "%" + query.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
        cr.query(Telephony.Sms.CONTENT_URI, arrayOf(Telephony.Sms.THREAD_ID, Telephony.Sms.BODY),
            "${Telephony.Sms.BODY} LIKE ? ESCAPE '\\'", arrayOf(pattern), "date DESC")?.use { c ->
            while (c.moveToNext()) found.getOrPut(c.getLong(0)) { c.getString(1) ?: "" }
        }
        return found
    }

    fun deleteMessage(id: Long, keep: Boolean = true) {
        if (keep && id > 0) {
            Trash.move(ctx, "_id = ?", arrayOf(id.toString()))
            return
        }
        val uri = if (id > 0) ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, id)
            else ContentUris.withAppendedId(Telephony.Mms.CONTENT_URI, -id)
        cr.delete(uri, null, null)
    }

    fun delete(threadId: Long) {
        val args = arrayOf(threadId.toString())
        Trash.move(ctx, "thread_id = ?", args)
        runCatching { cr.delete(Telephony.Mms.CONTENT_URI, "thread_id = ?", args) }
    }

    fun markRead(threadId: Long) {
        val v = ContentValues().apply { put(Telephony.Sms.READ, 1); put(Telephony.Sms.SEEN, 1) }
        cr.update(Telephony.Sms.CONTENT_URI, v, "thread_id = ? AND read = 0", arrayOf(threadId.toString()))
        runCatching { cr.update(Telephony.Mms.CONTENT_URI, v, "thread_id = ? AND read = 0", arrayOf(threadId.toString())) }
    }

    fun send(address: String, body: String) {
        val chosen = SimChoice.get(ctx, address)
        val v = ContentValues().apply {
            if (chosen != null) put(Telephony.Sms.SUBSCRIPTION_ID, chosen)
            put(Telephony.Sms.ADDRESS, address); put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, System.currentTimeMillis()); put(Telephony.Sms.READ, 1)
            put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_OUTBOX)
        }
        val uri = cr.insert(Telephony.Sms.CONTENT_URI, v) ?: error("Could not save message")
        runCatching {
            @Suppress("DEPRECATION")
            val sms = if (chosen == null) smsManager()
                else if (Build.VERSION.SDK_INT >= 31) ctx.getSystemService(SmsManager::class.java).createForSubscriptionId(chosen)
                else SmsManager.getSmsManagerForSubscriptionId(chosen)
            val parts = sms.divideMessage(body)
            val callbacks = ArrayList(parts.indices.map { index ->
                val intent = Intent(ctx, SmsSentReceiver::class.java).setData(uri)
                    .putExtra(SmsSentReceiver.EXTRA_LAST, index == parts.lastIndex)
                PendingIntent.getBroadcast(ctx, index, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            })
            val reports = ArrayList(parts.indices.map { index ->
                if (index != parts.lastIndex) null else PendingIntent.getBroadcast(ctx, 0,
                    Intent(ctx, SmsSentReceiver::class.java).setAction(SmsSentReceiver.ACTION_DELIVERED).setData(uri),
                    PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0)
            })
            sms.sendMultipartTextMessage(address, null, parts, callbacks, reports)
        }.onFailure {
            cr.update(uri, ContentValues().apply { put(Telephony.Sms.TYPE, Telephony.Sms.MESSAGE_TYPE_FAILED) }, null, null)
        }.getOrThrow()
    }

    fun sendMms(address: String, text: String, attachment: Uri?): Result<Unit> = runCatching {
        val prepared = attachment?.let { MmsMedia.prepare(ctx, it).getOrThrow() }
        val tid = java.util.UUID.randomUUID().toString().replace("-", "").take(16)
        val pdu = MmsPdu.buildSendReq(address, tid, text.ifEmpty { null }, prepared?.bytes, prepared?.mime)
        val file = File(MmsFiles.dir(ctx), "send_$tid.pdu").apply { writeBytes(pdu) }
        val uri = MmsFiles.uriFor(ctx, file, write = false)
        val stored = mms.insertOutgoing(address, text, prepared?.bytes, prepared?.mime, tid)
        val intent = Intent(ctx, MmsResultReceiver::class.java).setAction(MmsResultReceiver.ACTION_SENT)
            .putExtra(MmsResultReceiver.EXTRA_FILE, file.path)
            .putExtra(MmsResultReceiver.EXTRA_MESSAGE_URI, stored?.toString())
        val pi = PendingIntent.getBroadcast(ctx, (System.nanoTime() and 0x7FFFFFFF).toInt(), intent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        try {
            smsManager().sendMultimediaMessage(ctx, uri, null, null, pi)
        } catch (e: Exception) {
            stored?.let { mms.setBox(it, MESSAGE_BOX_FAILED) }
            file.delete()
            throw e
        }
    }

    fun inbox(): List<InboxMessage> {
        val out = ArrayList<InboxMessage>()
        val projection = arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE)
        cr.query(Telephony.Sms.Inbox.CONTENT_URI, projection, null, null, "date ASC")?.use { c ->
            while (c.moveToNext()) {
                out += InboxMessage(c.getLong(0), c.getString(1) ?: "", c.getString(2) ?: "", c.getLong(3))
            }
        }
        return out
    }

    fun threadFor(messageId: Long): ThreadRef? {
        val uri = ContentUris.withAppendedId(Telephony.Sms.CONTENT_URI, messageId)
        return cr.query(uri, arrayOf(Telephony.Sms.THREAD_ID, Telephony.Sms.ADDRESS), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val address = c.getString(1) ?: ""
                ThreadRef(c.getLong(0), address, names.nameFor(address))
            } else null
        }
    }

    fun storeIncoming(address: String, body: String, date: Long): Long {
        val v = ContentValues().apply {
            put(Telephony.Sms.ADDRESS, address); put(Telephony.Sms.BODY, body)
            put(Telephony.Sms.DATE, date); put(Telephony.Sms.READ, 0); put(Telephony.Sms.SEEN, 0)
        }
        val uri = cr.insert(Telephony.Sms.Inbox.CONTENT_URI, v)
        return uri?.let { ContentUris.parseId(it) } ?: -1L
    }

    fun allForBackup(): List<BackupMessage> {
        val out = ArrayList<BackupMessage>()
        val projection = arrayOf(
            Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.TYPE, Telephony.Sms.READ,
        )
        cr.query(Telephony.Sms.CONTENT_URI, projection, null, null, "date ASC")?.use { c ->
            while (c.moveToNext()) {
                out += BackupMessage(c.getString(0) ?: "", c.getString(1) ?: "", c.getLong(2), c.getInt(3), c.getInt(4) == 1)
            }
        }
        return out
    }

    fun restore(messages: List<BackupMessage>): Int {
        val seen = HashSet<String>()
        cr.query(Telephony.Sms.CONTENT_URI, arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.DATE, Telephony.Sms.TYPE), null, null, null)?.use { c ->
            while (c.moveToNext()) seen += "${c.getString(0) ?: ""}|${c.getLong(1)}|${c.getInt(2)}"
        }
        var added = 0
        for (m in messages) {
            if (!seen.add("${m.address}|${m.date}|${m.type}")) continue
            val v = ContentValues().apply {
                put(Telephony.Sms.ADDRESS, m.address); put(Telephony.Sms.BODY, m.body)
                put(Telephony.Sms.DATE, m.date); put(Telephony.Sms.TYPE, m.type)
                put(Telephony.Sms.READ, if (m.read) 1 else 0); put(Telephony.Sms.SEEN, 1)
            }
            if (cr.insert(Telephony.Sms.CONTENT_URI, v) != null) added++
        }
        return added
    }
}

private const val MESSAGE_BOX_FAILED = 5
