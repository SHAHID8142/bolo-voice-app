package com.shahidul.bolo.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "dictation_history",
    indices = [Index(value = ["isPinned", "createdAtMs"])],
)
data class DictationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val createdAtMs: Long,
    val durationMs: Long,
    val segmentCount: Int,
    val modeId: String,
    val modeLabel: String,
    val outputLanguage: String,
    val tone: String,
    val rawTranscript: String,
    val finalText: String,
    val stage1Model: String,
    val stage1KeyLabel: String,
    val stage2Model: String?,
    val stage2KeyLabel: String?,
    val stage2Status: String,
    val sourceKind: String,
    val isPinned: Boolean = false,
)

@Entity(tableName = "voice_snippets")
data class VoiceSnippetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val triggerPhrase: String,
    val expansionText: String,
    val createdAtMs: Long,
)

@Entity(tableName = "pending_sessions")
data class PendingSessionEntity(
    @PrimaryKey val sessionId: String,
    val createdAtMs: Long,
    val modeId: String,
    val modeLabel: String,
    val outputLanguage: String,
    val tone: String,
    val clipboardContext: String?,
    val status: String,
    val lastError: String?,
    val segmentCount: Int,
    val totalDurationMs: Long,
)

@Entity(
    tableName = "pending_segments",
    indices = [Index(value = ["sessionId"])],
)
data class PendingSegmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: String,
    val segmentIndex: Int,
    val filePath: String,
    val durationMs: Long,
    val createdAtMs: Long,
)
