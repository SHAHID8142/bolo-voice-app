package com.shahidul.bolo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.data.DiagnosticsStore
import com.shahidul.bolo.session.BoloSessionHolder
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing

/**
 * T09: compact, local-only diagnostics + OnePlus / Android 16 device health card.
 * Shows live permission status, the last 10 request summaries and a sanitized copy action.
 */
@Composable
internal fun DiagnosticsAndHealthCard(
    slabBg: Color,
    permissions: Chunk1PermissionSnapshot,
) {
    val scheme = MaterialTheme.colorScheme
    val context = LocalContext.current
    val allEntries by DiagnosticsStore.entries.collectAsState()
    val recent = remember(allEntries) { allEntries.takeLast(10).reversed() }

    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "Diagnostics & Device Health",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BoloRadius.SlabOuter),
            color = slabBg,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                Text(
                    text = "Stored on this phone only. No audio, transcript text or API keys are recorded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )

                HealthRow(
                    title = "Clipboard delivery",
                    subtitle = "Auto-paste is off by design so sideload updates stay unblocked",
                    healthy = true,
                    onClick = null,
                )
                HealthRow(
                    title = "Display over other apps",
                    subtitle = if (permissions.hasOverlay) "Granted" else "Not granted — tap to allow",
                    healthy = permissions.hasOverlay,
                    onClick = { PermissionHelpers.openOverlaySettings(context) },
                )
                HealthRow(
                    title = "Battery optimization",
                    subtitle = if (permissions.hasBatteryExempt) {
                        "Unrestricted (may use extra standby battery)"
                    } else {
                        "Balanced (recommended — tap only if OxygenOS kills orb)"
                    },
                    healthy = true,
                    onClick = { PermissionHelpers.openBatteryAndAutoLaunchSettings(context) },
                )

                Text(
                    text = if (recent.isEmpty()) "No requests recorded yet." else "Last ${recent.size} requests",
                    style = MaterialTheme.typography.labelMedium,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
                recent.forEach { entry ->
                    Text(
                        text = DiagnosticsStore.formatEntry(entry),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurface,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                OutlinedButton(
                    onClick = {
                        BoloSessionHolder.pipeline.copyToClipboard(DiagnosticsStore.buildSummary())
                        android.widget.Toast.makeText(
                            context,
                            "Diagnostic summary copied.",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text("Copy diagnostic summary")
                }
            }
        }
    }
}

@Composable
private fun HealthRow(
    title: String,
    subtitle: String,
    healthy: Boolean,
    onClick: (() -> Unit)?,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        color = Color.Transparent,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                painter = painterResource(
                    if (healthy) R.drawable.ic_ms_check else R.drawable.ic_ms_warning
                ),
                contentDescription = if (healthy) "Healthy" else "Needs attention",
                tint = if (healthy) scheme.primary else scheme.error,
                modifier = Modifier.size(20.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}
