package com.sortly.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClassifierTest {
    private fun check(expected: Category, address: String, body: String) =
        assertEquals("$address: $body", expected, Classifier.classify(address, body))

    @Test fun otpMessages() {
        check(Category.OTP, "AX-PHONEPE", "305917 is your PhonePe verification code. Valid for 10 minutes. Do not share it with anyone.")
        check(Category.OTP, "VM-AMAZON", "482913 is your Amazon OTP. Valid for 10 minutes.")
        check(Category.OTP, "AX-HDFCBK", "OTP for payment of Rs.5000 is 558201")
    }

    @Test fun personalMessages() {
        check(Category.PERSONAL, "+919830012345", "Sunday lunch at home. Bring Priya too")
        check(Category.PERSONAL, "+91 88000 11122", "Reached office, Maa")
    }

    @Test fun transactionMessages() {
        check(Category.TRANSACTIONS, "AX-HDFCBK", "Rs 1,240 debited from A/c XX4417 on 12-12-26 via UPI")
        check(Category.TRANSACTIONS, "AX-HDFCBK", "Rs 500 debited from A/c XX1234. Never share OTP")
    }

    @Test fun billMessages() {
        check(Category.BILLS, "JD-BSESBL", "Electricity bill Rs 1,240 is due on 14-Dec. Pay now.")
        check(Category.BILLS, "AX-JIOINF", "Your Jio plan expires on 14-Dec. Recharge now with Rs 349.")
    }

    @Test fun travelMessages() {
        check(Category.TRAVEL, "IRCTC", "PNR 4521873390 confirmed. Train 12301 HWH-NDLS Coach B2 Seat 34")
    }

    @Test fun deliveryMessages() {
        check(Category.DELIVERIES, "AX-EKART", "Your order is out for delivery. Ekart, by 8 PM")
    }

    @Test fun offerMessages() {
        check(Category.OFFERS, "VK-OFFERZ", "Flat 50% off on all shoes. Limited time sale!")
        check(Category.OFFERS, "AX-UNKNWN", "Hello from the team")
    }

    @Test fun scamMessages() {
        check(Category.SPAM, "VM-HDFCBN", "Your HDFC account will be blocked today. Update KYC immediately at http://hdfc-kyc-update.xyz/login")
        check(Category.SPAM, "+919000011122", "You have won Rs 25,00,000 in the KBC lucky draw. Claim your prize.")
        assertEquals(Category.OFFERS, Classifier.classify("VM-HDFCBN", "Your HDFC account will be blocked today. Update KYC immediately at http://hdfc-kyc-update.xyz/login", knownContact = true))
    }

    @Test fun otpBeatsScamRules() {
        check(Category.OTP, "AX-PHONEPE", "Your account will be blocked today. 305917 is your PhonePe verification code.")
    }

    @Test fun senderKinds() {
        assertTrue(Classifier.isPersonalSender("+919830012345"))
        assertFalse(Classifier.isPersonalSender("AX-HDFCBK"))
    }
}
