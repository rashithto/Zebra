package com.example.services

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.LaunchServiceGuard
import com.example.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

data class TimerLimitHit(
    val packageName: String,
    val limitMinutes: Int,
    val triggeredAtMillis: Long = System.currentTimeMillis()
)

/**
 * Coordinates active app timers, temporary "Add 5 minutes" snoozes,
 * and foreground service lifecycle strictly while timers are active.
 */
object AppTimerManager {
    private const val TAG = "AppTimerManager"
    const val EXTRA_TIMER_LIMIT_PKG = "extra_timer_limit_pkg"
    const val EXTRA_TIMER_LIMIT_MIN = "extra_timer_limit_min"

    @Volatile
    private var activeLimits: Map<String, Int> = emptyMap()

    private val snoozeUntilMs = ConcurrentHashMap<String, Long>()

    private val _limitHit = MutableStateFlow<TimerLimitHit?>(null)
    val limitHit: StateFlow<TimerLimitHit?> = _limitHit.asStateFlow()

    fun getLimits(): Map<String, Int> = activeLimits

    fun isSnoozed(packageName: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val until = snoozeUntilMs[packageName] ?: return false
        if (nowMs >= until) {
            snoozeUntilMs.remove(packageName)
            return false
        }
        return true
    }

    fun snoozeFiveMinutes(packageName: String) {
        snoozeUntilMs[packageName] = System.currentTimeMillis() + 5L * 60_000L
        if (_limitHit.value?.packageName == packageName) {
            _limitHit.value = null
        }
    }

    fun reportLimitHit(packageName: String, limitMinutes: Int) {
        _limitHit.value = TimerLimitHit(packageName, limitMinutes)
    }

    fun dismissLimitHit() {
        _limitHit.value = null
    }

    /**
     * Starts AppTimerMonitorService only when timers are enabled, at least one timer > 0 exists,
     * and Usage Access is granted. Stops it immediately otherwise.
     */
    fun syncService(context: Context, enabled: Boolean, limitsByPackage: Map<String, Int>) {
        val clean = limitsByPackage.filterValues { it > 0 }
        activeLimits = clean
        val appCtx = context.applicationContext
        val shouldRun = enabled && clean.isNotEmpty() && PermissionHelper.hasUsageAccess(appCtx)
        LaunchServiceGuard.armAppTimer(shouldRun)
        val intent = Intent(appCtx, AppTimerMonitorService::class.java)
        if (shouldRun) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    appCtx.startForegroundService(intent)
                } else {
                    appCtx.startService(intent)
                }
            }.onFailure { err ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && err is ForegroundServiceStartNotAllowedException) {
                    Log.d(TAG, "Cannot start timer monitor from background: ${err.message}")
                } else if (err is SecurityException || err is IllegalStateException) {
                    Log.d(TAG, "Timer monitor start blocked: ${err.message}")
                } else {
                    Log.d(TAG, "Timer monitor start failed: ${err.message}")
                }
            }
        } else {
            runCatching { appCtx.stopService(intent) }
        }
    }
}

/**
 * Foreground service that checks the foreground app every 1 second via UsageStatsManager
 * ONLY while the screen is ON and at least one app timer is configured.
 */
class AppTimerMonitorService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var pollJob: Job? = null
    private var screenReceiverRegistered = false

    @Volatile
    private var screenInteractive = true

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON -> {
                    screenInteractive = true
                    startPollingIfNeeded()
                }
                Intent.ACTION_SCREEN_OFF -> {
                    screenInteractive = false
                    stopPolling()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureChannel()
        val notification = buildNotification()
        val started = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(NOTIF_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIF_ID, notification)
            }
            true
        }.onFailure { err ->
            Log.d(TAG, "startForeground failed in AppTimerMonitorService: ${err.message}")
        }.getOrDefault(false)

        if (!started) {
            stopSelf()
            return
        }

        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        screenInteractive = pm?.isInteractive ?: true

        runCatching {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_SCREEN_OFF)
            }
            registerReceiver(screenReceiver, filter)
            screenReceiverRegistered = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!LaunchServiceGuard.isAppTimerArmed() || AppTimerManager.getLimits().isEmpty() || !PermissionHelper.hasUsageAccess(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        startPollingIfNeeded()
        return START_STICKY
    }

    private fun startPollingIfNeeded() {
        if (pollJob?.isActive == true || !screenInteractive) return
        pollJob = serviceScope.launch {
            while (isActive && screenInteractive) {
                val limits = AppTimerManager.getLimits()
                if (limits.isEmpty() || !PermissionHelper.hasUsageAccess(this@AppTimerMonitorService)) {
                    stopSelf()
                    break
                }
                runCatching {
                    val fgPkg = queryForegroundPackage(this@AppTimerMonitorService)
                    val limitMin = fgPkg?.let { limits[it] }
                    if (fgPkg != null && fgPkg != packageName && limitMin != null && limitMin > 0 && !AppTimerManager.isSnoozed(fgPkg)) {
                        val todayMs = AppMetaHelper.readPerAppScreenTime(this@AppTimerMonitorService, maxItems = 60)
                            .firstOrNull { it.first == fgPkg }?.second ?: 0L
                        if (todayMs >= limitMin * 60_000L) {
                            AppTimerManager.reportLimitHit(fgPkg, limitMin)
                            val launchIntent = Intent(this@AppTimerMonitorService, MainActivity::class.java).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                                putExtra(AppTimerManager.EXTRA_TIMER_LIMIT_PKG, fgPkg)
                                putExtra(AppTimerManager.EXTRA_TIMER_LIMIT_MIN, limitMin)
                            }
                            runCatching { startActivity(launchIntent) }
                        }
                    }
                }.onFailure { Log.d(TAG, "Timer poll error: ${it.message}") }
                delay(1000L)
            }
        }
    }

    private fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    private fun queryForegroundPackage(context: Context): String? {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
        val end = System.currentTimeMillis()
        val start = end - 10_000L
        val events = usm.queryEvents(start, end) ?: return null
        val event = UsageEvents.Event()
        var lastPkg: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                @Suppress("DEPRECATION") (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND)
            ) {
                lastPkg = event.packageName
            }
        }
        return lastPkg
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java) ?: return
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    "App timers",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Active only while an app usage timer is enabled"
                    setShowBadge(false)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    private fun buildNotification(): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val count = AppTimerManager.getLimits().size
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Launch app timers active")
            .setContentText("Monitoring $count timed app${if (count == 1) "" else "s"} while screen is on")
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(openIntent)
            .build()
    }

    override fun onDestroy() {
        stopPolling()
        if (screenReceiverRegistered) {
            runCatching { unregisterReceiver(screenReceiver) }
            screenReceiverRegistered = false
        }
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "AppTimerService"
        private const val CHANNEL_ID = "launch_app_timers"
        private const val NOTIF_ID = 4102
    }
}
