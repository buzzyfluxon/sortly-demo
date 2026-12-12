package com.sortly.app.core

import java.io.ByteArrayOutputStream

class MmsPart(
    val contentType: String,
    val contentId: String?,
    val contentLocation: String?,
    val charset: String?,
    val data: ByteArray,
) {
    val isText get() = contentType.startsWith("text/plain")
    val isSmil get() = contentType.startsWith("application/smil")
    val isMedia get() = contentType.startsWith("image/") || contentType.startsWith("video/") || contentType.startsWith("audio/")
    fun text(): String = String(data, charset?.let { runCatching { java.nio.charset.Charset.forName(it) }.getOrNull() } ?: Charsets.UTF_8)
}

class MmsNotification(
    val transactionId: String,
    val contentLocation: String,
    val from: String?,
    val size: Long,
    val subject: String?,
)

class MmsMessage(
    val messageType: Int,
    val from: String?,
    val to: List<String>,
    val dateSeconds: Long?,
    val subject: String?,
    val parts: List<MmsPart>,
) {
    val text: String get() = parts.filter { it.isText }.joinToString("\n") { it.text() }
    val media: List<MmsPart> get() = parts.filter { it.isMedia }
}

object MmsPdu {
    const val TYPE_SEND_REQ = 0x80
    const val TYPE_SEND_CONF = 0x81
    const val TYPE_NOTIFICATION_IND = 0x82
    const val TYPE_RETRIEVE_CONF = 0x84
    const val TYPE_DELIVERY_IND = 0x86

    private const val H_CONTENT_LOCATION = 0x83
    private const val H_CONTENT_TYPE = 0x84
    private const val H_DATE = 0x85
    private const val H_FROM = 0x89
    private const val H_MESSAGE_TYPE = 0x8C
    private const val H_MESSAGE_SIZE = 0x8E
    private const val H_SUBJECT = 0x96
    private const val H_TO = 0x97
    private const val H_TRANSACTION_ID = 0x98

    private val WELL_KNOWN_TYPES = arrayOf(
        "*/*", "text/*", "text/html", "text/plain", "text/x-hdml", "text/x-ttml", "text/x-vCalendar", "text/x-vCard",
        "text/vnd.wap.wml", "text/vnd.wap.wmlscript", "text/vnd.wap.wta-event", "multipart/*", "multipart/mixed",
        "multipart/form-data", "multipart/byteranges", "multipart/alternative", "application/*", "application/java-vm",
        "application/x-www-form-urlencoded", "application/x-hdmlc", "application/vnd.wap.wmlc",
        "application/vnd.wap.wmlscriptc", "application/vnd.wap.wta-eventc", "application/vnd.wap.uaprof",
        "application/vnd.wap.wtls-ca-certificate", "application/vnd.wap.wtls-user-certificate",
        "application/x-x509-ca-cert", "application/x-x509-user-cert", "image/*", "image/gif", "image/jpeg",
        "image/tiff", "image/png", "image/vnd.wap.wbmp", "application/vnd.wap.multipart.*",
        "application/vnd.wap.multipart.mixed", "application/vnd.wap.multipart.form-data",
        "application/vnd.wap.multipart.byteranges", "application/vnd.wap.multipart.alternative", "application/xml",
        "text/xml", "application/vnd.wap.wbxml", "application/x-x968-cross-cert-request", "application/x-x968-ca-cert",
        "application/x-x968-user-cert", "text/vnd.wap.si", "application/vnd.wap.sic", "text/vnd.wap.sl",
        "application/vnd.wap.slc", "text/vnd.wap.co", "application/vnd.wap.coc", "application/vnd.wap.multipart.related",
    )

    private val CHARSETS = mapOf(
        3 to "us-ascii", 4 to "iso-8859-1", 106 to "utf-8", 1013 to "utf-16be", 1014 to "utf-16le", 1015 to "utf-16",
    )

    // ---------- parsing ----------

    private class Reader(val b: ByteArray, var pos: Int = 0, val end: Int = b.size) {
        fun has() = pos < end
        fun peek(): Int = b[pos].toInt() and 0xFF
        fun next(): Int = b[pos++].toInt() and 0xFF

        fun uintvar(): Long {
            var v = 0L
            while (true) {
                val x = next()
                v = (v shl 7) or (x and 0x7F).toLong()
                if (x and 0x80 == 0) return v
            }
        }

        fun textString(): String {
            if (has() && (peek() == 0x7F || peek() == 0x22)) pos++
            val start = pos
            while (has() && b[pos].toInt() != 0) pos++
            val s = String(b, start, pos - start, Charsets.UTF_8)
            if (has()) pos++
            return s
        }

        fun valueLength(): Int {
            val first = next()
            return if (first <= 30) first else uintvar().toInt()
        }

        fun longInteger(len: Int): Long {
            var v = 0L
            repeat(len) { v = (v shl 8) or next().toLong() }
            return v
        }

        fun integerValue(): Long {
            val first = next()
            return if (first >= 0x80) (first and 0x7F).toLong() else longInteger(first)
        }

        fun skipValue() {
            if (!has()) return
            val first = peek()
            when {
                first <= 30 -> { pos++; pos += first }
                first == 31 -> { pos++; val n = uintvar().toInt(); pos += n }
                first < 128 -> textString()
                else -> pos++
            }
            if (pos > end) pos = end
        }

        fun encodedString(): String {
            if (!has()) return ""
            val first = peek()
            if (first <= 31) {
                val len = valueLength()
                if (len == 0) return ""
                val stop = pos + len
                // charset (integer) precedes the text
                val save = pos
                if (has()) { val c = peek(); if (c >= 0x80) pos++ else if (c in 1..30) { pos++; pos += c } }
                val text = if (pos < stop) textString() else { pos = save; textString() }
                pos = maxOf(pos, stop).coerceAtMost(end)
                return text
            }
            return textString()
        }
    }

    private fun cleanAddress(a: String?): String? =
        a?.substringBefore("/TYPE=")?.trim()?.takeIf { it.isNotEmpty() && it != "insert-address-token" }

    private fun readFrom(r: Reader): String? {
        val len = r.valueLength()
        val stop = r.pos + len
        var out: String? = null
        if (r.has() && r.next() == 0x80) out = cleanAddress(r.encodedString())
        r.pos = stop.coerceAtMost(r.end)
        return out
    }

    private class ContentType(val type: String, val charset: String?)

    private fun readContentType(r: Reader): ContentType {
        val first = r.peek()
        if (first >= 0x80) {
            r.pos++
            val idx = first and 0x7F
            return ContentType(WELL_KNOWN_TYPES.getOrElse(idx) { "application/octet-stream" }, null)
        }
        if (first in 32..127) return ContentType(r.textString().lowercase(), null)
        val len = r.valueLength()
        val stop = (r.pos + len).coerceAtMost(r.end)
        val type: String
        val c = r.peek()
        if (c >= 0x80) { r.pos++; type = WELL_KNOWN_TYPES.getOrElse(c and 0x7F) { "application/octet-stream" } }
        else type = r.textString().lowercase()
        var charset: String? = null
        while (r.pos < stop) {
            val p = r.peek()
            if (p >= 0x80) {
                r.pos++
                if (p == 0x81) charset = CHARSETS[r.integerValue().toInt()]
                else r.skipValue()
            } else if (p in 32..127) {
                r.textString(); r.skipValue()
            } else break
        }
        r.pos = stop
        return ContentType(type, charset)
    }

    fun messageType(pdu: ByteArray): Int? {
        val r = Reader(pdu)
        while (r.has()) {
            val h = r.next()
            if (h == H_MESSAGE_TYPE) return if (r.has()) r.next() else null
            if (h < 0x80) return null
            r.skipValue()
        }
        return null
    }

    fun parseNotification(pdu: ByteArray): MmsNotification? = runCatching {
        val r = Reader(pdu)
        var type = -1
        var tid: String? = null
        var loc: String? = null
        var from: String? = null
        var size = 0L
        var subject: String? = null
        while (r.has()) {
            val h = r.next()
            if (h < 0x80) break
            when (h) {
                H_MESSAGE_TYPE -> type = r.next()
                H_TRANSACTION_ID -> tid = r.textString()
                H_CONTENT_LOCATION -> loc = r.textString()
                H_FROM -> from = readFrom(r)
                H_MESSAGE_SIZE -> size = r.integerValue()
                H_SUBJECT -> subject = r.encodedString()
                else -> r.skipValue()
            }
        }
        if (type != TYPE_NOTIFICATION_IND || tid == null || loc == null) null
        else MmsNotification(tid, loc, from, size, subject)
    }.getOrNull()

    fun parseMessage(pdu: ByteArray): MmsMessage? = runCatching {
        val r = Reader(pdu)
        var type = -1
        var from: String? = null
        val to = ArrayList<String>()
        var date: Long? = null
        var subject: String? = null
        var bodyStart = -1
        while (r.has()) {
            val h = r.next()
            if (h < 0x80) break
            when (h) {
                H_MESSAGE_TYPE -> type = r.next()
                H_FROM -> from = readFrom(r)
                H_TO -> cleanAddress(r.encodedString())?.let { to += it }
                H_DATE -> date = r.longInteger(r.next())
                H_SUBJECT -> subject = r.encodedString()
                H_CONTENT_TYPE -> { readContentType(r); bodyStart = r.pos; break }
                else -> r.skipValue()
            }
        }
        if (bodyStart < 0) null
        else MmsMessage(type, from, to, date, subject, parseParts(Reader(pdu, bodyStart)))
    }.getOrNull()

    private fun parseParts(r: Reader): List<MmsPart> {
        val n = r.uintvar().toInt()
        val parts = ArrayList<MmsPart>()
        repeat(n) {
            val headersLen = r.uintvar().toInt()
            val dataLen = r.uintvar().toInt()
            val hr = Reader(r.b, r.pos, r.pos + headersLen)
            val ct = readContentType(hr)
            var cid: String? = null
            var cl: String? = null
            while (hr.has()) {
                val h = hr.next()
                when {
                    h == 0xC0 -> cid = hr.textString().removeSurrounding("<", ">")
                    h == 0x8E -> cl = hr.textString()
                    h >= 0x80 -> hr.skipValue()
                    h in 32..127 -> { hr.pos--; hr.textString(); hr.skipValue() }
                    else -> break
                }
            }
            val dataStart = r.pos + headersLen
            parts += MmsPart(ct.type, cid, cl, ct.charset, r.b.copyOfRange(dataStart, dataStart + dataLen))
            r.pos = dataStart + dataLen
        }
        return parts
    }

    // ---------- building (m-send-req) ----------

    private fun ByteArrayOutputStream.uintvar(value: Int) {
        val groups = ArrayList<Int>()
        var v = value
        do { groups += v and 0x7F; v = v ushr 7 } while (v > 0)
        for (i in groups.indices.reversed()) write(if (i == 0) groups[i] else groups[i] or 0x80)
    }

    private fun ByteArrayOutputStream.text(s: String) { write(s.toByteArray(Charsets.UTF_8)); write(0) }

    private fun smil(media: MmsPart?, mediaName: String?, hasText: Boolean): String {
        val regions = StringBuilder()
        val par = StringBuilder()
        if (media != null) {
            regions.append("<region id=\"Image\" fit=\"meet\" top=\"0\" left=\"0\" height=\"80%\" width=\"100%\"/>")
            val tag = if (media.contentType.startsWith("video/")) "video" else if (media.contentType.startsWith("audio/")) "audio" else "img"
            par.append("<$tag src=\"$mediaName\" region=\"Image\"/>")
        }
        if (hasText) {
            regions.append("<region id=\"Text\" top=\"80%\" left=\"0\" height=\"20%\" width=\"100%\"/>")
            par.append("<text src=\"text.txt\" region=\"Text\"/>")
        }
        return "<smil><head><layout><root-layout/>$regions</layout></head><body><par dur=\"5000ms\">$par</par></body></smil>"
    }

    private fun shortContentType(type: String, withCharset: Boolean): ByteArray {
        val idx = WELL_KNOWN_TYPES.indexOf(type)
        val out = ByteArrayOutputStream()
        if (type == "text/plain" && withCharset) { out.write(byteArrayOf(0x03, 0x83.toByte(), 0x81.toByte(), 0xEA.toByte())); return out.toByteArray() }
        if (idx >= 0) out.write(0x80 or idx) else out.text(type)
        return out.toByteArray()
    }

    private fun partBytes(ct: ByteArray, cid: String, name: String, data: ByteArray): ByteArray {
        val headers = ByteArrayOutputStream()
        headers.write(ct)
        headers.write(0x8E); headers.text(name)
        headers.write(0xC0); headers.write(0x22); headers.text("<$cid>")
        val out = ByteArrayOutputStream()
        out.uintvar(headers.size()); out.uintvar(data.size)
        out.write(headers.toByteArray()); out.write(data)
        return out.toByteArray()
    }

    /** text and media are both optional (at least one expected). Returns the full PDU. */
    fun buildSendReq(to: String, transactionId: String, text: String?, media: ByteArray?, mediaType: String?): ByteArray {
        val hasText = !text.isNullOrEmpty()
        val mediaName = media?.let { "attachment." + (mediaType?.substringAfter('/')?.substringBefore(';')?.replace("jpeg", "jpg") ?: "bin") }
        val mediaPart = if (media != null && mediaType != null) MmsPart(mediaType, null, mediaName, null, media) else null

        val body = ByteArrayOutputStream()
        val entries = ArrayList<ByteArray>()
        val smilData = smil(mediaPart, mediaName, hasText).toByteArray(Charsets.UTF_8)
        entries += partBytes(shortContentType("application/smil", false), "smil", "smil.xml", smilData)
        if (mediaPart != null) entries += partBytes(shortContentType(mediaPart.contentType, false), "media", mediaName!!, media!!)
        if (hasText) entries += partBytes(shortContentType("text/plain", true), "text", "text.txt", text!!.toByteArray(Charsets.UTF_8))
        body.uintvar(entries.size)
        entries.forEach { body.write(it) }

        val pdu = ByteArrayOutputStream()
        pdu.write(H_MESSAGE_TYPE); pdu.write(TYPE_SEND_REQ)
        pdu.write(H_TRANSACTION_ID); pdu.text(transactionId)
        pdu.write(0x8D); pdu.write(0x92) // MMS version 1.2
        pdu.write(H_FROM); pdu.write(0x01); pdu.write(0x81) // insert-address-token
        val recipient = if (to.contains('@')) to else "$to/TYPE=PLMN"
        pdu.write(H_TO); pdu.text(recipient)
        pdu.write(0x90); pdu.write(0x81) // read report: no
        pdu.write(0x86); pdu.write(0x81) // delivery report: no
        pdu.write(H_CONTENT_TYPE); pdu.write(0xB3) // multipart.related, must be the last header
        pdu.write(body.toByteArray())
        return pdu.toByteArray()
    }
}
