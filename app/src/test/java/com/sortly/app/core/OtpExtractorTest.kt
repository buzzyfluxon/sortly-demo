package com.sortly.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OtpExtractorTest {
    @Test fun phonepe() = assertEquals("305917",
        OtpExtractor.extract("305917 is your PhonePe verification code. Valid for 10 minutes. Do not share it with anyone."))
    @Test fun amazon() = assertEquals("482913",
        OtpExtractor.extract("482913 is your Amazon OTP. Valid for 10 minutes."))
    @Test fun codeAfterWord() = assertEquals("7731",
        OtpExtractor.extract("Your OTP is 7731. Do not share."))
    @Test fun skipsAmount() = assertEquals("558201",
        OtpExtractor.extract("OTP for payment of Rs.5000 is 558201"))
    @Test fun billIsNotOtp() = assertNull(OtpExtractor.extract("Electricity bill Rs 1,240 due in 2 days."))
    @Test fun noKeyword() = assertNull(OtpExtractor.extract("Your order 123456 is out for delivery."))
}
