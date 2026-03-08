package com.bandassistant.viewmodel

import com.bandassistant.infrastructure.di.ApplicationContext
import com.bandassistant.metronome.MetronomeEngine
import com.bandassistant.util.PlatformFileHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AppViewModel(
    val context: ApplicationContext,
    val metronomeEngine: MetronomeEngine,
    val fileHandler: PlatformFileHandler
) {

    sealed interface Screen {
        data object Splash : Screen
        data object SongLibrary : Screen
        data class SongEditor(val songId: Long) : Screen
        data class StructureEditor(val songId: Long) : Screen
        data object Setlists : Screen
        data class SetlistEditor(val setlistId: Long) : Screen
        data object Metronome : Screen
    }

    private val _currentScreen = MutableStateFlow<Screen>(Screen.Splash)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val backStack = ArrayDeque<Screen>()

    val songLibraryViewModel by lazy { SongLibraryViewModel(context.songService()) }
    val setlistViewModel     by lazy { 
        SetlistViewModel(
            context.setlistService(), 
            context.songService(),
            context.structureService(),
            context.exportService(),
            context.settingsService()
        ) 
    }
    
    val metronomeViewModel   by lazy { MetronomeViewModel(context.metronomeService(), metronomeEngine) }

    fun navigate(screen: Screen) {
        backStack.addLast(_currentScreen.value)
        _currentScreen.value = screen
    }

    fun replace(screen: Screen) {
        _currentScreen.value = screen
    }

    fun navigateBack() {
        val prev = backStack.removeLastOrNull() ?: Screen.SongLibrary
        _currentScreen.value = prev
        if (prev is Screen.SongLibrary) {
            songLibraryViewModel.refresh()
        }
    }
}
