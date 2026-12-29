package com.example.expensetracker

import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AutomaticRulesTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun row(hash: String, tag: String = "Uncategorized", reviewed: Boolean = false) =
        TransactionEntity(amountMinor=10000, direction="OUT", merchant="Source Store", tag=tag, reviewed=reviewed,
            accountSuffix=null,reference=null,messageHash=hash,originalMessage="INR 100 debited at Source Store.")

    @Test fun rememberingRuleImmediatelyFillsHistoryWithoutOverwritingAssignmentsOrApproving() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ExpenseDatabase::class.java).build()
        try {
            val dao = db.transactions()
            val pending = dao.insert(row("pending").copy(recordedAt=1))
            val approved = dao.insert(row("approved",reviewed=true))
            val assigned = dao.insert(row("assigned",tag="Food"))
            val before = dao.snapshot().associateBy { it.id }
            db.withTransaction { MerchantRules.remember(dao,row("source"),"Friendly Store","Bills","OUT") }
            val after = dao.snapshot().associateBy { it.id }
            assertEquals(before.getValue(pending).copy(tag="Bills"),after.getValue(pending))
            assertEquals(before.getValue(approved).copy(tag="Bills"),after.getValue(approved))
            assertEquals(before.getValue(assigned),after.getValue(assigned))
            assertEquals(0,MerchantRules.categorizeAll(db))
        } finally { db.close() }
    }

    @Test fun startupBackfillUsesOnlyMatchingSavedRulesAndIsIdempotent() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, ExpenseDatabase::class.java).build()
        try {
            val dao = db.transactions()
            dao.saveRule(MerchantRule("source store","OUT","Store","Bills"))
            val matching = dao.insert(row("matching"))
            val incoming = dao.insert(row("incoming").copy(direction="IN",originalMessage="INR 100 credited from Source Store."))
            assertEquals(1,MerchantRules.categorizeAll(db))
            val rows = dao.snapshot().associateBy { it.id }
            assertEquals("Bills",rows.getValue(matching).tag)
            assertFalse(rows.getValue(matching).reviewed)
            assertEquals("Uncategorized",rows.getValue(incoming).tag)
            assertEquals(0,MerchantRules.categorizeAll(db))
        } finally { db.close() }
    }
}
