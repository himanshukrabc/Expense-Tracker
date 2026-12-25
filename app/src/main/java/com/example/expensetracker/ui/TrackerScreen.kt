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
fun ImportScreen(model: TrackerViewModel) {
 val review by model.review.collectAsStateWithLifecycle()
 var message by rememberSaveable { mutableStateOf("") }
 MaterialTheme {
  LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
   item { Text("Import", style = MaterialTheme.typography.headlineLarge); Text("Bring your banking messages into your tracker") }
   item { SmsControls() }
   model.notice?.let { note -> item { Text(note) } }
   item { Text("Couldn’t import · ${review.size}", style = MaterialTheme.typography.titleLarge) }
   items(review, key = { it.key }) { ReviewCard(it, model) }
   item { Text("Test a message", style = MaterialTheme.typography.titleLarge) }
   item { OutlinedTextField(message, { message = it; model.resetPreview() }, label = { Text("Sample message") }, minLines = 3, modifier = Modifier.fillMaxWidth().testTag("messageInput")) }
   item { Row { listOf("Debit" to SampleMessages.DEBIT, "Credit" to SampleMessages.CREDIT, "OTP" to SampleMessages.OTP).forEach { (name, text) -> TextButton(onClick = { message = text; model.resetPreview() }) { Text(name) } } } }
   item { Button(onClick = { model.parse(message) }, enabled = message.isNotBlank(), modifier = Modifier.testTag("parseButton")) { Text("Parse message") } }
   item { when(val result = model.result) {
    is ParseResult.Success -> Column {
     Text("${result.transaction.direction} · ${money(result.transaction.amountMinor)}", modifier = Modifier.testTag("parseResult"))
     Button(onClick = { model.save(message) }, enabled = !model.saving, modifier = Modifier.testTag("saveButton")) { Text("Save transaction") }
    }
    is ParseResult.NeedsReview -> Text(result.reason)
    is ParseResult.Ignored -> Text(result.reason)
    null -> Unit
   } }
  }
 }
}
