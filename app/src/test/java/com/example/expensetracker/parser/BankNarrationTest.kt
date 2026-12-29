package com.example.expensetracker.parser

import org.junit.Assert.*
import org.junit.Test

class BankNarrationTest {
    private fun parsed(text: String) = (SmsParser.parse(text) as ParseResult.Success).transaction

    @Test fun achUsesCounterpartyNotBankOrBalance() {
        val t = parsed("UPDATE: INR 8,000.00 debited from HDFC Bank XX1234. Info: ACH D- GROWW INVEST TECH PR-SIPABC123456. Avl bal:INR 90,000.00")
        assertEquals(800000L,t.amountMinor)
        assertEquals(Direction.OUT,t.direction)
        assertEquals("GROWW INVEST TECH PR",t.merchant)
        assertEquals("SIPABC123456",t.reference)
        assertEquals("1234",t.accountSuffix)
        assertEquals(MerchantFormat.ACH,t.merchantFormat)
    }
    @Test fun achRetainsHyphensInCompanyName() {
        val t = parsed("INR 100 debited from Bank XX1234. Info: ACH D- EXAMPLE-ASSET SERVICES PR-ABC123456. Avl bal INR 900")
        assertEquals("EXAMPLE-ASSET SERVICES PR",t.merchant)
    }
    @Test fun neftSeparatesCounterpartyFromCustomerAndReference() {
        val t = parsed("INR 1000 deposited in Bank A/c XX1234 for NEFT Cr-ABCD0000123-EXAMPLE INDIA PRIVATE LIMITED-TEST CUSTOMER-NEFTABC12345.Avl bal INR 2000.")
        assertEquals(Direction.IN,t.direction)
        assertEquals("EXAMPLE INDIA PRIVATE LIMITED",t.merchant)
        assertEquals("NEFTABC12345",t.reference)
        assertEquals(MerchantFormat.NEFT,t.merchantFormat)
    }
    @Test fun payrollNameKeepsSpacedHyphens() {
        val t = parsed("INR 1000 deposited in Bank A/c XX1234 for NEFT Cr-ABCD0000123-EXAMPLE - IDC - PAYROLL-TEST CUSTOMER-NEFTABC12345.Avl bal INR 2000.")
        assertEquals("EXAMPLE - IDC - PAYROLL",t.merchant)
    }
    @Test fun ambiguousNeftFieldLayoutDoesNotLeakCustomerIntoName() {
        val t = parsed("INR 1000 deposited in Bank A/c XX1234 for NEFT Cr-ABCD0000123-EXAMPLE-INDIA-TEST CUSTOMER-NEFTABC12345.Avl bal INR 2000.")
        assertNull(t.merchant)
    }
    @Test fun ftUsesNameAfterMaskedAccount() {
        val t = parsed("INR 500 deposited in Bank A/c XX1234 for FT-1234567890-Customer-XXXXXXXX5678 - BSE CLEARING LIMITED -.Avl bal INR 1500.")
        assertEquals("BSE CLEARING LIMITED",t.merchant)
        assertEquals("1234567890",t.reference)
        assertEquals(MerchantFormat.FT,t.merchantFormat)
    }
    @Test fun merchantReceiptIsMoneyOutFromCustomersPerspective() {
        val t = parsed("Hi Customer, we have received a payment of Rs.1332 against your rental payment for the previous month. Thank you for renting with Rentomojo.")
        assertEquals(Direction.OUT,t.direction)
        assertEquals("Rentomojo",t.merchant)
        assertEquals(MerchantFormat.RECEIPT,t.merchantFormat)
    }
    @Test fun unspecifiedRecipientReceiptRequiresReview() {
        assertTrue(SmsParser.parse("We have received your payment of INR 500.") is ParseResult.NeedsReview)
    }
    @Test fun mixedReceiptAndCreditRolesRequireReview() {
        assertTrue(SmsParser.parse("We received your payment of INR 500, credited to the account. Thank you for shopping with Example Store.") is ParseResult.NeedsReview)
    }
    @Test fun cardRepaymentAcknowledgementIsNotImportedAsAnotherPayment() {
        assertTrue(SmsParser.parse("Dear Cardholder, payment of Rs.500 for your credit card has been successfully processed. ref no: ABC123456.") is ParseResult.NeedsReview)
        assertTrue(SmsParser.parse("We received your payment of INR 500 towards your credit card.") is ParseResult.NeedsReview)
    }
    @Test fun pendingOrBouncedAchNeverSucceeds() {
        for(status in listOf("pending","failed","bounced")) {
            assertTrue(SmsParser.parse("INR 100 debited from Bank XX1234. Info: ACH D- EXAMPLE INVESTMENTS-ABC123456. Payment $status.") is ParseResult.NeedsReview)
        }
    }
    @Test fun brokerBalancesAreNotTransactions() {
        assertTrue(SmsParser.parse("GROWWINVESTTECH reported your Fund bal Rs.0.000 & Securities bal 0.000. This excludes your Bank bal.") is ParseResult.Ignored)
    }
    @Test fun ordersAndNonMoneyNotificationsAreIgnored() {
        assertTrue(SmsParser.parse("Order confirmed: We received your order for INR 500. Your order may be sent in multiple parcels.") is ParseResult.Ignored)
        assertTrue(SmsParser.parse("One missed call received while your number was not reachable.") is ParseResult.Ignored)
        assertTrue(SmsParser.parse("1000 reward points credited to your account.") is ParseResult.Ignored)
    }
    @Test fun bankReversalAbbreviationRequiresReview() {
        assertTrue(SmsParser.parse("A/c XX1234 credited for Rs.500 by Mob Bk Rev Tran. Avl Bal Rs.900") is ParseResult.NeedsReview)
    }
    @Test fun maskedCardEndingIsRecognized() {
        val t = parsed("Rs.100 spent on your credit card ending XX1234 at Example Store.")
        assertEquals("1234",t.accountSuffix)
    }
    @Test fun malformedNarrationDoesNotGuessMerchant() {
        val t = parsed("INR 100 debited from Bank XX1234. Info: ACH D- EXAMPLE INVESTMENTS-ABC. Avl bal INR 900")
        assertNull(t.merchant)
    }
}
