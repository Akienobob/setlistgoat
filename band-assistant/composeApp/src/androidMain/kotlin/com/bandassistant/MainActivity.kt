package com.bandassistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
        
        val appViewModel = AppViewModel(context, metronomeEngine, fileHandler)

        setContent {
            BandAssistantApp(appViewModel)
        }
    }
}
