package com.example.expensetracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import androidx.compose.ui.Alignment

@Composable fun ManualTransactionForm(model: TrackerViewModel) {
 var showDate by rememberSaveable { mutableStateOf(false) }
 val custom by model.tags.collectAsStateWithLifecycle()
 val transactions by model.transactions.collectAsStateWithLifecycle()
 var amount by rememberSaveable { mutableStateOf("") }
 var merchant by rememberSaveable { mutableStateOf("") }
 var direction by rememberSaveable { mutableStateOf("OUT") }
 var date by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
 var tag by rememberSaveable { mutableStateOf("Uncategorized") }
 val categories = transactions.map { it.tag } + custom.map { it.name }.filter { name -> transactions.none { it.tag.equals(name, true) } }
 LedgerPanel(Modifier.fillMaxWidth()) {
  Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
   Text("Add transaction", style = MaterialTheme.typography.titleMedium)
   CategorySearch(tag, categories, transactions.map { it.tag }, compact = true) { tag = it }
   CompactTextField(amount, { amount = it }, label = "Amount (INR)", singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().testTag("manualAmount"))
   Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    FilterChip(selected = direction == "OUT", onClick = { direction = "OUT" }, label = { Text("Money out") })
    FilterChip(selected = direction == "IN", onClick = { direction = "IN" }, label = { Text("Money in") })
   }
   CompactTextField(merchant, { merchant = it.take(100) }, label = "Merchant or description", singleLine = true,
    modifier = Modifier.fillMaxWidth().testTag("manualMerchant"))
   OutlinedButton(onClick = { showDate = true }, shape = MaterialTheme.shapes.small,
    modifier = Modifier.fillMaxWidth().testTag("manualDate")) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
     Text("Date"); Text(LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM yyyy")) + " ▾")
    }
   }
   Button(onClick = { model.saveManual(amount, direction, merchant, date, tag) { amount = ""; merchant = "" } },
    enabled = amount.isNotBlank() && !model.saving, modifier = Modifier.fillMaxWidth().testTag("manualSave")) {
    Text(if(model.saving) "Saving…" else "Add transaction")
   }
   model.notice?.let { Text(it, modifier = Modifier.testTag("manualNotice")) }
  }
 }
 if(showDate) PeriodPickerDialog(LocalDate.parse(date), Period.Day, onDismiss = { showDate = false }, onSelected = {
  date = it.toString(); showDate = false
 })
}
