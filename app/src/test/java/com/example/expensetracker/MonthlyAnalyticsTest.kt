package com.example.expensetracker
import com.example.expensetracker.ui.*
import com.example.expensetracker.data.TransactionEntity
import java.time.LocalDate
import java.math.BigDecimal
import org.junit.Test
import org.junit.Assert.*
class MonthlyAnalyticsTest {
 private fun txn(amount: Long, direction: String = "OUT", tag: String = "Food", treatment: String = "NORMAL") = TransactionEntity(amountMinor=amount, direction=direction, tag=tag, treatment=treatment, merchant=null, accountSuffix=null, reference=null, messageHash="test", originalMessage="test")
 @Test fun specialCategoriesStayOutOfSpending() {
  val t = totals(listOf(txn(10000), txn(20000,tag="Investment"), txn(30000,tag="CC"), txn(40000,tag="CC",treatment="EXCLUDED")))
  assertEquals(BigDecimal("100.00"),t.spending)
  assertEquals(BigDecimal("500.00"),t.allocations)
 }
 @Test fun ccRefundDoesNotReduceEverydaySpending() {
  val t = totals(listOf(txn(10000), txn(30000,tag="CC"), txn(5000,"IN","CC","REFUND")))
  assertEquals(BigDecimal("100.00"),t.spending)
  assertEquals(BigDecimal("250.00"),t.allocations)
 }
 @Test fun allocationsAndRefundsDoNotInflateIncomeOrSpending() {
  val t = totals(listOf(txn(100000,"IN","Salary"),txn(20000),txn(5000,"IN","Food","REFUND"),txn(30000,"OUT","Savings"),txn(99999,"OUT","Food","EXCLUDED")))
  assertEquals(BigDecimal("1000.00"),t.income); assertEquals(BigDecimal("150.00"),t.spending); assertEquals(BigDecimal("300.00"),t.allocations)
 }
 @Test fun weekCrossesYearBoundary() { assertEquals(LocalDate.of(2025,12,29),periodStart(LocalDate.of(2026,1,1),Period.Week)) }
 @Test fun leapFebruaryUsesCalendarBoundaries() { assertEquals(LocalDate.of(2024,3,1),periodEnd(LocalDate.of(2024,2,1),Period.Month)) }
 @Test fun yearEndBoundary() { assertEquals(LocalDate.of(2027,1,1),periodEnd(LocalDate.of(2026,1,1),Period.Year)) }
 @Test fun trendIncludesZeroDaysAndKeepsRefundsNegative() {
  val start=LocalDate.of(2026,12,1)
  val date=start.plusDays(2).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
  val row=txn(5000,"IN","Food","REFUND").copy(recordedAt=date)
  val series=spendingSeries(listOf(row),start,Period.Month)
  assertEquals(31,series.size)
  assertEquals(BigDecimal.ZERO,series[0].second)
  assertEquals(BigDecimal("-50.00"),series[2].second)
 }
 @Test fun yearlyTrendHasTwelveBuckets() { assertEquals(12,spendingSeries(emptyList(),LocalDate.of(2026,1,1),Period.Year).size) }
 @Test fun customCategoriesContributeToSpending() { assertEquals(BigDecimal("12.34"),totals(listOf(txn(1234,tag="My hobby"))).spending) }
}
