package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AlbumMemoryDao {
    @Query("SELECT * FROM album_memories ORDER BY createdAt DESC")
    fun observeAllMemories(): Flow<List<AlbumMemoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: AlbumMemoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemories(memories: List<AlbumMemoryEntity>)

    @Update
    suspend fun updateMemory(memory: AlbumMemoryEntity)

    @Query("DELETE FROM album_memories WHERE id = :id")
    suspend fun deleteMemoryById(id: Long)

    @Query("SELECT COUNT(*) FROM album_memories")
    suspend fun countMemories(): Int
}

@Dao
interface LoveTrackDao {
    @Query("SELECT * FROM love_tracks ORDER BY isBuiltIn DESC, addedAt ASC")
    fun observeAllTracks(): Flow<List<LoveTrackEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrack(track: LoveTrackEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTracks(tracks: List<LoveTrackEntity>)

    @Update
    suspend fun updateTrack(track: LoveTrackEntity)

    @Query("DELETE FROM love_tracks WHERE id = :id")
    suspend fun deleteTrackById(id: Long)

    @Query("SELECT COUNT(*) FROM love_tracks")
    suspend fun countTracks(): Int
}
