package com.sortly.app.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DeliveryParserTest {
    private val received = LocalDate.of(2026, 12, 12)

    private data class Case(
        val address: String,
        val body: String,
        val stage: DeliveryStage,
        val title: String,
        val seller: String,
        val due: LocalDate?,
    )

    private val cases = listOf(
        Case("AX-EKART", "Your order is out for delivery. Ekart, by 8 PM",
            DeliveryStage.OUT_TODAY, "Ekart delivery", "Ekart", received),
        Case("VM-AMAZON", "Your Amazon order of 'boAt Airdopes' has been shipped. Delivery by 14-Dec.",
            DeliveryStage.SHIPPED, "boAt Airdopes", "Amazon", LocalDate.of(2026, 12, 14)),
        Case("AX-FLPKRT", "Flipkart: Order #OD123456789 confirmed. Expected delivery 16 Dec 2026.",
            DeliveryStage.ORDERED, "Flipkart delivery", "Flipkart", LocalDate.of(2026, 12, 16)),
        Case("VK-DLHVRY", "Delhivery: Your package with AWB 1234567890 is out for delivery today.",
            DeliveryStage.OUT_TODAY, "Delhivery delivery", "Delhivery", received),
        Case("AX-FLPKRT", "Your order has been delivered. Thanks for shopping with Flipkart",
            DeliveryStage.DELIVERED, "Flipkart delivery", "Flipkart", received),
    )

    @Test fun parsesRealisticDeliveries() {
        for (c in cases) {
            val item = DeliveryParser.parse(c.address, c.body, received)
            assertEquals(c.body, c.stage, item?.stage)
            assertEquals(c.body, c.title, item?.title)
            assertEquals(c.body, c.seller, item?.subtitle)
            assertEquals(c.body, c.due, item?.dueDay)
        }
    }

    @Test fun readsDeliveryTime() {
        assertEquals("8 PM", DeliveryParser.parse("AX-EKART", "Your order is out for delivery. Ekart, by 8 PM", received)?.status)
    }

    @Test fun willBeDeliveredIsNotDelivered() {
        val item = DeliveryParser.parse("VM-AMAZON", "Your order has been shipped and will be delivered by 14-Dec.", received)
        assertEquals(DeliveryStage.SHIPPED, item?.stage)
    }

    @Test fun trackingIdKeepsStagesTogether() {
        val shipped = DeliveryParser.parse("VK-DLHVRY", "Delhivery: Your package AWB 1234567890 has been shipped.", received)
        val out = DeliveryParser.parse("VK-DLHVRY", "Delhivery: Your package with AWB 1234567890 is out for delivery today.", received)
        assertEquals(shipped?.key, out?.key)
    }

    @Test fun ignoresUnrelatedMessages() {
        assertNull(DeliveryParser.parse("AX-EKART", "Rate your last order with us", received))
    }
}
