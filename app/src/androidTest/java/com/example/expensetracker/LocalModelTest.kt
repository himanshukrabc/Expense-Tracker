package com.example.expensetracker

import androidx.test.platform.app.InstrumentationRegistry
import com.example.expensetracker.ai.LocalModel
import com.example.expensetracker.ai.ModelStorage
import com.example.expensetracker.data.ExpenseDatabase
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class LocalModelTest {
    @Test fun analysisReturnsPreviewWithoutChangingSavedTransactions() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = ModelStorage.model(File(context.filesDir, "local-model"))
        assumeTrue("Import a local model before running this inference test", file.isFile)
        val dao = ExpenseDatabase.get(context).transactions()
        val before = dao.snapshot().sortedBy { it.id }
        val output = LocalModel.analyze(file,
            "INR 8000.00 debited from HDFC Bank XX1234. Info: ACH D- GROWW INVEST TECH PR-TEST12345.")
        assertTrue("No model response", output.isNotBlank())
        assertEquals(before, dao.snapshot().sortedBy { it.id })
        // This is an inference/lifecycle test, not a guarantee of extraction accuracy.
        // The raw output is deliberately displayed for human evaluation without saving it.
        println("Local inference response: $output")
        Unit
    }
}
