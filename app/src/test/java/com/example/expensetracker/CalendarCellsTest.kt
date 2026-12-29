package com.example.expensetracker

import com.example.expensetracker.ui.calendarCells
import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class CalendarCellsTest {
    @Test fun calendarUsesSixMondayWeeksAndIncludesLeapDay() {
        val dates = calendarCells(YearMonth.of(2028,2))
        assertEquals(42,dates.size)
        assertEquals(DayOfWeek.MONDAY,dates.first().dayOfWeek)
        assertTrue(LocalDate.of(2028,2,29) in dates)
        assertEquals(dates.size,dates.distinct().size)
        assertTrue(dates.zipWithNext().all { (a,b) -> a.plusDays(1) == b })
    }
    @Test fun decemberIncludesTheCrossYearWeek() {
        val dates = calendarCells(YearMonth.of(2026,12))
        assertTrue(LocalDate.of(2026,12,28) in dates)
        assertTrue(LocalDate.of(2027,1,3) in dates)
    }
}
