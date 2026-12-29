package com.shahidul.bolo.ui.home

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.db.DictationHistoryEntity
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.ConnectedSegmentedPill
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloTranscriptStyle

/**
 * T17 unified detail sheet: selectable full transcript, Final/Original toggle, Copy, Share,
 * Pin/Unpin, Delete, 1-tap Priority Re-process, and inline expandable More & Custom modes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryDetailSheet(
    entry: DictationHistoryEntity,
    customModes: List<CustomModeSpec>,
    defaultLanguage: OutputLanguage,
    defaultTone: BoloTone,
    isReprocessing: Boolean,
    onDismiss: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onReprocess: (modeId: String, lang: OutputLanguage, tone: BoloTone) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var showOriginal by rememberSaveable(entry.id) { mutableStateOf(false) }
    var showMoreModes by rememberSaveable(entry.id) { mutableStateOf(false) }
    var selectedExtraMode by rememberSaveable(entry.id) {
        mutableStateOf(
            BoloModeCatalog.extraModes.firstOrNull { it.id == entry.modeId }?.id
                ?: customModes.firstOrNull { it.id == entry.modeId }?.id
                ?: BoloModeCatalog.extraModes.first().id
        )
    }
    var selectedLangName by rememberSaveable(entry.id) { mutableStateOf(defaultLanguage.name) }
    var selectedToneName by rememberSaveable(entry.id) { mutableStateOf(defaultTone.name) }

    val selectedLang = OutputLanguage.entries.find { it.name == selectedLangName } ?: defaultLanguage
    val selectedTone = BoloTone.entries.find { it.name == selectedToneName } ?: defaultTone
    val hasDiffRaw = entry.rawTranscript.isNotBlank() && entry.rawTranscript != entry.finalText
    val bodyText = if (showOriginal && hasDiffRaw) entry.rawTranscript else entry.finalText
    val metaTime = formatRelativeTime(entry.createdAtMs)
    val dur = DictationStateMachine.formatDuration(entry.durationMs)

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
        ) {
            Text(
                text = "${entry.modeLabel} \u2022 ${entry.outputLanguage}",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
            )
            Text(
                text = "$metaTime \u2022 $dur \u2022 ${entry.segmentCount} seg",
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                color = scheme.onSurfaceVariant,
            )

            if (hasDiffRaw) {
                ConnectedSegmentedPill(
                    items = listOf("Final", "Original"),
                    selectedIndex = if (showOriginal) 1 else 0,
                    onSelect = { showOriginal = it == 1 },
                    compact = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            SelectionContainer {
                Text(
                    text = bodyText,
                    style = BoloTranscriptStyle,
                    color = scheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                OutlinedButton(
                    onClick = { onCopy(bodyText) },
                    modifier = Modifier.weight(1f).heightIn(min = BoloSpacing.MinTouchTarget),
                ) { Text("Copy", maxLines = 1) }
                OutlinedButton(
                    onClick = { onShare(bodyText) },
                    modifier = Modifier.weight(1f).heightIn(min = BoloSpacing.MinTouchTarget),
                ) { Text("Share", maxLines = 1) }
                OutlinedButton(
                    onClick = onTogglePin,
                    modifier = Modifier.weight(1f).heightIn(min = BoloSpacing.MinTouchTarget),
                ) { Text(if (entry.isPinned) "Unpin" else "Pin", maxLines = 1) }
                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) { Text("Delete", color = scheme.error, maxLines = 1) }
            }

            Text(
                text = "Re-process original speech",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                BoloModeCatalog.pinnedDefaults.forEach { mode ->
                    OutlinedButton(
                        onClick = {
                            onReprocess(
                                mode.id,
                                BoloModeCatalog.effectiveOutputLanguage(mode.id, selectedLang),
                                selectedTone,
                            )
                        },
                        enabled = !isReprocessing,
                        modifier = Modifier.weight(1f).heightIn(min = BoloSpacing.MinTouchTarget),
                    ) { Text(mode.shortLabel, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }

            TextButton(
                onClick = { showMoreModes = !showMoreModes },
                enabled = !isReprocessing,
                modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
            ) {
                Text(if (showMoreModes) "Hide extra modes" else "More modes & tone")
            }

            if (showMoreModes) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                ) {
                    BoloModeCatalog.extraModes.forEach { m ->
                        FilterChip(
                            selected = selectedExtraMode == m.id,
                            onClick = { selectedExtraMode = m.id },
                            label = { Text(m.label) },
                        )
                    }
                    customModes.forEach { c ->
                        FilterChip(
                            selected = selectedExtraMode == c.id,
                            onClick = { selectedExtraMode = c.id },
                            label = { Text(c.label) },
                        )
                    }
                }
                ConnectedSegmentedPill(
                    items = OutputLanguage.entries.map { it.fullLabel },
                    selectedIndex = OutputLanguage.entries.indexOf(selectedLang),
                    onSelect = { selectedLangName = OutputLanguage.entries[it].name },
                    compact = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                ConnectedSegmentedPill(
                    items = BoloTone.entries.map { it.label },
                    selectedIndex = BoloTone.entries.indexOf(selectedTone),
                    onSelect = { selectedToneName = BoloTone.entries[it].name },
                    compact = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = { onReprocess(selectedExtraMode, selectedLang, selectedTone) },
                    enabled = !isReprocessing,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Text(if (isReprocessing) "Re-processing..." else "Re-process & Copy")
                }
            }
        }
    }
}
