package com.example.data

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

enum class IslandActivityType(val label: String) {
    MUSIC("Music"),
    TIMER("Timer / Stopwatch"),
    CALL("Incoming Call"),
    CHARGING("Charging"),
    NAVIGATION("Navigation"),
    RECORDING("Recording"),
    CAPTURE("Voice Note"),
    NOTIFICATION("Notifications")
}

enum class IslandSnapPosition(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}

@Immutable
data class IslandActivity(
    val id: String,
    val type: IslandActivityType,
    val packageName: String? = null,
    val title: String,
    val subtitle: String = "",
    val progress: Float = 0f,
    val elapsedText: String = "",
    val isPlaying: Boolean = false,
    val batteryPct: Int = 0,
    val isCharging: Boolean = false,
    val navArrow: String = "↑",
    val iconBitmap: Bitmap? = null,
    val artBitmap: Bitmap? = null,
    val notificationKey: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Immutable
data class DynamicIslandSettings(
    val enabled: Boolean = false,
    val showMusic: Boolean = true,
    val showTimer: Boolean = true,
    val showCall: Boolean = true,
    val showCharging: Boolean = true,
    val showNavigation: Boolean = true,
    val showRecording: Boolean = true,
    val showNotifications: Boolean = true,
    val allowedNotificationPackages: Set<String> = emptySet(),
    val pillWidthDp: Int = 180,
    val pillHeightDp: Int = 36,
    val verticalOffsetDp: Int = 10,
    val animationSpeed: Float = 1.0f,
    val hideOnFullscreen: Boolean = true,
    val snapPosition: IslandSnapPosition = IslandSnapPosition.CENTER
) {
    fun toJson(): String = JSONObject().apply {
        put("enabled", enabled)
        put("showMusic", showMusic)
        put("showTimer", showTimer)
        put("showCall", showCall)
        put("showCharging", showCharging)
        put("showNavigation", showNavigation)
        put("showRecording", showRecording)
        put("showNotifications", showNotifications)
        put("allowedNotificationPackages", JSONArray(allowedNotificationPackages.toList()))
        put("pillWidthDp", pillWidthDp)
        put("pillHeightDp", pillHeightDp)
        put("verticalOffsetDp", verticalOffsetDp)
        put("animationSpeed", animationSpeed.toDouble())
        put("hideOnFullscreen", hideOnFullscreen)
        put("snapPosition", snapPosition.name)
    }.toString()

    companion object {
        fun fromJson(raw: String?): DynamicIslandSettings {
            if (raw.isNullOrBlank()) return DynamicIslandSettings()
            return runCatching {
                val o = JSONObject(raw)
                val arr = o.optJSONArray("allowedNotificationPackages")
                val pkgs = buildSet {
                    if (arr != null) {
                        for (i in 0 until arr.length()) {
                            val s = arr.optString(i)
                            if (s.isNotBlank()) add(s)
                        }
                    }
                }
                val snap = runCatching {
                    IslandSnapPosition.valueOf(o.optString("snapPosition", IslandSnapPosition.CENTER.name))
                }.getOrDefault(IslandSnapPosition.CENTER)
                DynamicIslandSettings(
                    enabled = o.optBoolean("enabled", false),
                    showMusic = o.optBoolean("showMusic", true),
                    showTimer = o.optBoolean("showTimer", true),
                    showCall = o.optBoolean("showCall", true),
                    showCharging = o.optBoolean("showCharging", true),
                    showNavigation = o.optBoolean("showNavigation", true),
                    showRecording = o.optBoolean("showRecording", true),
                    showNotifications = o.optBoolean("showNotifications", true),
                    allowedNotificationPackages = pkgs,
                    pillWidthDp = o.optInt("pillWidthDp", 180).coerceIn(110, 260),
                    pillHeightDp = o.optInt("pillHeightDp", 36).coerceIn(28, 48),
                    verticalOffsetDp = o.optInt("verticalOffsetDp", 10).coerceIn(-8, 60),
                    animationSpeed = o.optDouble("animationSpeed", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                    hideOnFullscreen = o.optBoolean("hideOnFullscreen", true),
                    snapPosition = snap
                )
            }.getOrDefault(DynamicIslandSettings())
        }
    }
}

@Immutable
data class DynamicIslandState(
    val activities: List<IslandActivity> = emptyList(),
    val expanded: Boolean = false,
    val previewActivity: IslandActivity? = null
) {
    val visibleActivities: List<IslandActivity>
        get() = if (previewActivity != null) listOf(previewActivity) else activities
}
