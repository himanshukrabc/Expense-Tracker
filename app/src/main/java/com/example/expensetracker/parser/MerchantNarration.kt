package com.example.expensetracker.parser

enum class MerchantFormat { GENERIC, ACH, NEFT, FT, RECEIPT }

internal data class NarrationMerchant(val name: String, val reference: String?, val format: MerchantFormat)

/** Exact narration layouts; ambiguous layouts deliberately fall back to an unknown merchant. */
internal object MerchantNarration {
    private fun rx(pattern: String) = Regex(pattern, RegexOption.IGNORE_CASE)
    private val ach = rx("\\bInfo\\s*:\\s*ACH\\s+D-\\s*(.+?)(?=\\.\\s*(?:Avl|Available)\\s+bal(?:ance)?\\b|$)")
    private val neft = rx("\\bfor\\s+NEFT\\s+Cr-([A-Z]{4}0[A-Z0-9]{6})-(.+?)(?=\\.\\s*(?:Avl|Available)\\s+bal(?:ance)?\\b|$)")
    private val ft = rx("\\bfor\\s+FT-\\s*([A-Z0-9]{6,})-(.+?)(?=\\.\\s*(?:Avl|Available)\\s+bal(?:ance)?\\b|$)")
    private val afterMaskedAccount = rx("-\\s*[xX*]{2,}[0-9]{2,4}\\s*-\\s*(.+?)\\s*-?\\s*$")
    private val receiptName = rx("\\bthank\\s+you\\s+for\\s+(?:renting|shopping|booking)\\s+with\\s+(.+?)(?=\\.(?:\\s|$)|[!;]|$)")
    private val ref = rx("^[A-Z0-9]{6,}$")

    private fun name(raw: String): String? = raw.trim(' ', '.', '-').replace(Regex("\\s+"), " ")
        .takeIf { it.length in 2..80 && it.any(Char::isLetter) &&
            !rx("https?://|www\\.|[xX*]{2,}[0-9]|\\b(?:avl|available)\\s+bal").containsMatchIn(it) }

    fun receipt(text: String): NarrationMerchant? = receiptName.find(text)?.groupValues?.get(1)?.let(::name)
        ?.let { NarrationMerchant(it, null, MerchantFormat.RECEIPT) }

    fun extract(text: String, direction: Direction): NarrationMerchant? {
        if(direction == Direction.OUT) {
            ach.find(text)?.groupValues?.get(1)?.trim()?.trimEnd('.')?.let { payload ->
                val reference = payload.substringAfterLast('-', "").trim()
                val merchant = name(payload.substringBeforeLast('-', ""))
                if(merchant != null && ref.matches(reference)) return NarrationMerchant(merchant, reference, MerchantFormat.ACH)
            }
        } else {
            neft.find(text)?.groupValues?.get(2)?.trim()?.trimEnd('.')?.let { payload ->
                // Bank code is followed by counterparty, customer, and reference fields.
                // Spaced hyphens inside a company name are retained; extra unspaced fields are ambiguous.
                val fields = payload.split(Regex("(?<!\\s)-(?!\\s)"))
                if(fields.size == 3) {
                    val merchant = name(fields[0])
                    val customer = name(fields[1])
                    val reference = fields[2].trim()
                    if(merchant != null && customer != null && ref.matches(reference))
                        return NarrationMerchant(merchant, reference, MerchantFormat.NEFT)
                }
            }
            ft.find(text)?.let { match ->
                val payload = match.groupValues[2].trim().trimEnd('.')
                val merchant = afterMaskedAccount.find(payload)?.groupValues?.get(1)?.let(::name)
                if(merchant != null) return NarrationMerchant(merchant, match.groupValues[1], MerchantFormat.FT)
            }
        }
        return null
    }
}
