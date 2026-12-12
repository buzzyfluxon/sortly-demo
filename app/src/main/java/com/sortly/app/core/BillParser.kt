package com.sortly.app.core

import java.time.LocalDate

object BillParser {
    private val settled = Regex("""(?i)payment\b.{0,30}\b(?:received|successful)|paid successfully|thank you for (?:your )?payment|has been paid""")
    private val payPrompt = Regex("""(?i)due\s+(?:on|by|date)|pay\s+(?:by|before)|last\s+date""")
    private val dueKeyword = Regex(
        """(?i)(?:due(?:\s+(?:on|by|date))?|pay\s+(?:by|before)|last\s+date|expires?(?:\s+on)?|expiry(?:\s+date)?|valid(?:ity)?\s+(?:till|until|upto)|renew\s+by)\s*[:\-]?\s*"""
    )
    private val planWords = Regex("""(?i)\b(?:plan|pack|validity)\b""")
    private val expiryWords = Regex("""(?i)\b(?:expires?|expiring|expiry|expired|recharge)\b""")
    private val amountLabel = Regex(
        """(?i)(?<!minimum )(?<!min )(?:total\s+(?:amount\s+)?due|amount\s+due|bill\s+amount|outstanding(?:\s+amount)?|bill\s+of|premium\s+of|installment\s+of|emi\s+of)\W{0,6}"""
    )
    private val lastFour = Regex("""(?i)(?:x{2,}|\*{2,}|ending(?:\s+(?:with|in))?|card(?:\s+no\.?)?)\s*[:\-]?\s*(\d{4})\b""")
    private val subtypes = listOf(
        Regex("""(?i)credit\s*card|card\s+(?:ending|no)""") to "credit card",
        Regex("""(?i)electricity|power\s+bill|bijli|discom""") to "electricity bill",
        Regex("""(?i)postpaid|mobile\s+bill""") to "mobile bill",
        Regex("""(?i)broadband|fib(?:er|re)|wi-?fi""") to "broadband bill",
        Regex("""(?i)\bgas\b|\bpng\b|lpg""") to "gas bill",
        Regex("""(?i)\bwater\b""") to "water bill",
        Regex("""(?i)premium|insurance|policy""") to "insurance premium",
        Regex("""(?i)\bemi\b|\bloan\b""") to "EMI",
    )

    fun parse(address: String, body: String, received: LocalDate): ParsedItem? {
        if (settled.containsMatchIn(body) && !payPrompt.containsMatchIn(body)) return null
        val due = DateParser.afterKeyword(body, dueKeyword, received) ?: return null
        val biller = Brands.find(body) ?: SenderName.display(address)
        val amount = AmountParser.firstAfter(body, amountLabel) ?: AmountParser.findAll(body).firstOrNull()
        if (planWords.containsMatchIn(body) && expiryWords.containsMatchIn(body)) {
            return ParsedItem(
                key = "recharge:${biller.lowercase()}:$due",
                kind = ReminderKind.RECHARGE,
                title = "$biller recharge",
                amount = amount,
                dueDay = due,
            )
        }
        val subtype = subtypes.firstOrNull { it.first.containsMatchIn(body) }?.second ?: "bill"
        val card = lastFour.find(body)?.groupValues?.get(1)
        val title = "$biller $subtype"
        return ParsedItem(
            key = "bill:${title.lowercase()}:${card.orEmpty()}:$due",
            kind = ReminderKind.BILL,
            title = title,
            amount = amount,
            dueDay = due,
            lastFour = card,
        )
    }
}
