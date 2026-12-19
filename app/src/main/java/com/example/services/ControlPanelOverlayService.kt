package com.example.services

import android.annotation.SuppressLint
import android.app.ForegroundServiceStartNotAllowedException
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import com.example.LaunchServiceGuard
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.platform.compositionContext
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.MainActivity
import com.example.R
import com.example.data.ActiveOverlay
import com.example.data.EdgeStripWidth
import com.example.data.LauncherSettings
import com.example.data.SettingsStore
import com.example.data.ThemeMode
import com.example.ui.screens.ControlPanelOverlay
import com.example.ui.theme.LaunchTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

private const val TAG = "LaunchOverlay"

/**
 * Central coordinator for the system-wide Control Panel overlay service.
 * Works over any app via TYPE_ACCESSIBILITY_OVERLAY (preferred on HyperOS)
 * or TYPE_APPLICATION_OVERLAY (SYSTEM_ALERT_WINDOW fallback).
 */
object ControlPanelOverlayManager {

    private val _isPanelOpen = MutableStateFlow(false)
    val isPanelOpen: StateFlow<Boolean> = _isPanelOpen.asStateFlow()

    private val _activeWindowMode = MutableStateFlow("OFF")
    val activeWindowMode: StateFlow<String> = _activeWindowMode.asStateFlow()

    private var cachedSettings: LauncherSettings = LauncherSettings()

    @Volatile
    private var activeService: ControlPanelOverlayService? = null

    fun currentSettings(): LauncherSettings = cachedSettings

    fun attachService(service: ControlPanelOverlayService) {
        activeService = service
    }

    fun detachService(service: ControlPanelOverlayService) {
        if (activeService === service) {
            activeService = null
            _isPanelOpen.value = false
            _activeWindowMode.value = "OFF"
        }
    }

    internal fun updateCachedSettings(settings: LauncherSettings) {
        cachedSettings = settings
    }

    internal fun setPanelOpenState(open: Boolean) {
        _isPanelOpen.value = open
    }

    internal fun setWindowMode(mode: String) {
        _activeWindowMode.value = mode
    }

    fun canShowOverlay(context: Context): Boolean =
        LaunchAccessibilityService.isAvailable() || PermissionHelper.hasOverlayPermission(context)

    fun activeModeLabel(context: Context): String = when {
        LaunchAccessibilityService.isAvailable() -> "ACCESSIBILITY OVERLAY"
        PermissionHelper.hasOverlayPermission(context) -> "SYSTEM OVERLAY"
        else -> "MISSING PERMISSION"
    }

    fun applySettings(context: Context, settings: LauncherSettings) {
        cachedSettings = settings
        val appCtx = context.applicationContext
        if (settings.overlayPanelEnabled && LaunchServiceGuard.isControlPanelArmed() && canShowOverlay(appCtx)) {
            startService(appCtx)
            activeService?.onSettingsUpdated(settings)
        } else {
            if (settings.overlayPanelEnabled && !LaunchServiceGuard.isControlPanelArmed()) {
                Log.d(TAG, "Control Panel overlay not armed this session; waiting for user toggle in Settings")
            } else if (settings.overlayPanelEnabled && !canShowOverlay(appCtx)) {
                Log.d(TAG, "Overlay master switch is ON but neither Accessibility nor Overlay permission is granted")
            }
            stopService(appCtx)
        }
    }

    fun openOverlay(context: Context, initialTab: String = "CONTROLS") {
        val appCtx = context.applicationContext
        if (!canShowOverlay(appCtx)) {
            Log.d(TAG, "Cannot open overlay panel: missing SYSTEM_ALERT_WINDOW and Accessibility permission")
            return
        }
        val svc = activeService
        if (svc != null) {
            svc.showPanel(initialTab)
        } else {
            val intent = Intent(appCtx, ControlPanelOverlayService::class.java).apply {
                action = ControlPanelOverlayService.ACTION_OPEN_PANEL
                putExtra(ControlPanelOverlayService.EXTRA_INITIAL_TAB, initialTab)
            }
            startForegroundServiceSafe(appCtx, intent)
        }
    }

    fun closeOverlay() {
        activeService?.hidePanel()
    }

    fun onAccessibilityStateChanged(context: Context, connected: Boolean) {
        Log.d(TAG, "Accessibility state changed: connected=$connected")
        activeService?.reattachForWindowModeChange()
        if (connected && cachedSettings.overlayPanelEnabled && LaunchServiceGuard.isControlPanelArmed()) {
            startService(context.applicationContext)
        }
    }

    private fun startService(context: Context) {
        startForegroundServiceSafe(context, Intent(context, ControlPanelOverlayService::class.java))
    }

    private fun startForegroundServiceSafe(context: Context, intent: Intent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Log.w(TAG, "FGS start blocked in background: ${e.message}")
            } else if (e is SecurityException) {
                Log.w(TAG, "FGS start denied by security policy: ${e.message}")
            } else {
                Log.d(TAG, "Failed to start ControlPanelOverlayService: ${e.message}")
            }
        }
    }

    private fun stopService(context: Context) {
        activeService?.hidePanelImmediate()
        runCatching {
            context.stopService(Intent(context, ControlPanelOverlayService::class.java))
        }
        _isPanelOpen.value = false
        _activeWindowMode.value = "OFF"
    }
}

/**
 * Minimal Lifecycle + ViewModelStore + SavedStateRegistry owner so Jetpack Compose
 * runs smoothly inside a Service WindowManager overlay.
 */
private class OverlayLifecycleOwner : LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {
    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry

    fun onCreate() {
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    fun onStartResume() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun onPauseStopDestroy() {
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        }
        if (lifecycleRegistry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
        store.clear()
    }
}

class ControlPanelOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var settingsStore: SettingsStore
    private lateinit var liveMonitor: LiveSystemStateMonitor

    private var currentSettings: LauncherSettings = ControlPanelOverlayManager.currentSettings()
    private var attachedWm: WindowManager? = null
    private var attachedType: Int = 0

    private var stripView: EdgeStripView? = null
    private var handleView: FloatingHandleView? = null
    private var panelContainer: FrameLayout? = null
    private var panelComposeView: ComposeView? = null
    private var panelLifecycleOwner: OverlayLifecycleOwner? = null
    private var panelRecomposer: Recomposer? = null
    private var panelRecomposerScope: CoroutineScope? = null
    private var panelAnimatingOut = false
    private val closeTriggerFlow = MutableStateFlow(0)

    private var isImeVisible = false
    private var isScreenInteractive = true

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    isScreenInteractive = false
                    updateTriggerVisibility()
                }
                Intent.ACTION_SCREEN_ON -> {
                    isScreenInteractive = true
                    updateTriggerVisibility()
                }
            }
        }
    }
    private var screenReceiverRegistered = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        settingsStore = SettingsStore(applicationContext)
        liveMonitor = LiveSystemStateMonitor(applicationContext)
        startForegroundSafe()

        if (!ControlPanelOverlayManager.canShowOverlay(this)) {
            Log.d(TAG, "Stopping ControlPanelOverlayService: overlay permission missing")
            stopSelf()
            return
        }

        ControlPanelOverlayManager.attachService(this)
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                screenReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            screenReceiverRegistered = true
        }.onFailure {
            Log.w(TAG, "Failed registering screen receiver: ${it.message}")
        }

        scope.launch {
            settingsStore.settingsFlow.collectLatest { s ->
                currentSettings = s
                ControlPanelOverlayManager.updateCachedSettings(s)
                if (!s.overlayPanelEnabled && panelContainer == null) {
                    stopSelf()
                    return@collectLatest
                }
                syncTriggerWindows()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundSafe()
        if (!ControlPanelOverlayManager.canShowOverlay(this)) {
            Log.d(TAG, "onStartCommand aborted: missing overlay/accessibility permission")
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_OPEN_PANEL -> {
                val tab = intent.getStringExtra(EXTRA_INITIAL_TAB) ?: "CONTROLS"
                mainHandler.post { showPanel(tab) }
            }
            ACTION_CLOSE_PANEL -> {
                mainHandler.post { hidePanel() }
            }
        }
        syncTriggerWindows()
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        syncTriggerWindows()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (screenReceiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            screenReceiverRegistered = false
        }
        hidePanelImmediate()
        removeTriggerWindows()
        liveMonitor.stop()
        ControlPanelOverlayManager.detachService(this)
        scope.cancel()
        Log.d(TAG, "ControlPanelOverlayService destroyed cleanly")
    }

    fun onSettingsUpdated(settings: LauncherSettings) {
        currentSettings = settings
        mainHandler.post { syncTriggerWindows() }
    }

    fun reattachForWindowModeChange() {
        mainHandler.post {
            val wasOpen = panelContainer != null
            removeTriggerWindows()
            hidePanelImmediate()
            if (currentSettings.overlayPanelEnabled && ControlPanelOverlayManager.canShowOverlay(this)) {
                syncTriggerWindows()
                if (wasOpen) showPanel("CONTROLS")
            }
        }
    }

    private fun resolveOverlayHost(): Pair<Context, WindowManager>? {
        val a11yCtx = LaunchAccessibilityService.getOverlayContext()
        val a11yWm = LaunchAccessibilityService.getOverlayWindowManager()
        if (a11yCtx != null && a11yWm != null) {
            attachedType = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            ControlPanelOverlayManager.setWindowMode("ACCESSIBILITY")
            return a11yCtx to a11yWm
        }
        if (PermissionHelper.hasOverlayPermission(this)) {
            val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            if (wm == null) {
                ControlPanelOverlayManager.setWindowMode("OFF")
                return null
            }
            attachedType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }
            ControlPanelOverlayManager.setWindowMode("SYSTEM_ALERT_WINDOW")
            return this to wm
        }
        ControlPanelOverlayManager.setWindowMode("OFF")
        return null
    }

    private fun canAddOverlayViewNow(): Boolean {
        return if (attachedType == WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY) {
            LaunchAccessibilityService.isAvailable()
        } else {
            Settings.canDrawOverlays(this)
        }
    }

    private fun safeRemoveView(view: View?) {
        if (view == null) return
        val wm = attachedWm ?: return
        if (!view.isAttachedToWindow) return
        try {
            wm.removeView(view)
        } catch (e: IllegalStateException) {
            Log.d(TAG, "removeView skipped (not attached): ${e.message}")
        } catch (e: IllegalArgumentException) {
            Log.d(TAG, "removeView skipped (invalid view): ${e.message}")
        } catch (e: Exception) {
            Log.d(TAG, "removeView failed: ${e.message}")
        }
    }

    private fun startForegroundSafe() {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channelId = "launch_control_panel_overlay"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        channelId,
                        getString(R.string.overlay_panel_channel_name),
                        NotificationManager.IMPORTANCE_MIN
                    ).apply { setShowBadge(false) }
                )
            }
            val pi = PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(getString(R.string.overlay_panel_notification_title))
                .setContentText(getString(R.string.overlay_panel_notification_text))
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setOngoing(true)
                .setContentIntent(pi)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(1105, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(1105, notif)
            }
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Log.w(TAG, "startForeground not allowed: ${e.message}")
            } else if (e is SecurityException) {
                Log.w(TAG, "startForeground security error: ${e.message}")
            } else {
                Log.w(TAG, "startForeground failed: ${e.message}")
            }
        }
    }

    private fun dp(v: Float): Int = (v * resources.displayMetrics.density).toInt()

    private fun statusBarHeightPx(): Int {
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else dp(28f)
    }

    private fun isLandscape(): Boolean =
        resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    private fun shouldHideTriggers(): Boolean {
        if (!currentSettings.overlayPanelEnabled) return true
        if (!isScreenInteractive) return true
        if (panelContainer != null) return true
        if (currentSettings.overlayHideInFullscreen && isLandscape()) return true
        if (currentSettings.overlayHideWhenKeyboardOpen && isImeVisible) return true
        return false
    }

    private fun updateTriggerVisibility() {
        val hide = shouldHideTriggers()
        stripView?.visibility = if (hide || !currentSettings.overlayEdgeStripEnabled) View.GONE else View.VISIBLE
        handleView?.visibility = if (hide || !currentSettings.overlayFloatingHandleEnabled) View.GONE else View.VISIBLE
    }

    private fun syncTriggerWindows() {
        val host = resolveOverlayHost()
        if (host == null) {
            removeTriggerWindows()
            if (panelContainer == null) stopSelf()
            return
        }
        val (ctx, wm) = host
        if (attachedWm !== wm) {
            removeTriggerWindows()
            attachedWm = wm
        }

        // Edge strip window
        if (currentSettings.overlayPanelEnabled && currentSettings.overlayEdgeStripEnabled) {
            val stripLp = buildEdgeStripLayoutParams()
            val existing = stripView
            if (existing == null) {
                val view = EdgeStripView(ctx).apply {
                    onTriggerOpen = {
                        showPanel("CONTROLS")
                    }
                    onImeVisibilityChanged = { visible ->
                        if (isImeVisible != visible) {
                            isImeVisible = visible
                            updateTriggerVisibility()
                        }
                    }
                    updateConfig(
                        sensitivity = currentSettings.overlayEdgeStripSensitivity,
                        enableDoubleTap = currentSettings.overlayEdgeStripDoubleTap,
                        enableTwoFinger = currentSettings.overlayEdgeStripTwoFingerSwipe
                    )
                }
                if (!canAddOverlayViewNow()) {
                    Log.d(TAG, "Skipping edge strip addView: overlay permission unavailable")
                } else {
                    stripView = view
                    try {
                        wm.addView(view, stripLp)
                    } catch (e: WindowManager.BadTokenException) {
                        Log.w(TAG, "BadTokenException adding edge strip: ${e.message}")
                        stripView = null
                    } catch (e: IllegalStateException) {
                        Log.w(TAG, "IllegalStateException adding edge strip: ${e.message}")
                        stripView = null
                    } catch (e: SecurityException) {
                        Log.w(TAG, "SecurityException adding edge strip: ${e.message}")
                        stripView = null
                    } catch (e: Exception) {
                        Log.d(TAG, "Failed adding edge strip: ${e.message}")
                        stripView = null
                    }
                }
            } else {
                existing.updateConfig(
                    sensitivity = currentSettings.overlayEdgeStripSensitivity,
                    enableDoubleTap = currentSettings.overlayEdgeStripDoubleTap,
                    enableTwoFinger = currentSettings.overlayEdgeStripTwoFingerSwipe
                )
                if (existing.isAttachedToWindow) {
                    runCatching { wm.updateViewLayout(existing, stripLp) }.onFailure {
                        Log.d(TAG, "Failed updating edge strip: ${it.message}")
                    }
                }
            }
        } else {
            safeRemoveView(stripView)
            stripView = null
        }

        // Floating dot-handle window
        if (currentSettings.overlayPanelEnabled && currentSettings.overlayFloatingHandleEnabled) {
            val handleLp = buildFloatingHandleLayoutParams()
            val existing = handleView
            if (existing == null) {
                val view = FloatingHandleView(ctx).apply {
                    onOpen = {
                        showPanel("CONTROLS")
                    }
                    onPositionDragged = { newOffsetXDp, newOffsetYDp ->
                        val nextX = newOffsetXDp.coerceIn(-180, 180)
                        val nextY = newOffsetYDp.coerceIn(0, 240)
                        scope.launch {
                            settingsStore.update {
                                it.copy(
                                    overlayFloatingHandleOffsetXDp = nextX,
                                    overlayFloatingHandleOffsetYDp = nextY
                                )
                            }
                        }
                    }
                    setAutoHide(currentSettings.overlayFloatingHandleAutoHide)
                }
                if (!canAddOverlayViewNow()) {
                    Log.d(TAG, "Skipping floating handle addView: overlay permission unavailable")
                } else {
                    handleView = view
                    try {
                        wm.addView(view, handleLp)
                    } catch (e: WindowManager.BadTokenException) {
                        Log.w(TAG, "BadTokenException adding floating handle: ${e.message}")
                        handleView = null
                    } catch (e: IllegalStateException) {
                        Log.w(TAG, "IllegalStateException adding floating handle: ${e.message}")
                        handleView = null
                    } catch (e: SecurityException) {
                        Log.w(TAG, "SecurityException adding floating handle: ${e.message}")
                        handleView = null
                    } catch (e: Exception) {
                        Log.d(TAG, "Failed adding floating handle: ${e.message}")
                        handleView = null
                    }
                }
            } else {
                existing.setAutoHide(currentSettings.overlayFloatingHandleAutoHide)
                if (existing.isAttachedToWindow) {
                    runCatching { wm.updateViewLayout(existing, handleLp) }.onFailure {
                        Log.d(TAG, "Failed updating floating handle: ${it.message}")
                    }
                }
            }
        } else {
            safeRemoveView(handleView)
            handleView = null
        }

        updateTriggerVisibility()
    }

    private fun buildEdgeStripLayoutParams(): WindowManager.LayoutParams {
        val screenW = resources.displayMetrics.widthPixels
        val stripW = when (currentSettings.overlayEdgeStripWidth) {
            EdgeStripWidth.FULL -> WindowManager.LayoutParams.MATCH_PARENT
            EdgeStripWidth.LEFT_HALF, EdgeStripWidth.RIGHT_HALF, EdgeStripWidth.CENTER -> screenW / 2
        }
        val grav = when (currentSettings.overlayEdgeStripWidth) {
            EdgeStripWidth.FULL -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            EdgeStripWidth.LEFT_HALF -> Gravity.TOP or Gravity.START
            EdgeStripWidth.RIGHT_HALF -> Gravity.TOP or Gravity.END
            EdgeStripWidth.CENTER -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
        }
        return WindowManager.LayoutParams(
            stripW,
            dp(currentSettings.overlayEdgeStripHeightDp.toFloat()),
            attachedType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = grav
            y = statusBarHeightPx() + dp(currentSettings.overlayEdgeStripOffsetYDp.toFloat())
        }
    }

    private fun buildFloatingHandleLayoutParams(): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            dp(64f),
            dp(26f),
            attachedType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = dp(currentSettings.overlayFloatingHandleOffsetXDp.toFloat())
            y = statusBarHeightPx() + dp(currentSettings.overlayFloatingHandleOffsetYDp.toFloat())
        }
    }

    private fun removeTriggerWindows() {
        safeRemoveView(stripView)
        stripView = null
        safeRemoveView(handleView)
        handleView = null
    }

    fun showPanel(initialTab: String = "CONTROLS") {
        if (panelContainer != null) return
        val host = resolveOverlayHost()
        if (host == null || !canAddOverlayViewNow()) {
            Log.d(TAG, "showPanel aborted: no overlay permission")
            return
        }
        val (ctx, wm) = host
        attachedWm = wm
        panelAnimatingOut = false
        tickOpenHaptic()
        liveMonitor.start()

        val owner = OverlayLifecycleOwner().apply { onCreate() }
        panelLifecycleOwner = owner

        val uiContext = AndroidUiDispatcher.CurrentThread
        val recomposerScope = CoroutineScope(uiContext + SupervisorJob())
        val recomposer = Recomposer(uiContext)
        panelRecomposerScope = recomposerScope
        panelRecomposer = recomposer
        recomposerScope.launch {
            runCatching { recomposer.runRecomposeAndApplyChanges() }
                .onFailure { Log.w(TAG, "Overlay recomposer stopped: ${it.message}") }
        }

        val container = object : FrameLayout(ctx) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    hidePanel()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }
        container.setViewTreeLifecycleOwner(owner)
        container.setViewTreeViewModelStoreOwner(owner)
        container.setViewTreeSavedStateRegistryOwner(owner)
        container.compositionContext = recomposer

        val composeView = ComposeView(ctx).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            compositionContext = recomposer
            setContent {
                val settings by settingsStore.settingsFlow.collectAsStateWithLifecycle(initialValue = currentSettings)
                val liveState by liveMonitor.state.collectAsStateWithLifecycle()
                val notifications by LaunchNotificationListenerService.notificationsList.collectAsStateWithLifecycle()
                val media by LaunchNotificationListenerService.activeMedia.collectAsStateWithLifecycle()
                val privacy by PrivacyIndicatorHelper.state.collectAsStateWithLifecycle()
                val closeSignal by closeTriggerFlow.collectAsStateWithLifecycle()

                val slideY = remember { Animatable(-1200f) }
                val reduce = settings.reduceMotion || settings.performanceMode

                LaunchedEffect(Unit) {
                    if (reduce) {
                        slideY.snapTo(0f)
                    } else {
                        slideY.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                    }
                }
                LaunchedEffect(closeSignal) {
                    if (closeSignal > 0 && panelAnimatingOut) {
                        if (!reduce) {
                            slideY.animateTo(
                                targetValue = -1400f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        }
                        mainHandler.post { hidePanelImmediate() }
                    }
                }

                LaunchTheme(
                    themeMode = settings.themeMode,
                    surfaceStyle = settings.surfaceStyle,
                    accentColorHex = settings.accentColorHex,
                    cornerRadiusDp = settings.cornerRadiusDp,
                    outlineThicknessDp = settings.outlineThicknessDp,
                    fontScale = settings.fontScale.multiplier,
                    clockFont = settings.clockFont,
                    labelFont = settings.labelFont,
                    widgetFont = settings.widgetFont,
                    iconScale = settings.iconScale,
                    iconPaddingDp = settings.iconPaddingDp,
                    iconBorderEnabled = settings.iconBorderEnabled,
                    iconContrast = settings.iconContrast,
                    iconTintEnabled = settings.iconTintEnabled,
                    iconTintColorHex = settings.iconTintColorHex,
                    iconTintStrength = settings.iconTintStrength,
                    iconStyleMode = settings.iconStyleMode
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer { translationY = slideY.value }
                    ) {
                        ControlPanelOverlay(
                            tiles = emptyList(),
                            torchOn = liveState.torchOn == true,
                            media = media,
                            notifications = notifications,
                            batteryInfo = (liveState.batteryPct ?: -1) to (liveState.isCharging == true),
                            settings = settings,
                            initialTab = initialTab,
                            privacyState = privacy,
                            liveState = liveState,
                            isSystemOverlay = true,
                            onShowMessage = { Log.d(TAG, it) },
                            onRefreshState = { liveMonitor.refreshAll() },
                            onToggleTorch = {
                                val next = !(liveState.torchOn == true)
                                if (SystemControlHelper.setTorch(applicationContext, next)) {
                                    liveMonitor.setTorchStateFromToggle(next)
                                }
                            },
                            onToggleTheme = {
                                val next = if (settings.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                                scope.launch { settingsStore.update { it.copy(themeMode = next) } }
                            },
                            onSaveTiles = {},
                            onSaveLayoutJson = { json ->
                                scope.launch { settingsStore.update { it.copy(panelLayoutJson = json) } }
                            },
                            onOpenOverlay = { overlay ->
                                hidePanelImmediate()
                                openLaunchOverlayScreen(overlay)
                            },
                            onClose = { hidePanel() }
                        )
                    }
                }
            }
        }
        container.addView(
            composeView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            attachedType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }

        panelContainer = container
        panelComposeView = composeView
        ControlPanelOverlayManager.setPanelOpenState(true)
        updateTriggerVisibility()

        if (!canAddOverlayViewNow()) {
            Log.w(TAG, "Overlay permission revoked before addView")
            hidePanelImmediate()
            return
        }

        try {
            wm.addView(container, lp)
            owner.onStartResume()
            Log.d(TAG, "Opened Control Panel overlay (type=$attachedType)")
        } catch (e: WindowManager.BadTokenException) {
            Log.w(TAG, "BadTokenException adding Control Panel overlay: ${e.message}")
            hidePanelImmediate()
        } catch (e: IllegalStateException) {
            Log.w(TAG, "IllegalStateException adding Control Panel overlay: ${e.message}")
            hidePanelImmediate()
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException adding Control Panel overlay: ${e.message}")
            hidePanelImmediate()
        } catch (e: Exception) {
            Log.d(TAG, "Failed adding Control Panel overlay: ${e.message}")
            hidePanelImmediate()
        }
    }

    fun hidePanel() {
        if (panelContainer == null || panelAnimatingOut) return
        panelAnimatingOut = true
        closeTriggerFlow.value = closeTriggerFlow.value + 1
        // Safety fallback in case animation frame doesn't fire
        mainHandler.postDelayed({
            if (panelAnimatingOut) hidePanelImmediate()
        }, 420L)
    }

    fun hidePanelImmediate() {
        panelAnimatingOut = false
        val container = panelContainer
        val composeView = panelComposeView
        panelContainer = null
        panelComposeView = null

        safeRemoveView(container)

        runCatching { composeView?.disposeComposition() }
        composeView?.setViewTreeLifecycleOwner(null)
        composeView?.setViewTreeViewModelStoreOwner(null)
        composeView?.setViewTreeSavedStateRegistryOwner(null)
        composeView?.compositionContext = null

        container?.setViewTreeLifecycleOwner(null)
        container?.setViewTreeViewModelStoreOwner(null)
        container?.setViewTreeSavedStateRegistryOwner(null)
        container?.compositionContext = null

        runCatching { panelRecomposer?.cancel() }
        panelRecomposer = null
        runCatching { panelRecomposerScope?.cancel() }
        panelRecomposerScope = null

        runCatching { panelLifecycleOwner?.onPauseStopDestroy() }
        panelLifecycleOwner = null
        liveMonitor.stop()
        ControlPanelOverlayManager.setPanelOpenState(false)
        updateTriggerVisibility()
        if (!currentSettings.overlayPanelEnabled) {
            stopSelf()
        }
    }

    private fun openLaunchOverlayScreen(overlay: ActiveOverlay) {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(EXTRA_OPEN_LAUNCH_OVERLAY, overlay.name)
        }
        runCatching { startActivity(intent) }
    }

    private fun tickOpenHaptic() {
        if (!currentSettings.overlayHapticOnOpen) return
        runCatching {
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vib?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(14L)
            }
        }
    }

    /** Thin invisible trigger strip directly below the status bar. */
    @SuppressLint("ClickableViewAccessibility")
    private class EdgeStripView(context: Context) : View(context) {
        var onTriggerOpen: (() -> Unit)? = null
        var onImeVisibilityChanged: ((Boolean) -> Unit)? = null

        private var sensitivity = 0.5f
        private var enableDoubleTap = false
        private var enableTwoFinger = false

        private var downY = 0f
        private var downX = 0f
        private var triggered = false
        private var lastTapMs = 0L
        private var twoFingerStartY = 0f

        fun updateConfig(sensitivity: Float, enableDoubleTap: Boolean, enableTwoFinger: Boolean) {
            this.sensitivity = sensitivity.coerceIn(0.15f, 1.0f)
            this.enableDoubleTap = enableDoubleTap
            this.enableTwoFinger = enableTwoFinger
        }

        override fun onApplyWindowInsets(insets: WindowInsets): WindowInsets {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                onImeVisibilityChanged?.invoke(insets.isVisible(WindowInsets.Type.ime()))
            }
            return super.onApplyWindowInsets(insets)
        }

        private fun swipeThresholdPx(): Float {
            val dpVal = 44f - (sensitivity * 26f) // 18dp (high sens) .. 40dp (low sens)
            return dpVal * resources.displayMetrics.density
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    triggered = false
                    if (enableDoubleTap) {
                        val now = System.currentTimeMillis()
                        if (now - lastTapMs < 320L) {
                            lastTapMs = 0L
                            triggered = true
                            onTriggerOpen?.invoke()
                            return true
                        }
                        lastTapMs = now
                    }
                    return true
                }
                MotionEvent.ACTION_POINTER_DOWN -> {
                    if (enableTwoFinger && event.pointerCount >= 2) {
                        runCatching { twoFingerStartY = (event.getY(0) + event.getY(1)) / 2f }
                    }
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (triggered) return true
                    val threshold = swipeThresholdPx()
                    if (enableTwoFinger && event.pointerCount >= 2) {
                        val avgY = runCatching { (event.getY(0) + event.getY(1)) / 2f }.getOrNull()
                        if (avgY != null && avgY - twoFingerStartY > threshold) {
                            triggered = true
                            onTriggerOpen?.invoke()
                            return true
                        }
                    }
                    val dy = event.rawY - downY
                    val dx = abs(event.rawX - downX)
                    if (dy > threshold && dy > dx * 1.1f) {
                        triggered = true
                        onTriggerOpen?.invoke()
                        return true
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

    /** Optional small floating dot-handle at top center (movable, auto-hides after 3s). */
    @SuppressLint("ClickableViewAccessibility")
    private class FloatingHandleView(context: Context) : View(context) {
        var onOpen: (() -> Unit)? = null
        var onPositionDragged: ((Int, Int) -> Unit)? = null

        private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 24, 24, 24) }
        private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(140, 255, 255, 255)
        }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD71921.toInt() }
        private val rect = RectF()

        private var autoHide = true
        private var downRawX = 0f
        private var downRawY = 0f
        private var moved = false
        private var draggingMove = false
        private val fadeRunnable = Runnable {
            if (autoHide) animate().alpha(0.20f).setDuration(260L).start()
        }

        fun setAutoHide(enabled: Boolean) {
            autoHide = enabled
            removeCallbacks(fadeRunnable)
            alpha = 1f
            if (enabled) postDelayed(fadeRunnable, 3000L)
        }

        override fun onAttachedToWindow() {
            super.onAttachedToWindow()
            if (autoHide) postDelayed(fadeRunnable, 3000L)
        }

        override fun onDetachedFromWindow() {
            super.onDetachedFromWindow()
            removeCallbacks(fadeRunnable)
        }

        override fun onDraw(canvas: Canvas) {
            val w = width.toFloat()
            val h = height.toFloat()
            val pillW = (44f * resources.displayMetrics.density).coerceAtMost(w - 8f)
            val pillH = (12f * resources.displayMetrics.density).coerceAtMost(h - 4f)
            rect.set((w - pillW) / 2f, (h - pillH) / 2f, (w + pillW) / 2f, (h + pillH) / 2f)
            canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, pillPaint)
            canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, borderPaint)
            canvas.drawCircle(rect.centerX(), rect.centerY(), pillH * 0.22f, dotPaint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    removeCallbacks(fadeRunnable)
                    animate().alpha(1f).setDuration(100L).start()
                    downRawX = event.rawX
                    downRawY = event.rawY
                    moved = false
                    draggingMove = false
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downRawX
                    val dy = event.rawY - downRawY
                    if (!draggingMove && dy > 20f * resources.displayMetrics.density && dy > abs(dx) * 1.4f) {
                        moved = true
                        onOpen?.invoke()
                    } else if (abs(dx) > 18f * resources.displayMetrics.density) {
                        moved = true
                        draggingMove = true
                    }
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (draggingMove) {
                        val screenCenter = resources.displayMetrics.widthPixels / 2f
                        val offsetXDp = ((event.rawX - screenCenter) / resources.displayMetrics.density).toInt()
                        val offsetYDp = ((event.rawY - 40f * resources.displayMetrics.density) / resources.displayMetrics.density).toInt().coerceAtLeast(0)
                        onPositionDragged?.invoke(offsetXDp, offsetYDp)
                    } else if (!moved) {
                        onOpen?.invoke()
                    }
                    draggingMove = false
                    if (autoHide) postDelayed(fadeRunnable, 3000L)
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    draggingMove = false
                    if (autoHide) postDelayed(fadeRunnable, 3000L)
                    return false
                }
            }
            return super.onTouchEvent(event)
        }
    }

    companion object {
        const val ACTION_OPEN_PANEL = "com.example.action.OPEN_CONTROL_PANEL_OVERLAY"
        const val ACTION_CLOSE_PANEL = "com.example.action.CLOSE_CONTROL_PANEL_OVERLAY"
        const val EXTRA_INITIAL_TAB = "initial_tab"
        const val EXTRA_OPEN_LAUNCH_OVERLAY = "open_launch_overlay"
    }
}
