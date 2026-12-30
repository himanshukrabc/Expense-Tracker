package com.example.expensetracker

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.*
import com.example.expensetracker.email.*
import com.example.expensetracker.sms.SmsIngestion
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class GmailIntegrationTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val date = LocalDate.of(2026,11,5)
    private val timestamp get() = date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    private fun email(id: String = "email-1") = CardEmail(id,CardEmailParser.SENDER,"Transaction Alert for SBI Card",
        "Rs.100.00 spent on your SBI Credit Card ending 1234 at EXAMPLE STORE on 05/11/26. Offer Rs.200, minimum Rs.2500.",timestamp+86400000)
    @Test fun importsUseRulesAndPurchaseDateAndNeverApproveOrRepeat() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context,ExpenseDatabase::class.java).build()
        try {
            val dao = db.transactions()
            dao.saveRule(MerchantRule("example store","OUT","Friendly shop","Food"))
            assertEquals(EmailOutcome.Imported,EmailIngestion.stage(db,"test@example.com",email()))
            val t = dao.snapshot().single()
            assertEquals("Friendly shop",t.merchant);assertEquals("Food",t.tag);assertEquals("EMAIL",t.source)
            assertFalse(t.reviewed);assertEquals(timestamp,t.recordedAt)
            dao.markReviewed(t.id)
            assertEquals(EmailOutcome.AlreadySeen,EmailIngestion.stage(db,"test@example.com",email()))
            assertTrue(dao.snapshot().single().reviewed)
            MerchantRules.remember(dao,t,"My store","Shopping","OUT")
            assertEquals("Shopping",dao.rule("example store","OUT")?.tag)
            dao.delete(dao.snapshot().single())
            assertEquals(EmailOutcome.AlreadySeen,EmailIngestion.stage(db,"test@example.com",email()))
            assertTrue(dao.snapshot().isEmpty())
        } finally { db.close() }
    }
    @Test fun uncertainCrossSourceMatchesAreExcludedAndBothDirectionsAreSafe() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context,ExpenseDatabase::class.java).build()
        try {
            SmsIngestion.stage(context,"INR 100 spent on card ending XX1234 at EXAMPLE STORE. Ref EXAMPLE123456.","TEST",timestamp,db)
            assertEquals(EmailOutcome.ExcludedDuplicate,EmailIngestion.stage(db,"test@example.com",email()))
            val imported = db.transactions().snapshot().single { it.source == "EMAIL" }
            assertEquals("EXCLUDED",imported.treatment);assertFalse(imported.reviewed);assertNotNull(imported.importNote)
            SmsIngestion.stage(context,"INR 100 spent on card ending XX1234 at EXAMPLE STORE. Ref EXAMPLE654321.","TEST",timestamp+120000,db)
            val sms = db.transactions().snapshot().single { it.reference == "EXAMPLE654321" }
            assertEquals("EXCLUDED",sms.treatment);assertFalse(sms.reviewed)
            // A separate real purchase with a distinct Gmail ID isn't discarded.
            assertEquals(EmailOutcome.ExcludedDuplicate,EmailIngestion.stage(db,"test@example.com",email("email-2")))
            assertEquals(4,db.transactions().snapshot().size)
        } finally { db.close() }
    }
    @Test fun repaymentsAndUnsupportedAlertsDoNotAlterTotals() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context,ExpenseDatabase::class.java).build()
        try {
            val message = email().copy(body="Payment of INR 100 received towards your credit card.")
            assertEquals(EmailOutcome.Unsupported,EmailIngestion.stage(db,"test@example.com",message))
            assertTrue(db.transactions().snapshot().isEmpty())
            // Future parser support can retry unsupported IDs instead of permanently losing them.
            assertEquals(EmailOutcome.Imported,EmailIngestion.stage(db,"test@example.com",email()))
        } finally { db.close() }
    }
}
