package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

class UnifiedDateFieldsUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun importAndManualDatesUseTheSheetAndImportRejectsFutureDates() {
        val prefs = InstrumentationRegistry.getInstrumentation().targetContext.getSharedPreferences("sms",0)
        val original = prefs.getString("importStartDate",null)
        val today = LocalDate.now()
        prefs.edit().putString("importStartDate",today.toString()).commit()
        try {
            compose.onNodeWithTag("nav-Import").performClick()
            compose.onNodeWithTag("importStartDate").performClick()
            compose.onNodeWithTag("unifiedPeriodSheet").assertExists()
            compose.onNodeWithTag("sheetPeriod-Day").assertDoesNotExist()
            val tomorrow = today.plusDays(1)
            if(YearMonth.from(tomorrow) != YearMonth.from(today)) compose.onNodeWithTag("pickerNext").performClick()
            compose.onNodeWithTag("pickerDay-$tomorrow").performScrollTo().assertIsNotEnabled()
            compose.onNodeWithTag("cancelPeriodPicker").performClick()
            compose.onNodeWithTag("importStartDate").performClick()
            val yesterday = today.minusDays(1)
            compose.onNodeWithTag("pickerDay-$yesterday").performScrollTo().performClick()
            compose.onNodeWithTag("applyPeriodPicker").performClick()
            compose.onNodeWithTag("importStartDate").assertTextContains(yesterday.format(DateTimeFormatter.ofPattern("d MMM yyyy")),substring=true)
            compose.onNodeWithTag("manualEntry").performClick()
            compose.onNodeWithTag("manualFields").performScrollToNode(hasTestTag("manualDate"))
            compose.onNodeWithTag("manualDate").performClick()
            compose.onNodeWithTag("unifiedPeriodSheet").assertExists()
            compose.onNodeWithTag("pickerDay-$yesterday").performScrollTo().performClick()
            compose.onNodeWithTag("applyPeriodPicker").performClick()
            compose.onNodeWithTag("manualDate").assertTextContains(yesterday.format(DateTimeFormatter.ofPattern("d MMM yyyy")),substring=true)
        } finally {
            prefs.edit().apply { if(original == null) remove("importStartDate") else putString("importStartDate",original) }.commit()
        }
    }
}
