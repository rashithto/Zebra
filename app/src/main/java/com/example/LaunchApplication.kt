package com.example

import android.app.Application
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Process-scoped gate ensuring overlay and gesture services never auto-start
 * at process startup or after an app update. A service may only run after the
 * user explicitly enables it in Settings and grants the required permission.
 */
object LaunchServiceGuard {
  @Volatile
  private var controlPanelArmed: Boolean = false

  @Volatile
  private var dynamicIslandArmed: Boolean = false

  @Volatile
  private var navGesturesArmed: Boolean = false

  @Volatile
  private var appTimerArmed: Boolean = false

  fun isControlPanelArmed(): Boolean = controlPanelArmed
  fun isDynamicIslandArmed(): Boolean = dynamicIslandArmed
  fun isNavGesturesArmed(): Boolean = navGesturesArmed
  fun isAppTimerArmed(): Boolean = appTimerArmed

  fun armControlPanel(enabled: Boolean) {
    controlPanelArmed = enabled
  }

  fun armDynamicIsland(enabled: Boolean) {
    dynamicIslandArmed = enabled
  }

  fun armNavGestures(enabled: Boolean) {
    navGesturesArmed = enabled
  }

  fun armAppTimer(enabled: Boolean) {
    appTimerArmed = enabled
  }

  fun resetAll() {
    controlPanelArmed = false
    dynamicIslandArmed = false
    navGesturesArmed = false
    appTimerArmed = false
  }
}

object CrashLogger {
  private const val TAG = "CrashLogger"
  private const val FILE_NAME = "last_crash.txt"
  private const val PREFS_NAME = "launch_crash_guard"
  private const val KEY_STARTUP_IN_PROGRESS = "startup_in_progress"
  private const val KEY_STARTUP_CRASH_COUNT = "startup_crash_count"
  private const val KEY_LAST_VERSION_CODE = "last_seen_version_code"
  private const val KEY_NEEDS_SERVICE_RESET = "needs_service_reset"
  const val SAFE_MODE_THRESHOLD = 2

  private fun crashFile(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

  private fun prefs(context: Context) =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private fun currentVersionCode(context: Context): Long = runCatching {
    val info = context.applicationContext.packageManager.getPackageInfo(context.packageName, 0)
    PackageInfoCompat.getLongVersionCode(info)
  }.getOrDefault(-1L)

  fun onProcessStart(context: Context) {
    runCatching {
      val p = prefs(context)
      val wasInProgress = p.getBoolean(KEY_STARTUP_IN_PROGRESS, false)
      val prevCount = p.getInt(KEY_STARTUP_CRASH_COUNT, 0)
      val nextCount = if (wasInProgress) (prevCount + 1).coerceAtLeast(1) else prevCount

      val currentVer = currentVersionCode(context)
      val lastVer = p.getLong(KEY_LAST_VERSION_CODE, -1L)
      val versionChanged = currentVer != -1L && lastVer != currentVer

      val editor = p.edit()
        .putBoolean(KEY_STARTUP_IN_PROGRESS, true)
        .putInt(KEY_STARTUP_CRASH_COUNT, nextCount)
      if (versionChanged) {
        editor.putLong(KEY_LAST_VERSION_CODE, currentVer)
        editor.putBoolean(KEY_NEEDS_SERVICE_RESET, true)
      }
      editor.commit()
    }.onFailure { err ->
      Log.d(TAG, "onProcessStart failed: ${err.message}")
    }
  }

  fun recordCrash(context: Context, thread: Thread?, throwable: Throwable) {
    runCatching {
      val timestamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US).format(Date())
      val stackTrace = Log.getStackTraceString(throwable).ifBlank {
        throwable.stackTraceToString()
      }
      val report = buildString {
        appendLine("Timestamp: $timestamp")
        appendLine("Thread: ${thread?.name ?: "unknown"} (id=${thread?.id ?: -1})")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("App: ${context.packageName}")
        appendLine("Exception: ${throwable::class.java.name}: ${throwable.message ?: "(no message)"}")
        appendLine()
        append(stackTrace)
      }
      val target = crashFile(context)
      target.parentFile?.mkdirs()
      target.writeText(report)
    }.onFailure { err ->
      Log.e(TAG, "Failed to persist crash report", err)
    }

    runCatching {
      val p = prefs(context)
      if (p.getBoolean(KEY_STARTUP_IN_PROGRESS, false)) {
        val next = p.getInt(KEY_STARTUP_CRASH_COUNT, 0) + 1
        p.edit()
          .putInt(KEY_STARTUP_CRASH_COUNT, next)
          .putBoolean(KEY_STARTUP_IN_PROGRESS, false)
          .commit()
      }
    }.onFailure { err ->
      Log.d(TAG, "Failed updating startup crash count: ${err.message}")
    }
  }

  fun markStartupSucceeded(context: Context) {
    runCatching {
      prefs(context).edit()
        .putBoolean(KEY_STARTUP_IN_PROGRESS, false)
        .putInt(KEY_STARTUP_CRASH_COUNT, 0)
        .commit()
    }
  }

  fun startupCrashCount(context: Context): Int = runCatching {
    prefs(context).getInt(KEY_STARTUP_CRASH_COUNT, 0)
  }.getOrDefault(0)

  fun shouldEnterSafeMode(context: Context): Boolean =
    startupCrashCount(context) >= SAFE_MODE_THRESHOLD

  fun resetSafeMode(context: Context) {
    runCatching {
      prefs(context).edit()
        .putBoolean(KEY_STARTUP_IN_PROGRESS, false)
        .putInt(KEY_STARTUP_CRASH_COUNT, 0)
        .commit()
    }
  }

  fun needsServiceReset(context: Context): Boolean = runCatching {
    prefs(context).getBoolean(KEY_NEEDS_SERVICE_RESET, false)
  }.getOrDefault(false)

  fun clearServiceResetFlag(context: Context) {
    runCatching {
      prefs(context).edit()
        .putBoolean(KEY_NEEDS_SERVICE_RESET, false)
        .commit()
    }
  }

  fun markNeedsServiceResetForTest(context: Context) {
    runCatching {
      prefs(context).edit()
        .putBoolean(KEY_NEEDS_SERVICE_RESET, true)
        .commit()
    }
  }

  fun resetAllAppData(context: Context) {
    val appCtx = context.applicationContext
    LaunchServiceGuard.resetAll()
    runCatching {
      val files = appCtx.filesDir
      files.listFiles()?.forEach { child ->
        runCatching { child.deleteRecursively() }
      }
    }
    runCatching {
      appCtx.databaseList()?.forEach { dbName ->
        runCatching { appCtx.deleteDatabase(dbName) }
      }
    }
    runCatching {
      val prefsDir = File(appCtx.applicationInfo.dataDir, "shared_prefs")
      prefsDir.listFiles()?.forEach { file ->
        val name = file.name.removeSuffix(".xml")
        if (name != PREFS_NAME) {
          runCatching { file.delete() }
        }
      }
    }
    runCatching {
      prefs(appCtx).edit()
        .putBoolean(KEY_STARTUP_IN_PROGRESS, false)
        .putInt(KEY_STARTUP_CRASH_COUNT, 0)
        .putBoolean(KEY_NEEDS_SERVICE_RESET, true)
        .putLong(KEY_LAST_VERSION_CODE, currentVersionCode(appCtx))
        .commit()
    }
  }

  fun hasLastCrash(context: Context): Boolean = runCatching {
    val file = crashFile(context)
    file.exists() && file.length() > 0L
  }.getOrDefault(false)

  fun readLastCrash(context: Context): String? = runCatching {
    val file = crashFile(context)
    if (file.exists() && file.length() > 0L) file.readText() else null
  }.getOrNull()

  fun clearLastCrash(context: Context) {
    runCatching {
      val file = crashFile(context)
      if (file.exists()) file.delete()
    }
  }
}

class LaunchApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    LaunchServiceGuard.resetAll()
    CrashLogger.onProcessStart(this)
    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
      CrashLogger.recordCrash(this, thread, throwable)
      previousHandler?.uncaughtException(thread, throwable)
    }
  }
}
