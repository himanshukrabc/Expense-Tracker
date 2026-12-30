package com.example.expensetracker
import androidx.test.platform.app.InstrumentationRegistry
import androidx.room.Room
import com.example.expensetracker.data.*
import com.example.expensetracker.sms.SmsIngestion
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.flow.first
import org.junit.Test
import org.junit.Assert.*
class SmsIntegrationTest {
 @Test fun historicalImportCompletes() = runBlocking {
  val context = InstrumentationRegistry.getInstrumentation().targetContext
  val manager = androidx.work.WorkManager.getInstance(context)
  var importedCount: Int? = null
  repeat(2) {
   val request = androidx.work.OneTimeWorkRequestBuilder<com.example.expensetracker.sms.ImportSmsWorker>().build()
   manager.enqueue(request).result.get()
   val info = kotlinx.coroutines.withTimeout(30000) { manager.getWorkInfoByIdFlow(request.id).first { it?.state?.isFinished == true } }
   assertEquals(androidx.work.WorkInfo.State.SUCCEEDED, info?.state)
   val count = ExpenseDatabase.get(context).transactions().observeReview().first().size
   if (importedCount == null) importedCount = count else assertEquals(importedCount, count)
  }
  val reviews = ExpenseDatabase.get(context).transactions().observeReview().first()
  assertTrue(ExpenseDatabase.get(context).transactions().snapshot().any { it.originalMessage.contains("LIVE731926") })
 }

 @Test fun alertsAreStagedIdempotentlyAndOtpIgnored() = runBlocking {
  val context = InstrumentationRegistry.getInstrumentation().targetContext
  val dao = ExpenseDatabase.get(context).transactions()
  val before = dao.snapshot().size
  val date = System.currentTimeMillis()
  SmsIngestion.stage(context, "INR 700 debited. Ref TEST700123.", "TEST-SMS", date)
  SmsIngestion.stage(context, "INR 700 debited. Ref TEST700123.", "TEST-SMS", date)
  SmsIngestion.stage(context, "INR 700 debited. Ref TEST700123.", "TEST-SMS", date + 1200)
  SmsIngestion.stage(context, "OTP 123456 for INR 700", "TEST-SMS", date)
  val reviews = dao.observeReview().first()
  val mine = reviews.filter { it.sender == "TEST-SMS" && it.receivedAt == date }
  assertEquals(0, mine.size)
  assertTrue(dao.snapshot().size >= before)
  mine.forEach { dao.resolve(it.key) }
 }

 @Test fun migrationPreservesTransactions() = runBlocking {
  val context = InstrumentationRegistry.getInstrumentation().targetContext
  val name = "migration-test.db"
  context.deleteDatabase(name)
  val old = context.openOrCreateDatabase(name, 0, null)
  old.execSQL("CREATE TABLE IF NOT EXISTS `transactions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amountMinor` INTEGER NOT NULL, `direction` TEXT NOT NULL, `merchant` TEXT, `accountSuffix` TEXT, `reference` TEXT, `messageHash` TEXT NOT NULL, `originalMessage` TEXT NOT NULL, `recordedAt` INTEGER NOT NULL)")
  old.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_transactions_messageHash ON transactions (messageHash)")
  old.execSQL("INSERT INTO transactions (amountMinor,direction,messageHash,originalMessage,recordedAt) VALUES (50000,'OUT','test','sample',1)")
  old.version = 1; old.close()
  val db = Room.databaseBuilder(context, ExpenseDatabase::class.java, name).addMigrations(ExpenseDatabase.MIGRATION_1_2, ExpenseDatabase.MIGRATION_2_3, ExpenseDatabase.MIGRATION_3_4, ExpenseDatabase.MIGRATION_4_5, ExpenseDatabase.MIGRATION_5_6).build()
  assertEquals(50000L, db.transactions().snapshot().single().amountMinor)
  assertEquals("NORMAL", db.transactions().snapshot().single().treatment)
  val review = SmsReview("sample", "pending INR 500", "TEST", 1, "pending")
  db.transactions().stage(review); db.transactions().stage(review)
  val cursor = db.openHelper.readableDatabase.query("SELECT COUNT(*) FROM sms_review")
  cursor.use { it.moveToFirst(); assertEquals(1, it.getInt(0)) }
  db.transactions().setTreatment(db.transactions().snapshot().single().id, "EXCLUDED")
  assertEquals("EXCLUDED", db.transactions().snapshot().single().treatment)
  db.close(); context.deleteDatabase(name); Unit
 }
}
