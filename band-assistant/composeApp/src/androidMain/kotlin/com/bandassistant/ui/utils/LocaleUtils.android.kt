package com.bandassistant.ui.utils

import android.content.res.Configuration
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

@Composable
actual fun ProvideAppLocale(language: String, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    
    // Синхронно обновляем локаль при изменении языка, 
    // чтобы текущая композиция сразу увидела изменения ресурсов.
    val updatedConfiguration = remember(language) {
        val locale = Locale(language)
        Locale.setDefault(locale)
        
        val newConfig = Configuration(configuration)
        newConfig.setLocale(locale)
        
        // Обновляем ресурсы контекста для корректной работы системных функций
        @Suppress("DEPRECATION")
        context.resources.updateConfiguration(newConfig, context.resources.displayMetrics)
        
        newConfig
    }
    
    CompositionLocalProvider(
        LocalConfiguration provides updatedConfiguration
    ) {
        // key(language) гарантирует полный сброс состояния элементов при смене языка
        key(language) {
            content()
        }
    }
}
