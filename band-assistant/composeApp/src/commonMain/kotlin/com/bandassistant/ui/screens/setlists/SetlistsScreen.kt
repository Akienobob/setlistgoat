package com.bandassistant.ui.screens.setlists

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.bandassistant.domain.Setlist
import com.bandassistant.domain.SetlistItem
import com.bandassistant.domain.Song
import com.bandassistant.util.PlatformFileHandler
import com.bandassistant.viewmodel.AppViewModel
import com.bandassistant.viewmodel.SetlistViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetlistsScreen(
    viewModel: SetlistViewModel, 
    appViewModel: AppViewModel,
    fileHandler: PlatformFileHandler
) {
    val listState   by viewModel.listState.collectAsState()
    val detailState by viewModel.detailState.collectAsState()

    val isDetailOpen = detailState.setlist != null || detailState.isLoading

    if (isDetailOpen) {
        SetlistDetailScreen(
            state = detailState,
            onBack = { viewModel.closeDetail() },
            onAddSong = viewModel::addSongToCurrentSetlist,
            onRemoveItem = viewModel::removeItemFromSetlist,
            onUpdateNotes = viewModel::updateSetlistNotes,
            onDeleteSetlist = {
                viewModel.deleteSetlist(detailState.setlist?.id() ?: 0)
                viewModel.closeDetail()
            },
            onMove = viewModel::moveItem,
            onCommitReorder = viewModel::commitReorder,
            onShareReport = { viewModel.shareSetlistReport(fileHandler) },
            onSaveReport = { viewModel.saveSetlistReport(fileHandler) },
            onPrintReport = { viewModel.printSetlistReport(fileHandler) },
            onCopyReport = { viewModel.copySetlistReportToClipboard(fileHandler) },
            onExportJson = { viewModel.exportSetlistJson(fileHandler) },
            onSongClick = { appViewModel.navigate(AppViewModel.Screen.StructureEditor(it)) }
        )
    } else {
        SetlistListScreen(
            state = listState,
            onOpen = { viewModel.openSetlist(it) },
            onCreate = viewModel::createSetlist,
            onDelete = viewModel::deleteSetlist,
            onBackup = { viewModel.backupAll(fileHandler) },
            onImport = { viewModel.importData(fileHandler) },
            onShareSetlist = { id -> viewModel.shareSetlistReportById(id, fileHandler) },
            onPrintSetlist = { id -> viewModel.printSetlistReportById(id, fileHandler) },
            onCopySetlist  = { id -> viewModel.copySetlistReportToClipboardById(id, fileHandler) },
            onSaveSetlist  = { id -> viewModel.saveSetlistReportById(id, fileHandler) },
            onExportSetlist = { id -> viewModel.exportSetlistJsonById(id, fileHandler) }
        )
    }

    DisposableEffect(Unit) { onDispose { viewModel.dispose() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetlistListScreen(
    state: SetlistViewModel.SetlistListState,
    onOpen: (Long) -> Unit,
    onCreate: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onBackup: () -> Unit,
    onImport: () -> Unit,
    onShareSetlist: (Long) -> Unit,
    onPrintSetlist: (Long) -> Unit,
    onCopySetlist: (Long) -> Unit,
    onSaveSetlist: (Long) -> Unit,
    onExportSetlist: (Long) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var newName    by remember { mutableStateOf("") }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("New Setlist") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Name (e.g. Summer Gig 2024)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = { onCreate(newName); newName = ""; showDialog = false },
                    enabled = newName.isNotBlank()
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { 
            TopAppBar(
                title = { Text("Setlists", color = Color.White) },
                actions = {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text("Import Backup Data") } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = onImport) {
                            Icon(Icons.Default.UploadFile, "Import", tint = Color.White)
                        }
                    }
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text("Full JSON Backup") } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = onBackup) {
                            Icon(Icons.Default.Backup, "Backup All", tint = Color.White)
                        }
                    }
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text("Create a new setlist") } },
                        state = rememberTooltipState()
                    ) {
                        TextButton(onClick = { showDialog = true }) {
                            Text("NEW SETLIST", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            ) 
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 800.dp)) {
                when {
                    state.isLoading ->
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.CenterHorizontally).padding(32.dp))

                    state.error != null ->
                        Text("Error: ${state.error}", color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))

                    state.setlists.isEmpty() ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("No setlists yet. Tap NEW SETLIST.", color = Color.White.copy(alpha = 0.5f))
                        }

                    else ->
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.setlists, key = { it.id() }) { setlist ->
                                SetlistCard(
                                    setlist = setlist, 
                                    onClick = { onOpen(setlist.id()) },
                                    onDelete = { onDelete(setlist.id()) },
                                    onShare = { onShareSetlist(setlist.id()) },
                                    onPrint = { onPrintSetlist(setlist.id()) },
                                    onCopy  = { onCopySetlist(setlist.id()) },
                                    onSave  = { onSaveSetlist(setlist.id()) },
                                    onExport = { onExportSetlist(setlist.id()) }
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
private fun SetlistCard(
    setlist: Setlist, 
    onClick: () -> Unit, 
    onDelete: () -> Unit,
    onShare: () -> Unit,
    onPrint: () -> Unit,
    onCopy: () -> Unit,
    onSave: () -> Unit,
    onExport: () -> Unit
) {
    var showShareMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Setlist") },
            text = { Text("Delete \"${setlist.name()}\"? This cannot be undone.") },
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
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(setlist.name(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                if (!setlist.notes().isNullOrBlank()) {
                    Text(
                        setlist.notes()!!, 
                        style = MaterialTheme.typography.bodySmall, 
                        color = Color.White.copy(alpha = 0.5f),
                        maxLines = 1,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            
            Box {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Share or Print Setlist") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = { showShareMenu = true }) {
                        Icon(Icons.Default.Share, "Share", tint = Color.White.copy(alpha = 0.7f))
                    }
                }
                DropdownMenu(
                    expanded = showShareMenu,
                    onDismissRequest = { showShareMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("📋 Copy Report") },
                        onClick = { onCopy(); showShareMenu = false },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, null) }
                    )
                    DropdownMenuItem(
                        text = { Text("📤 Share Report File") },
                        onClick = { onShare(); showShareMenu = false },
                        leadingIcon = { Icon(Icons.Default.Share, null) }
                    )
                    DropdownMenuItem(
                        text = { Text("🖨️ Print / Save PDF") },
                        onClick = { onPrint(); showShareMenu = false },
                        leadingIcon = { Icon(Icons.Default.Print, null) }
                    )
                    DropdownMenuItem(
                        text = { Text("💾 Save Report to Disk") },
                        onClick = { onSave(); showShareMenu = false },
                        leadingIcon = { Icon(Icons.Default.Save, null) }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("⚙️ Export JSON (Data)") },
                        onClick = { onExport(); showShareMenu = false },
                        leadingIcon = { Icon(Icons.Default.Code, null) }
                    )
                }
            }

            TooltipBox(
                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                tooltip = { PlainTooltip { Text("Delete setlist") } },
                state = rememberTooltipState()
            ) {
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(Icons.Default.Delete, "Delete", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetlistDetailScreen(
    state: SetlistViewModel.SetlistDetailState,
    onBack: () -> Unit,
    onAddSong: (Long) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onDeleteSetlist: () -> Unit,
    onMove: (Int, Int) -> Unit,
    onCommitReorder: () -> Unit,
    onShareReport: () -> Unit,
    onSaveReport: () -> Unit,
    onPrintReport: () -> Unit,
    onCopyReport: () -> Unit,
    onExportJson: () -> Unit,
    onSongClick: (Long) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var notes by remember(state.setlist) { mutableStateOf(state.setlist?.notes() ?: "") }
    
    val lazyListState = rememberLazyListState()
    var draggingItemIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }

    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnCommitReorder by rememberUpdatedState(onCommitReorder)

    var showShareMenu by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddSongDialog(
            availableSongs = state.availableSongs,
            alreadyAdded   = state.items.map { it.songId() }.toSet(),
            onAdd          = { onAddSong(it.id()); showAddDialog = false },
            onDismiss      = { showAddDialog = false }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(state.setlist?.name() ?: "Setlist", color = Color.White) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                    }
                },
                actions = {
                    Box {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text("Share or Print Setlist") } },
                            state = rememberTooltipState()
                        ) {
                            IconButton(onClick = { showShareMenu = true }) {
                                Icon(Icons.Default.Share, "Share", tint = Color.White)
                            }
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
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("⚙️ Export JSON (Data)") },
                                onClick = { onExportJson(); showShareMenu = false },
                                leadingIcon = { Icon(Icons.Default.Code, null) }
                            )
                        }
                    }
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text("Delete this setlist") } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = onDeleteSetlist) {
                            Icon(Icons.Default.Delete, "Delete Setlist", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                        }
                    }
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text("Add song from library") } },
                        state = rememberTooltipState()
                    ) {
                        TextButton(onClick = { showAddDialog = true }) {
                            Text("ADD SONG", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 800.dp)) {
                
                Surface(
                    color = Color.Black.copy(alpha = 0.3f),
                    modifier = Modifier.padding(16.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Timer, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            val minutes = state.totalDurationSeconds / 60
                            val seconds = state.totalDurationSeconds % 60
                            Text(
                                "Total Time: ${minutes}:${seconds.toString().padStart(2, '0')}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(Modifier.weight(1f))
                            Text("${state.items.size} songs", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.5f))
                        }
                        
                        Spacer(Modifier.height(16.dp))
                        
                        TextField(
                            value = notes,
                            onValueChange = { 
                                notes = it
                                onUpdateNotes(it)
                            },
                            placeholder = { Text("Setlist notes (venue, gear, instructions...)") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                disabledContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.White.copy(alpha = 0.2f),
                                unfocusedIndicatorColor = Color.White.copy(alpha = 0.1f)
                            ),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White)
                        )
                    }
                }

                if (state.items.isEmpty() && !state.isLoading) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No songs yet.", color = Color.White.copy(alpha = 0.5f))
                    }
                } else {
                    LazyColumn(
                        state = lazyListState,
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.pointerInput(Unit) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { offset ->
                                    dragOffset = 0f
                                    lazyListState.layoutInfo.visibleItemsInfo
                                        .firstOrNull { item -> offset.y.toInt() in item.offset..(item.offset + item.size) }
                                        ?.let { item -> draggingItemIndex = item.index }
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffset += dragAmount.y
                                    
                                    val currentDraggingIndex = draggingItemIndex ?: return@detectDragGesturesAfterLongPress
                                    val draggingItemInfo = lazyListState.layoutInfo.visibleItemsInfo
                                        .find { it.index == currentDraggingIndex } ?: return@detectDragGesturesAfterLongPress
                                    
                                    val targetItem = lazyListState.layoutInfo.visibleItemsInfo
                                        .find { item -> 
                                            item.index != currentDraggingIndex && 
                                            (draggingItemInfo.offset + dragOffset).toInt() in item.offset..(item.offset + item.size)
                                        }
                                    
                                    if (targetItem != null) {
                                        currentOnMove(currentDraggingIndex, targetItem.index)
                                        draggingItemIndex = targetItem.index
                                        dragOffset = 0f
                                    }
                                },
                                onDragEnd = {
                                    draggingItemIndex = null
                                    dragOffset = 0f
                                    currentOnCommitReorder()
                                },
                                onDragCancel = {
                                    draggingItemIndex = null
                                    dragOffset = 0f
                                }
                            )
                        }
                    ) {
                        itemsIndexed(state.items, key = { _, item -> item.id() }) { index, item ->
                            val song = state.availableSongs.find { it.id() == item.songId() }
                            val isDragging = index == draggingItemIndex
                            
                            Box(Modifier.animateItem()) {
                                SetlistItemCard(
                                    position = index + 1,
                                    item     = item,
                                    song     = song,
                                    isDragging = isDragging,
                                    dragOffset = if (isDragging) dragOffset else 0f,
                                    onRemove = { onRemoveItem(item.id()) },
                                    onClick  = { onSongClick(item.songId()) }
                                )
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
private fun SetlistItemCard(
    position: Int,
    item: SetlistItem,
    song: Song?,
    isDragging: Boolean = false,
    dragOffset: Float = 0f,
    onRemove: () -> Unit,
    onClick: () -> Unit
) {
    val elevation by animateDpAsState(if (isDragging) 8.dp else 0.dp)
    
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation, shape = MaterialTheme.shapes.medium)
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer {
                translationY = dragOffset
            },
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) 
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f) 
                else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Reorder, 
                contentDescription = "Drag to reorder",
                tint = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.padding(end = 12.dp).size(24.dp)
            )

            Text(
                "$position.",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(32.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(song?.title() ?: "Unknown", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                song?.artist()?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                    song?.bpm()?.let { SongChip("$it BPM") }
                    song?.key()?.let { SongChip(it) }
                }
            }
            TooltipBox(
                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                tooltip = { PlainTooltip { Text("Remove from setlist") } },
                state = rememberTooltipState()
            ) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Default.DeleteOutline, "Remove", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun AddSongDialog(
    availableSongs: List<Song>,
    alreadyAdded: Set<Long>,
    onAdd: (Song) -> Unit,
    onDismiss: () -> Unit
) {
    val notAdded = availableSongs.filter { it.id() !in alreadyAdded }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Song to Setlist") },
        text = {
            if (notAdded.isEmpty()) {
                Text("All songs from library are already in this setlist.")
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                    itemsIndexed(notAdded, key = { _, song -> song.id() }) { _, song ->
                        TextButton(
                            onClick = { onAdd(song) },
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(12.dp)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Text(song.title(), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
                                song.artist()?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun SongChip(label: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = Color.White.copy(alpha = 0.15f)
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White
        )
    }
}
