package com.shahidul.bolo.ui.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.FloatingVoiceOrb
import com.shahidul.bolo.ui.components.ManualModesStudio
import com.shahidul.bolo.ui.components.OrbUiState
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.components.PermissionOnboardingList
import com.shahidul.bolo.ui.components.QuickBallMenu
import com.shahidul.bolo.ui.components.RecordingControlBar
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloThemeMode

private enum class PreviewTab(val label: String) {
    ORB("Orb & Bar"),
    MENU("Quick Ball"),
    MODES("Modes"),
    ONBOARDING("Setup"),
}

@Composable
fun PreviewShowcaseScreen(
    themeMode: BoloThemeMode,
    dynamicColor: Boolean,
    onThemeModeChange: (BoloThemeMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
) {
    var activeTab by rememberSaveable { mutableStateOf(PreviewTab.ORB) }
    var orbState by rememberSaveable { mutableStateOf(OrbUiState.RECORDING_HELD) }
    var dockedRight by rememberSaveable { mutableStateOf(true) }
    var isSending by rememberSaveable { mutableStateOf(false) }
    var selectedModeId by rememberSaveable { mutableStateOf("polish") }
    var outputLanguage by rememberSaveable { mutableStateOf(OutputLanguage.ENGLISH) }
    var selectedTone by rememberSaveable { mutableStateOf(BoloTone.NEUTRAL) }
    var showOriginal by rememberSaveable { mutableStateOf(false) }
    var lastAction by rememberSaveable { mutableStateOf("Tap any control to test preview state") }

    val scheme = MaterialTheme.colorScheme

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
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
                        text = "Bolo Preview",
                        style = MaterialTheme.typography.headlineMedium,
                        color = scheme.onBackground,
                    )
                    Text(
                        text = "Component gate \u2022 Material 3 Expressive",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_palette),
                        contentDescription = "Dynamic color",
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Switch(
                        checked = dynamicColor,
                        onCheckedChange = onDynamicColorChange,
                    )
                }
            }

            // Adaptive theme switcher (System / Light / Dark)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                BoloThemeMode.entries.forEach { mode ->
                    val selected = mode == themeMode
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(BoloRadius.Pill))
                            .clickable { onThemeModeChange(mode) },
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        color = if (selected) scheme.primary else scheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (selected) scheme.primary else scheme.outlineVariant,
                        ),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) scheme.onPrimary else scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            // Preview section tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
            ) {
                PreviewTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    Surface(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clip(RoundedCornerShape(BoloRadius.Chip))
                            .clickable { activeTab = tab },
                        shape = RoundedCornerShape(BoloRadius.Chip),
                        color = if (selected) scheme.secondaryContainer else scheme.background,
                        border = BorderStroke(
                            1.dp,
                            if (selected) scheme.secondary.copy(alpha = 0.5f) else scheme.outlineVariant,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) scheme.onSecondaryContainer else scheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            val activeModeLabel = BoloModeCatalog.all.find { it.id == selectedModeId }?.label ?: "Polish"

            when (activeTab) {
                PreviewTab.ORB -> {
                    Text(
                        text = "Floating voice orb states",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                    ) {
                        OrbUiState.entries.forEach { state ->
                            val selected = state == orbState
                            Surface(
                                modifier = Modifier
                                    .heightIn(min = 40.dp)
                                    .clip(RoundedCornerShape(BoloRadius.Pill))
                                    .clickable { orbState = state },
                                shape = RoundedCornerShape(BoloRadius.Pill),
                                color = if (selected) scheme.primaryContainer else scheme.surfaceContainerLow,
                                border = BorderStroke(1.dp, scheme.outlineVariant),
                            ) {
                                Text(
                                    text = state.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                )
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(BoloRadius.Sheet),
                        color = scheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, scheme.outlineVariant),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(BoloSpacing.XLarge),
                            horizontalAlignment = if (dockedRight) Alignment.End else Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
                        ) {
                            FloatingVoiceOrb(
                                state = orbState,
                                timerText = if (orbState == OrbUiState.SEGMENTS_READY) "0:42" else "0:18",
                                segmentCount = 3,
                                dockedRight = dockedRight,
                            )
                            Text(
                                text = if (dockedRight) "Docked right (tap to flip)" else "Docked left (tap to flip)",
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(BoloRadius.Pill))
                                    .clickable { dockedRight = !dockedRight }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = "Segment control bar",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    RecordingControlBar(
                        timerText = if (orbState == OrbUiState.LIMIT_WARNING) "9:00" else "0:42",
                        segmentCount = 3,
                        activeModeLabel = activeModeLabel,
                        outputLanguage = outputLanguage,
                        isSending = isSending,
                        isLimitWarning = orbState == OrbUiState.LIMIT_WARNING,
                        onUndo = { lastAction = "Undo last segment tapped" },
                        onStop = { lastAction = "Stop recording tapped" },
                        onSend = {
                            isSending = !isSending
                            lastAction = if (isSending) "Sending (width locked)" else "Send reset"
                        },
                    )
                    Text(
                        text = lastAction,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }

                PreviewTab.MENU -> {
                    QuickBallMenu(
                        activeModeId = selectedModeId,
                        outputLanguage = outputLanguage,
                        onSelectMode = {
                            selectedModeId = it
                            lastAction = "Mode switched to $it"
                        },
                        onSelectLanguage = {
                            outputLanguage = it
                            lastAction = "Output language set to ${it.fullLabel}"
                        },
                        onActionClick = { action ->
                            if (action == "more_modes") activeTab = PreviewTab.MODES
                            lastAction = "Quick Ball action: $action"
                        },
                    )
                    Text(
                        text = lastAction,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }

                PreviewTab.MODES -> {
                    ManualModesStudio(
                        selectedModeId = selectedModeId,
                        outputLanguage = outputLanguage,
                        selectedTone = selectedTone,
                        showOriginalTranscript = showOriginal,
                        onSelectMode = { selectedModeId = it },
                        onSelectLanguage = { outputLanguage = it },
                        onSelectTone = { selectedTone = it },
                        onToggleOriginal = { showOriginal = it },
                    )
                }

                PreviewTab.ONBOARDING -> {
                    Text(
                        text = "Chunk 1 setup permissions",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    PermissionOnboardingList()
                    Text(
                        text = "Accessibility auto-paste (with Android 16 Restricted Settings guide) arrives in Chunk 3.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(BoloSpacing.XLarge))
        }
    }
}
