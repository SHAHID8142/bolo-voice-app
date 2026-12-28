package com.shahidul.bolo.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.R
import com.shahidul.bolo.data.db.VoiceSnippetEntity
import com.shahidul.bolo.ui.components.expressiveSlabShape
import com.shahidul.bolo.ui.theme.BoloRadius
import com.shahidul.bolo.ui.theme.BoloSpacing

/**
 * Deterministic Voice Snippets manager rendered at the bottom of the Modes studio.
 * When a spoken trigger phrase matches, Bolo expands it directly without extra AI calls.
 */
@Composable
internal fun VoiceSnippetsSection(
    slabBg: Color,
    snippets: List<VoiceSnippetEntity>,
    onAddSnippet: (trigger: String, expansion: String) -> Unit,
    onDeleteSnippet: (Long) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    var triggerInput by remember { mutableStateOf("") }
    var expansionInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(BoloSpacing.Small)) {
        Text(
            text = "Voice Snippets (${snippets.size})",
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
                    text = "Say a short trigger phrase to automatically insert full emails, links, or Bangla sign-offs.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = triggerInput,
                    onValueChange = { triggerInput = it.take(60) },
                    label = { Text("Trigger phrase (e.g. my email)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = expansionInput,
                    onValueChange = { expansionInput = it.take(500) },
                    label = { Text("Expands to...") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        if (triggerInput.isNotBlank() && expansionInput.isNotBlank()) {
                            onAddSnippet(triggerInput.trim(), expansionInput.trim())
                            triggerInput = ""
                            expansionInput = ""
                        }
                    },
                    enabled = triggerInput.isNotBlank() && expansionInput.isNotBlank(),
                    shape = RoundedCornerShape(BoloRadius.Pill),
                    modifier = Modifier.heightIn(min = BoloSpacing.MinTouchTarget),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_ms_add),
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp).size(18.dp),
                    )
                    Text("Save Snippet")
                }

                if (snippets.isNotEmpty()) {
                    Column(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(BoloSpacing.SlabGap),
                    ) {
                        snippets.forEachIndexed { idx, snippet ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = expressiveSlabShape(idx, snippets.size),
                                color = scheme.surfaceContainerHigh,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "\"${snippet.triggerPhrase}\"",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = scheme.primary,
                                        )
                                        Text(
                                            text = snippet.expansionText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = scheme.onSurface,
                                            maxLines = 2,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSnippet(snippet.id) }) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_ms_delete),
                                            contentDescription = "Delete snippet",
                                            tint = scheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
