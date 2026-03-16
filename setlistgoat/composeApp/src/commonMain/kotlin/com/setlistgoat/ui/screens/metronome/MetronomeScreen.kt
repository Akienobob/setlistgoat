package com.setlistgoat.ui.screens.metronome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.setlistgoat.service.MetronomeService
import com.setlistgoat.viewmodel.MetronomeViewModel
import org.jetbrains.compose.resources.stringResource
import setlistgoat.composeapp.generated.resources.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetronomeScreen(viewModel: MetronomeViewModel) {
    val state by viewModel.state.collectAsState()
    val scrollState = rememberScrollState()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(
                    stringResource(Res.string.metronome_title), 
                    style = MaterialTheme.typography.titleMedium, 
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
            }
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.Center
        ) {
            val h = maxHeight
            val progressH = ((h.value - 400f) / 400f).coerceIn(0f, 1f)
            
            val bpmFontSize = (48 + (62 * progressH)).sp
            val playButtonSize = (64 + (36 * progressH)).dp
            val tapButtonSize = (56 + (24 * progressH)).dp
            val iconSize = (24 + (16 * progressH)).sp

            Column(
                modifier = Modifier.widthIn(max = 600.dp).fillMaxHeight(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. ВЕРХНЯЯ ЧАСТЬ
                Column(
                    modifier = Modifier.padding(top = (8 + (16 * progressH)).dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "${state.config.bpm}",
                        fontSize = bpmFontSize,
                        lineHeight = bpmFontSize,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (h > 450.dp) {
                        Text(
                            stringResource(Res.string.bpm),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            letterSpacing = 2.sp
                        )
                    }
                }

                // 2. ЦЕНТРАЛЬНАЯ ЧАСТЬ
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Spacer(Modifier.height(8.dp))
                    
                    BeatVisualiser(
                        beatsPerBar = state.config.beatsPerBar,
                        currentBeat = state.currentBeat,
                        isPlaying = state.isPlaying,
                        scale = 0.7f + (0.3f * progressH),
                        subdivision = state.config.subdivision
                    )

                    Spacer(Modifier.height((16 + (16 * progressH)).dp))

                    Slider(
                        value = state.config.bpm.toFloat(),
                        onValueChange = { viewModel.setBpm(it.toInt()) },
                        valueRange = 20f..300f,
                        modifier = Modifier.fillMaxWidth(),
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.colorScheme.primary,
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                        )
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val isCompact = h < 500.dp
                        BpmButton("-10", "-10 BPM", isCompact) { viewModel.setBpm(state.config.bpm - 10) }
                        BpmButton("-1", "-1 BPM", isCompact) { viewModel.setBpm(state.config.bpm - 1) }
                        BpmButton("+1", "+1 BPM", isCompact) { viewModel.setBpm(state.config.bpm + 1) }
                        BpmButton("+10", "+10 BPM", isCompact) { viewModel.setBpm(state.config.bpm + 10) }
                    }

                    if (h > 420.dp) {
                        Spacer(Modifier.height(24.dp))
                        MetronomeSettingsCard(state, viewModel, h < 600.dp)
                    }
                    Spacer(Modifier.height(16.dp))
                }

                // 3. НИЖНЯЯ ЧАСТЬ
                Row(
                    modifier = Modifier
                        .padding(bottom = (8 + (16 * progressH)).dp, top = 8.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(stringResource(Res.string.metronome_tap_tempo)) } },
                        state = rememberTooltipState()
                    ) {
                        Button(
                            onClick = viewModel::tap,
                            modifier = Modifier.size(tapButtonSize),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFFFB300),
                                contentColor = Color.Black
                            ),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                "TAP", 
                                fontWeight = FontWeight.Bold, 
                                fontSize = (10 + (2 * progressH)).sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Spacer(Modifier.width((16 + (16 * progressH)).dp))

                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(if (state.isPlaying) stringResource(Res.string.metronome_stop) else stringResource(Res.string.metronome_start)) } },
                        state = rememberTooltipState()
                    ) {
                        Button(
                            onClick = viewModel::togglePlayback,
                            modifier = Modifier.size(playButtonSize),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.isPlaying) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                contentColor = if (state.isPlaying) Color.White else MaterialTheme.colorScheme.onPrimary
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text(
                                if (state.isPlaying) "■" else "▶", 
                                fontSize = iconSize,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.offset(x = if (state.isPlaying) 0.dp else 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MetronomeSettingsCard(state: MetronomeViewModel.State, viewModel: MetronomeViewModel, isCompact: Boolean) {
    Surface(
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(if (isCompact) 8.dp else 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Beats per bar", 
                style = MaterialTheme.typography.labelSmall, 
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(if (isCompact) 2.dp else 4.dp)) {
                listOf(2, 3, 4, 5, 6, 7, 8).forEach { beats ->
                    FilterChip(
                        selected = state.config.beatsPerBar == beats,
                        onClick = { viewModel.setBeatsPerBar(beats) },
                        label = { Text("$beats", fontSize = 10.sp) },
                        modifier = Modifier.height(28.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "Subdivision", // Исправлено: заменено report_config на прямую строку (или можно добавить ресурс)
                style = MaterialTheme.typography.labelSmall, 
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Оставляем только QUARTER и EIGHTH
                listOf(MetronomeService.Subdivision.QUARTER, MetronomeService.Subdivision.EIGHTH).forEach { sub ->
                    FilterChip(
                        selected = state.config.subdivision == sub,
                        onClick = { viewModel.setSubdivision(sub) },
                        label = { Text(sub.name.take(3), fontSize = 10.sp) },
                        modifier = Modifier.height(28.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BpmButton(label: String, tooltip: String, isCompact: Boolean, onClick: () -> Unit) {
    TooltipBox(
        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
        tooltip = { PlainTooltip { Text(tooltip) } },
        state = rememberTooltipState()
    ) {
        OutlinedButton(
            onClick = onClick,
            contentPadding = PaddingValues(horizontal = if (isCompact) 6.dp else 12.dp),
            modifier = Modifier.height(if (isCompact) 28.dp else 40.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )
        ) {
            Text(label, fontSize = if (isCompact) 10.sp else 13.sp)
        }
    }
}

@Composable
private fun BeatVisualiser(
    beatsPerBar: Int, 
    currentBeat: Int, 
    isPlaying: Boolean, 
    scale: Float,
    subdivision: MetronomeService.Subdivision
) {
    val factor = when(subdivision) {
        MetronomeService.Subdivision.QUARTER -> 1
        MetronomeService.Subdivision.EIGHTH -> 2
        MetronomeService.Subdivision.SIXTEENTH -> 4
    }
    val totalDots = beatsPerBar * factor

    Row(horizontalArrangement = Arrangement.spacedBy((6 * scale).dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(totalDots) { dot ->
            val isActive = isPlaying && dot == currentBeat
            val isMainBeat = dot % factor == 0
            val isAccent = dot == 0
            
            val baseSize = when {
                isAccent -> 24.dp
                isMainBeat -> 16.dp
                else -> 8.dp
            }
            
            Box(
                modifier = Modifier
                    .size(baseSize * scale)
                    .clip(CircleShape)
                    .background(
                        when {
                            isActive && isAccent -> MaterialTheme.colorScheme.primary
                            isActive -> MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                            isAccent -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f)
                            isMainBeat -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f)
                        }
                    )
            )
        }
    }
}
