package com.setlistgoat.ui.utils

import androidx.compose.runtime.Composable

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    // На Desktop ничего не делаем, так как системной кнопки назад нет
}
