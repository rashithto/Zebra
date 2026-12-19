package com.example

import android.app.Application
import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashLogger {
  private const val TAG = "CrashLogger"
  private const val FILE_NAME = "last_crash.txt"

  private fun crashFile(context: Context): File = File(context.applicationContext.filesDir, FILE_NAME)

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
    val previousHandler = Thread.getDefaultUncaughtExceptionHandler()
    Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
      CrashLogger.recordCrash(this, thread, throwable)
      previousHandler?.uncaughtException(thread, throwable)
    }
  }
}
