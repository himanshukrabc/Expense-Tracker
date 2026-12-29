package com.example.expensetracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.expensetracker.data.TransactionEntity
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.text.NumberFormat
import java.util.Locale

@Composable
fun CategoryTransactionsScreen(category: String, flow: CategoryFlow, start: LocalDate, end: LocalDate,
    rows: List<TransactionEntity>, onBack: () -> Unit, onEdit: (TransactionEntity) -> Unit,
    onApprove: (TransactionEntity) -> Unit, onExclude: (TransactionEntity, Boolean) -> Unit) {
    val format = DateTimeFormatter.ofPattern("dd MMM yyyy")
    LazyColumn(Modifier.fillMaxSize().testTag("categoryDrilldown"), contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item { TextButton(onClick = onBack, modifier = Modifier.testTag("categoryBack")) { Text("‹ Analytics") } }
        item {
            Text(category, style = MaterialTheme.typography.headlineLarge)
            Text("${start.format(format)} – ${end.minusDays(1).format(format)}", modifier = Modifier.testTag("categoryPeriod"), style = MaterialTheme.typography.bodySmall)
            val amount = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).format(categoryTotal(rows, flow))
            Text("${if(flow == CategoryFlow.Income) "Inflow" else "Category total"} · $amount", modifier = Modifier.testTag("categoryTotal"), style = MaterialTheme.typography.titleLarge)
            Text("${rows.size} transactions", style = MaterialTheme.typography.bodySmall)
        }
        if(rows.isEmpty()) item { Text("No transactions in this category for this period.") }
        items(rows, key = { it.id }) { t ->
            TransactionCard(t, onEdit = { onEdit(t) }, onApprove = { onApprove(t) }, onExclude = { onExclude(t, it) })
        }
    }
}
