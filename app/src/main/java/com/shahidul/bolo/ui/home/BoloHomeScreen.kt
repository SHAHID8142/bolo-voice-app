package com.shahidul.bolo.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.session.DictationPhase
import com.shahidul.bolo.session.DictationSessionState
import com.shahidul.bolo.session.DictationStateMachine
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.ConnectedSegmentedPill
import com.shahidul.bolo.ui.components.ManualModesStudio
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.components.PermissionOnboardingList
import com.shahidul.bolo.ui.components.RecordingControlBar
import com.shahidul.bolo.ui.components.expressiveSlabShape
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.BoloThemeMode
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme

@Composable
fun BoloHomeScreen(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit,
    settings: BoloSettings,
    session: DictationSessionState,
    permissions: Chunk1PermissionSnapshot,
    overlayRunning: Boolean,
    onToggleOverlay: () -> Unit,
    onStartInAppRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onUndoSegment: () -> Unit,
    onDiscardSession: () -> Unit,
    onSendSegments: () -> Unit,
    onSelectMode: (String) -> Unit,
    onSelectLanguage: (OutputLanguage) -> Unit,
    onSelectTone: (BoloTone) -> Unit,
    onSelectTheme: (BoloThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleHideFullscreen: (Boolean) -> Unit,
    onPermissionRowClick: (Int) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    var showOriginalSample by rememberSaveable { mutableStateOf(false) }

    val activeModeLabel = BoloModeCatalog.all.find { it.id == settings.activeModeId }?.label ?: "Polish"
    val slabBg = if (isDark) scheme.surfaceContainer else scheme.surfaceContainerLowest

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = scheme.background,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = BoloSpacing.Large, vertical = BoloSpacing.Medium),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Large),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Bolo",
                        style = MaterialTheme.typography.headlineMedium,
                        color = scheme.onBackground,
                    )
                    Text(
                        text = "$activeModeLabel \u2022 ${settings.outputLanguage.fullLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
                val badgeBg = if (overlayRunning) {
                    if (isDark) BoloStatusColors.SuccessContainerDark else BoloStatusColors.SuccessContainerLight
                } else {
                    scheme.surfaceContainerHigh
                }
                val badgeFg = if (overlayRunning) {
                    if (isDark) BoloStatusColors.SuccessDark else BoloStatusColors.SuccessLight
                } else {
                    scheme.onSurfaceVariant
                }
                Surface(
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    color = badgeBg,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(badgeFg),
                        )
                        Text(
                            text = if (overlayRunning) "Orb Active" else "Orb Off",
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                        )
                    }
                }
            }

            ConnectedSegmentedPill(
                items = listOf("Dictate", "Modes", "Setup"),
                selectedIndex = selectedTab.coerceIn(0, 2),
                onSelect = onSelectTab,
                usePrimaryActive = true,
                modifier = Modifier.fillMaxWidth(),
            )

            when (selectedTab) {
                0 -> DictateTabContent(
                    slabBg = slabBg,
                    overlayRunning = overlayRunning,
                    hasOverlayPerm = permissions.hasOverlay,
                    hasMicPerm = permissions.hasMic,
                    session = session,
                    activeModeLabel = activeModeLabel,
                    outputLanguage = settings.outputLanguage,
                    onToggleOverlay = onToggleOverlay,
                    onStartInAppRecording = onStartInAppRecording,
                    onStopRecording = onStopRecording,
                    onUndoSegment = onUndoSegment,
                    onDiscardSession = onDiscardSession,
                    onSendSegments = onSendSegments,
                )

                1 -> ManualModesStudio(
                    selectedModeId = settings.activeModeId,
                    outputLanguage = settings.outputLanguage,
                    selectedTone = settings.tone,
                    showOriginalTranscript = showOriginalSample,
                    onSelectMode = onSelectMode,
                    onSelectLanguage = onSelectLanguage,
                    onSelectTone = onSelectTone,
                    onToggleOriginal = { showOriginalSample = it },
                )

                else -> SetupTabContent(
                    slabBg = slabBg,
                    settings = settings,
                    permissions = permissions,
                    onPermissionRowClick = onPermissionRowClick,
                    onSelectTheme = onSelectTheme,
                    onToggleDynamicColor = onToggleDynamicColor,
                    onToggleHideFullscreen = onToggleHideFullscreen,
                )
            }

            Spacer(modifier = Modifier.height(BoloSpacing.XLarge))
        }
    }
}

@Composable
private fun DictateTabContent(
    slabBg: androidx.compose.ui.graphics.Color,
    overlayRunning: Boolean,
    hasOverlayPerm: Boolean,
    hasMicPerm: Boolean,
    session: DictationSessionState,
    activeModeLabel: String,
    outputLanguage: OutputLanguage,
    onToggleOverlay: () -> Unit,
    onStartInAppRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onUndoSegment: () -> Unit,
    onDiscardSession: () -> Unit,
    onSendSegments: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    // Hero Floating Voice Orb control surface
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SheetLarge),
        color = slabBg,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Large),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Floating Voice Orb",
                    style = MaterialTheme.typography.titleLarge,
                    color = scheme.onSurface,
                )
                Text(
                    text = if (overlayRunning) {
                        "Tap for Quick Ball. Hold to record a segment. Slide up to lock, slide inward to cancel."
                    } else if (!hasOverlayPerm) {
                        "Allow Display over other apps to float Bolo over WhatsApp and dev tools, or record directly below."
                    } else {
                        "Turn on the floating orb to dictate over any app on your phone."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                Button(
                    onClick = onToggleOverlay,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (overlayRunning) scheme.secondaryContainer else scheme.primary,
                        contentColor = if (overlayRunning) scheme.onSecondaryContainer else scheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(
                            if (overlayRunning) R.drawable.ic_ms_visibility_off else R.drawable.ic_ms_layers
                        ),
                        contentDescription = null,
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(18.dp),
                    )
                    Text(
                        text = if (overlayRunning) "Stop Orb" else "Enable Floating Orb",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }

    // In-app accessible fallback / hands-free recording card (works even if overlay permission declined)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SlabOuter),
        color = slabBg,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (session.isRecording) "Recording (${session.activeMicSource})" else "In-app capture",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                )
                Text(
                    text = if (!hasMicPerm) {
                        "Tap Record to allow Microphone permission."
                    } else {
                        "Works without overlay • 16\u00A0kHz crash-safe segments"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
            OutlinedButton(
                onClick = if (session.isRecording) onStopRecording else onStartInAppRecording,
                shape = RoundedCornerShape(BoloRadius.Pill),
                modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
            ) {
                Icon(
                    painter = painterResource(if (session.isRecording) R.drawable.ic_ms_stop else R.drawable.ic_ms_mic),
                    contentDescription = null,
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(18.dp),
                )
                Text(text = if (session.isRecording) "Stop" else "Record")
            }
        }
    }

    // Live Segment Control Bar whenever recording or segments exist
    if (session.isRecording || session.segmentCount > 0 || session.phase == DictationPhase.PREPARING_SEND) {
        RecordingControlBar(
            timerText = DictationStateMachine.formatDuration(session.totalDurationMs),
            segmentCount = session.segmentCount,
            activeModeLabel = activeModeLabel,
            outputLanguage = outputLanguage,
            isSending = session.phase == DictationPhase.PREPARING_SEND,
            isLimitWarning = session.isWarningActive,
            isRecording = session.isRecording,
            liveWaveBars = session.liveWaveBars,
            onUndo = onUndoSegment,
            onStop = if (session.isRecording) onStopRecording else onDiscardSession,
            onSend = onSendSegments,
        )
    }

    session.errorNotice?.let { err ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BoloRadius.Inner),
            color = scheme.errorContainer,
        ) {
            Text(
                text = err,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onErrorContainer,
                modifier = Modifier.padding(14.dp),
            )
        }
    }

    session.statusNotice?.let { note ->
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(BoloRadius.Inner),
            color = scheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                if (session.isStaleSession && session.segmentCount > 0) {
                    OutlinedButton(
                        onClick = onDiscardSession,
                        shape = RoundedCornerShape(BoloRadius.Pill),
                    ) {
                        Text("Discard")
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupTabContent(
    slabBg: androidx.compose.ui.graphics.Color,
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
    slabBg: androidx.compose.ui.graphics.Color,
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
