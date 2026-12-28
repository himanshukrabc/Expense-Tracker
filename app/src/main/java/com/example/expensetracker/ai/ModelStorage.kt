package com.example.expensetracker.ai

import java.io.File
import java.io.InputStream

object ModelStorage {
    fun model(directory: File) = File(directory, "sms-model.litertlm")

    // Complete the copy before replacing a previously working model.
    fun import(directory: File, input: InputStream): File {
        directory.mkdirs()
        val temporary = File(directory, "sms-model.part")
        val target = model(directory)
        try {
            temporary.outputStream().use { output ->
                val header = ByteArray(8)
                var read = 0
                while (read < header.size) {
                    val count = input.read(header, read, header.size - read)
                    require(count > 0) { "This is not a LiteRT-LM model." }
                    read += count
                }
                require(String(header, Charsets.US_ASCII) == "LITERTLM") { "Choose a .litertlm model file." }
                output.write(header)
                val buffer = ByteArray(64 * 1024)
                var total = 8L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (count == 0) continue
                    total += count
                    require(total <= 2L * 1024 * 1024 * 1024) { "Choose a model smaller than 2 GB." }
                    output.write(buffer, 0, count)
                }
                require(total > 8) { "The model file is incomplete." }
            }
            check(temporary.renameTo(target)) { "Could not store the model. Check free storage." }
            return target
        } finally {
            temporary.delete()
        }
    }
}
