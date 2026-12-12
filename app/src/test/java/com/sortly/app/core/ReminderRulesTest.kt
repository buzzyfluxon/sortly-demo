package com.sortly.app.core

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderRulesTest {
    private val today = LocalDate.of(2026, 12, 12)

    @Test fun billsStayUntilDueDatePasses() {
        assertTrue(ReminderRules.isVisible(ReminderKind.BILL, null, today, today.minusDays(5), today))
        assertTrue(ReminderRules.isVisible(ReminderKind.BILL, null, today.plusDays(9), today, today))
        assertFalse(ReminderRules.isVisible(ReminderKind.BILL, null, today.minusDays(1), today.minusDays(9), today))
        assertFalse(ReminderRules.isVisible(ReminderKind.BILL, null, null, today, today))
    }

    @Test fun deliveredItemsFadeAfterADay() {
        assertTrue(ReminderRules.isVisible(ReminderKind.DELIVERY, DeliveryStage.DELIVERED, today, today.minusDays(1), today))
        assertFalse(ReminderRules.isVisible(ReminderKind.DELIVERY, DeliveryStage.DELIVERED, today.minusDays(4), today.minusDays(4), today))
    }

    @Test fun lateDeliveriesStayForThreeDays() {
        assertTrue(ReminderRules.isVisible(ReminderKind.DELIVERY, DeliveryStage.SHIPPED, today.minusDays(3), today.minusDays(6), today))
        assertFalse(ReminderRules.isVisible(ReminderKind.DELIVERY, DeliveryStage.SHIPPED, today.minusDays(4), today.minusDays(9), today))
        assertTrue(ReminderRules.isVisible(ReminderKind.DELIVERY, DeliveryStage.SHIPPED, null, today.minusDays(2), today))
        assertFalse(ReminderRules.isVisible(ReminderKind.DELIVERY, DeliveryStage.SHIPPED, null, today.minusDays(11), today))
    }

    @Test fun badgesReadNaturally() {
        assertEquals("Overdue", ReminderRules.badge(-1))
        assertEquals("Today", ReminderRules.badge(0))
        assertEquals("Tomorrow", ReminderRules.badge(1))
        assertEquals("In 4 days", ReminderRules.badge(4))
    }

    @Test fun countsDaysAndDueSoon() {
        assertEquals(4L, ReminderRules.daysUntil(today.plusDays(4), today))
        assertTrue(ReminderRules.isDueSoon(0))
        assertTrue(ReminderRules.isDueSoon(2))
        assertFalse(ReminderRules.isDueSoon(3))
        assertFalse(ReminderRules.isDueSoon(-1))
    }

    @Test fun remindersFireAtNineInTheMorning() {
        val due = LocalDate.of(2026, 12, 14)
        val now = LocalDateTime.of(2026, 12, 12, 10, 0)
        assertEquals(LocalDateTime.of(2026, 12, 13, 9, 0), ReminderSchedule.triggerAt(due, ReminderPhase.DAY_BEFORE, now))
        assertEquals(LocalDateTime.of(2026, 12, 14, 9, 0), ReminderSchedule.triggerAt(due, ReminderPhase.DUE_DAY, now))
    }

    @Test fun pastTriggersAreDropped() {
        val due = LocalDate.of(2026, 12, 13)
        val now = LocalDateTime.of(2026, 12, 12, 10, 0)
        assertNull(ReminderSchedule.triggerAt(due, ReminderPhase.DAY_BEFORE, now))
        assertEquals(LocalDateTime.of(2026, 12, 13, 9, 0), ReminderSchedule.triggerAt(due, ReminderPhase.DUE_DAY, now))
    }

    @Test fun notificationTextMatchesTheKind() {
        assertEquals("\u20B91,240 due tomorrow", ReminderText.compose(ReminderKind.BILL, "BSES electricity bill", 1240.0, ReminderPhase.DAY_BEFORE).body)
        assertEquals("Due today", ReminderText.compose(ReminderKind.BILL, "Bill", null, ReminderPhase.DUE_DAY).body)
        assertEquals("Plan ends today", ReminderText.compose(ReminderKind.RECHARGE, "Jio recharge", 349.0, ReminderPhase.DUE_DAY).body)
        assertEquals("Departs tomorrow", ReminderText.compose(ReminderKind.TRAIN, "Train 12301", null, ReminderPhase.DAY_BEFORE).body)
        assertEquals("Expected today", ReminderText.compose(ReminderKind.DELIVERY, "Ekart delivery", null, ReminderPhase.DUE_DAY).body)
    }
}
