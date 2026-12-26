package com.example.expensetracker.ui

import android.app.DatePickerDialog
import java.time.LocalDate
import java.time.ZoneId
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.testTag
import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
        status = if(enabled) "Live transactions import automatically." else "SMS access denied. Pasted messages still work."
    }
    var importDate by rememberSaveable { mutableStateOf(prefs.getString("importStartDate", null) ?: LocalDate.now().minusDays(30).toString()) }
    val work by WorkManager.getInstance(context).getWorkInfosForUniqueWorkFlow("sms-import").collectAsState(initial = emptyList())
    val importing = work.any { !it.state.isFinished }
    Card { Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Connect your SMS", style = MaterialTheme.typography.titleLarge)
        Text("Recognized transactions are added automatically. Messages that cannot be parsed are excluded from totals. OTPs are ignored.")
        Text("Storage is app-private; database encryption is not enabled yet. Use the emulator for testing.", style = MaterialTheme.typography.bodySmall)
        TextButton(onClick = {
            if(enabled) { enabled = false; prefs.edit().putBoolean("enabled", false).apply(); status = "Live capture stopped." }
            else consent = true
        }) { Text(if(enabled) "Stop live SMS capture" else "Enable SMS access") }
        TextButton(enabled = !importing, modifier = Modifier.testTag("importStartDate"), onClick = {
            val selected = LocalDate.parse(importDate)
            DatePickerDialog(context, { _, year, month, day ->
                importDate = LocalDate.of(year, month + 1, day).toString()
                prefs.edit().putString("importStartDate", importDate).apply()
            }, selected.year, selected.monthValue - 1, selected.dayOfMonth).apply {
                datePicker.maxDate = System.currentTimeMillis()
            }.show()
        }) { Text("From: $importDate · Change") }
        Text("Imports from this date through today.", style = MaterialTheme.typography.bodySmall)
        TextButton(enabled = !importing, onClick = {
            if(SmsIngestion.permission(context, Manifest.permission.READ_SMS)) {
                WorkManager.getInstance(context).enqueueUniqueWork("sms-import", ExistingWorkPolicy.KEEP, OneTimeWorkRequestBuilder<ImportSmsWorker>().setInputData(workDataOf(ImportSmsWorker.START_DATE to LocalDate.parse(importDate).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())).build())
                status = "Import queued. Existing transactions will not be duplicated."
            } else consent = true
        }) { Text("↓ Import messages") }
        val state = work.firstOrNull()?.state
        Text(when(state) { WorkInfo.State.RUNNING -> "Importing…"; WorkInfo.State.SUCCEEDED -> "Import complete. " + prefs.getString("summary", "Transactions are on Home."); WorkInfo.State.FAILED -> "Import failed. Check SMS permission and retry."; else -> status })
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
