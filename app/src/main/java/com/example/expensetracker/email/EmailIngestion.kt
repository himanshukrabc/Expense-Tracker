package com.example.expensetracker.email

import androidx.room.withTransaction
import com.example.expensetracker.data.*
import java.time.ZoneId
import java.security.MessageDigest
import java.util.Locale

enum class EmailOutcome { Imported, ExcludedDuplicate, AlreadySeen, Unsupported }
object EmailIngestion {
    fun key(mailbox: String, id: String): String = "gmail:" + MessageDigest.getInstance("SHA-256")
        .digest("${mailbox.trim().lowercase(Locale.ROOT)}|$id".toByteArray()).joinToString("") { "%02x".format(it) }
    suspend fun stage(db: ExpenseDatabase, mailbox: String, email: CardEmail): EmailOutcome = db.withTransaction {
        val dao = db.transactions()
        val key = key(mailbox,email.id)
        if(dao.emailImport(key)?.state?.let { it != "UNSUPPORTED" } == true) return@withTransaction EmailOutcome.AlreadySeen
        val result = CardEmailParser.parse(email)
        if(result !is EmailParseResult.Purchase) {
            dao.recordEmail(EmailImport(key,mailbox,email.id,"UNSUPPORTED",null,(result as EmailParseResult.Skipped).reason))
            return@withTransaction EmailOutcome.Unsupported
        }
        val parsed = result.value.transaction
        val rows = dao.snapshot()
        val exact = rows.firstOrNull { it.messageHash == key || (parsed.reference != null && it.reference == parsed.reference &&
            it.amountMinor == parsed.amountMinor && it.direction == parsed.direction.name && it.accountSuffix == parsed.accountSuffix) }
        if(exact != null) {
            dao.recordEmail(EmailImport(key,mailbox,email.id,"DUPLICATE",exact.id,null))
            return@withTransaction EmailOutcome.AlreadySeen
        }
        val possible = CrossSourceDuplicates.possible(parsed,result.value.date,rows,"SMS")
        val rule = MerchantRules.key(parsed.merchant)?.let { dao.rule(it,parsed.direction.name) }
        val id = dao.insert(TransactionEntity(amountMinor=parsed.amountMinor,direction=parsed.direction.name,
            merchant=rule?.name ?: parsed.merchant,accountSuffix=parsed.accountSuffix,reference=parsed.reference,
            messageHash=key,originalMessage=CardEmailParser.evidence(email),tag=rule?.tag ?: "Uncategorized",
            recordedAt=result.value.date.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),source="EMAIL",
            treatment=if(possible != null) "EXCLUDED" else "NORMAL",importNote=if(possible != null) CrossSourceDuplicates.NOTE else null))
        dao.recordEmail(EmailImport(key,mailbox,email.id,"IMPORTED",id,null))
        if(possible == null) EmailOutcome.Imported else EmailOutcome.ExcludedDuplicate
    }
}
