package com.example.services

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.BackupManager
import com.example.data.LaunchDatabase
import com.example.data.LaunchRepository
import com.example.data.SettingsStore
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

object AutoBackupScheduler {
    private const val TAG = "AutoBackupScheduler"
    private const val UNIQUE_WORK_NAME = "launch_periodic_local_backup"

    fun syncSchedule(context: Context, intervalHours: Int) {
        val wm = runCatching { WorkManager.getInstance(context.applicationContext) }.getOrNull() ?: return
        if (intervalHours <= 0) {
            runCatching { wm.cancelUniqueWork(UNIQUE_WORK_NAME) }
            return
        }
        val hours = if (intervalHours >= 168) 168L else 24L
        val req = PeriodicWorkRequestBuilder<AutoBackupWorker>(hours, TimeUnit.HOURS).build()
        runCatching {
            wm.enqueueUniquePeriodicWork(UNIQUE_WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
        }.onFailure { Log.d(TAG, "enqueueUniquePeriodicWork failed: ${it.message}") }
    }

    fun hasPersistedWritePermission(context: Context, treeUriStr: String?): Boolean {
        if (treeUriStr.isNullOrBlank()) return false
        return runCatching {
            val target = Uri.parse(treeUriStr)
            context.contentResolver.persistedUriPermissions.any { perm ->
                perm.uri == target && perm.isWritePermission
            }
        }.getOrDefault(false)
    }

    suspend fun performBackupNow(context: Context): Pair<Boolean, String> {
        val appCtx = context.applicationContext
        val store = SettingsStore(appCtx)
        val settings = store.settingsFlow.first()
        val treeUri = settings.localBackupTreeUri
        if (treeUri.isNullOrBlank()) {
            store.update { it.copy(lastAutoBackupStatus = "No folder chosen") }
            return false to "Choose a backup folder first"
        }
        if (!hasPersistedWritePermission(appCtx, treeUri)) {
            store.update {
                it.copy(
                    autoBackupPermissionRevoked = true,
                    lastAutoBackupStatus = "Permission revoked"
                )
            }
            return false to "Backup folder permission revoked"
        }
        val repo = LaunchRepository(LaunchDatabase.getInstance(appCtx))
        val snapshot = repo.snapshotAll()
        val widgetConfigs = store.widgetConfigsFlow.first()
        val widgetPresets = store.widgetPresetsFlow.first()
        val themePresets = store.themePresetsFlow.first()
        val pinnedNotes = store.pinnedNotesFlow.first()
        val extras = store.extrasFlow.first()
        val json = BackupManager.exportFullBackup(
            settings = settings,
            snapshot = snapshot,
            widgetConfigs = widgetConfigs,
            widgetPresets = widgetPresets,
            themePresets = themePresets,
            pinnedNotes = pinnedNotes,
            extras = extras
        )
        val now = System.currentTimeMillis()
        val fileName = "launch_autobackup_$now.json"
        val ok = LocalBackupHelper.writeBackupToTree(appCtx, treeUri, fileName, json)
        return if (ok) {
            store.update {
                it.copy(
                    lastAutoBackupMillis = now,
                    lastAutoBackupStatus = "Success",
                    autoBackupPermissionRevoked = false
                )
            }
            true to "Backup saved to folder"
        } else {
            val revoked = !hasPersistedWritePermission(appCtx, treeUri)
            store.update {
                it.copy(
                    autoBackupPermissionRevoked = revoked,
                    lastAutoBackupStatus = if (revoked) "Permission revoked" else "Failed"
                )
            }
            false to if (revoked) "Backup folder permission revoked" else "Backup write failed"
        }
    }
}

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            val (ok, _) = AutoBackupScheduler.performBackupNow(applicationContext)
            if (ok) Result.success() else Result.retry()
        }.getOrElse {
            Log.d("AutoBackupWorker", "doWork failed: ${it.message}")
            Result.failure()
        }
    }
}
