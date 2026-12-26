package com.example.expensetracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@Composable fun CategorySearch(selected: String, history: List<String>, onSelected: (String) -> Unit) {
 var search by rememberSaveable { mutableStateOf("") }
 val query = search.trim()
 val categories = (listOf("Food", "Entertainment", "Bills", "Investment") + history).filter { it.isNotBlank() }.distinctBy { it.lowercase(java.util.Locale.ROOT) }
 val matches = categories.filter { it.contains(query, ignoreCase = true) }
 Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
  Text("Category", style = MaterialTheme.typography.titleMedium)
  OutlinedTextField(search, { search = it.take(40) }, label = { Text("Search categories") },
   placeholder = { Text("Search or add a category") }, supportingText = { Text("Selected: $selected") },
   singleLine = true, modifier = Modifier.fillMaxWidth().testTag("categorySearch"))
  matches.take(6).forEach { name -> TextButton(onClick = { onSelected(name); search = "" }, modifier = Modifier.fillMaxWidth()) {
   Text(if(name.equals(selected, true)) "✓ $name" else name)
  } }
  if(query.isNotEmpty() && categories.none { it.equals(query, ignoreCase = true) }) {
   TextButton(onClick = { onSelected(query); search = "" }, modifier = Modifier.testTag("addSearchedCategory")) { Text("Add: $query") }
  }
 }
}
