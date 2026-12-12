package com.sortly.app.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BillParserTest {
    private val received = LocalDate.of(2026, 12, 12)

    private data class Case(
        val address: String,
        val body: String,
        val kind: ReminderKind,
        val title: String,
        val amount: Double?,
        val due: LocalDate,
        val lastFour: String? = null,
    )

    private val cases = listOf(
        Case("JD-BSESBL", "Electricity bill Rs 1,240 is due on 14-Dec. Pay now.",
            ReminderKind.BILL, "BSES electricity bill", 1240.0, LocalDate.of(2026, 12, 14)),
        Case("AX-JIOINF", "Your Jio plan expires on 14-Dec. Recharge now with Rs 349.",
            ReminderKind.RECHARGE, "Jio recharge", 349.0, LocalDate.of(2026, 12, 14)),
        Case("AX-HDFCBK", "HDFC Bank Credit Card XX4417 statement: Total Amount Due Rs.18,430.00, Minimum Due Rs.920.00 due on 14/12/2026.",
            ReminderKind.BILL, "HDFC Bank credit card", 18430.0, LocalDate.of(2026, 12, 14), "4417"),
        Case("VM-AIRTEL", "Airtel: Your postpaid bill of INR 1,099 is due on 20 Dec 2026.",
            ReminderKind.BILL, "Airtel mobile bill", 1099.0, LocalDate.of(2026, 12, 20)),
        Case("AD-LICIND", "Dear Customer, your LIC premium of Rs 5,000 is due on 05-Jan-27.",
            ReminderKind.BILL, "LIC insurance premium", 5000.0, LocalDate.of(2027, 1, 5)),
    )

    @Test fun parsesRealisticBills() {
        for (c in cases) {
            val item = BillParser.parse(c.address, c.body, received)
            assertEquals(c.body, c.kind, item?.kind)
            assertEquals(c.body, c.title, item?.title)
            assertEquals(c.body, c.amount, item?.amount)
            assertEquals(c.body, c.due, item?.dueDay)
            assertEquals(c.body, c.lastFour, item?.lastFour)
        }
    }

    @Test fun sameBillGivesSameKey() {
        val a = BillParser.parse("JD-BSESBL", "Electricity bill Rs 1,240 is due on 14-Dec. Pay now.", received)
        val b = BillParser.parse("JD-BSESBL", "Reminder: electricity bill Rs 1,240 due on 14-Dec", received)
        assertEquals(a?.key, b?.key)
    }

    @Test fun skipsMessagesWithoutDueDate() {
        assertNull(BillParser.parse("JD-BSESBL", "Your electricity bill is generated. Pay now.", received))
    }

    @Test fun skipsPaymentConfirmations() {
        assertNull(BillParser.parse("JD-BSESBL", "Payment of Rs 1,240 received on 12-Dec. Thank you for your payment.", received))
    }
}
