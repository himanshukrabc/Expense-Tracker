package com.example.expensetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.TransactionEntity
import com.example.expensetracker.parser.Direction
import com.example.expensetracker.parser.ParseResult
import java.math.BigDecimal
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Currency
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF182C3A)
private val Teal = Color(0xFF087E72)
private val Coral = Color(0xFFB44A35)
private val Paper = Color(0xFFF4F6F4)

object SampleMessages {
    const val DEBIT = "Your A/c XX1234 is debited by INR 500.00 at Fresh Mart on 13-Dec-2026. Ref 987654321. Available balance INR 12000.00."
    const val CREDIT = "INR 25000.00 credited to A/c XX1234 from Acme Payroll on 13-Dec-2026. Ref 123456789. Avl bal INR 37000.00."
    const val OTP = "Your OTP is 123456 for a purchase of INR 500.00. Do not share it with anyone."
}

fun money(amountMinor: Long): String = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).apply {
    currency = Currency.getInstance("INR")
}.format(BigDecimal.valueOf(amountMinor, 2))

@Composable
fun TrackerScreen(model: TrackerViewModel) {
    val review by model.review.collectAsStateWithLifecycle()
    val transactions by model.transactions.collectAsStateWithLifecycle()
    var message by rememberSaveable { mutableStateOf("") }
    var expandedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    // BigDecimal prevents overflow when summing many individually valid amounts.
    val incoming = transactions.filter { it.direction == Direction.IN.name && it.treatment == "NORMAL" }.fold(BigDecimal.ZERO) { sum, t -> sum + BigDecimal.valueOf(t.amountMinor, 2) }
    val outgoing = transactions.filter { it.direction == Direction.OUT.name && it.treatment == "NORMAL" }.fold(BigDecimal.ZERO) { sum, t -> sum + BigDecimal.valueOf(t.amountMinor, 2) }
    val refunds = transactions.filter { it.treatment == "REFUND" }.fold(BigDecimal.ZERO) { sum, t -> sum + BigDecimal.valueOf(t.amountMinor, 2) }
    val currencyFormat = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).apply { currency = Currency.getInstance("INR") }
    MaterialTheme(colorScheme = lightColorScheme(primary = Teal, background = Paper, surface = Color.White, onSurface = Ink, onBackground = Ink)) {
        Scaffold(containerColor = Paper) { insets ->
            LazyColumn(
                modifier = Modifier.padding(insets).imePadding().testTag("tracker"),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("YOUR MONEY, AT A GLANCE", style = MaterialTheme.typography.labelSmall, color = Teal, fontWeight = FontWeight.Bold)
                        Text("Expense Tracker", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                        Text("Test a message. Build your transaction history.", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SummaryCard("Money in", currencyFormat.format(incoming), Teal, Modifier.weight(1f).testTag("moneyIn"))
                        SummaryCard("Money out", currencyFormat.format(outgoing - refunds), Coral, Modifier.weight(1f).testTag("moneyOut"))
                    }
                    Text("All saved transactions · INR", modifier = Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelSmall)
                }
                item { SmsControls() }
                model.notice?.let { text -> item { Text(text) } }
                item { Text("SMS review · ${review.size} waiting", style = MaterialTheme.typography.titleLarge) }
                items(review, key = { "review-${it.key}" }) { ReviewCard(it, model) }
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(20.dp)) {
                        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Try a banking SMS", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                            Text("Paste one message, then check the result before saving.", style = MaterialTheme.typography.bodyMedium)
                            OutlinedTextField(
                                value = message,
                                onValueChange = { message = it; model.resetPreview() },
                                label = { Text("Sample message") },
                                placeholder = { Text("Your A/c XX1234 is debited by INR 500.00…") },
                                minLines = 4, maxLines = 7,
                                modifier = Modifier.fillMaxWidth().testTag("messageInput"),
                                shape = RoundedCornerShape(12.dp),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                listOf("Debit" to SampleMessages.DEBIT, "Credit" to SampleMessages.CREDIT, "OTP" to SampleMessages.OTP).forEach { (label, sample) ->
                                    TextButton(onClick = { message = sample; model.resetPreview() }) { Text(label) }
                                }
                            }
                            Button(onClick = { model.parse(message) }, enabled = message.isNotBlank() && !model.saving,
                                modifier = Modifier.fillMaxWidth().testTag("parseButton"), shape = RoundedCornerShape(12.dp)) {
                                Text("Parse message", modifier = Modifier.padding(5.dp))
                            }
                            when (val result = model.result) {
                                is ParseResult.Success -> {
                                    HorizontalDivider()
                                    val t = result.transaction
                                    Text("Ready to save", color = Teal, fontWeight = FontWeight.Bold)
                                    Text("${if (t.direction == Direction.IN) "Money in" else "Money out"} · ${money(t.amountMinor)}",
                                        style = MaterialTheme.typography.titleLarge, modifier = Modifier.testTag("parseResult"))
                                    t.merchant?.let { Text("Merchant / sender: $it") }
                                    t.accountSuffix?.let { Text("Account ending $it") }
                                    t.reference?.let { Text("Reference: $it") }
                                    Text("Check the amount and direction. Starter templates can miss unfamiliar wording.", style = MaterialTheme.typography.bodySmall)
                                    Button(onClick = { model.save(message) }, enabled = !model.saving,
                                        modifier = Modifier.fillMaxWidth().testTag("saveButton")) { Text(if (model.saving) "Saving…" else "Save transaction") }
                                }
                                is ParseResult.Ignored -> ResultNote("Not a transaction", result.reason)
                                is ParseResult.NeedsReview -> ResultNote("Needs review", result.reason + " Nothing has been saved.")
                                null -> Unit
                            }
                            model.notice?.let { Text(it, color = Teal, modifier = Modifier.testTag("notice")) }
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Transactions", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("${transactions.size} saved", modifier = Modifier.testTag("savedCount"), style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (transactions.isEmpty()) item {
                    Text("Nothing saved yet. Try the Debit sample above to record your first transaction.", modifier = Modifier.padding(vertical = 12.dp))
                }
                items(transactions, key = { it.id }) { transaction ->
                    TransactionCard(transaction, expandedId == transaction.id,
                        onDetails = { expandedId = if (expandedId == transaction.id) null else transaction.id },
                        onDelete = { deleteId = transaction.id },
                        onTreatment = { model.treatment(transaction.id, it) })
                }
                item {
                    Text("SMS alerts enter review before counting. Money out is net of confirmed refunds. Mark both sides of own-account transfers as excluded.",
                        style = MaterialTheme.typography.bodySmall, color = Ink.copy(alpha = 0.7f))
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
        transactions.firstOrNull { it.id == deleteId }?.let { transaction ->
            AlertDialog(onDismissRequest = { deleteId = null }, title = { Text("Delete transaction?") },
                text = { Text("Remove ${money(transaction.amountMinor)} and its pasted message from this device? You can paste it again later.") },
                confirmButton = { TextButton(onClick = { model.delete(transaction); deleteId = null }) { Text("Delete") } },
                dismissButton = { TextButton(onClick = { deleteId = null }) { Text("Cancel") } })
        }
    }
}

@Composable
private fun SummaryCard(label: String, amount: String, accent: Color, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(16.dp), color = accent.copy(alpha = 0.08f)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(label, color = accent, style = MaterialTheme.typography.labelLarge)
            Text(amount, color = Ink, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ResultNote(title: String, reason: String) {
    Column(Modifier.fillMaxWidth().background(Paper, RoundedCornerShape(12.dp)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, fontWeight = FontWeight.Bold)
        Text(reason, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun TransactionCard(t: TransactionEntity, expanded: Boolean, onDetails: () -> Unit, onDelete: () -> Unit, onTreatment: (String) -> Unit) {
    val incoming = t.direction == Direction.IN.name
    Card(colors = CardDefaults.cardColors(containerColor = Color.White), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(Modifier.weight(1f)) {
                    Text(t.merchant ?: if (incoming) "Incoming payment" else "Outgoing payment", fontWeight = FontWeight.SemiBold)
                    Text("Recorded ${SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date(t.recordedAt))}", style = MaterialTheme.typography.labelSmall)
                }
                Text("${if (incoming) "+" else "−"}${money(t.amountMinor)}", color = if (incoming) Teal else Coral, fontWeight = FontWeight.Bold)
            }
            Row {
                TextButton(onClick = onDetails) { Text(if (expanded) "Hide message" else "View message") }
                TextButton(onClick = onDelete) { Text("Delete", color = Coral) }
            }
            Text("Treatment: ${t.treatment.lowercase()}", style = MaterialTheme.typography.bodySmall)
            if (expanded) {
                Row {
                    TextButton(onClick = { onTreatment("NORMAL") }) { Text("Count") }
                    TextButton(onClick = { onTreatment("EXCLUDED") }) { Text("Exclude") }
                    if (incoming) TextButton(onClick = { onTreatment("REFUND") }) { Text("Refund") }
                }
                Text("Exclude own transfers and card repayments. For a full reversal, exclude both original and reversal. Refund reduces spending, not income.", style = MaterialTheme.typography.bodySmall)

                HorizontalDivider()
                t.accountSuffix?.let { Text("Account ending $it", style = MaterialTheme.typography.bodySmall) }
                t.reference?.let { Text("Reference $it", style = MaterialTheme.typography.bodySmall) }
                Text(t.originalMessage, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
