package com.example.expensetracker

import com.example.expensetracker.ui.mostUsedCategories
import org.junit.Assert.*
import org.junit.Test

class CategoryUsageTest {
 @Test fun ranksActualUsageWithoutDefaultCategories() {
  assertEquals(listOf("Pets", "Travel"), mostUsedCategories(listOf("Travel", "Pets", "Pets", "Uncategorized", "")))
  assertTrue(mostUsedCategories(emptyList()).isEmpty())
 }
 @Test fun countsIgnoreCaseAndTiesAreAlphabetical() {
  assertEquals(listOf("Travel", "Books", "Pets"), mostUsedCategories(listOf("Pets", "Travel", "travel", "Books")))
 }
 @Test fun limitsToEightAndRecountsAfterCategoryChanges() {
  assertEquals(8, mostUsedCategories((1..12).map { "Category $it" }).size)
  assertEquals(listOf("Books", "Pets"), mostUsedCategories(listOf("Pets", "Books", "Books")))
 }
}
