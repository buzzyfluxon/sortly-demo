package com.sortly.app.data

import com.sortly.app.core.DeliveryStage
import com.sortly.app.core.ParsedItem
import com.sortly.app.core.ReminderKind
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

val ReminderEntity.kindValue: ReminderKind get() = ReminderKind.valueOf(kind)

val ReminderEntity.stageValue: DeliveryStage? get() = stage?.let { DeliveryStage.valueOf(it) }

val ReminderEntity.dueDate: LocalDate? get() = dueDay?.let { LocalDate.ofEpochDay(it) }

val ReminderEntity.departureTime: LocalDateTime? get() = departure?.let { LocalDateTime.parse(it) }

val ReminderEntity.updatedDate: LocalDate
    get() = Instant.ofEpochMilli(updatedAt).atZone(ZoneId.systemDefault()).toLocalDate()

fun ParsedItem.toEntity(existing: ReminderEntity?, messageId: Long, address: String, dateMillis: Long): ReminderEntity =
    ReminderEntity(
        id = existing?.id ?: 0,
        itemKey = key,
        kind = kind.name,
        title = if (titleIsGeneric && existing != null) existing.title else title,
        subtitle = subtitle ?: existing?.subtitle,
        amount = amount ?: existing?.amount,
        dueDay = dueDay?.toEpochDay() ?: existing?.dueDay,
        lastFour = lastFour ?: existing?.lastFour,
        stage = laterStage(existing?.stage, stage?.name),
        pnr = pnr ?: existing?.pnr,
        route = route ?: existing?.route,
        vehicle = vehicle ?: existing?.vehicle,
        coach = coach ?: existing?.coach,
        seat = seat ?: existing?.seat,
        travelClass = travelClass ?: existing?.travelClass,
        gate = gate ?: existing?.gate,
        departure = departure?.toString() ?: existing?.departure,
        status = status ?: existing?.status,
        sourceMessageId = messageId,
        sourceAddress = address,
        updatedAt = dateMillis,
    )

private fun laterStage(old: String?, new: String?): String? {
    if (old == null) return new
    if (new == null) return old
    return if (DeliveryStage.valueOf(new).ordinal >= DeliveryStage.valueOf(old).ordinal) new else old
}
