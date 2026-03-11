package com.bandassistant.ui.screens.songs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
    
    // Для автозаполнения артиста
    var showArtistDropdown by remember { mutableStateOf(false) }
    val filteredArtists = form.allArtists.filter { it.contains(form.artist, ignoreCase = true) && it != form.artist }

    // Контроль навигации после сохранения
    LaunchedEffect(form.isSaved, form.navigateToStructure, form.navigateToNew) {
        if (form.isSaved) onBack()
        form.navigateToStructure?.let { id -> onNavigateToStructure(id) }
    }

    if (showAddVariantDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddVariantDialog = false },
            title = { Text("New Variant Name") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g. Acoustic, Radio Edit") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.addVariant(name); showAddVariantDialog = false },
                    enabled = name.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showAddVariantDialog = false }) { Text("Cancel") }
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
            },
            onMagicParse = { text ->
                // В этой версии Magic Parse просто возвращает распарсенные секции через ViewModel
                // Но нам нужно передать их во ViewModel варианта
            },
            viewModel = viewModel
        )
    }

    form.duplicateWarning?.let { warning ->
        AlertDialog(
            onDismissRequest = { viewModel.onTitleChanged(form.title) },
            title = { Text("Duplicate Song") },
            text = { Text(warning.message) },
            confirmButton = {
                if (warning.canCreateVariant) {
                    Button(onClick = { viewModel.createVariantFromDuplicate() }) {
                        Text("Create as Variant")
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.onTitleChanged(form.title) }) {
                    Text("Close")
                }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(if (songId == null || songId == 0L) "New Song" else "Edit Song", color = MaterialTheme.colorScheme.onSurface) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onSurface)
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
                            Text("SAVE & NEW", fontSize = 12.sp)
                        }
                    }
                    
                    OutlinedButton(
                        onClick = { viewModel.save(SongEditorViewModel.SaveAction.STRUCTURE) },
                        modifier = Modifier.weight(1f),
                        enabled = form.isValid && !form.isLoading
                    ) {
                        Text("TO SECTIONS", fontSize = 12.sp)
                    }

                    Button(
                        onClick = { viewModel.save(SongEditorViewModel.SaveAction.EXIT) },
                        modifier = Modifier.weight(1.2f),
                        enabled = form.isValid && !form.isLoading
                    ) {
                        if (form.isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        } else {
                            Text("SAVE & EXIT", fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                        label = { Text("Song Title*") },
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
                                label = { Text("Artist / Composer") },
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
                                "Set as default / Use for next songs", 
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
                            label = { Text("BPM") },
                            modifier = Modifier.weight(1f)
                        )
                        
                        KeySelector(
                            value = form.key,
                            onValueChange = viewModel::onKeyChanged,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Column {
                        OutlinedTextField(
                            value = form.notes,
                            onValueChange = viewModel::onNotesChanged,
                            label = { Text("General Notes / Lyrics for Magic Parse") },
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
                                    Text("CLEAR PARSED", color = MaterialTheme.colorScheme.error)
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
                                Text("MAGIC PARSE")
                            }
                        }
                        
                        if (form.parsedSections.isNotEmpty()) {
                            Text(
                                "Sections detected: ${form.parsedSections.size}. They will be added to the song structure upon saving.",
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
                                "SONG VARIANTS", 
                                style = MaterialTheme.typography.labelLarge, 
                                color = MaterialTheme.colorScheme.primary,
                                letterSpacing = 1.sp
                            )
                            TextButton(onClick = { showAddVariantDialog = true }) {
                                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("ADD VARIANT")
                            }
                        }
                    }

                    if (form.variants.isEmpty()) {
                        item {
                            Text(
                                "No variants created yet. Add variants for different keys or tempos.",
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
                                onDelete = { appViewModel.songLibraryViewModel.deleteVariant(variant.id(), songId) },
                                onMakeMain = { appViewModel.songLibraryViewModel.promoteVariantToMain(variant) }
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
            label = { Text("Key") },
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
            Text("Major Keys", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp), color = MaterialTheme.colorScheme.primary)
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
            Text("Minor Keys", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(8.dp), color = MaterialTheme.colorScheme.secondary)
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
                text = { Text("Clear", color = MaterialTheme.colorScheme.error) },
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
                }
            }
            
            IconButton(onClick = onMakeMain) {
                Icon(Icons.Default.StarBorder, "Make Main", tint = MaterialTheme.colorScheme.primary)
            }
            
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VariantEditDialog(
    variant: SongVariant,
    onDismiss: () -> Unit,
    onSave: (SongVariant) -> Unit,
    onMagicParse: (String) -> Unit,
    viewModel: SongEditorViewModel
) {
    var name by remember { mutableStateOf(variant.name()) }
    var bpm by remember { mutableStateOf(variant.bpmOverride()?.toString() ?: "") }
    var key by remember { mutableStateOf(variant.keyOverride() ?: "") }
    var notes by remember { mutableStateOf(variant.notes() ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Variant") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Variant Name") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = bpm, onValueChange = { bpm = it }, label = { Text("BPM Override") }, modifier = Modifier.weight(1f))
                    
                    Box(modifier = Modifier.weight(1f)) {
                        var expanded by remember { mutableStateOf(false) }
                        OutlinedTextField(
                            value = key,
                            onValueChange = { key = it },
                            label = { Text("Key") },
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
                
                Column {
                    OutlinedTextField(
                        value = notes, 
                        onValueChange = { notes = it }, 
                        label = { Text("Variant Notes / Lyrics") }, 
                        modifier = Modifier.fillMaxWidth(), 
                        minLines = 3
                    )
                    
                    Button(
                        onClick = { 
                            // Мы не можем легко вызвать Magic Parse для варианта в текущей структуре БД без сохранения самого варианта.
                            // Но мы можем пометить, что при сохранении нужно распарсить эти заметки.
                            // Для простоты пока добавим кнопку, которая просто уведомляет
                        },
                        modifier = Modifier.align(Alignment.End).padding(top = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Text("MAGIC PARSE (Experimental)", fontSize = 10.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(variant.withBpmOverride(bpm.toIntOrNull()).withKeyOverride(key.ifBlank { null }).withNotes(notes.ifBlank { null }))
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
