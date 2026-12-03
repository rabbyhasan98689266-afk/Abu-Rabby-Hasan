package com.example.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.example.data.local.LoveTrackEntity
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class MusicPlayerState(
    val currentTrack: LoveTrackEntity? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatOneEnabled: Boolean = false,
    val errorMessage: String? = null
)

class LoveMusicPlayer(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val _state = MutableStateFlow(MusicPlayerState())
    val state: StateFlow<MusicPlayerState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var playlist: List<LoveTrackEntity> = emptyList()
    private var tickerJob: Job? = null

    fun setPlaylist(tracks: List<LoveTrackEntity>) {
        playlist = tracks
        val current = _state.value.currentTrack
        if (current == null && tracks.isNotEmpty()) {
            _state.update {
                it.copy(
                    currentTrack = tracks.first(),
                    durationMs = tracks.first().durationMs
                )
            }
        } else if (current != null) {
            val updated = tracks.firstOrNull { it.id == current.id }
            if (updated != null) {
                _state.update { it.copy(currentTrack = updated) }
            } else if (tracks.isNotEmpty()) {
                playTrack(tracks.first(), autoStart = _state.value.isPlaying)
            } else {
                stopAndReset()
            }
        }
    }

    fun setModes(shuffle: Boolean, repeatOne: Boolean) {
        _state.update { it.copy(shuffleEnabled = shuffle, repeatOneEnabled = repeatOne) }
    }

    fun playTrack(track: LoveTrackEntity, autoStart: Boolean = true) {
        releasePlayer()
        _state.update {
            it.copy(
                currentTrack = track,
                positionMs = 0L,
                durationMs = track.durationMs,
                isPlaying = false,
                errorMessage = null
            )
        }

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                val uriString = track.sourceUri
                if (uriString.startsWith("content://") || uriString.startsWith("file://")) {
                    setDataSource(context, Uri.parse(uriString))
                } else {
                    val file = File(uriString)
                    setDataSource(file.absolutePath)
                }

                setOnPreparedListener { player ->
                    val actualDuration = player.duration.toLong().coerceAtLeast(track.durationMs)
                    _state.update { it.copy(durationMs = actualDuration) }
                    if (autoStart) {
                        player.start()
                        _state.update { it.copy(isPlaying = true) }
                        startTicker()
                    }
                }

                setOnCompletionListener {
                    if (_state.value.repeatOneEnabled) {
                        seekTo(0L)
                        start()
                        _state.update { it.copy(isPlaying = true, positionMs = 0L) }
                    } else {
                        playNext()
                    }
                }

                setOnErrorListener { _, _, _ ->
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            errorMessage = "Unable to play this audio file from storage."
                        )
                    }
                    true
                }

                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            _state.update {
                it.copy(
                    isPlaying = false,
                    errorMessage = "Audio file could not be opened: ${e.localizedMessage ?: "unknown error"}"
                )
            }
        }
    }

    fun togglePlayPause() {
        val current = _state.value.currentTrack ?: playlist.firstOrNull() ?: return
        val mp = mediaPlayer
        if (mp == null) {
            playTrack(current, autoStart = true)
            return
        }
        try {
            if (mp.isPlaying) {
                mp.pause()
                stopTicker()
                _state.update { it.copy(isPlaying = false) }
            } else {
                mp.start()
                _state.update { it.copy(isPlaying = true, errorMessage = null) }
                startTicker()
            }
        } catch (_: IllegalStateException) {
            playTrack(current, autoStart = true)
        }
    }

    fun playNext() {
        if (playlist.isEmpty()) return
        val current = _state.value.currentTrack
        val nextTrack = if (_state.value.shuffleEnabled && playlist.size > 1) {
            val candidates = playlist.filter { it.id != current?.id }
            candidates.random()
        } else {
            val idx = playlist.indexOfFirst { it.id == current?.id }
            if (idx == -1 || idx + 1 >= playlist.size) playlist.first() else playlist[idx + 1]
        }
        playTrack(nextTrack, autoStart = true)
    }

    fun playPrevious() {
        if (playlist.isEmpty()) return
        if (_state.value.positionMs > 3000L) {
            seekTo(0L)
            return
        }
        val current = _state.value.currentTrack
        val idx = playlist.indexOfFirst { it.id == current?.id }
        val prevTrack = if (idx <= 0) playlist.last() else playlist[idx - 1]
        playTrack(prevTrack, autoStart = true)
    }

    fun seekTo(positionMs: Long) {
        val mp = mediaPlayer ?: return
        try {
            val clamped = positionMs.coerceIn(0L, _state.value.durationMs.coerceAtLeast(1L))
            mp.seekTo(clamped.toInt())
            _state.update { it.copy(positionMs = clamped) }
        } catch (_: IllegalStateException) {
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                val mp = mediaPlayer
                if (mp != null && _state.value.isPlaying) {
                    try {
                        if (mp.isPlaying) {
                            _state.update { it.copy(positionMs = mp.currentPosition.toLong()) }
                        }
                    } catch (_: IllegalStateException) {
                    }
                }
                delay(200L)
            }
        }
    }

    private fun stopTicker() {
        tickerJob?.cancel()
        tickerJob = null
    }

    private fun stopAndReset() {
        releasePlayer()
        _state.value = MusicPlayerState(
            shuffleEnabled = _state.value.shuffleEnabled,
            repeatOneEnabled = _state.value.repeatOneEnabled
        )
    }

    fun releasePlayer() {
        stopTicker()
        mediaPlayer?.let { mp ->
            try {
                if (mp.isPlaying) mp.stop()
            } catch (_: IllegalStateException) {
            }
            try {
                mp.release()
            } catch (_: Exception) {
            }
        }
        mediaPlayer = null
    }
}
