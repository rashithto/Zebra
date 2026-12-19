package com.example.services

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.ForegroundServiceStartNotAllowedException
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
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
import android.graphics.Typeface
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.provider.Settings
import android.util.Log
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.OvershootInterpolator
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.example.MainActivity
import com.example.R
import com.example.data.DynamicIslandSettings
import com.example.data.DynamicIslandState
import com.example.data.IslandActivity
import com.example.data.IslandActivityType
import com.example.data.IslandSnapPosition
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
import kotlin.math.sin

/**
 * Pure black (#000000) floating Dynamic Island pill drawn in a TYPE_APPLICATION_OVERLAY
 * window around the Poco F6 punch-hole camera. Touch-through when idle so it never blocks
 * taps on the status bar.
 */
class DynamicIslandOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var windowManager: WindowManager? = null
    private var pillView: IslandPillView? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var chargingHideRunnable: Runnable? = null
    private var batteryReceiverRegistered = false
    private var screenReceiverRegistered = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_OFF -> pillView?.setScreenInteractive(false)
                Intent.ACTION_SCREEN_ON -> pillView?.setScreenInteractive(true)
            }
        }
    }

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                Intent.ACTION_POWER_CONNECTED -> {
                    val lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    val pct = if (lvl >= 0) (lvl * 100 / scale) else 100
                    DynamicIslandManager.updateCharging(pct, true)
                    scheduleChargingDismiss()
                }
                Intent.ACTION_POWER_DISCONNECTED -> {
                    DynamicIslandManager.updateCharging(0, false)
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    if (charging && DynamicIslandManager.state.value.activities.any { it.type == IslandActivityType.CHARGING }) {
                        val lvl = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                        val pct = if (lvl >= 0) (lvl * 100 / scale) else 100
                        DynamicIslandManager.updateCharging(pct, true)
                    }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        startForegroundSafe()
        if (!PermissionHelper.hasOverlayPermission(this) || !Settings.canDrawOverlays(this)) {
            stopSelf()
            return
        }
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (wm == null) {
            stopSelf()
            return
        }
        windowManager = wm
        _isRunning.value = true
        attachPillView()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                batteryReceiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            batteryReceiverRegistered = true
        }.onFailure {
            Log.w(TAG, "Failed registering battery receiver: ${it.message}")
        }
        val screenFilter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        runCatching {
            ContextCompat.registerReceiver(
                this,
                screenReceiver,
                screenFilter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            screenReceiverRegistered = true
        }.onFailure {
            Log.w(TAG, "Failed registering screen receiver: ${it.message}")
        }

        scope.launch {
            DynamicIslandManager.settings.collectLatest { s ->
                updateWindowFromState(s, DynamicIslandManager.state.value)
            }
        }
        scope.launch {
            DynamicIslandManager.state.collectLatest { st ->
                updateWindowFromState(DynamicIslandManager.settings.value, st)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundSafe()
        if (!PermissionHelper.hasOverlayPermission(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        updateWindowFromState(DynamicIslandManager.settings.value, DynamicIslandManager.state.value)
    }

    override fun onDestroy() {
        super.onDestroy()
        _isRunning.value = false
        chargingHideRunnable?.let { mainHandler.removeCallbacks(it) }
        if (batteryReceiverRegistered) {
            runCatching { unregisterReceiver(batteryReceiver) }
            batteryReceiverRegistered = false
        }
        if (screenReceiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            screenReceiverRegistered = false
        }
        val view = pillView
        val wm = windowManager
        if (view != null && wm != null && view.isAttachedToWindow) {
            try {
                wm.removeView(view)
            } catch (e: IllegalStateException) {
                Log.d(TAG, "Island removeView skipped: ${e.message}")
            } catch (e: Exception) {
                Log.d(TAG, "Island removeView failed: ${e.message}")
            }
        }
        pillView = null
        windowManager = null
        scope.cancel()
    }

    private fun scheduleChargingDismiss() {
        chargingHideRunnable?.let { mainHandler.removeCallbacks(it) }
        val r = Runnable { DynamicIslandManager.updateCharging(0, false) }
        chargingHideRunnable = r
        mainHandler.postDelayed(r, 4200L)
    }

    private fun startForegroundSafe() {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channelId = "launch_dynamic_island"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(
                    NotificationChannel(
                        channelId,
                        getString(R.string.dynamic_island_channel_name),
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
                .setContentTitle(getString(R.string.dynamic_island_notification_title))
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .setOngoing(true)
                .setContentIntent(pi)
                .build()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(1099, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(1099, notif)
            }
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Log.w(TAG, "Dynamic Island FGS not allowed: ${e.message}")
            } else if (e is SecurityException) {
                Log.w(TAG, "Dynamic Island FGS security error: ${e.message}")
            } else {
                Log.w(TAG, "Dynamic Island startForeground failed: ${e.message}")
            }
        }
    }

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()

    private fun attachPillView() {
        val view = IslandPillView(this).apply {
            onTap = { act -> handleTap(act) }
            onLongPress = {
                tickHaptic()
                DynamicIslandManager.toggleExpanded()
            }
            onSwipeUp = {
                tickHaptic()
                DynamicIslandManager.dismissCurrent()
            }
            onSwipeDown = {
                val s = ControlPanelOverlayManager.currentSettings()
                if (s.overlayPanelEnabled && s.overlayPillTriggerEnabled) {
                    ControlPanelOverlayManager.openOverlay(this@DynamicIslandOverlayService)
                }
            }
            onIdleTap = {
                val s = ControlPanelOverlayManager.currentSettings()
                if (s.overlayPanelEnabled && s.overlayPillTriggerEnabled) {
                    ControlPanelOverlayManager.openOverlay(this@DynamicIslandOverlayService)
                }
            }
            onSnapChanged = { pos ->
                tickHaptic()
                DynamicIslandManager.setSnapPosition(pos)
            }
            onMediaAction = { cmd ->
                when (cmd) {
                    "PREV" -> LaunchNotificationListenerService.skipPrevious()
                    "PLAY" -> LaunchNotificationListenerService.playPause()
                    "NEXT" -> LaunchNotificationListenerService.skipNext()
                }
            }
        }
        val lp = WindowManager.LayoutParams(
            dp(180f),
            dp(36f),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(10f)
        }
        val wm = windowManager ?: return
        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Cannot attach Dynamic Island: canDrawOverlays is false")
            return
        }
        pillView = view
        layoutParams = lp
        try {
            wm.addView(view, lp)
        } catch (e: WindowManager.BadTokenException) {
            Log.w(TAG, "BadTokenException adding Dynamic Island: ${e.message}")
            pillView = null
        } catch (e: IllegalStateException) {
            Log.w(TAG, "IllegalStateException adding Dynamic Island: ${e.message}")
            pillView = null
        } catch (e: SecurityException) {
            Log.w(TAG, "SecurityException adding Dynamic Island: ${e.message}")
            pillView = null
        } catch (e: Exception) {
            Log.w(TAG, "Failed adding Dynamic Island: ${e.message}")
            pillView = null
        }
    }

    private fun handleTap(act: IslandActivity) {
        tickHaptic()
        val st = DynamicIslandManager.state.value
        if (act.type == IslandActivityType.MUSIC && !st.expanded) {
            DynamicIslandManager.setExpanded(true)
            return
        }
        if (act.notificationKey != null && !st.expanded) {
            LaunchNotificationListenerService.openNotification(act.notificationKey)
            DynamicIslandManager.dismissCurrent()
            return
        }
        val pkg = act.packageName
        if (!pkg.isNullOrBlank()) {
            val launch = runCatching {
                packageManager.getLaunchIntentForPackage(pkg)?.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }.getOrNull()
            if (launch != null) {
                runCatching { startActivity(launch) }
                DynamicIslandManager.setExpanded(false)
                return
            }
        }
        DynamicIslandManager.toggleExpanded()
    }

    private fun updateWindowFromState(settings: DynamicIslandSettings, st: DynamicIslandState) {
        val view = pillView ?: return
        val lp = layoutParams ?: return
        val isLandscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val visible = st.visibleActivities
        val shouldHide = !settings.enabled || (settings.hideOnFullscreen && isLandscape)

        val active = !shouldHide && visible.isNotEmpty()
        view.visibility = if (shouldHide) View.GONE else View.VISIBLE
        view.bind(visible, st.expanded, DynamicIslandManager.accentColor.value, settings.animationSpeed)

        val baseWidth = if (visible.size >= 2) (settings.pillWidthDp + 64).coerceAtMost(320) else settings.pillWidthDp
        val targetWidth = when {
            !active -> 84
            st.expanded -> 320
            else -> baseWidth
        }
        val targetHeight = when {
            !active -> 28
            st.expanded -> 112
            else -> settings.pillHeightDp
        }

        val flagsBase = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
        val pillPanelTrigger = ControlPanelOverlayManager.currentSettings().let {
            it.overlayPanelEnabled && it.overlayPillTriggerEnabled
        }
        // Touch-through when idle unless the user explicitly enabled Dynamic Island pill -> Control Panel trigger.
        lp.flags = if (active || pillPanelTrigger) flagsBase else (flagsBase or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)
        lp.width = dp(targetWidth.toFloat())
        lp.height = dp(targetHeight.toFloat())
        lp.y = dp(settings.verticalOffsetDp.toFloat())
        lp.gravity = when (settings.snapPosition) {
            IslandSnapPosition.LEFT -> Gravity.TOP or Gravity.START
            IslandSnapPosition.CENTER -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            IslandSnapPosition.RIGHT -> Gravity.TOP or Gravity.END
        }
        lp.x = if (settings.snapPosition == IslandSnapPosition.CENTER) 0 else dp(12f)
        if (view.isAttachedToWindow) {
            runCatching { windowManager?.updateViewLayout(view, lp) }
        }
    }

    private fun tickHaptic() {
        runCatching {
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vib?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(12L)
            }
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private class IslandPillView(context: Context) : View(context) {
        private val dotoFont: Typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.doto)
        }.getOrNull() ?: Typeface.MONOSPACE
        private val geistFont: Typeface = runCatching {
            ResourcesCompat.getFont(context, R.font.geist)
        }.getOrNull() ?: Typeface.SANS_SERIF

        private val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = geistFont
        }
        private val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = dotoFont
        }
        private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD71921.toInt() }
        private val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x99FFFFFF.toInt() }
        private val redPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFD71921.toInt() }
        private val greenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF34C759.toInt() }
        private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        private val rect = RectF()
        private val secondaryRect = RectF()
        private val declineRect = RectF()
        private val answerRect = RectF()

        private var activities: List<IslandActivity> = emptyList()
        private var expanded: Boolean = false
        private var expandProgress: Float = 0f
        private var eqPhase: Float = 0f
        private var animator: ValueAnimator? = null
        private var animSpeed: Float = 1.0f
        private var screenInteractive: Boolean = true

        var onTap: ((IslandActivity) -> Unit)? = null
        var onIdleTap: (() -> Unit)? = null
        var onLongPress: (() -> Unit)? = null
        var onSwipeUp: (() -> Unit)? = null
        var onSwipeDown: (() -> Unit)? = null
        var onSnapChanged: ((IslandSnapPosition) -> Unit)? = null
        var onMediaAction: ((String) -> Unit)? = null

        private var downX = 0f
        private var downY = 0f
        private var longPressFired = false
        private val longPressRunnable = Runnable {
            longPressFired = true
            performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            onLongPress?.invoke()
        }

        private val eqTicker = object : Runnable {
            override fun run() {
                if (!screenInteractive) return
                if (activities.any { it.type == IslandActivityType.MUSIC && it.isPlaying } ||
                    activities.any { it.type == IslandActivityType.RECORDING || it.type == IslandActivityType.CAPTURE }
                ) {
                    eqPhase += 0.35f
                    invalidate()
                    postDelayed(this, 60L)
                }
            }
        }

        fun setScreenInteractive(interactive: Boolean) {
            screenInteractive = interactive
            removeCallbacks(eqTicker)
            if (!interactive) {
                animator?.cancel()
            } else if (activities.any { it.isPlaying || it.type == IslandActivityType.RECORDING || it.type == IslandActivityType.CAPTURE }) {
                post(eqTicker)
            }
        }

        override fun onDetachedFromWindow() {
            super.onDetachedFromWindow()
            removeCallbacks(eqTicker)
            removeCallbacks(longPressRunnable)
            animator?.cancel()
        }

        fun bind(next: List<IslandActivity>, isExpanded: Boolean, accentColor: Int, speed: Float) {
            activities = next
            accentPaint.color = accentColor
            animSpeed = speed.coerceIn(0.5f, 2.0f)
            if (isExpanded != expanded) {
                expanded = isExpanded
                animateExpand(if (expanded) 1f else 0f)
            }
            removeCallbacks(eqTicker)
            if (screenInteractive && next.any { it.isPlaying || it.type == IslandActivityType.RECORDING || it.type == IslandActivityType.CAPTURE }) {
                post(eqTicker)
            }
            invalidate()
        }

        private fun animateExpand(target: Float) {
            animator?.cancel()
            animator = ValueAnimator.ofFloat(expandProgress, target).apply {
                duration = (290f / animSpeed).toLong().coerceIn(140L, 480L)
                interpolator = OvershootInterpolator(0.9f)
                addUpdateListener {
                    expandProgress = it.animatedValue as? Float ?: return@addUpdateListener
                    invalidate()
                }
                start()
            }
        }

        private fun d(v: Float): Float = v * resources.displayMetrics.density

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val head = activities.firstOrNull()
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX
                    downY = event.rawY
                    longPressFired = false
                    if (head != null) postDelayed(longPressRunnable, 420L)
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (abs(event.rawY - downY) > d(14f) || abs(event.rawX - downX) > d(14f)) {
                        removeCallbacks(longPressRunnable)
                    }
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    removeCallbacks(longPressRunnable)
                    if (longPressFired) return true
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    when {
                        dy > d(24f) -> {
                            onSwipeDown?.invoke()
                            return true
                        }
                        head == null -> {
                            onIdleTap?.invoke()
                            return true
                        }
                        dy < -d(26f) -> onSwipeUp?.invoke()
                        abs(dx) > d(42f) -> {
                            val snap = if (dx < 0f) IslandSnapPosition.LEFT else IslandSnapPosition.RIGHT
                            onSnapChanged?.invoke(snap)
                        }
                        expanded && head.type == IslandActivityType.MUSIC && event.y > height * 0.55f -> {
                            val third = width / 3f
                            when {
                                event.x < third -> onMediaAction?.invoke("PREV")
                                event.x > third * 2f -> onMediaAction?.invoke("NEXT")
                                else -> onMediaAction?.invoke("PLAY")
                            }
                        }
                        else -> onTap?.invoke(head)
                    }
                    return true
                }
                MotionEvent.ACTION_CANCEL -> {
                    removeCallbacks(longPressRunnable)
                    return false
                }
            }
            return super.onTouchEvent(event)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (activities.isEmpty()) {
                // Idle tiny black capsule blending into punch-hole camera
                val cw = d(36f)
                val ch = d(24f)
                rect.set((width - cw) / 2f, 0f, (width + cw) / 2f, ch)
                canvas.drawRoundRect(rect, ch / 2f, ch / 2f, pillPaint)
                return
            }

            // Split pill into two compartments when multiple live activities exist & collapsed
            if (activities.size >= 2 && !expanded) {
                val gap = d(6f)
                val rightW = height.toFloat()
                val leftW = (width - rightW - gap).coerceAtLeast(height.toFloat())
                rect.set(0f, 0f, leftW, height.toFloat())
                canvas.drawRoundRect(rect, height / 2f, height / 2f, pillPaint)
                drawCollapsedActivity(canvas, activities[0], rect)

                secondaryRect.set(leftW + gap, 0f, width.toFloat(), height.toFloat())
                canvas.drawRoundRect(secondaryRect, height / 2f, height / 2f, pillPaint)
                drawMiniBubble(canvas, activities[1], secondaryRect)
                return
            }

            val corner = if (expanded) d(30f) else height / 2f
            rect.set(0f, 0f, width.toFloat(), height.toFloat())
            canvas.drawRoundRect(rect, corner, corner, pillPaint)

            if (expanded) drawExpandedActivity(canvas, activities[0], rect)
            else drawCollapsedActivity(canvas, activities[0], rect)
        }

        private fun drawCollapsedActivity(canvas: Canvas, act: IslandActivity, bounds: RectF) {
            val cy = bounds.centerY()
            val pad = d(12f)
            when (act.type) {
                IslandActivityType.MUSIC -> {
                    canvas.drawCircle(bounds.left + pad + d(6f), cy, d(7f), accentPaint)
                    textPaint.textSize = d(11f)
                    textPaint.color = Color.WHITE
                    canvas.drawText(act.title.take(14), bounds.left + pad + d(20f), cy + d(4f), textPaint)
                    drawDotEqualizer(canvas, bounds.right - pad - d(18f), cy, 4)
                }
                IslandActivityType.TIMER -> {
                    canvas.drawCircle(bounds.left + pad + d(6f), cy, d(6f), accentPaint)
                    numPaint.textSize = d(13f)
                    numPaint.color = Color.WHITE
                    canvas.drawText(act.elapsedText.ifEmpty { "00:00" }, bounds.right - pad - d(46f), cy + d(5f), numPaint)
                }
                IslandActivityType.RECORDING, IslandActivityType.CAPTURE -> {
                    canvas.drawCircle(bounds.left + pad + d(5f), cy, d(4.5f), redPaint)
                    numPaint.textSize = d(11f)
                    numPaint.color = 0xFFD71921.toInt()
                    canvas.drawText("REC", bounds.left + pad + d(15f), cy + d(4f), numPaint)
                    numPaint.color = Color.WHITE
                    canvas.drawText(act.elapsedText.ifEmpty { "00:00" }, bounds.right - pad - d(42f), cy + d(4f), numPaint)
                }
                IslandActivityType.CHARGING -> {
                    textPaint.textSize = d(11f)
                    textPaint.color = Color.WHITE
                    canvas.drawText("Charging", bounds.left + pad, cy + d(4f), textPaint)
                    numPaint.textSize = d(12f)
                    numPaint.color = 0xFF7BE382.toInt()
                    canvas.drawText("${act.batteryPct}%", bounds.right - pad - d(32f), cy + d(4f), numPaint)
                }
                IslandActivityType.NAVIGATION -> {
                    textPaint.textSize = d(13f)
                    textPaint.color = accentPaint.color
                    canvas.drawText(act.navArrow, bounds.left + pad, cy + d(4f), textPaint)
                    textPaint.textSize = d(11f)
                    textPaint.color = Color.WHITE
                    canvas.drawText(act.subtitle.take(14), bounds.left + pad + d(18f), cy + d(4f), textPaint)
                }
                else -> {
                    canvas.drawCircle(bounds.left + pad + d(4f), cy, d(4f), accentPaint)
                    textPaint.textSize = d(11f)
                    textPaint.color = Color.WHITE
                    canvas.drawText(act.title.take(16), bounds.left + pad + d(14f), cy + d(4f), textPaint)
                }
            }
        }

        private fun drawMiniBubble(canvas: Canvas, act: IslandActivity, bounds: RectF) {
            dotPaint.color = if (act.type == IslandActivityType.RECORDING || act.type == IslandActivityType.CAPTURE) {
                0xFFD71921.toInt()
            } else accentPaint.color
            canvas.drawCircle(bounds.centerX(), bounds.centerY(), d(5f), dotPaint)
        }

        private fun drawExpandedActivity(canvas: Canvas, act: IslandActivity, bounds: RectF) {
            val pad = d(18f)
            textPaint.textSize = d(14f)
            textPaint.color = Color.WHITE
            canvas.drawText(act.title.take(24), bounds.left + pad, bounds.top + d(30f), textPaint)
            textPaint.textSize = d(12f)
            textPaint.color = 0xAAFFFFFF.toInt()
            canvas.drawText(act.subtitle.take(30), bounds.left + pad, bounds.top + d(49f), textPaint)

            if (act.type == IslandActivityType.MUSIC) {
                // Progress bar
                val barTop = bounds.top + d(64f)
                val barLeft = bounds.left + pad
                val barRight = bounds.right - pad
                canvas.drawRoundRect(barLeft, barTop, barRight, barTop + d(3f), d(2f), d(2f), mutedPaint)
                val fillW = (barRight - barLeft) * act.progress.coerceIn(0.05f, 1f)
                canvas.drawRoundRect(barLeft, barTop, barLeft + fillW, barTop + d(3f), d(2f), d(2f), accentPaint)
                // Controls text row
                textPaint.textSize = d(13f)
                textPaint.color = Color.WHITE
                canvas.drawText("⏮", bounds.left + width * 0.18f, bounds.bottom - d(16f), textPaint)
                canvas.drawText(if (act.isPlaying) "⏸" else "▶", bounds.left + width * 0.48f, bounds.bottom - d(16f), textPaint)
                canvas.drawText("⏭", bounds.left + width * 0.78f, bounds.bottom - d(16f), textPaint)
            } else if (act.type == IslandActivityType.CALL) {
                val pillH = d(30f)
                val top = bounds.bottom - pillH - d(14f)
                declineRect.set(bounds.left + pad, top, bounds.centerX() - d(6f), top + pillH)
                answerRect.set(bounds.centerX() + d(6f), top, bounds.right - pad, top + pillH)
                canvas.drawRoundRect(declineRect, pillH / 2f, pillH / 2f, redPaint)
                canvas.drawRoundRect(answerRect, pillH / 2f, pillH / 2f, greenPaint)
                textPaint.textSize = d(11f)
                textPaint.color = Color.WHITE
                canvas.drawText("Decline", declineRect.centerX() - d(20f), declineRect.centerY() + d(4f), textPaint)
                canvas.drawText("Answer", answerRect.centerX() - d(20f), answerRect.centerY() + d(4f), textPaint)
            } else if (act.elapsedText.isNotEmpty() || act.batteryPct > 0) {
                numPaint.textSize = d(20f)
                numPaint.color = if (act.type == IslandActivityType.CHARGING) 0xFF7BE382.toInt() else accentPaint.color
                val big = if (act.batteryPct > 0) "${act.batteryPct}%" else act.elapsedText
                canvas.drawText(big, bounds.left + pad, bounds.bottom - d(20f), numPaint)
            }
        }

        private fun drawDotEqualizer(canvas: Canvas, startX: Float, centerY: Float, bars: Int) {
            val dotR = d(1.6f)
            val gap = d(4.5f)
            for (i in 0 until bars) {
                val amp = (abs(sin(eqPhase + i * 0.9f)) * 2.5f).toInt().coerceIn(0, 2)
                val x = startX + i * gap
                for (row in -amp..amp) {
                    canvas.drawCircle(x, centerY + row * d(3.6f), dotR, accentPaint)
                }
            }
        }
    }

    companion object {
        private const val TAG = "DynamicIsland"
        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()
    }
}
