package com.bandassistant.ui.theme

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Тёмная "Студийная" палитра
private val StudioBlack = Color(0xFF121212)
private val DarkGrey = Color(0xFF1E1E1E).copy(alpha = 0.4f)
private val AmberGold = Color(0xFFFFB300)
private val ElectricBlue = Color(0xFF00E5FF)
private val ErrorRed = Color(0xFFCF6679)

// Светлая палитра
private val StudioWhite = Color(0xFFFAFAFA)
private val LightGrey = Color(0xFFEEEEEE).copy(alpha = 0.6f)
private val DeepOrange = Color(0xFFE65100) 
private val OceanBlue = Color(0xFF0277BD)

private val DarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = StudioBlack,
    secondary = ElectricBlue,
    surface = Color.Transparent,
    onSurface = Color.White,
    surfaceVariant = DarkGrey,
    onSurfaceVariant = Color(0xFFE0E0E0),
    background = Color.Transparent,
    onBackground = Color.White,
    error = ErrorRed,
    onError = StudioBlack
)

private val LightColorScheme = lightColorScheme(
    primary = DeepOrange,
    onPrimary = Color.White,
    secondary = OceanBlue,
    onSecondary = Color.White,
    surface = Color.Transparent, 
    onSurface = Color.Black,
    surfaceVariant = LightGrey,
    onSurfaceVariant = Color.DarkGray,
    background = Color.Transparent,
    onBackground = Color.Black,
    error = Color(0xFFB00020),
    onError = Color.White
)

@Composable
fun BandAssistantTheme(
    darkTheme: Boolean = true,
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    
    // Применяем масштабирование ко всем стилям текста
    val typography = Typography(
        displayLarge = MaterialTheme.typography.displayLarge.copy(fontSize = (MaterialTheme.typography.displayLarge.fontSize.value * fontScale).sp),
        displayMedium = MaterialTheme.typography.displayMedium.copy(fontSize = (MaterialTheme.typography.displayMedium.fontSize.value * fontScale).sp),
        displaySmall = MaterialTheme.typography.displaySmall.copy(fontSize = (MaterialTheme.typography.displaySmall.fontSize.value * fontScale).sp),
        headlineLarge = MaterialTheme.typography.headlineLarge.copy(fontSize = (MaterialTheme.typography.headlineLarge.fontSize.value * fontScale).sp),
        headlineMedium = MaterialTheme.typography.headlineMedium.copy(fontSize = (MaterialTheme.typography.headlineMedium.fontSize.value * fontScale).sp),
        headlineSmall = MaterialTheme.typography.headlineSmall.copy(fontSize = (MaterialTheme.typography.headlineSmall.fontSize.value * fontScale).sp),
        titleLarge = MaterialTheme.typography.titleLarge.copy(fontSize = (MaterialTheme.typography.titleLarge.fontSize.value * fontScale).sp),
        titleMedium = MaterialTheme.typography.titleMedium.copy(fontSize = (MaterialTheme.typography.titleMedium.fontSize.value * fontScale).sp),
        titleSmall = MaterialTheme.typography.titleSmall.copy(fontSize = (MaterialTheme.typography.titleSmall.fontSize.value * fontScale).sp),
        bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontSize = (MaterialTheme.typography.bodyLarge.fontSize.value * fontScale).sp),
        bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontSize = (MaterialTheme.typography.bodyMedium.fontSize.value * fontScale).sp),
        bodySmall = MaterialTheme.typography.bodySmall.copy(fontSize = (MaterialTheme.typography.bodySmall.fontSize.value * fontScale).sp),
        labelLarge = MaterialTheme.typography.labelLarge.copy(fontSize = (MaterialTheme.typography.labelLarge.fontSize.value * fontScale).sp),
        labelMedium = MaterialTheme.typography.labelMedium.copy(fontSize = (MaterialTheme.typography.labelMedium.fontSize.value * fontScale).sp),
        labelSmall = MaterialTheme.typography.labelSmall.copy(fontSize = (MaterialTheme.typography.labelSmall.fontSize.value * fontScale).sp)
    )
    
    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = Shapes(
            small = androidx.compose.foundation.shape.RoundedCornerShape(4.dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
            large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp)
        ),
        content = content
    )
}
