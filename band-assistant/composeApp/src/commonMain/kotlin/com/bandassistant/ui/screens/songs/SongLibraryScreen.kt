package com.bandassistant.ui.screens.songs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bandassistant.domain.SongVariant
import com.bandassistant.viewmodel.AppViewModel
import com.bandassistant.viewmodel.SongLibraryViewModel
import org.jetbrains.compose.resources.stringResource
import bandassistant.composeapp.generated.resources.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongLibraryScreen(
    viewModel: SongLibraryViewModel,
    appViewModel: AppViewModel
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.song_library_title), color = MaterialTheme.colorScheme.onSurface) },
                actions = {
                    TextButton(
                        onClick = { appViewModel.navigate(AppViewModel.Screen.SongEditor(0)) },
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Text(stringResource(Res.string.action_add_song_caps), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 800.dp)) {

                val searchQuery = (state as? SongLibraryViewModel.State.Success)?.searchQuery ?: ""
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = viewModel::onSearchQueryChanged,
                    placeholder = { Text(stringResource(Res.string.search_placeholder)) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    singleLine = true
                )

                when (val s = state) {
                    is SongLibraryViewModel.State.Loading ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }

                    is SongLibraryViewModel.State.Error ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { 
                            Text(stringResource(Res.string.error_prefix, s.message), color = MaterialTheme.colorScheme.error) 
                        }

                    is SongLibraryViewModel.State.Success -> {
                        if (s.items.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { 
                                Text(stringResource(Res.string.empty_songs_message)) 
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(s.items, key = { it.song.id() }) { item ->
                                    SongItem(
                                        item = item,
                                        onToggleExpanded = { viewModel.toggleExpanded(item.song.id()) },
                                        onEdit = { appViewModel.navigate(AppViewModel.Screen.SongEditor(item.song.id())) },
                                        onStructure = { variantId -> 
                                            appViewModel.navigate(AppViewModel.Screen.StructureEditor(item.song.id(), variantId)) 
                                        },
                                        onDelete = { viewModel.deleteSong(item.song.id()) },
                                        onShareReport = { appViewModel.setlistViewModel.shareSongReport(item.song.id(), appViewModel.fileHandler) },
                                        onSaveReport = { appViewModel.setlistViewModel.saveSongReport(item.song.id(), appViewModel.fileHandler) },
                                        onPrintReport = { appViewModel.setlistViewModel.printSongReport(item.song.id(), appViewModel.fileHandler) },
                                        onCopyReport = { appViewModel.setlistViewModel.copySongReportToClipboard(item.song.id(), appViewModel.fileHandler) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongItem(
    item: SongLibraryViewModel.SongWithVariants,
    onToggleExpanded: () -> Unit,
    onEdit: () -> Unit,
    onStructure: (Long?) -> Unit,
    onDelete: () -> Unit,
    onShareReport: () -> Unit,
    onSaveReport: () -> Unit,
    onPrintReport: () -> Unit,
    onCopyReport: () -> Unit
) {
    val song = item.song
    val showLayersIcon = item.variants.size > 1 || (item.variants.size == 1 && item.variants[0].name() != "Original")
    
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showShareMenu by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(Res.string.delete_song_title)) },
            text = { Text(stringResource(Res.string.delete_song_confirmation, song.title())) },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDelete() }) {
                    Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(Res.string.action_cancel)) } }
        )
    }

    Column {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(song.id()) {
                    detectTapGestures(
                        onTap = { onEdit() },
                        onDoubleTap = { onStructure(null) }
                    )
                },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(song.title(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (showLayersIcon) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Default.Layers, 
                                stringResource(Res.string.variants_label), 
                                modifier = Modifier
                                    .size(20.dp)
                                    .clickable { onToggleExpanded() }, 
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    song.artist()?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)) }
                    
                    Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        song.bpm()?.let { SongChip("$it BPM") }
                        song.key()?.let { SongChip(it) }
                    }

                    if (!song.notes().isNullOrBlank()) {
                        Text(
                            text = song.notes()!!,
                            style = MaterialTheme.typography.bodySmall,
                            fontStyle = FontStyle.Italic,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Row {
                    Box {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_share_export)) } },
                            state = rememberTooltipState()
                        ) {
                            IconButton(onClick = { showShareMenu = true }) {
                                Icon(Icons.Default.Share, stringResource(Res.string.tooltip_share_export), tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        DropdownMenu(expanded = showShareMenu, onDismissRequest = { showShareMenu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(Res.string.report_copy)) }, onClick = { onCopyReport(); showShareMenu = false })
                            DropdownMenuItem(text = { Text(stringResource(Res.string.report_share)) }, onClick = { onShareReport(); showShareMenu = false })
                            DropdownMenuItem(text = { Text(stringResource(Res.string.report_print)) }, onClick = { onPrintReport(); showShareMenu = false })
                            DropdownMenuItem(text = { Text(stringResource(Res.string.report_save)) }, onClick = { onSaveReport(); showShareMenu = false })
                        }
                    }
                    
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_structure_cues)) } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = { onStructure(null) }) {
                            Icon(Icons.Default.Notes, stringResource(Res.string.tooltip_structure_cues), tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_edit_song)) } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = onEdit) { 
                            Icon(Icons.Default.Edit, stringResource(Res.string.tooltip_edit_song), tint = MaterialTheme.colorScheme.primary) 
                        }
                    }

                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_delete_song)) } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = { showDeleteDialog = true }) { 
                            Icon(Icons.Default.Delete, stringResource(Res.string.tooltip_delete_song), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = item.isExpanded && showLayersIcon) {
            Column(modifier = Modifier.padding(start = 32.dp, top = 4.dp, end = 16.dp)) {
                item.variants.forEach { variant ->
                    VariantRow(
                        variant = variant,
                        onClick = { onStructure(variant.id()) }
                    )
                }
            }
        }
    }
}

@Composable
private fun VariantRow(variant: SongVariant, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp).clickable { onClick() },
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.SubdirectoryArrowRight, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
            Spacer(Modifier.width(8.dp))
            Text(variant.name(), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            
            if (variant.bpmOverride() != null) SongChip("${variant.bpmOverride()} BPM")
            Spacer(Modifier.width(4.dp))
            if (variant.keyOverride() != null) SongChip(variant.keyOverride()!!)
        }
    }
}

@Composable
private fun SongChip(label: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    ) {
        Text(label, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
    }
}
