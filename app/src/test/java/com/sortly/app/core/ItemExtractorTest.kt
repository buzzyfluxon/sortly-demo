package com.sortly.app.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ItemExtractorTest {
    private val received = LocalDate.of(2026, 12, 12)

    @Test fun routesMessagesToTheRightParser() {
        assertEquals(ReminderKind.BILL, ItemExtractor.extract("JD-BSESBL", "Electricity bill Rs 1,240 is due on 14-Dec. Pay now.", received)?.kind)
        assertEquals(ReminderKind.DELIVERY, ItemExtractor.extract("AX-EKART", "Your order is out for delivery. Ekart, by 8 PM", received)?.kind)
        assertEquals(ReminderKind.TRAIN, ItemExtractor.extract("IRCTC", "PNR 4521873390 confirmed. Train 12301 HWH-NDLS on 14-Dec-26 Coach B2 Seat 34", received)?.kind)
    }

    @Test fun skipsPersonalOtpAndOfferMessages() {
        assertNull(ItemExtractor.extract("+919830012345", "Papa is asking about the train tickets", received))
        assertNull(ItemExtractor.extract("AX-PHONEPE", "305917 is your PhonePe verification code.", received))
        assertNull(ItemExtractor.extract("VK-OFFERZ", "Flat 50% off on all shoes. Limited time sale!", received))
    }
}
