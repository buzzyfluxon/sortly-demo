package com.sortly.app.ui

import android.content.Intent
import android.provider.CalendarContract
import com.sortly.app.data.ReminderEntity
import com.sortly.app.data.departureTime
import java.time.ZoneId

private const val TRIP_HOLD_MS = 60 * 60 * 1000L

fun calendarIntent(trip: ReminderEntity): Intent? {
    val start = trip.departureTime?.atZone(ZoneId.systemDefault())?.toInstant()?.toEpochMilli() ?: return null
    val title = listOfNotNull(trip.title, trip.route).joinToString(" ")
    val notes = listOfNotNull(trip.pnr?.let { "PNR $it" }, trip.coach?.let { "Coach $it" }, trip.seat?.let { "Seat $it" })
        .joinToString(", ")
    return Intent(Intent.ACTION_INSERT)
        .setData(CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.Events.TITLE, title)
        .putExtra(CalendarContract.Events.DESCRIPTION, notes)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + TRIP_HOLD_MS)
}
