package com.example.expensetracker

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.data.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class GmailMigrationTest {
    @Test fun upgradePreservesTransactionsRulesAndReviewState() = runBlocking {
        val i = InstrumentationRegistry.getInstrumentation(); val context = i.targetContext
        val name = "gmail-migration-test.db";context.deleteDatabase(name)
        val old = context.openOrCreateDatabase(name,0,null)
        val schema = i.context.assets.open("com.example.expensetracker.data.ExpenseDatabase/5.json").bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
        val entities = schema.getJSONArray("entities")
        for(n in 0 until entities.length()) {
            val e=entities.getJSONObject(n);val table=e.getString("tableName")
            old.execSQL(e.getString("createSql").replace("\${TABLE_NAME}",table))
            val indices=e.optJSONArray("indices") ?: org.json.JSONArray()
            for(j in 0 until indices.length()) old.execSQL(indices.getJSONObject(j).getString("createSql").replace("\${TABLE_NAME}",table))
        }
        old.execSQL("INSERT INTO transactions (id,amountMinor,direction,merchant,messageHash,originalMessage,treatment,tag,recordedAt,reviewed) VALUES (1,12345,'OUT','Saved name','original','Original SMS','EXCLUDED','Food',1000,1)")
        old.execSQL("INSERT INTO transactions (id,amountMinor,direction,merchant,messageHash,originalMessage,treatment,tag,recordedAt,reviewed) VALUES (2,5000,'IN','Manual entry','manual','Added manually','NORMAL','Salary',2000,0)")
        old.execSQL("INSERT INTO merchant_rules VALUES ('source','OUT','Saved name','Food')")
        old.version=5;old.close()
        val db=Room.databaseBuilder(context,ExpenseDatabase::class.java,name).addMigrations(ExpenseDatabase.MIGRATION_5_6).build()
        try {
            val rows=db.transactions().snapshot().associateBy { it.id }
            assertEquals(2,rows.size);assertEquals("SMS",rows.getValue(1).source);assertEquals("MANUAL",rows.getValue(2).source)
            assertTrue(rows.getValue(1).reviewed);assertFalse(rows.getValue(2).reviewed)
            assertEquals("EXCLUDED",rows.getValue(1).treatment);assertEquals(12345L,rows.getValue(1).amountMinor)
            assertEquals("Saved name",rows.getValue(1).merchant);assertEquals("Food",db.transactions().rule("source","OUT")?.tag)
            assertNull(rows.getValue(1).importNote)
            db.transactions().recordEmail(EmailImport("test","test@example.com","m1","IMPORTED",1,null))
            assertEquals("m1",db.transactions().emailImport("test")?.messageId)
        } finally { db.close();context.deleteDatabase(name) }
    }
}
