package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.audio.RomanticSynthGenerator
import com.example.data.local.AlbumMemoryDao
import com.example.data.local.AlbumMemoryEntity
import com.example.data.local.LoveTrackDao
import com.example.data.local.LoveTrackEntity
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class AmoreRepository(
    private val context: Context,
    private val memoryDao: AlbumMemoryDao,
    private val trackDao: LoveTrackDao
) {
    val memoriesFlow: Flow<List<AlbumMemoryEntity>> = memoryDao.observeAllMemories()
    val tracksFlow: Flow<List<LoveTrackEntity>> = trackDao.observeAllTracks()

    suspend fun ensureSeededBuiltInTracks() = withContext(Dispatchers.IO) {
        val specsAndFiles = RomanticSynthGenerator.ensureBuiltInTracks(context)
        if (trackDao.countTracks() == 0) {
            val entities = specsAndFiles.map { (spec, file) ->
                LoveTrackEntity(
                    title = spec.title,
                    artist = spec.artist,
                    sourceUri = file.absolutePath,
                    durationMs = spec.durationMs,
                    isBuiltIn = true,
                    isFavorite = true
                )
            }
            trackDao.insertTracks(entities)
        }
    }

    /**
     * Copies photos chosen via Android Photo Picker into app-private storage (`filesDir/album_photos`)
     * so the user's phone-picked memories stay permanently accessible offline across reboots.
     */
    suspend fun addPhotosFromPicker(
        uris: List<Uri>,
        defaultCategory: String = "Moments"
    ): Int = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext 0
        val photoDir = File(context.filesDir, "album_photos").apply { mkdirs() }
        val newMemories = mutableListOf<AlbumMemoryEntity>()

        uris.forEachIndexed { index, uri ->
            try {
                val targetFile = File(photoDir, "love_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        input.copyTo(output)
                    }
                }
                if (targetFile.exists() && targetFile.length() > 0L) {
                    val displayName = queryDisplayName(uri)
                        ?.substringBeforeLast('.')
                        ?.replace('_', ' ')
                        ?.take(40)
                        ?: "Cherished Moment #${index + 1}"

                    newMemories += AlbumMemoryEntity(
                        title = displayName,
                        note = "Saved from phone storage",
                        localImagePath = targetFile.absolutePath,
                        category = defaultCategory,
                        isFavorite = false
                    )
                }
            } catch (_: Exception) {
                // Skip unreadable item gracefully
            }
        }

        if (newMemories.isNotEmpty()) {
            memoryDao.insertMemories(newMemories)
        }
        newMemories.size
    }

    suspend fun updateMemory(memory: AlbumMemoryEntity) = withContext(Dispatchers.IO) {
        memoryDao.updateMemory(memory)
    }

    suspend fun deleteMemory(memory: AlbumMemoryEntity) = withContext(Dispatchers.IO) {
        memoryDao.deleteMemoryById(memory.id)
        try {
            val file = File(memory.localImagePath)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
        }
    }

    /**
     * Imports user-selected audio files from phone storage via Storage Access Framework
     * with persistable read URI permissions and extracts title, artist, and duration.
     */
    suspend fun addAudioTracksFromStorage(uris: List<Uri>): List<LoveTrackEntity> = withContext(Dispatchers.IO) {
        if (uris.isEmpty()) return@withContext emptyList()
        val imported = mutableListOf<LoveTrackEntity>()

        uris.forEach { uri ->
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Provider may not support persistable grants; fall back to copying locally if needed
            }

            val metadata = extractAudioMetadata(uri)
            val fallbackName = queryDisplayName(uri)?.substringBeforeLast('.') ?: "Love Song"

            // If persistable grant is unavailable on this provider, copy audio into app storage so playback never breaks
            val playableUri = ensurePlayableUri(uri, fallbackName)
            if (playableUri != null) {
                val entity = LoveTrackEntity(
                    title = metadata.title ?: fallbackName,
                    artist = metadata.artist ?: "Phone Music",
                    sourceUri = playableUri,
                    durationMs = metadata.durationMs.coerceAtLeast(1000L),
                    isBuiltIn = false,
                    isFavorite = false
                )
                val insertedId = trackDao.insertTrack(entity)
                imported += entity.copy(id = insertedId)
            }
        }

        imported
    }

    suspend fun updateTrack(track: LoveTrackEntity) = withContext(Dispatchers.IO) {
        trackDao.updateTrack(track)
    }

    suspend fun toggleTrackFavorite(track: LoveTrackEntity) = withContext(Dispatchers.IO) {
        trackDao.updateTrack(track.copy(isFavorite = !track.isFavorite))
    }

    suspend fun deleteTrack(track: LoveTrackEntity) = withContext(Dispatchers.IO) {
        if (track.isBuiltIn) return@withContext
        trackDao.deleteTrackById(track.id)
        if (!track.sourceUri.startsWith("content://")) {
            try {
                File(track.sourceUri).delete()
            } catch (_: Exception) {
            }
        }
    }

    private fun ensurePlayableUri(uri: Uri, nameHint: String): String? {
        val persisted = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isReadPermission
        }
        if (persisted) return uri.toString()

        return try {
            val musicDir = File(context.filesDir, "user_music").apply { mkdirs() }
            val safeExt = queryDisplayName(uri)?.substringAfterLast('.', "mp3") ?: "mp3"
            val target = File(musicDir, "${UUID.randomUUID()}_${nameHint.take(12)}.$safeExt")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(target).use { output ->
                    input.copyTo(output)
                }
            }
            if (target.exists() && target.length() > 0L) target.absolutePath else null
        } catch (_: Exception) {
            uri.toString()
        }
    }

    private data class AudioMeta(
        val title: String?,
        val artist: String?,
        val durationMs: Long
    )

    private fun extractAudioMetadata(uri: Uri): AudioMeta {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() }
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?.takeIf { it.isNotBlank() }
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            AudioMeta(title, artist, dur)
        } catch (_: Exception) {
            AudioMeta(null, null, 0L)
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else null
                }
        } catch (_: Exception) {
            null
        }
    }
}
