package com.bandassistant.ui.screens.songs

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.bandassistant.service.SongService
import com.bandassistant.viewmodel.AppViewModel
import com.bandassistant.viewmodel.SongEditorViewModel

private val MUSICAL_KEYS = listOf(
    "C", "C#", "Db", "D", "D#", "Eb", "E", "F", "F#", "Gb", "G", "G#", "Ab", "A", "A#", "Bb", "B",
    "Cm", "C#m", "Dm", "D#m", "Ebm", "Em", "Fm", "F#m", "Gm", "G#m", "Am", "A#m", "Bbm", "Bm"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongEditorScreen(
    songId: Long?,
    appViewModel: AppViewModel,
    onBack: () -> Unit
) {
    val viewModel = remember { SongEditorViewModel(appViewModel.context.songService(), songId) }
    val form by viewModel.form.collectAsState()

    LaunchedEffect(form.isSaved) {
        if (form.isSaved) {
            appViewModel.songLibraryViewModel.refresh()
            onBack()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = { Text(if (songId == null || songId == 0L) "New Song" else "Edit Song", color = MaterialTheme.colorScheme.onSurface) },
                navigationIcon = { 
                    TextButton(onClick = onBack) { 
                        Text("← Back", color = MaterialTheme.colorScheme.primary) 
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
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = form.title,
                onValueChange = { viewModel.onTitleChanged(it) },
                label = { Text("Title *") },
                isError = form.error != null && form.title.isBlank(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                )
            )

            OutlinedTextField(
                value = form.artist,
                onValueChange = { viewModel.onArtistChanged(it) },
                label = { Text("Artist") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                )
            )

            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = form.bpm,
                    onValueChange = { if (it.all { c -> c.isDigit() }) viewModel.onBpmChanged(it) },
                    label = { Text("BPM") },
                    placeholder = { Text("e.g. 120") },
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = MaterialTheme.colorScheme.onSurface,
                        unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                    )
                )

                KeyDropdown(
                    selected = form.key,
                    onSelected = { viewModel.onKeyChanged(it) },
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = form.notes,
                onValueChange = { viewModel.onNotesChanged(it) },
                label = { Text("Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                )
            )

            if (form.error != null) {
                Text(
                    text = form.error!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }

            Spacer(Modifier.height(8.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Button(
                    onClick = { viewModel.save() },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    enabled = form.isValid && !form.isLoading,
                    shape = MaterialTheme.shapes.medium
                ) {
                    if (form.isLoading) CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    else Text("Save & Back to List", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }

                ElevatedButton(
                    onClick = {
                        viewModel.save { newId ->
                            appViewModel.replace(AppViewModel.Screen.StructureEditor(newId))
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    enabled = form.isValid && !form.isLoading,
                    shape = MaterialTheme.shapes.medium,
                    colors = ButtonDefaults.elevatedButtonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                ) {
                    Text("Save & Setup Structure", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    DisposableEffect(Unit) { onDispose { viewModel.dispose() } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KeyDropdown(selected: String, onSelected: (String) -> Unit, modifier: Modifier = Modifier) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            label = { Text("Key") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface
            )
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("—") },
                onClick = { onSelected(""); expanded = false }
            )
            MUSICAL_KEYS.forEach { key ->
                DropdownMenuItem(
                    text = { Text(key) },
                    onClick = { onSelected(key); expanded = false }
                )
            }
        }
    }
}
