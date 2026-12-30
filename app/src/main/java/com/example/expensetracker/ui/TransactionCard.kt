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
    LedgerPanel(Modifier.fillMaxWidth().clickable(onClick = onEdit)) {
        Row(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant) {
                Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) {
                    Text((t.merchant ?: "Payment").trim().take(1).uppercase(), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                }
            }
            Column(Modifier.weight(1f)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(t.merchant ?: "Payment", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp), fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if(!t.reviewed) Badge(Modifier.testTag("new-${t.id}"), containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer) { Text("New") }
                Text("${if(t.direction == "IN") "+" else "−"}${money(t.amountMinor)}", style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 20.sp), color = if(t.direction == "IN" && t.treatment != "EXCLUDED") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
            }
            if(t.importNote != null && t.treatment == "EXCLUDED") Text(t.importNote, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${transactionDate(t)} - ${t.tag}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
}
