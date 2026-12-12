package com.sortly.app.core

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TripParserTest {
    private val received = LocalDate.of(2026, 12, 8)

    @Test fun parsesTrainTicket() {
        val item = TripParser.parse(
            "Booking Confirmed! PNR 4521873390 for Train 12301 HWH-NDLS on 14-Dec-26 Dep 16:55 Class 3A. Coach B2 Seat 34.",
            received,
        )!!
        assertEquals(ReminderKind.TRAIN, item.kind)
        assertEquals("Train 12301", item.title)
        assertEquals("trip:4521873390", item.key)
        assertEquals("HWH \u2192 NDLS", item.route)
        assertEquals(LocalDateTime.of(2026, 12, 14, 16, 55), item.departure)
        assertEquals("3A", item.travelClass)
        assertEquals("B2", item.coach)
        assertEquals("34", item.seat)
        assertEquals("Confirmed", item.status)
    }

    @Test fun parsesFlightTicket() {
        val item = TripParser.parse(
            "IndiGo: Flight 6E 512 CCU-BLR on 11Dec26 departs 10:15. PNR XK4T9Q. Gate 14. Seat 12A. Web check-in open.",
            received,
        )!!
        assertEquals(ReminderKind.FLIGHT, item.kind)
        assertEquals("Flight 6E 512", item.title)
        assertEquals("trip:XK4T9Q", item.key)
        assertEquals("CCU \u2192 BLR", item.route)
        assertEquals(LocalDateTime.of(2026, 12, 11, 10, 15), item.departure)
        assertEquals("14", item.gate)
        assertEquals("12A", item.seat)
    }

    @Test fun chartPreparedUpdatesTheSameTrip() {
        val booking = TripParser.parse("Booking Confirmed! PNR 4521873390 Train 12301 HWH-NDLS on 14-Dec-26 Dep 16:55", received)!!
        val chart = TripParser.parse("Chart prepared for PNR 4521873390. Coach B2 Seat 34 CNF", received)!!
        assertEquals(booking.key, chart.key)
        assertEquals("Chart prepared", chart.status)
        assertEquals("Chart prepared", chart.updateLabel)
        assertEquals("B2", chart.coach)
        assertNull(chart.departure)
    }

    @Test fun cancellationIsReported() {
        val item = TripParser.parse("Your ticket for PNR 4521873390 is cancelled. Refund in 5 days.", received)!!
        assertEquals("Cancelled", item.status)
    }

    @Test fun ignoresMessagesWithoutTicketDetails() {
        assertNull(TripParser.parse("Train tickets now on offer. Book today!", received))
    }
}
