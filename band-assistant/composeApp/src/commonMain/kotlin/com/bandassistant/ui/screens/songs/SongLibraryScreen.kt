package com.bandassistant.ui.screens.songs

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bandassistant.domain.Song
import com.bandassistant.util.PlatformFileHandler
import com.bandassistant.viewmodel.AppViewModel
import com.bandassistant.viewmodel.SongLibraryViewModel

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
                title = { Text("Song Library", color = MaterialTheme.colorScheme.onSurface) },
                actions = {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text("Create a new song entry") } },
                        state = rememberTooltipState()
                    ) {
                        TextButton(
                            onClick = { appViewModel.navigate(AppViewModel.Screen.SongEditor(0)) },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        ) {
                            Text(
                                "ADD SONG",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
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
                    placeholder = { Text("Search songs or artists…") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f),
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )

                when (val s = state) {
                    is SongLibraryViewModel.State.Loading ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }

                    is SongLibraryViewModel.State.Error ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Error: ${s.message}", color = MaterialTheme.colorScheme.error)
                        }

                    is SongLibraryViewModel.State.Success -> {
                        if (s.songs.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("No songs yet", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Tap ADD SONG to create your first track",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(s.songs, key = { it.id() }) { song ->
                                    SongCard(
                                        song = song,
                                        onEdit = { appViewModel.navigate(AppViewModel.Screen.SongEditor(song.id())) },
                                        onStructure = { appViewModel.navigate(AppViewModel.Screen.StructureEditor(song.id())) },
                                        onDelete = { viewModel.deleteSong(song.id()) },
                                        onShareReport = { appViewModel.setlistViewModel.shareSongReport(song.id(), appViewModel.fileHandler) },
                                        onSaveReport = { appViewModel.setlistViewModel.saveSongReport(song.id(), appViewModel.fileHandler) },
                                        onPrintReport = { appViewModel.setlistViewModel.printSongReport(song.id(), appViewModel.fileHandler) },
                                        onCopyReport = { appViewModel.setlistViewModel.copySongReportToClipboard(song.id(), appViewModel.fileHandler) }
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
private fun SongCard(
    song: Song,
    onEdit: () -> Unit,
    onStructure: () -> Unit,
    onDelete: () -> Unit,
    onShareReport: () -> Unit,
    onSaveReport: () -> Unit,
    onPrintReport: () -> Unit,
    onCopyReport: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showShareMenu by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Song") },
            text = { Text("Delete \"${song.title()}\"? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDelete() }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onEdit() },
                    onDoubleTap = { onStructure() }
                )
            }
            .semantics(mergeDescendants = true) {
                contentDescription = "Song: ${song.title()} by ${song.artist() ?: "Unknown Artist"}. Click to edit, double tap for structure."
            },
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { 
                        PlainTooltip { 
                            Column {
                                Text(song.title(), fontWeight = FontWeight.Bold)
                                Text("Click to edit • Double-click for structure", style = MaterialTheme.typography.bodySmall)
                            }
                        } 
                    },
                    state = rememberTooltipState()
                ) {
                    Column {
                        Text(
                            song.title(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        song.artist()?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            song.bpm()?.let { SongChip("${it} BPM") }
                            song.key()?.let { SongChip(it) }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box {
                    IconButton(onClick = { showShareMenu = true }) {
                        Icon(Icons.Default.Share, "Share", tint = MaterialTheme.colorScheme.primary)
                    }
                    DropdownMenu(
                        expanded = showShareMenu,
                        onDismissRequest = { showShareMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("📋 Copy Report") },
                            onClick = { onCopyReport(); showShareMenu = false },
                            leadingIcon = { Icon(Icons.Default.ContentCopy, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("📤 Share Report File") },
                            onClick = { onShareReport(); showShareMenu = false },
                            leadingIcon = { Icon(Icons.Default.Share, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("🖨️ Print / Save PDF") },
                            onClick = { onPrintReport(); showShareMenu = false },
                            leadingIcon = { Icon(Icons.Default.Print, null) }
                        )
                        DropdownMenuItem(
                            text = { Text("💾 Save Report to Disk") },
                            onClick = { onSaveReport(); showShareMenu = false },
                            leadingIcon = { Icon(Icons.Default.Save, null) }
                        )
                    }
                }

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Song Structure & Cues") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = onStructure) {
                        Icon(Icons.Default.Info, "View structure", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Edit basic info") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, "Edit song", tint = MaterialTheme.colorScheme.primary)
                    }
                }

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Remove from library") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, "Delete song", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SongChip(label: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
