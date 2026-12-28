package com.shahidul.bolo.data.db

import com.shahidul.bolo.ai.DictationDeliveryResult
import com.shahidul.bolo.ai.VoiceSnippetRule
import com.shahidul.bolo.audio.StoredSegment
import com.shahidul.bolo.data.BoloSettings
import kotlinx.coroutines.flow.Flow

class HistoryRepository(
    private val db: BoloDatabase,
    private val nowProvider: () -> Long = { System.currentTimeMillis() },
) {
    private val historyDao = db.historyDao()
    private val snippetDao = db.snippetDao()
    private val queueDao = db.pendingQueueDao()

    fun observeAllHistory(): Flow<List<DictationHistoryEntity>> = historyDao.observeAll()
    fun observeRecentHistory(limit: Int = 3): Flow<List<DictationHistoryEntity>> = historyDao.observeRecent(limit)
    fun searchHistory(query: String): Flow<List<DictationHistoryEntity>> =
        if (query.isBlank()) historyDao.observeAll() else historyDao.search(query.trim())

    fun observePendingQueue(): Flow<List<PendingSessionEntity>> = queueDao.observeAll()
    fun observeSnippets(): Flow<List<VoiceSnippetEntity>> = snippetDao.observeAll()

    suspend fun getSnippetRulesOnce(): List<VoiceSnippetRule> =
        snippetDao.getAllOnce().map { VoiceSnippetRule(it.id, it.triggerPhrase, it.expansionText) }

    suspend fun recordDelivery(
        result: DictationDeliveryResult,
        sourceKind: String = if (result.isClipboardEdit) SOURCE_EDIT_CLIPBOARD else SOURCE_DICTATION,
    ): Long {
        val entity = DictationHistoryEntity(
            createdAtMs = nowProvider(),
            durationMs = result.durationMs,
            segmentCount = result.segmentCount,
            modeId = result.modeId,
            modeLabel = result.modeLabel,
            outputLanguage = result.outputLanguage.fullLabel,
            tone = result.tone.label,
            rawTranscript = result.rawTranscript,
            finalText = result.finalText,
            stage1Model = result.stage1Model,
            stage1KeyLabel = result.stage1KeyLabel,
            stage2Model = result.stage2Model,
            stage2KeyLabel = result.stage2KeyLabel,
            stage2Status = result.stage2Status.name,
            sourceKind = sourceKind,
            isPinned = false,
        )
        return historyDao.insert(entity)
    }

    suspend fun getHistoryById(id: Long): DictationHistoryEntity? = historyDao.getById(id)

    suspend fun setPinned(id: Long, pinned: Boolean) {
        historyDao.setPinned(id, pinned)
    }

    suspend fun deleteHistoryEntry(id: Long) {
        historyDao.deleteById(id)
    }

    suspend fun pruneExpired(retentionDays: Int): Int {
        if (retentionDays <= 0) return 0
        val cutoff = nowProvider() - retentionDays.toLong() * MS_PER_DAY
        return historyDao.pruneOlderThan(cutoff)
    }

    suspend fun addSnippet(triggerPhrase: String, expansionText: String): Long? {
        val cleanTrigger = triggerPhrase.trim()
        val cleanExpansion = expansionText.trim()
        if (cleanTrigger.isEmpty() || cleanExpansion.isEmpty()) return null
        return snippetDao.insert(
            VoiceSnippetEntity(
                triggerPhrase = cleanTrigger,
                expansionText = cleanExpansion,
                createdAtMs = nowProvider(),
            )
        )
    }

    suspend fun deleteSnippet(id: Long) {
        snippetDao.deleteById(id)
    }

    suspend fun saveQueuedSession(
        sessionId: String,
        createdAtMs: Long,
        segments: List<StoredSegment>,
        settings: BoloSettings,
        modeLabel: String,
        clipboardContext: String?,
        errorMessage: String,
    ) {
        val totalDuration = segments.sumOf { it.durationMs }
        val status = if (errorMessage.contains("internet", ignoreCase = true) ||
            errorMessage.contains("DNS", ignoreCase = true) ||
            errorMessage.contains("timed out", ignoreCase = true)
        ) {
            STATUS_QUEUED_OFFLINE
        } else {
            STATUS_FAILED_RETRYABLE
        }
        val session = PendingSessionEntity(
            sessionId = sessionId,
            createdAtMs = createdAtMs,
            modeId = settings.activeModeId,
            modeLabel = modeLabel,
            outputLanguage = settings.outputLanguage.name,
            tone = settings.tone.name,
            clipboardContext = clipboardContext,
            status = status,
            lastError = errorMessage,
            segmentCount = segments.size,
            totalDurationMs = totalDuration,
        )
        val segEntities = segments.map {
            PendingSegmentEntity(
                sessionId = sessionId,
                segmentIndex = it.index,
                filePath = it.filePath,
                durationMs = it.durationMs,
                createdAtMs = it.createdAtMs,
            )
        }
        queueDao.saveQueuedSession(session, segEntities)
    }

    suspend fun getPendingSessionsOnce(): List<PendingSessionEntity> = queueDao.getAllSessionsOnce()

    suspend fun getPendingSegmentsOnce(sessionId: String): List<StoredSegment> =
        queueDao.getSegmentsForSession(sessionId).map {
            StoredSegment(
                index = it.segmentIndex,
                filePath = it.filePath,
                durationMs = it.durationMs,
                createdAtMs = it.createdAtMs,
            )
        }

    suspend fun removeQueuedSession(sessionId: String) {
        queueDao.removeQueuedSession(sessionId)
    }

    companion object {
        const val SOURCE_DICTATION = "DICTATION"
        const val SOURCE_EDIT_CLIPBOARD = "EDIT_CLIPBOARD"
        const val SOURCE_REPROCESS = "REPROCESS"
        const val SOURCE_OFFLINE_QUEUE = "OFFLINE_QUEUE"

        const val STATUS_QUEUED_OFFLINE = "QUEUED_OFFLINE"
        const val STATUS_FAILED_RETRYABLE = "FAILED_RETRYABLE"

        private const val MS_PER_DAY = 86_400_000L
    }
}
