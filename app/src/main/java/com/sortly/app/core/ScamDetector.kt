package com.sortly.app.core

object ScamDetector {
    private const val THRESHOLD = 3

    private val urlPattern = Regex("(?i)(?:https?://|www\\.)([^\\s/?#]+)|\\b((?:[a-z0-9-]+\\.)+[a-z]{2,})/\\S*")
    private val headerSender = Regex("^[A-Za-z]{2}-[A-Za-z0-9]{3,9}(-[A-Za-z])?$")
    private val ipHost = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?$")

    private val shorteners = setOf(
        "bit.ly", "tinyurl.com", "cutt.ly", "rb.gy", "is.gd", "goo.gl", "t.ly",
        "shorturl.at", "tiny.cc", "ow.ly", "t.me",
    )
    private val riskyEndings = listOf(
        ".xyz", ".top", ".click", ".icu", ".vip", ".cc", ".buzz", ".live",
        ".site", ".online", ".link", ".club", ".info", ".work", ".monster",
    )
    private val trustedDomains = listOf(
        "hdfcbank.com", "icicibank.com", "axisbank.com", "kotak.com", "sbi.co.in", "onlinesbi.sbi",
        "sbicard.com", "pnbindia.in", "airtel.in", "jio.com", "myjio.com", "amazon.in", "amazon.com",
        "flipkart.com", "irctc.co.in", "paytm.com", "phonepe.com", "bsesdelhi.com", "tatapower.com",
        "delhivery.com", "bluedart.com", "google.com", "youtube.com", "youtu.be", "gov.in", "nic.in",
    )
    private val brandWords = listOf(
        "hdfc", "icici", "sbi", "axis", "kotak", "paytm", "phonepe", "amazon", "flipkart",
        "airtel", "jio", "irctc", "pnb", "yono",
    )

    private val threat = Regex(
        "(?i)(account|card|sim|number|wallet|upi|services?).{0,40}\\b(blocked|suspended|frozen|deactivated|disconnected|closed)\\b" +
            "|\\b(kyc|pan|aadhaar|aadhar)\\b.{0,40}\\b(update|updated|verify|expire|expired|pending|suspend)" +
            "|electricity.{0,50}\\b(disconnect|disconnected|cut)\\b" +
            "|bill.{0,30}\\bnot (been )?(updated|paid)\\b" +
            "|\\blegal action\\b|\\barrest(ed)?\\b"
    )
    private val prize = Regex(
        "(?i)\\byou (have|'ve) won\\b|\\byou are (a |the )?(lucky )?winner\\b|\\blucky draw\\b|\\blottery\\b|\\bkbc\\b" +
            "|\\bclaim your (prize|reward|gift|cashback)\\b|\\bcongratulations\\b.{0,40}\\b(won|prize|reward|selected)\\b"
    )
    private val jobScam = Regex(
        "(?i)\\bwork from home\\b|\\bpart[- ]time job\\b|\\bonline job\\b|\\bdaily income\\b|\\btasks? and earn\\b|\\blike (and|&) earn\\b" +
            "|\\bearn\\s+(rs\\.?|inr|\\u20B9)?\\s*\\d[\\d,]*\\s*(daily|per day|/day|weekly|a day)"
    )
    private val investScam = Regex(
        "(?i)\\b(guaranteed|assured) (returns?|profits?)\\b|\\bdouble your (money|investment)\\b" +
            "|\\bcrypto\\b.{0,30}\\b(profit|invest)|\\bstock tips\\b|\\b(vip|trading) (group|signals?)\\b"
    )
    private val loanScam = Regex(
        "(?i)\\b(instant|pre-?approved) loan\\b.{0,60}\\b(no documents?|without|click|apply)|\\bloan\\b.{0,30}\\b(no|without) cibil\\b"
    )
    private val parcelScam = Regex(
        "(?i)\\b(parcel|package|shipment)\\b.{0,50}\\b(on hold|held|returned|undelivered|failed)\\b|\\baddress (is )?incomplete\\b" +
            "|\\bcustoms? (fee|charges)\\b"
    )
    private val urgency = Regex(
        "(?i)\\bimmediately\\b|\\bwithin \\d+ ?(hours?|hrs?|minutes?)\\b|\\blast chance\\b|\\bact now\\b|\\burgent(ly)?\\b" +
            "|\\btoday only\\b|\\bexpires? (today|tonight)\\b|\\btonight\\b|\\bblocked today\\b"
    )
    private val clickBait = Regex("(?i)\\b(click|tap|open)\\b.{0,15}\\b(link|here)\\b")

    fun isScam(address: String, body: String): Boolean = score(address, body) >= THRESHOLD

    fun score(address: String, body: String): Int {
        val hosts = hostsIn(body)
        val hasLink = hosts.isNotEmpty()
        val sender = address.trim()
        val fromHeader = headerSender.matches(sender)
        var total = hosts.maxOfOrNull(::linkScore) ?: 0
        if (threat.containsMatchIn(body)) total += if (fromHeader && !hasLink) 1 else 2
        if (prize.containsMatchIn(body)) total += 3
        if (jobScam.containsMatchIn(body)) total += 3
        if (investScam.containsMatchIn(body)) total += 3
        if (loanScam.containsMatchIn(body)) total += 2
        if (parcelScam.containsMatchIn(body)) total += 2
        if (urgency.containsMatchIn(body)) total += 1
        if (hasLink && clickBait.containsMatchIn(body)) total += 1
        if (hasLink && Classifier.isPersonalSender(sender)) total += 1
        return total
    }

    private fun hostsIn(body: String): List<String> =
        urlPattern.findAll(body).map { (it.groupValues[1].ifEmpty { it.groupValues[2] }).lowercase().removePrefix("www.") }.toList()

    private fun linkScore(host: String): Int = when {
        isTrusted(host) -> 0
        host in shorteners -> 2
        ipHost.matches(host) -> 2
        brandWords.any { host.contains(it) } -> 2
        riskyEndings.any { host.endsWith(it) } -> 2
        else -> 1
    }

    private fun isTrusted(host: String): Boolean =
        trustedDomains.any { host == it || host.endsWith(".$it") }
}
