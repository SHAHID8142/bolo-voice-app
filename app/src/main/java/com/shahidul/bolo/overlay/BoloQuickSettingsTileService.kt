package com.shahidul.bolo.overlay

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.core.service.quicksettings.PendingIntentActivityWrapper
import androidx.core.service.quicksettings.TileServiceCompat
import com.shahidul.bolo.MainActivity
import com.shahidul.bolo.session.BoloSessionHolder

/**
 * One-tap Quick Settings tile to toggle Bolo's Floating Voice Orb on/off.
 */
class BoloQuickSettingsTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        BoloSessionHolder.init(this)
        syncTileState()
    }

    override fun onClick() {
        super.onClick()
        BoloSessionHolder.init(this)
        if (BoloSessionHolder.overlayRunning.value) {
            OverlayKeepAliveService.stop(this)
        } else if (Settings.canDrawOverlays(this)) {
            OverlayKeepAliveService.start(this)
        } else {
            val intent = Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(MainActivity.EXTRA_INITIAL_TAB, MainActivity.TAB_SETUP)
            val wrapper = PendingIntentActivityWrapper(
                this,
                10,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT,
                false,
            )
            TileServiceCompat.startActivityAndCollapse(this, wrapper)
        }
        syncTileState()
    }

    private fun syncTileState() {
        val tile = qsTile ?: return
        val active = BoloSessionHolder.overlayRunning.value
        tile.state = if (active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.subtitle = if (active) "Orb on" else "Orb off"
        tile.updateTile()
    }

    companion object {
        fun requestSync(context: Context) {
            runCatching {
                requestListeningState(
                    context,
                    ComponentName(context, BoloQuickSettingsTileService::class.java),
                )
            }
        }
    }
}
