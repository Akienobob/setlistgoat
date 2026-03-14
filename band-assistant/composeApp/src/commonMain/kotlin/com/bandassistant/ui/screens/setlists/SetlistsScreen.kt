package com.bandassistant.ui.screens.setlists

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.bandassistant.domain.Setlist
import com.bandassistant.domain.SetlistItem
import com.bandassistant.domain.Song
import com.bandassistant.domain.SongVariant
import com.bandassistant.ui.utils.PlatformBackHandler
import com.bandassistant.util.PlatformFileHandler
import com.bandassistant.viewmodel.AppViewModel
import com.bandassistant.viewmodel.SetlistViewModel
import org.jetbrains.compose.resources.stringResource
import bandassistant.composeapp.generated.resources.*
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetlistsScreen(
    viewModel: SetlistViewModel, 
    appViewModel: AppViewModel,
    fileHandler: PlatformFileHandler
) {
    val listState   by viewModel.listState.collectAsState()
    val detailState by viewModel.detailState.collectAsState()

    val isDetailOpen = detailState.setlist != null

    LaunchedEffect(Unit) {
        viewModel.loadSetlists()
    }

    PlatformBackHandler(enabled = isDetailOpen) {
        viewModel.closeDetail()
    }

    if (isDetailOpen) {
        SetlistDetailScreen(
            state = detailState,
            appViewModel = appViewModel,
            onBack = { viewModel.closeDetail() },
            onAddSong = viewModel::addSongToCurrentSetlist,
            onCreateAndAddSong = viewModel::createAndAddSong,
            onAddLabel = viewModel::addLabelToSetlist,
            onRemoveItem = viewModel::removeItemFromSetlist,
            onUpdateNotes = viewModel::updateSetlistNotes,
            onUpdateItemNotes = viewModel::updateItemNotes,
            onUpdateVariant = viewModel::updateItemVariant,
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
            onGenerateRandom = { name, count, ready -> viewModel.generateRandomSetlist(name, count, ready) },
            onDelete = viewModel::deleteSetlist,
            onCopyReport = { id -> viewModel.copySetlistReportToClipboardById(id, fileHandler) },
            onShareReport = { id -> viewModel.shareSetlistReportById(id, fileHandler) },
            onPrintReport = { id -> viewModel.printSetlistReportById(id, fileHandler) },
            onSaveReport = { id -> viewModel.saveSetlistReportById(id, fileHandler) },
            onExportJson = { id -> viewModel.exportSetlistJsonById(id, fileHandler) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetlistListScreen(
    state: SetlistViewModel.SetlistListState,
    onOpen: (Long) -> Unit,
    onCreate: (String) -> Unit,
    onGenerateRandom: (String, Int, Boolean) -> Unit,
    onDelete: (Long) -> Unit,
    onCopyReport: (Long) -> Unit,
    onShareReport: (Long) -> Unit,
    onPrintReport: (Long) -> Unit,
    onSaveReport: (Long) -> Unit,
    onExportJson: (Long) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var showRandomDialog by remember { mutableStateOf(false) }

    if (showCreateDialog) {
        var newName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(stringResource(Res.string.setlist_new_name)) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text(stringResource(Res.string.setlist_new_name)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = { onCreate(newName); newName = ""; showCreateDialog = false },
                    enabled = newName.isNotBlank()
                ) { Text(stringResource(Res.string.action_create)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text(stringResource(Res.string.action_cancel)) }
            }
        )
    }

    if (showRandomDialog) {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val dateStr = "${now.dayOfMonth}.${now.monthNumber}"
        var mixName by remember { mutableStateOf("Mix $dateStr") }
        var songCount by remember { mutableStateOf("10") }
        var onlyReady by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showRandomDialog = false },
            title = { Text("Smart Mixer (Random)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = mixName,
                        onValueChange = { mixName = it },
                        label = { Text("Setlist Name") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = songCount,
                        onValueChange = { if (it.all { char -> char.isDigit() }) songCount = it },
                        label = { Text("Number of Songs") },
                        modifier = Modifier.fillMaxWidth(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { onlyReady = !onlyReady }
                    ) {
                        Checkbox(checked = onlyReady, onCheckedChange = { onlyReady = it })
                        Text("Only READY songs", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { 
                        val count = songCount.toIntOrNull() ?: 10
                        onGenerateRandom(mixName, count, onlyReady)
                        showRandomDialog = false 
                    },
                    enabled = mixName.isNotBlank() && (songCount.toIntOrNull() ?: 0) > 0
                ) { Text("Generate") }
            },
            dismissButton = {
                TextButton(onClick = { showRandomDialog = false }) { Text(stringResource(Res.string.action_cancel)) }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = { 
            TopAppBar(
                title = { Text(stringResource(Res.string.setlists_title), color = MaterialTheme.colorScheme.onSurface) },
                actions = {
                    IconButton(onClick = { showRandomDialog = true }) {
                        Icon(Icons.Default.AutoAwesome, "Smart Mixer", tint = MaterialTheme.colorScheme.primary)
                    }
                    TextButton(onClick = { showCreateDialog = true }) {
                        Text(stringResource(Res.string.action_new_setlist).uppercase(), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
                        Text(stringResource(Res.string.error_prefix, state.error ?: ""), color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(16.dp))

                    state.setlists.isEmpty() ->
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.setlist_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                    else ->
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            itemsIndexed(state.setlists, key = { _, setlist -> setlist.id() }) { _, setlist ->
                                SetlistCard(
                                    setlist = setlist, 
                                    onClick = { onOpen(setlist.id()) },
                                    onDelete = { onDelete(setlist.id()) },
                                    onCopyReport = { onCopyReport(setlist.id()) },
                                    onShareReport = { onShareReport(setlist.id()) },
                                    onPrintReport = { onPrintReport(setlist.id()) },
                                    onSaveReport = { onSaveReport(setlist.id()) },
                                    onExportJson = { onExportJson(setlist.id()) }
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
    onCopyReport: () -> Unit,
    onShareReport: () -> Unit,
    onPrintReport: () -> Unit,
    onSaveReport: () -> Unit,
    onExportJson: () -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showShareMenu by remember { mutableStateOf(false) }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(Res.string.setlist_delete_title)) },
            text = { Text(stringResource(Res.string.setlist_delete_confirm, setlist.name())) },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDelete() }) {
                    Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(Res.string.action_cancel)) }
            }
        )
    }

    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(setlist.name(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                if (!setlist.notes().isNullOrBlank()) {
                    Text(
                        setlist.notes()!!, 
                        style = MaterialTheme.typography.bodySmall, 
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 1,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
            
            Box {
                IconButton(onClick = { showShareMenu = true }) {
                    Icon(Icons.Default.Share, stringResource(Res.string.tooltip_share_export), tint = MaterialTheme.colorScheme.primary)
                }
                DropdownMenu(
                    expanded = showShareMenu,
                    onDismissRequest = { showShareMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.report_copy)) },
                        onClick = { onCopyReport(); showShareMenu = false },
                        leadingIcon = { Icon(Icons.Default.ContentCopy, null) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.report_share)) },
                        onClick = { onShareReport(); showShareMenu = false },
                        leadingIcon = { Icon(Icons.Default.Share, null) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.report_print)) },
                        onClick = { onPrintReport(); showShareMenu = false },
                        leadingIcon = { Icon(Icons.Default.Print, null) }
                    )
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.report_save)) },
                        onClick = { onSaveReport(); showShareMenu = false },
                        leadingIcon = { Icon(Icons.Default.Save, null) }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text(stringResource(Res.string.settings_export_db)) },
                        onClick = { onExportJson(); showShareMenu = false },
                        leadingIcon = { Icon(Icons.Default.Code, null) }
                    )
                }
            }

            IconButton(onClick = { showDeleteDialog = true }) {
                Icon(Icons.Default.Delete, stringResource(Res.string.action_delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetlistDetailScreen(
    state: SetlistViewModel.SetlistDetailState,
    appViewModel: AppViewModel,
    onBack: () -> Unit,
    onAddSong: (Long) -> Unit,
    onCreateAndAddSong: (String) -> Unit,
    onAddLabel: (String) -> Unit,
    onRemoveItem: (Long) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onUpdateItemNotes: (Long, String) -> Unit,
    onUpdateVariant: (Long, Long?) -> Unit,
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
    var showLabelDialog by remember { mutableStateOf(false) }
    var notes by remember(state.setlist) { mutableStateOf(state.setlist?.notes() ?: "") }
    
    val lazyListState = rememberLazyListState()
    var draggingItemIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }

    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnCommitReorder by rememberUpdatedState(onCommitReorder)

    var showShareMenu by remember { mutableStateOf(false) }
    
    var editingItemNote by remember { mutableStateOf<SetlistItem?>(null) }

    if (showAddDialog) {
        AddSongDialog(
            availableSongs = state.availableSongs,
            alreadyAdded   = state.items.filter { it.itemType() == SetlistItem.ItemType.SONG }.map { it.songId() }.toSet(),
            onAdd          = { onAddSong(it.id()); showAddDialog = false },
            onCreateNew    = { onCreateAndAddSong(it); showAddDialog = false },
            onDismiss      = { showAddDialog = false }
        )
    }
    
    if (showLabelDialog) {
        var labelText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLabelDialog = false },
            title = { Text(stringResource(Res.string.setlist_add_label)) },
            text = {
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    placeholder = { Text(stringResource(Res.string.variant_name_placeholder)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = { onAddLabel(labelText); showLabelDialog = false },
                    enabled = labelText.isNotBlank()
                ) { Text(stringResource(Res.string.action_create)) }
            },
            dismissButton = {
                TextButton(onClick = { showLabelDialog = false }) { Text(stringResource(Res.string.action_cancel)) }
            }
        )
    }
    
    if (editingItemNote != null) {
        var currentText by remember { mutableStateOf(editingItemNote!!.performanceNotes() ?: "") }
        AlertDialog(
            onDismissRequest = { editingItemNote = null },
            title = { Text(if (editingItemNote!!.itemType() == SetlistItem.ItemType.HEADER) stringResource(Res.string.action_edit) else stringResource(Res.string.notes)) },
            text = {
                OutlinedTextField(
                    value = currentText,
                    onValueChange = { currentText = it },
                    placeholder = { Text("...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            },
            confirmButton = {
                Button(onClick = { 
                    onUpdateItemNotes(editingItemNote!!.id(), currentText)
                    editingItemNote = null 
                }) { Text(stringResource(Res.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { editingItemNote = null }) { Text(stringResource(Res.string.action_cancel)) }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { 
                    if (state.isLoading) {
                        Text("...", color = MaterialTheme.colorScheme.onSurface)
                    } else {
                        Text(state.setlist?.name() ?: stringResource(Res.string.nav_setlists), color = MaterialTheme.colorScheme.onSurface)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.action_back), tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
                actions = {
                    if (!state.isLoading) {
                        Box {
                            IconButton(onClick = { showShareMenu = true }) {
                                Icon(Icons.Default.Share, stringResource(Res.string.tooltip_share_export), tint = MaterialTheme.colorScheme.onSurface)
                            }
                            DropdownMenu(
                                expanded = showShareMenu,
                                onDismissRequest = { showShareMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.report_copy)) },
                                    onClick = { onCopyReport(); showShareMenu = false },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, null) }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.report_share)) },
                                    onClick = { onShareReport(); showShareMenu = false },
                                    leadingIcon = { Icon(Icons.Default.Share, null) }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.report_print)) },
                                    onClick = { onPrintReport(); showShareMenu = false },
                                    leadingIcon = { Icon(Icons.Default.Print, null) }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.report_save)) },
                                    onClick = { onSaveReport(); showShareMenu = false },
                                    leadingIcon = { Icon(Icons.Default.Save, null) }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text(stringResource(Res.string.settings_export_db)) },
                                    onClick = { onExportJson(); showShareMenu = false },
                                    leadingIcon = { Icon(Icons.Default.Code, null) }
                                )
                            }
                        }
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(stringResource(Res.string.setlist_delete_title)) } },
                            state = rememberTooltipState()
                        ) {
                            IconButton(onClick = onDeleteSetlist) {
                                Icon(Icons.Default.Delete, stringResource(Res.string.action_delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f))
                            }
                        }
                        
                        IconButton(onClick = { showLabelDialog = true }) {
                            Icon(Icons.Default.Bookmark, stringResource(Res.string.setlist_add_label), tint = MaterialTheme.colorScheme.primary)
                        }

                        TextButton(onClick = { showAddDialog = true }) {
                            Text(stringResource(Res.string.action_add_song_caps), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            if (state.isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else {
                Column(modifier = Modifier.fillMaxWidth().widthIn(max = 800.dp)) {
                    
                    Surface(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                        modifier = Modifier.padding(16.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Timer, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                val minutes = state.totalDurationSeconds / 60
                                val seconds = state.totalDurationSeconds % 60
                                val timeStr = "${minutes}:${seconds.toString().padStart(2, '0')}"
                                Text(
                                    stringResource(Res.string.setlist_total_time, timeStr),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.weight(1f))
                                Text("${state.items.count { it.itemType() == SetlistItem.ItemType.SONG }} songs", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                            }
                            
                            Spacer(Modifier.height(16.dp))
                            
                            TextField(
                                value = notes,
                                onValueChange = { 
                                    notes = it
                                    onUpdateNotes(it)
                                },
                                placeholder = { Text(stringResource(Res.string.notes)) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = Color.Transparent,
                                    unfocusedContainerColor = Color.Transparent,
                                    disabledContainerColor = Color.Transparent,
                                    focusedIndicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                                    unfocusedIndicatorColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                                ),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface)
                            )
                        }
                    }

                    if (state.items.isEmpty()) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(stringResource(Res.string.setlist_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                        val item = lazyListState.layoutInfo.visibleItemsInfo
                                            .firstOrNull { it.offset <= offset.y.toInt() && (it.offset + it.size) >= offset.y.toInt() }
                                        if (item != null) {
                                            draggingItemIndex = item.index
                                        }
                                    },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffset += dragAmount.y
                                        
                                        val currentIdx = draggingItemIndex ?: return@detectDragGesturesAfterLongPress
                                        val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
                                        val currentItemInfo = visibleItems.find { it.index == currentIdx } ?: return@detectDragGesturesAfterLongPress
                                        
                                        val hoverY = currentItemInfo.offset + (currentItemInfo.size / 2) + dragOffset
                                        
                                        val targetItem = visibleItems.find { it.index != currentIdx && hoverY.toInt() in it.offset..(it.offset + it.size) }
                                        
                                        if (targetItem != null) {
                                            currentOnMove(currentIdx, targetItem.index)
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
                                val variants = state.songVariants[item.songId()] ?: emptyList()
                                val isDragging = index == draggingItemIndex
                                
                                Box(Modifier.animateItem()) {
                                    if (item.itemType() == SetlistItem.ItemType.HEADER) {
                                        SetlistHeaderCard(
                                            item = item,
                                            isDragging = isDragging,
                                            dragOffset = if (isDragging) dragOffset else 0f,
                                            onRemove = { onRemoveItem(item.id()) },
                                            onEdit = { editingItemNote = item }
                                        )
                                    } else {
                                        SetlistItemCard(
                                            position = state.items.take(index).count { it.itemType() == SetlistItem.ItemType.SONG } + 1,
                                            item     = item,
                                            song     = song,
                                            variants = variants,
                                            isDragging = isDragging,
                                            dragOffset = if (isDragging) dragOffset else 0f,
                                            onRemove = { onRemoveItem(item.id()) },
                                            onClick  = { onSongClick(item.songId()) },
                                            onEditNotes = { editingItemNote = item },
                                            onVariantSelect = { onUpdateVariant(item.id(), it) },
                                            showNotes = appViewModel.context.settingsService().getBoolean("report.showNotes", true),
                                            showStatus = appViewModel.context.settingsService().getBoolean("ui.showStatusInSetlist", true),
                                            showEnergy = appViewModel.context.settingsService().getBoolean("ui.showEnergyInSetlist", true)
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
}

@Composable
private fun SetlistHeaderCard(
    item: SetlistItem,
    isDragging: Boolean,
    dragOffset: Float,
    onRemove: () -> Unit,
    onEdit: () -> Unit
) {
    val elevation by animateDpAsState(if (isDragging) 8.dp else 0.dp)
    
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .shadow(elevation, shape = MaterialTheme.shapes.small)
            .graphicsLayer { translationY = dragOffset }
            .zIndex(if (isDragging) 1f else 0f),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Reorder, 
                null,
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
            
            Text(
                text = item.performanceNotes()?.uppercase() ?: "SECTION",
                modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 2.sp
            )
            
            IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            }
            
            IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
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
    variants: List<SongVariant>,
    isDragging: Boolean = false,
    dragOffset: Float = 0f,
    onRemove: () -> Unit,
    onClick: () -> Unit,
    onEditNotes: () -> Unit,
    onVariantSelect: (Long?) -> Unit,
    showNotes: Boolean,
    showStatus: Boolean,
    showEnergy: Boolean
) {
    val elevation by animateDpAsState(if (isDragging) 8.dp else 0.dp)
    var showVariantMenu by remember { mutableStateOf(false) }
    
    val selectedVariant = variants.find { it.id() == item.variantId() }
    val hasMultipleVariants = variants.size > 1

    val statusColor = if (showStatus && song != null) {
        when(song.status()) {
            "READY" -> Color(0xFF4CAF50)
            "REHEARSAL" -> Color(0xFFFFC107)
            "DRAFT" -> Color(0xFFF44336)
            else -> Color.Transparent
        }
    } else Color.Transparent

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation, shape = MaterialTheme.shapes.medium)
            .zIndex(if (isDragging) 1f else 0f)
            .graphicsLayer { translationY = dragOffset },
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) 
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f) 
                else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status bar
            if (showStatus && statusColor != Color.Transparent) {
                Box(
                    modifier = Modifier
                        .width(6.dp)
                        .fillMaxHeight()
                        .background(statusColor)
                        .padding(vertical = 24.dp)
                ) {
                    Spacer(Modifier.height(60.dp))
                }
            }

            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp).weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Reorder, 
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(end = 12.dp).size(24.dp)
                )

                Text(
                    "$position.",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(32.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(song?.title() ?: "...", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    
                    if (showNotes && !item.performanceNotes().isNullOrBlank()) {
                        Text(
                            item.performanceNotes()!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        val bpm = selectedVariant?.bpmOverride() ?: song?.bpm()
                        val key = selectedVariant?.keyOverride() ?: song?.key()
                        val duration = selectedVariant?.effectiveDuration(song) ?: song?.durationSeconds()
                        
                        bpm?.let { SongChip("$it BPM") }
                        key?.let { SongChip(it) }
                        
                        if (duration != null && duration > 0) {
                            val m = duration / 60
                            val s = duration % 60
                            SongChip("${m}:${s.toString().padStart(2, '0')}", Icons.Default.Timer)
                        }

                        if (showEnergy && song?.energyLevel() != null && song.energyLevel() != 5) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Bolt, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                Text(song.energyLevel().toString(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                            }
                        }
                        
                        if (hasMultipleVariants) {
                            Box {
                                TextButton(
                                    onClick = { showVariantMenu = true },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                    modifier = Modifier.height(24.dp)
                                ) {
                                    Icon(Icons.Default.Layers, null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = selectedVariant?.name() ?: "Original",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                DropdownMenu(expanded = showVariantMenu, onDismissRequest = { showVariantMenu = false }) {
                                    variants.forEach { v ->
                                        val isOriginal = v.name().equals("Original", ignoreCase = true)
                                        DropdownMenuItem(
                                            text = { 
                                                Text(
                                                    text = v.name(),
                                                    fontWeight = if (v.id() == item.variantId() || (item.variantId() == null && isOriginal)) FontWeight.Bold else FontWeight.Normal
                                                ) 
                                            },
                                            onClick = { 
                                                onVariantSelect(if (isOriginal) null else v.id())
                                                showVariantMenu = false 
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                IconButton(onClick = onEditNotes) {
                    Icon(
                        if (item.performanceNotes().isNullOrBlank()) Icons.AutoMirrored.Filled.NoteAdd else Icons.Default.EditNote,
                        stringResource(Res.string.notes),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text(stringResource(Res.string.setlist_item_remove)) } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Default.DeleteOutline, stringResource(Res.string.action_delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                    }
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
    onCreateNew: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    
    val filtered = availableSongs.filter { 
        it.id() !in alreadyAdded && 
        (it.title().contains(searchQuery, ignoreCase = true) || 
         it.artist()?.contains(searchQuery, ignoreCase = true) == true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.action_add_song)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text(stringResource(Res.string.setlist_add_song_hint)) },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Clear, null)
                            }
                        }
                    },
                    singleLine = true
                )

                if (searchQuery.isNotBlank() && filtered.none { it.title().equals(searchQuery, ignoreCase = true) }) {
                    Button(
                        onClick = { onCreateNew(searchQuery) },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                    ) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(Res.string.action_create) + " \"$searchQuery\"")
                    }
                }

                if (filtered.isEmpty() && searchQuery.isBlank()) {
                    Text(stringResource(Res.string.empty_songs_message), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 300.dp)) {
                        itemsIndexed(filtered, key = { _, song -> song.id() }) { _, song ->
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
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_cancel)) } }
    )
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
