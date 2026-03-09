package com.bandassistant.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bandassistant.util.ChordProcessor

@Composable
fun ChordLyricsView(
    text: String,
    modifier: Modifier = Modifier,
    chordColor: Color = MaterialTheme.colorScheme.primary,
    fontSize: Int = 16
) {
    val lines = text.split("\n")
    
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        lines.forEach { line ->
            if (line.isBlank()) {
                Spacer(Modifier.height(8.dp))
            } else {
                val (chords, lyrics) = ChordProcessor.lineToDisplayPair(line)
                
                Column {
                    if (chords.isNotBlank()) {
                        // Рисуем линию аккордов
                        Text(
                            text = chords,
                            color = chordColor,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = (fontSize - 2).sp,
                            letterSpacing = 0.sp
                        )
                    }
                    // Рисуем линию текста
                    Text(
                        text = if (lyrics.isBlank() && chords.isNotBlank()) " " else lyrics,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontFamily = FontFamily.Monospace, // Используем моноширинный для выравнивания
                        fontSize = fontSize.sp,
                        lineHeight = (fontSize * 1.2).sp
                    )
                }
            }
        }
    }
}
