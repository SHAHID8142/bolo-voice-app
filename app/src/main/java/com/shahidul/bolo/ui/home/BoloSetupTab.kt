package com.shahidul.bolo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.ui.components.ConnectedSegmentedPill
import com.shahidul.bolo.ui.components.PermissionOnboardingList
import com.shahidul.bolo.ui.components.expressiveSlabShape
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloThemeMode

@Composable
internal fun SetupTabContent(
    slabBg: Color,
    settings: BoloSettings,
    permissions: Chunk1PermissionSnapshot,
    onPermissionRowClick: (Int) -> Unit,
    onSelectTheme: (BoloThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleHideFullscreen: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "Chunk 1 permissions & OnePlus setup",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
        PermissionOnboardingList(
            items = permissions.toDisplayItems(),
            onItemClick = { idx, _ -> onPermissionRowClick(idx) },
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "Appearance",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
        ConnectedSegmentedPill(
            items = BoloThemeMode.entries.map { it.label },
            selectedIndex = BoloThemeMode.entries.indexOf(settings.themeMode),
            onSelect = { onSelectTheme(BoloThemeMode.entries[it]) },
            modifier = Modifier.fillMaxWidth(),
        )
        Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.SlabGap)) {
            ToggleSlabRow(
                shape = expressiveSlabShape(0, 2),
                slabBg = slabBg,
                title = "Dynamic Color",
                subtitle = "Adapt Bolo palette to your Android 16 wallpaper",
                checked = settings.dynamicColor,
                onCheckedChange = onToggleDynamicColor,
            )
            ToggleSlabRow(
                shape = expressiveSlabShape(1, 2),
                slabBg = slabBg,
                title = "Hide in fullscreen video & games",
                subtitle = "Keep immersive playback clear of the floating orb",
                checked = settings.hideInFullscreen,
                onCheckedChange = onToggleHideFullscreen,
            )
        }
    }
}

@Composable
private fun ToggleSlabRow(
    shape: RoundedCornerShape,
    slabBg: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = slabBg,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}
