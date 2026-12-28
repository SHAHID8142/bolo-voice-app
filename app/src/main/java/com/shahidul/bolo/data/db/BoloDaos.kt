package com.shahidul.bolo.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface DictationHistoryDao {
    @Query("SELECT * FROM dictation_history ORDER BY isPinned DESC, createdAtMs DESC")
    fun observeAll(): Flow<List<DictationHistoryEntity>>

    @Query("SELECT * FROM dictation_history ORDER BY createdAtMs DESC LIMIT :limit")
    fun observeRecent(limit: Int = 3): Flow<List<DictationHistoryEntity>>

    @Query(
        """
        SELECT * FROM dictation_history
        WHERE finalText LIKE '%' || :query || '%'
           OR rawTranscript LIKE '%' || :query || '%'
           OR modeLabel LIKE '%' || :query || '%'
           OR outputLanguage LIKE '%' || :query || '%'
        ORDER BY isPinned DESC, createdAtMs DESC
        """
    )
    fun search(query: String): Flow<List<DictationHistoryEntity>>

    @Query("SELECT * FROM dictation_history WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): DictationHistoryEntity?

    @Insert
    suspend fun insert(entity: DictationHistoryEntity): Long

    @Query("UPDATE dictation_history SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM dictation_history WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM dictation_history WHERE isPinned = 0 AND createdAtMs < :cutoffMs")
    suspend fun pruneOlderThan(cutoffMs: Long): Int
}

@Dao
interface VoiceSnippetDao {
    @Query("SELECT * FROM voice_snippets ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<VoiceSnippetEntity>>

    @Query("SELECT * FROM voice_snippets ORDER BY createdAtMs DESC")
    suspend fun getAllOnce(): List<VoiceSnippetEntity>

    @Insert
    suspend fun insert(entity: VoiceSnippetEntity): Long

    @Query("DELETE FROM voice_snippets WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PendingQueueDao {
    @Query("SELECT * FROM pending_sessions ORDER BY createdAtMs DESC")
    fun observeAll(): Flow<List<PendingSessionEntity>>

    @Query("SELECT * FROM pending_sessions ORDER BY createdAtMs ASC")
    suspend fun getAllSessionsOnce(): List<PendingSessionEntity>

    @Query("SELECT * FROM pending_segments WHERE sessionId = :sessionId ORDER BY segmentIndex ASC")
    suspend fun getSegmentsForSession(sessionId: String): List<PendingSegmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: PendingSessionEntity)

    @Insert
    suspend fun insertSegments(segments: List<PendingSegmentEntity>)

    @Query("DELETE FROM pending_segments WHERE sessionId = :sessionId")
    suspend fun deleteSegmentsForSession(sessionId: String)

    @Query("DELETE FROM pending_sessions WHERE sessionId = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Transaction
    suspend fun saveQueuedSession(
        session: PendingSessionEntity,
        segments: List<PendingSegmentEntity>,
    ) {
        upsertSession(session)
        deleteSegmentsForSession(session.sessionId)
        insertSegments(segments)
    }

    @Transaction
    suspend fun removeQueuedSession(sessionId: String) {
        deleteSegmentsForSession(sessionId)
        deleteSession(sessionId)
    }
}
