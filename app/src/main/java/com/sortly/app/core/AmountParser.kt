package com.sortly.app.core

object AmountParser {
    private val amount = Regex("""(?i)(?:(?<![a-z])(?:rs\.?|inr)|\u20B9)\s*([\d,]+(?:\.\d{1,2})?)""")

    fun findAll(text: String): List<Double> = amount.findAll(text).mapNotNull { toValue(it) }.toList()

    fun firstAfter(text: String, label: Regex, maxGap: Int = 10): Double? {
        for (l in label.findAll(text)) {
            val from = l.range.last + 1
            val hit = amount.find(text, from) ?: continue
            if (hit.range.first - from <= maxGap) return toValue(hit)
        }
        return null
    }

    private fun toValue(m: MatchResult): Double? = m.groupValues[1].replace(",", "").toDoubleOrNull()
}
