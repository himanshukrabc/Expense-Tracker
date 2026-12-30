package com.example.expensetracker.email

import com.example.expensetracker.parser.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

data class CardEmail(val id: String, val sender: String, val subject: String, val body: String, val receivedAt: Long)
data class EmailPurchase(val transaction: ParsedTransaction, val date: LocalDate)
sealed interface EmailParseResult {
    data class Purchase(val value: EmailPurchase): EmailParseResult
    data class Skipped(val reason: String): EmailParseResult
}

object CardEmailParser {
    const val SENDER = "onlinesbicard@sbicard.com"
    private val purchase = Regex("(?:\\bRs\\.?|\\bINR|₹)\\s*([0-9][0-9,]*(?:\\.[0-9]+)?)\\s+spent on your SBI Credit Card ending(?: in)?\\s*(?:[xX*]+\\s*)?([0-9]{4})\\s+at\\s+(.+?)\\s+on\\s+([0-9]{2}/[0-9]{2}/(?:[0-9]{4}|[0-9]{2}))(?=[.\\s]|$)", RegexOption.IGNORE_CASE)
    fun senderAddress(header: String): String = (Regex("<([^<>]+)>").find(header)?.groupValues?.get(1)
        ?: header.trim().substringAfterLast(' ')).lowercase(Locale.ROOT).trim()

    fun parse(email: CardEmail): EmailParseResult {
        if(senderAddress(email.sender) != SENDER) return EmailParseResult.Skipped("Unsupported sender")
        if(!email.subject.contains("transaction alert",true)) return EmailParseResult.Skipped("Not a purchase alert")
        if(email.body.length > 100_000) return EmailParseResult.Skipped("Message too large")
        val body = email.body.replace('\u00a0',' ').replace(Regex("\\s+")," ")
        val matches = purchase.findAll(body).toList()
        if(matches.size != 1) return EmailParseResult.Skipped("Purchase format needs attention; no transaction added")
        val m = matches.single()
        val nonFinal = Regex("\\b(?:declined|failed|pending|unsuccessful|reversed|reversal|refunded|refund)\\b",RegexOption.IGNORE_CASE)
        if(nonFinal.containsMatchIn(email.subject + " " + body.substring(0,m.range.last+1)))
            return EmailParseResult.Skipped("Non-final payment status needs attention")
        val merchant = m.groupValues[3].trim()
        if(merchant.length !in 2..100) return EmailParseResult.Skipped("Unclear merchant")
        // Reuse existing INR validation, while excluding advertisements and disclaimer wording.
        val canonical = "INR ${m.groupValues[1]} spent on card ending XX${m.groupValues[2]} at $merchant."
        val parsed = (SmsParser.parse(canonical) as? ParseResult.Success)?.transaction
            ?: return EmailParseResult.Skipped("Amount or direction needs attention")
        val rawDate = m.groupValues[4]
        val date = try {
            LocalDate.parse(rawDate, DateTimeFormatter.ofPattern(if(rawDate.length == 8) "dd/MM/uu" else "dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT))
        } catch (_: java.time.DateTimeException) { return EmailParseResult.Skipped("Invalid transaction date") }
        return EmailParseResult.Purchase(EmailPurchase(parsed.copy(merchant = merchant, accountSuffix = m.groupValues[2], reference = null),date))
    }
    fun evidence(email: CardEmail) = "From: ${email.sender}\nSubject: ${email.subject}\n\n${email.body}"
    fun parseEvidence(text: String): EmailParseResult {
        val headers = text.substringBefore("\n\n")
        val from = headers.lineSequence().firstOrNull { it.startsWith("From: ") }?.removePrefix("From: ") ?: ""
        val subject = headers.lineSequence().firstOrNull { it.startsWith("Subject: ") }?.removePrefix("Subject: ") ?: ""
        return parse(CardEmail("",from,subject,text.substringAfter("\n\n",""),0))
    }
}
