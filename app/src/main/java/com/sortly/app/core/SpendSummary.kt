package com.sortly.app.core

import java.time.YearMonth

data class MerchantTotal(val merchant: String, val total: Double)

data class MonthSummary(
    val month: YearMonth,
    val spent: Double,
    val received: Double,
    val topMerchants: List<MerchantTotal>,
    val recent: List<Transaction>,
)

object SpendSummary {
    fun forMonth(all: List<Transaction>, month: YearMonth, topCount: Int = 5, recentCount: Int = 10): MonthSummary {
        val inMonth = all.filter { YearMonth.from(it.date) == month }
        val debits = inMonth.filter { it.direction == SpendDirection.DEBIT }
        val top = debits.groupBy { it.merchant }
            .map { (merchant, rows) -> MerchantTotal(merchant, rows.sumOf { it.amount }) }
            .sortedByDescending { it.total }
            .take(topCount)
        return MonthSummary(
            month = month,
            spent = debits.sumOf { it.amount },
            received = inMonth.filter { it.direction == SpendDirection.CREDIT }.sumOf { it.amount },
            topMerchants = top,
            recent = inMonth.sortedByDescending { it.date }.take(recentCount),
        )
    }
}
