package com.sortly.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class AmountTest {
    @Test fun parsesRupeeFormats() {
        val cases = listOf(
            "Rs.1,240.00 debited" to 1240.0,
            "INR 18,430 due" to 18430.0,
            "Rs 349." to 349.0,
            "pay \u20B95,000 now" to 5000.0,
            "Rs.870 immediately" to 870.0,
        )
        for ((text, expected) in cases) assertEquals(text, listOf(expected), AmountParser.findAll(text))
    }

    @Test fun ignoresWordsEndingInRs() {
        assertEquals(emptyList<Double>(), AmountParser.findAll("in 24 hours 5 minutes"))
    }

    @Test fun picksAmountAfterLabel() {
        val label = Regex("(?i)total\\s+(?:amount\\s+)?due\\W{0,6}")
        val text = "Minimum Due Rs.920.00. Total Amount Due Rs.18,430.00"
        assertEquals(18430.0, AmountParser.firstAfter(text, label)!!, 0.0)
    }

    @Test fun formatsWithIndianGrouping() {
        assertEquals("\u20B9349", AmountFormat.rupees(349.0))
        assertEquals("\u20B91,240", AmountFormat.rupees(1240.0))
        assertEquals("\u20B918,430", AmountFormat.rupees(18430.0))
        assertEquals("\u20B918,43,000", AmountFormat.rupees(1843000.0))
        assertEquals("\u20B91,240.50", AmountFormat.rupees(1240.5))
    }
}
