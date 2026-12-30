package com.example.expensetracker.ui

import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.expensetracker.data.TransactionEntity
import java.time.*
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.math.BigDecimal

object TagDefaults {
 val nonSpending = setOf("Savings", "Investment", "CC")
 val standard = listOf("Uncategorized", "Food", "Entertainment", "Commute", "Shopping", "Bills", "Health", "Savings", "Investment", "CC", "Salary")
 fun suggest(body: String): String = when {
  Regex("salary|payroll", RegexOption.IGNORE_CASE).containsMatchIn(body) -> "Salary"
  Regex("netflix|spotify|cinema", RegexOption.IGNORE_CASE).containsMatchIn(body) -> "Entertainment"
  Regex("swiggy|zomato|restaurant|fresh mart|coffee", RegexOption.IGNORE_CASE).containsMatchIn(body) -> "Food"
  Regex("uber|ola cab|metro", RegexOption.IGNORE_CASE).containsMatchIn(body) -> "Commute"
  else -> "Uncategorized"
 }
}
enum class Period { Day, Week, Month, Year }
fun transactionDate(t: TransactionEntity, zone: ZoneId = ZoneId.systemDefault()): LocalDate = Instant.ofEpochMilli(t.recordedAt).atZone(zone).toLocalDate()
fun periodStart(date: LocalDate, period: Period): LocalDate = when(period) {
 Period.Day -> date
 Period.Week -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
 Period.Month -> date.withDayOfMonth(1)
 Period.Year -> date.withDayOfYear(1)
}
fun periodEnd(start: LocalDate, period: Period): LocalDate = when(period) {
 Period.Day -> start.plusDays(1); Period.Week -> start.plusWeeks(1); Period.Month -> start.plusMonths(1); Period.Year -> start.plusYears(1)
}
data class Totals(val income: BigDecimal, val spending: BigDecimal, val allocations: BigDecimal)
fun totals(rows: List<TransactionEntity>): Totals {
 var income = BigDecimal.ZERO; var spending = BigDecimal.ZERO; var allocation = BigDecimal.ZERO
 rows.forEach {
  val amount = BigDecimal.valueOf(it.amountMinor, 2)
  when {
   it.treatment == "EXCLUDED" -> Unit
   it.tag in TagDefaults.nonSpending && it.treatment == "REFUND" -> allocation -= amount
   it.treatment == "REFUND" -> spending -= amount
   it.direction == "OUT" && it.tag in TagDefaults.nonSpending -> allocation += amount
   it.direction == "IN" -> income += amount
   else -> spending += amount
  }
 }
 return Totals(income, spending, allocation)
}
private fun formatted(value: BigDecimal): String = java.text.NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("en-IN")).format(value)

@Composable fun TrackerScreen(model: TrackerViewModel) {
 var tab by rememberSaveable { mutableStateOf("Home") }
 var adding by rememberSaveable { mutableStateOf(false) }
 val tabState = rememberSaveableStateHolder()
 TrackerTheme {
  Scaffold(containerColor = MaterialTheme.colorScheme.background, bottomBar = {
   Column {
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    NavigationBar(containerColor = MaterialTheme.colorScheme.background, tonalElevation = 0.dp) {
     listOf("Home", "Analytics", "Import").forEach { name ->
      NavigationBarItem(modifier = Modifier.testTag("nav-$name"), selected = tab == name, onClick = { tab = name },
       icon = { LedgerIcon(name) }, label = { Text(name) },
       colors = NavigationBarItemDefaults.colors(indicatorColor = MaterialTheme.colorScheme.primaryContainer,
        selectedIconColor = MaterialTheme.colorScheme.primary, selectedTextColor = MaterialTheme.colorScheme.primary))
     }
    }
   }
  }) { insets -> Box(Modifier.padding(insets)) {
   tabState.SaveableStateProvider(tab) {
    if(tab == "Import") ImportScreen(onAdd = { adding = true }) else LedgerScreen(model, tab == "Analytics", onAdd = { adding = true })
   }
  } }
  if(adding) ManualTransactionSheet(model, onDismiss = { adding = false })
 }
}

@Composable private fun LedgerScreen(model: TrackerViewModel, analytics: Boolean, onAdd: () -> Unit) {
 val all by model.transactions.collectAsStateWithLifecycle()
 val custom by model.tags.collectAsStateWithLifecycle()
 var dateText by rememberSaveable(analytics) { mutableStateOf(LocalDate.now().toString()) }
 var period by rememberSaveable(analytics) { mutableStateOf(Period.Month) }
 var needsReview by rememberSaveable { mutableStateOf(false) }
 var editId by rememberSaveable { mutableStateOf<Long?>(null) }
 val start = periodStart(LocalDate.parse(dateText), period)
 val end = periodEnd(start, period)
 var selectedCategory by rememberSaveable(analytics, start.toString(), period.name) { mutableStateOf<String?>(null) }
 var selectedIncome by rememberSaveable(analytics, start.toString(), period.name) { mutableStateOf(false) }
 val overviewState = rememberLazyListState()
 val rows = all.filter { transactionDate(it) >= start && transactionDate(it) < end }
 val summary = totals(rows)
 val investment = rows.filter { it.direction == "OUT" && it.treatment == "NORMAL" && it.tag == "Investment" }.fold(BigDecimal.ZERO) { sum, t -> sum + BigDecimal.valueOf(t.amountMinor, 2) }
 val tags = all.map { it.tag } + custom.map { it.name }.filter { name -> all.none { it.tag.equals(name, true) } }
 if(analytics && selectedCategory != null) {
  BackHandler { selectedCategory = null }
  val category = selectedCategory!!
  val flow = if(selectedIncome) CategoryFlow.Income else CategoryFlow.Spending
  CategoryTransactionsScreen(category, flow, start, end, categoryTransactions(all, category, flow, start, end),
   onBack = { selectedCategory = null }, onEdit = { editId = it.id },
   onApprove = { model.approveTransaction(it.id) }, onExclude = { t, excluded -> model.setExcluded(t.id, excluded) })
 } else {
 LazyColumn(state = overviewState, contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
  item {
   Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
    Text(if(analytics) "Analytics" else "Your money", Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
    AppearanceButton()
   }
   PeriodTabs(period) { period = it }
   PeriodNavigation(LocalDate.parse(dateText), period) { selected, selectedPeriod ->
    dateText = selected.toString(); period = selectedPeriod
   }
  }
  item { LedgerPanel(Modifier.fillMaxWidth()) {
   Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text("Money spent", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(formatted(summary.spending), style = MaterialTheme.typography.headlineLarge)
    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
     Column(Modifier.weight(1f)) {
      Text("Inflow", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(formatted(summary.income), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
     }
     Column(Modifier.weight(1f)) {
      Text("Investment", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(formatted(investment), style = MaterialTheme.typography.titleMedium)
     }
    }
    Text("${rows.size} transactions", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
   }
  } }
  if(analytics) {
   val groups = rows.filter { it.treatment != "EXCLUDED" && (it.direction == "OUT" || it.treatment == "REFUND") }.groupBy { it.tag }.mapValues { totals(it.value).let { total -> total.spending + total.allocations } }.toList().sortedByDescending { it.second }
   if(groups.isNotEmpty()) item { Text("Spending by category", style = MaterialTheme.typography.titleLarge) }
   items(groups) { (tag, value) ->
    CategorySummaryCard(tag, formatted(value),
     progress = if(tag in TagDefaults.nonSpending) null else if(summary.spending.signum() > 0) (value.toDouble() / summary.spending.toDouble()).toFloat().coerceIn(0f, 1f) else 0f,
     outsideSpending = tag in TagDefaults.nonSpending, modifier = Modifier.testTag("spending-category-$tag"),
     onClick = { selectedIncome = false; selectedCategory = tag })
   }
   val incomeGroups = rows.filter { it.direction == "IN" && it.treatment == "NORMAL" && it.tag !in TagDefaults.nonSpending }.groupBy { it.tag }.toList()
   if(incomeGroups.isNotEmpty()) {
    item { Text("Income by category", style = MaterialTheme.typography.titleLarge) }
    items(incomeGroups) { (tag, entries) ->
     CategorySummaryCard(tag, formatted(totals(entries).income), modifier = Modifier.testTag("income-category-$tag"),
      onClick = { selectedIncome = true; selectedCategory = tag })
    }
   }
   if(groups.isNotEmpty()) item { SpendingTrend(spendingSeries(rows, start, period), period) }

  }
  if (!analytics) {
  item { Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
   Text("Transactions", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
   OutlinedButton(onClick = onAdd, shape = MaterialTheme.shapes.small, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp), modifier = Modifier.testTag("homeAddTransaction")) { LedgerIcon("Add", modifier = Modifier.size(18.dp)); Spacer(Modifier.width(4.dp)); Text("Add") }
  } }
  model.notice?.let { note -> item { Text(note, style = MaterialTheme.typography.bodySmall) } }
  item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
   FilterChip(selected = !needsReview, onClick = { needsReview = false }, label = { Text("All") }, modifier = Modifier.testTag("allTransactions"))
   FilterChip(selected = needsReview, onClick = { needsReview = true }, label = { Text("Needs review · ${rows.count { !it.reviewed }}") }, modifier = Modifier.testTag("needsReview"))
  } }
  val visible = if(needsReview) rows.filter { !it.reviewed } else rows
  if(visible.isEmpty()) item { Text(if(needsReview) "All transactions reviewed for this period." else "No transactions here yet. Use Import to add your messages.") }
  items(visible, key = { it.id }) { t ->
   TransactionCard(t, onEdit = { editId = t.id }, onApprove = { model.approveTransaction(t.id) }, onExclude = { model.setExcluded(t.id, it) })
  }
  }

 }
 }
 all.firstOrNull { it.id == editId }?.let { t ->
  var editedName by remember(t.id) { mutableStateOf(t.merchant ?: "Payment") }
  var editedDirection by remember(t.id) { mutableStateOf(t.direction) }
  var chosen by remember(t.id) { mutableStateOf(t.tag) }
  AlertDialog(onDismissRequest = { editId = null }, title = { Text("Transaction details") },
   text = { LazyColumn(modifier = Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    item { OutlinedTextField(editedName, { editedName = it.take(100) }, label = { Text("Transaction name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("transactionName")) }
    item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
     FilterChip(selected = editedDirection == "OUT", onClick = { editedDirection = "OUT" }, label = { Text("Money out") }, modifier = Modifier.testTag("editMoneyOut"))
     FilterChip(selected = editedDirection == "IN", onClick = { editedDirection = "IN" }, label = { Text("Money in") }, modifier = Modifier.testTag("editMoneyIn"))
    } }
    item { CategorySearch(chosen, tags, all.map { it.tag }) { chosen = it } }
    if(chosen in TagDefaults.nonSpending) item { Text("Not included in Money spent", style = MaterialTheme.typography.bodySmall) }
    val suggestion = TagDefaults.suggest("${t.merchant.orEmpty()} ${t.originalMessage}")
    if(chosen == "Uncategorized" && suggestion != "Uncategorized") item {
     SuggestionChip(onClick = { chosen = suggestion }, label = { Text("Use $suggestion") }, modifier = Modifier.testTag("categorySuggestion"))
    }
    t.importNote?.let { note -> item { Text(note, style = MaterialTheme.typography.bodySmall) } }
    item { HorizontalDivider(); Text(if(t.originalMessage == "Added manually") "Entry source" else if(t.source == "EMAIL") "Original email" else "Original SMS", style = MaterialTheme.typography.titleSmall); Text(t.originalMessage, style = MaterialTheme.typography.bodySmall) }
   } },
   confirmButton = { TextButton(enabled = editedName.isNotBlank() && chosen.isNotBlank(), onClick = { model.updateDetails(t.id, editedName, chosen, editedDirection) { editId = null } }) { Text("Save changes") } },
   dismissButton = { TextButton(onClick = { editId = null }) { Text("Cancel") } })
 }
}
