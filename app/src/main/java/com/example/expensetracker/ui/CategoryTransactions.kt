package com.example.expensetracker.ui

import com.example.expensetracker.data.TransactionEntity
import java.math.BigDecimal
import java.time.LocalDate

enum class CategoryFlow { Spending, Income }

fun categoryTransactions(all: List<TransactionEntity>, category: String, flow: CategoryFlow,
    start: LocalDate, end: LocalDate): List<TransactionEntity> = all.filter { t ->
    t.tag == category && transactionDate(t) >= start && transactionDate(t) < end &&
        when(flow) {
            CategoryFlow.Spending -> t.direction == "OUT" || t.treatment == "REFUND"
            CategoryFlow.Income -> t.direction == "IN" && t.treatment != "REFUND"
        }
}.sortedWith(compareByDescending<TransactionEntity> { it.recordedAt }.thenByDescending { it.id })

fun categoryTotal(rows: List<TransactionEntity>, flow: CategoryFlow): BigDecimal = totals(rows).let {
    if(flow == CategoryFlow.Income) it.income else it.spending + it.allocations
}
