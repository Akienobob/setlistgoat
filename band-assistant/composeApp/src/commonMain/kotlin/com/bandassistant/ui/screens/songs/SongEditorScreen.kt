package com.bandassistant.ui.screens.songs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupProperties
import com.bandassistant.domain.SongVariant
import com.bandassistant.viewmodel.AppViewModel
import com.bandassistant.viewmodel.SongEditorViewModel
import org.jetbrains.compose.resources.stringResource
import bandassistant.composeapp.generated.resources.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongEditorScreen(
    songId: Long?,
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onNavigateToStructure: (Long) -> Unit
) {
    val viewModel = remember(songId) { appViewModel.songEditorViewModel(songId) }
    val form by viewModel.form.collectAsState()

    var showAddVariantDialog by remember { mutableStateOf(false) }
    var editingVariant by remember { mutableStateOf<SongVariant?>(null) }
    
    var showArtistDropdown by remember { mutableStateOf(false) }
    val filteredArtists = form.allArtists.filter { it.contains(form.artist, ignoreCase = true) && it != form.artist }

    LaunchedEffect(form.isSaved, form.navigateToStructure, form.navigateToNew) {
        if (form.isSaved) onBack()
        form.navigateToStructure?.let { id -> onNavigateToStructure(id) }
    }

    if (showAddVariantDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddVariantDialog = false },
            title = { Text(stringResource(Res.string.variant_new_name_title)) },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text(stringResource(Res.string.variant_name_placeholder)) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.addVariant(name); showAddVariantDialog = false },
                    enabled = name.isNotBlank()
                ) { Text(stringResource(Res.string.action_create)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddVariantDialog = false }) { Text(stringResource(Res.string.action_cancel)) }
            }
        )
    }

    if (editingVariant != null) {
        VariantEditDialog(
            variant = editingVariant!!,
            onDismiss = { editingVariant = null },
            onSave = { updated -> 
                viewModel.updateVariant(updated)
                editingVariant = null
            }
        )
    }

    form.duplicateWarning?.let { warning ->
        AlertDialog(
            onDismissRequest = { viewModel.onTitleChanged(form.title) },
            title = { Text(stringResource(Res.string.editor_duplicate_title)) },
            text = { Text(warning.message) },
            confirmButton = {
                if (warning.canCreateVariant) {
                    Button(onClick = { viewModel.createVariantFromDuplicate() }) {
                        Text(stringResource(Res.string.editor_create_as_variant))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onTitleChanged(form.title) }) {
                    Text(stringResource(Res.string.action_close))
                }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        if (songId == null || songId == 0L) stringResource(Res.string.editor_new_song) 
                        else stringResource(Res.string.editor_edit_song), 
                        color = MaterialTheme.colorScheme.onSurface
                    ) 
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.action_back), tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                tonalElevation = 4.dp,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (songId == null || songId <= 0) {
                        OutlinedButton(
                            onClick = { viewModel.save(SongEditorViewModel.SaveAction.NEW) },
                            modifier = Modifier.weight(1f),
                            enabled = form.isValid && !form.isLoading
                        ) {
                            Text(stringResource(Res.string.editor_save_new), fontSize = 11.sp)
                        }
                    }
                    
                    OutlinedButton(
                        onClick = { viewModel.save(SongEditorViewModel.SaveAction.STRUCTURE) },
                        modifier = Modifier.weight(1f),
                        enabled = form.isValid && !form.isLoading
                    ) {
                        Text(stringResource(Res.string.editor_to_sections), fontSize = 11.sp)
                    }

                    Button(
                        onClick = { viewModel.save(SongEditorViewModel.SaveAction.EXIT) },
                        modifier = Modifier.weight(1.2f),
                        enabled = form.isValid && !form.isLoading
                    ) {
                        if (form.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(Res.string.editor_save_exit), fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().widthIn(max = 800.dp).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    if (form.error != null) {
                        Text(text = form.error!!, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(bottom = 8.dp))
                    }
                    
                    OutlinedTextField(
                        value = form.title,
                        onValueChange = viewModel::onTitleChanged,
                        label = { Text(stringResource(Res.string.song_title_required)) },
                        modifier = Modifier.fillMaxWidth(),
                        isError = form.error != null && form.title.isBlank()
                    )
                }

                item {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box {
                            OutlinedTextField(
                                value = form.artist,
                                onValueChange = { 
                                    viewModel.onArtistChanged(it)
                                    showArtistDropdown = true
                                },
                                label = { Text(stringResource(Res.string.artist)) },
                                modifier = Modifier.fillMaxWidth(),
                                trailingIcon = {
                                    IconButton(onClick = { showArtistDropdown = !showArtistDropdown }) {
                                        Icon(if (showArtistDropdown) Icons.Default.ArrowDropUp else Icons.Default.ArrowDropDown, null)
                                    }
                                }
                            )
                            
                            if (showArtistDropdown && filteredArtists.isNotEmpty()) {
                                DropdownMenu(
                                    expanded = true,
                                    onDismissRequest = { showArtistDropdown = false },
                                    properties = PopupProperties(focusable = false),
                                    modifier = Modifier.fillMaxWidth(0.9f)
                                ) {
                                    filteredArtists.take(5).forEach { artist ->
                                        DropdownMenuItem(
                                            text = { Text(artist) },
                                            onClick = {
                                                viewModel.onArtistChanged(artist)
                                                showArtistDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp).clickable { viewModel.onDefaultArtistToggled(!form.useAsDefaultArtist) }
                        ) {
                            Checkbox(
                                checked = form.useAsDefaultArtist,
                                onCheckedChange = { viewModel.onDefaultArtistToggled(it) },
                                colors = CheckboxDefaults.colors(checkmarkColor = Color.White)
                            )
                            Text(
                                stringResource(Res.string.editor_set_default_artist), 
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        OutlinedTextField(
                            value = form.bpm,
                            onValueChange = viewModel::onBpmChanged,
                            label = { Text(stringResource(Res.string.bpm)) },
                            modifier = Modifier.weight(1f)
                        )
                        
                        KeySelector(
                            value = form.key,
                            onValueChange = viewModel::onKeyChanged,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // --- SMART DATA SECTION ---
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
                    ) {
                        Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                            Text(
                                "SMART PARAMETERS", 
                                style = MaterialTheme.typography.labelSmall, 
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 12.dp)
                            )

                            // Status Selection
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatusChip("READY", Color(0xFF4CAF50), form.status == "READY") { viewModel.onStatusChanged("READY") }
                                StatusChip("REHEARSAL", Color(0xFFFFC107), form.status == "REHEARSAL") { viewModel.onStatusChanged("REHEARSAL") }
                                StatusChip("DRAFT", Color(0xFFF44336), form.status == "DRAFT") { viewModel.onStatusChanged("DRAFT") }
                            }

                            Spacer(Modifier.height(20.dp))

                            // Energy Slider
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Bolt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Drive/Energy: ${form.energyLevel}", style = MaterialTheme.typography.bodyMedium)
                            }
                            Slider(
                                value = form.energyLevel.toFloat(),
                                onValueChange = { viewModel.onEnergyLevelChanged(it.toInt()) },
                                valueRange = 1f..10f,
                                steps = 8
                            )

                            Spacer(Modifier.height(8.dp))

                            // Duration Input
                            OutlinedTextField(
                                value = form.duration,
                                onValueChange = viewModel::onDurationChanged,
                                label = { Text("Duration (MM:SS)") },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text("3:30") },
                                leadingIcon = { Icon(Icons.Default.Timer, null) },
                                trailingIcon = {
                                    TooltipBox(
                                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                        tooltip = { PlainTooltip { Text("Magic Calculate Duration") } },
                                        state = rememberTooltipState()
                                    ) {
                                        IconButton(onClick = { /* TODO: Trigger Calculate */ }) {
                                            Icon(Icons.Default.AutoFixHigh, "Magic Calc", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                item {
                    Column {
                        OutlinedTextField(
                            value = form.notes,
                            onValueChange = viewModel::onNotesChanged,
                            label = { Text(stringResource(Res.string.editor_notes_placeholder)) },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 5
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (form.parsedSections.isNotEmpty()) {
                                TextButton(onClick = viewModel::clearParsedSections) {
                                    Text(stringResource(Res.string.editor_clear_parsed), color = MaterialTheme.colorScheme.error)
                                }
                                Spacer(Modifier.width(8.dp))
                            }
                            
                            Button(
                                onClick = viewModel::parseLyrics,
                                enabled = form.notes.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(Res.string.editor_magic_parse))
                            }
                        }
                        
                        if (form.parsedSections.isNotEmpty()) {
                            Text(
                                stringResource(Res.string.editor_sections_detected, form.parsedSections.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }

                if (songId != null && songId > 0) {
                    item {
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                stringResource(Res.string.editor_song_variants_caps), 
                                style = MaterialTheme.typography.labelLarge, 
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.sp
                            )
                            TextButton(onClick = { showAddVariantDialog = true }) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(stringResource(Res.string.editor_add_variant))
                            }
                        }
                    }

                    if (form.variants.isEmpty()) {
                        item {
                            Text(
                                stringResource(Res.string.editor_no_variants),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    } else {
                        items(form.variants, key = { it.id() }) { variant ->
                            VariantCard(
                                variant = variant,
                                onEdit = { editingVariant = variant },
                                onDelete = { viewModel.deleteVariant(variant.id()) },
                                onMakeMain = { viewModel.promoteVariantToMain(variant) }
                            )
                        }
                    }
                }
                
                item { Spacer(Modifier.height(32.dp)) }
            }
        }
    }
}

@Composable
private fun StatusChip(
    label: String,
    baseColor: Color,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isSelected) baseColor else Color.Transparent,
        border = if (isSelected) null else BorderStroke(1.dp, baseColor.copy(alpha = 0.5f)),
        modifier = Modifier.height(32.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(if (isSelected) Color.White else baseColor, CircleShape)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) Color.White else baseColor
            )
        }
    }
}

@Composable
private fun KeySelector(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    val majorKeys = listOf("C", "C#", "Db", "D", "D#", "Eb", "E", "F", "F#", "Gb", "G", "G#", "Ab", "A", "A#", "Bb", "B")
    val minorKeys = listOf("Am", "A#m", "Bbm", "Bm", "Cm", "C#m", "Dbm", "Dm", "D#m", "Ebm", "Em", "Fm", "F#m", "Gbm", "Gm", "G#m", "Abm")

    Box(modifier = modifier) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(stringResource(Res.string.key)) },
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                IconButton(onClick = { expanded = true }) {
                    Icon(Icons.Default.ArrowDropDown, null)
                }
            }
        )
        
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 400.dp)
        ) {
            Text(stringResource(Res.string.key_major_label), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp), color = MaterialTheme.colorScheme.primary)
            majorKeys.chunked(3).forEach { row ->
                Row {
                    row.forEach { key ->
                        DropdownMenuItem(
                            text = { Text(key) },
                            onClick = { onValueChange(key); expanded = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            
            HorizontalDivider()
            Text(stringResource(Res.string.key_minor_label), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp), color = MaterialTheme.colorScheme.secondary)
            minorKeys.chunked(3).forEach { row ->
                Row {
                    row.forEach { key ->
                        DropdownMenuItem(
                            text = { Text(key) },
                            onClick = { onValueChange(key); expanded = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.key_clear), color = MaterialTheme.colorScheme.error) },
                onClick = { onValueChange(""); expanded = false }
            )
        }
    }
}

@Composable
private fun VariantCard(
    variant: SongVariant,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMakeMain: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        onClick = onEdit,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(variant.name(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (variant.bpmOverride() != null) Badge { Text("${variant.bpmOverride()} BPM") }
                    if (variant.keyOverride() != null) Badge { Text(variant.keyOverride()!!) }
                    if (variant.durationSeconds() != null) {
                        val m = variant.durationSeconds()!! / 60
                        val s = variant.durationSeconds()!! % 60
                        Badge(containerColor = MaterialTheme.colorScheme.secondaryContainer) { 
                            Text("${m}:${s.toString().padStart(2, '0')}") 
                        }
                    }
                }
            }
            
            IconButton(onClick = onMakeMain) {
                Icon(Icons.Default.StarBorder, stringResource(Res.string.variant_make_main), tint = MaterialTheme.colorScheme.primary)
            }
            
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, stringResource(Res.string.action_delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
private fun VariantEditDialog(
    variant: SongVariant,
    onDismiss: () -> Unit,
    onSave: (SongVariant) -> Unit
) {
    var name by remember { mutableStateOf(variant.name()) }
    var bpm by remember { mutableStateOf(variant.bpmOverride()?.toString() ?: "") }
    var key by remember { mutableStateOf(variant.keyOverride() ?: "") }
    var notes by remember { mutableStateOf(variant.notes() ?: "") }
    var duration by remember {
        val m = (variant.durationSeconds() ?: 0) / 60
        val s = (variant.durationSeconds() ?: 0) % 60
        mutableStateOf(if (variant.durationSeconds() != null) "${m}:${s.toString().padStart(2, '0')}" else "")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.variant_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(Res.string.variant_name_label)) }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bpm, onValueChange = { bpm = it }, label = { Text(stringResource(Res.string.variant_bpm_override)) }, modifier = Modifier.weight(1f))
                    
                    Box(modifier = Modifier.weight(1f)) {
                        var expanded by remember { mutableStateOf(false) }
                        OutlinedTextField(
                            value = key,
                            onValueChange = { key = it },
                            label = { Text(stringResource(Res.string.key)) },
                            trailingIcon = { IconButton(onClick = { expanded = true }) { Icon(Icons.Default.ArrowDropDown, null) } },
                            readOnly = true
                        )
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            val allKeys = listOf("C", "C#", "Db", "D", "D#", "Eb", "E", "F", "F#", "Gb", "G", "G#", "Ab", "A", "A#", "Bb", "B") +
                                         listOf("Am", "A#m", "Bbm", "Bm", "Cm", "C#m", "Dbm", "Dm", "D#m", "Ebm", "Em", "Fm", "F#m", "Gbm", "Gm", "G#m", "Abm")
                            allKeys.forEach { k ->
                                DropdownMenuItem(text = { Text(k) }, onClick = { key = k; expanded = false })
                            }
                        }
                    }
                }
                
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it.filter { c -> c.isDigit() || c == ':' } },
                    label = { Text("Duration (MM:SS)") },
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { Icon(Icons.Default.Timer, null) }
                )
                
                Column {
                    OutlinedTextField(
                        value = notes, 
                        onValueChange = { notes = it }, 
                        label = { Text(stringResource(Res.string.variant_notes_lyrics)) }, 
                        modifier = Modifier.fillMaxWidth(), 
                        minLines = 3
                    )
                    
                    Button(
                        onClick = { },
                        modifier = Modifier.align(Alignment.End).padding(top = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text(stringResource(Res.string.variant_magic_parse_exp), fontSize = 10.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val durSec = try {
                    val parts = duration.split(":")
                    if (parts.size == 2) parts[0].toInt() * 60 + parts[1].toInt() else duration.toIntOrNull()
                } catch (e: Exception) { null }
                
                onSave(variant.withBpmOverride(bpm.toIntOrNull())
                    .withKeyOverride(key.ifBlank { null })
                    .withNotes(notes.ifBlank { null })
                    .withDuration(durSec))
            }) { Text(stringResource(Res.string.action_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) }
        }
    )
}
