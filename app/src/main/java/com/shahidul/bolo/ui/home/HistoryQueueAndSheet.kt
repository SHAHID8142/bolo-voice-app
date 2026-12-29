package com.shahidul.bolo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.data.db.PendingSessionEntity
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors

@Composable
internal fun QueuedSessionCard(
    item: PendingSessionEntity,
    isRetrying: Boolean,
    isDark: Boolean,
    onRetry: () -> Unit,
    onDiscard: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val container = if (isDark) BoloStatusColors.WarnAmberContainerDark else BoloStatusColors.WarnAmberContainerLight
    val accent = if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SlabOuter),
        color = container,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_schedule),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Queued offline \u2022 ${item.modeLabel}",
                        style = MaterialTheme.typography.titleMedium,
                        color = accent,
                    )
                }
                Text(
                    text = "${item.segmentCount} seg \u2022 ${DictationStateMachine.formatDuration(item.totalDurationMs)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = accent,
                )
            }
            Text(
                text = item.lastError ?: "Audio saved safely on device. Auto-sends when internet returns.",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onRetry,
                    enabled = !isRetrying,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    if (isRetrying) {
                        CircularProgressIndicator(
                            modifier = Modifier.padding(end = 8.dp).size(16.dp),
                            strokeWidth = 2.dp,
                            color = scheme.onPrimary,
                            trackColor = Color.Transparent,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_refresh),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp).size(18.dp),
                        )
                    }
                    Text(if (isRetrying) "Sending..." else "Retry Now")
                }
                OutlinedButton(
                    onClick = onDiscard,
                    enabled = !isRetrying,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Text("Discard")
                }
            }
        }
    }
}

@Composable
internal fun HistoryEmptyStateCard(
    slabBg: Color,
    hasActiveSearchOrFilter: Boolean,
    onClearFilters: () -> Unit,
    onStartDictating: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SlabOuter),
        color = slabBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = if (hasActiveSearchOrFilter) "No matching entries" else "No saved history yet",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
            )
            Text(
                text = if (hasActiveSearchOrFilter) {
                    "Try a different Bangla/English word or reset the active filter."
                } else {
                    "Every dictation is automatically saved right here on your phone for 30 days."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = if (hasActiveSearchOrFilter) onClearFilters else onStartDictating,
                shape = RoundedCornerShape(BoloRadius.Pill),
                modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
            ) {
                Text(if (hasActiveSearchOrFilter) "Clear search & filters" else "Go to Home & Speak")
            }
        }
    }
}
