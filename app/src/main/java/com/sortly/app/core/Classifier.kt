package com.sortly.app.core

object Classifier {
    private val phoneSender = Regex("^\\+?[\\d\\s-]{7,15}$")
    private val strongOtp = Regex(
        "(?i)(\\b\\d{4,8}\\s+is\\s+(your|the)\\b)|(\\b(otp|code|passcode|password|pin)\\b\\D{0,20}\\d{4,8})"
    )
    private val transaction = Regex(
        "(?i)\\b(debited|credited|spent|withdrawn|received rs|paid|upi|a/c|acct|txn|transaction|refund)\\b"
    )
    private val bills = Regex(
        "(?i)\\b(bill|due|recharge|plan expires|expires on|expiry|electricity|premium|emi|invoice)\\b"
    )
    private val travel = Regex(
        "(?i)\\b(pnr|train|flight|boarding|irctc|ticket|coach|indigo|vistara|air india)\\b"
    )
    private val deliveries = Regex(
        "(?i)\\b(out for delivery|delivered|shipped|dispatched|courier|ekart|delhivery|bluedart|awb|tracking|order)\\b"
    )
    private val offers = Regex(
        "(?i)\\b(offer|offers|discount|sale|cashback|coupon|deal|deals|free|upto|hurry|limited time)\\b|% off"
    )

    fun isPersonalSender(address: String): Boolean = phoneSender.matches(address.trim())

    fun classify(address: String, body: String, knownContact: Boolean = false): Category {
        val otp = OtpExtractor.extract(body)
        if (otp != null && (strongOtp.containsMatchIn(body) || !transaction.containsMatchIn(body))) return Category.OTP
        if (!knownContact && ScamDetector.isScam(address, body)) return Category.SPAM
        if (isPersonalSender(address)) return Category.PERSONAL
        return when {
            transaction.containsMatchIn(body) -> Category.TRANSACTIONS
            bills.containsMatchIn(body) -> Category.BILLS
            travel.containsMatchIn(body) -> Category.TRAVEL
            deliveries.containsMatchIn(body) -> Category.DELIVERIES
            else -> Category.OFFERS
        }
    }
}
