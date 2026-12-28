package com.shahidul.bolo.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.ai.Stage2Status
import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.db.DictationHistoryEntity
import com.shahidul.bolo.data.db.PendingSessionEntity
import com.shahidul.bolo.session.DictationStateMachine
import androidx.compose.foundation.clickable
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.ConnectedSegmentedPill
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.BoloTranscriptStyle
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class HistoryFilter { ALL, EVERYDAY, PROMPT_AGENT, BANGLA_COMPOSE, PINNED, MORE, QUEUED }

@Composable
internal fun HistoryTabContent(
    slabBg: Color,
    entries: List<DictationHistoryEntity>,
    pendingQueue: List<PendingSessionEntity>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    retentionDays: Int,
    retryingSessionId: String?,
    reprocessingEntryId: Long?,
    customModes: List<CustomModeSpec>,
    activeModeId: String,
    activeLanguage: OutputLanguage,
    activeTone: BoloTone,
    onRetryQueuedSession: (String) -> Unit,
    onDiscardQueuedSession: (String) -> Unit,
    onTogglePin: (Long, Boolean) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onCopyText: (String) -> Unit,
    onShareText: (String) -> Unit,
    onReprocessEntry: (DictationHistoryEntity, String, OutputLanguage, BoloTone) -> Unit,
    onStartDictating: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    var selectedFilter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }
    var reprocessTarget by remember { mutableStateOf<DictationHistoryEntity?>(null) }
    var detailTarget by remember { mutableStateOf<DictationHistoryEntity?>(null) }
    var deleteConfirmId by remember { mutableStateOf<Long?>(null) }

    val priorityIds = remember {
        setOf(
            BoloModeCatalog.EVERYDAY_ID,
            BoloModeCatalog.PROMPT_AGENT_ID,
            BoloModeCatalog.BANGLA_COMPOSE_ID,
        )
    }
    val filteredEntries = remember(entries, selectedFilter) {
        when (selectedFilter) {
            HistoryFilter.ALL -> entries
            HistoryFilter.EVERYDAY -> entries.filter { it.modeId == BoloModeCatalog.EVERYDAY_ID }
            HistoryFilter.PROMPT_AGENT -> entries.filter { it.modeId == BoloModeCatalog.PROMPT_AGENT_ID }
            HistoryFilter.BANGLA_COMPOSE -> entries.filter { it.modeId == BoloModeCatalog.BANGLA_COMPOSE_ID }
            HistoryFilter.PINNED -> entries.filter { it.isPinned }
            HistoryFilter.MORE -> entries.filter { it.modeId !in priorityIds }
            HistoryFilter.QUEUED -> emptyList()
        }
    }
    val visibleQueue = remember(pendingQueue, selectedFilter, searchQuery) {
        if (selectedFilter == HistoryFilter.PINNED) {
            emptyList()
        } else if (searchQuery.isNotBlank()) {
            pendingQueue.filter {
                it.modeLabel.contains(searchQuery, ignoreCase = true) ||
                    (it.lastError?.contains(searchQuery, ignoreCase = true) == true)
            }
        } else {
            pendingQueue
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = BoloSpacing.Large, vertical = BoloSpacing.Small),
        verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
    ) {
        // Prominent full-text search bar (Final, Raw, Mode, Language)
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search transcripts or modes", maxLines = 1) },
            leadingIcon = {
                Icon(
                    painter = painterResource(R.drawable.ic_ms_search),
                    contentDescription = "Search history",
                    modifier = Modifier.size(20.dp),
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_close),
                            contentDescription = "Clear search",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(BoloRadius.Pill),
            modifier = Modifier.fillMaxWidth(),
        )

        // Filter chips row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
        ) {
            FilterChip(
                selected = selectedFilter == HistoryFilter.ALL,
                onClick = { selectedFilter = HistoryFilter.ALL },
                label = { Text("All (${entries.size})") },
            )
            FilterChip(
                selected = selectedFilter == HistoryFilter.EVERYDAY,
                onClick = { selectedFilter = HistoryFilter.EVERYDAY },
                label = { Text("Everyday") },
            )
            FilterChip(
                selected = selectedFilter == HistoryFilter.PROMPT_AGENT,
                onClick = { selectedFilter = HistoryFilter.PROMPT_AGENT },
                label = { Text("Prompt") },
            )
            FilterChip(
                selected = selectedFilter == HistoryFilter.BANGLA_COMPOSE,
                onClick = { selectedFilter = HistoryFilter.BANGLA_COMPOSE },
                label = { Text("Compose") },
            )
            FilterChip(
                selected = selectedFilter == HistoryFilter.PINNED,
                onClick = { selectedFilter = HistoryFilter.PINNED },
                label = { Text("Pinned (${entries.count { it.isPinned }})") },
            )
            FilterChip(
                selected = selectedFilter == HistoryFilter.MORE,
                onClick = { selectedFilter = HistoryFilter.MORE },
                label = { Text("More") },
            )
            FilterChip(
                selected = selectedFilter == HistoryFilter.QUEUED,
                onClick = { selectedFilter = HistoryFilter.QUEUED },
                label = { Text("Queued (${pendingQueue.size})") },
            )
        }

        // Transparent local-only storage & zero-cloud disclosure strip
        val retentionText = if (retentionDays <= 0) "Never auto-deleted" else "$retentionDays-day retention"
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BoloRadius.Inner),
            color = scheme.surfaceContainerHigh,
        ) {
            Text(
                text = "Saved locally on this phone (Room SQLite \u2022 $retentionText \u2022 Zero cloud backup). Pinned items stay forever.",
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
            contentPadding = PaddingValues(bottom = BoloSpacing.XLarge),
        ) {
            if (visibleQueue.isNotEmpty()) {
                items(visibleQueue, key = { "q_${it.sessionId}" }) { q ->
                    QueuedSessionCard(
                        item = q,
                        isRetrying = retryingSessionId == q.sessionId,
                        isDark = isDark,
                        onRetry = { onRetryQueuedSession(q.sessionId) },
                        onDiscard = { onDiscardQueuedSession(q.sessionId) },
                    )
                }
            }

            if (filteredEntries.isNotEmpty()) {
                items(filteredEntries, key = { it.id }) { entry ->
                    HistoryEntryCard(
                        slabBg = slabBg,
                        entry = entry,
                        isDark = isDark,
                        isReprocessing = reprocessingEntryId == entry.id,
                        onTogglePin = { onTogglePin(entry.id, !entry.isPinned) },
                        onCopy = onCopyText,
                        onShare = onShareText,
                        onRequestReprocess = { reprocessTarget = entry },
                        onRequestDelete = { deleteConfirmId = entry.id },
                        onOpenDetail = { detailTarget = entry },
                    )
                }
            } else if (visibleQueue.isEmpty()) {
                item(key = "empty_state") {
                    HistoryEmptyStateCard(
                        slabBg = slabBg,
                        hasActiveSearchOrFilter = searchQuery.isNotBlank() || selectedFilter != HistoryFilter.ALL,
                        onClearFilters = {
                            onSearchQueryChange("")
                            selectedFilter = HistoryFilter.ALL
                        },
                        onStartDictating = onStartDictating,
                    )
                }
            }
        }
    }

    reprocessTarget?.let { entry ->
        ReprocessBottomSheet(
            entry = entry,
            customModes = customModes,
            defaultModeId = activeModeId,
            defaultLanguage = activeLanguage,
            defaultTone = activeTone,
            onDismiss = { reprocessTarget = null },
            onApply = { modeId, lang, tone ->
                onReprocessEntry(entry, modeId, lang, tone)
                reprocessTarget = null
            },
        )
    }

    // T17: full-text detail sheet with Original/Final, Copy, Pin and Re-process.
    detailTarget?.let { entry ->
        HistoryDetailSheet(
            entry = entry,
            isReprocessing = reprocessingEntryId == entry.id,
            onDismiss = { detailTarget = null },
            onCopy = onCopyText,
            onTogglePin = { onTogglePin(entry.id, !entry.isPinned) },
            onDelete = {
                detailTarget = null
                deleteConfirmId = entry.id
            },
            onReprocess = { modeId ->
                onReprocessEntry(entry, modeId, activeLanguage, activeTone)
            },
            onMoreModes = {
                detailTarget = null
                reprocessTarget = entry
            },
        )
    }

    deleteConfirmId?.let { id ->
        AlertDialog(
            onDismissRequest = { deleteConfirmId = null },
            title = { Text("Delete entry?") },
            text = { Text("This removes the saved transcript permanently from this phone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteEntry(id)
                        deleteConfirmId = null
                    },
                ) {
                    Text("Delete", color = scheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmId = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun HistoryEntryCard(
    slabBg: Color,
    entry: DictationHistoryEntity,
    isDark: Boolean,
    isReprocessing: Boolean,
    onTogglePin: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onRequestReprocess: () -> Unit,
    onRequestDelete: () -> Unit,
    onOpenDetail: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var showOriginal by rememberSaveable(entry.id) { mutableStateOf(false) }
    val hasDiffRaw = entry.rawTranscript != entry.finalText
    val bodyText = if (showOriginal && hasDiffRaw) entry.rawTranscript else entry.finalText
    val timeLabel = remember(entry.createdAtMs) {
        SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(entry.createdAtMs))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SlabOuter),
        color = slabBg,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "${entry.modeLabel} \u2022 ${entry.outputLanguage}",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val secText = DictationStateMachine.formatDuration(entry.durationMs)
                    val suffix = when {
                        entry.stage2Status == Stage2Status.FALLBACK_STAGE1_ONLY.name -> "Stage 1 fallback"
                        entry.sourceKind == "REPROCESS" -> "Re-processed"
                        entry.sourceKind == "OFFLINE_QUEUE" -> "From queue"
                        entry.sourceKind == "EDIT_CLIPBOARD" -> "Edit Clipboard"
                        else -> entry.stage2Model ?: entry.stage1Model
                    }
                    Text(
                        text = "$timeLabel \u2022 $secText \u2022 $suffix",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (entry.stage2Status == Stage2Status.FALLBACK_STAGE1_ONLY.name) {
                            if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight
                        } else {
                            scheme.onSurfaceVariant
                        },
                    )
                }

                if (hasDiffRaw) {
                    ConnectedSegmentedPill(
                        items = listOf("Final", "Raw"),
                        selectedIndex = if (showOriginal) 1 else 0,
                        onSelect = { showOriginal = it == 1 },
                        compact = true,
                        modifier = Modifier.widthIn(min = 112.dp, max = 132.dp),
                    )
                }
            }

            // T17: compact 3-line preview; full text opens in the detail sheet on tap.
            Text(
                text = bodyText,
                style = BoloTranscriptStyle,
                color = scheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.clickable { onOpenDetail() },
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = { onCopy(bodyText) },
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_content_copy),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 4.dp).size(16.dp),
                    )
                    Text("Copy")
                }

                OutlinedButton(
                    onClick = onRequestReprocess,
                    enabled = !isReprocessing,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    if (isReprocessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 6.dp).size(14.dp),
                            strokeWidth = 2.dp,
                            trackColor = Color.Transparent,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_refresh),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 4.dp).size(16.dp),
                        )
                    }
                    Text(if (isReprocessing) "Working" else "Re-process")
                }

                IconButton(
                    onClick = onTogglePin,
                    modifier = Modifier.size(BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_keep),
                        contentDescription = if (entry.isPinned) "Unpin" else "Pin",
                        tint = if (entry.isPinned) scheme.primary else scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = { onShare(bodyText) },
                    modifier = Modifier.size(BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_share),
                        contentDescription = "Share",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }

                IconButton(
                    onClick = onRequestDelete,
                    modifier = Modifier.size(BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_delete),
                        contentDescription = "Delete",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}
