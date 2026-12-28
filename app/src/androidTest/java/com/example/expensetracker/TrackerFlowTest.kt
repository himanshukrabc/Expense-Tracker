package com.example.expensetracker
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
class TrackerFlowTest {
 @get:Rule val compose = createAndroidComposeRule<MainActivity>()
 @Test fun editingCategoryStillRequiresExplicitApproval() {
  val context=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
  val dao=com.example.expensetracker.data.ExpenseDatabase.get(context).transactions()
  val id=kotlinx.coroutines.runBlocking { dao.insert(com.example.expensetracker.data.TransactionEntity(amountMinor=1000,direction="OUT",merchant="Zomato review test",accountSuffix=null,reference=null,messageHash="review-${System.currentTimeMillis()}",originalMessage="Synthetic Zomato payment")) }
  try {
   compose.waitUntil(5000) { kotlinx.coroutines.runBlocking { dao.snapshot().any { it.id == id } } }
   compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("needsReview"))
   compose.onNodeWithTag("needsReview").performClick()
   compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Zomato review test"))
   compose.onNodeWithText("Zomato review test").performClick()
   org.junit.Assert.assertEquals("Uncategorized", kotlinx.coroutines.runBlocking { dao.snapshot().first { it.id == id }.tag })
   compose.onNodeWithTag("categorySuggestion").performClick()
   compose.onNodeWithText("Save changes").performClick()
   compose.waitUntil(5000) { kotlinx.coroutines.runBlocking { dao.snapshot().first { it.id == id }.tag == "Food" } }
   org.junit.Assert.assertFalse(kotlinx.coroutines.runBlocking { dao.snapshot().first { it.id == id }.reviewed })
   compose.onNodeWithTag("new-$id", useUnmergedTree = true).assertExists()
   compose.onNodeWithTag("approve-$id").performClick()
   compose.waitUntil(5000) { kotlinx.coroutines.runBlocking { dao.snapshot().first { it.id == id }.reviewed } }
   compose.onNodeWithText("Zomato review test").assertDoesNotExist()
   compose.activityRule.scenario.recreate()
   org.junit.Assert.assertTrue(kotlinx.coroutines.runBlocking { dao.snapshot().first { it.id == id }.reviewed })
  } finally {
   kotlinx.coroutines.runBlocking { dao.snapshot().firstOrNull { it.id==id }?.let { dao.delete(it) } }
  }
 }
 @Test fun customTagCanBeSavedFromTransaction() {
  val context=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
  val db=com.example.expensetracker.data.ExpenseDatabase.get(context)
  val dao=db.transactions()
  val categoryName="Hobby ${System.currentTimeMillis()}"
  val id=kotlinx.coroutines.runBlocking { dao.insert(com.example.expensetracker.data.TransactionEntity(amountMinor=1000,direction="OUT",merchant="Tag editor test",accountSuffix=null,reference=null,messageHash="tag-editor-${System.currentTimeMillis()}",originalMessage="Synthetic tag editor test")) }
  try {
   compose.waitUntil(5000) { compose.onAllNodes(hasText("Tag editor test")).fetchSemanticsNodes().isNotEmpty() }
   compose.onNodeWithText("Tag editor test").performClick()
   compose.onNodeWithTag("transactionName").performTextReplacement("Renamed transaction")
   compose.onNodeWithTag("editMoneyIn").performClick()
   compose.onNodeWithTag("categorySearch").performClick().performTextInput(categoryName)
   compose.onNodeWithTag("addSearchedCategory").performScrollTo().performClick()
   compose.onNodeWithText("Save changes").performClick()
   compose.waitUntil(5000) { kotlinx.coroutines.runBlocking { dao.snapshot().first { it.id==id }.tag==categoryName } }
   org.junit.Assert.assertEquals("IN", kotlinx.coroutines.runBlocking { dao.snapshot().first { it.id==id }.direction })
   org.junit.Assert.assertEquals("Renamed transaction", kotlinx.coroutines.runBlocking { dao.snapshot().first { it.id==id }.merchant })
  } finally {
   kotlinx.coroutines.runBlocking { dao.snapshot().firstOrNull { it.id==id }?.let { dao.delete(it) } }
   db.openHelper.writableDatabase.execSQL("DELETE FROM tags WHERE name = ? AND NOT EXISTS (SELECT 1 FROM transactions WHERE tag = ?)", arrayOf(categoryName, categoryName))
  }
 }
 @Test fun manualFormSavesAmountDateAndCategory() {
  val context=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
  val dao=com.example.expensetracker.data.ExpenseDatabase.get(context).transactions()
  val name="Manual test ${System.currentTimeMillis()}"
  compose.onNodeWithText("Import",useUnmergedTree=true).performClick()
  compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("manualAmount"))
  compose.onNodeWithTag("manualAmount").performTextInput("125.50")
  compose.onNodeWithTag("manualMerchant").performScrollTo().performTextInput(name)
  if (compose.onAllNodesWithTag("quickCategory-Food").fetchSemanticsNodes().isNotEmpty()) {
   compose.onNodeWithTag("quickCategory-Food").performScrollTo().performClick()
  } else {
   compose.onNodeWithTag("categorySearch").performScrollTo().performClick().performTextInput("Food")
   if (compose.onAllNodesWithTag("addSearchedCategory").fetchSemanticsNodes().isNotEmpty()) compose.onNodeWithTag("addSearchedCategory").performScrollTo().performClick()
   else compose.onNode(hasText("Food") and hasAnyAncestor(isPopup())).performScrollTo().performClick()
  }
  compose.onNodeWithTag("manualSave").performScrollTo().performClick()
  compose.waitUntil(5000) { kotlinx.coroutines.runBlocking { dao.snapshot().any { it.merchant==name } } }
  val row=kotlinx.coroutines.runBlocking { dao.snapshot().single { it.merchant==name } }
  org.junit.Assert.assertEquals(12550L,row.amountMinor)
  org.junit.Assert.assertEquals("Food",row.tag)
  org.junit.Assert.assertFalse(row.reviewed)
  org.junit.Assert.assertEquals(java.time.LocalDate.now(),com.example.expensetracker.ui.transactionDate(row))
  kotlinx.coroutines.runBlocking {
   dao.delete(row)
   com.example.expensetracker.data.MerchantRules.key(name)?.let { dao.deleteRule(it, "OUT") }
  }
 }
 @Test fun excludeTogglePersistsAndRestoresRefund() {
  val context=androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
  val dao=com.example.expensetracker.data.ExpenseDatabase.get(context).transactions()
  val id=kotlinx.coroutines.runBlocking { dao.insert(com.example.expensetracker.data.TransactionEntity(amountMinor=5000,direction="IN",merchant="Exclude test",accountSuffix=null,reference=null,messageHash="exclude-${System.currentTimeMillis()}",originalMessage="Synthetic refund",treatment="REFUND")) }
  compose.waitForIdle()
  compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("exclude-$id"))
  compose.onNodeWithTag("exclude-$id").performClick()
  compose.waitUntil(5000) { kotlinx.coroutines.runBlocking { dao.snapshot().single { it.id==id }.treatment=="EXCLUDED" } }
  compose.activityRule.scenario.recreate()
  compose.waitForIdle()
  compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("exclude-$id"))
  compose.onNodeWithTag("exclude-$id").assertIsOn().performClick()
  compose.waitUntil(5000) { kotlinx.coroutines.runBlocking { dao.snapshot().single { it.id==id }.treatment=="REFUND" } }
  kotlinx.coroutines.runBlocking { dao.delete(dao.snapshot().single { it.id==id }) }
 }
 @Test fun bottomNavigationAndPeriods() {
  compose.onNodeWithText("Your month in money").assertIsDisplayed()
  compose.onNodeWithText("Analytics", useUnmergedTree=true).performClick()
  compose.onNodeWithText("Understand where your money goes").assertIsDisplayed()
  compose.onNodeWithText("Day").performClick()
  compose.onNodeWithText("✓ Day").assertIsDisplayed()
  compose.onNodeWithText("Week").performClick()
  compose.onNodeWithText("✓ Week").assertIsDisplayed()
  compose.onNodeWithText("Year").performClick()
  compose.onNodeWithText("✓ Year").assertIsDisplayed()
  compose.onNodeWithText("Import", useUnmergedTree=true).performClick()
  compose.onNodeWithText("Live SMS").assertIsDisplayed()
 }
}
