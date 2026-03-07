package com.bandassistant.ui.utils

import androidx.compose.runtime.Composable

/**
 * Ожидаемая реализация (expect) обработчика кнопки "Назад".
 * На Android будет использовать системный BackHandler, 
 * на Desktop — игнорироваться.
 */
@Composable
expect fun PlatformBackHandler(enabled: Boolean = true, onBack: () -> Unit)
