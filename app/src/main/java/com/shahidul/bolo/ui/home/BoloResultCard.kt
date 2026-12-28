package com.shahidul.bolo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.accessibility.PasteOutcome
import com.shahidul.bolo.ai.DictationDeliveryResult
import com.shahidul.bolo.ai.Stage2Status
import com.shahidul.bolo.ui.components.ConnectedSegmentedPill
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.BoloTranscriptStyle
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme
import java.util.Locale

/**
 * Editorial Direction A transcript result card with Final/Original toggle,
 * matra-safe Promito Bangla typography (17sp / 30sp), and 1-tap Copy / Share / Re-roll (D-14).
 */
@Composable
internal fun DictationResultCard(
    result: DictationDeliveryResult,
    isRerolling: Boolean,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onReroll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    val panelBg = if (isDark) scheme.surfaceContainer else scheme.surfaceContainerLowest
    var showOriginal by rememberSaveable(result.rawTranscript) { mutableStateOf(false) }

    val displayedText = if (showOriginal) result.rawTranscript else result.finalText
    val elapsedSec = String.format(Locale.US, "%.1fs", result.totalElapsedMs / 1000.0)
    val isFallback = result.stage2Status == Stage2Status.FALLBACK_STAGE1_ONLY

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SheetLarge),
        color = panelBg,
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = "${result.modeLabel} \u2022 ${result.outputLanguage.shortLabel} \u2022 $elapsedSec",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                    )
                    val pasteTag = when (result.pasteOutcome) {
                        PasteOutcome.PASTED_AT_CURSOR -> " \u2022 Pasted at cursor"
                        PasteOutcome.PASSWORD_BLOCKED -> " \u2022 Password blocked"
                        else -> ""
                    }
                    val routeText = when (result.stage2Status) {
                        Stage2Status.APPLIED -> "${result.stage1Model} \u2192 ${result.stage2Model}$pasteTag"
                        Stage2Status.SKIPPED_INSTANT_RAW -> "${result.stage1Model} (Instant Raw)$pasteTag"
                        Stage2Status.FALLBACK_STAGE1_ONLY -> "Stage 1 fallback (Flash busy) \u2022 tap Re-roll$pasteTag"
                    }
                    Text(
                        text = routeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isFallback) {
                            if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight
                        } else {
                            scheme.onSurfaceVariant
                        },
                    )
                }

                ConnectedSegmentedPill(
                    items = listOf("Final", "Original"),
                    selectedIndex = if (showOriginal) 1 else 0,
                    onSelect = { showOriginal = it == 1 },
                    compact = true,
                    modifier = Modifier.widthIn(min = 144.dp, max = 160.dp),
                )
            }

            Text(
                text = displayedText,
                style = BoloTranscriptStyle,
                color = scheme.onSurface,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { onCopy(displayedText) },
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_content_copy),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp).size(18.dp),
                    )
                    Text("Copy")
                }

                OutlinedButton(
                    onClick = { onShare(displayedText) },
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_share),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp).size(18.dp),
                    )
                    Text("Share")
                }

                OutlinedButton(
                    onClick = onReroll,
                    enabled = !isRerolling,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .heightIn(min = BoloSpacing.MinTouchTarget)
                        .widthIn(min = 104.dp),
                ) {
                    if (isRerolling) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            trackColor = Color.Transparent,
                        )
                    } else {
                        Icon(
                            painter = painterResource(R.drawable.ic_ms_refresh),
                            contentDescription = null,
                            modifier = Modifier.padding(end = 6.dp).size(18.dp),
                        )
                        Text("Re-roll")
                    }
                }
            }
        }
    }
}
