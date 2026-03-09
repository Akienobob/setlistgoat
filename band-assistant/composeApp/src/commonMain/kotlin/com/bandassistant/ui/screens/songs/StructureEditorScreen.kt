package com.bandassistant.ui.screens.songs

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import com.bandassistant.domain.SongSection
import com.bandassistant.infrastructure.di.ApplicationContext
import com.bandassistant.metronome.MetronomeEngine
import com.bandassistant.viewmodel.StructureEditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StructureEditorScreen(
    songId: Long,
    context: ApplicationContext,
    metronomeEngine: MetronomeEngine,
    onBack: () -> Unit
) {
    val viewModel = remember { 
        StructureEditorViewModel(
            context.structureService(), 
            context.songService(), 
            songId, 
            metronomeEngine
        ) 
    }
    val state by viewModel.state.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    
    val lazyListState = rememberLazyListState()
    var draggingItemIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableStateOf(0f) }

    var editingSection by remember { mutableStateOf<SongSection?>(null) }

    if (editingSection != null) {
        SectionEditDialog(
            section = editingSection!!,
            onDismiss = { editingSection = null },
            onSave = { updated ->
                viewModel.updateSection(updated)
                editingSection = null
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { 
                    val title = (state as? StructureEditorViewModel.State.Success)?.songTitle ?: "Structure"
                    Text(title, color = MaterialTheme.colorScheme.onSurface) 
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.togglePlay() }) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                            contentDescription = if (isPlaying) "Stop" else "Play",
                            tint = if (isPlaying) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                        )
                    }
                    
                    TextButton(onClick = viewModel::addSection) {
                        Text("ADD SECTION", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }

                    TextButton(onClick = onBack) {
                        Text("DONE", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(modifier = Modifier.fillMaxWidth().widthIn(max = 800.dp)) {
                
                if (state is StructureEditorViewModel.State.Success) {
                    val s = state as StructureEditorViewModel.State.Success
                    val totalSections = s.sections.size
                    val incompleteCount = s.sections.count { 
                        it.measureCount() == null || it.tsNumerator() == null || it.tsDenominator() == null 
                    }
                    
                    val totalSeconds = s.sections.filter { it.measureCount() != null }.sumOf { 
                        val bpm = s.bpm.toDouble()
                        val bars = it.measureCount() ?: 0
                        val num = it.tsNumerator() ?: 4
                        (bars * num * 60.0) / bpm
                    }
                    val minutes = (totalSeconds / 60).toInt()
                    val seconds = (totalSeconds % 60).toInt()
                    val durationText = "${minutes}:${seconds.toString().padStart(2, '0')}"

                    Surface(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f), 
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        shape = MaterialTheme.shapes.medium
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (incompleteCount == 0 && totalSections > 0) Icons.Default.Timer else Icons.Default.Warning,
                                contentDescription = null,
                                tint = if (totalSections == 0 || incompleteCount > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = when {
                                        totalSections == 0 -> "No sections yet"
                                        incompleteCount > 0 -> "Estimated duration: $durationText"
                                        else -> "Total duration: $durationText"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (incompleteCount > 0) {
                                    Text(
                                        "$incompleteCount sections need timing data",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (val s = state) {
                        is StructureEditorViewModel.State.Loading ->
                            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))

                        is StructureEditorViewModel.State.Error ->
                            Text("Error: ${s.message}", color = MaterialTheme.colorScheme.error, modifier = Modifier.align(Alignment.Center))

                        is StructureEditorViewModel.State.Success -> {
                            if (s.sections.isEmpty()) {
                                Text("No sections. Tap ADD SECTION to start.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), modifier = Modifier.align(Alignment.Center))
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
                                                    viewModel.moveSection(currentDraggingIndex, targetItem.index)
                                                    draggingItemIndex = targetItem.index
                                                    dragOffset = 0f
                                                }
                                            },
                                            onDragEnd = {
                                                draggingItemIndex = null
                                                dragOffset = 0f
                                                viewModel.commitReorder()
                                            },
                                            onDragCancel = {
                                                draggingItemIndex = null
                                                dragOffset = 0f
                                            }
                                        )
                                    }
                                ) {
                                    itemsIndexed(s.sections, key = { _, sec -> sec.id() }) { index, section ->
                                        val isDragging = index == draggingItemIndex
                                        
                                        Box(Modifier.animateItem().zIndex(if (isDragging) 1f else 0f)) {
                                            SectionCard(
                                                section = section,
                                                isDragging = isDragging,
                                                dragOffset = if (isDragging) dragOffset else 0f,
                                                isFirst = index == 0,
                                                isLast = index == s.sections.size - 1,
                                                onEdit = { editingSection = section },
                                                onDuplicate = { viewModel.duplicateSection(section.id()) },
                                                onMoveUp = { viewModel.moveUp(section.id()) },
                                                onMoveDown = { viewModel.moveDown(section.id()) },
                                                onDelete = { viewModel.deleteSection(section.id()) }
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

    DisposableEffect(Unit) { onDispose { viewModel.dispose() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SectionCard(
    section: SongSection,
    isDragging: Boolean = false,
    dragOffset: Float = 0f,
    isFirst: Boolean,
    isLast: Boolean,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val isIncomplete = section.measureCount() == null || section.tsNumerator() == null || section.tsDenominator() == null
    val elevation by animateDpAsState(if (isDragging) 8.dp else 0.dp)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation, shape = MaterialTheme.shapes.medium)
            .graphicsLayer { translationY = dragOffset }
            .clickable(onClick = onEdit),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) 
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f) 
                else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                tooltip = { PlainTooltip { Text("Long press to drag and reorder") } },
                state = rememberTooltipState()
            ) {
                Icon(
                    Icons.Default.Reorder, 
                    contentDescription = "Drag to reorder",
                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    modifier = Modifier.padding(end = 12.dp).size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = if (isIncomplete) MaterialTheme.colorScheme.error.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            section.type().displayName().uppercase(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = if (isIncomplete) Color.White else MaterialTheme.colorScheme.primary
                        )
                    }
                    if (section.label().isNotBlank() && section.label() != section.type().displayName()) {
                        Spacer(Modifier.width(8.dp))
                        Text(section.label(), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    }
                }
                
                Spacer(Modifier.height(8.dp))
                
                if (isIncomplete) {
                    Text("Incomplete musical data", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error.copy(alpha = 0.8f))
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.MusicNote, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${section.measureCount()} bars  •  ${section.tsNumerator()}/${section.tsDenominator()}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Duplicate this section") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = onDuplicate) {
                        Icon(Icons.Default.ContentCopy, "Duplicate", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
                    }
                }
                
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Move Up") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = onMoveUp, enabled = !isFirst) {
                        Icon(Icons.Default.ArrowUpward, "Up", modifier = Modifier.size(18.dp), tint = if (isFirst) Color.Gray else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    }
                }

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Move Down") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = onMoveDown, enabled = !isLast) {
                        Icon(Icons.Default.ArrowDownward, "Down", modifier = Modifier.size(18.dp), tint = if (isLast) Color.Gray else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                    }
                }

                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = { PlainTooltip { Text("Delete section") } },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Default.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.error.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SectionEditDialog(
    section: SongSection,
    onDismiss: () -> Unit,
    onSave: (SongSection) -> Unit
) {
    var type by remember { mutableStateOf(section.type()) }
    var customName by remember { mutableStateOf(if (type is SongSection.SectionType.Custom) (type as SongSection.SectionType.Custom).name() else "") }
    var label by remember { mutableStateOf(section.label()) }
    var bars by remember { mutableStateOf(section.measureCount()?.toString() ?: "") }
    var tsNum by remember { mutableStateOf(section.tsNumerator()?.toString() ?: "4") }
    var tsDen by remember { mutableStateOf(section.tsDenominator()?.toString() ?: "4") }
    var lyrics by remember { mutableStateOf(section.lyrics() ?: "") }
    var notes by remember { mutableStateOf(section.notes() ?: "") }

    val sectionTypes = listOf(
        SongSection.SectionType.Intro(),
        SongSection.SectionType.Verse(),
        SongSection.SectionType.Chorus(),
        SongSection.SectionType.Bridge(),
        SongSection.SectionType.Outro(),
        SongSection.SectionType.Custom("Custom")
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Section") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text("Section Type", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(sectionTypes) { t ->
                            val isSelected = (t::class == type::class)
                            FilterChip(
                                selected = isSelected,
                                onClick = { 
                                    type = t
                                    if (label == section.type().displayName() || label.isBlank()) {
                                        label = t.displayName()
                                    }
                                },
                                label = { Text(if (t is SongSection.SectionType.Custom) "Custom" else t.displayName()) }
                            )
                        }
                    }
                }

                if (type is SongSection.SectionType.Custom) {
                    item {
                        OutlinedTextField(
                            value = customName,
                            onValueChange = { customName = it },
                            label = { Text("Custom Type Name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Display Label") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = bars,
                            onValueChange = { if (it.all { c -> c.isDigit() }) bars = it },
                            label = { Text("Bars") },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = tsNum,
                            onValueChange = { if (it.all { c -> c.isDigit() }) tsNum = it },
                            label = { Text("Num.") },
                            modifier = Modifier.weight(0.7f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        Text("/", modifier = Modifier.align(Alignment.CenterVertically))
                        OutlinedTextField(
                            value = tsDen,
                            onValueChange = { if (it.all { c -> c.isDigit() }) tsDen = it },
                            label = { Text("Den.") },
                            modifier = Modifier.weight(0.7f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                }
                
                item {
                    OutlinedTextField(
                        value = lyrics,
                        onValueChange = { lyrics = it },
                        label = { Text("Lyrics Cue") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
                
                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Notes") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalType = if (type is SongSection.SectionType.Custom) {
                        SongSection.SectionType.Custom(customName.ifBlank { "Custom" })
                    } else {
                        type
                    }

                    val finalSection = SongSection(
                        section.id(),
                        section.songId(),
                        finalType,
                        label,
                        section.orderIndex(),
                        bars.toIntOrNull(),
                        tsNum.toIntOrNull(),
                        tsDen.toIntOrNull(),
                        section.keyOverride(),
                        lyrics,
                        notes
                    )
                    onSave(finalSection)
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
