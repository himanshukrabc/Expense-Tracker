package com.example.expensetracker.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable fun CategorySearch(selected: String, history: List<String>, transactionTags: List<String>, compact: Boolean = false, onSelected: (String) -> Unit) {
 val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
 var search by remember { mutableStateOf("") }
 var expanded by remember { mutableStateOf(false) }
 val query = search.trim()
 val categories = (history + selected)
  .filter { it.isNotBlank() }.distinctBy { it.lowercase(java.util.Locale.ROOT) }
 val quick = mostUsedCategories(transactionTags)
 val matches = categories.filter { it.contains(query, ignoreCase = true) }
 Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
 Text(if(selected == "Uncategorized") "Category" else "Category · $selected", style = MaterialTheme.typography.labelMedium)
 CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides if(compact) 36.dp else 48.dp) {
 FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
  quick.forEach { name ->
   FilterChip(selected = name.equals(selected, true), onClick = { onSelected(name); expanded = false; search = ""; focusManager.clearFocus() },
    label = { Text(name) }, modifier = Modifier.testTag("quickCategory-$name"))
  }
 }
 }
 ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = {
  if (!expanded) search = ""
  expanded = !expanded
 }, modifier = Modifier.fillMaxWidth()) {
  if(compact) CompactTextField(value = search, onValueChange = { search = it.take(40); expanded = true },
   label = "Search or add category", trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
   modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable).testTag("categorySearch"))
  else OutlinedTextField(
   value = search,
   onValueChange = { search = it.take(40); expanded = true },
   label = { Text("Search or add category") },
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
}
