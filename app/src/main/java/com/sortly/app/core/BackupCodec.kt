package com.sortly.app.core

data class BackupMessage(
    val address: String,
    val body: String,
    val date: Long,
    val type: Int,
    val read: Boolean,
)

data class BackupData(
    val messages: List<BackupMessage>,
    val overrides: Map<String, String>,
)

object BackupCodec {
    private const val HEADER = "SORTLY-BACKUP\t1"
    private const val MESSAGE = "M"
    private const val OVERRIDE = "O"

    fun encode(data: BackupData): String = buildString {
        append(HEADER)
        for (m in data.messages) {
            append('\n')
            append(listOf(MESSAGE, escape(m.address), m.date, m.type, if (m.read) 1 else 0, escape(m.body)).joinToString("\t"))
        }
        for ((address, category) in data.overrides) {
            append('\n')
            append(listOf(OVERRIDE, escape(address), escape(category)).joinToString("\t"))
        }
    }

    fun decode(text: String): BackupData? {
        val lines = text.split('\n')
        if (lines.firstOrNull()?.trimEnd('\r') != HEADER) return null
        val messages = ArrayList<BackupMessage>()
        val overrides = LinkedHashMap<String, String>()
        for (line in lines.drop(1)) {
            val parts = line.split('\t')
            when {
                parts[0] == MESSAGE && parts.size == 6 -> {
                    val date = parts[2].toLongOrNull() ?: continue
                    val type = parts[3].toIntOrNull() ?: continue
                    messages += BackupMessage(unescape(parts[1]), unescape(parts[5]), date, type, parts[4] == "1")
                }
                parts[0] == OVERRIDE && parts.size == 3 -> overrides[unescape(parts[1])] = unescape(parts[2])
            }
        }
        return BackupData(messages, overrides)
    }

    private fun escape(text: String): String = buildString {
        for (ch in text) when (ch) {
            '\\' -> append("\\\\")
            '\t' -> append("\\t")
            '\n' -> append("\\n")
            '\r' -> append("\\r")
            else -> append(ch)
        }
    }

    private fun unescape(text: String): String = buildString {
        var i = 0
        while (i < text.length) {
            val ch = text[i]
            if (ch == '\\' && i + 1 < text.length) {
                when (val next = text[i + 1]) {
                    't' -> append('\t')
                    'n' -> append('\n')
                    'r' -> append('\r')
                    else -> append(next)
                }
                i += 2
            } else {
                append(ch)
                i++
            }
        }
    }
}
