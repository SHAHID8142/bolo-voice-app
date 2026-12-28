package com.shahidul.bolo.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloTranscriptStyle

/**
 * Editorial Manual Mode Studio showing:
 * - Output Language selector (one-shot transcribe + translate + polish)
 * - Tone selector (in-app only)
 * - Built-in Manual Mode rows (Article, Email & Msg, Summary, Dev Feedback, Social, + Custom)
 * - Real Promito Bangla / English translation Transcript Preview Card with Final / Original toggle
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
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BoloSpacing.Large),
    ) {
        // Output Language + Tone controls (flat section, no enclosing card)
        Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
            Text(
                text = "Output language",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                OutputLanguage.entries.forEach { lang ->
                    SelectionPill(
                        label = lang.fullLabel,
                        selected = lang == outputLanguage,
                        onClick = { onSelectLanguage(lang) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
            Text(
                text = "Tone (in-app)",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                BoloTone.entries.forEach { tone ->
                    SelectionPill(
                        label = tone.label,
                        selected = tone == selectedTone,
                        onClick = { onSelectTone(tone) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Real transcript sample proving matra-safe Promito Bangla rendering + translate+polish
        TranscriptPreviewCard(
            activeModeLabel = BoloModeCatalog.all.find { it.id == selectedModeId }?.label ?: "Polish",
            outputLanguage = outputLanguage,
            selectedTone = selectedTone,
            showOriginal = showOriginalTranscript,
            onToggleOriginal = onToggleOriginal,
        )

        // Manual Modes list inside a single clean surface separated by hairlines
        Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
            Text(
                text = "Writing modes",
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurfaceVariant,
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BoloRadius.Sheet),
                color = scheme.surfaceContainerLow,
                border = BorderStroke(1.dp, scheme.outlineVariant),
            ) {
                Column {
                    BoloModeCatalog.all.forEachIndexed { index, mode ->
                        val isSelected = mode.id == selectedModeId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable { onSelectMode(mode.id) }
                                .padding(horizontal = BoloSpacing.Large, vertical = BoloSpacing.Medium),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
                        ) {
                            Icon(
                                painter = painterResource(mode.iconRes),
                                contentDescription = null,
                                tint = if (isSelected) scheme.primary else scheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isSelected) scheme.primary else scheme.onSurface,
                                )
                                Text(
                                    text = mode.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                            if (mode.isPinnedDefault) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_ms_keep),
                                    contentDescription = "Pinned to Quick Ball",
                                    tint = scheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_ms_check),
                                    contentDescription = "Selected mode",
                                    tint = scheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        if (index < BoloModeCatalog.all.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = BoloSpacing.Large),
                                color = scheme.outlineVariant.copy(alpha = 0.55f),
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = BoloSpacing.Large),
                        color = scheme.outlineVariant.copy(alpha = 0.55f),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .clickable { onSelectMode("custom_new") }
                            .padding(horizontal = BoloSpacing.Large, vertical = BoloSpacing.Medium),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_add),
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = "Create custom mode",
                            style = MaterialTheme.typography.labelLarge,
                            color = scheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TranscriptPreviewCard(
    activeModeLabel: String,
    outputLanguage: OutputLanguage,
    selectedTone: BoloTone,
    showOriginal: Boolean,
    onToggleOriginal: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val sampleText = when {
        showOriginal -> "আজকে মুকিম অ্যাপে কাজ শুরু করলাম. প্রচন্ড ভালো রেজাল্ট পাইছি."
        outputLanguage == OutputLanguage.ENGLISH ->
            "Today I started new work on the MUQIME app. The results have been very promising so far."
        else ->
            "আজকে MUQIME অ্যাপে নতুন কাজ শুরু করলাম। প্রচণ্ড ভালো ফলাফল এসেছে।"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.Sheet),
        color = scheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, scheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(BoloSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "$activeModeLabel \u2022 ${outputLanguage.shortLabel} \u2022 ${selectedTone.label}",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.primary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ToggleTextChip("Final", !showOriginal) { onToggleOriginal(false) }
                    ToggleTextChip("Original", showOriginal) { onToggleOriginal(true) }
                }
            }

            Text(
                text = sampleText,
                style = BoloTranscriptStyle,
                color = scheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (showOriginal) "Stage 1 draft (0:42)" else "Stage 2 output (0:42 \u2022 3)",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Large)) {
                    InlineCardAction(R.drawable.ic_ms_refresh, "Re-roll")
                    InlineCardAction(R.drawable.ic_ms_content_copy, "Copy")
                }
            }
        }
    }
}

@Composable
private fun SelectionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .heightIn(min = BoloSpacing.MinTouchTarget)
            .clip(RoundedCornerShape(BoloRadius.Chip))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(BoloRadius.Chip),
        color = if (selected) scheme.primaryContainer else scheme.surfaceContainerLow,
        border = BorderStroke(
            1.dp,
            if (selected) scheme.primary.copy(alpha = 0.65f) else scheme.outlineVariant,
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ToggleTextChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(BoloRadius.Pill))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(BoloRadius.Pill),
        color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerLow,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun InlineCardAction(iconRes: Int, label: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
    }
}
