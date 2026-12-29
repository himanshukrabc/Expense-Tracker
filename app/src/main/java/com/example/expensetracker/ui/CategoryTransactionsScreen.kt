package com.example.expensetracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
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
    LazyColumn(Modifier.fillMaxSize().testTag("categoryDrilldown"), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("categoryBack")
                    .semantics { contentDescription = "Back to Analytics" }) {
                    val color = MaterialTheme.colorScheme.onSurface
                    Canvas(Modifier.size(32.dp)) {
                        val width = size.minDimension * 0.085f
                        val chevron = Path().apply {
                            moveTo(size.width * 0.58f, size.height * 0.30f)
                            lineTo(size.width * 0.39f, size.height * 0.50f)
                            lineTo(size.width * 0.58f, size.height * 0.70f)
                        }
                        drawPath(chevron, color, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
                Column(Modifier.weight(1f)) {
                    Text(category, style = MaterialTheme.typography.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text("${start.format(format)} – ${end.minusDays(1).format(format)}", modifier = Modifier.testTag("categoryPeriod"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item {
            val amount = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).format(categoryTotal(rows, flow))
            LedgerPanel(Modifier.fillMaxWidth()) {
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Total  $amount", modifier = Modifier.testTag("categoryTotal"), style = MaterialTheme.typography.headlineSmall)
                    Text("${rows.size} transactions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        item { Text("Transactions", style = MaterialTheme.typography.titleLarge) }
        if(rows.isEmpty()) item { Text("No transactions in this category for this period.") }
        items(rows, key = { it.id }) { t ->
            TransactionCard(t, onEdit = { onEdit(t) }, onApprove = { onApprove(t) }, onExclude = { onExclude(t, it) })
        }
    }
}
