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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.data.DailyQuotaSnapshot
import com.shahidul.bolo.data.StoredApiKey
import com.shahidul.bolo.ui.components.ConnectedSegmentedPill
import com.shahidul.bolo.ui.components.PermissionOnboardingList
import com.shahidul.bolo.ui.components.RecordingFinishAction
import com.shahidul.bolo.ui.components.expressiveSlabShape
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloThemeMode
import com.shahidul.bolo.updater.UpdatePhase
import com.shahidul.bolo.updater.UpdateUiState

@Composable
internal fun SetupTabContent(
    slabBg: Color,
    settings: BoloSettings,
    permissions: Chunk1PermissionSnapshot,
    updateState: UpdateUiState,
    apiKeys: List<StoredApiKey>,
    testingKeyId: String?,
    keyTestResults: Map<String, Pair<Boolean, String>>,
    quota: DailyQuotaSnapshot,
    vocab: List<String>,
    onPermissionRowClick: (Int) -> Unit,
    onOpenAppInfo: () -> Unit,
    onSelectTheme: (BoloThemeMode) -> Unit,
    onToggleDynamicColor: (Boolean) -> Unit,
    onToggleHideFullscreen: (Boolean) -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
    onAddApiKey: (label: String, key: String) -> Unit,
    onRemoveApiKey: (id: String) -> Unit,
    onMoveApiKey: (id: String, delta: Int) -> Unit,
    onTestApiKey: (StoredApiKey) -> Unit,
    onAddVocabTerms: (String) -> Unit,
    onRemoveVocabTerm: (String) -> Unit,
    onSaveModels: (stage1: String, stage2: String) -> Unit,
    onToggleInstantRaw: (Boolean) -> Unit,
    onToggleSpokenInstructions: (Boolean) -> Unit,
    onSelectRetentionDays: (Int) -> Unit,
    onSelectFinishAction: (RecordingFinishAction) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme

    GeminiApiKeysSection(
        slabBg = slabBg,
        keys = apiKeys,
        testingKeyId = testingKeyId,
        testResults = keyTestResults,
        onAddKey = onAddApiKey,
        onRemoveKey = onRemoveApiKey,
        onMoveKey = onMoveApiKey,
        onTestKey = onTestApiKey,
    )

    DailyQuotaCard(slabBg = slabBg, quota = quota)

    CustomVocabularySection(
        slabBg = slabBg,
        vocab = vocab,
        onAddTerms = onAddVocabTerms,
        onRemoveTerm = onRemoveVocabTerm,
    )

    AiModelsPipelineSection(
        slabBg = slabBg,
        settings = settings,
        onSaveModels = onSaveModels,
        onToggleInstantRaw = onToggleInstantRaw,
        onToggleSpokenInstructions = onToggleSpokenInstructions,
    )

    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "Permissions & OnePlus setup",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
        PermissionOnboardingList(
            items = permissions.toDisplayItems(),
            onItemClick = { idx, _ -> onPermissionRowClick(idx) },
        )
        if (!permissions.hasOverlay) {
            RestrictedSettingsUnlockCard(
                slabBg = slabBg,
                onOpenAppInfo = onOpenAppInfo,
            )
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "App updates",
            style = MaterialTheme.typography.labelMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp),
        )
        AppUpdatesCard(
            slabBg = slabBg,
            updateState = updateState,
            onCheckUpdates = onCheckUpdates,
            onDownloadUpdate = onDownloadUpdate,
            onInstallUpdate = onInstallUpdate,
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "Floating Orb behavior",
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
                    text = "After recording finishes",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                )
                Text(
                    text = settings.finishAction.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                ConnectedSegmentedPill(
                    items = RecordingFinishAction.entries.map { it.shortLabel },
                    selectedIndex = RecordingFinishAction.entries.indexOf(settings.finishAction),
                    onSelect = { idx -> onSelectFinishAction(RecordingFinishAction.entries[idx]) },
                    compact = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "Local history & privacy",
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
                    text = "History retention period",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                )
                Text(
                    text = "Saved locally in Room SQLite on this phone only. Excluded from cloud backup. Pinned items never auto-delete.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                val retentionOptions = listOf(30 to "30d", 60 to "60d", 90 to "90d", 0 to "Forever")
                ConnectedSegmentedPill(
                    items = retentionOptions.map { it.second },
                    selectedIndex = retentionOptions.indexOfFirst { it.first == settings.retentionDays }
                        .coerceAtLeast(0),
                    onSelect = { idx -> onSelectRetentionDays(retentionOptions[idx].first) },
                    compact = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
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

    // T09: local-only request telemetry + OnePlus / Android 16 device health.
    DiagnosticsAndHealthCard(slabBg = slabBg, permissions = permissions)
}

@Composable
private fun AppUpdatesCard(
    slabBg: Color,
    updateState: UpdateUiState,
    onCheckUpdates: () -> Unit,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isBusy = updateState.phase == UpdatePhase.CHECKING || updateState.phase == UpdatePhase.DOWNLOADING

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(BoloRadius.SlabOuter),
        color = slabBg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Bolo v${updateState.currentVersionName}",
                        style = MaterialTheme.typography.titleMedium,
                        color = scheme.onSurface,
                    )
                    Text(
                        text = "Build ${updateState.currentVersionCode} • SHA-256 & signature verified",
                        style = MaterialTheme.typography.bodyMedium,
                        color = scheme.onSurfaceVariant,
                    )
                }

                when (updateState.phase) {
                    UpdatePhase.AVAILABLE -> {
                        Button(
                            onClick = onDownloadUpdate,
                            shape = RoundedCornerShape(BoloRadius.Pill),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier
                                .heightIn(min = BoloSpacing.MinTouchTarget)
                                .widthIn(min = 124.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_ms_download),
                                contentDescription = null,
                                modifier = Modifier.padding(end = 6.dp).size(18.dp),
                            )
                            Text("Download")
                        }
                    }

                    UpdatePhase.READY_TO_INSTALL,
                    UpdatePhase.NEEDS_UNKNOWN_SOURCES -> {
                        Button(
                            onClick = onInstallUpdate,
                            shape = RoundedCornerShape(BoloRadius.Pill),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scheme.primary,
                                contentColor = scheme.onPrimary,
                            ),
                            modifier = Modifier
                                .heightIn(min = BoloSpacing.MinTouchTarget)
                                .widthIn(min = 124.dp),
                        ) {
                            Text(
                                if (updateState.phase == UpdatePhase.READY_TO_INSTALL) "Install" else "Allow Install"
                            )
                        }
                    }

                    else -> {
                        OutlinedButton(
                            onClick = onCheckUpdates,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(BoloRadius.Pill),
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            modifier = Modifier
                                .heightIn(min = BoloSpacing.MinTouchTarget)
                                .widthIn(min = 112.dp),
                        ) {
                            if (updateState.phase == UpdatePhase.CHECKING) {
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
                                Text("Check")
                            }
                        }
                    }
                }
            }

            if (updateState.phase == UpdatePhase.DOWNLOADING) {
                LinearProgressIndicator(
                    progress = { (updateState.downloadProgressPct / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            updateState.statusMessage?.let { msg ->
                val isErr = updateState.phase == UpdatePhase.ERROR
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(BoloRadius.Inner),
                    color = if (isErr) scheme.errorContainer else scheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isErr) scheme.onErrorContainer else scheme.onSurface,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    )
                }
            }

            updateState.availableRelease?.releaseNotes?.takeIf { it.isNotBlank() }?.let { notes ->
                Text(
                    text = notes.take(220),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
            }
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
