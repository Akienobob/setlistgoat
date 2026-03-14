package com.bandassistant.viewmodel

import com.bandassistant.domain.Song
import com.bandassistant.domain.SongVariant
import com.bandassistant.domain.SongSection
import com.bandassistant.service.SongService
import com.bandassistant.service.VariantService
import com.bandassistant.service.StructureService
import com.bandassistant.service.SettingsService
import com.bandassistant.service.DuplicateSongException
import com.bandassistant.util.LyricsParser
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class SongEditorViewModel(
    private val songService: SongService,
    private val variantService: VariantService,
    private val structureService: StructureService,
    private val settingsService: SettingsService,
    private val songId: Long? = null
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    data class FormState(
        val title: String = "",
        val artist: String = "",
        val bpm: String = "",
        val key: String = "",
        val notes: String = "",
        val status: String = "READY",
        val energyLevel: Int = 5,
        val duration: String = "", // MM:SS format
        val variants: List<SongVariant> = emptyList(),
        val allArtists: List<String> = emptyList(),
        val useAsDefaultArtist: Boolean = false,
        val isLoading: Boolean = false,
        val isSaved: Boolean = false,
        val navigateToStructure: Long? = null,
        val navigateToNew: Boolean = false,
        val error: String? = null,
        val duplicateWarning: DuplicateWarning? = null,
        val parsedSections: List<LyricsParser.ParsedSection> = emptyList()
    ) {
        val isValid get() = title.isNotBlank()
        val bpmInt  get() = bpm.toIntOrNull()
        
        val durationSeconds: Int? get() = try {
            if (duration.isBlank()) null
            else {
                val parts = duration.split(":")
                if (parts.size == 2) {
                    val m = parts[0].toIntOrNull() ?: 0
                    val s = parts[1].toIntOrNull() ?: 0
                    m * 60 + s
                } else {
                    duration.toIntOrNull()
                }
            }
        } catch (e: Exception) { null }
    }

    data class DuplicateWarning(
        val message: String,
        val existingSongId: Long,
        val canCreateVariant: Boolean
    )

    private val _form = MutableStateFlow(FormState())
    val form: StateFlow<FormState> = _form.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        scope.launch {
            val artists = songService.getAllUniqueArtists()
            val defaultArtist = settingsService.getSetting("app.defaultArtist", "")
            val isDefaultEnabled = settingsService.getBoolean("app.useDefaultArtist", false)
            
            _form.update { it.copy(
                allArtists = artists,
                artist = if (songId == null && isDefaultEnabled) defaultArtist else it.artist,
                useAsDefaultArtist = isDefaultEnabled
            ) }
            
            if (songId != null && songId > 0) loadSong(songId)
        }
    }

    fun onTitleChanged(v: String)  { _form.update { it.copy(title = v, error = null, duplicateWarning = null) } }
    fun onArtistChanged(v: String) { _form.update { it.copy(artist = v, duplicateWarning = null) } }
    fun onBpmChanged(v: String)    { _form.update { it.copy(bpm = v, duplicateWarning = null) } }
    fun onKeyChanged(v: String)    { _form.update { it.copy(key = v, duplicateWarning = null) } }
    fun onNotesChanged(v: String)  { _form.update { it.copy(notes = v) } }
    fun onStatusChanged(v: String) { _form.update { it.copy(status = v) } }
    fun onEnergyLevelChanged(v: Int) { _form.update { it.copy(energyLevel = v) } }
    fun onDurationChanged(v: String) { 
        // Allow digits and colon
        val filtered = v.filter { it.isDigit() || it == ':' }
        _form.update { it.copy(duration = filtered) } 
    }
    
    fun onDefaultArtistToggled(enabled: Boolean) {
        _form.update { it.copy(useAsDefaultArtist = enabled) }
        settingsService.saveBoolean("app.useDefaultArtist", enabled)
    }

    fun parseLyrics() {
        val notes = _form.value.notes
        if (notes.isBlank()) return
        val sections = LyricsParser.parse(notes)
        _form.update { it.copy(parsedSections = sections) }
    }

    fun clearParsedSections() {
        _form.update { it.copy(parsedSections = emptyList()) }
    }

    enum class SaveAction { EXIT, STRUCTURE, NEW }

    fun save(action: SaveAction = SaveAction.EXIT) {
        val f = _form.value
        if (!f.isValid) { _form.update { it.copy(error = "Title is required") }; return }
        
        if (f.useAsDefaultArtist) settingsService.saveSetting("app.defaultArtist", f.artist)

        scope.launch {
            _form.update { it.copy(isLoading = true, error = null, duplicateWarning = null) }
            runCatching {
                val id = if (songId == null || songId <= 0) {
                    val created = songService.createSong(
                        f.title, 
                        f.artist.ifBlank { null }, 
                        f.bpmInt, 
                        f.key.ifBlank { null }, 
                        f.notes.ifBlank { null }
                    )
                    // After creating, we update with the new smart fields
                    // (Or we could have updated SongService.createSong, but this is safer for now)
                    songService.updateSong(
                        created.withStatus(f.status)
                            .withEnergyLevel(f.energyLevel)
                            .withDuration(f.durationSeconds)
                    )
                    created.id()
                } else {
                    val existing = songService.getSongById(songId)
                    val updated = songService.updateSong(
                        existing.withTitle(f.title).withArtist(f.artist.ifBlank { null })
                            .withBpm(f.bpmInt).withKey(f.key.ifBlank { null }).withNotes(f.notes.ifBlank { null })
                            .withStatus(f.status).withEnergyLevel(f.energyLevel).withDuration(f.durationSeconds)
                    )
                    updated.id()
                }

                if (f.parsedSections.isNotEmpty()) {
                    val variants = variantService.getVariantsForSong(id)
                    val original = variants.find { it.name().equals("Original", ignoreCase = true) }
                    if (original != null) saveParsedSectionsToVariant(id, original.id(), f.parsedSections)
                }
                id
            }
                .onSuccess { id -> 
                    _form.update { it.copy(isLoading = false, isSaved = (action == SaveAction.EXIT), 
                        navigateToStructure = if (action == SaveAction.STRUCTURE) id else null,
                        navigateToNew = (action == SaveAction.NEW), parsedSections = emptyList()) }
                    if (action == SaveAction.NEW) loadInitialData()
                }
                .onFailure { e -> handleSaveFailure(e) }
        }
    }

    private fun handleSaveFailure(e: Throwable) {
        if (e is DuplicateSongException) {
            _form.update { it.copy(isLoading = false, duplicateWarning = DuplicateWarning(
                message = e.message ?: "Duplicate found", existingSongId = e.existingSong.id(), canCreateVariant = e.isSuggestVariant
            )) }
        } else {
            _form.update { it.copy(isLoading = false, error = e.message ?: "Save failed") } 
        }
    }

    fun createVariantFromDuplicate() {
        val warning = _form.value.duplicateWarning ?: return
        val f = _form.value
        scope.launch {
            _form.update { it.copy(isLoading = true) }
            runCatching {
                val variantName = listOfNotNull(f.key.ifBlank { null }, f.bpm.ifBlank { null }).joinToString(" ").ifBlank { "Alternative" }
                val variant = SongVariant.create(warning.existingSongId, variantName)
                    .withBpmOverride(f.bpmInt).withKeyOverride(f.key.ifBlank { null }).withNotes(f.notes.ifBlank { null })
                    .withDuration(f.durationSeconds)
                val saved = variantService.saveVariant(variant)
                if (f.parsedSections.isNotEmpty()) saveParsedSectionsToVariant(warning.existingSongId, saved.id(), f.parsedSections)
            }.onSuccess { _form.update { it.copy(isLoading = false, isSaved = true) } }
             .onFailure { e -> _form.update { it.copy(isLoading = false, error = e.message) } }
        }
    }

    private fun saveParsedSectionsToVariant(songId: Long, variantId: Long, parsed: List<LyricsParser.ParsedSection>) {
        val newSections = parsed.map { SongSection(0, songId, it.type, it.label, 0, 8, 4, 4, null, it.lyrics, null) }
        structureService.overwriteStructure(songId, variantId, newSections)
    }

    fun updateVariant(variant: SongVariant) {
        scope.launch { runCatching { variantService.updateVariant(variant) }.onSuccess { songId?.let { loadSong(it) } } }
    }

    fun updateVariantWithMagicParse(variant: SongVariant) {
        val lyrics = variant.notes() ?: ""
        if (lyrics.isBlank()) return
        scope.launch {
            runCatching {
                variantService.updateVariant(variant)
                val parsed = LyricsParser.parse(lyrics)
                if (parsed.isNotEmpty()) saveParsedSectionsToVariant(variant.songId(), variant.id(), parsed)
            }.onSuccess { songId?.let { loadSong(it) } }
        }
    }

    fun deleteVariant(variantId: Long) {
        val id = songId ?: return
        scope.launch {
            runCatching { 
                variantService.deleteVariant(variantId)
                val remaining = variantService.getVariantsForSong(id)
                if (remaining.size == 1 && !remaining[0].name().equals("Original", ignoreCase = true)) {
                    variantService.updateVariant(remaining[0].withName("Original"))
                }
            }.onSuccess { loadSong(id) }
        }
    }

    private fun formatDuration(seconds: Int?): String {
        if (seconds == null || seconds == 0) return ""
        val m = seconds / 60
        val s = seconds % 60
        return "${m}:${s.toString().padStart(2, '0')}"
    }

    fun promoteVariantToMain(variant: SongVariant) {
        val id = songId ?: return
        scope.launch {
            runCatching {
                val song = songService.getSongById(id)
                songService.updateSong(song.withBpm(variant.bpmOverride() ?: song.bpm())
                    .withKey(variant.keyOverride() ?: song.key()).withNotes(variant.notes() ?: song.notes())
                    .withDuration(variant.durationSeconds() ?: song.durationSeconds()))
                
                val allVariants = variantService.getVariantsForSong(id)
                val original = allVariants.find { it.name().equals("Original", ignoreCase = true) }
                
                if (original != null) {
                    variantService.updateVariant(original.withStructure(variant.structureJson())
                        .withDuration(variant.durationSeconds()))
                    if (original.id() != variant.id()) variantService.deleteVariant(variant.id())
                } else {
                    variantService.updateVariant(variant.withName("Original"))
                }
            }.onSuccess { loadSong(id) }
        }
    }

    fun addVariant(name: String) {
        songId?.let { id -> scope.launch { runCatching { variantService.createVariant(id, name) }.onSuccess { loadSong(id) } } }
    }

    private fun loadSong(id: Long) {
        scope.launch {
            _form.update { it.copy(isLoading = true) }
            runCatching { Pair(songService.getSongById(id), variantService.getVariantsForSong(id)) }
                .onSuccess { (song, variants) ->
                    _form.update { it.copy(
                        title = song.title(), 
                        artist = song.artist() ?: "", 
                        bpm = song.bpm()?.toString() ?: "",
                        key = song.key() ?: "", 
                        notes = song.notes() ?: "",
                        status = song.status() ?: "READY",
                        energyLevel = song.energyLevel() ?: 5,
                        duration = formatDuration(song.durationSeconds()),
                        variants = variants, 
                        isLoading = false
                    ) }
                }
                .onFailure { e -> _form.update { it.copy(isLoading = false, error = e.message ?: "Load failed") } }
        }
    }

    fun dispose() = scope.cancel()
}
