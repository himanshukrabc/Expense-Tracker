package com.example.expensetracker.data

import androidx.room.withTransaction
import com.example.expensetracker.parser.ParseResult
import com.example.expensetracker.parser.SmsParser
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Locale

object MerchantRules {
    fun key(name: String?): String? = name?.trim()?.lowercase(Locale.ROOT)
        ?.replace(Regex("\\s+"), " ")
        ?.takeUnless { it.isBlank() || it in setOf("payment", "manual payment", "unknown", "unknown merchant") }

    fun sourceKey(transaction: TransactionEntity): String? = if (transaction.originalMessage == "Added manually") {
        key(transaction.merchant)
    } else {
        key((SmsParser.parse(transaction.originalMessage) as? ParseResult.Success)?.transaction?.merchant)
    }

    fun inMonth(transaction: TransactionEntity, month: YearMonth, zone: ZoneId = ZoneId.systemDefault()) =
        YearMonth.from(Instant.ofEpochMilli(transaction.recordedAt).atZone(zone)) == month

    // Called only for user assignments, not for automatically categorized imports.
    suspend fun remember(dao: TransactionDao, source: TransactionEntity, name: String, tag: String, direction: String) {
        val identity = sourceKey(source) ?: return
        if (direction != source.direction) dao.deleteRule(identity, source.direction)
        if (tag == "Uncategorized") dao.deleteRule(identity, direction)
        else dao.saveRule(MerchantRule(identity, direction, name, tag))
    }

    // Only unambiguous assignments are learned; never use the edited display name as an SMS identity.
    fun learn(transactions: List<TransactionEntity>): List<MerchantRule> = transactions
        .filter { it.tag != "Uncategorized" }
        .mapNotNull { t -> sourceKey(t)?.let { (it to t.direction) to t } }
        .groupBy({ it.first }, { it.second })
        .mapNotNull { (identity, rows) ->
            if (rows.map { it.tag }.distinct().size != 1) return@mapNotNull null
            if (rows.map { key(it.merchant) }.distinct().size != 1) return@mapNotNull null
            MerchantRule(identity.first, identity.second,
                rows.first().merchant?.takeIf { key(it) != null } ?: identity.first, rows.first().tag)
        }

    suspend fun learnMonth(db: ExpenseDatabase, month: YearMonth): Int = db.withTransaction {
        val dao = db.transactions()
        var created = 0
        learn(dao.snapshot().filter { inMonth(it, month) }).forEach { rule ->
            // Explicit remembered rules win over bulk learning from history.
            if (dao.rule(rule.sourceKey, rule.direction) == null) {
                dao.saveRule(rule)
                created++
            }
        }
        created
    }

    suspend fun categorizeMonth(db: ExpenseDatabase, month: YearMonth): Int =
        categorizeRange(db, month.atDay(1), month.plusMonths(1).atDay(1))

    suspend fun categorizeRange(db: ExpenseDatabase, start: LocalDate, end: LocalDate): Int = db.withTransaction {
        require(end > start)
        val zone = ZoneId.systemDefault()
        val since = start.atStartOfDay(zone).toInstant().toEpochMilli()
        val until = end.atStartOfDay(zone).toInstant().toEpochMilli()
        val dao = db.transactions()
        var changed = 0
        dao.snapshot().filter { it.recordedAt >= since && it.recordedAt < until && it.tag == "Uncategorized" }.forEach { t ->
            val rule = sourceKey(t)?.let { dao.rule(it, t.direction) }
            if (rule != null) {
                dao.addTag(TagEntity(rule.tag))
                dao.setTag(t.id, rule.tag)
                changed++
            }
        }
        changed
    }
}
