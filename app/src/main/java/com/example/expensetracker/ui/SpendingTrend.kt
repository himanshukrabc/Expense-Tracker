package com.example.expensetracker.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.expensetracker.data.TransactionEntity
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Includes empty calendar buckets so gaps do not imply adjacent days. */
fun spendingSeries(rows: List<TransactionEntity>, start: LocalDate, period: Period): List<Pair<LocalDate, BigDecimal>> {
 val end = periodEnd(start, period)
 val eligible = rows.filter { transactionDate(it) >= start && transactionDate(it) < end }
 val grouped = eligible.groupBy { if(period == Period.Year) transactionDate(it).withDayOfMonth(1) else transactionDate(it) }
 val dates = generateSequence(start) { if(period == Period.Year) it.plusMonths(1) else it.plusDays(1) }.takeWhile { it < end }
 return dates.map { it to totals(grouped[it].orEmpty()).spending }.toList()
}

@Composable fun SpendingTrend(points: List<Pair<LocalDate, BigDecimal>>, period: Period) {
 if(points.isEmpty()) return
 var selected by remember(points) { mutableStateOf<Int?>(null) }
 val dateFormat = DateTimeFormatter.ofPattern(if(period == Period.Year) "MMM" else "d MMM")
 fun currency(value: BigDecimal) = java.text.NumberFormat.getCurrencyInstance(java.util.Locale.forLanguageTag("en-IN")).format(value)
 val chosen = selected?.let { points[it] }
 val label = chosen?.let { "${it.first.format(dateFormat)} · ${currency(it.second)}" } ?: "Net spending · ${currency(points.fold(BigDecimal.ZERO) { sum, point -> sum + point.second })}"
 val accent = MaterialTheme.colorScheme.primary
 LedgerPanel(Modifier.fillMaxWidth()) {
  Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
   Text("Spending trend", style = MaterialTheme.typography.titleMedium)
   Text(label, style = MaterialTheme.typography.bodyMedium)
   Canvas(Modifier.fillMaxWidth().height(100.dp).semantics {
    contentDescription = "Spending trend. " + points.filter { it.second.signum() != 0 }.joinToString { "${it.first.format(dateFormat)}: ${currency(it.second)}" }
   }.pointerInput(points) {
    detectTapGestures { position ->
     val index = ((position.x / size.width) * points.size).toInt().coerceIn(0, points.lastIndex)
     selected = if(selected == index) null else index
    }
   }) {
    val values = points.map { it.second.toDouble() }
    val high = maxOf(0.0, values.maxOrNull() ?: 0.0)
    val low = minOf(0.0, values.minOrNull() ?: 0.0)
    val span = (high - low).takeIf { it > 0 } ?: 1.0
    val top = 6.dp.toPx(); val height = size.height - 2 * top
    fun y(value: Double) = (top + height - ((value-low) / span * height)).toFloat()
    val zero = y(0.0)
    drawLine(Color.Gray.copy(alpha = 0.3f), Offset(0f, zero), Offset(size.width, zero), 1.dp.toPx())
    val step = size.width / points.size
    val width = minOf(22.dp.toPx(), step * 0.65f)
    values.forEachIndexed { index, value ->
     val valueY = y(value)
     if(value != 0.0) drawRoundRect(
      color = if(selected == null || selected == index) accent else accent.copy(alpha = 0.35f),
      topLeft = Offset(step * (index + 0.5f) - width/2, minOf(zero, valueY)),
      size = Size(width, kotlin.math.abs(zero-valueY).coerceAtLeast(2.dp.toPx())),
      cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx(), 3.dp.toPx())
     )
    }
   }
   Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    Text(points.first().first.format(dateFormat), style = MaterialTheme.typography.labelSmall)
    if(points.size > 1) Text(points.last().first.format(dateFormat), style = MaterialTheme.typography.labelSmall)
   }
  }
 }
}
