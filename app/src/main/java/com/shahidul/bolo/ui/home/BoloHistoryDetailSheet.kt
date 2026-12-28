package com.shahidul.bolo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.shahidul.bolo.data.db.DictationHistoryEntity
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.ConnectedSegmentedPill
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloTranscriptStyle

/**
 * T17: Material 3 modal bottom sheet with the full scrollable, selectable transcript,
 * Original/Final toggle, Copy, Pin/Unpin, Delete and 1-tap re-process into the priority modes.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryDetailSheet(
    entry: DictationHistoryEntity,
    isReprocessing: Boolean,
    onDismiss: () -> Unit,
    onCopy: (String) -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
    onReprocess: (String) -> Unit,
    onMoreModes: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var showOriginal by rememberSaveable(entry.id) { mutableStateOf(false) }
    val bodyText = if (showOriginal) entry.rawTranscript else entry.finalText

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
        ) {
            Text(
                text = "${entry.modeLabel} \u2022 ${entry.outputLanguage}",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
            )
            ConnectedSegmentedPill(
                items = listOf("Final", "Original"),
                selectedIndex = if (showOriginal) 1 else 0,
                onSelect = { showOriginal = it == 1 },
                compact = true,
                modifier = Modifier.fillMaxWidth(),
            )
            SelectionContainer {
                Text(
                    text = bodyText,
                    style = BoloTranscriptStyle,
                    color = scheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp)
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
                ) { Text("Copy") }
                OutlinedButton(
                    onClick = onTogglePin,
                    modifier = Modifier.weight(1f).heightIn(min = BoloSpacing.MinTouchTarget),
                ) { Text(if (entry.isPinned) "Unpin" else "Pin") }
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier.weight(1f).heightIn(min = BoloSpacing.MinTouchTarget),
                ) { Text("Delete") }
            }
            Text(
                text = "Re-process as",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                listOf(
                    BoloModeCatalog.EVERYDAY_ID to "Everyday",
                    BoloModeCatalog.PROMPT_AGENT_ID to "Prompt Agent",
                    BoloModeCatalog.BANGLA_COMPOSE_ID to "Compose",
                ).forEach { (id, label) ->
                    OutlinedButton(
                        onClick = { onReprocess(id) },
                        enabled = !isReprocessing,
                        modifier = Modifier.weight(1f).heightIn(min = BoloSpacing.MinTouchTarget),
                    ) { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
            TextButton(
                onClick = onMoreModes,
                enabled = !isReprocessing,
                modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
            ) { Text("More modes") }
        }
    }
}
