package com.example.expensetracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.expensetracker.ui.TrackerScreen
import com.example.expensetracker.ui.TrackerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Retired local-model preview: reclaim only its imported app-private copies.
        lifecycleScope.launch(Dispatchers.IO) { File(filesDir, "local-model").deleteRecursively() }
        enableEdgeToEdge()
        setContent {
            val model: TrackerViewModel = viewModel()
            TrackerScreen(model)
        }
    }
}
