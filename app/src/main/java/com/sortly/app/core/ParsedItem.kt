package com.sortly.app.core

import java.time.LocalDate
import java.time.LocalDateTime

data class ParsedItem(
    val key: String,
    val kind: ReminderKind,
    val title: String,
    val titleIsGeneric: Boolean = false,
    val subtitle: String? = null,
    val amount: Double? = null,
    val dueDay: LocalDate? = null,
    val lastFour: String? = null,
    val stage: DeliveryStage? = null,
    val pnr: String? = null,
    val route: String? = null,
    val vehicle: String? = null,
    val coach: String? = null,
    val seat: String? = null,
    val travelClass: String? = null,
    val gate: String? = null,
    val departure: LocalDateTime? = null,
    val status: String? = null,
    val updateLabel: String? = null,
)
