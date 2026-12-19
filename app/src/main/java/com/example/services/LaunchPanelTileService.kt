package com.example.services

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import com.example.OpenPanelTrampolineActivity
import com.example.R

/**
 * System Quick Settings tile named "Launch Panel" that collapses the shade
 * and opens Launch's Control Panel overlay over any app.
 */
class LaunchPanelTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        runCatching {
            qsTile?.let { tile ->
                tile.label = getString(R.string.qs_tile_launch_panel)
                tile.state = if (ControlPanelOverlayManager.canShowOverlay(this)) {
                    Tile.STATE_ACTIVE
                } else {
                    Tile.STATE_INACTIVE
                }
                tile.updateTile()
            }
        }
    }

    override fun onClick() {
        super.onClick()
        runCatching {
            Log.d("LaunchOverlay", "Quick Settings tile tapped")
            val intent = Intent(this, OpenPanelTrampolineActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val pi = PendingIntent.getActivity(
                    this,
                    404,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                runCatching { startActivityAndCollapse(pi) }.onFailure {
                    ControlPanelOverlayManager.openOverlay(this)
                }
            } else {
                @Suppress("DEPRECATION")
                runCatching { startActivityAndCollapse(intent) }.onFailure {
                    ControlPanelOverlayManager.openOverlay(this)
                }
            }
        }.onFailure { err ->
            Log.w("LaunchOverlay", "Quick Settings tile click failed: ${err.message}")
        }
    }
}
