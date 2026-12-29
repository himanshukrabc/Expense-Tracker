package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.ExpenseDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class ManualEntrySheetUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()
    private val dao get() = ExpenseDatabase.get(InstrumentationRegistry.getInstrumentation().targetContext).transactions()

    @Test fun homeOpensSheetDirectlyAndCancelDiscardsDraftWithoutSaving() {
        val name = "Canceled entry ${System.currentTimeMillis()}"
        compose.onNodeWithTag("homeAddTransaction").performClick()
        compose.onNodeWithTag("manualTransactionSheet").assertExists()
        compose.onNodeWithTag("manualAmount").performTextInput("77.25")
        compose.onNodeWithTag("manualMerchant").performScrollTo().performTextInput(name)
        compose.activityRule.scenario.recreate()
        compose.onNodeWithTag("manualAmount").performScrollTo().assertTextContains("77.25")
        compose.onNodeWithTag("manualClose").performClick()
        compose.onNodeWithTag("manualTransactionSheet").assertDoesNotExist()
        compose.onNodeWithTag("nav-Home").assertIsSelected()
        assertFalse(runBlocking { dao.snapshot().any { it.merchant == name } })
        compose.onNodeWithTag("homeAddTransaction").performClick()
        assertEquals("",compose.onNodeWithTag("manualAmount").fetchSemanticsNode().config[SemanticsProperties.EditableText].text)
        compose.onNodeWithTag("manualClose").performClick()
    }

    @Test fun invalidAmountKeepsSheetOpenAndSuccessfulSaveClosesItUnapproved() {
        val name = "Sheet saved entry ${System.currentTimeMillis()}"
        try {
            compose.onNodeWithTag("homeAddTransaction").performClick()
            compose.onNodeWithTag("manualSave").assertIsNotEnabled()
            compose.onNodeWithTag("manualAmount").performTextInput("0")
            compose.onNodeWithTag("manualMerchant").performScrollTo().performTextInput(name)
            compose.onNodeWithTag("manualSave").performClick()
            compose.onNodeWithTag("manualNotice").assertExists()
            compose.onNodeWithTag("manualTransactionSheet").assertExists()
            assertFalse(runBlocking { dao.snapshot().any { it.merchant == name } })
            compose.onNodeWithTag("manualAmount").performScrollTo().performTextReplacement("12.50")
            compose.onNodeWithTag("manualSave").performClick()
            compose.waitUntil(5000) { runBlocking { dao.snapshot().any { it.merchant == name } } }
            compose.onNodeWithTag("manualTransactionSheet").assertDoesNotExist()
            val row = runBlocking { dao.snapshot().single { it.merchant == name } }
            assertEquals(1250L,row.amountMinor)
            assertEquals("OUT",row.direction)
            assertFalse(row.reviewed)
        } finally { runBlocking { dao.snapshot().filter { it.merchant == name }.forEach { dao.delete(it) } } }
    }
}
