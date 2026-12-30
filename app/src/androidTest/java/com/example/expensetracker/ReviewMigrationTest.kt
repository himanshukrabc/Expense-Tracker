package com.example.expensetracker

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class ReviewMigrationTest {
    @Test fun upgradePreservesHistoryAndNewTransactionsRequireApproval() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val name = "review-migration-test.db"
        context.deleteDatabase(name)
        val old = context.openOrCreateDatabase(name, 0, null)
        val schema = instrumentation.context.assets.open("com.example.expensetracker.data.ExpenseDatabase/4.json")
            .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
        val entities = schema.getJSONArray("entities")
        for (i in 0 until entities.length()) {
            val entity = entities.getJSONObject(i)
            val table = entity.getString("tableName")
            old.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
            val indices = entity.optJSONArray("indices") ?: org.json.JSONArray()
            for (j in 0 until indices.length()) {
                old.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}", table))
            }
        }
        old.execSQL("INSERT INTO transactions (id, amountMinor, direction, merchant, messageHash, originalMessage, treatment, tag, recordedAt) VALUES (1,12345,'OUT','Renamed store','old-row','Original SMS','EXCLUDED','CC',1000)")
        old.execSQL("INSERT INTO tags (name) VALUES ('CC')")
        old.execSQL("INSERT INTO merchant_rules (sourceKey,direction,name,tag) VALUES ('source store','OUT','Renamed store','CC')")
        old.version = 4
        old.close()
        var db = Room.databaseBuilder(context, ExpenseDatabase::class.java, name)
            .addMigrations(ExpenseDatabase.MIGRATION_4_5, ExpenseDatabase.MIGRATION_5_6).build()
        try {
            val history = db.transactions().snapshot().single()
            assertTrue(history.reviewed)
            assertEquals("Renamed store", history.merchant)
            assertEquals("CC", history.tag)
            assertEquals("EXCLUDED", history.treatment)
            assertEquals(12345L, history.amountMinor)
            assertEquals("Original SMS", history.originalMessage)
            assertEquals("CC", db.transactions().rule("source store", "OUT")?.tag)
            val id = db.transactions().insert(TransactionEntity(amountMinor=5000, direction="OUT", merchant="New store",
                accountSuffix=null, reference=null, messageHash="new-row", originalMessage="New SMS"))
            assertFalse(db.transactions().snapshot().single { it.id == id }.reviewed)
            db.transactions().markReviewed(id)
            db.close()
            db = Room.databaseBuilder(context, ExpenseDatabase::class.java, name).build()
            assertTrue(db.transactions().snapshot().single { it.id == id }.reviewed)
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
