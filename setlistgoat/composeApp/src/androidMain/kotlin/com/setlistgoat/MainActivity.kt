package com.setlistgoat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.setlistgoat.infrastructure.di.ApplicationContext
import com.setlistgoat.metronome.AndroidMetronomeEngine
import com.setlistgoat.ui.SetlistGoatApp
import com.setlistgoat.util.AndroidFileHandler
import com.setlistgoat.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Обновляем имя файла БД
        val dbPath = filesDir.absolutePath + "/setlist-goat.db"
        val context = ApplicationContext.create(dbPath)
        
        val metronomeEngine = AndroidMetronomeEngine(this)
        val fileHandler = AndroidFileHandler(this)
        
        val pickFileLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            if (uri != null) {
                try {
                    val content = contentResolver.openInputStream(uri)?.use { 
                        it.bufferedReader().readText() 
                    }
                    fileHandler.onFilePicked(content)
                } catch (e: Exception) {
                    fileHandler.onFilePicked(null)
                }
            } else {
                fileHandler.onFilePicked(null)
            }
        }

        fileHandler.pickerTrigger = {
            pickFileLauncher.launch("application/json")
        }
        
        val appViewModel = AppViewModel(context, metronomeEngine, fileHandler)

        setContent {
            SetlistGoatApp(appViewModel)
        }
    }
}
