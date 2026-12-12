package com.sortly.app.core

import java.time.LocalDate

data class FoundDate(val date: LocalDate, val range: IntRange)

object DateParser {
    private val months = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")
    private val numeric = Regex("""\b(\d{1,2})[-/.](\d{1,2})[-/.](\d{4}|\d{2})(?!\d)""")
    private val named = Regex(
        """(?i)\b(\d{1,2})(?:st|nd|rd|th)?[-\s]?(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*(?:[-,\s]*((?:20)?\d{2})(?![\d:]|\s*[ap]m\b))?"""
    )

    fun findAll(text: String, reference: LocalDate): List<FoundDate> {
        val found = ArrayList<FoundDate>()
        for (m in numeric.findAll(text)) {
            val date = resolve(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3], reference)
            if (date != null) found += FoundDate(date, m.range)
        }
        for (m in named.findAll(text)) {
            val month = months.indexOf(m.groupValues[2].lowercase()) + 1
            val date = resolve(m.groupValues[1].toInt(), month, m.groupValues[3].ifEmpty { null }, reference)
            if (date != null) found += FoundDate(date, m.range)
        }
        return found.sortedBy { it.range.first }
    }

    fun afterKeyword(text: String, keyword: Regex, reference: LocalDate, maxGap: Int = 12): LocalDate? {
        val dates = findAll(text, reference)
        for (k in keyword.findAll(text)) {
            val from = k.range.last + 1
            val hit = dates.firstOrNull { it.range.first >= from && it.range.first - from <= maxGap }
            if (hit != null) return hit.date
        }
        return null
    }

    private fun resolve(day: Int, month: Int, yearText: String?, reference: LocalDate): LocalDate? = runCatching {
        if (yearText != null) {
            val raw = yearText.toInt()
            LocalDate.of(if (raw < 100) 2000 + raw else raw, month, day)
        } else {
            val sameYear = LocalDate.of(reference.year, month, day)
            if (sameYear.isBefore(reference.minusDays(60))) sameYear.plusYears(1) else sameYear
        }
    }.getOrNull()
}
