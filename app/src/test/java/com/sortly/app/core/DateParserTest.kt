package com.sortly.app.core

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DateParserTest {
    private val reference = LocalDate.of(2026, 12, 12)
    private val due = Regex("(?i)due\\s+on\\s*")

    private fun firstDate(text: String): LocalDate? = DateParser.findAll(text, reference).firstOrNull()?.date

    @Test fun parsesIndianFormats() {
        val cases = listOf(
            "pay by 14-Dec-26" to LocalDate.of(2026, 12, 14),
            "pay by 14/12/2026" to LocalDate.of(2026, 12, 14),
            "pay by 14-12-26" to LocalDate.of(2026, 12, 14),
            "pay by 14 Dec 2026" to LocalDate.of(2026, 12, 14),
            "pay by 14th Dec" to LocalDate.of(2026, 12, 14),
            "departs 11Dec26 10:15" to LocalDate.of(2026, 12, 11),
            "on 05-Jan-27" to LocalDate.of(2027, 1, 5),
        )
        for ((text, expected) in cases) assertEquals(text, expected, firstDate(text))
    }

    @Test fun missingYearRollsForward() {
        assertEquals(LocalDate.of(2027, 1, 5), DateParser.findAll("due 05-Jan", reference).first().date)
        assertEquals(LocalDate.of(2026, 12, 10), DateParser.findAll("due 10-Dec", reference).first().date)
    }

    @Test fun ignoresInvalidDates() {
        assertNull(firstDate("call 99/99/2026"))
        assertNull(firstDate("by 8 PM"))
    }

    @Test fun clockTimeIsNotTakenAsYear() {
        assertEquals(LocalDate.of(2026, 12, 14), firstDate("14 Dec 10 PM"))
    }

    @Test fun findsDateAfterKeyword() {
        val text = "Statement 01-12-26. Minimum due Rs 920 due on 14/12/2026"
        assertEquals(LocalDate.of(2026, 12, 14), DateParser.afterKeyword(text, due, reference))
        assertNull(DateParser.afterKeyword("Statement 01-12-26", due, reference))
    }
}
