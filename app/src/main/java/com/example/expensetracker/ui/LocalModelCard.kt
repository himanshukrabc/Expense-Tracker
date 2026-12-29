package com.example.expensetracker.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Analyze SMS locally", style = MaterialTheme.typography.titleMedium)
            Text("Offline preview · Does not add or edit transactions.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !model.busy,
                modifier = Modifier.fillMaxWidth().testTag("importLocalModel")) {
                Text(if (model.modelReady) "Model ready · Replace" else "Choose .litertlm model")
            }
            OutlinedTextField(value = model.sms, onValueChange = model::editSms,
                label = { Text("Paste an SMS") }, minLines = 2, maxLines = 4, enabled = !model.busy,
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
