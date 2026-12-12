package com.sortly.app.core

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object TripParser {
    private val flightWords = Regex("""(?i)\b(?:flight|indigo|vistara|air\s+india|spicejet|akasa)\b""")
    private val pnr = Regex("""(?i:pnr\s*(?:no\.?|number|is)?)\s*[:\-]?\s*(?!CONFIRMED|CANCELLED|STATUS)([A-Z0-9]{6,10})\b""")
    private val trainNumber = Regex("""(?i)\btrain\s*(?:no\.?|number|#)?\s*[:\-]?\s*(\d{5})\b""")
    private val flightNumber = Regex("""(?i)\bflight\s*(?:no\.?|number|#)?\s*[:\-]?\s*([A-Z0-9]{2})\s?(\d{3,4})\b""")
    private val bareFlightNumber = Regex("""\b(6E|UK|AI|SG|QP|IX|G8)\s?(\d{3,4})\b""")
    private val routePair = Regex("""\b([A-Z]{2,5})\s*(?:-|\u2013|>|\u2192|to)\s*([A-Z]{2,5})\b""")
    private val notStations = setOf("PNR", "DOJ", "DEP", "CNF", "RAC", "SL", "CC", "EC", "AC", "WL", "IST")
    private val coach = Regex("""(?i)\bcoach\s*[:\-]?\s*([A-Z]{1,2}\d{1,2})\b""")
    private val seat = Regex("""(?i)\b(?:seat|berth)(?:\s*(?:no\.?|number))?\s*[:\-]?\s*(\d{1,3}[A-Z]?)\b""")
    private val travelClass = Regex("""(?i)\b(?:class|cls)\s*[:\-]?\s*(1A|2A|3A|3E|SL|CC|EC|2S|FC)\b""")
    private val gate = Regex("""(?i)\bgate\s*[:\-]?\s*([A-Z]?\d{1,3}[A-Z]?)\b""")
    private val journeyKeyword = Regex("""(?i)(?:doj|date\s+of\s+journey|journey\s+date|dep(?:arture|arts?)?)\s*[:\-]?\s*""")
    private val onKeyword = Regex("""(?i)\bon\s*[:\-]?\s*""")
    private val departureTimeKeyword = Regex("""(?i)(?:dep(?:arture|arts?)?|etd|std)\s*(?:time)?\s*[:\-]?\s*""")
    private val statuses = listOf(
        Regex("""(?i)\bcancell?ed\b""") to "Cancelled",
        Regex("""(?i)chart\s+(?:has\s+been\s+)?prepared""") to "Chart prepared",
        Regex("""(?i)\bdelayed\b""") to "Delayed",
        Regex("""(?i)\bboarding\b""") to "Boarding",
        Regex("""(?i)\b(?:wl|rlwl|pqwl|gnwl)\s?/?\s?\d+|waitlist""") to "Waitlisted",
        Regex("""\bRAC\b""") to "RAC",
        Regex("""(?i)\b(?:confirmed|cnf|booked)\b""") to "Confirmed",
    )

    fun parse(body: String, received: LocalDate): ParsedItem? {
        val ticket = pnr.find(body)?.groupValues?.get(1)
        val flight = flightWords.containsMatchIn(body)
        val vehicle = if (flight) flightVehicle(body) else trainNumber.find(body)?.groupValues?.get(1)
        val route = route(body)
        if (ticket == null && (vehicle == null || route == null)) return null
        val date = DateParser.afterKeyword(body, journeyKeyword, received)
            ?: DateParser.afterKeyword(body, onKeyword, received)
            ?: DateParser.findAll(body, received).firstOrNull()?.date
        val time = TimeParser.afterKeyword(body, departureTimeKeyword) ?: TimeParser.first(body)
        val status = statuses.firstOrNull { it.first.containsMatchIn(body) }?.second
        val label = if (flight) "Flight" else "Train"
        return ParsedItem(
            key = ticket?.let { "trip:$it" } ?: "trip:$vehicle:$date",
            kind = if (flight) ReminderKind.FLIGHT else ReminderKind.TRAIN,
            title = vehicle?.let { "$label $it" } ?: label,
            titleIsGeneric = vehicle == null,
            dueDay = date,
            pnr = ticket,
            route = route,
            vehicle = vehicle,
            coach = coach.find(body)?.groupValues?.get(1)?.uppercase(),
            seat = seat.find(body)?.groupValues?.get(1)?.uppercase(),
            travelClass = travelClass.find(body)?.groupValues?.get(1)?.uppercase(),
            gate = gate.find(body)?.groupValues?.get(1)?.uppercase(),
            departure = date?.let { LocalDateTime.of(it, time ?: LocalTime.MIDNIGHT) },
            status = status,
            updateLabel = status,
        )
    }

    private fun flightVehicle(body: String): String? {
        val m = flightNumber.find(body) ?: bareFlightNumber.find(body) ?: return null
        return "${m.groupValues[1].uppercase()} ${m.groupValues[2]}"
    }

    private fun route(body: String): String? =
        routePair.findAll(body)
            .firstOrNull { it.groupValues[1] !in notStations && it.groupValues[2] !in notStations }
            ?.let { "${it.groupValues[1]} \u2192 ${it.groupValues[2]}" }
}
