package com.example.expensetracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun CategorySearch(selected: String, history: List<String>, onSelected: (String) -> Unit) {
 val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
 var search by remember { mutableStateOf("") }
 var expanded by remember { mutableStateOf(false) }
 val query = search.trim()
 val categories = (listOf("Food", "Entertainment", "Bills", "Investment", "CC") + history)
  .filter { it.isNotBlank() }.distinctBy { it.lowercase(java.util.Locale.ROOT) }
 val matches = categories.filter { it.contains(query, ignoreCase = true) }
 ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = {
  if (!expanded) search = ""
  expanded = !expanded
 }, modifier = Modifier.fillMaxWidth()) {
  OutlinedTextField(
   value = if(expanded) search else selected,
   onValueChange = { search = it.take(40); expanded = true },
   label = { Text("Category") },
   placeholder = { Text("Search or add a category") },
   singleLine = true,
   trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
   modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable).testTag("categorySearch")
  )
  ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }, modifier = Modifier.heightIn(max = 280.dp)) {
   matches.forEach { name ->
    DropdownMenuItem(text = { Text(if(name.equals(selected, true)) "✓ $name" else name) },
     onClick = { onSelected(name); expanded = false; search = ""; focusManager.clearFocus() })
   }
   if(query.isNotEmpty() && categories.none { it.equals(query, ignoreCase = true) }) {
    DropdownMenuItem(text = { Text("Add: $query") },
     onClick = { onSelected(query); expanded = false; search = ""; focusManager.clearFocus() }, modifier = Modifier.testTag("addSearchedCategory"))
   }
  }
 }
}
