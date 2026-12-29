package com.example.expensetracker

import com.example.expensetracker.data.TransactionEntity
import com.example.expensetracker.ui.*
import org.junit.Assert.*
import org.junit.Test
import java.math.BigDecimal
import java.time.LocalDate
import java.time.ZoneId

class CategoryDrilldownTest {
    private val start = LocalDate.of(2026, 12, 1)
    private fun row(id: Long, date: LocalDate, tag: String = "Food", direction: String = "OUT", treatment: String = "NORMAL") =
        TransactionEntity(id=id, amountMinor=10000, direction=direction, merchant="Test", tag=tag, treatment=treatment,
            accountSuffix=null, reference=null, messageHash="$id", originalMessage="Test",
            recordedAt=date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())

    @Test fun filtersCategoryFlowAndExactDateBounds() {
        val rows = listOf(row(1,start), row(2,start.plusDays(5)), row(3,start.minusDays(1)), row(4,start.plusMonths(1)),
            row(5,start,tag="Bills"), row(6,start,direction="IN"), row(7,start,direction="IN",treatment="REFUND"))
        assertEquals(listOf(2L,7L,1L), categoryTransactions(rows,"Food",CategoryFlow.Spending,start,start.plusMonths(1)).map { it.id })
        assertEquals(listOf(6L), categoryTransactions(rows,"Food",CategoryFlow.Income,start,start.plusMonths(1)).map { it.id })
    }
    @Test fun excludedRowsStayAccessibleButDoNotAffectCategoryTotal() {
        val rows = listOf(row(1,start), row(2,start,treatment="EXCLUDED"))
        val selected = categoryTransactions(rows,"Food",CategoryFlow.Spending,start,start.plusDays(1))
        assertEquals(2,selected.size)
        assertEquals(BigDecimal("100.00"),categoryTotal(selected,CategoryFlow.Spending))
    }
    @Test fun categoryTotalIncludesAllocationsAndNetRefunds() {
        val investment = row(1,start,tag="Investment")
        assertEquals(BigDecimal("100.00"), categoryTotal(listOf(investment),CategoryFlow.Spending))
        assertEquals(BigDecimal("0.00"), categoryTotal(listOf(row(2,start),row(3,start,direction="IN",treatment="REFUND")),CategoryFlow.Spending))
    }
}
