package com.setlistgoat.ui.screens.songs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.setlistgoat.domain.SongVariant
import com.setlistgoat.viewmodel.AppViewModel
import com.setlistgoat.viewmodel.SongEditorViewModel
import org.jetbrains.compose.resources.stringResource
import setlistgoat.composeapp.generated.resources.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongEditorScreen(
    songId: Long?,
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onNavigateToStructure: (Long) -> Unit
) {
    val viewModel = remember(songId) { appViewModel.songEditorViewModel(songId) }
    val state by viewModel.form.collectAsState()
    val scrollState = rememberScrollState()

    var showAddVariantDialog by remember { mutableStateOf(false) }
    var showKeyDialog by remember { mutableStateOf(false) }

    // Navigation triggers
    LaunchedEffect(state.isSaved) {
        if (state.isSaved) onBack()
    }
    LaunchedEffect(state.navigateToStructure) {
        state.navigateToStructure?.let { onNavigateToStructure(it) }
    }

    if (showKeyDialog) {
        KeySelectionDialog(
            currentKey = state.key,
            onKeySelected = { viewModel.onKeyChanged(it); showKeyDialog = false },
            onDismiss = { showKeyDialog = false }
        )
    }

    if (showAddVariantDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddVariantDialog = false },
            title = { Text(stringResource(Res.string.variant_new_name_title)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(Res.string.variant_name_label)) },
                    placeholder = { Text(stringResource(Res.string.variant_name_placeholder)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = { viewModel.addVariant(newName); showAddVariantDialog = false },
                    enabled = newName.isNotBlank()
                ) { Text(stringResource(Res.string.action_create)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddVariantDialog = false }) { Text(stringResource(Res.string.action_cancel)) }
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
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.action_back))
                    }
                },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Title & Artist
            OutlinedTextField(
                value = state.title,
                onValueChange = { viewModel.onTitleChanged(it) },
                label = { Text(stringResource(Res.string.song_title_required)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                isError = state.title.isBlank()
            )

            OutlinedTextField(
                value = state.artist,
                onValueChange = { viewModel.onArtistChanged(it) },
                label = { Text(stringResource(Res.string.artist)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                trailingIcon = {
                    Checkbox(
                        checked = state.useAsDefaultArtist,
                        onCheckedChange = { viewModel.onDefaultArtistToggled(it) }
                    )
                }
            )

            // BPM & Key
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = state.bpm,
                    onValueChange = { if (it.isEmpty() || it.toIntOrNull() != null) viewModel.onBpmChanged(it) },
                    label = { Text(stringResource(Res.string.bpm)) },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )

                // Оборачиваем в Box, чтобы matchParentSize работал корректно
                Box(modifier = Modifier.weight(1f)) {
                    OutlinedTextField(
                        value = state.key,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(Res.string.key)) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = false,
                        colors = OutlinedTextFieldDefaults.colors(
                            disabledTextColor = MaterialTheme.colorScheme.onSurface,
                            disabledBorderColor = MaterialTheme.colorScheme.outline,
                            disabledLabelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Box(Modifier.matchParentSize().clickable { showKeyDialog = true }) 
                }
            }
            
            // Energy Level
            Column {
                Text(stringResource(Res.string.sort_energy) + ": ${state.energyLevel}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Slider(
                    value = state.energyLevel.toFloat(),
                    onValueChange = { viewModel.onEnergyLevelChanged(it.toInt()) },
                    valueRange = 1f..10f,
                    steps = 8
                )
            }

            // Status Selector (Translated)
            StatusSelector(
                currentStatus = state.status,
                onStatusSelected = { viewModel.onStatusChanged(it) }
            )

            // Magic Parse Area / Notes
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            ) {
                Column(Modifier.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoFixHigh, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.editor_magic_parse), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = state.notes,
                        onValueChange = { viewModel.onNotesChanged(it) },
                        placeholder = { Text(stringResource(Res.string.editor_notes_placeholder)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp),
                        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Color.Transparent)
                    )
                    
                    if (state.parsedSections.isNotEmpty()) {
                        Text(
                            stringResource(Res.string.editor_sections_detected, state.parsedSections.size),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF4CAF50),
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (state.notes.isNotBlank()) {
                            TextButton(onClick = { viewModel.onNotesChanged(""); viewModel.clearParsedSections() }) { 
                                Text(stringResource(Res.string.editor_clear_parsed)) 
                            }
                            Button(onClick = { viewModel.parseLyrics() }) { 
                                Text(stringResource(Res.string.editor_magic_parse)) 
                            }
                        }
                    }
                }
            }

            // Variants Section
            if (songId != null && songId > 0) {
                HorizontalDivider(Modifier.padding(vertical = 8.dp))
                Text(stringResource(Res.string.editor_song_variants_caps), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                
                if (state.variants.isEmpty()) {
                    Text(stringResource(Res.string.editor_no_variants), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                }

                state.variants.forEach { variant ->
                    VariantEditorItem(
                        variant = variant,
                        onEdit = { onNavigateToStructure(variant.id()) },
                        onDelete = { viewModel.deleteVariant(variant.id()) }
                    )
                }

                Button(
                    onClick = { showAddVariantDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(Icons.Default.Add, null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.editor_add_variant))
                }
            }

            Spacer(Modifier.height(24.dp))

            // Action Buttons
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { viewModel.save(SongEditorViewModel.SaveAction.EXIT) },
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(Res.string.editor_save_exit)) }

                Button(
                    onClick = { viewModel.save(SongEditorViewModel.SaveAction.STRUCTURE) },
                    modifier = Modifier.weight(1f),
                    enabled = state.title.isNotBlank()
                ) { Text(stringResource(Res.string.editor_to_sections)) }
            }
        }
    }
}

@Composable
private fun StatusSelector(currentStatus: String, onStatusSelected: (String) -> Unit) {
    val statuses = listOf(
        "READY" to (Res.string.status_ready to Color(0xFF4CAF50)),
        "REHEARSAL" to (Res.string.status_rehearsal to Color(0xFFFFC107)),
        "DRAFT" to (Res.string.status_draft to Color(0xFFF44336))
    )

    Column {
        Text("Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            statuses.forEach { (key, data) ->
                val (res, color) = data
                val selected = currentStatus == key
                FilterChip(
                    selected = selected,
                    onClick = { onStatusSelected(key) },
                    label = { Text(stringResource(res)) },
                    leadingIcon = { Box(Modifier.size(8.dp).background(color, CircleShape).clip(CircleShape)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = color.copy(alpha = 0.2f),
                        selectedLabelColor = color
                    )
                )
            }
        }
    }
}

@Composable
private fun KeySelectionDialog(currentKey: String, onKeySelected: (String) -> Unit, onDismiss: () -> Unit) {
    val majorKeys = listOf("C", "C#", "D", "Eb", "E", "F", "F#", "G", "Ab", "A", "Bb", "B")
    val minorKeys = majorKeys.map { "$it m" }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.key)) },
        text = {
            Column(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth()) {
                    // Major column
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(Res.string.key_major_label), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        majorKeys.forEach { k ->
                            KeyButton(k, k == currentKey) { onKeySelected(k) }
                        }
                    }
                    // Minor column
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(Res.string.key_minor_label), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        minorKeys.forEach { k ->
                            KeyButton(k, k == currentKey) { onKeySelected(k) }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = { onKeySelected("") }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(stringResource(Res.string.key_clear).uppercase())
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_close)) } }
    )
}

@Composable
private fun KeyButton(label: String, isSelected: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp, horizontal = 4.dp).height(36.dp).clickable { onClick() },
        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
        shape = MaterialTheme.shapes.small,
        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun VariantEditorItem(variant: SongVariant, onEdit: () -> Unit, onDelete: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(variant.name(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    variant.bpmOverride()?.let { Text("$it BPM", style = MaterialTheme.typography.labelSmall) }
                    variant.keyOverride()?.let { Text(it, style = MaterialTheme.typography.labelSmall) }
                }
            }
            IconButton(onClick = onEdit) { Icon(Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.primary) }
            IconButton(onClick = onDelete) { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.5f)) }
        }
    }
}
