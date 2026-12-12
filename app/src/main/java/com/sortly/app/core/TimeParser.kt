package com.sortly.app.core

import java.time.LocalTime

object TimeParser {
    private val clock = Regex("""(?i)\b(\d{1,2}):(\d{2})\s*(am|pm)?""")

    fun first(text: String): LocalTime? = clock.find(text)?.let { toTime(it) }

    fun afterKeyword(text: String, keyword: Regex, maxGap: Int = 8): LocalTime? {
        for (k in keyword.findAll(text)) {
            val from = k.range.last + 1
            val hit = clock.find(text, from) ?: continue
            if (hit.range.first - from <= maxGap) return toTime(hit)
        }
        return null
    }

    private fun toTime(m: MatchResult): LocalTime? {
        var hour = m.groupValues[1].toInt()
        val minute = m.groupValues[2].toInt()
        val half = m.groupValues[3].lowercase()
        if (half == "pm" && hour < 12) hour += 12
        if (half == "am" && hour == 12) hour = 0
        return runCatching { LocalTime.of(hour, minute) }.getOrNull()
    }
}
