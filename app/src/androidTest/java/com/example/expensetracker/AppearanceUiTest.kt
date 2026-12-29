package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AppearanceUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun themePersistsAcrossScreensAndActivityRecreation() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("appearance", 0)
        val original = prefs.getString("theme", "System") ?: "System"
        fun theme(value: String) {
            compose.onNodeWithTag("appearance").performClick()
            compose.onNodeWithTag("theme-$value").performClick()
        }
        try {
            theme("Dark")
            compose.onNodeWithTag("nav-Import").performClick()
            compose.onNodeWithTag("importStartDate").performClick()
            compose.onNodeWithTag("unifiedPeriodSheet").assertExists()
            compose.onNodeWithText("Cancel").performClick()
            compose.onNodeWithTag("nav-Analytics").performClick()
            compose.onNodeWithTag("periodPicker").performClick()
            compose.onNodeWithText("Choose month").assertExists()
            compose.onNodeWithText("Cancel").performClick()
            compose.activityRule.scenario.recreate()
            compose.waitForIdle()
            assertEquals("Dark", prefs.getString("theme", null))
            theme("Light")
            assertEquals("Light", prefs.getString("theme", null))
            theme("System")
            assertEquals("System", prefs.getString("theme", null))
        } finally { theme(original) }
    }
}
