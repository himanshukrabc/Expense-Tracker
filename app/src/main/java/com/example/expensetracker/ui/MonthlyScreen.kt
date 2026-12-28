package com.example.expensetracker.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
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
 MaterialTheme(colorScheme = lightColorScheme(primary = Color(0xFF087E72), background = Color(0xFFF4F6F4))) {
  Scaffold(bottomBar = {
   NavigationBar { listOf("Home" to "⌂", "Analytics" to "▥", "Import" to "↓").forEach { (name, icon) ->
    NavigationBarItem(selected = tab == name, onClick = { tab = name }, icon = { Text(icon, style = MaterialTheme.typography.headlineSmall) }, label = { Text(name) })
   } }
  }) { insets -> Box(Modifier.padding(insets)) {
   if(tab == "Import") ImportScreen(model) else LedgerScreen(model, tab == "Analytics")
  } }
 }
}

@Composable private fun LedgerScreen(model: TrackerViewModel, analytics: Boolean) {
 val all by model.transactions.collectAsStateWithLifecycle()
 val custom by model.tags.collectAsStateWithLifecycle()
 val rules by model.rules.collectAsStateWithLifecycle()
 var dateText by rememberSaveable(analytics) { mutableStateOf(LocalDate.now().toString()) }
 var period by rememberSaveable(analytics) { mutableStateOf(Period.Month) }
 var needsCategory by rememberSaveable { mutableStateOf(false) }
 var editId by rememberSaveable { mutableStateOf<Long?>(null) }
 val start = periodStart(LocalDate.parse(dateText), if(analytics) period else Period.Month)
 val end = periodEnd(start, if(analytics) period else Period.Month)
 val rows = all.filter { transactionDate(it) >= start && transactionDate(it) < end }
 val summary = totals(rows)
 val investment = rows.filter { it.direction == "OUT" && it.treatment == "NORMAL" && it.tag == "Investment" }.fold(BigDecimal.ZERO) { sum, t -> sum + BigDecimal.valueOf(t.amountMinor, 2) }
 val tags = all.map { it.tag } + custom.map { it.name }.filter { name -> all.none { it.tag.equals(name, true) } }
 LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
  item {
   Text(if(analytics) "Analytics" else "Home", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
   Text(if(analytics) "Understand where your money goes" else "Your month in money")
  }
  if(analytics) item {
   Row { Period.entries.forEach { value -> TextButton(onClick = { period = value }) { Text(if(period == value) "✓ ${value.name}" else value.name) } } }
  }
  item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
   TextButton(onClick = { dateText = when(if(analytics) period else Period.Month) { Period.Day -> start.minusDays(1); Period.Week -> start.minusWeeks(1); Period.Month -> start.minusMonths(1); Period.Year -> start.minusYears(1) }.toString() }) { Text("‹ Previous") }
   Text(start.format(DateTimeFormatter.ofPattern(if(!analytics || period == Period.Month) "MMM yyyy" else if(period == Period.Year) "yyyy" else "dd MMM yyyy")), Modifier.padding(top = 12.dp))
   TextButton(onClick = { dateText = end.toString() }) { Text("Next ›") }
  } }
  item { Card(Modifier.fillMaxWidth()) { Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
   Text("Inflow  ${formatted(summary.income)}")
   Text("Money spent  ${formatted(summary.spending)}", style = MaterialTheme.typography.headlineSmall)
   Text("Investment  ${formatted(investment)}")
   Text("${rows.size} transactions · ${start} to ${end.minusDays(1)}", style = MaterialTheme.typography.bodySmall)
  } } }
  if(analytics) {
   val groups = rows.filter { it.treatment != "EXCLUDED" && (it.direction == "OUT" || it.treatment == "REFUND") }.groupBy { it.tag }.mapValues { totals(it.value).let { total -> total.spending + total.allocations } }.toList().sortedByDescending { it.second }
   if(groups.isNotEmpty()) item { Text("Spending by category", style = MaterialTheme.typography.titleLarge) }
   items(groups) { (tag, value) -> Card(Modifier.fillMaxWidth()) {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
     Text("$tag · ${formatted(value)}")
     val max = groups.maxOfOrNull { it.second.abs() } ?: BigDecimal.ONE
     LinearProgressIndicator(progress = { if(max.signum() == 0) 0f else (value.abs().toDouble() / max.toDouble()).toFloat() }, modifier = Modifier.fillMaxWidth())
    }
   } }
   val incomeGroups = rows.filter { it.direction == "IN" && it.treatment == "NORMAL" && it.tag !in TagDefaults.nonSpending }.groupBy { it.tag }.toList()
   if(incomeGroups.isNotEmpty()) {
    item { Text("Income by category", style = MaterialTheme.typography.titleLarge) }
    items(incomeGroups) { (tag, entries) -> Text("$tag · ${formatted(totals(entries).income)}") }
   }
   if(groups.isNotEmpty()) item { SpendingTrend(spendingSeries(rows, start, period), period) }

  }
  if (!analytics) {
  item { Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
   Text("Transactions", style = MaterialTheme.typography.titleLarge)
   if(rules.isNotEmpty()) TextButton(enabled = !model.saving, onClick = { model.applyRules(YearMonth.from(start)) }, modifier = Modifier.testTag("applyMerchantRules")) { Text("Apply rules") }
  } }
  model.notice?.let { note -> item { Text(note, style = MaterialTheme.typography.bodySmall) } }
  item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
   FilterChip(selected = !needsCategory, onClick = { needsCategory = false }, label = { Text("All") })
   FilterChip(selected = needsCategory, onClick = { needsCategory = true }, label = { Text("Needs category · ${rows.count { it.tag == "Uncategorized" }}") }, modifier = Modifier.testTag("needsCategory"))
  } }
  val visible = if(needsCategory) rows.filter { it.tag == "Uncategorized" } else rows
  if(visible.isEmpty()) item { Text(if(needsCategory) "All transactions categorized this month." else "No transactions here yet. Use Import to add your messages.") }
  items(visible, key = { it.id }) { t -> Card(Modifier.fillMaxWidth().clickable { editId = t.id }) {
   Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
     Text(t.merchant ?: "Payment", modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
     Text("${if(t.direction == "IN") "+" else "−"}${money(t.amountMinor)}")
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
     Text("${transactionDate(t)} - ${t.tag}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
     Box(Modifier.size(width = 48.dp, height = 24.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
      Switch(checked = t.treatment == "EXCLUDED", onCheckedChange = { model.setExcluded(t.id, it) },
       modifier = Modifier.requiredSize(48.dp).scale(0.65f).testTag("exclude-${t.id}").semantics { contentDescription = "Exclude transaction from totals" })
     }
    }
   }
  } }
  }
  if(!analytics) item { Text("Imported entries use SMS receipt time; manual entries use your selected date. Excluded transfers do not affect totals.", style = MaterialTheme.typography.bodySmall) }
 }
 all.firstOrNull { it.id == editId }?.let { t ->
  var editedName by remember(t.id) { mutableStateOf(t.merchant ?: "Payment") }
  var editedDirection by remember(t.id) { mutableStateOf(t.direction) }
  var chosen by remember(t.id) { mutableStateOf(t.tag) }
  val ruleKey = remember(t.id) { com.example.expensetracker.data.MerchantRules.sourceKey(t) }
  val existingRule = rules.firstOrNull { it.sourceKey == ruleKey && it.direction == t.direction }
  var rememberRule by remember(t.id, existingRule) { mutableStateOf(existingRule != null) }
  AlertDialog(onDismissRequest = { editId = null }, title = { Text("Transaction details") },
   text = { LazyColumn(modifier = Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    item { OutlinedTextField(editedName, { editedName = it.take(100) }, label = { Text("Transaction name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("transactionName")) }
    item { Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
     FilterChip(selected = editedDirection == "OUT", onClick = { editedDirection = "OUT" }, label = { Text("Money out") }, modifier = Modifier.testTag("editMoneyOut"))
     FilterChip(selected = editedDirection == "IN", onClick = { editedDirection = "IN" }, label = { Text("Money in") }, modifier = Modifier.testTag("editMoneyIn"))
    } }
    item { CategorySearch(chosen, tags, all.map { it.tag }) { chosen = it } }
    if(chosen in TagDefaults.nonSpending) item { Text("Not included in Money spent", style = MaterialTheme.typography.bodySmall) }
    if(ruleKey != null) item {
     Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
      Checkbox(checked = rememberRule, enabled = chosen != "Uncategorized", onCheckedChange = { rememberRule = it }, modifier = Modifier.testTag("rememberMerchantRule"))
      Text("Remember name and category", style = MaterialTheme.typography.bodySmall)
     }
    }
    val suggestion = TagDefaults.suggest("${t.merchant.orEmpty()} ${t.originalMessage}")
    if(chosen == "Uncategorized" && suggestion != "Uncategorized") item {
     SuggestionChip(onClick = { chosen = suggestion }, label = { Text("Use $suggestion") }, modifier = Modifier.testTag("categorySuggestion"))
    }
    item { HorizontalDivider(); Text(if(t.originalMessage == "Added manually") "Entry source" else "Original SMS", style = MaterialTheme.typography.titleSmall); Text(t.originalMessage, style = MaterialTheme.typography.bodySmall) }
   } },
   confirmButton = { TextButton(enabled = editedName.isNotBlank() && chosen.isNotBlank(), onClick = { model.updateDetails(t.id, editedName, chosen, editedDirection, rememberRule) { editId = null } }) { Text("Save changes") } },
   dismissButton = { TextButton(onClick = { editId = null }) { Text("Cancel") } })
 }
}
