package com.shahidul.bolo.accessibility

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import com.shahidul.bolo.session.BoloSessionHolder

enum class PasteOutcome {
    PASTED_AT_CURSOR,
    PASSWORD_BLOCKED,
    OWN_APP_SKIPPED,
    SERVICE_DISABLED,
    SERVICE_AUTO_DISABLED,
    NO_EDITABLE_TARGET,
    PASTE_REJECTED,
}

data class AutoPasteReport(
    val outcome: PasteOutcome,
    val targetPackage: String? = null,
)

/**
 * Minimal Accessibility Service for cursor-preserving ACTION_PASTE only (Contract §5.2).
 * Never stores, reads, or logs screen contents or keystrokes; strictly blocks all password fields
 * and never calls ACTION_SET_TEXT.
 */
class BoloPasteAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        BoloSessionHolder.init(this)
        BoloSessionHolder.prefs.setAccessibilityWasEnabled(true)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Minimal event listener: we resolve FOCUS_INPUT strictly on demand when Send completes.
    }

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: BoloPasteAccessibilityService? = null

        fun isServiceEnabled(context: Context): Boolean {
            if (instance != null) return true
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
                ?: return false
            val target = ComponentName(context, BoloPasteAccessibilityService::class.java)
            return am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .any { info ->
                    val resolved = info.resolveInfo?.serviceInfo ?: return@any false
                    resolved.packageName == target.packageName && resolved.name == target.className
                }
        }

        /**
         * Attempts cursor-safe ACTION_PASTE into the currently focused editable field.
         * Assumes caller has already written final text onto ClipboardManager.
         */
        fun attemptPasteAtCursor(context: Context, wasEnabledBefore: Boolean): AutoPasteReport {
            val service = instance
            if (service == null) {
                val enabled = isServiceEnabled(context)
                return AutoPasteReport(
                    outcome = when {
                        enabled -> PasteOutcome.NO_EDITABLE_TARGET
                        wasEnabledBefore -> PasteOutcome.SERVICE_AUTO_DISABLED
                        else -> PasteOutcome.SERVICE_DISABLED
                    },
                )
            }

            val focusNode = findFocusedEditableCandidate(service)
            val activePkg = if (focusNode == null) {
                runCatching { service.rootInActiveWindow?.packageName?.toString() }.getOrNull()
            } else {
                null
            }
            return executePasteOnFocusedNode(
                focusNode = focusNode,
                activeWindowPackage = activePkg,
                ownPackage = context.packageName,
            )
        }

        internal fun executePasteOnFocusedNode(
            focusNode: AccessibilityNodeInfo?,
            activeWindowPackage: String?,
            ownPackage: String,
        ): AutoPasteReport {
            if (focusNode == null) {
                return AutoPasteReport(
                    outcome = if (activeWindowPackage == ownPackage) {
                        PasteOutcome.OWN_APP_SKIPPED
                    } else {
                        PasteOutcome.NO_EDITABLE_TARGET
                    },
                    targetPackage = activeWindowPackage,
                )
            }

            val targetPkg = focusNode.packageName?.toString()
            val supportsPaste = focusNode.actionList.contains(
                AccessibilityNodeInfo.AccessibilityAction.ACTION_PASTE
            )
            val snapshot = FocusedInputSnapshot(
                isEditable = focusNode.isEditable,
                isEnabled = focusNode.isEnabled,
                isPassword = focusNode.isPassword,
                inputType = focusNode.inputType,
                supportsActionPaste = supportsPaste,
                targetPackage = targetPkg,
            )

            return when (AccessibilityPasteGuard.evaluate(snapshot, ownPackage)) {
                PasteGuardVerdict.OWN_APP_SKIPPED ->
                    AutoPasteReport(PasteOutcome.OWN_APP_SKIPPED, targetPkg)
                PasteGuardVerdict.PASSWORD_BLOCKED ->
                    AutoPasteReport(PasteOutcome.PASSWORD_BLOCKED, targetPkg)
                PasteGuardVerdict.NO_EDITABLE_TARGET ->
                    AutoPasteReport(PasteOutcome.NO_EDITABLE_TARGET, targetPkg)
                PasteGuardVerdict.PASTE_UNSUPPORTED ->
                    AutoPasteReport(PasteOutcome.PASTE_REJECTED, targetPkg)
                PasteGuardVerdict.ALLOW_ACTION_PASTE -> {
                    val pasted = runCatching {
                        focusNode.performAction(AccessibilityNodeInfo.ACTION_PASTE)
                    }.getOrDefault(false)
                    AutoPasteReport(
                        outcome = if (pasted) PasteOutcome.PASTED_AT_CURSOR else PasteOutcome.PASTE_REJECTED,
                        targetPackage = targetPkg,
                    )
                }
            }
        }

        private fun findFocusedEditableCandidate(service: AccessibilityService): AccessibilityNodeInfo? {
            runCatching { service.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) }
                .getOrNull()
                ?.let { return it }
            runCatching { service.rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT) }
                .getOrNull()
                ?.let { return it }
            return runCatching {
                service.windows.orEmpty().firstNotNullOfOrNull { window ->
                    window.root?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                }
            }.getOrNull()
        }
    }
}
