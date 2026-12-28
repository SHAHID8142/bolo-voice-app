package com.shahidul.bolo.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout

/**
 * Parent FrameLayout for the Floating Voice Orb that deterministically intercepts all
 * pointer events before child AndroidComposeView can swallow them (Contract S1–S4).
 */
internal class OrbTouchHost(
    context: Context,
    private val touchController: OrbTouchController,
) : FrameLayout(context) {
    init {
        clipChildren = false
        clipToPadding = false
    }
    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean = true

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_UP) {
            performClick()
        }
        return touchController.onTouch(this, event)
    }

    override fun performClick(): Boolean = super.performClick()
}

/**
 * Parent FrameLayout for the Quick Ball overlay that intercepts ACTION_OUTSIDE
 * to close the menu cleanly while keeping normal taps routed to Compose buttons (Contract S8).
 */
internal class OutsideDismissHost(
    context: Context,
    private val onOutsideTouch: () -> Unit,
) : FrameLayout(context) {
    init {
        clipChildren = false
        clipToPadding = false
    }
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onOutsideTouch()
            return true
        }
        return super.dispatchTouchEvent(ev)
    }
}

/**
 * WindowManager geometry helpers for safe insets, edge docking, and Android 16 overlay params (S3, S5, S8).
 */
internal object OverlayWindowGeometry {
    fun safeBounds(context: Context, windowManager: WindowManager): Rect {
        val metrics = windowManager.currentWindowMetrics
        val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
        )
        // Orb host carries 16dp horizontal / 12-22dp vertical unclipped shadow bleed,
        // so 0dp outer margin docks the visible circle cleanly without clipping its soft drop shadow.
        return Rect(
            insets.left,
            insets.top,
            metrics.bounds.width() - insets.right,
            metrics.bounds.height() - insets.bottom,
        )
    }

    fun orbParams(startX: Int, startY: Int): WindowManager.LayoutParams = WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        // Contract S8 / T06: FLAG_NOT_FOCUSABLE + FLAG_NOT_TOUCH_MODAL keep the target editor's
        // cursor and soft keyboard open; touches outside the orb pass through to the app below.
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        x = startX
        y = startY
    }

    /**
     * Anchors Quick Ball exactly above or below the floating orb's actual screen frame using
     * BOTTOM gravity (when above) or TOP gravity (when below), so varying card heights never
     * overlap the orb itself or block the bottom keyboard/chat box (D-20).
     */
    fun quickBallParams(
        context: Context,
        windowManager: WindowManager,
        orbTopPx: Int,
        orbHeightPx: Int,
        orbYFraction: Float,
    ): WindowManager.LayoutParams {
        val dm = context.resources.displayMetrics
        val bounds = safeBounds(context, windowManager)
        val availH = bounds.height().coerceAtLeast(1)
        val estOrbH = if (orbHeightPx > 0) orbHeightPx else (96 * dm.density).toInt()
        val relTop = if (orbHeightPx > 0) {
            (orbTopPx - bounds.top).coerceIn(0, availH)
        } else {
            (availH * orbYFraction.coerceIn(0.08f, 0.88f)).toInt()
        }
        val relBottom = (relTop + estOrbH).coerceIn(0, availH)
        val showAbove = relTop >= availH / 2
        val overlapTrim = (8 * dm.density).toInt()
        return WindowManager.LayoutParams(
            (dm.widthPixels * 0.90f).toInt().coerceAtMost((360 * dm.density).toInt()),
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            // T06: never take input focus away from the target text field when Send is tapped.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT,
        ).apply {
            if (showAbove) {
                gravity = Gravity.CENTER_HORIZONTAL or Gravity.BOTTOM
                y = (availH - relTop - overlapTrim).coerceAtLeast(0)
            } else {
                gravity = Gravity.CENTER_HORIZONTAL or Gravity.TOP
                y = (relBottom - overlapTrim).coerceAtLeast(0)
            }
        }
    }

    fun moveClamped(
        context: Context,
        windowManager: WindowManager,
        view: FrameLayout,
        params: WindowManager.LayoutParams,
        dx: Float,
        dy: Float,
    ) {
        val bounds = safeBounds(context, windowManager)
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        params.x = (params.x + dx.toInt()).coerceIn(bounds.left, (bounds.right - w).coerceAtLeast(bounds.left))
        params.y = (params.y + dy.toInt()).coerceIn(bounds.top, (bounds.bottom - h).coerceAtLeast(bounds.top))
        runCatching { windowManager.updateViewLayout(view, params) }
    }

    fun snapAndComputePosition(
        context: Context,
        windowManager: WindowManager,
        view: FrameLayout,
        params: WindowManager.LayoutParams,
    ): Pair<Boolean, Float> {
        val bounds = safeBounds(context, windowManager)
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        val dockRight = (params.x + w / 2) >= bounds.centerX()
        params.x = if (dockRight) bounds.right - w else bounds.left
        val availH = (bounds.height() - h).coerceAtLeast(1)
        val yFraction = ((params.y - bounds.top).toFloat() / availH.toFloat()).coerceIn(0.08f, 0.88f)
        runCatching { windowManager.updateViewLayout(view, params) }
        return dockRight to yFraction
    }

    fun snapHorizontally(
        context: Context,
        windowManager: WindowManager,
        view: FrameLayout,
        params: WindowManager.LayoutParams,
        dockedRight: Boolean,
    ) {
        val w = view.width.takeIf { it > 0 } ?: return
        val bounds = safeBounds(context, windowManager)
        val targetX = if (dockedRight) bounds.right - w else bounds.left
        if (params.x != targetX) {
            params.x = targetX
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    fun reflowForConfig(
        context: Context,
        windowManager: WindowManager,
        view: FrameLayout,
        params: WindowManager.LayoutParams,
        dockedRight: Boolean,
        yFraction: Float,
    ) {
        val bounds = safeBounds(context, windowManager)
        val w = view.width.coerceAtLeast(1)
        val h = view.height.coerceAtLeast(1)
        params.x = if (dockedRight) bounds.right - w else bounds.left
        params.y = (bounds.top + ((bounds.height() - h) * yFraction)).toInt()
            .coerceIn(bounds.top, (bounds.bottom - h).coerceAtLeast(bounds.top))
        runCatching { windowManager.updateViewLayout(view, params) }
    }
}
