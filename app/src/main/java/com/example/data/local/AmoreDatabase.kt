package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AlbumMemoryEntity::class, LoveTrackEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AmoreDatabase : RoomDatabase() {
    abstract fun albumMemoryDao(): AlbumMemoryDao
    abstract fun loveTrackDao(): LoveTrackDao

    companion object {
        @Volatile
        private var INSTANCE: AmoreDatabase? = null

        fun getInstance(context: Context): AmoreDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AmoreDatabase::class.java,
                    "amore_album.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
