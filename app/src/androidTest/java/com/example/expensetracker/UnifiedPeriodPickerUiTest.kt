package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.example.expensetracker.ui.Period
import com.example.expensetracker.ui.periodLabel
import com.example.expensetracker.ui.periodStart
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class UnifiedPeriodPickerUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun pickerHasStableSizeAndAppliesOnlyOnConfirmation() {
        val today = LocalDate.now()
        compose.onNodeWithTag("periodPicker").performClick()
        compose.onNodeWithTag("sheetPeriod-Month").assertIsSelected()
        val bodyHeight = compose.onNodeWithTag("pickerBody").getUnclippedBoundsInRoot().let { it.bottom - it.top }
        val sheetHeight = compose.onNodeWithTag("unifiedPeriodSheet").getUnclippedBoundsInRoot().let { it.bottom - it.top }
        fun mode(period: String) {
            compose.onNodeWithTag("sheetPeriod-$period").performClick()
            compose.onNodeWithTag("sheetPeriod-$period").assertIsSelected()
            assertEquals(bodyHeight, compose.onNodeWithTag("pickerBody").getUnclippedBoundsInRoot().let { it.bottom - it.top })
            assertEquals(sheetHeight, compose.onNodeWithTag("unifiedPeriodSheet").getUnclippedBoundsInRoot().let { it.bottom - it.top })
        }
        mode("Year")
        compose.onNodeWithTag("pickerYear-${today.year}").performClick()
        mode("Month")
        compose.onNodeWithTag("pickerMonth-${today.monthValue}").performClick()
        mode("Day")
        val day = today.withDayOfMonth(15)
        compose.onNodeWithTag("pickerDay-$day").performClick()
        mode("Week")
        val week = periodStart(day, Period.Week)
        compose.onNodeWithTag("pickerWeek-$week").performClick()
        compose.onNodeWithTag("applyPeriodPicker").performClick()
        compose.onNodeWithTag("periodPicker").assertTextContains(periodLabel(week, Period.Week), substring=true)
        compose.onNodeWithTag("period-Week").assertIsSelected()
        compose.onNodeWithTag("periodPicker").performClick()
        mode("Year")
        compose.onNodeWithTag("cancelPeriodPicker").performClick()
        compose.onNodeWithTag("periodPicker").assertTextContains(periodLabel(week, Period.Week), substring=true)
        compose.onNodeWithTag("periodPicker").performClick()
        compose.onNodeWithTag("sheetPeriod-Week").assertIsSelected()
        compose.onNodeWithTag("pickerYearHeading").performClick()
        compose.onNodeWithTag("pickerYear-${week.year}").performClick()
        compose.onNodeWithTag("sheetPeriod-Week").assertIsSelected()
        compose.onNodeWithTag("closePeriodSheet").performClick()
        compose.onNodeWithTag("unifiedPeriodSheet").assertDoesNotExist()
    }
    @Test fun applyFiltersHomeTransactionsAndKeepsAnalyticsSelectionIndependent() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val dao = com.example.expensetracker.data.ExpenseDatabase.get(context).transactions()
        val today = LocalDate.now()
        val target = today.minusMonths(1).withDayOfMonth(15)
        val suffix = System.currentTimeMillis()
        val names = listOf("Picker target $suffix", "Picker today $suffix")
        val ids = kotlinx.coroutines.runBlocking {
            listOf(target,today).mapIndexed { index, date ->
                dao.insert(com.example.expensetracker.data.TransactionEntity(amountMinor=10000,direction="OUT",merchant=names[index],
                    tag="Food",accountSuffix=null,reference=null,messageHash=names[index],originalMessage="Synthetic picker test",
                    recordedAt=date.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()))
            }
        }
        fun pickTargetMonth() {
            compose.onNodeWithTag("pickerYearHeading").performClick()
            var page = today.year / 12 * 12
            while(target.year < page) { compose.onNodeWithTag("pickerPrevious").performClick(); page -= 12 }
            compose.onNodeWithTag("pickerYear-${target.year}").performClick()
            compose.onNodeWithTag("pickerMonth-${target.monthValue}").performClick()
        }
        try {
            compose.onNodeWithTag("pickerPreview").assertDoesNotExist()
            compose.onNodeWithTag("periodPicker").performClick()
            pickTargetMonth()
            compose.onNodeWithTag("sheetPeriod-Day").performClick()
            compose.onNodeWithTag("pickerDay-$target").performClick()
            compose.onNodeWithTag("applyPeriodPicker").performClick()
            compose.onNodeWithTag("periodPicker").assertTextContains(periodLabel(target,Period.Day),substring=true)
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(names[0]))
            compose.onNodeWithText(names[0]).assertExists()
            compose.onNodeWithText(names[1]).assertDoesNotExist()
            compose.onNodeWithTag("nav-Analytics").performClick()
            compose.onNodeWithTag("periodPicker").performClick()
            pickTargetMonth()
            compose.onNodeWithTag("applyPeriodPicker").performClick()
            compose.onNodeWithTag("periodPicker").assertTextContains(periodLabel(target,Period.Month),substring=true)
            compose.onNodeWithTag("nav-Home").performClick()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("periodPicker"))
            compose.onNodeWithTag("periodPicker").assertTextContains(periodLabel(target,Period.Day),substring=true)
        } finally {
            kotlinx.coroutines.runBlocking { dao.snapshot().filter { it.id in ids }.forEach { dao.delete(it) } }
        }
    }

}
