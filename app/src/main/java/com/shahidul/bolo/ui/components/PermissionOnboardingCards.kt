package com.shahidul.bolo.ui.components

import androidx.annotation.DrawableRes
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
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme

data class PermissionItemSpec(
    @param:DrawableRes val iconRes: Int,
    val title: String,
    val reason: String,
    val status: PermissionStatus,
)

object Chunk1PermissionCatalog {
    val previewItems = listOf(
        PermissionItemSpec(
            iconRes = R.drawable.ic_ms_mic,
            title = "Microphone",
            reason = "Capture speech segments at 16\u00A0kHz.",
            status = PermissionStatus.GRANTED,
        ),
        PermissionItemSpec(
            iconRes = R.drawable.ic_ms_layers,
            title = "Display over other apps",
            reason = "Keep the floating voice orb available everywhere.",
            status = PermissionStatus.PENDING,
        ),
        PermissionItemSpec(
            iconRes = R.drawable.ic_ms_notifications,
            title = "Notifications",
            reason = "Required indicator while recording is active.",
            status = PermissionStatus.GRANTED,
        ),
        PermissionItemSpec(
            iconRes = R.drawable.ic_ms_bluetooth,
            title = "Bluetooth headset mic",
            reason = "Optional auto-routing; falls back to phone mic.",
            status = PermissionStatus.DENIED_FALLBACK,
        ),
        PermissionItemSpec(
            iconRes = R.drawable.ic_ms_battery,
            title = "OxygenOS Battery & Auto-launch",
            reason = "Prevent OnePlus from stopping the idle floating orb.",
            status = PermissionStatus.PENDING,
        ),
    )
}

/**
 * Chunk 1 onboarding permissions styled with Android 16 Expressive Grouped Slabs (zero outer borders or dividers).
 */
@Composable
fun PermissionOnboardingList(
    items: List<PermissionItemSpec> = Chunk1PermissionCatalog.previewItems,
    onItemClick: ((Int, PermissionItemSpec) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    val slabBg = if (isDark) scheme.surfaceContainer else scheme.surfaceContainerLowest

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(BoloSpacing.SlabGap),
    ) {
        items.forEachIndexed { index, item ->
            val (badgeBg, badgeFg) = when (item.status) {
                PermissionStatus.GRANTED -> if (isDark) {
                    BoloStatusColors.SuccessContainerDark to BoloStatusColors.SuccessDark
                } else {
                    BoloStatusColors.SuccessContainerLight to BoloStatusColors.SuccessLight
                }
                PermissionStatus.PENDING -> scheme.secondaryContainer to scheme.onSecondaryContainer
                PermissionStatus.DENIED_FALLBACK -> if (isDark) {
                    BoloStatusColors.WarnAmberContainerDark to BoloStatusColors.WarnAmberDark
                } else {
                    BoloStatusColors.WarnAmberContainerLight to BoloStatusColors.WarnAmberLight
                }
            }

            val slabShape = expressiveSlabShape(index, items.size)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(slabShape)
                    .then(
                        if (onItemClick != null) {
                            Modifier.clickable { onItemClick(index, item) }
                        } else {
                            Modifier
                        }
                    ),
                shape = slabShape,
                color = slabBg,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(scheme.surfaceContainerHigh),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(item.iconRes),
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = scheme.onSurface,
                        )
                        Text(
                            text = item.reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        color = badgeBg,
                    ) {
                        Text(
                            text = item.status.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}
