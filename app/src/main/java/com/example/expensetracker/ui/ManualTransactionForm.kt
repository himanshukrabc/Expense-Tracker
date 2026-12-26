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

@Composable fun ManualTransactionForm(model: TrackerViewModel) {
 val context = LocalContext.current
 val custom by model.tags.collectAsStateWithLifecycle()
 var amount by rememberSaveable { mutableStateOf("") }
 var merchant by rememberSaveable { mutableStateOf("") }
 var direction by rememberSaveable { mutableStateOf("OUT") }
 var date by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
 var tag by rememberSaveable { mutableStateOf("Uncategorized") }
 var expanded by remember { mutableStateOf(false) }
 val categories = (TagDefaults.standard + custom.map { it.name }).distinct()
 Card(Modifier.fillMaxWidth()) {
  Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
   Text("Add transaction manually", style = MaterialTheme.typography.titleLarge)
   Text("Record cash payments or transactions missing from your messages.")
   OutlinedTextField(amount, { amount = it }, label = { Text("Amount (INR)") }, singleLine = true,
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), modifier = Modifier.fillMaxWidth().testTag("manualAmount"))
   Row { TextButton(onClick = { direction = "OUT" }) { Text(if(direction == "OUT") "✓ Money out" else "Money out") }
    TextButton(onClick = { direction = "IN" }) { Text(if(direction == "IN") "✓ Money in" else "Money in") } }
   OutlinedTextField(merchant, { merchant = it.take(100) }, label = { Text("Merchant or description") }, singleLine = true,
    modifier = Modifier.fillMaxWidth().testTag("manualMerchant"))
   TextButton(onClick = {
    val selected = LocalDate.parse(date)
    DatePickerDialog(context, { _, year, month, day -> date = LocalDate.of(year, month+1, day).toString() }, selected.year, selected.monthValue-1, selected.dayOfMonth).show()
   }) { Text("Date: $date · Change") }
   Box {
    TextButton(onClick = { expanded = true }) { Text("Choose a category ▾") }
    DropdownMenu(expanded, onDismissRequest = { expanded = false }) { categories.forEach { category ->
     DropdownMenuItem(text = { Text(category) }, onClick = { tag = category; expanded = false })
    } }
   }
   OutlinedTextField(tag, { tag = it.take(40) }, label = { Text("Category (or create your own)") }, singleLine = true,
    modifier = Modifier.fillMaxWidth().testTag("manualCategory"))
   Button(onClick = { model.saveManual(amount, direction, merchant, date, tag) { amount = ""; merchant = "" } },
    enabled = amount.isNotBlank() && !model.saving, modifier = Modifier.fillMaxWidth().testTag("manualSave")) {
    Text(if(model.saving) "Saving…" else "Add transaction")
   }
   model.notice?.let { Text(it, modifier = Modifier.testTag("manualNotice")) }
  }
 }
}
