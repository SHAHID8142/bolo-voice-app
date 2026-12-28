package com.shahidul.bolo

import android.app.Dialog
import android.app.UiAutomation
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.text.InputType
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.EditText
import android.widget.LinearLayout
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.shahidul.bolo.accessibility.BoloPasteAccessibilityService
import com.shahidul.bolo.accessibility.PasteOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AccessibilityAutoPasteInstrumentedTest {

    private fun waitForFocusNode(
        uiAutomation: UiAutomation,
        predicate: (AccessibilityNodeInfo) -> Boolean,
    ): AccessibilityNodeInfo? {
        val deadline = System.currentTimeMillis() + 4_000L
        while (System.currentTimeMillis() < deadline) {
            val node = uiAutomation.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            if (node != null && predicate(node)) {
                return node
            }
            Thread.sleep(50L)
        }
        return null
    }

    @Test
    fun actionPasteInsertsAtCursorPreservingSurroundingTextAndClipboard() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val uiAutomation = instrumentation.getUiAutomation(
            UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES
        )
        val appContext = instrumentation.targetContext
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var dialog: Dialog
            lateinit var normalField: EditText

            scenario.onActivity { activity ->
                normalField = EditText(activity).apply {
                    inputType = InputType.TYPE_CLASS_TEXT
                    setText("Hello  world")
                }
                dialog = Dialog(activity).apply {
                    setContentView(
                        LinearLayout(activity).apply {
                            orientation = LinearLayout.VERTICAL
                            addView(normalField)
                        }
                    )
                    show()
                }
                normalField.post {
                    normalField.requestFocus()
                    normalField.setSelection(6) // Between "Hello " and " world"
                }
                clipboard.setPrimaryClip(ClipData.newPlainText("bolo", "Bolo"))
            }
            instrumentation.waitForIdleSync()

            val focusNode = waitForFocusNode(uiAutomation) {
                !it.isPassword && it.text?.toString() == "Hello  world"
            }
            assertNotNull("Expected focused editable node", focusNode)

            val report = BoloPasteAccessibilityService.executePasteOnFocusedNode(
                focusNode = focusNode,
                activeWindowPackage = focusNode?.packageName?.toString(),
                ownPackage = "com.external.otherapp",
            )
            assertEquals(PasteOutcome.PASTED_AT_CURSOR, report.outcome)
            instrumentation.waitForIdleSync()

            var updatedText = ""
            scenario.onActivity {
                updatedText = normalField.text.toString()
                dialog.dismiss()
            }
            assertEquals("Hello Bolo world", updatedText)
            assertEquals("Bolo", clipboard.primaryClip?.getItemAt(0)?.text?.toString())
        }
    }

    @Test
    fun blocksTextAndNumericPasswordFieldsAndSkipsOwnApp() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val uiAutomation = instrumentation.getUiAutomation(
            UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES
        )
        val appContext = instrumentation.targetContext
        val clipboard = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            lateinit var dialog: Dialog
            lateinit var normalField: EditText
            lateinit var passwordField: EditText
            lateinit var numericPasswordField: EditText

            scenario.onActivity { activity ->
                normalField = EditText(activity).apply {
                    inputType = InputType.TYPE_CLASS_TEXT
                    setText("Safe note")
                }
                passwordField = EditText(activity).apply {
                    inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
                    setText("secret")
                }
                numericPasswordField = EditText(activity).apply {
                    inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
                    setText("1234")
                }
                dialog = Dialog(activity).apply {
                    setContentView(
                        LinearLayout(activity).apply {
                            orientation = LinearLayout.VERTICAL
                            addView(normalField)
                            addView(passwordField)
                            addView(numericPasswordField)
                        }
                    )
                    show()
                }
                clipboard.setPrimaryClip(ClipData.newPlainText("bolo", "Injected"))
                passwordField.post { passwordField.requestFocus() }
            }
            instrumentation.waitForIdleSync()

            val passwordNode = waitForFocusNode(uiAutomation) { it.isPassword }
            assertNotNull("Expected text password EditText node", passwordNode)
            val textPwReport = BoloPasteAccessibilityService.executePasteOnFocusedNode(
                focusNode = passwordNode,
                activeWindowPackage = passwordNode?.packageName?.toString(),
                ownPackage = "com.external.otherapp",
            )
            assertEquals(PasteOutcome.PASSWORD_BLOCKED, textPwReport.outcome)

            scenario.onActivity {
                numericPasswordField.requestFocus()
            }
            instrumentation.waitForIdleSync()

            val pinNode = waitForFocusNode(uiAutomation) { it.isPassword }
            assertNotNull("Expected numeric PIN EditText node", pinNode)
            val pinReport = BoloPasteAccessibilityService.executePasteOnFocusedNode(
                focusNode = pinNode,
                activeWindowPackage = pinNode?.packageName?.toString(),
                ownPackage = "com.external.otherapp",
            )
            assertEquals(PasteOutcome.PASSWORD_BLOCKED, pinReport.outcome)

            scenario.onActivity {
                normalField.requestFocus()
            }
            instrumentation.waitForIdleSync()

            val ownNode = waitForFocusNode(uiAutomation) {
                !it.isPassword && it.text?.toString() == "Safe note"
            }
            assertNotNull("Expected own normal node", ownNode)
            val ownReport = BoloPasteAccessibilityService.executePasteOnFocusedNode(
                focusNode = ownNode,
                activeWindowPackage = appContext.packageName,
                ownPackage = appContext.packageName,
            )
            assertEquals(PasteOutcome.OWN_APP_SKIPPED, ownReport.outcome)

            var pwText = ""
            var pinText = ""
            var safeText = ""
            scenario.onActivity {
                pwText = passwordField.text.toString()
                pinText = numericPasswordField.text.toString()
                safeText = normalField.text.toString()
                dialog.dismiss()
            }
            assertEquals("secret", pwText)
            assertEquals("1234", pinText)
            assertEquals("Safe note", safeText)
        }
    }
}
