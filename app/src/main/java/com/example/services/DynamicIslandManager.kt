package com.example.services

import android.app.ForegroundServiceStartNotAllowedException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.util.Log
import com.example.LaunchServiceGuard
import com.example.data.DynamicIslandSettings
import com.example.data.DynamicIslandState
import com.example.data.IslandActivity
import com.example.data.IslandActivityType
import com.example.data.IslandSnapPosition
import com.example.data.MediaTrackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap

/**
 * Central reactive hub for Dynamic Island live activities across
 * NotificationListenerService, system broadcasts, Capture, and the overlay window.
 */
object DynamicIslandManager {

    private val _settings = MutableStateFlow(DynamicIslandSettings())
    val settings: StateFlow<DynamicIslandSettings> = _settings.asStateFlow()

    private val _state = MutableStateFlow(DynamicIslandState())
    val state: StateFlow<DynamicIslandState> = _state.asStateFlow()

    private val _accentColor = MutableStateFlow(0xFFD71921.toInt())
    val accentColor: StateFlow<Int> = _accentColor.asStateFlow()

    private val activeMap = linkedMapOf<String, IslandActivity>()
    private val dismissedIds = ConcurrentHashMap.newKeySet<String>()
    private var previewIndex = -1

    fun updateAccentColor(argb: Int) {
        _accentColor.value = argb
    }

    fun applySettings(context: Context, next: DynamicIslandSettings) {
        val prev = _settings.value
        val allowed = LaunchServiceGuard.isDynamicIslandArmed() && PermissionHelper.hasOverlayPermission(context)
        val safeNext = if (next.enabled && !allowed) {
            next.copy(enabled = false)
        } else {
            next
        }
        _settings.value = safeNext
        rebuildVisibleList()
        if (safeNext.enabled && allowed) {
            startOverlayService(context)
        } else if (prev.enabled || !safeNext.enabled) {
            stopOverlayService(context)
        }
    }

    fun setSnapPosition(position: IslandSnapPosition, onPersist: ((IslandSnapPosition) -> Unit)? = null) {
        _settings.update { it.copy(snapPosition = position) }
        onPersist?.invoke(position)
    }

    fun syncOverlayService(context: Context) {
        val s = _settings.value
        if (s.enabled && LaunchServiceGuard.isDynamicIslandArmed() && PermissionHelper.hasOverlayPermission(context)) {
            startOverlayService(context)
        } else {
            stopOverlayService(context)
        }
    }

    private fun startOverlayService(context: Context) {
        try {
            val intent = Intent(context, DynamicIslandOverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                Log.w("DynamicIsland", "FGS start blocked in background: ${e.message}")
            } else if (e is SecurityException) {
                Log.w("DynamicIsland", "FGS start denied: ${e.message}")
            } else {
                Log.w("DynamicIsland", "Failed starting DynamicIslandOverlayService: ${e.message}")
            }
        }
    }

    private fun stopOverlayService(context: Context) {
        runCatching {
            context.stopService(Intent(context, DynamicIslandOverlayService::class.java))
        }
    }

    fun upsertActivity(activity: IslandActivity) {
        if (activity.id in dismissedIds && activity.type != IslandActivityType.CHARGING) return
        val s = _settings.value
        val allowed = when (activity.type) {
            IslandActivityType.MUSIC -> s.showMusic
            IslandActivityType.TIMER -> s.showTimer
            IslandActivityType.CALL -> s.showCall
            IslandActivityType.CHARGING -> s.showCharging
            IslandActivityType.NAVIGATION -> s.showNavigation
            IslandActivityType.RECORDING, IslandActivityType.CAPTURE -> s.showRecording
            IslandActivityType.NOTIFICATION -> {
                s.showNotifications && (
                    s.allowedNotificationPackages.isEmpty() ||
                        (activity.packageName != null && activity.packageName in s.allowedNotificationPackages)
                    )
            }
        }
        if (!allowed) {
            removeActivity(activity.id)
            return
        }
        synchronized(activeMap) {
            activeMap[activity.id] = activity
        }
        rebuildVisibleList()
    }

    fun removeActivity(id: String) {
        val removed = synchronized(activeMap) { activeMap.remove(id) != null }
        if (removed) rebuildVisibleList()
    }

    fun updateMedia(media: MediaTrackState) {
        if (!media.hasActiveSession || !media.isPlaying) {
            removeActivity("live_music")
            return
        }
        val progress = if (media.durationMs > 0L) {
            (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
        } else 0f
        upsertActivity(
            IslandActivity(
                id = "live_music",
                type = IslandActivityType.MUSIC,
                packageName = media.packageName,
                title = media.title,
                subtitle = media.artist,
                progress = progress,
                isPlaying = media.isPlaying,
                artBitmap = media.artBitmap
            )
        )
    }

    fun updateCharging(pct: Int, isCharging: Boolean) {
        if (!isCharging) {
            removeActivity("live_charging")
            return
        }
        upsertActivity(
            IslandActivity(
                id = "live_charging",
                type = IslandActivityType.CHARGING,
                title = "Charging",
                subtitle = "$pct%",
                batteryPct = pct,
                isCharging = true,
                progress = (pct / 100f).coerceIn(0f, 1f)
            )
        )
    }

    fun updateStopwatch(running: Boolean, elapsedMs: Long) {
        if (!running) {
            removeActivity("live_stopwatch")
            return
        }
        val secs = (elapsedMs / 1000L) % 60L
        val mins = (elapsedMs / 60_000L)
        val text = "%02d:%02d".format(mins, secs)
        upsertActivity(
            IslandActivity(
                id = "live_stopwatch",
                type = IslandActivityType.TIMER,
                title = "Stopwatch",
                subtitle = text,
                elapsedText = text,
                progress = (secs / 60f)
            )
        )
    }

    fun updateCaptureRecording(recording: Boolean, elapsedText: String = "00:00", isVoiceNote: Boolean = true) {
        val id = if (isVoiceNote) "live_capture" else "live_recording"
        if (!recording) {
            removeActivity(id)
            return
        }
        upsertActivity(
            IslandActivity(
                id = id,
                type = if (isVoiceNote) IslandActivityType.CAPTURE else IslandActivityType.RECORDING,
                title = if (isVoiceNote) "Voice note" else "Recording",
                subtitle = "REC",
                elapsedText = elapsedText
            )
        )
    }

    fun updateNotificationActivity(
        key: String,
        packageName: String,
        appLabel: String,
        title: String,
        text: String,
        iconBitmap: Bitmap? = null,
        isCall: Boolean = false,
        isNav: Boolean = false,
        isRecording: Boolean = false,
        isTimer: Boolean = false
    ) {
        val type = when {
            isCall -> IslandActivityType.CALL
            isNav -> IslandActivityType.NAVIGATION
            isRecording -> IslandActivityType.RECORDING
            isTimer -> IslandActivityType.TIMER
            else -> IslandActivityType.NOTIFICATION
        }
        val id = "notif_${type.name}_${key.hashCode()}"
        val arrow = when {
            text.contains("left", ignoreCase = true) -> "↰"
            text.contains("right", ignoreCase = true) -> "↱"
            text.contains("u-turn", ignoreCase = true) -> "↶"
            else -> "↑"
        }
        upsertActivity(
            IslandActivity(
                id = id,
                type = type,
                packageName = packageName,
                title = title.ifBlank { appLabel },
                subtitle = text.ifBlank { appLabel },
                elapsedText = if (isTimer || isRecording) text.take(10) else "",
                navArrow = arrow,
                iconBitmap = iconBitmap,
                notificationKey = key
            )
        )
    }

    fun removeByNotificationKey(key: String) {
        val toRemove = synchronized(activeMap) {
            activeMap.values.filter { it.notificationKey == key }.map { it.id }
        }
        toRemove.forEach { id ->
            synchronized(activeMap) { activeMap.remove(id) }
            dismissedIds.remove(id)
        }
        if (toRemove.isNotEmpty()) rebuildVisibleList()
    }

    fun dismissCurrent() {
        val current = _state.value
        if (current.previewActivity != null) {
            _state.update { it.copy(previewActivity = null, expanded = false) }
            return
        }
        val head = current.activities.firstOrNull() ?: return
        dismissedIds.add(head.id)
        synchronized(activeMap) { activeMap.remove(head.id) }
        rebuildVisibleList()
        _state.update { it.copy(expanded = false) }
    }

    fun toggleExpanded() {
        _state.update { it.copy(expanded = !it.expanded) }
    }

    fun setExpanded(expanded: Boolean) {
        _state.update { it.copy(expanded = expanded) }
    }

    fun clearPreview() {
        previewIndex = -1
        _state.update { it.copy(previewActivity = null, expanded = false) }
    }

    /** Cycles through all activity types so the user can test the Dynamic Island immediately. */
    fun cyclePreview(): IslandActivity {
        val samples = listOf(
            IslandActivity("pv_music", IslandActivityType.MUSIC, title = "Midnight Signal", subtitle = "Nothing Audio", progress = 0.42f, isPlaying = true),
            IslandActivity("pv_timer", IslandActivityType.TIMER, title = "Timer", subtitle = "04:19", elapsedText = "04:19", progress = 0.65f),
            IslandActivity("pv_call", IslandActivityType.CALL, title = "Incoming call", subtitle = "Aarav K."),
            IslandActivity("pv_charge", IslandActivityType.CHARGING, title = "Charging", subtitle = "84%", batteryPct = 84, isCharging = true, progress = 0.84f),
            IslandActivity("pv_nav", IslandActivityType.NAVIGATION, title = "Turn left", subtitle = "240 m · MG Road", navArrow = "↰"),
            IslandActivity("pv_rec", IslandActivityType.RECORDING, title = "Recording", subtitle = "REC", elapsedText = "01:12"),
            IslandActivity("pv_cap", IslandActivityType.CAPTURE, title = "Voice note", subtitle = "REC", elapsedText = "00:28"),
            IslandActivity("pv_notif", IslandActivityType.NOTIFICATION, title = "Messages", subtitle = "Riya: On my way")
        )
        previewIndex = (previewIndex + 1) % samples.size
        val picked = samples[previewIndex]
        _state.update { it.copy(previewActivity = picked, expanded = false) }
        return picked
    }

    private fun rebuildVisibleList() {
        val priority = mapOf(
            IslandActivityType.CALL to 100,
            IslandActivityType.CHARGING to 90,
            IslandActivityType.NAVIGATION to 85,
            IslandActivityType.RECORDING to 80,
            IslandActivityType.CAPTURE to 78,
            IslandActivityType.TIMER to 70,
            IslandActivityType.MUSIC to 60,
            IslandActivityType.NOTIFICATION to 50
        )
        val sorted = synchronized(activeMap) {
            activeMap.values.sortedWith(
                compareByDescending<IslandActivity> { priority[it.type] ?: 0 }
                    .thenByDescending { it.timestamp }
            )
        }
        _state.update { it.copy(activities = sorted) }
    }
}
