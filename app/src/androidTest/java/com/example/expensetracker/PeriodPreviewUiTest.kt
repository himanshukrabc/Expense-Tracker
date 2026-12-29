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

class PeriodPreviewUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun previewHasStableSizeAndDoesNotChangeTheHomeFilter() {
        val today = LocalDate.now()
        compose.onNodeWithTag("openPickerPreview").performClick()
        compose.onNodeWithTag("previewPeriod-Month").assertIsSelected()
        val bodyHeight = compose.onNodeWithTag("previewPickerBody").getUnclippedBoundsInRoot().let { it.bottom - it.top }
        val sheetHeight = compose.onNodeWithTag("unifiedPeriodSheet").getUnclippedBoundsInRoot().let { it.bottom - it.top }
        fun mode(period: String) {
            compose.onNodeWithTag("previewPeriod-$period").performClick()
            compose.onNodeWithTag("previewPeriod-$period").assertIsSelected()
            assertEquals(bodyHeight, compose.onNodeWithTag("previewPickerBody").getUnclippedBoundsInRoot().let { it.bottom - it.top })
            assertEquals(sheetHeight, compose.onNodeWithTag("unifiedPeriodSheet").getUnclippedBoundsInRoot().let { it.bottom - it.top })
        }
        mode("Year")
        compose.onNodeWithTag("previewYear-${today.year}").performClick()
        mode("Month")
        compose.onNodeWithTag("previewMonth-${today.monthValue}").performClick()
        mode("Day")
        val day = today.withDayOfMonth(15)
        compose.onNodeWithTag("previewDay-$day").performClick()
        mode("Week")
        val week = periodStart(day, Period.Week)
        compose.onNodeWithTag("previewWeek-$week").performClick()
        compose.onNodeWithTag("applyPeriodPreview").performClick()
        compose.onNodeWithTag("previewSelection").assertTextContains(periodLabel(week, Period.Week), substring=true)
        compose.onNodeWithTag("periodPicker").assertTextContains(periodLabel(today, Period.Month), substring=true)
        compose.onNodeWithTag("openPickerPreview").performClick()
        mode("Year")
        compose.onNodeWithTag("cancelPeriodPreview").performClick()
        compose.onNodeWithTag("previewSelection").assertTextContains("Week", substring=true)
        compose.onNodeWithTag("openPickerPreview").performClick()
        compose.onNodeWithTag("previewPeriod-Week").assertIsSelected()
        compose.onNodeWithTag("previewYearHeading").performClick()
        compose.onNodeWithTag("previewYear-${week.year}").performClick()
        compose.onNodeWithTag("previewPeriod-Week").assertIsSelected()
        compose.onNodeWithTag("closePeriodSheet").performClick()
        compose.onNodeWithTag("unifiedPeriodSheet").assertDoesNotExist()
    }
}
