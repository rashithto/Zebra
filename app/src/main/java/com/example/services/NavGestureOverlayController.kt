package com.example.services

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.core.content.ContextCompat
import com.example.LaunchServiceGuard
import com.example.data.LauncherSettings
import com.example.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val NAV_TAG = "LaunchNavGesture"

/**
 * Draws thin invisible TYPE_ACCESSIBILITY_OVERLAY edge strips (left, right, bottom)
 * inside LaunchAccessibilityService to provide optional Back, Home, and Recents gestures
 * over every app without reading window content or showing any toasts.
 */
class NavGestureOverlayController(private val service: AccessibilityService) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val windowManager: WindowManager? =
        runCatching { service.getSystemService(Context.WINDOW_SERVICE) as? WindowManager }.getOrNull()
    private val settingsStore = SettingsStore(service.applicationContext)

    private var currentSettings = LauncherSettings()
    private var leftStrip: EdgeGestureStripView? = null
    private var rightStrip: EdgeGestureStripView? = null
    private var bottomStrip: BottomGestureStripView? = null

    private var isImeVisible = false
    private var isScreenInteractive = true
    private var screenReceiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    updateVisibility()
                }
                Intent.ACTION_SCREEN_ON -> {
                    isScreenInteractive = true
                    updateVisibility()
                }
            }
        }
    }

    fun start() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        runCatching {
            ContextCompat.registerReceiver(
                service,
                screenReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            screenReceiverRegistered = true
        }.onFailure {
            Log.w(NAV_TAG, "Failed registering screen receiver: ${it.message}")
        }
        scope.launch {
            settingsStore.settingsFlow.collectLatest { s ->
                currentSettings = s
                syncStrips()
            }
        }
        Log.d(NAV_TAG, "NavGestureOverlayController started")
    }

    fun onConfigurationChanged() {
        syncStrips()
    }

    fun stop() {
        if (screenReceiverRegistered) {
            runCatching { service.unregisterReceiver(screenReceiver) }
            screenReceiverRegistered = false
        }
        removeAllStrips()
        scope.cancel()
        Log.d(NAV_TAG, "NavGestureOverlayController stopped")
    }

    private fun dp(v: Float): Int = runCatching {
        (v * service.resources.displayMetrics.density).toInt()
    }.getOrDefault(v.toInt())

    private fun isLandscape(): Boolean = runCatching {
        service.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    }.getOrDefault(false)

    private fun shouldHideAll(): Boolean {
        if (!currentSettings.navGesturesEnabled || !LaunchServiceGuard.isNavGesturesArmed()) return true
        if (!isScreenInteractive) return true
        if (currentSettings.navGestureHideInLandscape && isLandscape()) return true
        if (currentSettings.navGestureHideWhenKeyboardOpen && isImeVisible) return true
        return false
    }

    private fun updateVisibility() {
        val hideAll = shouldHideAll()
        leftStrip?.visibility = if (hideAll || !currentSettings.navGestureLeftBack) View.GONE else View.VISIBLE
        rightStrip?.visibility = if (hideAll || !currentSettings.navGestureRightBack) View.GONE else View.VISIBLE
        bottomStrip?.visibility = if (
            hideAll || (!currentSettings.navGestureBottomHome && !currentSettings.navGestureBottomRecents)
        ) View.GONE else View.VISIBLE
    }

    private fun safeAddView(wm: WindowManager, view: View, lp: WindowManager.LayoutParams, label: String): Boolean {
        if (!LaunchAccessibilityService.isAvailable()) return false
        return try {
            wm.addView(view, lp)
            true
        } catch (e: WindowManager.BadTokenException) {
            Log.w(NAV_TAG, "BadTokenException adding $label: ${e.message}")
            false
        } catch (e: IllegalStateException) {
            Log.w(NAV_TAG, "IllegalStateException adding $label: ${e.message}")
            false
        } catch (e: SecurityException) {
            Log.w(NAV_TAG, "SecurityException adding $label: ${e.message}")
            false
        } catch (e: Exception) {
            Log.d(NAV_TAG, "Failed adding $label: ${e.message}")
            false
        }
    }

    private fun safeRemoveView(view: View?) {
        if (view == null) return
        val wm = windowManager ?: return
        if (!view.isAttachedToWindow) return
        try {
            wm.removeView(view)
        } catch (e: IllegalStateException) {
            Log.d(NAV_TAG, "removeView skipped: ${e.message}")
        } catch (e: Exception) {
            Log.d(NAV_TAG, "removeView failed: ${e.message}")
        }
    }

    private fun syncStrips() {
        val wm = windowManager
        if (!currentSettings.navGesturesEnabled || !LaunchServiceGuard.isNavGesturesArmed() || wm == null || !LaunchAccessibilityService.isAvailable()) {
            removeAllStrips()
            return
        }

        val screenH = runCatching { service.resources.displayMetrics.heightPixels }.getOrDefault(0)
        if (screenH <= 0) return
        val sideW = dp(currentSettings.navGestureSideWidthDp.toFloat())
        val sideH = (screenH * 0.68f).toInt().coerceAtLeast(dp(180f))
        val bottomH = dp(currentSettings.navGestureBottomHeightDp.toFloat())
        val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN

        // Left edge strip -> Back
        if (currentSettings.navGestureLeftBack) {
            val lp = WindowManager.LayoutParams(
                sideW,
                sideH,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                baseFlags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL
                y = dp(40f)
            }
            val existing = leftStrip
            if (existing == null) {
                val view = EdgeGestureStripView(service, isLeft = true).apply {
                    sensitivity = currentSettings.navGestureSensitivity
                    onBack = { performNavAction(AccessibilityService.GLOBAL_ACTION_BACK, "LEFT_BACK") }
                    onImeChanged = ::handleImeChanged
                }
                if (safeAddView(wm, view, lp, "left strip")) {
                    leftStrip = view
                }
            } else {
                existing.sensitivity = currentSettings.navGestureSensitivity
                if (existing.isAttachedToWindow) {
                    runCatching { wm.updateViewLayout(existing, lp) }
                }
            }
        } else {
            safeRemoveView(leftStrip)
            leftStrip = null
        }

        // Right edge strip -> Back
        if (currentSettings.navGestureRightBack) {
            val lp = WindowManager.LayoutParams(
                sideW,
                sideH,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                baseFlags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.END or Gravity.CENTER_VERTICAL
                y = dp(40f)
            }
            val existing = rightStrip
            if (existing == null) {
                val view = EdgeGestureStripView(service, isLeft = false).apply {
                    sensitivity = currentSettings.navGestureSensitivity
                    onBack = { performNavAction(AccessibilityService.GLOBAL_ACTION_BACK, "RIGHT_BACK") }
                    onImeChanged = ::handleImeChanged
                }
                if (safeAddView(wm, view, lp, "right strip")) {
                    rightStrip = view
                }
            } else {
                existing.sensitivity = currentSettings.navGestureSensitivity
                if (existing.isAttachedToWindow) {
                    runCatching { wm.updateViewLayout(existing, lp) }
                }
            }
        } else {
            safeRemoveView(rightStrip)
            rightStrip = null
        }

        // Bottom strip -> Swipe up (Home), Swipe up & hold (Recents)
        if (currentSettings.navGestureBottomHome || currentSettings.navGestureBottomRecents) {
            val lp = WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT,
                bottomH,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                baseFlags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            }
            val existing = bottomStrip
            if (existing == null) {
                val view = BottomGestureStripView(service).apply {
                    sensitivity = currentSettings.navGestureSensitivity
                    enableHome = currentSettings.navGestureBottomHome
                    enableRecents = currentSettings.navGestureBottomRecents
                    onHome = { performNavAction(AccessibilityService.GLOBAL_ACTION_HOME, "BOTTOM_HOME") }
                    onRecents = { performNavAction(AccessibilityService.GLOBAL_ACTION_RECENTS, "BOTTOM_RECENTS") }
                    onImeChanged = ::handleImeChanged
                }
                if (safeAddView(wm, view, lp, "bottom strip")) {
                    bottomStrip = view
                }
            } else {
                existing.sensitivity = currentSettings.navGestureSensitivity
                existing.enableHome = currentSettings.navGestureBottomHome
                existing.enableRecents = currentSettings.navGestureBottomRecents
                if (existing.isAttachedToWindow) {
                    runCatching { wm.updateViewLayout(existing, lp) }
                }
            }
        } else {
            safeRemoveView(bottomStrip)
            bottomStrip = null
        }

        updateVisibility()
    }

    private fun handleImeChanged(visible: Boolean) {
        if (isImeVisible != visible) {
            isImeVisible = visible
            Log.d(NAV_TAG, "IME visibility changed: $visible")
            updateVisibility()
        }
    }

    private fun performNavAction(globalAction: Int, label: String) {
        val ok = runCatching { service.performGlobalAction(globalAction) }.getOrDefault(false)
        if (ok && currentSettings.hapticFeedback) tickHaptic()
        Log.d(NAV_TAG, "Action $label performed ok=$ok")
    }

    private fun tickHaptic() {
        runCatching {
            val vib = service.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vib?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(12L)
            }
        }
    }

    private fun removeAllStrips() {
        safeRemoveView(leftStrip)
        leftStrip = null
        safeRemoveView(rightStrip)
        rightStrip = null
        safeRemoveView(bottomStrip)
        bottomStrip = null
    }

    @SuppressLint("ClickableViewAccessibility")
    private class EdgeGestureStripView(
        context: Context,
        private val isLeft: Boolean
    ) : View(context) {
        var sensitivity: Float = 0.5f
        var onBack: (() -> Unit)? = null
        var onImeChanged: ((Boolean) -> Unit)? = null

        private var downX = 0f
        private var downY = 0f
        private var triggered = false

        override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                onImeChanged?.invoke(insets.isVisible(WindowInsets.Type.ime()))
            }
            return super.onApplyWindowInsets(insets)
        }

        private fun thresholdPx(): Float {
            val dpVal = 48f - (sensitivity.coerceIn(0.15f, 1.0f) * 28f) // 20dp..44dp
            return dpVal * resources.displayMetrics.density
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    triggered = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (triggered) return true
                    val dx = event.rawX - downX
                    val dy = abs(event.rawY - downY)
                    val inward = if (isLeft) dx else -dx
                    if (inward > thresholdPx() && inward > dy * 1.15f) {
                        triggered = true
                        onBack?.invoke()
                    }
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    triggered = false
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private class BottomGestureStripView(context: Context) : View(context) {
        var sensitivity: Float = 0.5f
        var enableHome: Boolean = true
        var enableRecents: Boolean = true
        var onHome: (() -> Unit)? = null
        var onRecents: (() -> Unit)? = null
        var onImeChanged: ((Boolean) -> Unit)? = null

        private val handler = Handler(Looper.getMainLooper())
        private var downX = 0f
        private var downY = 0f
        private var pulledUp = false
        private var recentsFired = false

        private val holdRunnable = Runnable {
            if (pulledUp && !recentsFired && enableRecents) {
                recentsFired = true
                onRecents?.invoke()
            }
        }

        override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                onImeChanged?.invoke(insets.isVisible(WindowInsets.Type.ime()))
            }
            return super.onApplyWindowInsets(insets)
        }

        override fun onDetachedFromWindow() {
            super.onDetachedFromWindow()
            handler.removeCallbacks(holdRunnable)
        }

        private fun thresholdPx(): Float {
            val dpVal = 46f - (sensitivity.coerceIn(0.15f, 1.0f) * 26f) // 20dp..42dp
            return dpVal * resources.displayMetrics.density
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    pulledUp = false
                    recentsFired = false
                    handler.removeCallbacks(holdRunnable)
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (recentsFired) return true
                    val dyUp = downY - event.rawY
                    val dx = abs(event.rawX - downX)
                    if (!pulledUp && dyUp > thresholdPx() && dyUp > dx * 1.1f) {
                        pulledUp = true
                        if (enableRecents) {
                            handler.postDelayed(holdRunnable, 300L)
                        }
                    } else if (pulledUp && dyUp < thresholdPx() * 0.5f) {
                        pulledUp = false
                        handler.removeCallbacks(holdRunnable)
                    }
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    handler.removeCallbacks(holdRunnable)
                    if (pulledUp && !recentsFired && enableHome) {
                        onHome?.invoke()
                    }
                    pulledUp = false
                    recentsFired = false
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    handler.removeCallbacks(holdRunnable)
                    pulledUp = false
                    recentsFired = false
                    return true
                }
            }
            return super.onTouchEvent(event)
        }
    }
}
