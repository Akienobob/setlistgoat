package com.setlistgoat.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.setlistgoat.viewmodel.AppViewModel
import org.jetbrains.compose.resources.stringResource
import setlistgoat.composeapp.generated.resources.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(appViewModel: AppViewModel) {
    val darkTheme by appViewModel.isDarkTheme.collectAsState()
    val fontScale by appViewModel.fontScale.collectAsState()
    val language by appViewModel.language.collectAsState()
    val scrollState = rememberScrollState()
    
    val settingsService = appViewModel.context.settingsService()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.settings_title), color = MaterialTheme.colorScheme.onSurface) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- Appearance & Language ---
            SettingsSection(stringResource(Res.string.settings_appearance), initiallyExpanded = true) {
                SettingsSwitchItem(
                    title = stringResource(Res.string.settings_dark_mode),
                    subtitle = stringResource(Res.string.settings_dark_mode_subtitle),
                    icon = Icons.Default.DarkMode,
                    checked = darkTheme,
                    onCheckedChange = { appViewModel.toggleTheme() }
                )
                
                SettingsSliderItem(
                    title = stringResource(Res.string.settings_font_scale),
                    value = fontScale,
                    onValueChange = { appViewModel.setFontScale(it) },
                    valueRange = 0.8f..1.5f,
                    icon = Icons.Default.TextFields
                )

                SettingsLanguageItem(
                    title = stringResource(Res.string.settings_language),
                    currentLang = language,
                    onLangChange = { appViewModel.setLanguage(it) }
                )
            }

            // --- Display Options (UI) ---
            SettingsSection(stringResource(Res.string.settings_display_options), initiallyExpanded = false) {
                SettingsCheckboxItem(
                    title = stringResource(Res.string.settings_ui_show_chords),
                    settingsKey = "ui.showChords",
                    defaultValue = true,
                    settingsService = settingsService
                )
                SettingsCheckboxItem(
                    title = stringResource(Res.string.settings_ui_show_lyrics),
                    settingsKey = "ui.showLyrics",
                    defaultValue = true,
                    settingsService = settingsService
                )
                SettingsCheckboxItem(
                    title = stringResource(Res.string.settings_ui_show_status_setlist),
                    settingsKey = "ui.showStatusInSetlist",
                    defaultValue = true,
                    settingsService = settingsService
                )
                SettingsCheckboxItem(
                    title = stringResource(Res.string.settings_ui_show_energy_setlist),
                    settingsKey = "ui.showEnergyInSetlist",
                    defaultValue = true,
                    settingsService = settingsService
                )
                SettingsCheckboxItem(
                    title = stringResource(Res.string.settings_ui_show_bpm_setlist),
                    settingsKey = "ui.showBpmInSetlist",
                    defaultValue = true,
                    settingsService = settingsService
                )
                SettingsCheckboxItem(
                    title = stringResource(Res.string.settings_ui_show_key_setlist),
                    settingsKey = "ui.showKeyInSetlist",
                    defaultValue = true,
                    settingsService = settingsService
                )
                SettingsCheckboxItem(
                    title = stringResource(Res.string.settings_ui_show_artist_setlist),
                    settingsKey = "ui.showArtistInSetlist",
                    defaultValue = true,
                    settingsService = settingsService
                )
            }

            // --- Report Configuration ---
            SettingsSection(stringResource(Res.string.settings_report_config), initiallyExpanded = false) {
                SettingsCheckboxItem(
                    title = stringResource(Res.string.artist),
                    settingsKey = "report.showAuthor",
                    defaultValue = true,
                    settingsService = settingsService
                )
                SettingsCheckboxItem(
                    title = stringResource(Res.string.bpm),
                    settingsKey = "report.showBpm",
                    defaultValue = true,
                    settingsService = settingsService
                )
                SettingsCheckboxItem(
                    title = stringResource(Res.string.key),
                    settingsKey = "report.showKey",
                    defaultValue = true,
                    settingsService = settingsService
                )
                SettingsCheckboxItem(
                    title = stringResource(Res.string.settings_report_date),
                    settingsKey = "report.showDate",
                    defaultValue = true,
                    settingsService = settingsService
                )
                SettingsCheckboxItem(
                    title = stringResource(Res.string.settings_report_structure),
                    settingsKey = "report.showStructure",
                    defaultValue = true,
                    settingsService = settingsService
                )
                SettingsCheckboxItem(
                    title = stringResource(Res.string.notes),
                    settingsKey = "report.showNotes",
                    defaultValue = true,
                    settingsService = settingsService
                )
            }

            // --- Data & Backup ---
            SettingsSection(stringResource(Res.string.settings_data_backup), initiallyExpanded = true) {
                SettingsActionItem(
                    title = stringResource(Res.string.settings_export_db),
                    icon = Icons.Default.FileUpload,
                    onClick = { appViewModel.setlistViewModel.backupAll(appViewModel.fileHandler) }
                )
                SettingsActionItem(
                    title = stringResource(Res.string.settings_import_db),
                    subtitle = stringResource(Res.string.settings_import_warning),
                    icon = Icons.Default.FileDownload,
                    onClick = { appViewModel.setlistViewModel.importData(appViewModel.fileHandler) }
                )
            }

            // --- About ---
            SettingsSection(stringResource(Res.string.settings_about), initiallyExpanded = true) {
                Column(Modifier.padding(12.dp)) {
                    Text(
                        "Setlist Goat",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(Res.string.settings_about_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(Res.string.settings_version, "1.0.0"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(title: String, initiallyExpanded: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = !expanded }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
        
        AnimatedVisibility(visible = expanded) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(4.dp)) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SettingsCheckboxItem(
    title: String,
    settingsKey: String,
    defaultValue: Boolean,
    settingsService: com.setlistgoat.service.SettingsService
) {
    var checked by remember { mutableStateOf(settingsService.getBoolean(settingsKey, defaultValue)) }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { 
                checked = !checked
                settingsService.saveBoolean(settingsKey, checked)
            }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Checkbox(
            checked = checked,
            onCheckedChange = {
                checked = it
                settingsService.saveBoolean(settingsKey, it)
            }
        )
    }
}

@Composable
private fun SettingsSwitchItem(title: String, subtitle: String, icon: ImageVector, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsSliderItem(title: String, value: Float, onValueChange: (Float) -> Unit, valueRange: ClosedFloatingPointRange<Float>, icon: ImageVector) {
    Column(Modifier.fillMaxWidth().padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 16.dp))
            Spacer(Modifier.weight(1f))
            Text("%.1f".format(value), fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = valueRange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsLanguageItem(title: String, currentLang: String, onLangChange: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val languages = listOf(
        Triple("en", "English", "🇺🇸"), 
        Triple("de", "Deutsch", "🇩🇪"),
        Triple("ru", "Русский", "🇷🇺")
    )

    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.Language, null, tint = MaterialTheme.colorScheme.primary)
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 16.dp).weight(1f))
        
        Box {
            Surface(
                onClick = { expanded = true },
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                shape = MaterialTheme.shapes.small,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val current = languages.find { it.first == currentLang }
                    Text(
                        "${current?.third ?: ""} ${current?.second ?: currentLang}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(Icons.Default.ArrowDropDown, null, modifier = Modifier.padding(start = 4.dp))
                }
            }
            
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                languages.forEach { (code, name, flag) ->
                    DropdownMenuItem(
                        text = { Text("$flag $name") },
                        onClick = { onLangChange(code); expanded = false },
                        trailingIcon = { if (currentLang == code) Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsActionItem(title: String, subtitle: String? = null, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
                }
            }
            Icon(Icons.Default.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f))
        }
    }
}

private fun String.format(vararg args: Any?) = this
