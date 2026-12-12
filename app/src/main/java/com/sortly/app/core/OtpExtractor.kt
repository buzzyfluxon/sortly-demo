package com.sortly.app.core

object OtpExtractor {
    private val keyword = Regex(
        "(?i)\\b(otp|one[- ]time|verification|verify|code|passcode|password|pin)\\b"
    )
    private val candidate = Regex("(?<![\\d.,])(\\d{4,8})(?!\\d)")
    private val currencyBefore = Regex("(?i)(rs\\.?|inr|\u20B9)\\s*$")

    fun extract(body: String): String? {
        if (!keyword.containsMatchIn(body)) return null
        for (m in candidate.findAll(body)) {
            val before = body.substring(maxOf(0, m.range.first - 6), m.range.first)
            if (currencyBefore.containsMatchIn(before)) continue
            return m.value
        }
        return null
    }
}
