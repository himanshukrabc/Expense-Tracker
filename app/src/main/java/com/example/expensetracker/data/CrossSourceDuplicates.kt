package com.example.expensetracker.data

import com.example.expensetracker.parser.ParsedTransaction
import java.time.LocalDate
import java.time.Instant
import java.time.ZoneId

object CrossSourceDuplicates {
    fun possible(parsed: ParsedTransaction, date: LocalDate, rows: List<TransactionEntity>, otherSource: String): TransactionEntity? {
        if(parsed.accountSuffix == null || MerchantRules.key(parsed.merchant) == null) return null
        return rows.firstOrNull {
            it.source == otherSource && it.amountMinor == parsed.amountMinor && it.direction == parsed.direction.name &&
                it.accountSuffix == parsed.accountSuffix && MerchantRules.sourceKey(it) == MerchantRules.key(parsed.merchant) &&
                Instant.ofEpochMilli(it.recordedAt).atZone(ZoneId.systemDefault()).toLocalDate() == date
        }
    }
    const val NOTE = "Possible duplicate · check before including"
}
