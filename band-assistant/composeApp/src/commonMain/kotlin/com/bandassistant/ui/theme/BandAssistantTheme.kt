package com.bandassistant.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Наша новая "Студийная" палитра с поддержкой прозрачности
private val StudioBlack = Color(0xFF121212)      // Глубокий черный
private val StudioGrey = Color(0xFF1E1E1E).copy(alpha = 0.4f) // Делаем карточки еще прозрачнее (было 0.7)
private val AmberGold = Color(0xFFFFB300)        // Теплый янтарный
private val ElectricBlue = Color(0xFF00E5FF)     // Яркий синий
private val ErrorRed = Color(0xFFCF6679)         // Мягкий красный

private val DarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = StudioBlack,
    primaryContainer = AmberGold.copy(alpha = 0.2f), // Тонкий акцент для контейнеров
    onPrimaryContainer = AmberGold,
    
    secondary = ElectricBlue,
    onSecondary = StudioBlack,
    
    // Поверхности
    surface = Color.Transparent, 
    onSurface = Color.White,
    
    surfaceVariant = StudioGrey, // Основной цвет карточек
    onSurfaceVariant = Color(0xFFE0E0E0),
    
    background = Color.Transparent, 
    onBackground = Color.White,
    
    error = ErrorRed,
    onError = StudioBlack
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFBF360C),
    secondary = Color(0xFF006064),
    surface = Color(0xFFF5F5F5)
)

@Composable
fun BandAssistantTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    
    MaterialTheme(
        colorScheme = colorScheme,
        shapes = Shapes(
            small = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
        ),
        content = content
    )
}
