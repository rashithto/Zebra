package com.example

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import com.example.data.ActiveOverlay
import com.example.services.ControlPanelOverlayManager

/**
 * Tiny translucent no-history trampoline used by the Quick Settings tile,
 * app shortcut, and home screen widget to open Launch's Control Panel overlay.
 * Falls back cleanly to opening Launch's in-app Control Panel if overlay permission is missing.
 */
class OpenPanelTrampolineActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runCatching {
            if (ControlPanelOverlayManager.canShowOverlay(this)) {
                Log.d("LaunchOverlay", "Trampoline opening system Control Panel overlay")
                ControlPanelOverlayManager.openOverlay(this)
            } else {
                Log.d("LaunchOverlay", "Overlay permission missing; falling back to in-app Control Panel")
                runCatching {
                    startActivity(
                        Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                            putExtra(com.example.services.ControlPanelOverlayService.EXTRA_OPEN_LAUNCH_OVERLAY, ActiveOverlay.CONTROL_PANEL.name)
                        }
                    )
                }
            }
        }
        runCatching { finish() }
        runCatching {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
