package com.setlistgoat.ui.screens.songs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAddCheck
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.setlistgoat.viewmodel.AppViewModel
import com.setlistgoat.viewmodel.SongLibraryViewModel
import org.jetbrains.compose.resources.stringResource
import setlistgoat.composeapp.generated.resources.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongLibraryScreen(
    viewModel: SongLibraryViewModel,
    appViewModel: AppViewModel
) {
    val state by viewModel.state.collectAsState()
    val successState = state as? SongLibraryViewModel.State.Success
    val isSelectionMode = successState?.isSelectionMode ?: false
    val selectedCount = successState?.selectedIds?.size ?: 0
    val totalCount = successState?.items?.size ?: 0
    val isAllSelected = selectedCount == totalCount && totalCount > 0

    var showSortMenu by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { 
                    if (isSelectionMode) {
                        Text(stringResource(Res.string.selection_count, selectedCount), color = MaterialTheme.colorScheme.onSurface)
                    } else {
                        Text(stringResource(Res.string.song_library_title), color = MaterialTheme.colorScheme.onSurface)
                    }
                },
                navigationIcon = {
                    if (isSelectionMode) {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_cancel_selection)) } },
                            state = rememberTooltipState()
                        ) {
                            IconButton(onClick = viewModel::exitSelectionMode) {
                                Icon(Icons.Default.Close, stringResource(Res.string.tooltip_cancel_selection))
                            }
                        }
                    }
                },
                actions = {
                    if (isSelectionMode) {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(stringResource(if (isAllSelected) Res.string.tooltip_deselect_all else Res.string.tooltip_select_all)) } },
                            state = rememberTooltipState()
                        ) {
                            TextButton(onClick = { if (isAllSelected) viewModel.clearSelection() else viewModel.selectAll() }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(if (isAllSelected) Icons.Default.Deselect else Icons.Default.SelectAll, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(stringResource(if (isAllSelected) Res.string.action_clear_caps else Res.string.action_select_all_caps), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Box {
                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_select_multiple)) } },
                                state = rememberTooltipState()
                            ) {
                                IconButton(onClick = viewModel::enterSelectionMode) {
                                    Icon(Icons.AutoMirrored.Filled.PlaylistAddCheck, stringResource(Res.string.tooltip_select_multiple))
                                }
                            }
                        }
                        Box {
                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_sort_library)) } },
                                state = rememberTooltipState()
                            ) {
                                IconButton(onClick = { showSortMenu = true }) {
                                    Icon(Icons.AutoMirrored.Filled.Sort, stringResource(Res.string.tooltip_sort_library))
                                }
                            }
                            DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                SortMenuItem(stringResource(Res.string.song_title), SongLibraryViewModel.SortOrder.TITLE, successState?.sortOrder) { viewModel.onSortOrderChanged(it); showSortMenu = false }
                                SortMenuItem(stringResource(Res.string.artist), SongLibraryViewModel.SortOrder.ARTIST, successState?.sortOrder) { viewModel.onSortOrderChanged(it); showSortMenu = false }
                                SortMenuItem(stringResource(Res.string.bpm), SongLibraryViewModel.SortOrder.BPM, successState?.sortOrder) { viewModel.onSortOrderChanged(it); showSortMenu = false }
                                SortMenuItem(stringResource(Res.string.sort_duration), SongLibraryViewModel.SortOrder.DURATION, successState?.sortOrder) { viewModel.onSortOrderChanged(it); showSortMenu = false }
                                SortMenuItem(stringResource(Res.string.sort_energy), SongLibraryViewModel.SortOrder.ENERGY, successState?.sortOrder) { viewModel.onSortOrderChanged(it); showSortMenu = false }
                            }
                        }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(stringResource(Res.string.action_add_song)) } },
                            state = rememberTooltipState()
                        ) {
                            TextButton(
                                onClick = { appViewModel.navigate(AppViewModel.Screen.SongEditor(0)) },
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(stringResource(Res.string.action_add_song_caps), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = isSelectionMode && selectedCount > 0,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                BottomAppBar(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_bulk_delete)) } },
                            state = rememberTooltipState()
                        ) {
                            BulkActionItem(Icons.Default.Delete, stringResource(Res.string.action_delete), MaterialTheme.colorScheme.error) {
                                viewModel.deleteSelected()
                            }
                        }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_bulk_ready)) } },
                            state = rememberTooltipState()
                        ) {
                            BulkActionItem(Icons.Default.CheckCircle, stringResource(Res.string.status_ready), Color(0xFF4CAF50)) {
                                viewModel.updateSelectedStatus("READY")
                            }
                        }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_bulk_rehearsal)) } },
                            state = rememberTooltipState()
                        ) {
                            BulkActionItem(Icons.Default.History, stringResource(Res.string.status_rehearsal), Color(0xFFFFC107)) {
                                viewModel.updateSelectedStatus("REHEARSAL")
                            }
                        }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_bulk_draft)) } },
                            state = rememberTooltipState()
                        ) {
                            BulkActionItem(Icons.Default.EditNote, stringResource(Res.string.status_draft), Color(0xFFF44336)) {
                                viewModel.updateSelectedStatus("DRAFT")
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 800.dp)) {

                if (!isSelectionMode) {
                    val searchQuery = successState?.searchQuery ?: ""
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = viewModel::onSearchQueryChanged,
                        placeholder = { Text(stringResource(Res.string.search_placeholder)) },
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                        singleLine = true,
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                                    Icon(Icons.Default.Clear, null)
                                }
                            }
                        }
                    )
                    
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusFilterChip(stringResource(Res.string.status_all), SongLibraryViewModel.StatusFilter.ALL, successState?.statusFilter, tooltip = stringResource(Res.string.tooltip_filter_status_all)) { viewModel.onStatusFilterChanged(it) }
                        StatusFilterChip(stringResource(Res.string.status_ready), SongLibraryViewModel.StatusFilter.READY, successState?.statusFilter, Color(0xFF4CAF50), tooltip = stringResource(Res.string.tooltip_filter_status_ready)) { viewModel.onStatusFilterChanged(it) }
                        StatusFilterChip(stringResource(Res.string.status_rehearsal), SongLibraryViewModel.StatusFilter.REHEARSAL, successState?.statusFilter, Color(0xFFFFC107), tooltip = stringResource(Res.string.tooltip_filter_status_rehearsal)) { viewModel.onStatusFilterChanged(it) }
                        StatusFilterChip(stringResource(Res.string.status_draft), SongLibraryViewModel.StatusFilter.DRAFT, successState?.statusFilter, Color(0xFFF44336), tooltip = stringResource(Res.string.tooltip_filter_status_draft)) { viewModel.onStatusFilterChanged(it) }
                    }
                }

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
                                        isSelectionMode = isSelectionMode,
                                        onToggleSelection = { viewModel.toggleSelection(item.song.id()) },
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
private fun StatusFilterChip(
    label: String,
    filter: SongLibraryViewModel.StatusFilter,
    currentFilter: SongLibraryViewModel.StatusFilter?,
    dotColor: Color? = null,
    tooltip: String? = null,
    onClick: (SongLibraryViewModel.StatusFilter) -> Unit
) {
    val selected = filter == currentFilter
    val chip = @Composable {
        SuggestionChip(
            onClick = { onClick(filter) },
            label = { Text(label, fontSize = 11.sp) },
            icon = { if (dotColor != null) Box(Modifier.size(8.dp).background(dotColor, CircleShape)) },
            colors = SuggestionChipDefaults.suggestionChipColors(
                containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                labelColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
        )
    }

    if (tooltip != null) {
        TooltipBox(
            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
            tooltip = { PlainTooltip { Text(tooltip) } },
            state = rememberTooltipState()
        ) {
            chip()
        }
    } else {
        chip()
    }
}

@Composable
private fun SortMenuItem(
    label: String,
    order: SongLibraryViewModel.SortOrder,
    currentOrder: SongLibraryViewModel.SortOrder?,
    onClick: (SongLibraryViewModel.SortOrder) -> Unit
) {
    DropdownMenuItem(
        text = { Text(label) },
        onClick = { onClick(order) },
        trailingIcon = { if (order == currentOrder) Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp)) }
    )
}

@Composable
private fun BulkActionItem(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable { onClick() }.padding(8.dp)
    ) {
        Icon(icon, null, tint = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongItem(
    item: SongLibraryViewModel.SongWithVariants,
    isSelectionMode: Boolean,
    onToggleSelection: () -> Unit,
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

    val statusColor = when(song.status()) {
        "READY" -> Color(0xFF4CAF50)
        "REHEARSAL" -> Color(0xFFFFC107)
        "DRAFT" -> Color(0xFFF44336)
        else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
    }

    val statusText = when(song.status()) {
        "READY" -> stringResource(Res.string.status_ready)
        "REHEARSAL" -> stringResource(Res.string.status_rehearsal)
        "DRAFT" -> stringResource(Res.string.status_draft)
        else -> ""
    }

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
                .clickable { if (isSelectionMode) onToggleSelection() else onEdit() },
            colors = CardDefaults.cardColors(
                containerColor = if (item.isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f) 
                                 else MaterialTheme.colorScheme.surfaceVariant
            ),
            border = if (item.isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSelectionMode) {
                    Checkbox(
                        checked = item.isSelected,
                        onCheckedChange = { onToggleSelection() },
                        modifier = Modifier.padding(start = 8.dp)
                    )
                } else {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(statusText) } },
                        state = rememberTooltipState()
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(60.dp)
                                .background(statusColor)
                        )
                    }
                }

                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp).weight(1f),
                    verticalAlignment = Alignment.Bottom // Кнопки теперь снизу, на уровне Артиста/Метаданных
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(song.title(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            if (showLayersIcon) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    Icons.Default.Layers, 
                                    null, 
                                    modifier = Modifier.size(18.dp).clickable { onToggleExpanded() }, 
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        song.artist()?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)) }
                        
                        Row(modifier = Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            val bpm = song.bpm()
                            if (bpm != null && bpm > 0) {
                                SongChip("$bpm BPM")
                            }

                            if (!song.key().isNullOrBlank()) {
                                SongChip(song.key()!!)
                            }
                            
                            if (song.durationSeconds() != null && song.durationSeconds()!! > 0) {
                                val m = song.durationSeconds()!! / 60
                                val s = song.durationSeconds()!! % 60
                                SongChip("${m}:${s.toString().padStart(2, '0')}", Icons.Default.Timer)
                            }

                            val energy = song.energyLevel()
                            if (energy != null && energy > 0 && energy != 5) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Bolt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                    Text(energy.toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    if (!isSelectionMode) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                TooltipBox(
                                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                    tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_share_export)) } },
                                    state = rememberTooltipState()
                                ) {
                                    IconButton(onClick = { showShareMenu = true }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Share, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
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
                                IconButton(onClick = { onStructure(null) }, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.Default.Notes, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                }
                            }
                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_delete_song)) } },
                                state = rememberTooltipState()
                            ) {
                                IconButton(onClick = { showDeleteDialog = true }, modifier = Modifier.size(32.dp)) { 
                                    Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = item.isExpanded && showLayersIcon) {
            Column(modifier = Modifier.padding(start = 32.dp, top = 4.dp, end = 16.dp)) {
                item.variants.forEach { variant ->
                    VariantRow(variant = variant, song = song, onClick = { onStructure(variant.id()) })
                }
            }
        }
    }
}

@Composable
private fun VariantRow(variant: com.setlistgoat.domain.SongVariant, song: com.setlistgoat.domain.Song, onClick: () -> Unit) {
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
            
            val bpm = variant.bpmOverride()
            if (bpm != null && bpm > 0) SongChip("$bpm BPM")
            Spacer(Modifier.width(4.dp))
            if (!variant.keyOverride().isNullOrBlank()) SongChip(variant.keyOverride()!!)
            
            val duration = variant.effectiveDuration(song)
            if (duration != null && duration > 0) {
                Spacer(Modifier.width(4.dp))
                val m = duration / 60
                val s = duration % 60
                SongChip("${m}:${s.toString().padStart(2, '0')}", Icons.Default.Timer)
            }
        }
    }
}

@Composable
private fun SongChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector? = null) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, null, modifier = Modifier.size(12.dp).padding(end = 4.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            Text(label, style = MaterialTheme.typography.labelSmall)
        }
    }
}
