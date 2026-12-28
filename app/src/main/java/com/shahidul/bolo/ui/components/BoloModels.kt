package com.shahidul.bolo.ui.components

import androidx.annotation.DrawableRes
import com.shahidul.bolo.R

enum class OrbUiState(val label: String) {
    IDLE("Idle"),
    RECORDING_HELD("Hold"),
    SLIDE_LOCK_ACTIVE("Lock"),
    SLIDE_CANCEL_ACTIVE("Cancel"),
    SEGMENTS_READY("Ready"),
    SENDING("Sending"),
    LIMIT_WARNING("9:00 Warn"),
}

enum class RecordingFinishAction(val label: String, val shortLabel: String, val description: String) {
    READY_PILL(
        label = "Ready pill (multi-segment)",
        shortLabel = "Ready pill",
        description = "Shows 0:04 pill on the orb. Hold to add more clips or tap orb to Send / Undo.",
    ),
    AUTO_SEND(
        label = "Auto-send immediately",
        shortLabel = "Auto-send",
        description = "Immediately processes and copies to clipboard when you release or stop recording.",
    ),
    AUTO_OPEN_MENU(
        label = "Auto-open Send menu",
        shortLabel = "Auto-open",
        description = "Opens Send / Undo / Discard right beside the orb as soon as recording stops.",
    ),
}

enum class OutputLanguage(val shortLabel: String, val fullLabel: String) {
    AUTO("Auto", "Auto-detect"),
    ENGLISH("EN", "English"),
    BANGLA("BN", "Promito Bangla"),
}

enum class BoloTone(val label: String) {
    CASUAL("Casual"),
    NEUTRAL("Neutral"),
    FORMAL("Formal"),
}

enum class PermissionStatus(val label: String) {
    GRANTED("Enabled"),
    PENDING("Needed"),
    DENIED_FALLBACK("Fallback active"),
}

data class BoloModeSpec(
    val id: String,
    val label: String,
    val description: String,
    @param:DrawableRes val iconRes: Int,
    val isPinnedDefault: Boolean = false,
)

object BoloModeCatalog {
    val all: List<BoloModeSpec> = listOf(
        BoloModeSpec("raw", "Raw", "Exact words, fillers removed", R.drawable.ic_ms_notes, true),
        BoloModeSpec("polish", "Polish", "Clean, clear paragraphs", R.drawable.ic_ms_tune, true),
        BoloModeSpec("prompt", "Prompt", "Structured AI prompt", R.drawable.ic_ms_code, true),
        BoloModeSpec("article", "Article", "Headline and structured sections", R.drawable.ic_ms_article),
        BoloModeSpec("email", "Email & Msg", "Polite body and sign-off", R.drawable.ic_ms_mail),
        BoloModeSpec("summary", "Summary", "Bullets and action items", R.drawable.ic_ms_list),
        BoloModeSpec("dev_feedback", "Dev Feedback", "Problem, observed, expected", R.drawable.ic_ms_bug),
        BoloModeSpec("social", "Social Post", "Calm, scannable post", R.drawable.ic_ms_share),
    )

    val pinnedDefaults: List<BoloModeSpec> = all.filter { it.isPinnedDefault }
}
