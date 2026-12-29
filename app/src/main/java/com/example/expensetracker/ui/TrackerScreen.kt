package com.example.expensetracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale

fun money(amountMinor: Long): String = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).apply {
    currency = Currency.getInstance("INR")
}.format(BigDecimal.valueOf(amountMinor, 2))

@Composable
fun ImportScreen(model: TrackerViewModel) {

  LazyColumn(contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
   item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text("Import", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
    AppearanceButton()
   } }
   item { SmsControls() }
   item { ManualTransactionForm(model) }
   item { LocalModelCard() }
  }
}
