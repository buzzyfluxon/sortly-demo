package com.sortly.app.core

import java.time.LocalDate

object DeliveryParser {
    private val delivered = Regex(
        """(?i)(?:has been|was|is|successfully|been)\s+delivered|delivered\s+successfully|(?:order|parcel|package|shipment|item)\s+delivered"""
    )
    private val outToday = Regex("""(?i)out\s+for\s+delivery|will\s+be\s+delivered\s+today|arriving\s+today|delivery\s+today""")
    private val shipped = Regex("""(?i)\b(?:shipped|dispatched|on\s+the\s+way|in\s+transit|picked\s+up)\b""")
    private val ordered = Regex("""(?i)\b(?:placed|confirmed|order\s+received|thank\s+you\s+for\s+(?:your\s+)?order)\b""")
    private val expectedKeyword = Regex(
        """(?i)(?:deliver(?:y|ed)?|expected|arriv(?:es?|ing)|reach(?:es)?)\s*(?:by|on|date|before)?\s*[:\-]?\s*"""
    )
    private val itemName = Regex("""["'\u2018\u201C]([^"'\u2019\u201D]{3,60})["'\u2019\u201D]""")
    private val trackingId = Regex(
        """(?i)\b(?:awb|tracking(?:\s+(?:id|no\.?|number))?|order(?:\s+(?:id|no\.?|number))?)\s*[:#]?\s*#?(?=[A-Z0-9-]*\d)([A-Z0-9-]{6,20})\b"""
    )
    private val byTime = Regex("""(?i)\bby\s+(\d{1,2}(?::\d{2})?\s*[ap]m)""")

    fun parse(address: String, body: String, received: LocalDate): ParsedItem? {
        val stage = when {
            delivered.containsMatchIn(body) -> DeliveryStage.DELIVERED
            outToday.containsMatchIn(body) -> DeliveryStage.OUT_TODAY
            shipped.containsMatchIn(body) -> DeliveryStage.SHIPPED
            ordered.containsMatchIn(body) -> DeliveryStage.ORDERED
            else -> return null
        }
        val seller = Brands.find(body) ?: SenderName.display(address)
        val item = itemName.find(body)?.groupValues?.get(1)?.trim()
        val tracking = trackingId.find(body)?.groupValues?.get(1)
        val due = when (stage) {
            DeliveryStage.DELIVERED, DeliveryStage.OUT_TODAY -> received
            else -> DateParser.afterKeyword(body, expectedKeyword, received)
        }
        return ParsedItem(
            key = "delivery:${(tracking ?: seller).lowercase()}",
            kind = ReminderKind.DELIVERY,
            title = item ?: "$seller delivery",
            titleIsGeneric = item == null,
            subtitle = seller,
            dueDay = due,
            stage = stage,
            status = byTime.find(body)?.groupValues?.get(1)?.uppercase()?.replace(Regex("""\s+"""), " "),
        )
    }
}
