package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class CompactImportUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun compactFieldsSupportCategoryCreationAndManualEntry() {
        val db = ExpenseDatabase.get(InstrumentationRegistry.getInstrumentation().targetContext)
        val dao = db.transactions()
        val suffix = System.currentTimeMillis()
        val name = "Compact entry $suffix"
        val category = "Compact category $suffix"
        try {
            compose.onNodeWithText("Import",useUnmergedTree=true).performClick()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("categorySearch"))
            compose.onNodeWithTag("categorySearch").performClick().performTextInput(category)
            compose.onNodeWithTag("addSearchedCategory").performScrollTo().performClick()
            compose.onNodeWithTag("manualAmount").performScrollTo().performTextInput("125.50")
            compose.onNodeWithTag("manualMerchant").performScrollTo().performTextInput(name)
            compose.onNodeWithTag("manualSave").performScrollTo().performClick()
            compose.waitUntil(5000) { runBlocking { dao.snapshot().any { it.merchant == name } } }
            val row = runBlocking { dao.snapshot().single { it.merchant == name } }
            assertEquals(12550L,row.amountMinor)
            assertEquals(category,row.tag)
            assertFalse(row.reviewed)
        } finally {
            runBlocking {
                dao.snapshot().filter { it.merchant == name }.forEach { dao.delete(it) }
                MerchantRules.key(name)?.let { dao.deleteRule(it,"OUT") }
            }
            db.openHelper.writableDatabase.execSQL("DELETE FROM tags WHERE name = ? AND NOT EXISTS (SELECT 1 FROM transactions WHERE tag = ?)",arrayOf(category,category))
        }
    }
}
