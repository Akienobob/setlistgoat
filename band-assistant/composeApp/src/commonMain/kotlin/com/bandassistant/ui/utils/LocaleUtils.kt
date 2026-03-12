package com.bandassistant.ui.utils

import androidx.compose.runtime.*

@Composable
expect fun ProvideAppLocale(language: String, content: @Composable () -> Unit)
