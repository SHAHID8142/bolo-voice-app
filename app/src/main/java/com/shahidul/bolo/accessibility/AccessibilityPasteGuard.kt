package com.shahidul.bolo.accessibility

/**
 * Pure-Kotlin snapshot and security policy for Chunk 3 cursor auto-paste (Contract §5.2).
 * Uses raw bitmask constants matching android.text.InputType so all checks run cleanly in JVM tests.
 */
data class FocusedInputSnapshot(
    val isEditable: Boolean,
    val isEnabled: Boolean,
    val isPassword: Boolean,
    val inputType: Int,
    val supportsActionPaste: Boolean,
    val targetPackage: String?,
)

enum class PasteGuardVerdict {
    ALLOW_ACTION_PASTE,
    PASSWORD_BLOCKED,
    OWN_APP_SKIPPED,
    NO_EDITABLE_TARGET,
    PASTE_UNSUPPORTED,
}

object AccessibilityPasteGuard {
    // android.text.InputType bitmask constants (verified API 19-36)
    const val TYPE_MASK_CLASS = 0x0000000f
    const val TYPE_MASK_VARIATION = 0x00000ff0
    const val TYPE_CLASS_TEXT = 0x00000001
    const val TYPE_CLASS_NUMBER = 0x00000002

    const val TYPE_TEXT_VARIATION_PASSWORD = 0x00000080
    const val TYPE_TEXT_VARIATION_VISIBLE_PASSWORD = 0x00000090
    const val TYPE_TEXT_VARIATION_WEB_PASSWORD = 0x000000e0
    const val TYPE_NUMBER_VARIATION_PASSWORD = 0x00000010

    fun isPasswordInput(isPasswordFlag: Boolean, inputType: Int): Boolean {
        if (isPasswordFlag) return true
        val typeClass = inputType and TYPE_MASK_CLASS
        val variation = inputType and TYPE_MASK_VARIATION
        return when (typeClass) {
            TYPE_CLASS_TEXT -> variation == TYPE_TEXT_VARIATION_PASSWORD ||
                variation == TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == TYPE_TEXT_VARIATION_WEB_PASSWORD
            TYPE_CLASS_NUMBER -> variation == TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }

    fun evaluate(snapshot: FocusedInputSnapshot?, ownPackage: String): PasteGuardVerdict {
        if (snapshot == null) return PasteGuardVerdict.NO_EDITABLE_TARGET
        if (snapshot.targetPackage != null && snapshot.targetPackage == ownPackage) {
            return PasteGuardVerdict.OWN_APP_SKIPPED
        }
        if (isPasswordInput(snapshot.isPassword, snapshot.inputType)) {
            return PasteGuardVerdict.PASSWORD_BLOCKED
        }
        if (!snapshot.isEditable || !snapshot.isEnabled) {
            return PasteGuardVerdict.NO_EDITABLE_TARGET
        }
        if (!snapshot.supportsActionPaste) {
            return PasteGuardVerdict.PASTE_UNSUPPORTED
        }
        return PasteGuardVerdict.ALLOW_ACTION_PASTE
    }
}
