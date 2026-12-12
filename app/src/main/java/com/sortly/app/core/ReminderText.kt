package com.sortly.app.core

data class ReminderMessage(val title: String, val body: String)

object ReminderText {
    fun compose(kind: ReminderKind, title: String, amount: Double?, phase: ReminderPhase): ReminderMessage {
        val day = if (phase == ReminderPhase.DAY_BEFORE) "tomorrow" else "today"
        val body = when (kind) {
            ReminderKind.BILL -> if (amount != null) "${AmountFormat.rupees(amount)} due $day" else "Due $day"
            ReminderKind.RECHARGE -> "Plan ends $day"
            ReminderKind.DELIVERY -> "Expected $day"
            ReminderKind.TRAIN, ReminderKind.FLIGHT -> "Departs $day"
        }
        return ReminderMessage(title, body)
    }
}
