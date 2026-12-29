package com.example.expensetracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.Instant
import java.time.LocalDate
import java.time.Month
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun PeriodNavigation(date: LocalDate, period: Period, onSelected: (LocalDate) -> Unit) {
    var showPicker by rememberSaveable(period) { mutableStateOf(false) }
    val start = periodStart(date, period)
    val label = periodLabel(date, period)
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { onSelected(when(period) {
            Period.Day -> start.minusDays(1)
            Period.Week -> start.minusWeeks(1)
            Period.Month -> start.minusMonths(1)
            Period.Year -> start.minusYears(1)
        }) }, modifier = Modifier.testTag("periodPrevious").semantics { contentDescription = "Previous ${period.name.lowercase()}" }) {
            LedgerIcon("Back", color = MaterialTheme.colorScheme.primary)
        }
        TextButton(onClick = { showPicker = true }, contentPadding = PaddingValues(horizontal = 4.dp),
            modifier = Modifier.weight(1f).testTag("periodPicker").semantics { contentDescription = "Choose ${period.name.lowercase()}: $label" }) {
            Text(label, textAlign = TextAlign.Center, maxLines = 2,
                style = if(period == Period.Week) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(4.dp)); LedgerIcon("Down", modifier = Modifier.size(16.dp))
        }
        IconButton(onClick = { onSelected(periodEnd(start, period)) },
            modifier = Modifier.testTag("periodNext").semantics { contentDescription = "Next ${period.name.lowercase()}" }) {
            LedgerIcon("Next", color = MaterialTheme.colorScheme.primary)
        }
    }
    if(showPicker) PeriodPickerDialog(date, period, onDismiss = { showPicker = false }, onSelected = {
        onSelected(it)
        showPicker = false
    })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PeriodPickerDialog(date: LocalDate, period: Period, onDismiss: () -> Unit, onSelected: (LocalDate) -> Unit) {
    if(period == Period.Day) {
        val state = rememberDatePickerState(initialSelectedDateMillis = date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), yearRange = 1..9999)
        DatePickerDialog(onDismissRequest = onDismiss, modifier = Modifier.testTag("dayPickerDialog"),
            confirmButton = { TextButton(enabled = state.selectedDateMillis != null, onClick = {
                state.selectedDateMillis?.let { onSelected(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()) }
            }) { Text("Choose") } },
            dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }) {
            DatePicker(state, title = { Text("Choose date", Modifier.padding(start = 24.dp, top = 16.dp)) })
        }
        return
    }

    var pickedYear by rememberSaveable { mutableIntStateOf(date.year) }
    var pickedMonth by rememberSaveable { mutableIntStateOf(date.monthValue) }
    var pickedWeek by rememberSaveable { mutableStateOf(periodStart(date, Period.Week).toString()) }
    var weekMonth by rememberSaveable { mutableStateOf(YearMonth.from(date).toString()) }
    var choosingMonthYear by rememberSaveable { mutableStateOf(false) }
    var yearPage by rememberSaveable { mutableIntStateOf((date.year / 12 * 12).coerceIn(1, 9988)) }
    val yearMode = period == Period.Year || choosingMonthYear
    val dismiss = { if(choosingMonthYear) choosingMonthYear = false else onDismiss() }
    AlertDialog(onDismissRequest = dismiss, modifier = Modifier.testTag("${period.name.lowercase()}PickerDialog"),
        title = { Text(if(yearMode) "Choose year" else if(period == Period.Month) "Choose month" else "Choose week") },
        text = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if(yearMode) {
                    YearChoices(yearPage, pickedYear, onPage = { yearPage = it }, onSelected = {
                        pickedYear = it
                        if(choosingMonthYear) choosingMonthYear = false
                    })
                } else if(period == Period.Month) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(enabled = pickedYear > 1, onClick = { pickedYear-- }, modifier = Modifier.semantics { contentDescription = "Previous year" }) { Text("‹") }
                        TextButton(onClick = {
                            yearPage = (pickedYear / 12 * 12).coerceIn(1, 9988)
                            choosingMonthYear = true
                        }, modifier = Modifier.weight(1f).testTag("monthPickerYear")) { Text(pickedYear.toString()) }
                        IconButton(enabled = pickedYear < 9999, onClick = { pickedYear++ }, modifier = Modifier.semantics { contentDescription = "Next year" }) { Text("›") }
                    }
                    for(row in 0..3) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for(column in 1..3) {
                            val month = row * 3 + column
                            FilterChip(selected = pickedMonth == month, onClick = { pickedMonth = month },
                                label = { Text(Month.of(month).getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                                modifier = Modifier.weight(1f).testTag("pick-month-$month"))
                        }
                    }
                } else {
                    val month = YearMonth.parse(weekMonth)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { weekMonth = month.minusMonths(1).toString() }, modifier = Modifier.semantics { contentDescription = "Previous month" }) { Text("‹") }
                        Text(month.format(DateTimeFormatter.ofPattern("MMM yyyy")), Modifier.weight(1f), textAlign = TextAlign.Center)
                        IconButton(onClick = { weekMonth = month.plusMonths(1).toString() }, modifier = Modifier.semantics { contentDescription = "Next month" }) { Text("›") }
                    }
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 320.dp)) {
                        items(weeksInMonth(month)) { week ->
                            val selected = week.toString() == pickedWeek
                            Row(Modifier.fillMaxWidth().testTag("pick-week-$week")
                                .selectable(selected = selected, role = Role.RadioButton, onClick = { pickedWeek = week.toString() })
                                .padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = selected, onClick = null)
                                Text(periodLabel(week, Period.Week), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if(!choosingMonthYear) TextButton(onClick = { onSelected(when(period) {
                Period.Month -> LocalDate.of(pickedYear, pickedMonth, 1)
                Period.Year -> LocalDate.of(pickedYear, 1, 1)
                Period.Week -> LocalDate.parse(pickedWeek)
                Period.Day -> date
            }) }) { Text("Choose") }
        },
        dismissButton = { TextButton(onClick = dismiss) { Text(if(choosingMonthYear) "Back" else "Cancel") } })
}

@Composable
private fun YearChoices(page: Int, selected: Int, onPage: (Int) -> Unit, onSelected: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(enabled = page > 1, onClick = { onPage((page - 12).coerceAtLeast(1)) }, modifier = Modifier.testTag("pickerYearPrevious").semantics { contentDescription = "Previous years" }) { Text("‹") }
        Text("$page - ${page + 11}", Modifier.weight(1f), textAlign = TextAlign.Center)
        IconButton(enabled = page < 9988, onClick = { onPage((page + 12).coerceAtMost(9988)) }, modifier = Modifier.testTag("pickerYearNext").semantics { contentDescription = "Next years" }) { Text("›") }
    }
    for(row in 0..3) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for(column in 0..2) {
            val year = page + row * 3 + column
            FilterChip(selected = selected == year, onClick = { onSelected(year) }, label = { Text(year.toString()) },
                modifier = Modifier.weight(1f).testTag("pick-year-$year"))
        }
    }
}
