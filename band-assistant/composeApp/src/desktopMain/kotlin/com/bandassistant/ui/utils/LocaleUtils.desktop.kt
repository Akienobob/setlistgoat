package com.bandassistant.ui.utils

import androidx.compose.runtime.*
import java.util.Locale

@Composable
actual fun ProvideAppLocale(language: String, content: @Composable () -> Unit) {
    // Синхронно устанавливаем локаль по умолчанию для JVM при изменении языка.
    // Это гарантирует, что строковые ресурсы будут подгружены правильно сразу.
    remember(language) {
        val locale = Locale.Builder().setLanguage(language).build()
        Locale.setDefault(locale)
        locale
    }
    
    CompositionLocalProvider(
        content = {
            // key(language) гарантирует полный сброс состояния элементов при смене языка
            key(language) {
                content()
            }
        }
    )
}
