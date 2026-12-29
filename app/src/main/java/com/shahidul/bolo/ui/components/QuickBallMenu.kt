package com.shahidul.bolo.ui.components

import android.view.HapticFeedbackConstants
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme

/**
 * Orb-anchored Quick Ball floating menu (Direction A + D-20 single-orb control):
 * - When idle: Quick Dictate, Tap to Record, Edit Clipboard
 * - When segments ready: Prominent Send Now, Undo Last Clip, Discard (+ hold orb to add clips)
 * - When recording locked: Stop & Save or Cancel
 */
@Composable
fun QuickBallMenu(
    activeModeId: String,
    outputLanguage: OutputLanguage,
    onSelectMode: (String) -> Unit,
    onSelectLanguage: (OutputLanguage) -> Unit,
    onActionClick: (String) -> Unit,
    segmentCount: Int = 0,
    pendingTimerText: String = "0:00",
    isRecordingLocked: Boolean = false,
    isSending: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    val view = LocalView.current
    val sheetBg = if (isDark) scheme.surfaceContainer else scheme.surfaceContainerLow
    val slabBg = if (isDark) scheme.surfaceContainerHigh else scheme.surfaceContainerLowest

    val idleActions = listOf(
        Triple(R.drawable.ic_ms_bolt, "Quick Dictate", "Speak and send immediately" to "quick"),
        Triple(R.drawable.ic_ms_touch_app, "Tap to Record", "Hands-free segment start" to "tap_toggle"),
        Triple(R.drawable.ic_ms_content_paste, "Edit Clipboard", "Voice reply or rewrite copied text" to "edit_clipboard"),
    )

    val sheetShape = RoundedCornerShape(BoloRadius.SheetLarge)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .boloFloatingShadow(shape = sheetShape, isDark = isDark, elevated = true),
        shape = sheetShape,
        color = sheetBg,
        shadowElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(BoloSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
        ) {
            if (isRecordingLocked) {
                Button(
                    onClick = { onActionClick("stop_locked") },
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_stop),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 8.dp).size(18.dp),
                    )
                    Text("Stop & Save ($pendingTimerText)")
                }
            } else if (segmentCount > 0) {
                Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
                    Button(
                        onClick = { onActionClick("send") },
                        enabled = !isSending,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_send),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 8.dp).size(18.dp),
                        )
                        Text(
                            if (isSending) "Sending..." else "Send Now ($pendingTimerText \u2022 $segmentCount seg)",
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                    ) {
                        OutlinedButton(
                            onClick = { onActionClick("undo") },
                            enabled = !isSending,
                            shape = RoundedCornerShape(BoloRadius.Pill),
                            modifier = Modifier.weight(1f).heightIn(min = BoloSpacing.MinTouchTarget),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ms_undo),
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp).size(16.dp),
                            )
                            Text("Undo")
                        }
                        OutlinedButton(
                            onClick = { onActionClick("discard") },
                            enabled = !isSending,
                            shape = RoundedCornerShape(BoloRadius.Pill),
                            modifier = Modifier.weight(1f).heightIn(min = BoloSpacing.MinTouchTarget),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ms_delete),
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp).size(16.dp),
                            )
                            Text("Discard")
                        }
                    }
                }
            }

            // Connected 4-slot Mode Strip (3 pinned modes + More)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(BoloRadius.Pill),
                color = scheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BoloModeCatalog.pinnedDefaults.forEach { mode ->
                        val selected = mode.id == activeModeId
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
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
                            )
                        }
                    }
                    val moreSelected = BoloModeCatalog.pinnedDefaults.none { it.id == activeModeId }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(if (moreSelected) scheme.primary else Color.Transparent)
                            .clickable { onActionClick("more_modes") },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_more_horiz),
                            contentDescription = "More modes",
                            tint = if (moreSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            // Inline Output Language Segmented Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_translate),
                        contentDescription = null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = if (activeModeId == BoloModeCatalog.PROMPT_AGENT_ID) "Output (EN)" else "Output",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
                val effectiveLang = BoloModeCatalog.effectiveOutputLanguage(activeModeId, outputLanguage)
                ConnectedSegmentedPill(
                    items = OutputLanguage.entries.map { it.shortLabel },
                    selectedIndex = OutputLanguage.entries.indexOf(effectiveLang),
                    onSelect = { onSelectLanguage(OutputLanguage.entries[it]) },
                    compact = true,
                    modifier = Modifier.weight(1f),
                )
            }

            if (segmentCount == 0 && !isRecordingLocked) {
                Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.SlabGap)) {
                    idleActions.forEachIndexed { index, (iconRes, title, subAndKey) ->
                        val (subtitle, actionKey) = subAndKey
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(expressiveSlabShape(index, idleActions.size))
                                .clickable { onActionClick(actionKey) },
                            shape = expressiveSlabShape(index, idleActions.size),
                            color = slabBg,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 58.dp)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(scheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(iconRes),
                                        contentDescription = null,
                                        tint = scheme.onPrimaryContainer,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = scheme.onSurface,
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (segmentCount > 0 && !isRecordingLocked) {
                Text(
                    text = "Hold the floating orb anytime to record another clip.",
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
            }

            // Quiet footer actions (>=48dp touch targets)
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
private fun FooterAction(
    @DrawableRes iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .heightIn(min = BoloSpacing.MinTouchTarget)
            .clip(RoundedCornerShape(BoloRadius.Pill))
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
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
        )
    }
}
