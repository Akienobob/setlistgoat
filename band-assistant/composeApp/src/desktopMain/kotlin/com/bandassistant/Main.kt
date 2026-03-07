package com.bandassistant

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.unit.dp
import com.bandassistant.infrastructure.di.ApplicationContext
import com.bandassistant.metronome.DesktopMetronomeEngine
import com.bandassistant.ui.BandAssistantApp
import com.bandassistant.util.DesktopFileHandler
import com.bandassistant.viewmodel.AppViewModel

fun main() = application {
    val dbPath = "band-assistant.db"
    val context = ApplicationContext.create(dbPath)
    
    // Создаем движок метронома для Desktop
    val metronomeEngine = DesktopMetronomeEngine()
    
    // Создаем обработчик файлов для Desktop
    val fileHandler = DesktopFileHandler()
    
    val appViewModel = AppViewModel(context, metronomeEngine, fileHandler)

    Window(
        onCloseRequest = ::exitApplication,
        title = "Band Assistant",
        state = rememberWindowState(width = 1200.dp, height = 800.dp)
    ) {
        BandAssistantApp(appViewModel)
    }
}
