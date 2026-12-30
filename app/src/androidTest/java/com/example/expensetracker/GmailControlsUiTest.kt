package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class GmailControlsUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    @Test fun gmailExplainsAccessAndDateAndSetupWorkWithoutCloudCredentials() {
        compose.onNodeWithTag("nav-Import").performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("gmailControls"))
        compose.onNodeWithTag("gmailImport").performClick()
        compose.onNodeWithText("Connect Gmail?").assertExists()
        compose.onNodeWithText("Google grants read access to your mailbox.",substring=true).assertExists()
        compose.onNodeWithText("Cancel").performClick()
        compose.onNodeWithTag("gmailStartDate").performClick()
        compose.onNodeWithTag("unifiedPeriodSheet").assertExists()
        val day=LocalDate.now().minusDays(30).withDayOfMonth(15)
        compose.onNodeWithTag("pickerDay-$day").performScrollTo().performClick()
        compose.onNodeWithTag("applyPeriodPicker").performClick()
        compose.onNodeWithTag("gmailStartDate").assertTextContains(day.format(DateTimeFormatter.ofPattern("d MMM yyyy")),substring=true)
        compose.onNodeWithTag("gmailSetup").performClick()
        compose.onNodeWithText("Package: com.example.expensetracker",substring=true).assertExists()
        compose.onNodeWithText("Close").performClick()
    }
}
