package com.example.expensetracker.ui

import android.app.DatePickerDialog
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
 val context = LocalContext.current
 val custom by model.tags.collectAsStateWithLifecycle()
 val transactions by model.transactions.collectAsStateWithLifecycle()
 var amount by rememberSaveable { mutableStateOf("") }
 var merchant by rememberSaveable { mutableStateOf("") }
 var direction by rememberSaveable { mutableStateOf("OUT") }
 var date by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
 var tag by rememberSaveable { mutableStateOf("Uncategorized") }
 val categories = transactions.map { it.tag } + custom.map { it.name }.filter { name -> transactions.none { it.tag.equals(name, true) } }
 Card(Modifier.fillMaxWidth()) {
  Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
   Text("Add transaction", style = MaterialTheme.typography.titleMedium)
   CategorySearch(tag, categories, transactions.map { it.tag }) { tag = it }
   OutlinedTextField(amount, { amount = it }, label = { Text("Amount (INR)") }, singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().testTag("manualAmount"))
   Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
    Row {
     TextButton(onClick = { direction = "OUT" }) { Text(if(direction == "OUT") "✓ Money out" else "Money out") }
     TextButton(onClick = { direction = "IN" }) { Text(if(direction == "IN") "✓ Money in" else "Money in") }
    }
    TextButton(onClick = {
     val selected = LocalDate.parse(date)
     DatePickerDialog(context, { _, year, month, day -> date = LocalDate.of(year, month+1, day).toString() }, selected.year, selected.monthValue-1, selected.dayOfMonth).show()
    }, modifier = Modifier.testTag("manualDate")) { Text(LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM yyyy")) + " ▾", maxLines = 1) }
   }
   OutlinedTextField(merchant, { merchant = it.take(100) }, label = { Text("Merchant or description") }, singleLine = true,
    modifier = Modifier.fillMaxWidth().testTag("manualMerchant"))
   Button(onClick = { model.saveManual(amount, direction, merchant, date, tag) { amount = ""; merchant = "" } },
    enabled = amount.isNotBlank() && !model.saving, modifier = Modifier.fillMaxWidth().testTag("manualSave")) {
    Text(if(model.saving) "Saving…" else "Add transaction")
   }
   model.notice?.let { Text(it, modifier = Modifier.testTag("manualNotice")) }
  }
 }
}
