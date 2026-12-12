package com.sortly.app.core

import java.time.LocalDate

object ItemExtractor {
    fun extract(address: String, body: String, received: LocalDate): ParsedItem? =
        when (Classifier.classify(address, body)) {
            Category.BILLS -> BillParser.parse(address, body, received)
            Category.TRAVEL, Category.TRANSACTIONS -> TripParser.parse(body, received)
            Category.DELIVERIES -> DeliveryParser.parse(address, body, received)
            else -> null
        }
}
