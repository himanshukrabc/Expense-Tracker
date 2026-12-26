package com.example.expensetracker
import com.example.expensetracker.parser.ManualEntry
import org.junit.Test
import org.junit.Assert.*
class ManualEntryTest {
 @Test fun paiseAreExact() { assertEquals(12550L, ManualEntry.amountMinor("125.50")) }
 @Test(expected=IllegalArgumentException::class) fun fractionalPaiseRejected() { ManualEntry.amountMinor("12.345") }
 @Test(expected=IllegalArgumentException::class) fun zeroRejected() { ManualEntry.amountMinor("0") }
 @Test(expected=IllegalArgumentException::class) fun overflowRejected() { ManualEntry.amountMinor("999999999999999999999") }
 @Test(expected=IllegalArgumentException::class) fun invalidCalendarDateRejected() { ManualEntry.date("2026-02-30") }
}
