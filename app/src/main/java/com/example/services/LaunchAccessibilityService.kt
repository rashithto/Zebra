package com.example.services

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Minimal privacy-safe AccessibilityService for optional double-tap Lock Screen,
 * built-in Back/Home/Recents edge gestures, and reliable TYPE_ACCESSIBILITY_OVERLAY
 * presentation on HyperOS. Never reads screen content or user input.
 */
class LaunchAccessibilityService : AccessibilityService() {

    private var navGestureController: NavGestureOverlayController? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isConnected.value = true
        navGestureController = runCatching {
            NavGestureOverlayController(this).also { it.start() }
        }.getOrNull()
        runCatching { ControlPanelOverlayManager.onAccessibilityStateChanged(this, true) }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        navGestureController?.onConfigurationChanged()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val type = event?.eventType ?: return
        if (!AccessibilityToggleController.isRunning()) return
        AccessibilityToggleController.onAccessibilityEvent(type)
    }

    override fun onInterrupt() {
        AccessibilityToggleController.cancelActive("Cancelled: accessibility interrupted")
    }

    override fun onDestroy() {
        super.onDestroy()
        AccessibilityToggleController.cancelActive("Cancelled: accessibility disconnected")
        runCatching { navGestureController?.stop() }
        navGestureController = null
        if (instance === this) {
            instance = null
            _isConnected.value = false
            runCatching { ControlPanelOverlayManager.onAccessibilityStateChanged(this, false) }
        }
    }

    companion object {
        @Volatile
        private var instance: LaunchAccessibilityService? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        fun isAvailable(): Boolean = instance != null

        internal fun getInstance(): LaunchAccessibilityService? = instance

        fun getOverlayContext(): Context? = instance

        fun getOverlayWindowManager(): WindowManager? = runCatching {
            instance?.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        }.getOrNull()

        fun lockScreen(): Boolean {
            val svc = instance ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { svc.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN) }.getOrDefault(false)
            } else {
                false
            }
        }
    }
}
