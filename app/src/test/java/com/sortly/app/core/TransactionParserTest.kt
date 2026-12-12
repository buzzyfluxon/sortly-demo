package com.sortly.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class TransactionParserTest {
    private val day = LocalDate.of(2026, 12, 12)

    private data class Case(val address: String, val body: String, val direction: SpendDirection, val amount: Double, val merchant: String)

    @Test fun parsesDebitsAndCredits() {
        val cases = listOf(
            Case("AX-HDFCBK", "Rs 1,240 debited from A/c XX4417 on 12-12-26 via UPI to VPA swiggy@ybl. Ref 441233", SpendDirection.DEBIT, 1240.0, "Swiggy"),
            Case("AX-HDFCBK", "Sent Rs.500.00 from HDFC Bank A/c *4417 to RAHUL SHARMA on 12/12/26. UPI Ref 123456", SpendDirection.DEBIT, 500.0, "Rahul Sharma"),
            Case("AX-HDFCBK", "Rs 4,200 spent on HDFC Bank Card XX1234 at AMAZON on 12-12-26", SpendDirection.DEBIT, 4200.0, "Amazon"),
            Case("AX-HDFCBK", "Rs 15,000 credited to A/c XX4417 on 12-12-26 by UPI from ACME CORP. Avl bal Rs 50,000", SpendDirection.CREDIT, 15000.0, "Acme Corp"),
            Case("AX-HDFCBK", "Refund of Rs 799 processed to your A/c XX4417", SpendDirection.CREDIT, 799.0, "HDFC Bank"),
            Case("AX-ICICIB", "INR 18,430.50 withdrawn from ATM on 12-12-26", SpendDirection.DEBIT, 18430.5, "ICICI Bank"),
        )
        for (c in cases) {
            val t = TransactionParser.parse(c.address, c.body, day)
            assertEquals(c.body, Transaction(c.direction, c.amount, c.merchant, day), t)
        }
    }

    @Test fun ignoresMessagesThatAreNotCompletedTransactions() {
        val bodies = listOf(
            "Rs 500 will be debited on 14-Dec for your SIP mandate",
            "OTP for payment of Rs.5000 is 558201",
            "Your Airtel plan expires on 14-Dec. Recharge now with Rs 349",
            "Payment of Rs 300 failed. Please retry",
            "Debited from your account but no amount here",
        )
        for (b in bodies) assertNull(b, TransactionParser.parse("AX-HDFCBK", b, day))
    }
}
