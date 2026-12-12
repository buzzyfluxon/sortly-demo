package com.sortly.app.core

object AmountFormat {
    private const val RUPEE = "\u20B9"

    fun rupees(amount: Double): String {
        val totalPaise = Math.round(amount * 100)
        val whole = totalPaise / 100
        val paise = (totalPaise % 100).toInt()
        val grouped = group(whole)
        return if (paise == 0) "$RUPEE$grouped" else "$RUPEE$grouped.${paise.toString().padStart(2, '0')}"
    }

    private fun group(n: Long): String {
        val digits = n.toString()
        if (digits.length <= 3) return digits
        val head = digits.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
        return head + "," + digits.takeLast(3)
    }
}
