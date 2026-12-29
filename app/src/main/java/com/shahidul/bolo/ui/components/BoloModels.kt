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

/** T15: calm ring drawn around the idle orb for upload, refine, done, queue and error states. */
enum class OrbStatusRing {
    NONE,
    UPLOADING,
    REFINING,
    DONE,
    QUEUED_OFFLINE,
    ERROR,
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
    val shortLabel: String = label,
)

object BoloModeCatalog {
    /** T13: the three priority modes pinned by default in Quick Ball and the Home selector. */
    const val EVERYDAY_ID = "everyday"
    const val PROMPT_AGENT_ID = "prompt_agent"
    const val BANGLA_COMPOSE_ID = "bangla_compose"

    val priorityModes: List<BoloModeSpec> = listOf(
        BoloModeSpec(
            EVERYDAY_ID,
            "Everyday",
            "Natural Bangla, English or Banglish for chats and posts",
            R.drawable.ic_ms_tune,
            isPinnedDefault = true,
            shortLabel = "Everyday",
        ),
        BoloModeSpec(
            PROMPT_AGENT_ID,
            "Prompt Agent",
            "Structured English prompt for AI coding agents",
            R.drawable.ic_ms_code,
            isPinnedDefault = true,
            shortLabel = "Prompt",
        ),
        BoloModeSpec(
            BANGLA_COMPOSE_ID,
            "Bangla Compose",
            "Long-form Promito Bangla writing",
            R.drawable.ic_ms_article,
            isPinnedDefault = true,
            shortLabel = "Compose",
        ),
    )

    /** Every extra mode stays available under `More` and stays compatible with Room history. */
    val extraModes: List<BoloModeSpec> = listOf(
        BoloModeSpec("raw", "Raw", "Exact words, fillers removed", R.drawable.ic_ms_notes),
        BoloModeSpec("polish", "Polish", "Clean, clear paragraphs", R.drawable.ic_ms_tune),
        BoloModeSpec("prompt", "Prompt (classic)", "Structured AI prompt", R.drawable.ic_ms_code),
        BoloModeSpec("article", "Article", "Headline and structured sections", R.drawable.ic_ms_article),
        BoloModeSpec("email", "Email & Msg", "Polite body and sign-off", R.drawable.ic_ms_mail),
        BoloModeSpec("summary", "Summary", "Bullets and action items", R.drawable.ic_ms_list),
        BoloModeSpec("dev_feedback", "Dev Feedback", "Problem, observed, expected", R.drawable.ic_ms_bug),
        BoloModeSpec("social", "Social Post", "Calm, scannable post", R.drawable.ic_ms_share),
    )

    val all: List<BoloModeSpec> = priorityModes + extraModes

    val pinnedDefaults: List<BoloModeSpec> = all.filter { it.isPinnedDefault }

    fun effectiveOutputLanguage(modeId: String, requested: OutputLanguage): OutputLanguage =
        if (modeId == PROMPT_AGENT_ID) OutputLanguage.ENGLISH else requested
}
