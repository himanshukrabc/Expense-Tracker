package com.example.expensetracker.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.expensetracker.ai.LocalModelViewModel

@Composable
fun LocalModelCard(model: LocalModelViewModel = viewModel()) {
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let(model::importModel)
    }
    LedgerPanel(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Analyze SMS locally", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !model.busy,
                    modifier = Modifier.testTag("importLocalModel")) {
                    Text(if (model.modelReady) "Change model" else "Choose model")
                }
            }
            Text("Offline preview · Nothing saved", style = MaterialTheme.typography.bodySmall)
            CompactTextField(value = model.sms, onValueChange = model::editSms,
                label = "Paste an SMS", singleLine = false, minLines = 2, maxLines = 4, enabled = !model.busy,
                modifier = Modifier.fillMaxWidth().testTag("localModelSms"))
            Button(onClick = model::analyze, enabled = model.modelReady && model.sms.isNotBlank() && !model.busy,
                modifier = Modifier.fillMaxWidth().testTag("analyzeLocalSms")) {
                Text(if (model.busy) "Please wait…" else "Analyze")
            }
            if (model.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (model.status.isNotBlank()) Text(model.status, style = MaterialTheme.typography.bodySmall)
            model.output?.let { output ->
                HorizontalDivider()
                Text("Model suggestion · Check against the SMS", style = MaterialTheme.typography.labelMedium)
                SelectionContainer { Text(output, modifier = Modifier.testTag("localModelOutput")) }
            }
        }
    }
}
