package com.sortly.app.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit

object ReminderRules {
    private const val DELIVERY_GRACE_DAYS = 3L
    private const val UNDATED_DELIVERY_DAYS = 7L

    fun isVisible(kind: ReminderKind, stage: DeliveryStage?, due: LocalDate?, updated: LocalDate, today: LocalDate): Boolean {
        if (kind != ReminderKind.DELIVERY) return due != null && !due.isBefore(today)
        if (stage == DeliveryStage.DELIVERED) return !updated.isBefore(today.minusDays(1))
        val expected = due ?: updated.plusDays(UNDATED_DELIVERY_DAYS)
        return !expected.isBefore(today.minusDays(DELIVERY_GRACE_DAYS))
    }

    fun daysUntil(due: LocalDate, today: LocalDate): Long = ChronoUnit.DAYS.between(today, due)

    fun isDueSoon(days: Long): Boolean = days in 0L..2L

    fun badge(days: Long): String = when {
        days < 0 -> "Overdue"
        days == 0L -> "Today"
        days == 1L -> "Tomorrow"
        else -> "In $days days"
    }
}
