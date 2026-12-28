package com.shahidul.bolo.overlay

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.VibratorManager
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import kotlin.math.hypot

/**
 * Deterministic Floating Voice Orb touch state machine implementing Contract S1, S2, S4, and D-09:
 * - Movement > touchSlop before 180ms -> DRAGGING (cancels hold timer permanently for this pointer)
 * - Steady >= 180ms -> RECORDING_HELD (locks orb coordinates; slide up = lock, dynamic inward slide = cancel)
 * - Short tap < 180ms -> 0ms instant Quick Ball menu toggle (no double-tap delay)
 * - Multi-touch ignored; ACTION_CANCEL preserves valid segments unless >=100% cancel armed.
 */
class OrbTouchController(
    context: Context,
    private val isDockedRight: () -> Boolean,
    private val onTapMenu: () -> Unit,
    private val onDragMove: (rawDx: Float, rawDy: Float) -> Unit,
    private val onDragRelease: () -> Unit,
    private val onHoldStart: () -> Unit,
    private val onSlideCueChange: (cancelArmed: Boolean, lockArmed: Boolean) -> Unit,
    private val onSlideLockCommit: () -> Unit,
    private val onHoldRelease: (cancelled: Boolean) -> Unit,
) : View.OnTouchListener {

    private val handler = Handler(Looper.getMainLooper())
    private val vibrator = (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
    private val density = context.resources.displayMetrics.density
    private val lockThresholdPx = 64f * density
    private val cancelThresholdPx = 88f * density

    private enum class TouchMode { IDLE, PENDING, DRAGGING, HOLDING }

    private var mode = TouchMode.IDLE
    private var activePointerId = MotionEvent.INVALID_POINTER_ID
    private var downRawX = 0f
    private var downRawY = 0f
    private var lastRawX = 0f
    private var lastRawY = 0f
    private var halfCancelTicked = false
    private var fullCancelArmed = false
    private var lockCommitted = false

    private val holdRunnable = Runnable {
        if (mode == TouchMode.PENDING) {
            mode = TouchMode.HOLDING
            halfCancelTicked = false
            fullCancelArmed = false
            lockCommitted = false
            onHoldStart()
        }
    }

    override fun onTouch(v: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                activePointerId = event.getPointerId(0)
                downRawX = event.rawX
                downRawY = event.rawY
                lastRawX = downRawX
                lastRawY = downRawY
                mode = TouchMode.PENDING
                handler.removeCallbacks(holdRunnable)
                handler.postDelayed(holdRunnable, HOLD_THRESHOLD_MS)
                return true
            }

            MotionEvent.ACTION_POINTER_DOWN -> {
                // Contract S4: ignore secondary pointer touches
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                if (activePointerId == MotionEvent.INVALID_POINTER_ID) return false
                val idx = event.findPointerIndex(activePointerId)
                if (idx < 0) return false

                val curRawX = event.getRawX(idx)
                val curRawY = event.getRawY(idx)
                val totalDx = curRawX - downRawX
                val totalDy = curRawY - downRawY

                when (mode) {
                    TouchMode.PENDING -> {
                        // Contract S1: moving beyond touchSlop before 180ms switches cleanly to DRAGGING
                        if (hypot(totalDx.toDouble(), totalDy.toDouble()) > touchSlop) {
                            handler.removeCallbacks(holdRunnable)
                            mode = TouchMode.DRAGGING
                            onDragMove(curRawX - lastRawX, curRawY - lastRawY)
                        }
                    }

                    TouchMode.DRAGGING -> {
                        onDragMove(curRawX - lastRawX, curRawY - lastRawY)
                    }

                    TouchMode.HOLDING -> {
                        if (!lockCommitted) {
                            // Contract S2: inward cancel direction flips dynamically based on edge dock
                            val inwardDx = if (isDockedRight()) -totalDx else totalDx
                            val upwardDy = -totalDy

                            if (upwardDy >= lockThresholdPx) {
                                lockCommitted = true
                                tickHaptic(VibrationEffect.EFFECT_HEAVY_CLICK)
                                onSlideCueChange(false, true)
                                onSlideLockCommit()
                            } else {
                                val halfCancel = inwardDx >= cancelThresholdPx * 0.5f
                                val fullCancel = inwardDx >= cancelThresholdPx
                                if (halfCancel && !halfCancelTicked) {
                                    halfCancelTicked = true
                                    tickHaptic(VibrationEffect.EFFECT_TICK)
                                } else if (!halfCancel) {
                                    halfCancelTicked = false
                                }
                                if (fullCancel != fullCancelArmed) {
                                    fullCancelArmed = fullCancel
                                    if (fullCancel) tickHaptic(VibrationEffect.EFFECT_HEAVY_CLICK)
                                    onSlideCueChange(fullCancelArmed, false)
                                }
                            }
                        }
                    }

                    TouchMode.IDLE -> Unit
                }

                lastRawX = curRawX
                lastRawY = curRawY
                return true
            }

            MotionEvent.ACTION_POINTER_UP -> {
                if (event.getPointerId(event.actionIndex) == activePointerId) {
                    finishGesture(isSystemCancel = false)
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                if (event.getPointerId(event.actionIndex) != activePointerId) return true
                finishGesture(isSystemCancel = false)
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                // Contract S4: on system interruption (notification shade/call), save valid recording unless >=100% cancelled
                finishGesture(isSystemCancel = true)
                return true
            }
        }
        return false
    }

    private fun finishGesture(isSystemCancel: Boolean) {
        handler.removeCallbacks(holdRunnable)
        val finishedMode = mode
        mode = TouchMode.IDLE
        activePointerId = MotionEvent.INVALID_POINTER_ID

        when (finishedMode) {
            TouchMode.PENDING -> {
                if (!isSystemCancel) {
                    tickHaptic(VibrationEffect.EFFECT_TICK)
                    onTapMenu()
                }
            }
            TouchMode.DRAGGING -> {
                tickHaptic(VibrationEffect.EFFECT_TICK)
                onDragRelease()
            }
            TouchMode.HOLDING -> {
                if (!lockCommitted) {
                    onHoldRelease(fullCancelArmed)
                }
            }
            TouchMode.IDLE -> Unit
        }

        halfCancelTicked = false
        fullCancelArmed = false
        lockCommitted = false
    }

    private fun tickHaptic(effectId: Int) {
        runCatching { vibrator.vibrate(VibrationEffect.createPredefined(effectId)) }
    }

    companion object {
        const val HOLD_THRESHOLD_MS = 180L
    }
}
