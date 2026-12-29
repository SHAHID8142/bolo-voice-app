package com.shahidul.bolo.data

import android.content.Context
import android.content.SharedPreferences
import com.shahidul.bolo.ui.components.BoloModeCatalog
import com.shahidul.bolo.ui.components.BoloTone
import com.shahidul.bolo.ui.components.OutputLanguage
import com.shahidul.bolo.ui.components.RecordingFinishAction
import com.shahidul.bolo.ui.theme.BoloThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BoloSettings(
    val themeMode: BoloThemeMode = BoloThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val activeModeId: String = "polish",
    val outputLanguage: OutputLanguage = OutputLanguage.AUTO,
    val tone: BoloTone = BoloTone.NEUTRAL,
    val dockedRight: Boolean = true,
    val yFraction: Float = 0.62f,
    val overlayDesired: Boolean = false,
    val hideInFullscreen: Boolean = true,
    val stage1Model: String = DEFAULT_STAGE1_MODEL,
    val stage2Model: String = DEFAULT_STAGE2_MODEL,
    val instantRawOneStep: Boolean = false,
    val spokenInstructionEnabled: Boolean = true,
    val retentionDays: Int = 30,
    val finishAction: RecordingFinishAction = RecordingFinishAction.READY_PILL,
) {
    companion object {
        const val DEFAULT_STAGE1_MODEL = "gemini-transcribe-1"
        const val DEFAULT_STAGE2_MODEL = "gemini-3.5-flash-lite"
    }
}

/**
 * Stores non-secret Chunk 1 UI and overlay preferences (excluded from backup & D2D transfer).
 * Secret API keys are strictly handled by Tink + Proto DataStore in Chunk 2.
 */
class OverlayPrefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<BoloSettings> = _settings.asStateFlow()

    private fun load(): BoloSettings {
        val migratedFlashLite = prefs.getBoolean(KEY_MIGRATED_FLASH_LITE_V1, false)
        var loadedStage2 = prefs.getString(KEY_STAGE2_MODEL, BoloSettings.DEFAULT_STAGE2_MODEL)
            ?.trim()?.ifBlank { BoloSettings.DEFAULT_STAGE2_MODEL }
            ?: BoloSettings.DEFAULT_STAGE2_MODEL
        if (!migratedFlashLite) {
            if (loadedStage2 == "gemini-3.8-flash") {
                loadedStage2 = BoloSettings.DEFAULT_STAGE2_MODEL
                prefs.edit()
                    .putString(KEY_STAGE2_MODEL, loadedStage2)
                    .putBoolean(KEY_MIGRATED_FLASH_LITE_V1, true)
                    .apply()
            } else {
                prefs.edit().putBoolean(KEY_MIGRATED_FLASH_LITE_V1, true).apply()
            }
        }
        // T13: one-time move from the old pinned defaults onto the new 3 priority modes.
        var loadedModeId = prefs.getString(KEY_MODE_ID, BoloModeCatalog.EVERYDAY_ID)
            ?: BoloModeCatalog.EVERYDAY_ID
        if (!prefs.getBoolean(KEY_MIGRATED_PRIORITY_MODES_V1, false)) {
            loadedModeId = when (loadedModeId) {
                "polish", "raw" -> BoloModeCatalog.EVERYDAY_ID
                "prompt" -> BoloModeCatalog.PROMPT_AGENT_ID
                else -> loadedModeId
            }
            prefs.edit()
                .putString(KEY_MODE_ID, loadedModeId)
                .putBoolean(KEY_MIGRATED_PRIORITY_MODES_V1, true)
                .apply()
        }
        return BoloSettings(
            themeMode = BoloThemeMode.entries.find { it.name == prefs.getString(KEY_THEME, null) }
                ?: BoloThemeMode.SYSTEM,
            dynamicColor = prefs.getBoolean(KEY_DYNAMIC_COLOR, true),
            activeModeId = loadedModeId,
            outputLanguage = OutputLanguage.entries.find { it.name == prefs.getString(KEY_OUTPUT_LANG, null) }
                ?: OutputLanguage.AUTO,
            tone = BoloTone.entries.find { it.name == prefs.getString(KEY_TONE, null) }
                ?: BoloTone.NEUTRAL,
            dockedRight = prefs.getBoolean(KEY_DOCKED_RIGHT, true),
            yFraction = prefs.getFloat(KEY_Y_FRACTION, 0.62f).coerceIn(0.08f, 0.88f),
            overlayDesired = prefs.getBoolean(KEY_OVERLAY_DESIRED, false),
            hideInFullscreen = prefs.getBoolean(KEY_HIDE_FULLSCREEN, true),
            stage1Model = prefs.getString(KEY_STAGE1_MODEL, BoloSettings.DEFAULT_STAGE1_MODEL)
                ?.trim()?.ifBlank { BoloSettings.DEFAULT_STAGE1_MODEL }
                ?: BoloSettings.DEFAULT_STAGE1_MODEL,
            stage2Model = loadedStage2,
            instantRawOneStep = prefs.getBoolean(KEY_INSTANT_RAW, false),
            spokenInstructionEnabled = prefs.getBoolean(KEY_SPOKEN_INSTR, true),
            retentionDays = prefs.getInt(KEY_RETENTION_DAYS, 30).let {
                if (it in setOf(30, 60, 90, 0)) it else 30
            },
            finishAction = RecordingFinishAction.entries.find { it.name == prefs.getString(KEY_FINISH_ACTION, null) }
                ?: RecordingFinishAction.READY_PILL,
        )
    }

    fun setThemeMode(mode: BoloThemeMode) = edit {
        putString(KEY_THEME, mode.name)
        _settings.update { it.copy(themeMode = mode) }
    }

    fun setDynamicColor(enabled: Boolean) = edit {
        putBoolean(KEY_DYNAMIC_COLOR, enabled)
        _settings.update { it.copy(dynamicColor = enabled) }
    }

    fun setActiveMode(modeId: String) = edit {
        putString(KEY_MODE_ID, modeId)
        _settings.update { it.copy(activeModeId = modeId) }
    }

    fun setOutputLanguage(language: OutputLanguage) = edit {
        putString(KEY_OUTPUT_LANG, language.name)
        _settings.update { it.copy(outputLanguage = language) }
    }

    fun setTone(tone: BoloTone) = edit {
        putString(KEY_TONE, tone.name)
        _settings.update { it.copy(tone = tone) }
    }

    fun setOrbPosition(dockedRight: Boolean, yFraction: Float) {
        val clamped = yFraction.coerceIn(0.08f, 0.88f)
        edit {
            putBoolean(KEY_DOCKED_RIGHT, dockedRight)
            putFloat(KEY_Y_FRACTION, clamped)
            _settings.update { it.copy(dockedRight = dockedRight, yFraction = clamped) }
        }
    }

    fun setOverlayDesired(desired: Boolean) = edit {
        putBoolean(KEY_OVERLAY_DESIRED, desired)
        _settings.update { it.copy(overlayDesired = desired) }
    }

    fun setHideInFullscreen(hide: Boolean) = edit {
        putBoolean(KEY_HIDE_FULLSCREEN, hide)
        _settings.update { it.copy(hideInFullscreen = hide) }
    }

    fun setStage1Model(modelId: String) {
        val clean = modelId.trim().ifBlank { BoloSettings.DEFAULT_STAGE1_MODEL }
        edit {
            putString(KEY_STAGE1_MODEL, clean)
            _settings.update { it.copy(stage1Model = clean) }
        }
    }

    fun setStage2Model(modelId: String) {
        val clean = modelId.trim().ifBlank { BoloSettings.DEFAULT_STAGE2_MODEL }
        edit {
            putString(KEY_STAGE2_MODEL, clean)
            _settings.update { it.copy(stage2Model = clean) }
        }
    }

    fun setInstantRawOneStep(enabled: Boolean) = edit {
        putBoolean(KEY_INSTANT_RAW, enabled)
        _settings.update { it.copy(instantRawOneStep = enabled) }
    }

    fun setSpokenInstructionEnabled(enabled: Boolean) = edit {
        putBoolean(KEY_SPOKEN_INSTR, enabled)
        _settings.update { it.copy(spokenInstructionEnabled = enabled) }
    }

    fun setRetentionDays(days: Int) {
        val clean = if (days in setOf(30, 60, 90, 0)) days else 30
        edit {
            putInt(KEY_RETENTION_DAYS, clean)
            _settings.update { it.copy(retentionDays = clean) }
        }
    }

    fun setFinishAction(action: RecordingFinishAction) = edit {
        putString(KEY_FINISH_ACTION, action.name)
        _settings.update { it.copy(finishAction = action) }
    }

    private inline fun edit(block: SharedPreferences.Editor.() -> Unit) {
        prefs.edit().apply(block).apply()
    }

    companion object {
        private const val PREFS_NAME = "bolo_overlay_prefs"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_DYNAMIC_COLOR = "dynamic_color"
        private const val KEY_MODE_ID = "active_mode_id"
        private const val KEY_OUTPUT_LANG = "output_language"
        private const val KEY_TONE = "tone"
        private const val KEY_DOCKED_RIGHT = "docked_right"
        private const val KEY_Y_FRACTION = "y_fraction"
        private const val KEY_OVERLAY_DESIRED = "overlay_desired"
        private const val KEY_HIDE_FULLSCREEN = "hide_in_fullscreen"
        private const val KEY_STAGE1_MODEL = "stage1_model"
        private const val KEY_STAGE2_MODEL = "stage2_model"
        private const val KEY_INSTANT_RAW = "instant_raw_one_step"
        private const val KEY_SPOKEN_INSTR = "spoken_instruction_enabled"
        private const val KEY_RETENTION_DAYS = "retention_days"
        private const val KEY_FINISH_ACTION = "recording_finish_action"
        private const val KEY_MIGRATED_FLASH_LITE_V1 = "migrated_flash_lite_v1"
        private const val KEY_MIGRATED_PRIORITY_MODES_V1 = "migrated_priority_modes_v1"
    }
}
