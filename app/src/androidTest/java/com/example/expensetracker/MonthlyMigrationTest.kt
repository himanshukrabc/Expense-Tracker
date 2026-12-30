package com.example.expensetracker
import androidx.test.platform.app.InstrumentationRegistry
import androidx.room.Room
import com.example.expensetracker.data.*
import com.example.expensetracker.sms.SmsIngestion
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
class MonthlyMigrationTest {
 @Test fun tagsSurviveMigrationAndReopen() = runBlocking {
 val context=InstrumentationRegistry.getInstrumentation().targetContext
 val name="monthly-migration.db";context.deleteDatabase(name)
 val old=context.openOrCreateDatabase(name,0,null)
 old.execSQL("CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amountMinor` INTEGER NOT NULL, `direction` TEXT NOT NULL, `merchant` TEXT, `accountSuffix` TEXT, `reference` TEXT, `messageHash` TEXT NOT NULL, `originalMessage` TEXT NOT NULL, `treatment` TEXT NOT NULL DEFAULT 'NORMAL', `recordedAt` INTEGER NOT NULL)")
 old.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_transactions_messageHash` ON `transactions` (`messageHash`)")
 old.execSQL("CREATE TABLE IF NOT EXISTS `sms_review` (`key` TEXT NOT NULL, `body` TEXT NOT NULL, `sender` TEXT NOT NULL, `receivedAt` INTEGER NOT NULL, `reason` TEXT NOT NULL, `resolved` INTEGER NOT NULL, PRIMARY KEY(`key`))")
 old.execSQL("INSERT INTO transactions (amountMinor,direction,messageHash,originalMessage,recordedAt,treatment) VALUES (50000,'OUT','monthly','sample',1,'NORMAL')")
 old.version=2;old.close()
 var db=Room.databaseBuilder(context,ExpenseDatabase::class.java,name).addMigrations(ExpenseDatabase.MIGRATION_2_3, ExpenseDatabase.MIGRATION_3_4, ExpenseDatabase.MIGRATION_4_5, ExpenseDatabase.MIGRATION_5_6).build()
 val t=db.transactions().snapshot().single()
 assertEquals("Uncategorized",t.tag)
 assertTrue(t.reviewed)
 db.transactions().addTag(TagEntity("Hobby"));db.transactions().setTag(t.id,"Hobby");db.close()
 db=Room.databaseBuilder(context,ExpenseDatabase::class.java,name).build()
 assertEquals("Hobby",db.transactions().snapshot().single().tag)
 assertEquals(50000L,db.transactions().snapshot().single().amountMinor)
 db.close();context.deleteDatabase(name);Unit
 }
 @Test fun successfulSmsAutomaticallyAddsTaggedTransactionOnce() = runBlocking {
 val context=InstrumentationRegistry.getInstrumentation().targetContext
 val dao=ExpenseDatabase.get(context).transactions()
 val date=System.currentTimeMillis();val body="INR 123.45 debited at Netflix. Ref AUTO$date."
 SmsIngestion.stage(context,body,"TEST-AUTO",date)
 SmsIngestion.stage(context,body,"TEST-AUTO",date+1000)
 val saved=dao.snapshot().filter { it.originalMessage==body }
 assertEquals(1,saved.size);assertEquals("Uncategorized",saved.single().tag)
 dao.delete(saved.single())
 }
}
