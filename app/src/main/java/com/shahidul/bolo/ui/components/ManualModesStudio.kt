package com.shahidul.bolo.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.ai.DictationDeliveryResult
import com.shahidul.bolo.data.CustomModeSpec
import com.shahidul.bolo.data.CustomVocabAndModesStore
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloTranscriptStyle
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme

/**
 * Editorial Manual Mode Studio (Direction A: connected pills + elevated transcript canvas + grouped slabs).
 */
@Composable
fun ManualModesStudio(
    selectedModeId: String,
    outputLanguage: OutputLanguage,
    selectedTone: BoloTone,
    showOriginalTranscript: Boolean,
    onSelectMode: (String) -> Unit,
    onSelectLanguage: (OutputLanguage) -> Unit,
    onSelectTone: (BoloTone) -> Unit,
    onToggleOriginal: (Boolean) -> Unit,
    customModes: List<CustomModeSpec> = emptyList(),
    liveResult: DictationDeliveryResult? = null,
    onCreateCustomMode: ((label: String, instruction: String) -> Unit)? = null,
    onDeleteCustomMode: ((id: String) -> Unit)? = null,
    onCopyResult: ((String) -> Unit)? = null,
    onRerollResult: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    val slabDefaultBg = if (isDark) scheme.surfaceContainer else scheme.surfaceContainerLowest
    var showCreateDialog by remember { mutableStateOf(false) }

    val resolvedModeLabel = customModes.find { it.id == selectedModeId }?.label
        ?: BoloModeCatalog.all.find { it.id == selectedModeId }?.label
        ?: "Polish"

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BoloSpacing.Large),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
            Text(
                text = "Output language",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
            ConnectedSegmentedPill(
                items = OutputLanguage.entries.map { it.fullLabel },
                selectedIndex = OutputLanguage.entries.indexOf(outputLanguage),
                onSelect = { onSelectLanguage(OutputLanguage.entries[it]) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
            Text(
                text = "Tone (in-app)",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
            ConnectedSegmentedPill(
                items = BoloTone.entries.map { it.label },
                selectedIndex = BoloTone.entries.indexOf(selectedTone),
                onSelect = { onSelectTone(BoloTone.entries[it]) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        TranscriptPreviewCanvas(
            activeModeLabel = resolvedModeLabel,
            outputLanguage = outputLanguage,
            selectedTone = selectedTone,
            showOriginal = showOriginalTranscript,
            liveResult = liveResult,
            onToggleOriginal = onToggleOriginal,
            onCopy = onCopyResult,
            onReroll = onRerollResult,
        )

        Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
            Text(
                text = "Writing modes",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp),
            )
            val totalRows = BoloModeCatalog.all.size + customModes.size + 1
            Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.SlabGap)) {
                BoloModeCatalog.all.forEachIndexed { index, mode ->
                    val isSelected = mode.id == selectedModeId
                    val rowBg = if (isSelected) scheme.primaryContainer else slabDefaultBg
                    val iconWellBg = if (isSelected) scheme.primary else scheme.surfaceContainerHigh
                    val iconTint = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(expressiveSlabShape(index, totalRows))
                            .clickable { onSelectMode(mode.id) },
                        shape = expressiveSlabShape(index, totalRows),
                        color = rowBg,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(iconWellBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(mode.iconRes),
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) {
                                        scheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    } else {
                                        scheme.onSurfaceVariant
                                    },
                                )
                            }
                            if (mode.isPinnedDefault) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_ms_keep),
                                    contentDescription = "Pinned to Quick Ball",
                                    tint = if (isSelected) {
                                        scheme.onPrimaryContainer
                                    } else {
                                        scheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    },
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(scheme.primary),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_ms_check),
                                        contentDescription = "Selected mode",
                                        tint = scheme.onPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                customModes.forEachIndexed { cIdx, custom ->
                    val rowIndex = BoloModeCatalog.all.size + cIdx
                    val isSelected = custom.id == selectedModeId
                    val rowBg = if (isSelected) scheme.primaryContainer else slabDefaultBg
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(expressiveSlabShape(rowIndex, totalRows))
                            .clickable { onSelectMode(custom.id) },
                        shape = expressiveSlabShape(rowIndex, totalRows),
                        color = rowBg,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(if (isSelected) scheme.primary else scheme.surfaceContainerHigh),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_ms_tune),
                                    contentDescription = null,
                                    tint = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = custom.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) scheme.onPrimaryContainer else scheme.onSurface,
                                )
                                Text(
                                    text = custom.instruction.take(72),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isSelected) scheme.onPrimaryContainer.copy(alpha = 0.8f) else scheme.onSurfaceVariant,
                                )
                            }
                            if (onDeleteCustomMode != null) {
                                IconButton(onClick = { onDeleteCustomMode(custom.id) }) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_ms_close),
                                        contentDescription = "Delete custom mode",
                                        tint = scheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Final slab: Create custom mode
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(expressiveSlabShape(totalRows - 1, totalRows))
                        .clickable {
                            if (onCreateCustomMode != null) showCreateDialog = true else onSelectMode("custom_new")
                        },
                    shape = expressiveSlabShape(totalRows - 1, totalRows),
                    color = slabDefaultBg,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(scheme.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ms_add),
                                contentDescription = null,
                                tint = scheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = "Create custom mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog && onCreateCustomMode != null) {
        var nameInput by remember { mutableStateOf("") }
        var instrInput by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("Create custom mode") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it.take(28) },
                        label = { Text("Mode name (e.g. Client Brief)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = instrInput,
                        onValueChange = { instrInput = it.take(CustomVocabAndModesStore.MAX_INSTRUCTION_CHARS) },
                        label = { Text("Writing instruction (${instrInput.length}/600)") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreateCustomMode(nameInput, instrInput)
                        showCreateDialog = false
                    },
                    enabled = nameInput.isNotBlank() && instrInput.isNotBlank(),
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun TranscriptPreviewCanvas(
    activeModeLabel: String,
    outputLanguage: OutputLanguage,
    selectedTone: BoloTone,
    showOriginal: Boolean,
    liveResult: DictationDeliveryResult?,
    onToggleOriginal: (Boolean) -> Unit,
    onCopy: ((String) -> Unit)?,
    onReroll: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    val canvasBg = if (isDark) scheme.surfaceContainerLow else scheme.surfaceContainerLowest
    val sampleText = when {
        liveResult != null && showOriginal -> liveResult.rawTranscript
        liveResult != null -> liveResult.finalText
        showOriginal -> "আজকে মুকিম অ্যাপে কাজ শুরু করলাম. প্রচন্ড ভালো রেজাল্ট পাইছি."
        outputLanguage == OutputLanguage.ENGLISH ->
            "Today I started new work on the MUQIME app. The results have been very promising so far."
        else ->
            "আজকে MUQIME অ্যাপে নতুন কাজ শুরু করলাম। প্রচণ্ড ভালো ফলাফল এসেছে।"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SlabOuter),
        color = canvasBg,
        shadowElevation = if (isDark) 0.dp else 2.dp,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Large),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "$activeModeLabel \u2022 ${outputLanguage.shortLabel} \u2022 ${selectedTone.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                ConnectedSegmentedPill(
                    items = listOf("Final", "Original"),
                    selectedIndex = if (showOriginal) 1 else 0,
                    onSelect = { onToggleOriginal(it == 1) },
                    compact = true,
                    modifier = Modifier.size(width = 148.dp, height = 38.dp),
                )
            }

            Text(
                text = sampleText,
                style = BoloTranscriptStyle,
                color = scheme.onSurface,
            )

            val metaText = if (liveResult != null) {
                val dur = DictationStateMachine.formatDuration(liveResult.durationMs)
                val segs = liveResult.segmentCount
                if (showOriginal) "Stage 1 draft \u2022 $dur \u2022 $segs" else "Stage 2 output \u2022 $dur \u2022 $segs"
            } else {
                if (showOriginal) "Sample Stage 1 \u2022 0:42" else "Sample output \u2022 0:42 \u2022 3"
            }
            val canReroll = liveResult != null || onReroll == null
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = metaText,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
                    if (canReroll) {
                        TonalPillAction(R.drawable.ic_ms_refresh, "Re-roll") { onReroll?.invoke() }
                    }
                    TonalPillAction(R.drawable.ic_ms_content_copy, "Copy") { onCopy?.invoke(sampleText) }
                }
            }
        }
    }
}

@Composable
private fun TonalPillAction(iconRes: Int, label: String, onClick: () -> Unit = {}) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(BoloRadius.Pill))
            .clickable { onClick() },
        shape = RoundedCornerShape(BoloRadius.Pill),
        color = scheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = null,
                tint = scheme.onSurface,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurface,
            )
        }
    }
}
