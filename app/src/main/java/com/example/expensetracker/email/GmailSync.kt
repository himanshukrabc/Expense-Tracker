package com.example.expensetracker.email

import com.example.expensetracker.data.ExpenseDatabase
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

data class GmailSummary(val imported: Int, val duplicates: Int, val skipped: Int, val unsupported: Int) {
    fun text(): String = "$imported imported · $skipped skipped" +
        (if(duplicates > 0) " · $duplicates possible duplicates excluded for review" else "") +
        (if(unsupported > 0) " · $unsupported unsupported alerts" else "")
}
object GmailSync {
    suspend fun run(api: GmailApi, db: ExpenseDatabase, mailbox: String, since: Long, until: Long,
        onProgress: suspend (Int) -> Unit = {}): GmailSummary {
        var imported = 0; var duplicates = 0; var skipped = 0; var unsupported = 0; var scanned = 0
        var cursor: String? = null
        val seenPages = mutableSetOf<String>()
        do {
            currentCoroutineContext().ensureActive()
            val page = api.list(since,until,cursor)
            for(id in page.ids) {
                currentCoroutineContext().ensureActive()
                val key = EmailIngestion.key(mailbox,id)
                if(db.transactions().emailImport(key)?.state?.let { it != "UNSUPPORTED" } == true) skipped++
                else {
                    val email = api.message(id)
                    if(email.receivedAt < since || email.receivedAt > until) skipped++
                    else when(EmailIngestion.stage(db,mailbox,email)) {
                        EmailOutcome.Imported -> imported++
                        EmailOutcome.ExcludedDuplicate -> { imported++; duplicates++ }
                        EmailOutcome.AlreadySeen -> skipped++
                        EmailOutcome.Unsupported -> unsupported++
                    }
                }
                scanned++; onProgress(scanned)
            }
            cursor = page.next
            check(cursor == null || seenPages.add(cursor)) { "Repeated Gmail page" }
        } while(cursor != null)
        return GmailSummary(imported,duplicates,skipped,unsupported)
    }
}
