package com.example.expensetracker

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.ExpenseDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class TrackerFlowTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun parseSaveDeduplicateAndPersist() {
        // Instrumentation tests operate only on the emulator's disposable app data.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dao = ExpenseDatabase.get(context).transactions()
        runBlocking { dao.observeAll().first().forEach { dao.delete(it) } }
        compose.onNodeWithText("Debit", useUnmergedTree = true).performClick()
        compose.onNodeWithTag("parseButton").performClick()
        compose.onNodeWithTag("parseResult").performScrollTo().assertTextContains("500.00", substring = true)
        compose.onNodeWithTag("saveButton").performScrollTo().performClick()
        compose.waitUntil(5_000) { runBlocking { dao.observeAll().first().size == 1 } }
        compose.onNodeWithTag("saveButton").performScrollTo().performClick()
        compose.waitUntil(5_000) { compose.onAllNodes(androidx.compose.ui.test.hasText("Already saved. Your totals have not changed.")).fetchSemanticsNodes().isNotEmpty() }
        assertEquals(1, runBlocking { dao.observeAll().first().size })
        // Recreate the Activity; the history must come back from Room.
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("tracker").performScrollToNode(hasTestTag("savedCount"))
        compose.onNodeWithTag("savedCount").assertTextContains("1 saved")
        compose.onNodeWithTag("tracker").performScrollToNode(hasTestTag("moneyOut"))
        compose.onNodeWithTag("moneyOut").assertIsDisplayed()
        assertEquals(50000L, runBlocking { dao.observeAll().first().single().amountMinor })
        runBlocking { dao.observeAll().first().forEach { dao.delete(it) } }
    }
}
