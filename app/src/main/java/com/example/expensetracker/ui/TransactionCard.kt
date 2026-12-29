package com.example.expensetracker.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.expensetracker.data.TransactionEntity

@Composable
fun TransactionCard(t: TransactionEntity, onEdit: () -> Unit, onApprove: () -> Unit, onExclude: (Boolean) -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onEdit)) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t.merchant ?: "Payment", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if(!t.reviewed) Badge(Modifier.testTag("new-${t.id}"), containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer) { Text("New") }
                Text("${if(t.direction == "IN") "+" else "−"}${money(t.amountMinor)}", style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${transactionDate(t)} - ${t.tag}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if(!t.reviewed) TextButton(onClick = onApprove, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp).testTag("approve-${t.id}")) { Text("Approve", style = MaterialTheme.typography.labelMedium) }
                val included = t.treatment != "EXCLUDED"
                TextButton(onClick = { onExclude(included) }, contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                    modifier = Modifier.height(24.dp).testTag("inclusion-${t.id}")
                        .semantics { stateDescription = if(included) "Included in totals" else "Excluded from totals" }) {
                    Text(if(included) "Included" else "Excluded", style = MaterialTheme.typography.labelMedium,
                        color = if(included) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
