package com.sortly.app.data

import com.sortly.app.core.AmountFormat
import com.sortly.app.core.DeliveryStage
import com.sortly.app.core.ReminderFormat
import com.sortly.app.core.ReminderKind
import com.sortly.app.core.ReminderRules
import java.time.LocalDate

fun buildTodayItems(reminders: List<ReminderEntity>, today: LocalDate): List<TodayItem> =
    reminders.mapNotNull { todayEntry(it, today) }.sortedBy { it.first }.map { it.second }

private fun todayEntry(r: ReminderEntity, today: LocalDate): Pair<Long, TodayItem>? {
    val due = r.dueDate ?: return null
    val kind = r.kindValue
    val stage = r.stageValue
    if (stage == DeliveryStage.DELIVERED || !ReminderRules.isVisible(kind, stage, due, r.updatedDate, today)) return null
    val days = ReminderRules.daysUntil(due, today)
    if (!ReminderRules.isDueSoon(days)) return null
    val dayWord = ReminderRules.badge(days).replaceFirstChar { it.lowercase() }
    val item = when (kind) {
        ReminderKind.BILL -> TodayItem(
            id = "r${r.id}", kind = TodayKind.BILL, title = r.title,
            headline = r.amount?.let { AmountFormat.rupees(it) } ?: "Due", detail = "Due $dayWord",
        )
        ReminderKind.RECHARGE -> TodayItem(
            id = "r${r.id}", kind = TodayKind.BILL, title = "${r.title} ends",
            headline = r.amount?.let { AmountFormat.rupees(it) } ?: "Plan ends", detail = "Ends $dayWord",
        )
        ReminderKind.DELIVERY -> TodayItem(
            id = "r${r.id}", kind = TodayKind.DELIVERY, title = r.title,
            headline = if (stage == DeliveryStage.OUT_TODAY) "Out for delivery" else "Arrives $dayWord",
            detail = listOfNotNull(r.subtitle, r.status).joinToString(" \u00B7 "),
        )
        ReminderKind.TRAIN, ReminderKind.FLIGHT -> TodayItem(
            id = "r${r.id}", kind = TodayKind.TRAVEL, title = r.title,
            headline = r.route ?: r.title,
            detail = listOfNotNull(r.departureTime?.toLocalTime()?.let { ReminderFormat.time(it) }, ReminderRules.badge(days))
                .joinToString(" \u00B7 "),
        )
    }
    return days to item
}
