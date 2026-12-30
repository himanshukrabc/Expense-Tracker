package com.example.expensetracker.sms

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import androidx.work.*
import androidx.room.withTransaction
import com.example.expensetracker.data.*
import com.example.expensetracker.parser.*
import java.security.MessageDigest
import kotlinx.coroutines.flow.first

object SmsIngestion {
    fun enabled(context: Context) = context.getSharedPreferences("sms", Context.MODE_PRIVATE).getBoolean("enabled", false)
    fun permission(context: Context, name: String) = ContextCompat.checkSelfPermission(context, name) == PackageManager.PERMISSION_GRANTED
    suspend fun stage(context: Context, body: String, sender: String, date: Long, db: ExpenseDatabase = ExpenseDatabase.get(context)) {
        val result = SmsParser.parse(body)
        if (result is ParseResult.Ignored) return
        val reason = when(result) {
            is ParseResult.Success -> "Check extracted amount, direction, and whether this is already recorded."
            is ParseResult.NeedsReview -> result.reason
            else -> return
        }
        val key = MessageDigest.getInstance("SHA-256").digest("$sender|$date|$body".toByteArray()).joinToString("") { "%02x".format(it) }
        db.withTransaction {
            val parsed = (result as? ParseResult.Success)?.transaction
            // Broadcast timestamps and inbox insertion timestamps can differ slightly.
            // Only fold identical alerts with a reference; ambiguous alerts remain reviewable.
            val nearby = db.transactions().nearbyReview(sender, body, date)
            if (nearby != null && (parsed == null || db.transactions().reviewByKey(nearby)?.resolved == true)) return@withTransaction
            if (parsed != null) {
                val duplicate = db.transactions().snapshot().any {
                    it.messageHash == key || (parsed.reference != null && it.reference == parsed.reference &&
                        it.accountSuffix == parsed.accountSuffix && it.amountMinor == parsed.amountMinor && it.direction == parsed.direction.name)
                }
                val rule = MerchantRules.key(parsed.merchant)?.let { db.transactions().rule(it, parsed.direction.name) }
                val possible = CrossSourceDuplicates.possible(parsed,
                    java.time.Instant.ofEpochMilli(date).atZone(java.time.ZoneId.systemDefault()).toLocalDate(), db.transactions().snapshot(), "EMAIL")
                if (!duplicate) db.transactions().insert(TransactionEntity(
                    amountMinor = parsed.amountMinor, direction = parsed.direction.name,
                    merchant = rule?.name ?: parsed.merchant, accountSuffix = parsed.accountSuffix,
                    reference = parsed.reference, messageHash = key, originalMessage = body,
                    recordedAt = date, tag = rule?.tag ?: "Uncategorized",
                    treatment = if(possible != null) "EXCLUDED" else "NORMAL", importNote = if(possible != null) CrossSourceDuplicates.NOTE else null))
                db.transactions().stage(SmsReview(key, body, sender, date, "Imported", resolved = true))
                db.transactions().resolve(key)
                nearby?.let { db.transactions().resolve(it) }
            } else {
                db.transactions().stage(SmsReview(key, body, sender, date, reason))
            }
        }
    }
}

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION || !SmsIngestion.enabled(context)) return
        if (!SmsIngestion.permission(context, Manifest.permission.RECEIVE_SMS)) return
        val parts = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        if (parts.isEmpty()) return
        val body = parts.joinToString("") { it.messageBody.orEmpty() }
        // WorkManager Data has a 10 KB limit. Oversized messages remain available to historical import.
        if (body.toByteArray().size > 7000) return
        val data = workDataOf("body" to body, "sender" to parts.first().originatingAddress.orEmpty(), "date" to parts.first().timestampMillis)
        WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<IncomingSmsWorker>().setInputData(data).build())
    }
}
class IncomingSmsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!SmsIngestion.enabled(applicationContext) || !SmsIngestion.permission(applicationContext, Manifest.permission.RECEIVE_SMS)) return Result.success()
        return try {
            SmsIngestion.stage(applicationContext, inputData.getString("body").orEmpty(), inputData.getString("sender").orEmpty(), inputData.getLong("date", 0))
            Result.success()
        } catch (_: java.io.IOException) { Result.retry() }
    }
}
class ImportSmsWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    companion object { const val START_DATE = "startDate" }
    override suspend fun doWork(): Result {
        if (!SmsIngestion.permission(applicationContext, Manifest.permission.READ_SMS)) return Result.failure()
        val since = inputData.getLong(START_DATE, System.currentTimeMillis() - 30L * 24 * 60 * 60 * 1000)
        val until = System.currentTimeMillis()
        return try {
            val dao = ExpenseDatabase.get(applicationContext).transactions()
            val before = dao.snapshot().size
            val unresolvedBefore = dao.observeReview().first().size
            var scanned = 0
            applicationContext.contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI,
                arrayOf(Telephony.Sms.BODY, Telephony.Sms.ADDRESS, Telephony.Sms.DATE),
                "date >= ? AND date <= ?", arrayOf(since.toString(), until.toString()), "date ASC")?.use { cursor ->
                while(cursor.moveToNext()) {
                    if (isStopped) return Result.success()
                    scanned++
                    SmsIngestion.stage(applicationContext, cursor.getString(0).orEmpty(), cursor.getString(1).orEmpty(), cursor.getLong(2))
                }
            }
            val imported = dao.snapshot().size - before
            val unresolved = dao.observeReview().first().size - unresolvedBefore
            applicationContext.getSharedPreferences("sms", Context.MODE_PRIVATE).edit().putLong("lastImport", System.currentTimeMillis())
                .putString("summary", "$imported imported · $unresolved unresolved · ${scanned - imported - unresolved} skipped").apply()
            Result.success()
        } catch (_: SecurityException) { Result.failure() }
    }
}
