package com.example.expensetracker.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.expensetracker.email.GmailViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable fun GmailControls(model: GmailViewModel = viewModel()) {
    var consent by rememberSaveable { mutableStateOf(false) }
    var setup by rememberSaveable { mutableStateOf(false) }
    var date by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if(result.resultCode == android.app.Activity.RESULT_OK) model.result(result.data) else model.canceled()
    }
    val resolution = model.resolution
    LaunchedEffect(resolution) {
        resolution?.let {
            model.consumedResolution()
            try { launcher.launch(IntentSenderRequest.Builder(it.intentSender).build()) } catch(_: Exception) { model.canceled() }
        }
    }
    LedgerPanel(Modifier.fillMaxWidth().testTag("gmailControls")) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Gmail", style = MaterialTheme.typography.titleMedium)
                    Text(if(model.mailbox.isBlank()) "SBI Card purchase alerts" else model.mailbox,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { setup = true }, modifier = Modifier.testTag("gmailSetup")) { Text("Setup") }
                if(model.mailbox.isNotBlank()) TextButton(enabled = !model.busy, onClick = model::disconnect) { Text("Disconnect") }
            }
            OutlinedButton(onClick = { date = true }, enabled = !model.busy, shape = MaterialTheme.shapes.small,
                modifier = Modifier.fillMaxWidth().testTag("gmailStartDate")) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Start date")
                    Text(LocalDate.parse(model.startDate).format(DateTimeFormatter.ofPattern("d MMM yyyy")) + " ▾")
                }
            }
            Button(enabled = !model.busy, onClick = {
                if(model.mailbox.isBlank()) consent = true else model.authorize(import = true)
            }, modifier = Modifier.fillMaxWidth().testTag("gmailImport")) {
                Text(if(model.busy) "Please wait…" else if(model.mailbox.isBlank()) "Connect Gmail" else "Import emails")
            }
            if(model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if(model.status.isNotBlank()) Text(model.status, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("gmailStatus"))
        }
    }
    if(date) PeriodPickerDialog(LocalDate.parse(model.startDate),Period.Day,onDismiss = { date = false }, latestDate = LocalDate.now(),onSelected = {
        model.date(it); date = false
    })
    if(consent) AlertDialog(onDismissRequest = { consent = false }, title = { Text("Connect Gmail?") },
        text = { Text("Google grants read access to your mailbox. This app queries SBI Card purchase alerts only, and stores imported transactions on this device. It does not send, modify, or delete emails.") },
        confirmButton = { TextButton(onClick = { consent = false; model.authorize(import = false) }, modifier = Modifier.testTag("gmailAuthorize")) { Text("Continue") } },
        dismissButton = { TextButton(onClick = { consent = false }) { Text("Cancel") } })
    if(setup) GmailSetupDialog { setup = false }
}

@Composable private fun GmailSetupDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val fingerprint = remember {
        val certificates = if(android.os.Build.VERSION.SDK_INT >= 28) {
            context.packageManager.getPackageInfo(context.packageName,android.content.pm.PackageManager.GET_SIGNING_CERTIFICATES).signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName,android.content.pm.PackageManager.GET_SIGNATURES).signatures
        }
        certificates?.firstOrNull()?.let { cert ->
            java.security.MessageDigest.getInstance("SHA-1").digest(cert.toByteArray()).joinToString(":") { "%02X".format(it) }
        }.orEmpty()
    }
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Gmail setup") },
        text = { SelectionContainer { Text("In Google Cloud, enable Gmail API, configure the OAuth consent screen with your Google account as a test user, and create an Android OAuth client.\n\nPackage: ${context.packageName}\nSHA-1: $fingerprint\n\nRequest scope: gmail.readonly\n\nMailbox access requires your approval in Google's connection screen.", style = MaterialTheme.typography.bodySmall) } },
        confirmButton = { TextButton(onClick = { uri.openUri("https://console.cloud.google.com/apis/library/gmail.googleapis.com") }) { Text("Open Google Cloud") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } })
}
