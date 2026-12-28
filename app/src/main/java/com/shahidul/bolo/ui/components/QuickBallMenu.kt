package com.shahidul.bolo.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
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

/**
 * Single-surface Quick Ball floating menu.
 * Follows SADS container discipline: one outer surface, internal grouping via spacing and hairlines.
 */
@Composable
fun QuickBallMenu(
    activeModeId: String,
    outputLanguage: OutputLanguage,
    onSelectMode: (String) -> Unit,
    onSelectLanguage: (OutputLanguage) -> Unit,
    onActionClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.Sheet),
        color = scheme.surfaceContainerLow,
        border = BorderStroke(1.dp, scheme.outlineVariant),
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier.padding(BoloSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
        ) {
            // 3 pinned modes + More (max 4 slots)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                BoloModeCatalog.pinnedDefaults.forEach { mode ->
                    val selected = mode.id == activeModeId
                    ModeChipCompact(
                        label = mode.label,
                        selected = selected,
                        onClick = { onSelectMode(mode.id) },
                        modifier = Modifier.weight(1f),
                    )
                }
                ModeChipCompact(
                    label = "More",
                    selected = BoloModeCatalog.pinnedDefaults.none { it.id == activeModeId },
                    iconRes = R.drawable.ic_ms_more_horiz,
                    onClick = { onActionClick("more_modes") },
                )
            }

            // Orthogonal Output Language selector for one-shot transcribe + translate + polish
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_ms_translate),
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Output",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.End,
                ) {
                    OutputLanguage.entries.forEach { lang ->
                        val selected = lang == outputLanguage
                        Surface(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .widthIn(min = 48.dp)
                                .padding(start = 6.dp)
                                .clip(RoundedCornerShape(BoloRadius.Pill))
                                .clickable { onSelectLanguage(lang) },
                            shape = RoundedCornerShape(BoloRadius.Pill),
                            color = if (selected) scheme.secondaryContainer else scheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (selected) scheme.secondary.copy(alpha = 0.5f) else scheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = lang.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))

            Column {
                QuickBallRow(R.drawable.ic_ms_bolt, "Quick Dictate", "Speak and send immediately") {
                    onActionClick("quick")
                }
                QuickBallRow(R.drawable.ic_ms_touch_app, "Tap to Record", "Hands-free segment start") {
                    onActionClick("tap_toggle")
                }
                QuickBallRow(R.drawable.ic_ms_content_paste, "Edit Clipboard", "Voice reply or rewrite copied text") {
                    onActionClick("edit_clipboard")
                }
            }

            HorizontalDivider(color = scheme.outlineVariant.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                FooterAction(R.drawable.ic_ms_history, "History") { onActionClick("history") }
                FooterAction(R.drawable.ic_ms_settings, "Settings") { onActionClick("settings") }
                FooterAction(R.drawable.ic_ms_visibility_off, "Hide") { onActionClick("hide") }
            }
        }
    }
}

@Composable
private fun ModeChipCompact(
    label: String,
    selected: Boolean,
    @DrawableRes iconRes: Int? = null,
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
        color = if (selected) scheme.primary else scheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = if (selected) scheme.onPrimary else scheme.onSurface,
                    modifier = Modifier.size(18.dp),
                )
            } else {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) scheme.onPrimary else scheme.onSurface,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun QuickBallRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(BoloRadius.Chip))
            .clickable(onClick = onClick)
            .padding(horizontal = BoloSpacing.Small, vertical = BoloSpacing.Small),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = scheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
            Text(text = subtitle, style = MaterialTheme.typography.labelSmall, color = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun FooterAction(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .heightIn(min = BoloSpacing.MinTouchTarget)
            .clip(RoundedCornerShape(BoloRadius.Chip))
            .clickable(onClick = onClick)
            .padding(horizontal = BoloSpacing.Medium),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
    }
}
