package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate

class PeriodPickerUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun pickerChangesWithViewAndHandlesCrossYearWeek() {
        compose.onNodeWithTag("periodPicker").performClick()
        compose.onNodeWithText("Choose month").assertExists()
        compose.onNodeWithTag("pickerYearHeading").performClick()
        // Bring 2027 into the year grid without relying on today's year.
        val today = LocalDate.now().year
        var page = (today / 12 * 12).coerceIn(1,9988)
        while(2027 < page) {
            compose.onNodeWithTag("pickerPrevious").performClick()
            page = (page - 12).coerceAtLeast(1)
        }
        while(2027 > page + 11) {
            compose.onNodeWithTag("pickerNext").performClick()
            page = (page + 12).coerceAtMost(9988)
        }
        compose.onNodeWithTag("pickerYear-2027").performClick()
        compose.onNodeWithTag("pickerMonth-1").performClick()
        compose.onNodeWithTag("applyPeriodPicker").performClick()
        compose.onNodeWithTag("periodPicker").assertTextContains("Jan 2027",substring=true)
        compose.onNodeWithText("Week").performClick()
        compose.onNodeWithTag("periodPicker").assertTextContains("28 Dec, 2026 - 3 Jan, 2027",substring=true)
        compose.onNodeWithTag("periodPicker").performClick()
        compose.onNodeWithText("Choose week").assertExists()
        compose.onNodeWithTag("pickerWeek-2027-01-04").performScrollTo().performClick()
        compose.onNodeWithTag("applyPeriodPicker").performClick()
        compose.onNodeWithTag("periodPicker").assertTextContains("4 Jan, 2027 - 10 Jan, 2027",substring=true)
        compose.onNodeWithText("Day").performClick()
        compose.onNodeWithTag("periodPicker").performClick()
        compose.onNodeWithTag("unifiedPeriodSheet").assertExists()
        compose.onNodeWithText("Choose day").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithTag("periodPrevious").performClick()
        compose.onNodeWithTag("periodPicker").assertTextContains("3 Jan, 2027",substring=true)
        compose.onNodeWithTag("periodNext").performClick()
        compose.onNodeWithTag("periodPicker").assertTextContains("4 Jan, 2027",substring=true)
        compose.onNodeWithText("Year").performClick()
        compose.onNodeWithTag("periodPicker").performClick()
        compose.onNodeWithText("Choose year").assertExists()
        compose.onNodeWithTag("pickerYear-2026").performClick()
        compose.onNodeWithTag("applyPeriodPicker").performClick()
        compose.onNodeWithTag("periodPicker").assertTextContains("2026",substring=true)
        compose.onNodeWithText("Month").performClick()
        compose.onNodeWithTag("periodPicker").performClick()
        compose.onNodeWithTag("pickerYearHeading").performClick()
        compose.onNodeWithTag("pickerNext").performClick()
        compose.onNodeWithTag("pickerYear-2030").performClick()
        compose.onNodeWithText("Choose month").assertExists()
        compose.onNodeWithTag("pickerMonth-2").performClick()
        compose.onNodeWithTag("applyPeriodPicker").performClick()
        compose.onNodeWithTag("periodPicker").assertTextContains("Feb 2030",substring=true)
    }
}
