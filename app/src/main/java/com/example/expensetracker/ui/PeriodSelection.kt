package com.example.expensetracker.ui

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

fun periodLabel(date: LocalDate, period: Period): String {
    val start = periodStart(date, period)
    val dayFormat = DateTimeFormatter.ofPattern("d MMM, yyyy")
    return when(period) {
        Period.Day -> start.format(dayFormat)
        Period.Week -> "${start.format(dayFormat)} - ${periodEnd(start, period).minusDays(1).format(dayFormat)}"
        Period.Month -> start.format(DateTimeFormatter.ofPattern("MMM yyyy"))
        Period.Year -> start.year.toString()
    }
}

fun weeksInMonth(month: YearMonth): List<LocalDate> = generateSequence(periodStart(month.atDay(1), Period.Week)) {
    it.plusWeeks(1)
}.takeWhile { it < month.plusMonths(1).atDay(1) }.toList()
