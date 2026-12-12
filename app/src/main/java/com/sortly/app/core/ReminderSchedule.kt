package com.sortly.app.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class ReminderPhase { DAY_BEFORE, DUE_DAY }

object ReminderSchedule {
    private val morning = LocalTime.of(9, 0)

    fun triggerAt(due: LocalDate, phase: ReminderPhase, now: LocalDateTime): LocalDateTime? {
        val day = if (phase == ReminderPhase.DAY_BEFORE) due.minusDays(1) else due
        val at = day.atTime(morning)
        return if (at.isAfter(now)) at else null
    }
}
