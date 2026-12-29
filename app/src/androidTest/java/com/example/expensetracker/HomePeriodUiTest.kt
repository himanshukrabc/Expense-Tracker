package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import com.example.expensetracker.ui.Period
import com.example.expensetracker.ui.periodStart

class HomePeriodUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun homePickerFiltersTransactionsAndRemembersSelectionAcrossTabs() {
        val dao = ExpenseDatabase.get(InstrumentationRegistry.getInstrumentation().targetContext).transactions()
        val suffix = System.currentTimeMillis()
        val today = LocalDate.now()
        val weekStart = periodStart(today, Period.Week)
        val otherWeekDay = if(today == weekStart) today.plusDays(1) else weekStart
        val otherMonth = today.withMonth(if(today.monthValue == 6) 1 else 6).withDayOfMonth(15)
        val ids = mutableListOf<Long>()
        fun add(label: String, date: LocalDate): String {
            val name = "$label $suffix"
            ids += runBlocking { dao.insert(TransactionEntity(amountMinor=100, direction="OUT", merchant=name, tag="Food",
                accountSuffix=null,reference=null,messageHash=name,originalMessage="Synthetic Home period test",
                recordedAt=date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())) }
            return name
        }
        val currentName = add("Period today", today)
        val weekName = add("Period same week", otherWeekDay)
        val monthName = add("Period other month", otherMonth)
        val previousYearName = add("Period previous year", today.withDayOfYear(1).minusDays(10))
        fun scrollToName(name: String) = compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(name))
        fun select(value: String) {
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(value))
            compose.onNodeWithText(value).performClick()
        }
        try {
            select("Day")
            scrollToName(currentName)
            compose.onNodeWithText(currentName).assertExists()
            compose.onNodeWithText(weekName).assertDoesNotExist()
            compose.onNodeWithText(monthName).assertDoesNotExist()
            select("Week")
            scrollToName(weekName)
            compose.onNodeWithText(weekName).assertExists()
            compose.onNodeWithText(monthName).assertDoesNotExist()
            select("Year")
            scrollToName(monthName)
            compose.onNodeWithText(monthName).assertExists()
            compose.onNodeWithText(previousYearName).assertDoesNotExist()
            select("Month")
            scrollToName(currentName)
            compose.onNodeWithText(monthName).assertDoesNotExist()
            select("Day")
            compose.onNodeWithText("Analytics",useUnmergedTree=true).performClick()
            compose.onNodeWithText("✓ Month").assertExists()
            compose.onNodeWithText("Home",useUnmergedTree=true).performClick()
            compose.onNodeWithText("✓ Day").assertExists()
        } finally {
            runBlocking { dao.snapshot().filter { it.id in ids }.forEach { dao.delete(it) } }
        }
    }
}
