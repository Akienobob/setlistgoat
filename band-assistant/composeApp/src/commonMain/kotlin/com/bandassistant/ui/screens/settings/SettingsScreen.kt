package com.bandassistant.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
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
import org.jetbrains.compose.resources.stringResource
import bandassistant.composeapp.generated.resources.*
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(appViewModel: AppViewModel) {
    val isDarkTheme by appViewModel.isDarkTheme.collectAsState()
    val fontScale by appViewModel.fontScale.collectAsState()
    val language by appViewModel.language.collectAsState()
    val settingsService = appViewModel.context.settingsService()
    
    val snackbarHostState = remember { SnackbarHostState() }

    // Подписка на события уведомлений от ViewModel
    LaunchedEffect(Unit) {
        appViewModel.setlistViewModel.toastEvent.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Report Settings
    var showAuthor by remember { mutableStateOf(settingsService.getBoolean("report.showAuthor", true)) }
    var showBpm by remember { mutableStateOf(settingsService.getBoolean("report.showBpm", true)) }
    var showKey by remember { mutableStateOf(settingsService.getBoolean("report.showKey", true)) }
    var showDate by remember { mutableStateOf(settingsService.getBoolean("report.showDate", true)) }
    var showStructure by remember { mutableStateOf(settingsService.getBoolean("report.showStructure", true)) }
    var showNotes by remember { mutableStateOf(settingsService.getBoolean("report.showNotes", true)) }
    var showDuration by remember { mutableStateOf(settingsService.getBoolean("report.showTotalDuration", true)) }

    // UI Settings
    var showChords by remember { mutableStateOf(settingsService.getBoolean("ui.showChords", true)) }
    var showLyrics by remember { mutableStateOf(settingsService.getBoolean("ui.showLyrics", true)) }
    var showStatusInSetlist by remember { mutableStateOf(settingsService.getBoolean("ui.showStatusInSetlist", true)) }
    var showEnergyInSetlist by remember { mutableStateOf(settingsService.getBoolean("ui.showEnergyInSetlist", true)) }

    var isReportsExpanded by remember { mutableStateOf(false) }
    var isUiExpanded by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.nav_settings), color = MaterialTheme.colorScheme.onSurface) },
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
            // Language Selection
            item {
                SettingsSectionTitle(stringResource(Res.string.settings_language))
                SettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            stringResource(Res.string.settings_language),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LanguageSelector(currentLanguage = language) { newLang ->
                            appViewModel.setLanguage(newLang)
                        }
                    }
                }
            }

            // Appearance Section
            item {
                SettingsSectionTitle(stringResource(Res.string.settings_appearance))
                SettingsCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(stringResource(Res.string.settings_dark_mode), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                                Text(stringResource(Res.string.settings_dark_mode_subtitle), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                            Switch(
                                checked = isDarkTheme,
                                onCheckedChange = { appViewModel.toggleTheme() }
                            )
                        }
                        
                        HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                        
                        Text(stringResource(Res.string.settings_font_scale), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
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

            // UI Display Section
            item {
                val rotation by animateFloatAsState(if (isUiExpanded) 180f else 0f)
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { isUiExpanded = !isUiExpanded }.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SettingsSectionTitle(stringResource(Res.string.settings_display_options), modifier = Modifier.weight(1f))
                    Icon(Icons.Default.ExpandMore, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.rotate(rotation))
                }

                SettingsCard {
                    AnimatedVisibility(visible = isUiExpanded) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            ReportSettingToggle(stringResource(Res.string.settings_ui_show_chords), showChords) { 
                                showChords = it
                                settingsService.saveBoolean("ui.showChords", it)
                            }
                            ReportSettingToggle(stringResource(Res.string.settings_ui_show_lyrics), showLyrics) { 
                                showLyrics = it
                                settingsService.saveBoolean("ui.showLyrics", it)
                            }
                            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f))
                            ReportSettingToggle(stringResource(Res.string.settings_ui_show_status_setlist), showStatusInSetlist) { 
                                showStatusInSetlist = it
                                settingsService.saveBoolean("ui.showStatusInSetlist", it)
                            }
                            ReportSettingToggle(stringResource(Res.string.settings_ui_show_energy_setlist), showEnergyInSetlist) { 
                                showEnergyInSetlist = it
                                settingsService.saveBoolean("ui.showEnergyInSetlist", it)
                            }
                        }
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
                    SettingsSectionTitle(stringResource(Res.string.settings_report_config), modifier = Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.rotate(rotation)
                    )
                }

                SettingsCard {
                    Column(modifier = Modifier.padding(vertical = 4.dp)) {
                        AnimatedVisibility(visible = isReportsExpanded) {
                            Column(modifier = Modifier.padding(bottom = 8.dp)) {
                                ReportSettingToggle(stringResource(Res.string.artist), showAuthor) { 
                                    showAuthor = it
                                    settingsService.saveBoolean("report.showAuthor", it)
                                }
                                ReportSettingToggle(stringResource(Res.string.bpm), showBpm) { 
                                    showBpm = it
                                    settingsService.saveBoolean("report.showBpm", it)
                                }
                                ReportSettingToggle(stringResource(Res.string.key), showKey) { 
                                    showKey = it
                                    settingsService.saveBoolean("report.showKey", it)
                                }
                                ReportSettingToggle(stringResource(Res.string.settings_report_date), showDate) { 
                                    showDate = it
                                    settingsService.saveBoolean("report.showDate", it)
                                }
                                ReportSettingToggle(stringResource(Res.string.settings_report_structure), showStructure) { 
                                    showStructure = it
                                    settingsService.saveBoolean("report.showStructure", it)
                                }
                                ReportSettingToggle(stringResource(Res.string.settings_show_notes), showNotes) { 
                                    showNotes = it
                                    settingsService.saveBoolean("report.showNotes", it)
                                }
                                ReportSettingToggle(stringResource(Res.string.settings_report_duration), showDuration) { 
                                    showDuration = it
                                    settingsService.saveBoolean("report.showTotalDuration", it)
                                }
                            }
                        }
                    }
                }
            }

            // Data Section
            item {
                SettingsSectionTitle(stringResource(Res.string.settings_data_backup))
                SettingsCard {
                    Column(modifier = Modifier.padding(8.dp)) {
                        TextButton(
                            onClick = { 
                                appViewModel.setlistViewModel.backupAll(appViewModel.fileHandler)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Backup, null)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(Res.string.settings_export_db).uppercase())
                        }
                        TextButton(
                            onClick = { 
                                appViewModel.setlistViewModel.importData(appViewModel.fileHandler)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.UploadFile, null)
                            Spacer(Modifier.width(12.dp))
                            Text(stringResource(Res.string.settings_import_db).uppercase())
                        }
                    }
                }
            }

            // About Section
            item {
                SettingsSectionTitle(stringResource(Res.string.settings_about))
                SettingsCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(stringResource(Res.string.app_name), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(Res.string.settings_about_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = stringResource(Res.string.settings_version, "1.0.0"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Build: 2025.03.12 (Stable)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                        )
                    }
                }
            }
            
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageSelector(currentLanguage: String, onLanguageSelected: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    
    val languages = listOf(
        Triple("🇺🇸", "en", "English"),
        Triple("🇩🇪", "de", "Deutsch"),
        Triple("🇷🇺", "ru", "Русский")
    )
    
    val selected = languages.find { it.second == currentLanguage } ?: languages[0]

    Box {
        Surface(
            onClick = { expanded = true },
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
            shape = MaterialTheme.shapes.small
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selected.first,
                    style = MaterialTheme.typography.titleMedium
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            languages.forEach { (flag, code, fullName) ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(flag, fontSize = 18.sp)
                            Spacer(Modifier.width(12.dp))
                            Text(fullName, style = MaterialTheme.typography.bodyMedium)
                        }
                    },
                    onClick = {
                        onLanguageSelected(code)
                        expanded = false
                    }
                )
            }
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
