package com.bandassistant.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bandassistant.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(appViewModel: AppViewModel) {
    val isDarkTheme by appViewModel.isDarkTheme.collectAsState()
    val fontScale by appViewModel.fontScale.collectAsState()
    val settingsService = appViewModel.context.settingsService()

    var showAuthor by remember { mutableStateOf(settingsService.getBoolean("report.showAuthor", true)) }
    var showBpm by remember { mutableStateOf(settingsService.getBoolean("report.showBpm", true)) }
    var showKey by remember { mutableStateOf(settingsService.getBoolean("report.showKey", true)) }
    var showDate by remember { mutableStateOf(settingsService.getBoolean("report.showDate", true)) }
    var showStructure by remember { mutableStateOf(settingsService.getBoolean("report.showStructure", true)) }
    var showNotes by remember { mutableStateOf(settingsService.getBoolean("report.showNotes", true)) }
    var showDuration by remember { mutableStateOf(settingsService.getBoolean("report.showTotalDuration", true)) }
    var showChords by remember { mutableStateOf(settingsService.getBoolean("report.showChords", true)) }
    var showLyrics by remember { mutableStateOf(settingsService.getBoolean("report.showLyrics", true)) }

    var isReportsExpanded by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text("Settings", color = MaterialTheme.colorScheme.onSurface) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Appearance Section
            item {
                SettingsSectionTitle("Appearance")
                SettingsCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Dark Theme", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text("Midnight Studio style", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                            Switch(
                                checked = isDarkTheme,
                                onCheckedChange = { appViewModel.toggleTheme() }
                            )
                        }
                        
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                        
                        Text("Text Scale (${(fontScale * 100).toInt()}%)", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                        Slider(
                            value = fontScale,
                            onValueChange = { appViewModel.setFontScale(it) },
                            valueRange = 1.0f..1.3f,
                            steps = 3,
                            modifier = Modifier.fillMaxWidth(),
                            colors = SliderDefaults.colors(
                                thumbColor = MaterialTheme.colorScheme.primary,
                                activeTrackColor = MaterialTheme.colorScheme.primary
                            )
                        )
                    }
                }
            }

            // Reports Section (Expandable)
            item {
                val rotation by animateFloatAsState(if (isReportsExpanded) 180f else 0f)
                
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { isReportsExpanded = !isReportsExpanded }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SettingsSectionTitle("Report Configuration", modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.rotate(rotation)
                    )
                }

                SettingsCard {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        // Всегда видимая краткая информация или кнопка управления
                        if (!isReportsExpanded) {
                            Text(
                                "Tap to configure PDF/HTML reports",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                            )
                        }

                        AnimatedVisibility(visible = isReportsExpanded) {
                            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                                ReportSettingToggle("Show Artist/Author", showAuthor) { 
                                    showAuthor = it
                                    settingsService.saveBoolean("report.showAuthor", it)
                                }
                                ReportSettingToggle("Show BPM (Tempo)", showBpm) { 
                                    showBpm = it
                                    settingsService.saveBoolean("report.showBpm", it)
                                }
                                ReportSettingToggle("Show Musical Key", showKey) { 
                                    showKey = it
                                    settingsService.saveBoolean("report.showKey", it)
                                }
                                ReportSettingToggle("Show Date", showDate) { 
                                    showDate = it
                                    settingsService.saveBoolean("report.showDate", it)
                                }
                                ReportSettingToggle("Show Song Structure", showStructure) { 
                                    showStructure = it
                                    settingsService.saveBoolean("report.showStructure", it)
                                }
                                ReportSettingToggle("Show Performance Notes", showNotes) { 
                                    showNotes = it
                                    settingsService.saveBoolean("report.showNotes", it)
                                }
                                ReportSettingToggle("Show Total Duration", showDuration) { 
                                    showDuration = it
                                    settingsService.saveBoolean("report.showTotalDuration", it)
                                }
                                
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                                
                                ReportSettingToggle("Show Chords [Am]", showChords) { 
                                    showChords = it
                                    settingsService.saveBoolean("report.showChords", it)
                                }
                                ReportSettingToggle("Show Lyrics / Text", showLyrics) { 
                                    showLyrics = it
                                    settingsService.saveBoolean("report.showLyrics", it)
                                }
                            }
                        }
                    }
                }
            }

            // Data Section
            item {
                SettingsSectionTitle("Data Management")
                SettingsCard {
                    Column(modifier = Modifier.padding(8.dp)) {
                        TextButton(
                            onClick = { appViewModel.setlistViewModel.backupAll(appViewModel.fileHandler) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Backup, null)
                            Spacer(Modifier.width(12.dp))
                            Text("FULL BACKUP (JSON)")
                        }
                        TextButton(
                            onClick = { appViewModel.setlistViewModel.importData(appViewModel.fileHandler) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.UploadFile, null)
                            Spacer(Modifier.width(12.dp))
                            Text("RESTORE / IMPORT DATA")
                        }
                    }
                }
            }

            // About Section
            item {
                SettingsSectionTitle("About")
                SettingsCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("SetListGOAT", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                        Text("Version 1.0.0 (MVP+)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Professional tool for active musicians. Manage your repertoire, " +
                            "build perfect setlists, and keep the rhythm with our high-precision metronome.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(bottom = 8.dp, top = 8.dp),
        letterSpacing = 1.sp
    )
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        content = content
    )
}

@Composable
private fun ReportSettingToggle(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = CheckboxDefaults.colors(
                uncheckedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        )
    }
}
