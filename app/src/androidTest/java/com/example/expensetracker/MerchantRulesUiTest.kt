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

    @Test fun rememberingAndRemovingRuleFromEditor() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dao = ExpenseDatabase.get(context).transactions()
        val source = "Rule Store ${System.currentTimeMillis()}"
        val key = MerchantRules.key(source)!!
        val id = runBlocking { dao.insert(TransactionEntity(amountMinor=10000, direction="OUT", merchant=source,
            tag="Bills", accountSuffix=null, reference=null, messageHash=source, originalMessage="INR 100 debited at $source.")) }
        try {
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(source))
            compose.onNodeWithText(source).performClick()
            compose.onNodeWithTag("transactionName").performTextReplacement("Preferred store")
            compose.onNodeWithTag("rememberMerchantRule").performScrollTo().performClick()
            compose.onNodeWithText("Save changes").performClick()
            compose.waitUntil(5000) { runBlocking { dao.rule(key, "OUT") != null } }
            assertEquals("Preferred store", runBlocking { dao.rule(key, "OUT")?.name })
            assertEquals("Bills", runBlocking { dao.rule(key, "OUT")?.tag })
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Preferred store"))
            compose.onNodeWithText("Preferred store").performClick()
            compose.onNodeWithTag("rememberMerchantRule").performScrollTo().assertIsOn().performClick()
            compose.onNodeWithText("Save changes").performClick()
            compose.waitUntil(5000) { runBlocking { dao.rule(key, "OUT") == null } }
        } finally {
            runBlocking {
                dao.deleteRule(key, "OUT")
                dao.snapshot().firstOrNull { it.id == id }?.let { dao.delete(it) }
            }
        }
    }
}
