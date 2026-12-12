package com.sortly.app.core

import java.time.LocalDate

enum class SpendDirection { DEBIT, CREDIT }

data class Transaction(
    val direction: SpendDirection,
    val amount: Double,
    val merchant: String,
    val date: LocalDate,
)
