package com.bandassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.bandassistant.infrastructure.di.ApplicationContext
import com.bandassistant.metronome.AndroidMetronomeEngine
import com.bandassistant.ui.BandAssistantApp
import com.bandassistant.util.AndroidFileHandler
import com.bandassistant.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Путь к БД во внутреннем хранилище приложения
        val dbPath = filesDir.absolutePath + "/band-assistant.db"
        val context = ApplicationContext.create(dbPath)
        
        // Создаем Android-специфичный движок метронома
        val metronomeEngine = AndroidMetronomeEngine(this)
        
        // Создаем обработчик файлов для Android
        val fileHandler = AndroidFileHandler(this)
        
        // Регистрируем выборщик файлов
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

        // Привязываем триггер к лаунчеру
        fileHandler.pickerTrigger = {
            pickFileLauncher.launch("application/json")
        }
        
        val appViewModel = AppViewModel(context, metronomeEngine, fileHandler)

        setContent {
            BandAssistantApp(appViewModel)
        }
    }
}
