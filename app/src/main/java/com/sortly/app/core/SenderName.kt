package com.sortly.app.core

object SenderName {
    private val known = mapOf(
        "BSESBL" to "BSES",
        "BSESYP" to "BSES",
        "JIOINF" to "Jio",
        "JIOPAY" to "Jio",
        "HDFCBK" to "HDFC Bank",
        "ICICIB" to "ICICI Bank",
        "AXISBK" to "Axis Bank",
        "SBICRD" to "SBI Card",
        "ATLPAY" to "Airtel",
        "AIRTEL" to "Airtel",
        "TATAPW" to "Tata Power",
    )
    private val prefix = Regex("^[A-Za-z]{2}-")
    private val suffix = Regex("-[A-Za-z]$")

    fun display(address: String): String {
        val core = address.trim().replace(prefix, "").replace(suffix, "").uppercase()
        return known[core] ?: core.lowercase().replaceFirstChar { it.uppercase() }
    }
}
