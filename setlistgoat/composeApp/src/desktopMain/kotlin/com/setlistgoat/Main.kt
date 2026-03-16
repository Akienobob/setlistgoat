package com.setlistgoat

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import androidx.compose.ui.unit.dp
import com.setlistgoat.infrastructure.di.ApplicationContext
import com.setlistgoat.metronome.DesktopMetronomeEngine
import com.setlistgoat.ui.SetlistGoatApp
import com.setlistgoat.util.DesktopFileHandler
import com.setlistgoat.viewmodel.AppViewModel

fun main() = application {
    // Обновляем имя файла БД для десктопа
    val dbPath = "setlist-goat.db"
    val context = ApplicationContext.create(dbPath)
    
    // Создаем движок метронома для Desktop
    val metronomeEngine = DesktopMetronomeEngine()
    
    // Создаем обработчик файлов для Desktop
    val fileHandler = DesktopFileHandler()
    
    val appViewModel = AppViewModel(context, metronomeEngine, fileHandler)

    Window(
        onCloseRequest = ::exitApplication,
        title = "Setlist Goat",
        state = rememberWindowState(width = 1200.dp, height = 800.dp)
    ) {
        SetlistGoatApp(appViewModel)
    }
}
