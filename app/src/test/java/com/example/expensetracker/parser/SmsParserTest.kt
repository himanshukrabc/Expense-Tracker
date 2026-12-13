package com.example.expensetracker.parser

import org.junit.Assert.*
import org.junit.Test

class SmsParserTest {
    private fun parsed(text: String) = (SmsParser.parse(text) as ParseResult.Success).transaction
    @Test fun debitExcludesAvailableBalance() {
        val t = parsed("Your A/c XX1234 is debited by INR 500.00 at Fresh Mart on 13-Dec-2026. Ref 987654321. Available balance INR 12000.00.")
        assertEquals(50000L, t.amountMinor); assertEquals(Direction.OUT, t.direction)
        assertEquals("1234", t.accountSuffix); assertEquals("987654321", t.reference); assertEquals("Fresh Mart", t.merchant)
    }
    @Test fun creditWithAbbreviatedBalance() {
        val t = parsed("INR 25,000.00 credited to A/c XX1234 from Acme Payroll on 13-Dec-2026. Avl bal INR 37000.00.")
        assertEquals(2500000L, t.amountMinor); assertEquals(Direction.IN, t.direction)
    }
    @Test fun creditSenderExtracted() {
        val t = parsed("INR 25000 credited to account XX1234. From Acme Payroll on 13-Dec-2026.")
        assertEquals("Acme Payroll", t.merchant)
    }
    @Test fun rupeeSymbolAndPaise() { assertEquals(12550L, parsed("₹125.50 spent at Coffee House.").amountMinor) }
    @Test fun amountBeforeFullStop() { assertEquals(50000L, parsed("Your account was debited INR 500.00.").amountMinor) }
    @Test fun invalidRepeatedDecimalExcluded() { assertTrue(SmsParser.parse("INR 12.00.00 debited.") is ParseResult.NeedsReview) }
    @Test fun rsPrefix() { assertEquals(100L, parsed("Rs. 1 debited from account XX1234.").amountMinor) }
    @Test fun indianGrouping() { assertEquals(12345678L, parsed("INR 1,23,456.78 credited to account XX1234.").amountMinor) }
    @Test fun westernGrouping() { assertEquals(12345678L, parsed("INR 123,456.78 credited to account XX1234.").amountMinor) }
    @Test fun otpIgnored() { assertTrue(SmsParser.parse("Your OTP 123456 for INR 500 purchase.") is ParseResult.Ignored) }
    @Test fun otpWithDirectionIsStillIgnored() { assertTrue(SmsParser.parse("OTP 123456: INR 500 will be debited.") is ParseResult.Ignored) }
    @Test fun personalMessageIgnored() { assertTrue(SmsParser.parse("See you at dinner tonight") is ParseResult.Ignored) }
    @Test fun emptyIgnored() { assertTrue(SmsParser.parse("  ") is ParseResult.Ignored) }
    @Test fun failedExcluded() { assertTrue(SmsParser.parse("INR 500 debited payment failed.") is ParseResult.NeedsReview) }
    @Test fun pendingExcluded() { assertTrue(SmsParser.parse("INR 500 sent. Transaction pending.") is ParseResult.NeedsReview) }
    @Test fun refundExcluded() { assertTrue(SmsParser.parse("Refund INR 500 credited to account.") is ParseResult.NeedsReview) }
    @Test fun futureDebitExcluded() { assertTrue(SmsParser.parse("INR 500 will be debited on 20-Dec.") is ParseResult.NeedsReview) }
    @Test fun cardTypeIsNotDirection() { assertTrue(SmsParser.parse("Your debit card bill INR 500 is due.") is ParseResult.NeedsReview) }
    @Test fun ambiguousDirectionExcluded() { assertTrue(SmsParser.parse("INR 500 debited and INR 500 credited.") is ParseResult.NeedsReview) }
    @Test fun multipleAmountsExcluded() { assertTrue(SmsParser.parse("INR 500 debited. Fee INR 10.") is ParseResult.NeedsReview) }
    @Test fun malformedCommasExcluded() { assertTrue(SmsParser.parse("INR 1,2,3.00 debited.") is ParseResult.NeedsReview) }
    @Test fun fractionalPaiseExcluded() { assertTrue(SmsParser.parse("INR 12.345 debited.") is ParseResult.NeedsReview) }
    @Test fun hugeAmountExcluded() { assertTrue(SmsParser.parse("INR 999999999999999999999.00 debited.") is ParseResult.NeedsReview) }
    @Test fun zeroExcluded() { assertTrue(SmsParser.parse("INR 0 debited.") is ParseResult.NeedsReview) }
    @Test fun foreignExcluded() { assertTrue(SmsParser.parse("USD 5 spent at Shop. INR 400 equivalent.") is ParseResult.NeedsReview) }
    @Test fun balanceAloneNotTransactionAmount() { assertTrue(SmsParser.parse("Account credited. Available balance INR 12000.") is ParseResult.NeedsReview) }
    @Test fun hashIgnoresWhitespaceAndCase() {
        assertEquals(parsed("INR 500 debited. Ref ABC123456.").messageHash, parsed(" inr 500  DEBITED.\nRef ABC123456. ").messageHash)
    }
    @Test fun distinctReferencesStayDistinct() {
        assertNotEquals(parsed("INR 500 debited. Ref ABC123456.").messageHash, parsed("INR 500 debited. Ref ABC123457.").messageHash)
    }
}
