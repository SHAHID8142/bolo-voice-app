package com.shahidul.bolo.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class CustomModeSpec(
    val id: String,
    val label: String,
    val instruction: String,
)

/**
 * Manages user Custom Vocabulary (hard cap 1,000 terms, top ~100 prioritized for Stage 1 biasing)
 * and user Custom Modes (instruction capped at 600 chars) per Contract §2.2.
 */
class CustomVocabAndModesStore(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _vocab = MutableStateFlow(loadVocab())
    val vocab: StateFlow<List<String>> = _vocab.asStateFlow()

    private val _customModes = MutableStateFlow(loadCustomModes())
    val customModes: StateFlow<List<CustomModeSpec>> = _customModes.asStateFlow()

    @Synchronized
    fun addVocabTerms(rawInput: String): Int {
        val candidates = rawInput.split(',', '\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() && it.length <= 64 }
        if (candidates.isEmpty()) return 0

        val current = _vocab.value.toMutableList()
        var added = 0
        for (term in candidates) {
            if (current.size >= MAX_VOCAB_TERMS) break
            if (current.none { it.equals(term, ignoreCase = true) }) {
                current.add(term)
                added++
            }
        }
        if (added > 0) {
            saveVocab(current)
            _vocab.value = current
        }
        return added
    }

    @Synchronized
    fun removeVocabTerm(term: String) {
        val updated = _vocab.value.filterNot { it.equals(term, ignoreCase = true) }
        saveVocab(updated)
        _vocab.value = updated
    }

    @Synchronized
    fun addOrUpdateCustomMode(label: String, instruction: String, existingId: String? = null): CustomModeSpec? {
        val cleanLabel = label.trim().take(28)
        val cleanInstr = instruction.trim().take(MAX_INSTRUCTION_CHARS)
        if (cleanLabel.isEmpty() || cleanInstr.isEmpty()) return null

        val spec = CustomModeSpec(
            id = existingId ?: "custom_${UUID.randomUUID().toString().take(8)}",
            label = cleanLabel,
            instruction = cleanInstr,
        )
        val updated = _customModes.value.filterNot { it.id == spec.id } + spec
        saveCustomModes(updated)
        _customModes.value = updated
        return spec
    }

    @Synchronized
    fun deleteCustomMode(id: String) {
        val updated = _customModes.value.filterNot { it.id == id }
        saveCustomModes(updated)
        _customModes.value = updated
    }

    fun findCustomMode(id: String): CustomModeSpec? = _customModes.value.find { it.id == id }

    private fun loadVocab(): List<String> {
        val raw = prefs.getString(KEY_VOCAB_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val t = arr.optString(i, "").trim()
                    if (t.isNotEmpty()) add(t)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveVocab(terms: List<String>) {
        val arr = JSONArray()
        terms.forEach { arr.put(it) }
        prefs.edit().putString(KEY_VOCAB_JSON, arr.toString()).apply()
    }

    private fun loadCustomModes(): List<CustomModeSpec> {
        val raw = prefs.getString(KEY_MODES_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").trim()
                    val label = o.optString("label", "").trim()
                    val instr = o.optString("instruction", "").trim()
                    if (id.isNotEmpty() && label.isNotEmpty() && instr.isNotEmpty()) {
                        add(CustomModeSpec(id, label, instr))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveCustomModes(modes: List<CustomModeSpec>) {
        val arr = JSONArray()
        modes.forEach { m ->
            arr.put(
                JSONObject()
                    .put("id", m.id)
                    .put("label", m.label)
                    .put("instruction", m.instruction)
            )
        }
        prefs.edit().putString(KEY_MODES_JSON, arr.toString()).apply()
    }

    companion object {
        const val MAX_VOCAB_TERMS = 1_000
        const val STAGE1_PRIORITY_BIAS_CAP = 100
        const val MAX_INSTRUCTION_CHARS = 600
        private const val PREFS_NAME = "bolo_vocab_modes"
        private const val KEY_VOCAB_JSON = "vocab_json"
        private const val KEY_MODES_JSON = "custom_modes_json"
    }
}
