package com.example.expensetracker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/** Isolated preview: applying here never changes the ledger's date filter. */
@Composable fun PeriodPickerPreview(initialDate: LocalDate) {
    var date by rememberSaveable { mutableStateOf(initialDate.toString()) }
    var period by rememberSaveable { mutableStateOf(Period.Month) }
    var open by rememberSaveable { mutableStateOf(false) }
    LedgerPanel(Modifier.fillMaxWidth().testTag("pickerPreview")) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Period picker preview", style = MaterialTheme.typography.titleMedium)
                    Text("Try the new picker", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { open = true }, modifier = Modifier.testTag("openPickerPreview")) { Text("Try it") }
            }
            Text("${period.name} · ${periodLabel(LocalDate.parse(date), period)}", modifier = Modifier.testTag("previewSelection"),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
    if(open) UnifiedPeriodSheet(LocalDate.parse(date), period, onDismiss = { open = false }, onApply = { selected, selectedPeriod ->
        date = selected.toString(); period = selectedPeriod; open = false
    })
}

internal fun calendarCells(month: YearMonth): List<LocalDate> {
    val first = periodStart(month.atDay(1), Period.Week)
    return List(42) { first.plusDays(it.toLong()) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun UnifiedPeriodSheet(initialDate: LocalDate, initialPeriod: Period, onDismiss: () -> Unit,
    onApply: (LocalDate, Period) -> Unit) {
    var draftText by rememberSaveable { mutableStateOf(initialDate.toString()) }
    var period by rememberSaveable { mutableStateOf(initialPeriod) }
    var monthText by rememberSaveable { mutableStateOf(YearMonth.from(initialDate).toString()) }
    var choosingYear by rememberSaveable { mutableStateOf(false) }
    var yearPage by rememberSaveable { mutableIntStateOf((initialDate.year / 12 * 12).coerceIn(1, 9988)) }
    val draft = LocalDate.parse(draftText)
    val month = YearMonth.parse(monthText)
    val yearGrid = period == Period.Year || choosingYear
    val config = LocalConfiguration.current
    val height = minOf(500, (config.screenHeightDp * .85f).toInt()).dp
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("unifiedPeriodSheet")) {
        Column(Modifier.fillMaxWidth().height(height).padding(horizontal = 16.dp).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if(choosingYear) "Choose year" else "Choose ${period.name.lowercase()}", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = onDismiss, modifier = Modifier.testTag("closePeriodSheet")) { Text("Close") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Period.entries.forEach { value ->
                    val active = period == value
                    TextButton(onClick = {
                        period = value; choosingYear = false
                        monthText = YearMonth.from(draft).toString()
                        yearPage = (draft.year / 12 * 12).coerceIn(1, 9988)
                    }, shape = MaterialTheme.shapes.small, modifier = Modifier.weight(1f).testTag("previewPeriod-${value.name}")
                        .semantics { selected = active }, colors = ButtonDefaults.textButtonColors(
                            containerColor = if(active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if(active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)) { Text(value.name) }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val canPrevious = if(yearGrid) yearPage > 1 else if(period == Period.Month) month.year > 1 else month > YearMonth.of(1,1)
                val canNext = if(yearGrid) yearPage < 9988 else if(period == Period.Month) month.year < 9999 else month < YearMonth.of(9999,12)
                IconButton(enabled = canPrevious, onClick = {
                    if(yearGrid) yearPage = (yearPage - 12).coerceAtLeast(1)
                    else monthText = (if(period == Period.Month) month.minusYears(1) else month.minusMonths(1)).toString()
                }, modifier = Modifier.testTag("previewPrevious")) { LedgerIcon("Back", "Previous") }
                TextButton(enabled = !yearGrid, onClick = {
                    choosingYear = true; yearPage = (month.year / 12 * 12).coerceIn(1,9988)
                }, modifier = Modifier.weight(1f).testTag("previewYearHeading")) {
                    Text(if(yearGrid) "$yearPage – ${yearPage + 11}" else if(period == Period.Month) month.year.toString()
                        else month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium)
                    if(!yearGrid) { Spacer(Modifier.width(4.dp)); LedgerIcon("Down", modifier = Modifier.size(16.dp)) }
                }
                IconButton(enabled = canNext, onClick = {
                    if(yearGrid) yearPage = (yearPage + 12).coerceAtMost(9988)
                    else monthText = (if(period == Period.Month) month.plusYears(1) else month.plusMonths(1)).toString()
                }, modifier = Modifier.testTag("previewNext")) { LedgerIcon("Next", "Next") }
            }
            // Fixed body allocation in every mode; only this area scrolls for large fonts/small screens.
            Column(Modifier.weight(1f).fillMaxWidth().testTag("previewPickerBody").verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if(yearGrid) {
                    for(row in 0..3) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for(col in 0..2) {
                            val year = yearPage + row*3 + col
                            PickerCell(year.toString(), if(choosingYear) year == month.year else year == draft.year,
                                Modifier.weight(1f).heightIn(min = 56.dp).testTag("previewYear-$year")) {
                                if(choosingYear) { monthText = YearMonth.of(year, month.monthValue).toString(); choosingYear = false }
                                else draftText = LocalDate.of(year,1,1).toString()
                            }
                        }
                    }
                } else if(period == Period.Month) {
                    for(row in 0..3) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for(col in 1..3) {
                            val number = row*3 + col
                            PickerCell(java.time.Month.of(number).getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                                draft.year == month.year && draft.monthValue == number,
                                Modifier.weight(1f).heightIn(min = 56.dp).testTag("previewMonth-$number")) {
                                draftText = LocalDate.of(month.year, number, 1).toString()
                            }
                        }
                    }
                } else {
                    val dates = calendarCells(month)
                    Row(Modifier.fillMaxWidth()) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach {
                            Text(it, Modifier.weight(1f).padding(vertical = 4.dp), textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    for(row in 0..5) {
                        val week = dates[row*7]
                        val weekSelected = period == Period.Week && periodStart(draft, Period.Week) == week
                        val rowModifier = if(period == Period.Week) Modifier.testTag("previewWeek-$week")
                            .semantics(mergeDescendants = true) {
                                contentDescription = periodLabel(week, Period.Week); selected = weekSelected; role = Role.RadioButton
                            }.clickable(enabled = week.year in 1..9999) { draftText = week.toString() } else Modifier
                        Row(rowModifier.fillMaxWidth().background(
                            if(weekSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent, RoundedCornerShape(8.dp))) {
                            for(col in 0..6) {
                                val day = dates[row*7+col]
                                val inBounds = day.year in 1..9999
                                val selected = period == Period.Day && day == draft
                                val modifier = Modifier.weight(1f).heightIn(min = 36.dp)
                                if(period == Period.Day) PickerCell(day.dayOfMonth.toString(), selected,
                                    modifier.testTag("previewDay-$day").semantics { contentDescription = day.format(DateTimeFormatter.ofPattern("d MMMM yyyy")) },
                                    muted = YearMonth.from(day) != month, enabled = inBounds) { draftText = day.toString() }
                                else Box(modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
                                    Text(day.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium,
                                        color = if(weekSelected) MaterialTheme.colorScheme.onPrimaryContainer else if(YearMonth.from(day) == month)
                                            MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onDismiss, modifier = Modifier.testTag("cancelPeriodPreview")) { Text("Cancel") }
                Text(periodLabel(draft, period), Modifier.weight(1f).testTag("previewDraft"), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                Button(enabled = !choosingYear, onClick = { onApply(periodStart(draft,period),period) },
                    modifier = Modifier.testTag("applyPeriodPreview")) { Text("Apply") }
            }
        }
    }
}

@Composable private fun PickerCell(label: String, active: Boolean, modifier: Modifier, muted: Boolean = false,
    enabled: Boolean = true, onClick: () -> Unit) {
    Surface(color = if(active) MaterialTheme.colorScheme.primary else Color.Transparent, shape = MaterialTheme.shapes.small,
        modifier = modifier.semantics { selected = active; role = Role.RadioButton }.clickable(enabled = enabled, onClick = onClick)) {
        Box(Modifier.padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = if(active) FontWeight.SemiBold else FontWeight.Normal,
                color = if(active) MaterialTheme.colorScheme.onPrimary else if(muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
        }
    }
}
