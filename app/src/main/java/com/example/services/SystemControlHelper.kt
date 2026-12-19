package com.example.services

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.bluetooth.BluetoothManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Log

/** Real device controls for the Control Panel overlay and Battery widget. Zero toasts (Log.d only). */
object SystemControlHelper {
    private const val TAG = "LaunchSystemControl"

    fun setTorch(context: Context, enable: Boolean): Boolean {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
            val cameraId = cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return false
            cm.setTorchMode(cameraId, enable)
            true
        } catch (e: SecurityException) {
            Log.d(TAG, "setTorch denied: ${e.message}")
            false
        } catch (e: Exception) {
            Log.d(TAG, "setTorch failed: ${e.message}")
            false
        }
    }

    fun readBrightnessOrNull(context: Context): Float? = runCatching {
        val raw = Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        (raw / 255f).coerceIn(0f, 1f)
    }.getOrNull()

    fun getBrightnessFraction(context: Context): Float = readBrightnessOrNull(context) ?: 0.5f

    fun setBrightnessFraction(context: Context, fraction: Float): Boolean {
        if (!PermissionHelper.hasWriteSettings(context)) return false
        return try {
            val value = (fraction.coerceIn(0.05f, 1f) * 255f).toInt()
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, value)
            true
        } catch (e: SecurityException) {
            Log.d(TAG, "setBrightness denied: ${e.message}")
            false
        } catch (e: Exception) {
            Log.d(TAG, "setBrightness failed: ${e.message}")
            false
        }
    }

    fun readVolumeOrNull(context: Context): Float? = runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return null
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (max <= 0) return null
        (am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max).coerceIn(0f, 1f)
    }.getOrNull()

    fun getVolumeFraction(context: Context): Float = readVolumeOrNull(context) ?: 0.5f

    fun setVolumeFraction(context: Context, fraction: Float) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            val next = (fraction.coerceIn(0f, 1f) * max).toInt()
            am.setStreamVolume(AudioManager.STREAM_MUSIC, next, 0)
        } catch (e: SecurityException) {
            Log.d(TAG, "setVolume denied: ${e.message}")
        } catch (e: Exception) {
            Log.d(TAG, "setVolume failed: ${e.message}")
        }
    }

    fun readDndEnabledOrNull(context: Context): Boolean? = runCatching {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return null
        nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    }.getOrNull()

    fun isDndEnabled(context: Context): Boolean = readDndEnabledOrNull(context) == true

    fun toggleDnd(context: Context): Boolean {
        if (!PermissionHelper.hasDndPolicy(context)) {
            PermissionHelper.openPermissionSettings(context, com.example.data.PermissionKind.DND_POLICY)
            return false
        }
        return try {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
            val enable = nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
            nm.setInterruptionFilter(
                if (enable) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                else NotificationManager.INTERRUPTION_FILTER_ALL
            )
            true
        } catch (e: SecurityException) {
            Log.d(TAG, "toggleDnd denied: ${e.message}")
            false
        } catch (e: Exception) {
            Log.d(TAG, "toggleDnd failed: ${e.message}")
            false
        }
    }

    fun readAutoRotateOrNull(context: Context): Boolean? = runCatching {
        Settings.System.getInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION) == 1
    }.getOrNull()

    fun isAutoRotateOn(context: Context): Boolean = readAutoRotateOrNull(context) == true

    fun readAirplaneModeOrNull(context: Context): Boolean? = runCatching {
        Settings.Global.getInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON) != 0
    }.getOrNull()

    fun isAirplaneModeOn(context: Context): Boolean = readAirplaneModeOrNull(context) == true

    fun readBatterySaverOrNull(context: Context): Boolean? = runCatching {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return null
        pm.isPowerSaveMode
    }.getOrNull()

    fun isBatterySaverOn(context: Context): Boolean = readBatterySaverOrNull(context) == true

    fun toggleRotationLock(context: Context): Boolean {
        if (!PermissionHelper.hasWriteSettings(context)) {
            PermissionHelper.openPermissionSettings(context, com.example.data.PermissionKind.WRITE_SETTINGS)
            return false
        }
        val current = readAutoRotateOrNull(context) ?: true
        val next = if (current) 0 else 1
        return try {
            Settings.System.putInt(context.contentResolver, Settings.System.ACCELEROMETER_ROTATION, next)
            true
        } catch (e: SecurityException) {
            Log.d(TAG, "toggleRotationLock denied: ${e.message}")
            false
        } catch (e: Exception) {
            Log.d(TAG, "toggleRotationLock failed: ${e.message}")
            false
        }
    }

    fun getBatteryInfo(context: Context): Pair<Int, Boolean> {
        val intent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val (pct, charging) = LiveSystemStateMonitor.parseBatteryIntent(intent)
        return (pct ?: 0) to (charging == true)
    }

    fun readRingerModeOrNull(context: Context): Int? = runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return null
        am.ringerMode
    }.getOrNull()

    fun getRingerMode(context: Context): Int = readRingerModeOrNull(context) ?: AudioManager.RINGER_MODE_NORMAL

    fun isRingerMuted(context: Context): Boolean = getRingerMode(context) != AudioManager.RINGER_MODE_NORMAL

    fun getRingerLabel(context: Context): String = when (readRingerModeOrNull(context)) {
        AudioManager.RINGER_MODE_SILENT -> "Silent"
        AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
        AudioManager.RINGER_MODE_NORMAL -> "Ring"
        else -> "—"
    }

    fun cycleRingerMode(context: Context): Boolean {
        if (!PermissionHelper.hasDndPolicy(context)) {
            PermissionHelper.openPermissionSettings(context, com.example.data.PermissionKind.DND_POLICY)
            return false
        }
        return try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
            val next = when (am.ringerMode) {
                AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
                else -> AudioManager.RINGER_MODE_NORMAL
            }
            am.ringerMode = next
            true
        } catch (e: SecurityException) {
            Log.d(TAG, "cycleRingerMode denied: ${e.message}")
            false
        } catch (e: Exception) {
            Log.d(TAG, "cycleRingerMode failed: ${e.message}")
            false
        }
    }

    /**
     * Optional one-tap direct toggle (requires WRITE_SECURE_SETTINGS granted via ADB/Shizuku).
     * Checks permission first; returns false cleanly so the caller can fall back to Settings.Panel.
     */
    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    fun tryDirectToggle(context: Context, target: String, current: LiveSystemState): Boolean {
        if (!PermissionHelper.hasWriteSecureSettings(context)) {
            Log.d(TAG, "tryDirectToggle($target): WRITE_SECURE_SETTINGS not granted")
            return false
        }
        return try {
            when (target) {
                "airplane" -> {
                    val next = if (current.airplaneModeOn == true) 0 else 1
                    val ok = Settings.Global.putInt(context.contentResolver, Settings.Global.AIRPLANE_MODE_ON, next)
                    // Broadcast requires system permission on modern Android; catch cleanly if blocked.
                    runCatching {
                        context.sendBroadcast(
                            Intent(Intent.ACTION_AIRPLANE_MODE_CHANGED).putExtra("state", next == 1)
                        )
                    }.onFailure { Log.d(TAG, "airplane broadcast blocked: ${it.message}") }
                    ok
                }
                "data" -> {
                    val next = if (current.mobileDataEnabled == true) 0 else 1
                    Settings.Global.putInt(context.contentResolver, "mobile_data", next)
                }
                "wifi" -> {
                    val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                        ?: return false
                    val next = current.wifiConnected.not() && (current.wifiEnabled != true)
                    wm.setWifiEnabled(next)
                }
                "bluetooth" -> {
                    if (!PermissionHelper.hasBluetooth(context)) return false
                    val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                        ?: return false
                    val adapter = bm.adapter ?: return false
                    if (adapter.isEnabled) adapter.disable() else adapter.enable()
                }
                else -> false
            }
        } catch (e: SecurityException) {
            Log.d(TAG, "tryDirectToggle($target) SecurityException: ${e.message}")
            false
        } catch (e: Exception) {
            Log.d(TAG, "tryDirectToggle($target) failed: ${e.message}")
            false
        }
    }

    private fun startFirstWorking(context: Context, candidates: List<Intent>): Boolean {
        for (raw in candidates) {
            val intent = raw.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return true
            } catch (e: ActivityNotFoundException) {
                Log.d(TAG, "Activity not found for ${intent.action}: ${e.message}")
            } catch (e: SecurityException) {
                Log.d(TAG, "SecurityException for ${intent.action}: ${e.message}")
            } catch (e: Exception) {
                Log.d(TAG, "Failed launching ${intent.action}: ${e.message}")
            }
        }
        return false
    }

    /**
     * Opens the bottom-sheet Settings.Panel over the current app where Android provides one,
     * falling back cleanly to the matching full Settings page. Zero toasts.
     */
    fun openSystemPanel(context: Context, target: String) {
        val candidates: List<Intent> = when (target) {
            "wifi", "data" -> buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY))
                }
                add(Intent(if (target == "wifi") Settings.ACTION_WIFI_SETTINGS else Settings.ACTION_DATA_ROAMING_SETTINGS))
                add(Intent(Settings.ACTION_SETTINGS))
            }
            "bluetooth" -> listOf(
                Intent(Settings.ACTION_BLUETOOTH_SETTINGS),
                Intent(Settings.ACTION_SETTINGS)
            )
            "airplane" -> buildList {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    // Android SDK does not define Settings.Panel.ACTION_WIRELESS; try it safely then fall back.
                    add(Intent("android.settings.panel.action.WIRELESS"))
                }
                add(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS))
                add(Intent(Settings.ACTION_WIRELESS_SETTINGS))
                add(Intent(Settings.ACTION_SETTINGS))
            }
            "location" -> listOf(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "battery_saver" -> listOf(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "hyperos_autostart" -> listOf(
                Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT),
                Intent(Settings.ACTION_SETTINGS)
            )
            "hyperos_popup" -> listOf(
                Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                    setClassName("com.miui.securitycenter", "com.miui.permcenter.permissions.PermissionsEditorActivity")
                    putExtra("extra_pkgname", context.packageName)
                },
                Intent("miui.intent.action.APP_PERM_EDITOR").apply {
                    putExtra("extra_pkgname", context.packageName)
                },
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            )
            "battery_unrestricted" -> listOf(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                },
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            )
            "system_navigation" -> listOf(
                Intent("com.android.settings.SEARCH_RESULT_TRAMPOLINE").putExtra("query", "navigation"),
                Intent("android.settings.GESTURE_SETTINGS"),
                Intent(Settings.ACTION_DISPLAY_SETTINGS),
                Intent(Settings.ACTION_SETTINGS)
            )
            else -> listOf(Intent(Settings.ACTION_SETTINGS))
        }
        startFirstWorking(context, candidates)
    }

    /** Opens the full system Settings page for a tile (used on long-press). */
    fun openFullSettings(context: Context, target: String) {
        val candidates: List<Intent> = when (target) {
            "wifi" -> listOf(Intent(Settings.ACTION_WIFI_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "bluetooth" -> listOf(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "data" -> listOf(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS), Intent(Settings.ACTION_WIRELESS_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "airplane" -> listOf(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS), Intent(Settings.ACTION_WIRELESS_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "dnd" -> listOf(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS), Intent(Settings.ACTION_SOUND_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "rotation", "brightness", "dark" -> listOf(Intent(Settings.ACTION_DISPLAY_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "volume", "sound" -> listOf(Intent(Settings.ACTION_SOUND_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "battery_saver" -> listOf(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "location" -> listOf(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), Intent(Settings.ACTION_SETTINGS))
            "torch" -> listOf(Intent(Settings.ACTION_SETTINGS))
            else -> listOf(Intent(Settings.ACTION_SETTINGS))
        }
        startFirstWorking(context, candidates)
    }

    fun openWebSearch(context: Context, query: String) {
        val url = "https://www.google.com/search?q=${Uri.encode(query)}"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure { Log.d(TAG, "openWebSearch failed: ${it.message}") }
    }

    fun dialContact(context: Context, phoneNumber: String) {
        runCatching {
            context.startActivity(
                Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure { Log.d(TAG, "dialContact failed: ${it.message}") }
    }
}
