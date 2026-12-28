package com.example.expensetracker

import com.example.expensetracker.data.*
import org.junit.Assert.*
import org.junit.Test

class MerchantRulesTest {
    private fun txn(source: String, name: String = source, tag: String = "Food", direction: String = "OUT") =
        TransactionEntity(amountMinor = 10000, direction = direction, merchant = name, tag = tag,
            accountSuffix = null, reference = null, messageHash = "test", originalMessage = "INR 100 debited at $source.")

    @Test fun learnsOriginalIdentityAndEditedName() {
        val rule = MerchantRules.learn(listOf(txn("VIVISH TECHNOLOGIES", "Maintenance", "Bills"))).single()
        assertEquals("vivish technologies", rule.sourceKey)
        assertEquals("Maintenance", rule.name)
        assertEquals("Bills", rule.tag)
    }
    @Test fun normalizesCaseAndSpacingWithoutMergingDifferentNames() {
        assertEquals("blinkit", MerchantRules.key("  BLINKIT  "))
        assertEquals("shop name", MerchantRules.key("Shop   Name"))
        assertNotEquals(MerchantRules.key("Swiggy"), MerchantRules.key("Swiggy Instamart"))
    }
    @Test fun conflictingCategoriesAndUnknownIdentitiesAreNotLearned() {
        assertTrue(MerchantRules.learn(listOf(txn("Store", tag="Food"), txn("Store", tag="Bills"))).isEmpty())
        assertTrue(MerchantRules.learn(listOf(txn("Payment"), txn("Unknown"), txn("Store", tag="Uncategorized"))).isEmpty())
    }
    @Test fun moneyInAndOutAreSeparateRules() {
        assertEquals(2, MerchantRules.learn(listOf(txn("Store"), txn("Store", direction="IN", tag="Salary"))).size)
    }
}
