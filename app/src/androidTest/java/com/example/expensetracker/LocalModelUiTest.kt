package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class LocalModelUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun analysisRequiresSmsAndShowsModelPicker() {
        compose.onNodeWithText("Import", useUnmergedTree = true).performClick()
        compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("localModelSms"))
        compose.onNodeWithTag("importLocalModel").assertExists()
        compose.onNodeWithTag("analyzeLocalSms").assertIsNotEnabled()
        compose.onNodeWithTag("localModelSms").performTextInput("INR 100 debited at Example Store.")
        compose.onNodeWithTag("localModelSms").assertTextContains("INR 100 debited at Example Store.")
        compose.onNodeWithTag("localModelOutput").assertDoesNotExist()
    }
}
