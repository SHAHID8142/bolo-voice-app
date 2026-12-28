package com.shahidul.bolo.ui.preview

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.FloatingVoiceOrb
import com.shahidul.bolo.ui.components.ManualModesStudio
import com.shahidul.bolo.ui.components.OrbUiState
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.components.PermissionOnboardingList
import com.shahidul.bolo.ui.components.QuickBallMenu
import com.shahidul.bolo.ui.components.RecordingControlBar
import com.shahidul.bolo.ui.theme.BoloSpacing
import com.shahidul.bolo.ui.theme.BoloTheme
import com.shahidul.bolo.ui.theme.BoloThemeMode

@Preview(name = "Light", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun FloatingOrbStatesPreview() {
    BoloTheme(themeMode = BoloThemeMode.SYSTEM, dynamicColor = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(BoloSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Large),
            horizontalAlignment = Alignment.End,
        ) {
            Text(
                text = "Floating Voice Orb \u2022 All 6 States",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.fillMaxWidth(),
            )
            FloatingVoiceOrb(state = OrbUiState.IDLE)
            FloatingVoiceOrb(state = OrbUiState.RECORDING_HELD, timerText = "0:18")
            FloatingVoiceOrb(state = OrbUiState.SLIDE_LOCK_ACTIVE, timerText = "1:04")
            FloatingVoiceOrb(state = OrbUiState.SLIDE_CANCEL_ACTIVE)
            FloatingVoiceOrb(state = OrbUiState.SEGMENTS_READY, timerText = "0:42", segmentCount = 3)
            FloatingVoiceOrb(state = OrbUiState.LIMIT_WARNING)
        }
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun QuickBallAndBarPreview() {
    BoloTheme(themeMode = BoloThemeMode.SYSTEM, dynamicColor = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(BoloSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Large),
        ) {
            Text(
                text = "Quick Ball & Segment Bar",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            QuickBallMenu(
                activeModeId = "polish",
                outputLanguage = OutputLanguage.ENGLISH,
                onSelectMode = {},
                onSelectLanguage = {},
                onActionClick = {},
            )
            RecordingControlBar(
                timerText = "0:42",
                segmentCount = 3,
                activeModeLabel = "Polish",
                outputLanguage = OutputLanguage.ENGLISH,
                isSending = false,
                onUndo = {},
                onStop = {},
                onSend = {},
            )
            RecordingControlBar(
                timerText = "0:42",
                segmentCount = 3,
                activeModeLabel = "Polish",
                outputLanguage = OutputLanguage.ENGLISH,
                isSending = true,
                onUndo = {},
                onStop = {},
                onSend = {},
            )
        }
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412, heightDp = 1120, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", showBackground = true, widthDp = 412, heightDp = 1120, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun ManualModesAndTranslatePreview() {
    BoloTheme(themeMode = BoloThemeMode.SYSTEM, dynamicColor = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(BoloSpacing.Large),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
        ) {
            Text(
                text = "Manual Modes & Translate",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            ManualModesStudio(
                selectedModeId = "article",
                outputLanguage = OutputLanguage.AUTO,
                selectedTone = BoloTone.FORMAL,
                showOriginalTranscript = false,
                onSelectMode = {},
                onSelectLanguage = {},
                onSelectTone = {},
                onToggleOriginal = {},
            )
        }
    }
}

@Preview(name = "Light", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_NO)
@Preview(name = "Dark", showBackground = true, widthDp = 412, uiMode = Configuration.UI_MODE_NIGHT_YES)
@Composable
fun OnboardingCardsPreview() {
    BoloTheme(themeMode = BoloThemeMode.SYSTEM, dynamicColor = false) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(BoloSpacing.Medium),
        ) {
            Text(
                text = "Chunk 1 Setup Permissions",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            PermissionOnboardingList()
        }
    }
}
