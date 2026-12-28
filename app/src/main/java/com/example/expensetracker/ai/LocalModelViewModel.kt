package com.example.expensetracker.ai

import android.app.Application
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LocalModelViewModel(application: Application) : AndroidViewModel(application) {
    private val directory = java.io.File(application.filesDir, "local-model")
    var modelReady by mutableStateOf(ModelStorage.model(directory).isFile)
        private set
    var sms by mutableStateOf("")
        private set
    var busy by mutableStateOf(false)
        private set
    var status by mutableStateOf("")
        private set
    var output by mutableStateOf<String?>(null)
        private set

    fun editSms(value: String) {
        if (busy) return
        sms = value.take(3000)
        output = null
        status = ""
    }

    fun importModel(uri: Uri) {
        if (busy) return
        busy = true
        output = null
        status = "Copying model…"
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val input = getApplication<Application>().contentResolver.openInputStream(uri)
                        ?: error("Could not open the selected file.")
                    input.use { ModelStorage.import(directory, it) }
                }
                modelReady = true
                status = "Model ready."
            } catch (e: CancellationException) { throw e
            } catch (e: Exception) {
                status = e.message ?: "Could not import the model."
            } finally { busy = false }
        }
    }

    fun analyze() {
        if (busy || !modelReady || sms.isBlank()) return
        busy = true
        output = null
        status = "Loading model and analyzing locally…"
        val message = sms
        viewModelScope.launch {
            val start = android.os.SystemClock.elapsedRealtime()
            try {
                output = LocalModel.analyze(ModelStorage.model(directory), message)
                val seconds = (android.os.SystemClock.elapsedRealtime() - start) / 1000.0
                status = "Finished in %.1f seconds · Nothing saved".format(seconds)
            } catch (e: CancellationException) { throw e
            } catch (_: Exception) {
                status = "Analysis failed. Check the model file and try again."
            } finally { busy = false }
        }
    }
}
