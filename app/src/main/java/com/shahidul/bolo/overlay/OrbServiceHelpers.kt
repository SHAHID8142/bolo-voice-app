package com.shahidul.bolo.overlay

import android.content.Context
import android.view.WindowManager
import android.widget.FrameLayout
import com.shahidul.bolo.data.BoloSettings

/** Extracted WindowManager positioning and action dispatch helpers from OverlayKeepAliveService. */
internal object OrbServiceHelpers {

    fun moveAndSavePosition(
        context: Context,
        windowManager: WindowManager,
        host: FrameLayout?,
        params: WindowManager.LayoutParams?,
        dx: Float,
        dy: Float,
    ) {
        if (host == null || params == null) return
        OverlayWindowGeometry.moveClamped(context, windowManager, host, params, dx, dy)
    }

    fun snapAndPersist(
        context: Context,
        windowManager: WindowManager,
        host: FrameLayout?,
        params: WindowManager.LayoutParams?,
        onSaved: (dockRight: Boolean, yFraction: Float) -> Unit,
    ) {
        if (host == null || params == null) return
        val (dockRight, yFraction) = OverlayWindowGeometry.snapAndComputePosition(
            context,
            windowManager,
            host,
            params,
        )
        onSaved(dockRight, yFraction)
    }

    fun snapHorizontally(
        context: Context,
        windowManager: WindowManager,
        host: FrameLayout?,
        params: WindowManager.LayoutParams?,
        settings: BoloSettings,
    ) {
        if (host == null || params == null) return
        OverlayWindowGeometry.snapHorizontally(
            context,
            windowManager,
            host,
            params,
            settings.dockedRight,
        )
    }
}
