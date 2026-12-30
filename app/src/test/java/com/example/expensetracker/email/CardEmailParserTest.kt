package com.example.expensetracker.email

import com.example.expensetracker.parser.Direction
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class CardEmailParserTest {
    private fun email(body: String, sender: String = "SBI Card <onlinesbicard@sbicard.com>", subject: String = "Transaction Alert for SBI Card") =
        CardEmail("test-id",sender,subject,body,0)
    private val sentence = "Rs.123.45 spent on your SBI Credit Card ending 1234 at EXAMPLE STORE on 30/12/26."
    @Test fun purchaseIgnoresPromotionalAmountsAndDisputeFooter() {
        val result = CardEmailParser.parse(email("Dear Cardholder, $sentence Trxn. not done by you? Report it. Exclusive offer: Rs.200 and above. Minimum Rs.2500. Fees may be due.")) as EmailParseResult.Purchase
        val t = result.value.transaction
        assertEquals(12345L,t.amountMinor);assertEquals(Direction.OUT,t.direction)
        assertEquals("EXAMPLE STORE",t.merchant);assertEquals("1234",t.accountSuffix)
        assertEquals(LocalDate.of(2026,12,30),result.value.date)
    }
    @Test fun supportsIndianAmountsFourDigitYearsAndMerchantPunctuation() {
        val result = CardEmailParser.parse(email("INR 1,23,456.78 spent on your SBI Credit Card ending XX1234 at TEST*SHOP / ONLINE on 05/11/2026.")) as EmailParseResult.Purchase
        assertEquals(12345678L,result.value.transaction.amountMinor)
        assertEquals("TEST*SHOP / ONLINE",result.value.transaction.merchant)
    }
    @Test fun repaymentOtpStatementsAndOtherSendersNeverBecomePurchases() {
        for(body in listOf("Payment of Rs.123.45 received for your credit card.","Your OTP is 123456.","Statement total due Rs.1234."))
            assertTrue(CardEmailParser.parse(email(body)) is EmailParseResult.Skipped)
        assertTrue(CardEmailParser.parse(email(sentence,"SBI <attacker@example.com>")) is EmailParseResult.Skipped)
        assertTrue(CardEmailParser.parse(email(sentence,"onlinesbicard@sbicard.com.example.com")) is EmailParseResult.Skipped)
        assertTrue(CardEmailParser.parse(email(sentence,subject="An offer for you")) is EmailParseResult.Skipped)
    }
    @Test fun invalidAmountsDatesAndMultiplePurchasesNeedAttention() {
        for(body in listOf(sentence.replace("123.45","0.00"),sentence.replace("123.45","1,23.45"),sentence.replace("30/12/26","31/02/26"),"$sentence $sentence"))
            assertTrue(body,CardEmailParser.parse(email(body)) is EmailParseResult.Skipped)
    }
    @Test fun nonFinalStatusDoesNotImportEvenWithPurchaseWording() {
        for(status in listOf("Pending", "Failed", "Reversed", "Refund"))
            assertTrue(CardEmailParser.parse(email(sentence,subject="$status Transaction Alert")) is EmailParseResult.Skipped)
    }
    @Test fun evidenceRoundTripPreservesSourceMerchantForLearning() {
        val original = email(sentence)
        assertEquals(CardEmailParser.parse(original),CardEmailParser.parseEvidence(CardEmailParser.evidence(original)))
        assertEquals(EmailIngestion.key("TEST@example.com","id1"),EmailIngestion.key("test@example.com","id1"))
        assertNotEquals(EmailIngestion.key("test@example.com","id1"),EmailIngestion.key("other@example.com","id1"))
    }
}
