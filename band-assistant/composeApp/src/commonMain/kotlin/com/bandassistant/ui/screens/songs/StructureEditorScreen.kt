package com.bandassistant.ui.screens.songs

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.bandassistant.domain.SongSection
import com.bandassistant.infrastructure.di.ApplicationContext
import com.bandassistant.metronome.MetronomeEngine
import com.bandassistant.ui.components.ChordLyricsView
import com.bandassistant.viewmodel.StructureEditorViewModel
import com.bandassistant.util.ChordProcessor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StructureEditorScreen(
    songId: Long,
    variantId: Long? = null,
    context: ApplicationContext,
    metronomeEngine: MetronomeEngine,
    onBack: () -> Unit
) {
    val viewModel = remember(songId, variantId) { 
        StructureEditorViewModel(
            context.structureService(), 
            context.songService(), 
            context.variantService(),
            songId, 
            variantId,
            metronomeEngine
        ) 
    }
    val state by viewModel.state.collectAsState()
    val isPlaying by viewModel.isPlaying.collectAsState()
    
    var isEditMode by remember { mutableStateOf(false) }
    val lazyListState = rememberLazyListState()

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
                    val s = state as? StructureEditorViewModel.State.Success
                    Column {
                        Text(s?.songTitle ?: "Structure", color = MaterialTheme.colorScheme.onSurface, fontSize = 18.sp)
                        if (s != null) {
                            val currentKey = if (s.transposition == 0) s.key else ChordProcessor.transpose(s.key, s.transposition)
                            Text("Key: $currentKey ${if (s.transposition != 0) "(${if (s.transposition > 0) "+" else ""}${s.transposition})" else ""}", 
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = MaterialTheme.colorScheme.onSurface)
                    }
                },
                actions = {
                    if (state is StructureEditorViewModel.State.Success) {
                        val s = state as StructureEditorViewModel.State.Success
                        
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text("Transpose Down") } },
                            state = rememberTooltipState()
                        ) {
                            IconButton(onClick = { viewModel.transpose(-1) }) {
                                Icon(Icons.Default.Remove, null, tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text("Transpose Up") } },
                            state = rememberTooltipState()
                        ) {
                            IconButton(onClick = { viewModel.transpose(1) }) {
                                Icon(Icons.Default.Add, null, tint = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        if (s.transposition != 0) {
                            TooltipBox(
                                positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                                tooltip = { PlainTooltip { Text("Save new Key to Song") } },
                                state = rememberTooltipState()
                            ) {
                                IconButton(onClick = { viewModel.saveTransposition() }) {
                                    Icon(Icons.Default.Save, null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }

                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text(if (isEditMode) "Switch to View Mode" else "Switch to Edit Mode") } },
                            state = rememberTooltipState()
                        ) {
                            IconButton(onClick = { isEditMode = !isEditMode }) {
                                Icon(if (isEditMode) Icons.Default.Visibility else Icons.Default.Edit, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    TooltipBox(
                        positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                        tooltip = { PlainTooltip { Text(if (isPlaying) "Stop" else "Play Metronome") } },
                        state = rememberTooltipState()
                    ) {
                        IconButton(onClick = { viewModel.togglePlay() }) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = if (isPlaying) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    
                    if (isEditMode) {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = { PlainTooltip { Text("Add Section") } },
                            state = rememberTooltipState()
                        ) {
                            IconButton(onClick = viewModel::addSection) {
                                Icon(Icons.Default.AddCircleOutline, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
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
                                Text("No sections. Switch to EDIT and tap + to start.", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f), modifier = Modifier.align(Alignment.Center))
                            } else {
                                val verseNumbers = mutableMapOf<Int, Int>()
                                var verseCounter = 1
                                s.sections.forEachIndexed { idx, section ->
                                    if (section.type() is SongSection.SectionType.Verse) {
                                        verseNumbers[idx] = verseCounter++
                                    }
                                }

                                LazyColumn(
                                    state = lazyListState,
                                    contentPadding = PaddingValues(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    itemsIndexed(s.sections, key = { index, _ -> index }) { index, section ->
                                        SectionCard(
                                            section = section,
                                            verseNumber = verseNumbers[index],
                                            isEditMode = isEditMode,
                                            transposition = s.transposition,
                                            isFirst = index == 0,
                                            isLast = index == s.sections.size - 1,
                                            onEdit = { if (isEditMode) editingSection = section },
                                            onDuplicate = { viewModel.duplicateSection(index) },
                                            onMoveUp = { viewModel.moveUp(index) },
                                            onMoveDown = { viewModel.moveDown(index) },
                                            onDelete = { viewModel.deleteSection(index) }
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

    DisposableEffect(Unit) { onDispose { viewModel.dispose() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SectionCard(
    section: SongSection,
    verseNumber: Int?,
    isEditMode: Boolean,
    transposition: Int,
    isFirst: Boolean,
    isLast: Boolean,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val isIncomplete = section.measureCount() == null || section.tsNumerator() == null || section.tsDenominator() == null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = isEditMode, onClick = onEdit),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = if (isIncomplete) MaterialTheme.colorScheme.error.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                    shape = MaterialTheme.shapes.small
                ) {
                    val typeDisplayName = section.type().displayName().uppercase()
                    val textToShow = if (verseNumber != null) "$verseNumber. $typeDisplayName" else typeDisplayName
                    Text(
                        text = textToShow,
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
                
                if (isEditMode) {
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDuplicate, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f))
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.DeleteOutline, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                    }
                }
            }
            
            Spacer(Modifier.height(12.dp))
            
            val lyrics = section.lyrics() ?: ""
            if (lyrics.isNotBlank()) {
                val displayText = if (transposition != 0) ChordProcessor.transpose(lyrics, transposition) else lyrics
                if (isEditMode) {
                    Text(displayText, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f))
                } else {
                    ChordLyricsView(text = displayText)
                }
            }

            if (!section.notes().isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Info, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f))
                    Spacer(Modifier.width(6.dp))
                    Text(text = section.notes()!!, style = MaterialTheme.typography.bodySmall, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                }
            }

            if (isEditMode) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isIncomplete) {
                        Text("Timing needed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
                    } else {
                        Text(
                            text = "${section.measureCount()} bars  •  ${section.tsNumerator()}/${section.tsDenominator()}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onMoveUp, enabled = !isFirst, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.ArrowUpward, null, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = onMoveDown, enabled = !isLast, modifier = Modifier.size(24.dp)) {
                        Icon(Icons.Default.ArrowDownward, null, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
        SongSection.SectionType.Solo(),
        SongSection.SectionType.Instrumental(),
        SongSection.SectionType.Modulation(),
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
                    FlowRow(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        sectionTypes.forEach { t ->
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
                        label = { Text("Lyrics & Chords (use [Am])") },
                        placeholder = { Text("Example: [Am]Hello [F]world") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 5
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
