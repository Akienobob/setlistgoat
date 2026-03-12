package com.bandassistant.viewmodel

import com.bandassistant.infrastructure.di.ApplicationContext
import com.bandassistant.metronome.MetronomeEngine
import com.bandassistant.util.PlatformFileHandler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class AppViewModel(
    val context: ApplicationContext,
    val metronomeEngine: MetronomeEngine,
    val fileHandler: PlatformFileHandler
) {

    sealed interface Screen {
        data object Splash : Screen
        data object SongLibrary : Screen
        data class SongEditor(val songId: Long) : Screen
        data class StructureEditor(val songId: Long, val variantId: Long? = null) : Screen
        data object Setlists : Screen
        data class SetlistEditor(val setlistId: Long) : Screen
        data object Metronome : Screen
        data object Settings : Screen
    }

    private val _currentScreen = MutableStateFlow<Screen>(Screen.Splash)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _isDarkTheme = MutableStateFlow(true)
    val isDarkTheme: StateFlow<Boolean> = _isDarkTheme.asStateFlow()

    private val _fontScale = MutableStateFlow(1.0f)
    val fontScale: StateFlow<Float> = _fontScale.asStateFlow()

    private val _language = MutableStateFlow("en")
    val language: StateFlow<String> = _language.asStateFlow()

    private val backStack = ArrayDeque<Screen>()

    val songLibraryViewModel by lazy { SongLibraryViewModel(context.songService(), context.variantService()) }
    
    val setlistViewModel by lazy { 
        SetlistViewModel(
            context.setlistService(), 
            context.songService(),
            context.structureService(),
            context.variantService(),
            context.exportService(),
            context.settingsService()
        ).also { 
            // Связываем с библиотекой песен, чтобы обновлять её после импорта
            it.songLibraryViewModel = songLibraryViewModel 
        } 
    }
    
    val metronomeViewModel   by lazy { MetronomeViewModel(context.metronomeService(), metronomeEngine) }

    fun songEditorViewModel(songId: Long?) = SongEditorViewModel(
        context.songService(), 
        context.variantService(),
        context.structureService(),
        context.settingsService(),
        songId
    )

    init {
        _isDarkTheme.value = context.settingsService().getBoolean("app.isDarkTheme", true)
        _fontScale.value = context.settingsService().getSetting("app.fontScale", "1.0").toFloat()
        _language.value = context.settingsService().getSetting("app.language", "en")
        
        // Предварительная инициализация связей
        setlistViewModel.loadSetlists()
    }

    fun toggleTheme() {
        _isDarkTheme.update { !it }
        context.settingsService().saveBoolean("app.isDarkTheme", _isDarkTheme.value)
    }

    fun setFontScale(scale: Float) {
        _fontScale.value = scale
        context.settingsService().saveSetting("app.fontScale", scale.toString())
    }

    fun setLanguage(lang: String) {
        _language.value = lang
        context.settingsService().saveSetting("app.language", lang)
    }

    fun getFontScale(): Float = _fontScale.value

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
