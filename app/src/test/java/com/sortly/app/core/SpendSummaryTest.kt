package com.sortly.app.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class SpendSummaryTest {
    private fun debit(amount: Double, merchant: String, day: LocalDate) = Transaction(SpendDirection.DEBIT, amount, merchant, day)

    private val december = LocalDate.of(2026, 12, 1)
    private val all = listOf(
        debit(400.0, "Swiggy", december.plusDays(2)),
        debit(250.0, "Swiggy", december.plusDays(5)),
        debit(4200.0, "Amazon", december.plusDays(7)),
        Transaction(SpendDirection.CREDIT, 15000.0, "Acme Corp", december.plusDays(9)),
        debit(999.0, "Myntra", december.minusDays(3)),
    )

    @Test fun totalsOnlyTheChosenMonth() {
        val s = SpendSummary.forMonth(all, YearMonth.of(2026, 12))
        assertEquals(4850.0, s.spent, 0.0)
        assertEquals(15000.0, s.received, 0.0)
    }

    @Test fun ranksMerchantsByTotalSpent() {
        val s = SpendSummary.forMonth(all, YearMonth.of(2026, 12))
        assertEquals(listOf(MerchantTotal("Amazon", 4200.0), MerchantTotal("Swiggy", 650.0)), s.topMerchants)
    }

    @Test fun recentListsNewestFirstAndRespectsLimits() {
        val s = SpendSummary.forMonth(all, YearMonth.of(2026, 12), topCount = 1, recentCount = 2)
        assertEquals(1, s.topMerchants.size)
        assertEquals(listOf(december.plusDays(9), december.plusDays(7)), s.recent.map { it.date })
    }

    @Test fun emptyMonthIsZero() {
        val s = SpendSummary.forMonth(all, YearMonth.of(2027, 1))
        assertEquals(0.0, s.spent, 0.0)
        assertEquals(emptyList<Transaction>(), s.recent)
    }
}
