package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class MerchantRulesUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun savingAutomaticallyCreatesAndUpdatesRule() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dao = ExpenseDatabase.get(context).transactions()
        val source = "Rule Store ${System.currentTimeMillis()}"
        val key = MerchantRules.key(source)!!
        val id = runBlocking { dao.insert(TransactionEntity(amountMinor=10000, direction="OUT", merchant=source,
            tag="Bills", accountSuffix=null, reference=null, messageHash=source, originalMessage="INR 100 debited at $source.")) }
        val older = runBlocking { dao.insert(TransactionEntity(amountMinor=10000, direction="OUT", merchant=source,
            accountSuffix=null,reference=null,messageHash="$source-older",originalMessage="INR 100 debited at $source.",recordedAt=1)) }
        try {
            compose.onNodeWithText("Apply rules").assertDoesNotExist()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(source))
            compose.onNodeWithText(source).performClick()
            compose.onNodeWithTag("transactionName").performTextReplacement("Preferred store")
            compose.onNodeWithTag("rememberMerchantRule").assertDoesNotExist()
            compose.onNodeWithText("Save changes").performClick()
            compose.waitUntil(5000) { runBlocking { dao.rule(key, "OUT") != null } }
            assertEquals("Preferred store", runBlocking { dao.rule(key, "OUT")?.name })
            assertEquals("Bills", runBlocking { dao.rule(key, "OUT")?.tag })
            compose.waitUntil(5000) { runBlocking { dao.snapshot().first { it.id == older }.tag == "Bills" } }
            assertFalse(runBlocking { dao.snapshot().first { it.id == older }.reviewed })
            compose.onNodeWithText("Apply rules").assertDoesNotExist()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Preferred store"))
            compose.onNodeWithText("Preferred store").performClick()
            compose.onNodeWithTag("transactionName").performTextReplacement("Updated store")
            compose.onNodeWithTag("categorySearch").performScrollTo().performClick().performTextInput("Food")
            if (compose.onAllNodesWithTag("addSearchedCategory").fetchSemanticsNodes().isNotEmpty()) compose.onNodeWithTag("addSearchedCategory").performScrollTo().performClick()
            else compose.onNode(hasText("Food") and hasAnyAncestor(isPopup())).performScrollTo().performClick()
            compose.onNodeWithText("Save changes").performClick()
            compose.waitUntil(5000) { runBlocking { dao.rule(key, "OUT")?.tag == "Food" } }
            assertEquals("Updated store", runBlocking { dao.rule(key, "OUT")?.name })
        } finally {
            runBlocking {
                dao.deleteRule(key, "OUT")
                dao.snapshot().filter { it.id == id || it.id == older }.forEach { dao.delete(it) }
            }
        }
    }
}
