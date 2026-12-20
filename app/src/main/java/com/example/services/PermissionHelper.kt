package com.example.services

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Process
import android.provider.Settings
import android.text.TextUtils
import androidx.core.content.ContextCompat
import com.example.data.PermissionKind
import com.example.data.PermissionStatus

object PermissionHelper {

    fun isDefaultHome(context: Context): Boolean = runCatching {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolveInfo = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        resolveInfo?.activityInfo?.packageName == context.packageName
    }.getOrDefault(false)

    fun hasAccessibility(context: Context): Boolean {
        if (LaunchAccessibilityService.isAvailable()) return true
        val expected = "${context.packageName}/${LaunchAccessibilityService::class.java.name}"
        val setting = runCatching {
            Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        }.getOrNull() ?: return false
        return TextUtils.SimpleStringSplitter(':').apply { setString(setting) }.any {
            it.equals(expected, ignoreCase = true)
        }
    }

    fun hasNotificationAccess(context: Context): Boolean {
        val flat = runCatching {
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        }.getOrNull() ?: return false
        return flat.contains(context.packageName)
    }

    fun hasWriteSettings(context: Context): Boolean =
        runCatching { Settings.System.canWrite(context) }.getOrDefault(false)

    fun hasDndPolicy(context: Context): Boolean = runCatching {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        nm.isNotificationPolicyAccessGranted
    }.getOrDefault(false)

    fun hasUsageAccess(context: Context): Boolean {
        return runCatching {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        }.getOrDefault(false)
    }

    fun hasContacts(context: Context): Boolean = runCatching {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun hasLocation(context: Context): Boolean = runCatching {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun hasMicrophone(context: Context): Boolean = runCatching {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun hasBluetooth(context: Context): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        runCatching {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    } else {
        true
    }

    fun hasOverlayPermission(context: Context): Boolean =
        runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)

    fun hasWriteSecureSettings(context: Context): Boolean = runCatching {
        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun hasReadPhoneState(context: Context): Boolean = runCatching {
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_PHONE_STATE) ==
            PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun hasWifiState(context: Context): Boolean = runCatching {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_WIFI_STATE) ==
            PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false)

    fun checkAll(context: Context): List<PermissionStatus> = listOf(
        PermissionStatus(PermissionKind.DEFAULT_HOME, isDefaultHome(context)),
        PermissionStatus(PermissionKind.NOTIFICATION_ACCESS, hasNotificationAccess(context)),
        PermissionStatus(PermissionKind.WRITE_SETTINGS, hasWriteSettings(context)),
        PermissionStatus(PermissionKind.DND_POLICY, hasDndPolicy(context)),
        PermissionStatus(PermissionKind.USAGE_ACCESS, hasUsageAccess(context)),
        PermissionStatus(PermissionKind.BLUETOOTH, hasBluetooth(context)),
        PermissionStatus(PermissionKind.MICROPHONE, hasMicrophone(context)),
        PermissionStatus(PermissionKind.CONTACTS, hasContacts(context)),
        PermissionStatus(PermissionKind.LOCATION, hasLocation(context)),
        PermissionStatus(PermissionKind.ACCESSIBILITY, hasAccessibility(context)),
        PermissionStatus(PermissionKind.OVERLAY, hasOverlayPermission(context)),
        PermissionStatus(PermissionKind.CALENDAR, CalendarHelper.hasReadCalendar(context))
    )

    fun openPermissionSettings(context: Context, kind: PermissionKind) {
        val intent = when (kind) {
            PermissionKind.DEFAULT_HOME -> Intent(Settings.ACTION_HOME_SETTINGS)
            PermissionKind.ACCESSIBILITY -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            PermissionKind.NOTIFICATION_ACCESS -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            PermissionKind.WRITE_SETTINGS -> Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            PermissionKind.DND_POLICY -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
            PermissionKind.USAGE_ACCESS -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
            PermissionKind.OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            PermissionKind.CONTACTS, PermissionKind.LOCATION, PermissionKind.MICROPHONE, PermissionKind.BLUETOOTH, PermissionKind.CALENDAR ->
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    /**
     * Strictly gated to when the user explicitly selects "System notifications" in Settings
     * or manually taps "System shade". Never invoked by default Launch Control Panel gestures.
     */
    @SuppressLint("WrongConstant")
    fun expandNotificationShade(context: Context, userExplicitlyRequested: Boolean = false): Boolean {
        if (!userExplicitlyRequested) return false
        return runCatching {
            val statusBarService = context.getSystemService("statusbar") ?: return false
            val clazz = Class.forName("android.app.StatusBarManager")
            val method = clazz.getMethod("expandNotificationsPanel")
            method.invoke(statusBarService)
            true
        }.getOrDefault(false)
    }
}
