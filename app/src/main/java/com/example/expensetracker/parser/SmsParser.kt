package com.example.expensetracker.parser

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.util.Locale

enum class Direction { IN, OUT }
data class ParsedTransaction(
    val amountMinor: Long,
    val direction: Direction,
    val merchant: String?,
    val accountSuffix: String?,
    val reference: String?,
    val messageHash: String,
)
sealed interface ParseResult {
    data class Success(val transaction: ParsedTransaction) : ParseResult
    data class Ignored(val reason: String) : ParseResult
    data class NeedsReview(val reason: String) : ParseResult
}

/** Conservative INR starter parser. Unsupported messages never enter totals automatically. */
object SmsParser {
    private val credit = Regex("\\b(?:credited|received|deposited)\\b", RegexOption.IGNORE_CASE)
    private val debit = Regex("\\b(?:debited|spent|paid|withdrawn|sent)\\b", RegexOption.IGNORE_CASE)
    private val nonFinal = Regex("\\b(?:failed|declined|pending|processing|unsuccessful|reversed|reversal|refunded|refund)\\b", RegexOption.IGNORE_CASE)
    private val future = Regex("\\b(?:will be|to be|scheduled|due|requested|request|mandate|autopay|pay by)\\b", RegexOption.IGNORE_CASE)
    private val otp = Regex("\\b(?:otp|one[ -]time password|verification code)\\b", RegexOption.IGNORE_CASE)
    private val foreign = Regex("\\b(?:USD|EUR|GBP|AED|SGD)\\b|[$€£]", RegexOption.IGNORE_CASE)
    private val amount = Regex("(?:\\bINR\\s*|\\bRs\\.?\\s*|₹\\s*)([0-9][0-9,]*(?:\\.[0-9]+)?)(?![0-9]|\\.[0-9])", RegexOption.IGNORE_CASE)
    private val validNumber = Regex("(?:[0-9]+|[0-9]{1,3}(?:,[0-9]{3})+|[0-9]{1,2}(?:,[0-9]{2})*,[0-9]{3})(?:\\.[0-9]{1,2})?")
    private val balancePrefix = Regex("(?:available|avail|avl|avbl|a/?c|account|closing|remaining|current|total)?\\s*(?:balance|bal|limit|outstanding)\\s*[:.=-]?\\s*$", RegexOption.IGNORE_CASE)
    private val account = Regex("\\b(?:a/c|ac|acct|account|card)\\s*(?:no\\.?\\s*)?(?:ending\\s*(?:in\\s*)?|[xX*]+)([0-9]{3,4})\\b", RegexOption.IGNORE_CASE)
    private val reference = Regex("\\b(?:ref(?:erence)?|utr|rrn|txn(?:\\s*id)?)\\s*(?:no\\.?|id)?\\s*[:#.-]?\\s*([a-z0-9]{6,})\\b", RegexOption.IGNORE_CASE)
    private val merchant = Regex("\\b(?:at|to|from)\\s+([a-z0-9@& _/-]{2,60}?)(?=\\s+(?:on|via|ref|from|using|a/c|account|avl|available|bal|balance)\\b|[.,;]|$)", RegexOption.IGNORE_CASE)

    fun parse(raw: String): ParseResult {
        val text = raw.trim().replace(Regex("\\s+"), " ")
        if (text.isBlank()) return ParseResult.Ignored("Paste a message to get started.")
        if (text.length > 10_000) return ParseResult.NeedsReview("Message is too long. Paste one transaction SMS at a time.")
        if (otp.containsMatchIn(text)) return ParseResult.Ignored("Verification messages are not transactions.")
        val incoming = credit.containsMatchIn(text)
        val outgoing = debit.containsMatchIn(text)
        if (!incoming && !outgoing) return if (amount.containsMatchIn(text)) {
            ParseResult.NeedsReview("No completed debit or credit found. This may be a reminder, balance alert, or unsupported format.")
        } else ParseResult.Ignored("No financial transaction found.")
        if (nonFinal.containsMatchIn(text)) return ParseResult.NeedsReview("Failed, pending, refund, and reversal messages need review and are excluded from totals.")
        if (future.containsMatchIn(text)) return ParseResult.NeedsReview("This may describe a future payment or request. It has not been counted.")
        if (incoming && outgoing) return ParseResult.NeedsReview("Both money-in and money-out wording found. Paste one transaction at a time.")
        if (foreign.containsMatchIn(text)) return ParseResult.NeedsReview("This starter supports INR messages only.")
        val candidates = amount.findAll(text).filterNot {
            balancePrefix.containsMatchIn(text.substring(0, it.range.first).takeLast(55))
        }.toList()
        if (candidates.isEmpty()) return ParseResult.NeedsReview("Could not find a transaction amount with INR, Rs, or ₹.")
        val values = try {
            candidates.map {
                val number = it.groupValues[1]
                require(validNumber.matches(number))
                BigDecimal(number.replace(",", "")).setScale(2, RoundingMode.UNNECESSARY)
                    .movePointRight(2).longValueExact().also { value -> require(value > 0) }
            }.distinct()
        } catch (_: IllegalArgumentException) {
            return ParseResult.NeedsReview("Amount format is unsupported or invalid.")
        } catch (_: ArithmeticException) {
            return ParseResult.NeedsReview("Amount is too large or has more than two decimal places.")
        }
        if (values.size != 1) return ParseResult.NeedsReview("Multiple amounts found. Review the message before recording it.")
        return ParseResult.Success(ParsedTransaction(
            amountMinor = values.single(),
            direction = if (incoming) Direction.IN else Direction.OUT,
            merchant = merchant.findAll(text).firstOrNull {
                val phrase = it.value.lowercase(Locale.ROOT)
                val name = it.groupValues[1]
                (if (incoming) phrase.startsWith("from ") else !phrase.startsWith("from ")) &&
                    !Regex("^(?:a/c|account|card|acct)\\b", RegexOption.IGNORE_CASE).containsMatchIn(name)
            }?.groupValues?.get(1)?.trim(),
            accountSuffix = account.find(text)?.groupValues?.get(1),
            reference = reference.find(text)?.groupValues?.get(1),
            messageHash = hash(text.lowercase(Locale.ROOT)),
        ))
    }

    private fun hash(text: String): String = MessageDigest.getInstance("SHA-256")
        .digest(text.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
