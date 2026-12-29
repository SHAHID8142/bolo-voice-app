package com.shahidul.bolo.ui.home

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.data.db.DictationHistoryEntity
import com.shahidul.bolo.ui.components.BoloModeCatalog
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

internal data class StudioCardModel(
    val key: String,
    val rawTranscript: String,
    val finalText: String,
    val modeLabel: String,
    val languageLabel: String,
    val metaLabel: String,
    val isFallback: Boolean,
    val isLiveSession: Boolean,
    val historyEntity: DictationHistoryEntity?,
)

internal fun shortLanguageCode(raw: String): String =
    com.shahidul.bolo.ui.components.OutputLanguage.entries
        .find { it.name.equals(raw, ignoreCase = true) }?.shortLabel ?: raw

internal fun formatRelativeTime(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val diff = (nowMs - timestampMs).coerceAtLeast(0L)
    return when {
        diff < 60_000L -> "Just now"
        diff < 3_600_000L -> "${diff / 60_000L}m ago"
        diff < 86_400_000L -> "${diff / 3_600_000L}h ago"
        diff < 172_800_000L -> "Yesterday"
        else -> SimpleDateFormat("MMM d", Locale.US).format(Date(timestampMs))
    }
}

@Composable
internal fun StudioModeSelectorBar(
    slabBg: Color,
    activeModeId: String,
    activeModeLabel: String,
    outputLanguage: OutputLanguage,
    onSelectMode: (String) -> Unit,
    onSelectLanguage: (OutputLanguage) -> Unit,
    onOpenMoreModes: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val view = LocalView.current
    val isPromptAgent = activeModeId == BoloModeCatalog.PROMPT_AGENT_ID
    val effectiveLang = BoloModeCatalog.effectiveOutputLanguage(activeModeId, outputLanguage)
    val isExtraActive = BoloModeCatalog.pinnedDefaults.none { it.id == activeModeId }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.Sheet),
        color = slabBg,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    color = scheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BoloModeCatalog.pinnedDefaults.forEach { mode ->
                            val selected = mode.id == activeModeId
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(BoloRadius.Pill))
                                    .background(if (selected) scheme.primary else Color.Transparent)
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        onSelectMode(mode.id)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = mode.shortLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    color = if (isExtraActive) scheme.primaryContainer else scheme.surfaceContainerHigh,
                    modifier = Modifier
                        .heightIn(min = BoloSpacing.MinTouchTarget)
                        .clip(RoundedCornerShape(BoloRadius.Pill))
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenMoreModes()
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (isExtraActive) activeModeLabel else "More",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isExtraActive) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 88.dp),
                        )
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_more_horiz),
                            contentDescription = "More modes",
                            tint = if (isExtraActive) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                Text(
                    text = if (isPromptAgent) "Output (EN auto)" else "Output",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
                ConnectedSegmentedPill(
                    items = OutputLanguage.entries.map { it.shortLabel },
                    selectedIndex = OutputLanguage.entries.indexOf(effectiveLang),
                    onSelect = { onSelectLanguage(OutputLanguage.entries[it]) },
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
internal fun StudioFeedCard(
    slabBg: Color,
    item: StudioCardModel,
    onCopy: (String) -> Unit,
    onRefine: (String) -> Unit,
    onSwitchMode: ((DictationHistoryEntity) -> Unit)?,
    onRerollLive: (() -> Unit)?,
    onShare: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    var showOriginal by rememberSaveable(item.key) { mutableStateOf(false) }
    val hasDiffRaw = item.rawTranscript.isNotBlank() && item.rawTranscript != item.finalText
    val bodyText = if (showOriginal && hasDiffRaw) item.rawTranscript else item.finalText

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SlabOuter),
        color = slabBg,
        border = if (item.isLiveSession) {
            BorderStroke(1.dp, scheme.primary.copy(alpha = 0.28f))
        } else {
            null
        },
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
                Row(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        color = scheme.secondaryContainer,
                    ) {
                        Text(
                            text = item.modeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = scheme.onSecondaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Text(
                        text = "${item.languageLabel} \u2022 ${item.metaLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = if (item.isFallback) {
                            if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight
                        } else {
                            scheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (hasDiffRaw) {
                    ConnectedSegmentedPill(
                        items = listOf("Final", "Raw"),
                        selectedIndex = if (showOriginal) 1 else 0,
                        onSelect = { showOriginal = it == 1 },
                        compact = true,
                        modifier = Modifier.widthIn(min = 102.dp, max = 118.dp),
                    )
                }
            }

            if (item.isFallback) {
                val warnColor = if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight
                Text(
                    text = "Stage 1 only (Flash busy) — tap Re-roll or Switch Mode to polish.",
                    style = MaterialTheme.typography.labelSmall,
                    color = warnColor,
                )
            }

            Text(
                text = bodyText,
                style = BoloTranscriptStyle,
                color = scheme.onSurface,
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
                        modifier = Modifier.padding(end = 6.dp).size(16.dp),
                    )
                    Text("Copy", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = { onRefine(bodyText) },
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_mic),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp).size(16.dp),
                    )
                    Text("Refine by Voice", style = MaterialTheme.typography.labelMedium)
                }

                if (item.historyEntity != null && onSwitchMode != null) {
                    OutlinedButton(
                        onClick = { onSwitchMode(item.historyEntity) },
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_tune),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp).size(16.dp),
                        )
                        Text("Switch Mode", style = MaterialTheme.typography.labelMedium)
                    }
                } else if (onRerollLive != null) {
                    OutlinedButton(
                        onClick = onRerollLive,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_refresh),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp).size(16.dp),
                        )
                        Text("Re-roll", style = MaterialTheme.typography.labelMedium)
                    }
                }

                IconButton(
                    onClick = { onShare(bodyText) },
                    modifier = Modifier.size(BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_share),
                        contentDescription = "Share text",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}
