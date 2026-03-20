package com.setlistgoat.ui.screens.setlists

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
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
import com.setlistgoat.domain.Setlist
import com.setlistgoat.domain.SetlistItem
import com.setlistgoat.domain.Song
import com.setlistgoat.domain.SongVariant
import com.setlistgoat.ui.utils.PlatformBackHandler
import com.setlistgoat.util.PlatformFileHandler
import com.setlistgoat.viewmodel.AppViewModel
import com.setlistgoat.viewmodel.SetlistViewModel
import org.jetbrains.compose.resources.stringResource
import setlistgoat.composeapp.generated.resources.*
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

private fun formatDuration(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    val s = seconds % 60
    return if (h > 0) {
        "${h}:${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    } else {
        "${m.toString().padStart(2, '0')}:${s.toString().padStart(2, '0')}"
    }
}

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
            title = { Text(stringResource(Res.string.setlist_smart_mixer)) },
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
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(stringResource(Res.string.setlist_smart_mixer)) } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = { showRandomDialog = true }) {
                            Icon(Icons.Default.AutoAwesome, stringResource(Res.string.setlist_smart_mixer), tint = MaterialTheme.colorScheme.primary)
                        }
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
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_share_export)) } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = { showShareMenu = true }) {
                        Icon(Icons.Default.Share, stringResource(Res.string.tooltip_share_export), tint = MaterialTheme.colorScheme.primary)
                    }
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
                tooltip = { PlainTooltip { Text(stringResource(Res.string.action_delete)) } },
                state = rememberTooltipState()
            ) {
                IconButton(onClick = { showDeleteDialog = true }) {
                    Icon(Icons.Default.Delete, stringResource(Res.string.action_delete), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                }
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
    var showAddSongDialog by remember { mutableStateOf(false) }
    var showAddLabelDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showSettingsMenu by remember { mutableStateOf(false) }

    val setlist = state.setlist ?: return

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(Res.string.setlist_delete_title)) },
            text = { Text(stringResource(Res.string.setlist_delete_confirm, setlist.name())) },
            confirmButton = {
                TextButton(onClick = { showDeleteDialog = false; onDeleteSetlist() }) {
                    Text(stringResource(Res.string.action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text(stringResource(Res.string.action_cancel)) }
            }
        )
    }

    if (showAddSongDialog) {
        AddSongDialog(
            songs = state.availableSongs,
            onDismiss = { showAddSongDialog = false },
            onAdd = { onAddSong(it); showAddSongDialog = false },
            onCreateAndAdd = { onCreateAndAddSong(it); showAddSongDialog = false }
        )
    }

    if (showAddLabelDialog) {
        var labelText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddLabelDialog = false },
            title = { Text(stringResource(Res.string.setlist_add_label)) },
            text = {
                OutlinedTextField(
                    value = labelText,
                    onValueChange = { labelText = it },
                    label = { Text("Label text") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = { onAddLabel(labelText); labelText = ""; showAddLabelDialog = false },
                    enabled = labelText.isNotBlank()
                ) { Text(stringResource(Res.string.action_save)) }
            },
            dismissButton = {
                TextButton(onClick = { showAddLabelDialog = false }) { Text(stringResource(Res.string.action_cancel)) }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { 
                    Column {
                        Text(setlist.name(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text(stringResource(Res.string.setlist_total_time, formatDuration(state.totalDurationSeconds)), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                },
                navigationIcon = {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(stringResource(Res.string.action_back)) } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.action_back))
                        }
                    }
                },
                actions = {
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(stringResource(Res.string.action_add_song)) } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = { showAddSongDialog = true }) {
                            Icon(Icons.Default.Add, stringResource(Res.string.action_add_song))
                        }
                    }
                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_add_label)) } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = { showAddLabelDialog = true }) {
                            Icon(Icons.AutoMirrored.Filled.Label, stringResource(Res.string.tooltip_add_label))
                        }
                    }
                    Box {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_setlist_more)) } },
                            state = rememberTooltipState()
                        ) {
                            IconButton(onClick = { showSettingsMenu = true }) {
                                Icon(Icons.Default.MoreVert, "More")
                            }
                        }
                        DropdownMenu(expanded = showSettingsMenu, onDismissRequest = { showSettingsMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.report_copy)) },
                                onClick = { onCopyReport(); showSettingsMenu = false },
                                leadingIcon = { Icon(Icons.Default.ContentCopy, null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.report_share)) },
                                onClick = { onShareReport(); showSettingsMenu = false },
                                leadingIcon = { Icon(Icons.Default.Share, null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.report_print)) },
                                onClick = { onPrintReport(); showSettingsMenu = false },
                                leadingIcon = { Icon(Icons.Default.Print, null) }
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.report_save)) },
                                onClick = { onSaveReport(); showSettingsMenu = false },
                                leadingIcon = { Icon(Icons.Default.Save, null) }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.settings_export_db)) },
                                onClick = { onExportJson(); showSettingsMenu = false },
                                leadingIcon = { Icon(Icons.Default.Code, null) }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.action_delete)) },
                                onClick = { showDeleteDialog = true; showSettingsMenu = false },
                                leadingIcon = { Icon(Icons.Default.Delete, null, tint = MaterialTheme.colorScheme.error) }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            OutlinedTextField(
                value = setlist.notes() ?: "",
                onValueChange = onUpdateNotes,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(Res.string.notes)) },
                maxLines = 2,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                )
            )

            ReorderableList(
                items = state.items,
                allSongs = state.availableSongs,
                songVariants = state.songVariants,
                appViewModel = appViewModel,
                onMove = onMove,
                onCommit = onCommitReorder,
                modifier = Modifier.weight(1f),
                onRemove = onRemoveItem,
                onUpdateItemNotes = onUpdateItemNotes,
                onUpdateVariant = onUpdateVariant,
                onSongClick = onSongClick
            )
        }
    }
}

@Composable
private fun ReorderableList(
    items: List<SetlistItem>,
    allSongs: List<Song>,
    songVariants: Map<Long, List<SongVariant>>,
    appViewModel: AppViewModel,
    onMove: (Int, Int) -> Unit,
    onCommit: () -> Unit,
    modifier: Modifier = Modifier,
    onRemove: (Long) -> Unit,
    onUpdateItemNotes: (Long, String) -> Unit,
    onUpdateVariant: (Long, Long?) -> Unit,
    onSongClick: (Long) -> Unit
) {
    val lazyListState = rememberLazyListState()
    var draggingIndex by remember { mutableStateOf<Int?>(null) }
    var draggingOffset by remember { mutableStateOf(0f) }
    var targetIndex by remember { mutableStateOf<Int?>(null) }

    // ВСЕГДА видим актуальный список и callback-и
    val currentItems by rememberUpdatedState(items)
    val currentOnMove by rememberUpdatedState(onMove)

    // Calculate stable song numbers based on the items list
    val songNumbers = remember(items) {
        val map = mutableMapOf<Long, Int>()
        var count = 0
        items.forEach {
            if (it.itemType() == SetlistItem.ItemType.SONG) {
                count++
                map[it.id()] = count
            }
        }
        map
    }

    LazyColumn(
        state = lazyListState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(items, key = { _, item -> item.id() }) { index, item ->
            val isDragging = draggingIndex == index
            val isTarget = targetIndex == index && !isDragging
            val zIndex = if (isDragging) 2f else 0f
            
            val song = allSongs.find { it.id() == item.songId() }
            val currentNumber = songNumbers[item.id()] ?: 0

            val variants = song?.let { songVariants[it.id()] } ?: emptyList()
            val currentVariant = item.variantId()?.let { vid -> variants.find { it.id() == vid } }

            Box(
                modifier = Modifier
                    .zIndex(zIndex)
                    .graphicsLayer {
                        translationY = if (isDragging) draggingOffset else 0f
                        scaleX = if (isDragging) 1.05f else 1f
                        scaleY = if (isDragging) 1.05f else 1f
                        alpha = if (isDragging) 0.85f else 1f
                    }
                    .animateItem() 
                    .pointerInput(item.id()) { // Привязываем жест к ID элемента
                        detectDragGesturesAfterLongPress(
                            onDragStart = { 
                                draggingIndex = index 
                                targetIndex = index
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                draggingOffset += dragAmount.y
                                
                                val layoutInfo = lazyListState.layoutInfo
                                val visibleItems = layoutInfo.visibleItemsInfo
                                val currentItemInfo = visibleItems.find { it.key == item.id() }
                                
                                if (currentItemInfo != null) {
                                    val currentCenter = currentItemInfo.offset + (currentItemInfo.size / 2) + draggingOffset
                                    val newTarget = visibleItems.minByOrNull { 
                                        val itemCenter = it.offset + (it.size / 2)
                                        kotlin.math.abs(currentCenter - itemCenter)
                                    }?.index
                                    
                                    if (newTarget != null) {
                                        targetIndex = newTarget
                                    }
                                }
                            },
                            onDragEnd = {
                                try {
                                    val startIdx = draggingIndex
                                    val endIdx = targetIndex
                                    if (startIdx != null && endIdx != null && startIdx != endIdx) {
                                        // Проверяем актуальные границы списка
                                        if (startIdx in currentItems.indices && endIdx in currentItems.indices) {
                                            currentOnMove(startIdx, endIdx)
                                            onCommit()
                                        }
                                    }
                                } catch (e: Exception) {
                                } finally {
                                    draggingIndex = null
                                    draggingOffset = 0f
                                    targetIndex = null
                                }
                            },
                            onDragCancel = {
                                draggingIndex = null
                                draggingOffset = 0f
                                targetIndex = null
                            }
                        )
                    }
            ) {
                SetlistItemRow(
                    item = item, 
                    song = song,
                    variant = currentVariant,
                    availableVariants = variants,
                    appViewModel = appViewModel,
                    isDragging = isDragging,
                    isTarget = isTarget,
                    itemNumber = currentNumber,
                    onRemove = { onRemove(item.id()) },
                    onUpdateNotes = { onUpdateItemNotes(item.id(), it) },
                    onUpdateVariant = { onUpdateVariant(item.id(), it) },
                    onSongClick = onSongClick
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetlistItemRow(
    item: SetlistItem, 
    song: Song?,
    variant: SongVariant?,
    availableVariants: List<SongVariant>,
    appViewModel: AppViewModel,
    isDragging: Boolean,
    isTarget: Boolean,
    itemNumber: Int,
    onRemove: () -> Unit,
    onUpdateNotes: (String) -> Unit,
    onUpdateVariant: (Long?) -> Unit,
    onSongClick: (Long) -> Unit
) {
    val isLabel = item.itemType() == SetlistItem.ItemType.HEADER
    val settingsService = appViewModel.context.settingsService()
    
    val showBpmInSetlist = settingsService.getBoolean("ui.showBpmInSetlist", true)
    val showKeyInSetlist = settingsService.getBoolean("ui.showKeyInSetlist", true)
    val showEnergyInSetlist = settingsService.getBoolean("ui.showEnergyInSetlist", true)
    val showStatusInSetlist = settingsService.getBoolean("ui.showStatusInSetlist", true)
    val showArtistInSetlist = settingsService.getBoolean("ui.showArtistInSetlist", true)

    var showNotesField by remember { mutableStateOf(!item.performanceNotes().isNullOrBlank() && !isLabel) }
    var notesText by remember { mutableStateOf(item.performanceNotes() ?: "") }

    val statusColor = song?.let { s ->
        when(s.status()) {
            "READY" -> Color(0xFF4CAF50)
            "REHEARSAL" -> Color(0xFFFFC107)
            "DRAFT" -> Color(0xFFF44336)
            else -> Color.Transparent
        }
    } ?: Color.Transparent

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(if (isDragging) 12.dp else 0.dp, shape = MaterialTheme.shapes.medium),
        colors = CardDefaults.cardColors(
            containerColor = if (isLabel) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) 
                             else MaterialTheme.colorScheme.surfaceVariant
        ),
        border = if (isLabel) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) else null
    ) {
        Box {
            // Target highlight overlay
            if (isTarget) {
                Box(
                    Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.25f))
                )
            }

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (!isLabel && showStatusInSetlist && statusColor != Color.Transparent) {
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .height(60.dp)
                            .background(statusColor)
                    )
                }

                if (!isLabel && itemNumber > 0) {
                    Text(
                        text = itemNumber.toString(),
                        modifier = Modifier.padding(start = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(modifier = Modifier.padding(12.dp).weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TooltipBox(
                                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                    tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_drag_handle)) } },
                                    state = rememberTooltipState()
                                ) {
                                    Icon(
                                        Icons.Default.DragHandle, 
                                        null, 
                                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                                        modifier = Modifier.padding(end = 8.dp)
                                    )
                                }

                                if (isLabel) {
                                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                        Text(
                                            item.performanceNotes()?.uppercase() ?: "", 
                                            style = MaterialTheme.typography.titleSmall, 
                                            fontWeight = FontWeight.ExtraBold, 
                                            color = MaterialTheme.colorScheme.primary,
                                            letterSpacing = 2.sp
                                        )
                                    }
                                } else {
                                    // LINE 1: Title
                                    Text(
                                        song?.title() ?: "Unknown", 
                                        style = MaterialTheme.typography.bodyLarge, 
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable { song?.let { onSongClick(it.id()) } }
                                    )
                                }
                            }

                            if (!isLabel) {
                                // LINE 2: Artist (на второй строке, как в библиотеке)
                                if (showArtistInSetlist) {
                                    song?.artist()?.let { 
                                        Text(
                                            it, 
                                            style = MaterialTheme.typography.bodySmall, 
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                                            modifier = Modifier.padding(start = 32.dp, top = 2.dp)
                                        ) 
                                    }
                                }

                                // LINE 3: Metadata chips
                                Row(
                                    verticalAlignment = Alignment.CenterVertically, 
                                    modifier = Modifier.padding(start = 32.dp, top = 4.dp)
                                ) {
                                    val effectiveBpm = variant?.bpmOverride() ?: song?.bpm()
                                    val effectiveKey = variant?.keyOverride() ?: song?.key()
                                    val energyLevel = song?.energyLevel() ?: 0

                                    if (showBpmInSetlist && effectiveBpm != null && effectiveBpm > 0) {
                                        Text("$effectiveBpm BPM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        Spacer(Modifier.width(8.dp))
                                    }

                                    if (showKeyInSetlist && !effectiveKey.isNullOrBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                            shape = MaterialTheme.shapes.extraSmall,
                                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                                        ) {
                                            Text(
                                                effectiveKey, 
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                                style = MaterialTheme.typography.labelSmall, 
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                    }
                                    
                                    if (showEnergyInSetlist && energyLevel > 0 && energyLevel != 5) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Bolt, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.secondary)
                                            Text("$energyLevel", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                                        }
                                        Spacer(Modifier.width(8.dp))
                                    }

                                    val duration = variant?.durationSeconds() ?: song?.durationSeconds() ?: 0
                                    if (duration > 0) {
                                        val m = duration / 60
                                        val s = duration % 60
                                        Text("${m}:${s.toString().padStart(2, '0')}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                                    }

                                    if (availableVariants.size > 1) {
                                        Spacer(Modifier.width(16.dp))
                                        var expanded by remember { mutableStateOf(false) }
                                        Box {
                                            Surface(
                                                onClick = { expanded = true },
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                                shape = MaterialTheme.shapes.extraSmall
                                            ) {
                                                Row(Modifier.padding(horizontal = 6.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Text(variant?.name() ?: "Original", style = MaterialTheme.typography.labelSmall)
                                                    Icon(Icons.Default.ArrowDropDown, null, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                                DropdownMenuItem(
                                                    text = { Text("Original") },
                                                    onClick = { onUpdateVariant(null); expanded = false }
                                                )
                                                availableVariants.filter { it.name() != "Original" }.forEach { v ->
                                                    DropdownMenuItem(
                                                        text = { Text(v.name()) },
                                                        onClick = { onUpdateVariant(v.id()); expanded = false }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // ACTION BUTTONS: Уменьшенные и выровненные по низу основной строки
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 8.dp)) {
                            if (!isLabel) {
                                TooltipBox(
                                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                    tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_edit_item_notes)) } },
                                    state = rememberTooltipState()
                                ) {
                                    IconButton(onClick = { showNotesField = !showNotesField }, modifier = Modifier.size(32.dp)) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Notes,
                                            contentDescription = stringResource(Res.string.tooltip_edit_item_notes),
                                            tint = if (notesText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }

                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                tooltip = { PlainTooltip { Text(stringResource(Res.string.tooltip_remove_item)) } },
                                state = rememberTooltipState()
                            ) {
                                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Default.RemoveCircleOutline, 
                                        stringResource(Res.string.setlist_item_remove), 
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (!isLabel) {
                        AnimatedVisibility(visible = showNotesField) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextField(
                                    value = notesText,
                                    onValueChange = { notesText = it },
                                    modifier = Modifier.weight(1f),
                                    placeholder = { Text("Item specific notes / directions...", fontSize = 12.sp) },
                                    textStyle = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = Color.Transparent,
                                        unfocusedContainerColor = Color.Transparent,
                                        focusedIndicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                                        unfocusedIndicatorColor = Color.Transparent
                                    ),
                                    keyboardOptions = KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { onUpdateNotes(notesText) })
                                )
                                if (notesText != (item.performanceNotes() ?: "")) {
                                    IconButton(onClick = { onUpdateNotes(notesText) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Default.Save, "Save notes", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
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
private fun AddSongDialog(
    songs: List<Song>,
    onDismiss: () -> Unit,
    onAdd: (Long) -> Unit,
    onCreateAndAdd: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredSongs = songs.filter { 
        it.title().contains(searchQuery, ignoreCase = true) || 
        (it.artist()?.contains(searchQuery, ignoreCase = true) == true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Song to Setlist") },
        text = {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(stringResource(Res.string.setlist_add_song_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    trailingIcon = { if (searchQuery.isNotEmpty()) IconButton(onClick = { searchQuery = "" }) { Icon(Icons.Default.Clear, null) } }
                )
                
                Spacer(Modifier.height(8.dp))

                if (filteredSongs.isEmpty() && searchQuery.isNotBlank()) {
                    TextButton(onClick = { onCreateAndAdd(searchQuery) }) {
                        Text("Create new song: \"$searchQuery\"")
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f)) {
                    itemsIndexed(filteredSongs) { _, song ->
                        ListItem(
                            headlineContent = { Text(song.title()) },
                            supportingContent = { song.artist()?.let { Text(it) } },
                            modifier = Modifier.clickable { onAdd(song.id()) }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.action_close)) }
        }
    )
}
