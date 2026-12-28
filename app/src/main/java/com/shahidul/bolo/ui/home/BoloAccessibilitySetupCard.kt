package com.shahidul.bolo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme

/**
 * Unified Android 13-16 Restricted Settings + Cursor Auto-Paste Accessibility guide (Contract §5.2).
 */
@Composable
internal fun AccessibilityAndRestrictedCard(
    slabBg: Color,
    permissions: Chunk1PermissionSnapshot,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenAppInfo: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    val autoDisabled = !permissions.hasAccessibility && permissions.accessibilityWasEnabled
    val needsRestrictedGuide = !permissions.hasAccessibility || !permissions.hasOverlay

    if (!needsRestrictedGuide) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BoloRadius.SlabOuter),
            color = slabBg,
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "Cursor auto-paste active",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDark) BoloStatusColors.SuccessDark else BoloStatusColors.SuccessLight,
                )
                Text(
                    text = "Pastes directly at cursor via ACTION_PASTE, skips passwords/OTPs, and keeps a copy on clipboard.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SlabOuter),
        color = slabBg,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
        ) {
            if (autoDisabled) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(BoloRadius.Inner),
                    color = if (isDark) BoloStatusColors.WarnAmberContainerDark else BoloStatusColors.WarnAmberContainerLight,
                ) {
                    Text(
                        text = "Auto-paste was turned off after an OS update or system restart. Tap Re-enable below to turn Bolo back on.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (autoDisabled) {
                        "Re-enable Auto-paste & Restricted Settings"
                    } else {
                        "Android 15/16 Restricted Settings & Auto-Paste"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                )
                val actionButtonLabel = if (autoDisabled) "Re-enable" else "Accessibility"
                Text(
                    text = "Sideloaded apps need one-time Restricted Settings unlock on OnePlus / Android 16 for Display over apps and Auto-paste:\n" +
                        "1. Tap $actionButtonLabel below \u2192 Downloaded apps \u2192 Bolo once\n" +
                        "2. If greyed out, tap Open App Info below\n" +
                        "3. Tap \u22ee (top-right) \u2192 Allow restricted settings\n" +
                        "4. Return and turn Bolo on (passwords stay strictly blocked)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                Button(
                    onClick = onOpenAccessibilitySettings,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_touch_app),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp).size(18.dp),
                    )
                    Text(if (autoDisabled) "Re-enable" else "Accessibility")
                }
                OutlinedButton(
                    onClick = onOpenAppInfo,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Text("Open App Info")
                }
            }
        }
    }
}
