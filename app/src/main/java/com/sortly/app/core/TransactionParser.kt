package com.sortly.app.core

import java.time.LocalDate

object TransactionParser {
    private val debit = Regex("(?i)\\b(debited|spent|withdrawn|paid|purchase|sent)\\b")
    private val credit = Regex("(?i)\\b(credited|received|refund(?:ed)?|deposited)\\b")
    private val notDone = Regex(
        "(?i)\\b(will be|to be)\\b.{0,25}\\b(debited|credited|deducted)\\b|\\b(failed|declined|unsuccessful)\\b"
    )
    private const val NAME = "(?:VPA\\s+)?([A-Za-z][A-Za-z0-9@._& -]{1,24}?)" +
        "(?=\\s+(?:on|ref|via|using|upi|txn|avl|bal|from|for)\\b|[.,;]|$)"
    private val debitMerchant = Regex("(?i)\\b(?:to|at|towards)\\s+$NAME")
    private val creditMerchant = Regex("(?i)\\bfrom\\s+$NAME")

    fun parse(address: String, body: String, date: LocalDate): Transaction? {
        if (notDone.containsMatchIn(body)) return null
        val debitAt = debit.find(body)?.range?.first
        val creditAt = credit.find(body)?.range?.first
        val direction = when {
            debitAt != null && (creditAt == null || debitAt < creditAt) -> SpendDirection.DEBIT
            creditAt != null -> SpendDirection.CREDIT
            else -> return null
        }
        val amount = AmountParser.findAll(body).firstOrNull() ?: return null
        val pattern = if (direction == SpendDirection.DEBIT) debitMerchant else creditMerchant
        val merchant = pattern.findAll(body).mapNotNull { clean(it.groupValues[1]) }.firstOrNull()
            ?: SenderName.display(address)
        return Transaction(direction, amount, merchant, date)
    }

    private fun clean(raw: String): String? {
        val name = raw.substringBefore('@').trim().trim('-', '.', '&')
        if (name.length < 2) return null
        return Brands.find(name) ?: name.split(' ').filter { it.isNotEmpty() }
            .joinToString(" ") { word -> word.lowercase().replaceFirstChar { it.uppercase() } }
    }
}
