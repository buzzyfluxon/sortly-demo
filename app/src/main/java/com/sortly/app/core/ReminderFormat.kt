package com.sortly.app.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object ReminderFormat {
    private val dayPattern = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    private val timePattern = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())

    fun day(date: LocalDate): String = date.format(dayPattern)

    fun time(time: LocalTime): String = time.format(timePattern)

    fun dayTime(at: LocalDateTime): String =
        if (at.toLocalTime() == LocalTime.MIDNIGHT) day(at.toLocalDate()) else "${day(at.toLocalDate())}, ${time(at.toLocalTime())}"
}
