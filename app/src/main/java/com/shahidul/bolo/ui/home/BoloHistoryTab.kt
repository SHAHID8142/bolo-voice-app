package com.shahidul.bolo.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.BoloTranscriptStyle
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme

private enum class HistoryFilter { ALL, EVERYDAY, PROMPT_AGENT, BANGLA_COMPOSE, PINNED, MORE, QUEUED }

/**
 * T17 History workspace: search, priority + More/Pinned/Queued filter chips,
 * compact offline-queue banner, 3-line preview cards with 1-tap Copy, and unified detail sheet.
 */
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
    activeLanguage: OutputLanguage,
    activeTone: BoloTone,
    onRetryQueuedSession: (String) -> Unit,
    onRetryAllQueued: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
    ) {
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

        if (pendingQueue.isNotEmpty()) {
            val container = if (isDark) BoloStatusColors.WarnAmberContainerDark else BoloStatusColors.WarnAmberContainerLight
            val accent = if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BoloRadius.Inner),
                color = container,
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${pendingQueue.size} pending offline item(s) saved safely",
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = accent,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onRetryAllQueued,
                        enabled = retryingSessionId == null,
                        modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                    ) {
                        Text(if (retryingSessionId != null) "Retrying..." else "Retry Queue Now")
                    }
                }
            }
        } else {
            val retentionText = if (retentionDays <= 0) "Never auto-deleted" else "$retentionDays-day retention"
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BoloRadius.Inner),
                color = scheme.surfaceContainerHigh,
            ) {
                Text(
                    text = "Local SQLite only ($retentionText \u2022 zero cloud backup). Pinned items stay forever.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
            contentPadding = PaddingValues(top = 4.dp, bottom = BoloSpacing.XLarge),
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
                        onCopy = { onCopyText(entry.finalText) },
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

    detailTarget?.let { entry ->
        HistoryDetailSheet(
            entry = entry,
            customModes = customModes,
            defaultLanguage = activeLanguage,
            defaultTone = activeTone,
            isReprocessing = reprocessingEntryId == entry.id,
            onDismiss = { detailTarget = null },
            onCopy = onCopyText,
            onShare = onShareText,
            onTogglePin = { onTogglePin(entry.id, !entry.isPinned) },
            onDelete = {
                detailTarget = null
                deleteConfirmId = entry.id
            },
            onReprocess = { modeId, lang, tone ->
                onReprocessEntry(entry, modeId, lang, tone)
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
    onCopy: () -> Unit,
    onOpenDetail: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val relTime = remember(entry.createdAtMs) { formatRelativeTime(entry.createdAtMs) }
    val durText = remember(entry.durationMs) { DictationStateMachine.formatDuration(entry.durationMs) }
    val isFallback = entry.stage2Status == Stage2Status.FALLBACK_STAGE1_ONLY.name

    Surface(
        onClick = onOpenDetail,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SlabOuter),
        color = slabBg,
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 14.dp, end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f).padding(end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        color = scheme.secondaryContainer,
                    ) {
                        Text(
                            text = entry.modeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        text = "$relTime \u2022 $durText",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (isFallback) {
                            if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight
                        } else {
                            scheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (entry.isPinned) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_keep),
                            contentDescription = "Pinned",
                            tint = scheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_content_copy),
                        contentDescription = "Copy transcript",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }

            Text(
                text = entry.finalText,
                style = BoloTranscriptStyle,
                color = scheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 10.dp),
            )
        }
    }
}
