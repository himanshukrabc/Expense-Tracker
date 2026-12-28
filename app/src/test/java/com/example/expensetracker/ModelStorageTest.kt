package com.example.expensetracker

import com.example.expensetracker.ai.ModelStorage
import org.junit.Assert.*
import org.junit.Test
import java.nio.file.Files

class ModelStorageTest {
    @Test fun invalidImportPreservesExistingModel() {
        val directory = Files.createTempDirectory("model-test").toFile()
        try {
            val target = ModelStorage.model(directory)
            target.writeText("previous model")
            try {
                "not a model".byteInputStream().use { ModelStorage.import(directory, it) }
                fail("Invalid model accepted")
            } catch (_: IllegalArgumentException) { }
            assertEquals("previous model", target.readText())
            assertFalse(directory.resolve("sms-model.part").exists())
        } finally { directory.deleteRecursively() }
    }

    @Test fun validHeaderCopiesAndReplacesModel() {
        val directory = Files.createTempDirectory("model-test").toFile()
        try {
            val bytes = "LITERTLMtest-payload".toByteArray()
            bytes.inputStream().use { ModelStorage.import(directory, it) }
            assertArrayEquals(bytes, ModelStorage.model(directory).readBytes())
        } finally { directory.deleteRecursively() }
    }

    @Test fun truncatedHeaderIsRejected() {
        val directory = Files.createTempDirectory("model-test").toFile()
        try {
            try {
                "LITE".byteInputStream().use { ModelStorage.import(directory, it) }
                fail("Truncated file accepted")
            } catch (_: IllegalArgumentException) { }
            assertFalse(ModelStorage.model(directory).exists())
        } finally { directory.deleteRecursively() }
    }
}
