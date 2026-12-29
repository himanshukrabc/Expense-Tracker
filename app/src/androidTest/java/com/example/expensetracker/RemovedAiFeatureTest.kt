package com.example.expensetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.io.File

class RemovedAiFeatureTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun importContainsOnlySmsAndManualEntryAndRemovesLegacyModelCopies() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val directory = File(context.filesDir,"local-model")
        val evidence = File(context.filesDir,"unrelated-cleanup-test-${System.currentTimeMillis()}")
        evidence.writeText("keep")
        try {
            compose.waitUntil(5000) { !directory.exists() }
            // Simulate a previous install, including an interrupted import.
            directory.mkdirs()
            File(directory,"sms-model.litertlm").writeText("synthetic retired model")
            File(directory,"sms-model.part").writeText("synthetic partial import")
            compose.activityRule.scenario.recreate()
            compose.waitUntil(5000) { !directory.exists() }
            assertFalse(directory.exists())
            assertTrue(evidence.exists())
            compose.onNodeWithTag("nav-Import").performClick()
            compose.onNodeWithText("Live SMS").assertExists()
            compose.onNode(hasScrollToIndexAction()).performScrollToNode(hasTestTag("manualSave"))
            compose.onNodeWithTag("manualSave").assertExists()
            compose.onNodeWithText("Analyze SMS locally").assertDoesNotExist()
            compose.onNodeWithTag("importLocalModel").assertDoesNotExist()
        } finally { evidence.delete() }
    }
}
