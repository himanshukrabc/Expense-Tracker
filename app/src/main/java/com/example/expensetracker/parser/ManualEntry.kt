package com.example.expensetracker.parser

import java.math.BigDecimal
import java.time.LocalDate

object ManualEntry {
 fun amountMinor(value: String): Long {
  require(Regex("[0-9]+(?:\\.[0-9]{1,2})?").matches(value.trim())) { "Enter an INR amount with at most two decimal places." }
  val amount = try { BigDecimal(value.trim()).movePointRight(2).longValueExact() }
   catch (_: ArithmeticException) { throw IllegalArgumentException("Amount is too large.") }
  require(amount > 0) { "Amount must be greater than zero." }
  return amount
 }
 fun date(value: String): LocalDate = try { LocalDate.parse(value) }
  catch (_: java.time.DateTimeException) { throw IllegalArgumentException("Choose a valid transaction date.") }
}
