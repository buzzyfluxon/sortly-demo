package com.sortly.app.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScamDetectorTest {
    private fun scam(address: String, body: String) =
        assertTrue("$address: $body (score ${ScamDetector.score(address, body)})", ScamDetector.isScam(address, body))

    private fun legit(address: String, body: String) =
        assertFalse("$address: $body (score ${ScamDetector.score(address, body)})", ScamDetector.isScam(address, body))

    @Test fun fakeKycAndAccountThreats() {
        scam("VM-HDFCBN", "Dear customer, your HDFC account will be blocked today. Update KYC immediately at http://hdfc-kyc-update.xyz/login")
        scam("+919811122233", "Your account is suspended. Verify at http://192.168.4.5/verify")
        scam("AX-SBIYNO", "Your SBI YONO account is blocked. Update PAN at https://sbi-yono-kyc.com")
    }

    @Test fun electricityDisconnectionScam() {
        scam("+919876543210", "Dear consumer, your electricity will be disconnected tonight at 9:30 PM as previous month bill is not updated. Call 9876543210 immediately")
    }

    @Test fun prizeAndLotteryScams() {
        scam("+919000011122", "Congratulations! You have won Rs 25,00,000 in the KBC lucky draw. Call +91 98XXXXXXXX to claim your prize.")
        scam("AB-LUCKYX", "You are a lucky winner of an iPhone. Claim your reward now")
    }

    @Test fun jobAndInvestmentScams() {
        scam("+917000011122", "Part time job! Earn Rs 5000 daily from home. Join Telegram: https://t.me/earnjobs99")
        scam("+918000011122", "Guaranteed returns of 30% weekly. Join our VIP trading group on WhatsApp")
    }

    @Test fun fakeParcelScam() {
        scam("+919999900000", "Your package is on hold due to incomplete address. Update now: http://bit.ly/3xYzAb")
    }

    @Test fun genuineBankAndBillMessagesAreNotScams() {
        legit("AX-HDFCBK", "Rs 1,240 debited from A/c XX4417 on 12-12-26 via UPI. Not you? Call 18002586161")
        legit("AX-HDFCBK", "Your HDFC Bank card ending 1234 has been blocked as requested. Visit https://www.hdfcbank.com for help")
        legit("JD-BSESBL", "Electricity bill Rs 1,240 is due on 14-Dec. Pay at https://www.bsesdelhi.com")
        legit("AX-SBICRD", "Your SBI Card bill of Rs 4,200 is due on 14-Dec. Pay at https://www.sbicard.com/pay")
        legit("AX-AIRTEL", "Your Airtel plan expires today. Recharge at airtel.in/recharge")
    }

    @Test fun otpAndDeliveryMessagesAreNotScams() {
        legit("AX-PHONEPE", "305917 is your PhonePe verification code. Valid for 10 minutes. Do not share it with anyone.")
        legit("AX-EKART", "Your order is out for delivery. Ekart, by 8 PM. Track at https://www.flipkart.com/track")
    }

    @Test fun friendsAndOffersAreNotScams() {
        legit("+919830012345", "Check this out https://youtu.be/abc123")
        legit("+919830012345", "Congratulations on your new job! Dinner on me")
        legit("VK-OFFERZ", "Flat 50% off on all shoes. Shop now at https://bit.ly/shoesale")
    }

    @Test fun scoreIsZeroForPlainText() {
        assertEquals(0, ScamDetector.score("+919830012345", "Sunday lunch at home. Bring Priya too"))
    }
}
