package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.LoveMusicPlayer
import com.example.data.audio.MusicPlayerState
import com.example.data.local.AlbumMemoryEntity
import com.example.data.local.AmoreDatabase
import com.example.data.local.AmorePreferences
import com.example.data.local.AmoreSettings
import com.example.data.local.LoveAnimationStyle
import com.example.data.local.LoveTrackEntity
import com.example.data.repository.AmoreRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AlbumCategory(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    MOMENTS("Moments"),
    DATES("Dates"),
    TRIPS("Trips"),
    ANNIVERSARY("Anniversary")
}

class AmoreViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AmoreDatabase.getInstance(application)
    private val repository = AmoreRepository(
        context = application,
        memoryDao = db.albumMemoryDao(),
        trackDao = db.loveTrackDao()
    )
    private val preferences = AmorePreferences(application)
    private val musicPlayer = LoveMusicPlayer(application, viewModelScope)

    val settings: StateFlow<AmoreSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AmoreSettings())

    val memories: StateFlow<List<AlbumMemoryEntity>> = repository.memoriesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tracks: StateFlow<List<LoveTrackEntity>> = repository.tracksFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playerState: StateFlow<MusicPlayerState> = musicPlayer.state

    private val _selectedCategory = MutableStateFlow(AlbumCategory.ALL)
    val selectedCategory: StateFlow<AlbumCategory> = _selectedCategory.asStateFlow()

    val filteredMemories: StateFlow<List<AlbumMemoryEntity>> = combine(
        memories,
        _selectedCategory
    ) { all, category ->
        when (category) {
            AlbumCategory.ALL -> all
            AlbumCategory.FAVORITES -> all.filter { it.isFavorite }
            else -> all.filter { it.category.equals(category.label, ignoreCase = true) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureSeededBuiltInTracks()
        }
        viewModelScope.launch {
            tracks.collectLatest { list ->
                musicPlayer.setPlaylist(list)
            }
        }
        viewModelScope.launch {
            settings.collectLatest { s ->
                musicPlayer.setModes(shuffle = s.shuffleEnabled, repeatOne = s.repeatOneEnabled)
            }
        }
    }

    fun selectCategory(category: AlbumCategory) {
        _selectedCategory.value = category
    }

    fun addPhotosFromStorage(uris: List<Uri>) {
        if (uris.isEmpty()) return
        val categoryLabel = when (val current = _selectedCategory.value) {
            AlbumCategory.ALL, AlbumCategory.FAVORITES -> AlbumCategory.MOMENTS.label
            else -> current.label
        }
        viewModelScope.launch {
            val count = repository.addPhotosFromPicker(uris, categoryLabel)
            if (count > 0) {
                _snackbarMessage.value = "Added $count memory photo${if (count > 1) "s" else ""} to your love album"
            } else {
                _snackbarMessage.value = "Could not import selected photos"
            }
        }
    }

    fun updateMemory(memory: AlbumMemoryEntity, title: String, note: String, category: String) {
        viewModelScope.launch {
            repository.updateMemory(
                memory.copy(
                    title = title.ifBlank { memory.title },
                    note = note.trim(),
                    category = category
                )
            )
            _snackbarMessage.value = "Love note saved"
        }
    }

    fun toggleMemoryFavorite(memory: AlbumMemoryEntity) {
        viewModelScope.launch {
            repository.updateMemory(memory.copy(isFavorite = !memory.isFavorite))
        }
    }

    fun deleteMemory(memory: AlbumMemoryEntity) {
        viewModelScope.launch {
            repository.deleteMemory(memory)
            _snackbarMessage.value = "Memory removed from album"
        }
    }

    fun addAudioTracksFromStorage(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val addedTracks = repository.addAudioTracksFromStorage(uris)
            if (addedTracks.isNotEmpty()) {
                musicPlayer.playTrack(addedTracks.first(), autoStart = true)
                _snackbarMessage.value = "Added & playing \"${addedTracks.first().title}\""
            } else {
                _snackbarMessage.value = "Could not read selected audio file"
            }
        }
    }

    fun updateTrackDetails(track: LoveTrackEntity, title: String, artist: String) {
        viewModelScope.launch {
            repository.updateTrack(
                track.copy(
                    title = title.ifBlank { track.title },
                    artist = artist.ifBlank { track.artist }
                )
            )
            _snackbarMessage.value = "Song details updated"
        }
    }

    fun playTrack(track: LoveTrackEntity) {
        musicPlayer.playTrack(track, autoStart = true)
    }

    fun togglePlayPause() {
        musicPlayer.togglePlayPause()
    }

    fun playNext() {
        musicPlayer.playNext()
    }

    fun playPrevious() {
        musicPlayer.playPrevious()
    }

    fun seekTo(positionMs: Long) {
        musicPlayer.seekTo(positionMs)
    }

    fun toggleShuffle() {
        viewModelScope.launch {
            preferences.setShuffle(!settings.value.shuffleEnabled)
        }
    }

    fun toggleRepeatOne() {
        viewModelScope.launch {
            preferences.setRepeatOne(!settings.value.repeatOneEnabled)
        }
    }

    fun toggleTrackFavorite(track: LoveTrackEntity) {
        viewModelScope.launch {
            repository.toggleTrackFavorite(track)
        }
    }

    fun deleteTrack(track: LoveTrackEntity) {
        viewModelScope.launch {
            repository.deleteTrack(track)
            _snackbarMessage.value = "Removed \"${track.title}\" from playlist"
        }
    }

    fun updateAlbumInfo(title: String, subtitle: String) {
        viewModelScope.launch {
            preferences.updateAlbumInfo(title, subtitle)
            _snackbarMessage.value = "Album details updated"
        }
    }

    fun updateLiveBannerMessage(message: String) {
        viewModelScope.launch {
            preferences.updateLiveBannerMessage(message)
        }
    }

    fun updateAnimationStyle(style: LoveAnimationStyle) {
        viewModelScope.launch {
            preferences.updateAnimationStyle(style)
        }
    }

    fun updateAnimationIntensity(intensity: Float) {
        viewModelScope.launch {
            preferences.updateAnimationIntensity(intensity)
        }
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
        musicPlayer.clearError()
    }

    override fun onCleared() {
        super.onCleared()
        musicPlayer.releasePlayer()
    }
}
