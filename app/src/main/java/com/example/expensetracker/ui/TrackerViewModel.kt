package com.example.expensetracker.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.expensetracker.data.ExpenseDatabase
import com.example.expensetracker.data.TransactionEntity
import com.example.expensetracker.parser.ParseResult
import com.example.expensetracker.parser.SmsParser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import androidx.room.withTransaction

class TrackerViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = ExpenseDatabase.get(application).transactions()
    fun approveTransaction(id: Long) {
        viewModelScope.launch {
            try {
                dao.markReviewed(id)
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { notice = "Could not approve transaction. Please try again." }
        }
    }
    val rules = dao.observeRules().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun applyRules(start: java.time.LocalDate, end: java.time.LocalDate) {
        if (saving) return
        saving = true
        viewModelScope.launch {
            try {
                val count = com.example.expensetracker.data.MerchantRules.categorizeRange(ExpenseDatabase.get(getApplication()), start, end)
                notice = "$count transactions categorized for $start to ${end.minusDays(1)}."
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { notice = "Could not apply rules. Please try again."
            } finally { saving = false }
        }
    }
    val tags = dao.observeTags().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    fun setTag(id: Long, raw: String) {
        val cleaned = raw.trim().take(40)
        val name = TagDefaults.standard.firstOrNull { it.equals(cleaned, true) } ?: cleaned
        if (name.isBlank()) return
        viewModelScope.launch {
            ExpenseDatabase.get(getApplication()).withTransaction {
                val current = dao.snapshot().firstOrNull { it.id == id } ?: return@withTransaction
                dao.addTag(com.example.expensetracker.data.TagEntity(name))
                dao.setTag(id, name)
                com.example.expensetracker.data.MerchantRules.remember(dao, current, current.merchant ?: "Payment", name, current.direction)
            }
        }
    }
    fun updateDetails(id: Long, rawName: String, rawTag: String, direction: String, onSaved: () -> Unit) {
        val name = rawName.trim().take(100)
        val raw = rawTag.trim().take(40)
        if (direction !in listOf("IN", "OUT")) return
        if (name.isBlank() || raw.isBlank()) { notice = "Name and category cannot be empty."; return }
        val tag = TagDefaults.standard.firstOrNull { it.equals(raw, true) } ?: raw
        viewModelScope.launch {
            try {
                ExpenseDatabase.get(getApplication()).withTransaction {
                    val current = dao.snapshot().firstOrNull { it.id == id } ?: return@withTransaction
                    dao.addTag(com.example.expensetracker.data.TagEntity(tag))
                    dao.updateDetails(id, name, tag, direction)
                    com.example.expensetracker.data.MerchantRules.remember(dao, current, name, tag, direction)
                    if (direction == "OUT") getApplication<Application>().getSharedPreferences("transaction_treatment", android.content.Context.MODE_PRIVATE).edit().putString("beforeExclude:$id", "NORMAL").apply()
                }
                onSaved()
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { notice = "Could not save changes. Please try again." }
        }
    }
    val review = dao.observeReview().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val transactions = dao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    var result by mutableStateOf<ParseResult?>(null)
        private set
    var notice by mutableStateOf<String?>(null)
        private set
    var saving by mutableStateOf(false)
        private set

    fun saveManual(amount: String, direction: String, merchant: String, date: String, tag: String, onSaved: () -> Unit) {
        if (saving) return
        val minor: Long
        val timestamp: Long
        try {
            minor = com.example.expensetracker.parser.ManualEntry.amountMinor(amount)
            timestamp = com.example.expensetracker.parser.ManualEntry.date(date).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            require(direction == "IN" || direction == "OUT")
        } catch (e: IllegalArgumentException) { notice = e.message ?: "Check the transaction details."; return }
        val category = tag.trim().take(40).ifBlank { "Uncategorized" }.let { raw -> TagDefaults.standard.firstOrNull { it.equals(raw, true) } ?: raw }
        saving = true
        viewModelScope.launch {
            try {
                val db = ExpenseDatabase.get(getApplication())
                db.withTransaction {
                    dao.addTag(com.example.expensetracker.data.TagEntity(category))
                    val transaction = TransactionEntity(amountMinor = minor, direction = direction,
                        merchant = merchant.trim().take(100).ifBlank { "Manual payment" }, accountSuffix = null, reference = null,
                        messageHash = "manual:" + java.util.UUID.randomUUID().toString(), originalMessage = "Added manually",
                        recordedAt = timestamp, tag = category)
                    dao.insert(transaction)
                    if (category != "Uncategorized") {
                        com.example.expensetracker.data.MerchantRules.remember(dao, transaction, transaction.merchant!!, category, direction)
                    }
                }
                notice = "Manual transaction added. View it on Home for the selected month."
                onSaved()
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { notice = "Could not save. Please try again."
            } finally { saving = false }
        }
    }
    fun setExcluded(id: Long, excluded: Boolean) {
        viewModelScope.launch {
            val current = dao.snapshot().firstOrNull { it.id == id } ?: return@launch
            val prefs = getApplication<Application>().getSharedPreferences("transaction_treatment", android.content.Context.MODE_PRIVATE)
            if (excluded) {
                if (current.treatment != "EXCLUDED") prefs.edit().putString("beforeExclude:$id", current.treatment).commit()
                dao.setTreatment(id, "EXCLUDED")
            } else {
                val previous = prefs.getString("beforeExclude:$id", "NORMAL") ?: "NORMAL"
                dao.setTreatment(id, if(previous == "REFUND") "REFUND" else "NORMAL")
            }
        }
    }
    fun treatment(id: Long, value: String) { viewModelScope.launch { dao.setTreatment(id, value) } }
    fun dismiss(key: String) { viewModelScope.launch { dao.resolve(key) } }
    fun approve(item: com.example.expensetracker.data.SmsReview, amount: String, direction: String, treatment: String) {
        val minor = try { java.math.BigDecimal(amount).movePointRight(2).longValueExact().also { require(it > 0) } }
            catch (_: Exception) { notice = "Enter a positive INR amount with at most two decimals."; return }
        viewModelScope.launch {
            val parsed = (SmsParser.parse(item.body) as? ParseResult.Success)?.transaction
            val duplicate = dao.snapshot().any { existing ->
                parsed != null && existing.reference != null && existing.reference == parsed.reference &&
                    existing.accountSuffix == parsed.accountSuffix && existing.amountMinor == minor && existing.direction == direction
            }
            if (duplicate) { notice = "Matching reference already saved. Dismiss this alert if it is a duplicate."; return@launch }
            dao.insert(TransactionEntity(amountMinor = minor, direction = direction, merchant = parsed?.merchant,
                accountSuffix = parsed?.accountSuffix, reference = parsed?.reference,
                messageHash = item.key, originalMessage = item.body,
                recordedAt = item.receivedAt, treatment = treatment))
            dao.resolve(item.key)
        }
    }
    fun resetPreview() { result = null; notice = null }
    fun parse(message: String) { result = SmsParser.parse(message); notice = null }
    fun save(message: String) {
        // Parse again so the saved amount always corresponds to the current input.
        val parsed = (SmsParser.parse(message) as? ParseResult.Success)?.transaction ?: return
        if (saving) return
        saving = true
        viewModelScope.launch {
            try {
                val id = dao.insert(TransactionEntity(
                    amountMinor = parsed.amountMinor, direction = parsed.direction.name,
                    merchant = parsed.merchant, accountSuffix = parsed.accountSuffix,
                    reference = parsed.reference, messageHash = parsed.messageHash,
                    originalMessage = message.trim(), tag = TagDefaults.suggest(message),
                ))
                notice = if (id == -1L) "Already saved. Your totals have not changed." else "Transaction saved on this device."
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { notice = "Could not save. Please try again."
            } finally { saving = false }
        }
    }
    fun delete(transaction: TransactionEntity) {
        viewModelScope.launch {
            try { dao.delete(transaction); notice = "Transaction deleted."
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) { notice = "Could not delete. Please try again." }
        }
    }
}
