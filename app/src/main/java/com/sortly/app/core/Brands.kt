package com.sortly.app.core

object Brands {
    private val patterns = listOf(
        "Jio" to """jio""",
        "Airtel" to """airtel""",
        "Vodafone Idea" to """vodafone(?:\s+idea)?""",
        "BSNL" to """bsnl""",
        "HDFC Bank" to """hdfc\s+bank""",
        "ICICI Bank" to """icici\s+bank""",
        "SBI Card" to """sbi\s+card""",
        "Axis Bank" to """axis\s+bank""",
        "Tata Power" to """tata\s+power""",
        "BSES" to """bses""",
        "Adani Electricity" to """adani\s+electricity""",
        "MSEDCL" to """msedcl""",
        "BESCOM" to """bescom""",
        "LIC" to """lic""",
        "Bajaj Finance" to """bajaj\s+finance""",
        "Amazon" to """amazon""",
        "Flipkart" to """flipkart""",
        "Myntra" to """myntra""",
        "Meesho" to """meesho""",
        "Nykaa" to """nykaa""",
        "Swiggy" to """swiggy""",
        "Zomato" to """zomato""",
        "Ekart" to """ekart""",
        "Delhivery" to """delhivery""",
        "Blue Dart" to """blue\s?dart""",
        "DTDC" to """dtdc""",
        "Xpressbees" to """xpressbees""",
        "Ecom Express" to """ecom\s+express""",
        "India Post" to """india\s+post""",
        "Shadowfax" to """shadowfax""",
    ).map { (name, source) -> name to Regex("""(?i)\b$source\b""") }

    fun find(text: String): String? =
        patterns.mapNotNull { (name, regex) -> regex.find(text)?.let { it.range.first to name } }
            .minByOrNull { it.first }?.second
}
