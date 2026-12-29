package com.example.expensetracker.ui

import android.app.DatePickerDialog
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.testTag
import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.work.*
import com.example.expensetracker.sms.*
import com.example.expensetracker.data.SmsReview
import com.example.expensetracker.parser.*
import java.math.BigDecimal

@Composable fun SmsControls() {
    val context = LocalContext.current
    val prefs = context.getSharedPreferences("sms", Context.MODE_PRIVATE)
    var enabled by remember { mutableStateOf(SmsIngestion.enabled(context)) }
    var consent by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        enabled = grants[Manifest.permission.RECEIVE_SMS] == true
        prefs.edit().putBoolean("enabled", enabled).apply()
        status = if(enabled) "Live SMS enabled." else "SMS access denied."
    }
    var importDate by rememberSaveable { mutableStateOf(prefs.getString("importStartDate", null) ?: LocalDate.now().minusDays(30).toString()) }
    val work by WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow("sms-import").collectAsState(initial = emptyList())
    val importing = work.any { !it.state.isFinished }
    Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Live SMS", style = MaterialTheme.typography.titleMedium)
            Switch(checked = enabled, onCheckedChange = { checked ->
                if (!checked) { enabled = false; prefs.edit().putBoolean("enabled", false).apply(); status = "Live SMS off." }
                else consent = true
            })
        }
        HorizontalDivider()
        OutlinedButton(enabled = !importing, modifier = Modifier.fillMaxWidth().testTag("importStartDate"), shape = MaterialTheme.shapes.small, onClick = {
            val selected = LocalDate.parse(importDate)
            DatePickerDialog(context, { _, year, month, day ->
                importDate = LocalDate.of(year, month + 1, day).toString()
                prefs.edit().putString("importStartDate", importDate).apply()
            }, selected.year, selected.monthValue - 1, selected.dayOfMonth).apply {
                datePicker.maxDate = System.currentTimeMillis()
            }.show()
        }) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Start date")
                Text(LocalDate.parse(importDate).format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault())) + "  ▾")
            }
        }
        Button(modifier = Modifier.fillMaxWidth(), enabled = !importing, onClick = {
            if(SmsIngestion.permission(context, Manifest.permission.READ_SMS)) {
                WorkManager.getInstance(context).enqueueUniqueWork("sms-import", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<ImportSmsWorker>().setInputData(workDataOf(ImportSmsWorker.START_DATE to LocalDate.parse(importDate).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())).build())
                status = "Import queued…"
            } else consent = true
        }) { Text(if (importing) "Importing…" else "↓ Import messages") }
        val state = work.firstOrNull()?.state
        val feedback = when(state) {
            WorkInfo.State.RUNNING, WorkInfo.State.ENQUEUED -> ""
            WorkInfo.State.SUCCEEDED -> prefs.getString("summary", "Import complete.").orEmpty()
            WorkInfo.State.FAILED -> "Import failed. Check SMS access and retry."
            else -> status
        }
        if (feedback.isNotBlank()) Text(feedback, style = MaterialTheme.typography.bodySmall)

    } }
    if(consent) AlertDialog(onDismissRequest = { consent = false }, title = { Text("Allow SMS access?") },
        text = { Text("The app will read historical SMS when you import and collect new financial SMS while live capture is enabled. Recognized transactions are added automatically. You can stop capture here or revoke access in Android settings.") },
        confirmButton = { TextButton(onClick = { consent = false; launcher.launch(arrayOf(Manifest.permission.READ_SMS, Manifest.permission.RECEIVE_SMS)) }) { Text("Continue") } },
        dismissButton = { TextButton(onClick = { consent = false }) { Text("Cancel") } })
}

@Composable fun ReviewCard(item: SmsReview, model: TrackerViewModel) {
    val parsed = remember(item.key) { (SmsParser.parse(item.body) as? ParseResult.Success)?.transaction }
    var amount by remember(item.key) { mutableStateOf(parsed?.let { BigDecimal.valueOf(it.amountMinor, 2).toPlainString() } ?: "") }
    var direction by remember(item.key) { mutableStateOf(parsed?.direction?.name ?: "OUT") }
    var treatment by remember(item.key) { mutableStateOf("NORMAL") }
    Card { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(item.sender.ifBlank { "Unknown sender" }, style = MaterialTheme.typography.titleMedium)
        Text(item.body, style = MaterialTheme.typography.bodySmall)
        Text(item.reason)
        OutlinedTextField(amount, { amount = it }, label = { Text("Confirmed INR amount") })
        Row {
            TextButton(onClick = { direction = "OUT" }) { Text(if(direction == "OUT") "✓ Money out" else "Money out") }
            TextButton(onClick = { direction = "IN" }) { Text(if(direction == "IN") "✓ Money in" else "Money in") }
        }
        Row {
            TextButton(onClick = { treatment = "NORMAL" }) { Text(if(treatment == "NORMAL") "✓ Count" else "Count") }
            TextButton(onClick = { treatment = "EXCLUDED" }) { Text(if(treatment == "EXCLUDED") "✓ Transfer" else "Transfer") }
            if(direction == "IN") TextButton(onClick = { treatment = "REFUND" }) { Text(if(treatment == "REFUND") "✓ Refund" else "Refund") }
        }
        Text("Only confirm completed payments. Dismiss pending/failed alerts and duplicate messages. Transfers and card repayments can be excluded.", style = MaterialTheme.typography.bodySmall)
        Row {
            Button(onClick = { model.approve(item, amount, direction, if(direction == "OUT" && treatment == "REFUND") "NORMAL" else treatment) }) { Text("Confirm") }
            TextButton(onClick = { model.dismiss(item.key) }) { Text("Dismiss") }
        }
    } }
}
