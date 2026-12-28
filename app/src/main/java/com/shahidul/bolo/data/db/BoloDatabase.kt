package com.shahidul.bolo.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Local-only SQLite database for Bolo (30+ day dictation history, voice snippets, and offline retry queue).
 * Strictly excluded from Android cloud backup & D2D transfer via allowBackup="false" and data_extraction_rules.xml.
 */
@Database(
    entities = [
        DictationHistoryEntity::class,
        VoiceSnippetEntity::class,
        PendingSessionEntity::class,
        PendingSegmentEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class BoloDatabase : RoomDatabase() {
    abstract fun historyDao(): DictationHistoryDao
    abstract fun snippetDao(): VoiceSnippetDao
    abstract fun pendingQueueDao(): PendingQueueDao

    companion object {
        @Volatile
        private var instance: BoloDatabase? = null

        fun getInstance(context: Context): BoloDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BoloDatabase::class.java,
                    "bolo.db",
                ).build().also { instance = it }
            }
    }
}
