package com.shahidul.bolo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.data.BoloSettings
import com.shahidul.bolo.data.CustomVocabAndModesStore
import com.shahidul.bolo.data.DailyQuotaSnapshot
import com.shahidul.bolo.data.StoredApiKey
import com.shahidul.bolo.ui.components.expressiveSlabShape
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloStatusColors
import com.shahidul.bolo.ui.theme.LocalBoloDarkTheme

@Composable
internal fun RestrictedSettingsUnlockCard(
    slabBg: Color,
    onOpenAppInfo: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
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
                text = "Android 15/16 Restricted Settings unlock",
                style = MaterialTheme.typography.titleMedium,
                color = scheme.onSurface,
            )
            Text(
                text = "If Display over other apps is greyed out on OnePlus / Android 16:\n1. Tap Display over other apps once\n2. Tap Open App Info below\n3. Tap \u22ee (top-right) \u2192 Allow restricted settings",
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onOpenAppInfo,
                shape = RoundedCornerShape(BoloRadius.Pill),
                modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
            ) {
                Text("Open App Info")
            }
        }
    }
}

@Composable
internal fun GeminiApiKeysSection(
    slabBg: Color,
    keys: List<StoredApiKey>,
    testingKeyId: String?,
    testResults: Map<String, Pair<Boolean, String>>,
    onAddKey: (label: String, key: String) -> Unit,
    onRemoveKey: (id: String) -> Unit,
    onMoveKey: (id: String, delta: Int) -> Unit,
    onTestKey: (StoredApiKey) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalBoloDarkTheme.current
    var labelInput by remember { mutableStateOf("") }
    var keyInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "Gemini API keys (Tink + Keystore encrypted)",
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
                verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
            ) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(BoloRadius.Inner),
                    color = if (isDark) BoloStatusColors.WarnAmberContainerDark else BoloStatusColors.WarnAmberContainerLight,
                ) {
                    Text(
                        text = "Free-tier privacy note: Google may use free-tier AI Studio requests to improve products. Never dictate passwords, OTPs, or sensitive secrets. Backup keys must be from a separate Google Cloud project.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isDark) BoloStatusColors.WarnAmberDark else BoloStatusColors.WarnAmberLight,
                        modifier = Modifier.padding(12.dp),
                    )
                }

                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    label = { Text("Key label (e.g. Primary Project)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text("Gemini API key (AQ.... or AIza...)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        if (keyInput.trim().length >= 16) {
                            onAddKey(labelInput.ifBlank { "Key ${keys.size + 1}" }, keyInput.trim())
                            labelInput = ""
                            keyInput = ""
                        }
                    },
                    enabled = keyInput.trim().length >= 16,
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_add),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp).size(18.dp),
                    )
                    Text("Save Encrypted Key")
                }
            }
        }

        if (keys.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.SlabGap)) {
                keys.forEachIndexed { idx, item ->
                    val statusPair = testResults[item.id]
                    val isTesting = testingKeyId == item.id
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = expressiveSlabShape(idx, keys.size),
                        color = slabBg,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${if (idx == 0) "Primary" else "Backup #$idx"} \u2022 ${item.label}",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = scheme.onSurface,
                                    )
                                    Text(
                                        text = item.maskedPreview,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = scheme.onSurfaceVariant,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    OutlinedButton(
                                        onClick = { onTestKey(item) },
                                        enabled = !isTesting,
                                        shape = RoundedCornerShape(BoloRadius.Pill),
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        modifier = Modifier.heightIn(min = 40.dp),
                                    ) {
                                        if (isTesting) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(14.dp),
                                                strokeWidth = 2.dp,
                                                trackColor = Color.Transparent,
                                            )
                                        } else {
                                            Text("Test")
                                        }
                                    }
                                    if (idx > 0) {
                                        IconButton(onClick = { onMoveKey(item.id, -1) }) {
                                            Text("\u2191", style = MaterialTheme.typography.titleMedium)
                                        }
                                    }
                                    IconButton(onClick = { onRemoveKey(item.id) }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_ms_close),
                                            contentDescription = "Delete key",
                                            tint = scheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                            statusPair?.let { (ok, msg) ->
                                Text(
                                    text = msg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (ok) {
                                        if (isDark) BoloStatusColors.SuccessDark else BoloStatusColors.SuccessLight
                                    } else {
                                        scheme.error
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DailyQuotaCard(
    slabBg: Color,
    quota: DailyQuotaSnapshot,
) {
    val scheme = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "Daily quota meter (resets midnight Pacific Time)",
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
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "PT ${quota.ptDate} \u2022 ${quota.totalRequests} requests today",
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                )
                Text(
                    text = "Stage 1 Transcribe: ${quota.stage1Total} \u2022 Stage 2 Flash: ${quota.stage2Total}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                quota.buckets.forEach { b ->
                    val errSuffix = b.lastErrorCode?.let { " \u2022 last HTTP $it" }.orEmpty()
                    Text(
                        text = "${b.keyLabel} / ${b.modelId}: ${b.requestCount}$errSuffix",
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CustomVocabularySection(
    slabBg: Color,
    vocab: List<String>,
    onAddTerms: (String) -> Unit,
    onRemoveTerm: (String) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var input by remember { mutableStateOf("") }
    val starterTerms = listOf("MUQIME", "SADS", "ChatGPT", "Antigravity")
        .filter { s -> vocab.none { it.equals(s, ignoreCase = true) } }

    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "Custom vocabulary (${vocab.size} / ${CustomVocabAndModesStore.MAX_VOCAB_TERMS})",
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
                verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
            ) {
                Text(
                    text = "Top 100 priority terms get strongest speech biasing in Stage 1 and exact spelling reinforcement in Stage 2.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(BoloSpacing.Small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        label = { Text("Add terms (comma separated)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            if (input.isNotBlank()) {
                                onAddTerms(input)
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank(),
                        shape = RoundedCornerShape(BoloRadius.Pill),
                        modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                    ) {
                        Text("Add")
                    }
                }
                if (starterTerms.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        starterTerms.forEach { term ->
                            OutlinedButton(
                                onClick = { onAddTerms(term) },
                                shape = RoundedCornerShape(BoloRadius.Pill),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            ) {
                                Text("+ $term", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                if (vocab.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        vocab.take(40).forEach { term ->
                            Surface(
                                onClick = { onRemoveTerm(term) },
                                shape = RoundedCornerShape(BoloRadius.Pill),
                                color = scheme.secondaryContainer,
                            ) {
                                Text(
                                    text = "$term \u00D7",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = scheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AiModelsPipelineSection(
    slabBg: Color,
    settings: BoloSettings,
    onSaveModels: (stage1: String, stage2: String) -> Unit,
    onToggleInstantRaw: (Boolean) -> Unit,
    onToggleSpokenInstructions: (Boolean) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var stage1Text by remember(settings.stage1Model) { mutableStateOf(settings.stage1Model) }
    var stage2Text by remember(settings.stage2Model) { mutableStateOf(settings.stage2Model) }

    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "AI models & pipeline",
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
                verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
            ) {
                OutlinedTextField(
                    value = stage1Text,
                    onValueChange = { stage1Text = it },
                    label = { Text("Stage 1 STT model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = stage2Text,
                    onValueChange = { stage2Text = it },
                    label = { Text("Stage 2 Promito & Modes Flash model") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedButton(
                    onClick = { onSaveModels(stage1Text, stage2Text) },
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Text("Save Model IDs")
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Instant Raw (1-step)", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                        Text("Skip Stage 2 when Raw + Auto-detect is selected", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.instantRawOneStep, onCheckedChange = onToggleInstantRaw)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text("Detect spoken instructions", style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
                        Text("Obey opening directives in Polish mode", style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
                    }
                    Switch(checked = settings.spokenInstructionEnabled, onCheckedChange = onToggleSpokenInstructions)
                }
            }
        }
    }
}
