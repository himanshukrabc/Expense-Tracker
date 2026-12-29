package com.example.expensetracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun PeriodNavigation(date: LocalDate, period: Period, onSelected: (LocalDate, Period) -> Unit) {
    var showPicker by rememberSaveable(period) { mutableStateOf(false) }
    val start = periodStart(date, period)
    val label = periodLabel(date, period)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onSelected(when(period) {
            Period.Day -> start.minusDays(1)
            Period.Week -> start.minusWeeks(1)
            Period.Month -> start.minusMonths(1)
            Period.Year -> start.minusYears(1)
        }, period) }, modifier = Modifier.testTag("periodPrevious").semantics { contentDescription = "Previous ${period.name.lowercase()}" }) {
            LedgerIcon("Back", color = MaterialTheme.colorScheme.primary)
        }
        TextButton(onClick = { showPicker = true }, contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier.weight(1f).testTag("periodPicker").semantics { contentDescription = "Choose ${period.name.lowercase()}: $label" }) {
            Text(label, textAlign = TextAlign.Center, maxLines = 2,
                style = if(period == Period.Week) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(4.dp)); LedgerIcon("Down", modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = { onSelected(periodEnd(start, period), period) },
            modifier = Modifier.testTag("periodNext").semantics { contentDescription = "Next ${period.name.lowercase()}" }) {
            LedgerIcon("Next", color = MaterialTheme.colorScheme.primary)
        }
    }
    if(showPicker) UnifiedPeriodSheet(date, period, onDismiss = { showPicker = false }, onApply = { selected, selectedPeriod ->
        showPicker = false
        onSelected(selected, selectedPeriod)
    })
}

/** Single-period date entry uses the same sheet without the reporting-mode tabs. */
@Composable
fun PeriodPickerDialog(date: LocalDate, period: Period, onDismiss: () -> Unit, latestDate: LocalDate? = null,
    onSelected: (LocalDate) -> Unit) {
    UnifiedPeriodSheet(date, period, onDismiss, onApply = { selected, _ -> onSelected(selected) },
        allowPeriodChange = false, latestDate = latestDate)
}
