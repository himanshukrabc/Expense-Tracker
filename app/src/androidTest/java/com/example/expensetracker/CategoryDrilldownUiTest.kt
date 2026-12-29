package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class CategoryDrilldownUiTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun categoryDetailsSupportPeriodFilteringApprovalEditingAndExclusion() {
        val dao = ExpenseDatabase.get(InstrumentationRegistry.getInstrumentation().targetContext).transactions()
        val suffix = System.currentTimeMillis()
        val category = "Drilldown $suffix"
        val moved = "Moved $suffix"
        val today = LocalDate.now()
        val ids = mutableListOf<Long>()
        fun add(name: String, amount: Long, date: LocalDate = today, tag: String = category, direction: String = "OUT", treatment: String = "NORMAL"): Long = runBlocking {
            dao.insert(TransactionEntity(amountMinor=amount,direction=direction,merchant=name,tag=tag,treatment=treatment,
                accountSuffix=null,reference=null,messageHash="$suffix-$name",originalMessage="Synthetic analytics test",
                recordedAt=date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())).also { ids.add(it) }
        }
        val firstName = "Drill first $suffix"
        val secondName = "Drill second $suffix"
        val incomingName = "Drill incoming $suffix"
        val first = add(firstName,10000)
        val second = add(secondName,5000)
        add(incomingName,7000,direction="IN")
        add("Drill excluded $suffix",99900,treatment="EXCLUDED")
        val otherDate = if(today.dayOfMonth == 1) today.plusDays(1) else today.minusDays(1)
        val otherDayName = "Drill other day $suffix"
        add(otherDayName,2500,date=otherDate)
        try {
            compose.onNodeWithText("Analytics",useUnmergedTree=true).performClick()
            compose.onNodeWithText("Day").performClick()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("spending-category-$category"))
            compose.onNodeWithTag("spending-category-$category").performClick()
            compose.onNodeWithTag("categoryDrilldown").assertExists()
            compose.onNodeWithTag("categoryTotal").assertTextContains("150.00",substring=true)
            compose.onNodeWithText(otherDayName).assertDoesNotExist()
            compose.onNodeWithText(incomingName).assertDoesNotExist()
            compose.onNodeWithTag("new-$first",useUnmergedTree=true).assertExists()
            compose.onNodeWithTag("approve-$first").performClick()
            compose.waitUntil(5000) { runBlocking { dao.snapshot().first { it.id == first }.reviewed } }
            compose.onNodeWithTag("new-$first",useUnmergedTree=true).assertDoesNotExist()
            compose.onNodeWithText(firstName).performClick()
            compose.onNodeWithTag("transactionName").performTextReplacement("Drill renamed $suffix")
            compose.onNodeWithTag("categorySearch").performScrollTo().performClick().performTextInput(moved)
            compose.onNodeWithTag("addSearchedCategory").performScrollTo().performClick()
            compose.onNodeWithText("Save changes").performClick()
            compose.waitUntil(5000) { runBlocking { dao.snapshot().first { it.id == first }.tag == moved } }
            compose.onNodeWithText("Drill renamed $suffix").assertDoesNotExist()
            compose.onNodeWithTag("categoryTotal").assertTextContains("50.00",substring=true)
            compose.onNodeWithTag("inclusion-$second").performClick()
            compose.waitUntil(5000) { runBlocking { dao.snapshot().first { it.id == second }.treatment == "EXCLUDED" } }
            compose.onNodeWithText(secondName).assertExists()
            compose.onNodeWithTag("inclusion-$second").performClick()
            compose.waitUntil(5000) { runBlocking { dao.snapshot().first { it.id == second }.treatment == "NORMAL" } }
            compose.onNodeWithTag("categoryBack").performClick()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("✓ Day"))
            compose.onNodeWithText("✓ Day").assertExists()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("income-category-$category"))
            compose.onNodeWithTag("income-category-$category").performClick()
            compose.onNodeWithText(incomingName).assertExists()
            compose.onNodeWithText(secondName).assertDoesNotExist()
            compose.onNodeWithTag("categoryTotal").assertTextContains("70.00",substring=true)
        } finally {
            runBlocking { dao.snapshot().filter { it.id in ids }.forEach { dao.delete(it) } }
            val db = ExpenseDatabase.get(InstrumentationRegistry.getInstrumentation().targetContext)
            for(tag in listOf(category,moved)) db.openHelper.writableDatabase.execSQL("DELETE FROM tags WHERE name = ? AND NOT EXISTS (SELECT 1 FROM transactions WHERE tag = ?)",arrayOf(tag,tag))
        }
    }
}
