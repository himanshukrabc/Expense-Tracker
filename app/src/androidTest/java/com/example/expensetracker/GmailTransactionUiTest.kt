package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.*
import com.example.expensetracker.email.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class GmailTransactionUiTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()
    @Test fun importedEmailAppearsOnHomeAndCanBeCategorizedAndApproved() {
        val context=InstrumentationRegistry.getInstrumentation().targetContext
        val db=ExpenseDatabase.get(context);val dao=db.transactions()
        val suffix=System.currentTimeMillis();val merchant="MAIL SHOP $suffix";val category="Mail category $suffix"
        val email=CardEmail("mail-$suffix",CardEmailParser.SENDER,"Transaction Alert for SBI Card",
            "Rs.12.50 spent on your SBI Credit Card ending 1234 at $merchant on ${LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yy"))}.",System.currentTimeMillis())
        runBlocking { EmailIngestion.stage(db,"test@example.com",email) }
        val row=runBlocking { dao.snapshot().single { it.merchant==merchant } }
        try {
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(merchant))
            compose.onNodeWithTag("new-${row.id}",useUnmergedTree=true).assertExists()
            compose.onNodeWithText(merchant).performClick()
            compose.onNodeWithText("Original email").performScrollTo().assertExists()
            compose.onNodeWithTag("categorySearch").performScrollTo().performClick().performTextInput(category)
            compose.onNodeWithTag("addSearchedCategory").performScrollTo().performClick()
            compose.onNodeWithText("Save changes").performClick()
            compose.waitUntil(5000) { runBlocking { dao.snapshot().single { it.id==row.id }.tag==category } }
            assertFalse(runBlocking { dao.snapshot().single { it.id==row.id }.reviewed })
            assertEquals(category,runBlocking { dao.rule(MerchantRules.key(merchant)!!,"OUT")?.tag })
            compose.onNodeWithTag("approve-${row.id}").performClick()
            compose.waitUntil(5000) { runBlocking { dao.snapshot().single { it.id==row.id }.reviewed } }
        } finally {
            runBlocking { dao.snapshot().filter { it.id==row.id }.forEach { dao.delete(it) };dao.deleteRule(MerchantRules.key(merchant)!!,"OUT") }
            db.openHelper.writableDatabase.execSQL("DELETE FROM email_imports WHERE `key` = ?",arrayOf(EmailIngestion.key("test@example.com",email.id)))
            db.openHelper.writableDatabase.execSQL("DELETE FROM tags WHERE name = ? AND NOT EXISTS (SELECT 1 FROM transactions WHERE tag = ?)",arrayOf(category,category))
        }
    }
}
