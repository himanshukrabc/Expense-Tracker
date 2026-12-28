package com.example.expensetracker.ui

import java.util.Locale

fun mostUsedCategories(transactionTags: List<String>): List<String> = transactionTags
 .map { it.trim() }.filter { it.isNotBlank() && !it.equals("Uncategorized", true) }
 .groupBy { it.lowercase(Locale.ROOT) }
 .entries.sortedWith(compareByDescending<Map.Entry<String, List<String>>> { it.value.size }.thenBy { it.key })
 .take(8).map { it.value.first() }
