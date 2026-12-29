package com.example.expensetracker.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable fun ManualEntryAction(onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = Modifier.fillMaxWidth().testTag("manualEntry"),
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.primaryContainer) {
                Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                    LedgerIcon("Add", color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
            }
            Column(Modifier.weight(1f)) {
                Text("Add transaction", style = MaterialTheme.typography.titleMedium)
                Text("Cash or a missing payment", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            LedgerIcon("Next", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun ManualTransactionSheet(model: TrackerViewModel, onDismiss: () -> Unit) {
    var showDate by rememberSaveable { mutableStateOf(false) }
    val custom by model.tags.collectAsStateWithLifecycle()
    val transactions by model.transactions.collectAsStateWithLifecycle()
    var amount by rememberSaveable { mutableStateOf("") }
    var merchant by rememberSaveable { mutableStateOf("") }
    var direction by rememberSaveable { mutableStateOf("OUT") }
    var date by rememberSaveable { mutableStateOf(LocalDate.now().toString()) }
    var tag by rememberSaveable { mutableStateOf("Uncategorized") }
    var attempted by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val categories = transactions.map { it.tag } + custom.map { it.name }.filter { name -> transactions.none { it.tag.equals(name, true) } }
    val height = minOf(620, (LocalConfiguration.current.screenHeightDp * .85f).toInt()).dp
    ModalBottomSheet(onDismissRequest = { if(!model.saving) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface, modifier = Modifier.testTag("manualTransactionSheet")) {
        Column(Modifier.fillMaxWidth().height(height).imePadding().padding(horizontal = 16.dp).padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Add transaction", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(enabled = !model.saving, onClick = onDismiss, modifier = Modifier.testTag("manualClose")) { Text("Cancel") }
            }
            LazyColumn(Modifier.weight(1f).fillMaxWidth().testTag("manualFields"), verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 8.dp)) {
                item {
                    Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = MaterialTheme.shapes.medium) {
                        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Amount", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("₹", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                BasicTextField(amount, onValueChange = { amount = it.take(30); attempted = false }, singleLine = true,
                                    textStyle = MaterialTheme.typography.headlineLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
                                    keyboardActions = KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }),
                                    modifier = Modifier.weight(1f).testTag("manualAmount").semantics { contentDescription = "Amount in rupees" },
                                    decorationBox = { field -> Box {
                                        if(amount.isEmpty()) Text("0.00", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        field()
                                    } })
                            }
                        }
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("OUT" to "Money out", "IN" to "Money in").forEach { (value,label) ->
                            val active = direction == value
                            TextButton(onClick = { direction = value }, shape = MaterialTheme.shapes.small,
                                colors = ButtonDefaults.textButtonColors(
                                    containerColor = if(active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if(active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant),
                                modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("manualDirection-$value")
                                    .semantics { this.selected = active }) { Text(label) }
                        }
                    }
                }
                item {
                    CompactTextField(merchant, { merchant = it.take(100); attempted = false }, label = "Merchant or description", singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("manualMerchant"))
                }
                item { CategorySearch(tag, categories, transactions.map { it.tag }, compact = true) { tag = it; attempted = false } }
                item {
                    OutlinedButton(onClick = { focus.clearFocus(); showDate = true }, shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp), modifier = Modifier.fillMaxWidth().testTag("manualDate")) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Date", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(LocalDate.parse(date).format(DateTimeFormatter.ofPattern("d MMM yyyy")))
                                Spacer(Modifier.width(4.dp)); LedgerIcon("Down", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                if(tag in TagDefaults.nonSpending) item {
                    Text("Outside spending total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            if(attempted) model.notice?.let { Text(it, modifier = Modifier.testTag("manualNotice"), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error) }
            Button(onClick = {
                focus.clearFocus(); attempted = true
                model.saveManual(amount, direction, merchant, date, tag, onSaved = onDismiss)
            }, enabled = amount.isNotBlank() && !model.saving,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("manualSave")) {
                Text(if(model.saving) "Saving…" else "Save transaction")
            }
        }
    }
    if(showDate) PeriodPickerDialog(LocalDate.parse(date), Period.Day, onDismiss = { showDate = false }, onSelected = {
        date = it.toString(); showDate = false
    })
}
