package com.example.expensetracker

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.*
import com.example.expensetracker.sms.SmsIngestion
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.time.YearMonth
import java.time.ZoneId

class MerchantRulesIntegrationTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun date(month: YearMonth) = month.atDay(5).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    @Test fun bankNarrationsUseLearnedRulesAndRemainUnapproved() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ExpenseDatabase::class.java).build()
        try {
            val dao = db.transactions()
            dao.saveRule(MerchantRule("example investments", "OUT", "My investments", "Investment"))
            val body = "INR 100 debited from Bank XX1234. Info: ACH D- EXAMPLE INVESTMENTS-SIPABC123456. Avl bal INR 900"
            SmsIngestion.stage(context, body, "TEST", 100000L, db)
            SmsIngestion.stage(context, body, "TEST", 100001L, db)
            val investment = dao.snapshot().single()
            assertEquals("My investments", investment.merchant)
            assertEquals("Investment", investment.tag)
            assertEquals(10000L, investment.amountMinor)
            assertFalse(investment.reviewed)
            SmsIngestion.stage(context, "We received your payment of INR 500.", "TEST", 200000L, db)
            SmsIngestion.stage(context, "GROWWINVESTTECH reported your Fund bal Rs.0.000 & Securities bal 0.000.", "TEST", 300000L, db)
            assertEquals(1, dao.snapshot().size)
            SmsIngestion.stage(context, "We have received a payment of Rs.1332 against your rental payment. Thank you for renting with Rentomojo.", "TEST", 400000L, db)
            val rental = dao.snapshot().single { it.merchant == "Rentomojo" }
            assertEquals("OUT", rental.direction)
            assertFalse(rental.reviewed)
        } finally { db.close() }
    }

    @Test fun applyingRulesOnlyChangesTheSelectedDateRange() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ExpenseDatabase::class.java).build()
        try {
            val dao = db.transactions()
            val day = java.time.LocalDate.of(2026,12,5)
            val zone = ZoneId.systemDefault()
            dao.saveRule(MerchantRule("source store", "OUT", "Store", "Bills"))
            val sample = TransactionEntity(amountMinor=10000,direction="OUT",merchant="Source Store",accountSuffix=null,
                reference=null,messageHash="day1",originalMessage="INR 100 debited at Source Store.",
                recordedAt=day.atStartOfDay(zone).toInstant().toEpochMilli())
            val inside = dao.insert(sample)
            val outside = dao.insert(sample.copy(messageHash="day2", recordedAt=day.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()))
            assertEquals(1,MerchantRules.categorizeRange(db,day,day.plusDays(1)))
            assertEquals("Bills",dao.snapshot().single { it.id == inside }.tag)
            assertEquals("Uncategorized",dao.snapshot().single { it.id == outside }.tag)
        } finally { db.close() }
    }

    @Test fun decemberLearningCategorizesNovemberAndFutureImportsWithoutOverwritingEdits() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ExpenseDatabase::class.java).build()
        try {
            val dao = db.transactions()
            val december = YearMonth.of(2026, 12)
            val november = YearMonth.of(2026, 11)
            val sample = TransactionEntity(amountMinor=10000, direction="OUT", merchant="Friendly Store", tag="Bills", accountSuffix=null, reference=null,
                messageHash="dec", originalMessage="INR 100 debited at Source Store.", recordedAt=date(december))
            dao.insert(sample)
            val unmatchedId = dao.insert(sample.copy(messageHash="nov", tag="Uncategorized", merchant="Source Store", recordedAt=date(november)))
            val editedId = dao.insert(sample.copy(messageHash="nov-edited", tag="Food", recordedAt=date(november)))
            assertEquals(1, MerchantRules.learnMonth(db, december))
            assertEquals(0, MerchantRules.learnMonth(db, december))
            assertEquals(1, MerchantRules.categorizeMonth(db, november))
            assertEquals(0, MerchantRules.categorizeMonth(db, november))
            val rows = dao.snapshot().associateBy { it.id }
            assertEquals("Bills", rows.getValue(unmatchedId).tag)
            assertEquals("Source Store", rows.getValue(unmatchedId).merchant)
            assertEquals("Food", rows.getValue(editedId).tag)
            val body = "INR 250 debited at Source Store. Ref FUTURE12345."
            SmsIngestion.stage(context, body, "TEST", date(december)+10000, db)
            SmsIngestion.stage(context, body, "TEST", date(december)+10001, db)
            val future = dao.snapshot().filter { it.originalMessage == body }.single()
            assertEquals("Bills", future.tag)
            assertEquals("Friendly Store", future.merchant)
            assertFalse(future.reviewed)
            dao.markReviewed(future.id)
            SmsIngestion.stage(context, body, "TEST", date(december)+10000, db)
            assertTrue(dao.snapshot().single { it.id == future.id }.reviewed)
            SmsIngestion.stage(context, "INR 250 credited from Source Store. Ref FUTURECREDIT123.", "TEST", date(december)+20000, db)
            assertEquals("Uncategorized", dao.snapshot().single { it.direction == "IN" }.tag)
        } finally { db.close() }
    }

    @Test fun rulesPersistAfterReopeningDatabase() = runBlocking {
        val name = "merchant-rules-test.db"
        context.deleteDatabase(name)
        var db = Room.databaseBuilder(context, ExpenseDatabase::class.java, name).build()
        try {
            db.transactions().saveRule(MerchantRule("store", "OUT", "Store", "Bills"))
            db.close()
            db = Room.databaseBuilder(context, ExpenseDatabase::class.java, name).build()
            assertEquals("Bills", db.transactions().rule("store", "OUT")?.tag)
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
