package com.sortly.app.core

import org.junit.Assert.assertEquals
import org.junit.Test

class OtpDisplayTest {
    @Test fun sixDigitsSplitInThrees() = assertEquals("305 917", OtpDisplay.format("305917"))
    @Test fun eightDigitsSplitInFours() = assertEquals("1234 5678", OtpDisplay.format("12345678"))
    @Test fun otherLengthsStayWhole() {
        assertEquals("7731", OtpDisplay.format("7731"))
        assertEquals("12345", OtpDisplay.format("12345"))
    }
}
