package com.sortly.app.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.Telephony
import com.sortly.app.core.MmsMessage
import com.sortly.app.core.MmsPart

/** Reads and writes MMS rows in the system Telephony provider (we are the default SMS app, so we own them). */
class MmsStore(private val ctx: Context) {
    private val cr = ctx.contentResolver

    private companion object {
        val PART_URI: Uri = Uri.parse("content://mms/part")
        const val ADDR_FROM = 137
        const val ADDR_TO = 151
        const val CHARSET_UTF8 = 106
        const val INSERT_TOKEN = "insert-address-token"
        const val CT_RELATED = "application/vnd.wap.multipart.related"
    }

    // ---------- writing ----------

    fun storeIncoming(msg: MmsMessage, fallbackFrom: String?, size: Long, transactionId: String?): Pair<Long, String>? {
        val from = msg.from ?: fallbackFrom ?: "Unknown"
        val threadId = Telephony.Threads.getOrCreateThreadId(ctx, setOf(from))
        val now = System.currentTimeMillis() / 1000
        val v = ContentValues().apply {
            put(Telephony.Mms.THREAD_ID, threadId)
            put(Telephony.Mms.DATE, now)
            put(Telephony.Mms.DATE_SENT, msg.dateSeconds ?: now)
            put(Telephony.Mms.MESSAGE_BOX, Telephony.Mms.MESSAGE_BOX_INBOX)
            put(Telephony.Mms.READ, 0)
            put(Telephony.Mms.SEEN, 0)
            put(Telephony.Mms.CONTENT_TYPE, CT_RELATED)
            put(Telephony.Mms.MESSAGE_TYPE, 132)
            put(Telephony.Mms.MMS_VERSION, 18)
            put(Telephony.Mms.MESSAGE_SIZE, size)
            msg.subject?.takeIf { it.isNotBlank() }?.let { put(Telephony.Mms.SUBJECT, it); put(Telephony.Mms.SUBJECT_CHARSET, CHARSET_UTF8) }
            transactionId?.let { put(Telephony.Mms.TRANSACTION_ID, it) }
        }
        val uri = cr.insert(Telephony.Mms.Inbox.CONTENT_URI, v) ?: return null
        val id = ContentUris.parseId(uri)
        addAddress(id, from, ADDR_FROM)
        msg.to.forEach { addAddress(id, it, ADDR_TO) }
        storeParts(id, msg.parts)
        return id to from
    }

    fun insertOutgoing(address: String, text: String, media: ByteArray?, mime: String?, transactionId: String): Uri? {
        val threadId = Telephony.Threads.getOrCreateThreadId(ctx, address)
        val v = ContentValues().apply {
            put(Telephony.Mms.THREAD_ID, threadId)
            put(Telephony.Mms.DATE, System.currentTimeMillis() / 1000)
            put(Telephony.Mms.MESSAGE_BOX, Telephony.Mms.MESSAGE_BOX_OUTBOX)
            put(Telephony.Mms.READ, 1)
            put(Telephony.Mms.SEEN, 1)
            put(Telephony.Mms.CONTENT_TYPE, CT_RELATED)
            put(Telephony.Mms.MESSAGE_TYPE, 128)
            put(Telephony.Mms.MMS_VERSION, 18)
            put(Telephony.Mms.TRANSACTION_ID, transactionId)
            put(Telephony.Mms.MESSAGE_SIZE, (media?.size ?: 0) + text.length)
        }
        val uri = cr.insert(Telephony.Mms.Outbox.CONTENT_URI, v) ?: return null
        val id = ContentUris.parseId(uri)
        addAddress(id, INSERT_TOKEN, ADDR_FROM)
        addAddress(id, address, ADDR_TO)
        val parts = ArrayList<MmsPart>()
        if (media != null && mime != null) parts += MmsPart(mime, "media", "attachment." + mime.substringAfter('/').replace("jpeg", "jpg"), null, media)
        if (text.isNotEmpty()) parts += MmsPart("text/plain", "text", "text.txt", "utf-8", text.toByteArray())
        storeParts(id, parts)
        return uri
    }

    fun setBox(messageUri: Uri, box: Int) {
        val v = ContentValues().apply { put(Telephony.Mms.MESSAGE_BOX, box) }
        cr.update(messageUri, v, null, null)
    }

    private fun addAddress(mmsId: Long, address: String, type: Int) {
        val v = ContentValues().apply {
            put("address", address); put("type", type); put("charset", CHARSET_UTF8)
        }
        cr.insert(Uri.parse("content://mms/$mmsId/addr"), v)
    }

    private fun storeParts(mmsId: Long, parts: List<MmsPart>) {
        var seq = 0
        for ((i, p) in parts.withIndex()) {
            if (p.isSmil) continue
            val name = p.contentLocation ?: "part_$i"
            val v = ContentValues().apply {
                put("mid", mmsId)
                put("ct", if (p.isText) "text/plain" else p.contentType)
                put("name", name)
                put("cl", name)
                put("cid", "<${p.contentId ?: "part$i"}>")
                put("seq", seq++)
                if (p.isText) { put("chset", CHARSET_UTF8); put("text", p.text()) }
            }
            val partUri = cr.insert(Uri.parse("content://mms/$mmsId/part"), v) ?: continue
            if (!p.isText) cr.openOutputStream(partUri)?.use { it.write(p.data) }
        }
    }

    // ---------- reading ----------

    fun attachmentsAndText(mmsId: Long): Pair<String, List<Attachment>> {
        val text = StringBuilder()
        val files = ArrayList<Attachment>()
        cr.query(PART_URI, arrayOf("_id", "ct", "text"), "mid = ?", arrayOf(mmsId.toString()), "seq ASC")?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(0)
                val ct = c.getString(1) ?: continue
                when {
                    ct == "text/plain" -> {
                        val t = c.getString(2) ?: readText(id)
                        if (t.isNotEmpty()) { if (text.isNotEmpty()) text.append('\n'); text.append(t) }
                    }
                    ct.startsWith("image/") || ct.startsWith("video/") || ct.startsWith("audio/") ->
                        files += Attachment(id, ct, Uri.parse("content://mms/part/$id"))
                }
            }
        }
        return text.toString() to files
    }

    private fun readText(partId: Long): String =
        runCatching { cr.openInputStream(Uri.parse("content://mms/part/$partId"))?.use { String(it.readBytes()) } }
            .getOrNull() ?: ""

    fun addressOf(mmsId: Long, incoming: Boolean): String {
        val want = if (incoming) ADDR_FROM else ADDR_TO
        cr.query(Uri.parse("content://mms/$mmsId/addr"), arrayOf("address", "type"), null, null, null)?.use { c ->
            while (c.moveToNext()) {
                val a = c.getString(0) ?: continue
                if (c.getInt(1) == want && a != INSERT_TOKEN) return a
            }
        }
        return ""
    }

    fun preview(mmsId: Long): String {
        val (text, files) = attachmentsAndText(mmsId)
        if (text.isNotBlank()) return text
        val first = files.firstOrNull() ?: return "Multimedia message"
        return when {
            first.mime.startsWith("image/") -> "Photo"
            first.mime.startsWith("video/") -> "Video"
            else -> "Audio"
        }
    }
}
