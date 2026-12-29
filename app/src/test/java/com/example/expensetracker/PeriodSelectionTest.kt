package com.example.expensetracker

import com.example.expensetracker.ui.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class PeriodSelectionTest {
    @Test fun weekLabelIncludesBothDatesAndYears() {
        assertEquals("28 Dec, 2026 - 3 Jan, 2027", periodLabel(LocalDate.of(2027,1,1),Period.Week))
    }
    @Test fun eachViewHasItsOwnLabelGranularity() {
        val date = LocalDate.of(2026,12,29)
        assertEquals("29 Dec, 2026",periodLabel(date,Period.Day))
        assertEquals("Dec 2026",periodLabel(date,Period.Month))
        assertEquals("2026",periodLabel(date,Period.Year))
    }
    @Test fun weekChoicesIncludeCrossYearWeekInBothMonths() {
        val week = LocalDate.of(2026,12,28)
        assertTrue(week in weeksInMonth(YearMonth.of(2026,12)))
        assertTrue(week in weeksInMonth(YearMonth.of(2027,1)))
    }
    @Test fun choicesCoverLeapFebruaryWithMondayStarts() {
        val weeks = weeksInMonth(YearMonth.of(2024,2))
        assertTrue(weeks.all { it.dayOfWeek == java.time.DayOfWeek.MONDAY })
        for(day in 1..29) {
            val date = LocalDate.of(2024,2,day)
            assertEquals(1,weeks.count { date >= it && date < it.plusWeeks(1) })
        }
    }
}
