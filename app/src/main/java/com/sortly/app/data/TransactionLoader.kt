package com.sortly.app.data

import com.sortly.app.core.Category
import com.sortly.app.core.Classifier
import com.sortly.app.core.Transaction
import com.sortly.app.core.TransactionParser
import java.time.Instant
import java.time.ZoneId

fun loadTransactions(repo: SmsRepository): List<Transaction> {
    val zone = ZoneId.systemDefault()
    return repo.inbox().mapNotNull { m ->
        if (Classifier.classify(m.address, m.body) != Category.TRANSACTIONS) return@mapNotNull null
        TransactionParser.parse(m.address, m.body, Instant.ofEpochMilli(m.date).atZone(zone).toLocalDate())
    }
}
