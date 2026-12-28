package com.shahidul.bolo

import com.shahidul.bolo.accessibility.AccessibilityPasteGuard
import com.shahidul.bolo.accessibility.FocusedInputSnapshot
import com.shahidul.bolo.accessibility.PasteGuardVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityPasteGuardTest {

    @Test
    fun redTeamBlocksAllPasswordAndPinInputVariations() {
        val ownPkg = "com.shahidul.bolo.debug"
        val whatsapp = "com.whatsapp"

        val flagPassword = FocusedInputSnapshot(
            isEditable = true,
            isEnabled = true,
            isPassword = true,
            inputType = AccessibilityPasteGuard.TYPE_CLASS_TEXT,
            supportsActionPaste = true,
            targetPackage = whatsapp,
        )
        assertEquals(PasteGuardVerdict.PASSWORD_BLOCKED, AccessibilityPasteGuard.evaluate(flagPassword, ownPkg))

        val variationsToBlock = listOf(
            AccessibilityPasteGuard.TYPE_CLASS_TEXT or AccessibilityPasteGuard.TYPE_TEXT_VARIATION_PASSWORD,
            AccessibilityPasteGuard.TYPE_CLASS_TEXT or AccessibilityPasteGuard.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            AccessibilityPasteGuard.TYPE_CLASS_TEXT or AccessibilityPasteGuard.TYPE_TEXT_VARIATION_WEB_PASSWORD,
            AccessibilityPasteGuard.TYPE_CLASS_NUMBER or AccessibilityPasteGuard.TYPE_NUMBER_VARIATION_PASSWORD,
        )
        variationsToBlock.forEach { inputType ->
            assertTrue(
                "Expected password block for inputType=$inputType",
                AccessibilityPasteGuard.isPasswordInput(isPasswordFlag = false, inputType = inputType),
            )
            val snap = flagPassword.copy(isPassword = false, inputType = inputType)
            assertEquals(PasteGuardVerdict.PASSWORD_BLOCKED, AccessibilityPasteGuard.evaluate(snap, ownPkg))
        }
    }

    @Test
    fun allowsNormalTextUriAndNumericInputsWithoutFalsePositives() {
        val ownPkg = "com.shahidul.bolo.debug"
        // TYPE_CLASS_TEXT | 0x10 is TYPE_TEXT_VARIATION_URI — must NOT collide with NUMBER_VARIATION_PASSWORD (0x10)
        val uriField = AccessibilityPasteGuard.TYPE_CLASS_TEXT or 0x10
        assertFalse(AccessibilityPasteGuard.isPasswordInput(isPasswordFlag = false, inputType = uriField))

        val snap = FocusedInputSnapshot(
            isEditable = true,
            isEnabled = true,
            isPassword = false,
            inputType = uriField,
            supportsActionPaste = true,
            targetPackage = "com.android.chrome",
        )
        assertEquals(PasteGuardVerdict.ALLOW_ACTION_PASTE, AccessibilityPasteGuard.evaluate(snap, ownPkg))
    }

    @Test
    fun skipsOwnAppAndHandlesReadOnlyOrUnsupportedPasteTargetsSafely() {
        val ownPkg = "com.shahidul.bolo.debug"
        val inBolo = FocusedInputSnapshot(
            isEditable = true,
            isEnabled = true,
            isPassword = false,
            inputType = AccessibilityPasteGuard.TYPE_CLASS_TEXT,
            supportsActionPaste = true,
            targetPackage = ownPkg,
        )
        assertEquals(PasteGuardVerdict.OWN_APP_SKIPPED, AccessibilityPasteGuard.evaluate(inBolo, ownPkg))

        val readOnly = inBolo.copy(targetPackage = "com.whatsapp", isEditable = false)
        assertEquals(PasteGuardVerdict.NO_EDITABLE_TARGET, AccessibilityPasteGuard.evaluate(readOnly, ownPkg))

        val noPasteAction = inBolo.copy(targetPackage = "com.whatsapp", supportsActionPaste = false)
        assertEquals(PasteGuardVerdict.PASTE_UNSUPPORTED, AccessibilityPasteGuard.evaluate(noPasteAction, ownPkg))

        assertEquals(PasteGuardVerdict.NO_EDITABLE_TARGET, AccessibilityPasteGuard.evaluate(null, ownPkg))
    }
}
