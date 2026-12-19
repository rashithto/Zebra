package com.example.services

import android.Manifest
import android.app.usage.UsageStatsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.ContactsContract
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.data.AppInfo
import com.example.data.AppShortcutItem
import com.example.data.ContactResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

/** Loads installed launchable apps across personal & work profiles with bitmap caching for 120Hz scrolling. */
class AppLoader(private val context: Context) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val iconCache = ConcurrentHashMap<String, Bitmap>()

    suspend fun loadInstalledApps(includeUsage: Boolean = true): List<AppInfo> = withContext(Dispatchers.IO) {
        val usageMap = if (includeUsage) loadUsageTimes() else emptyMap()
        val myUser = Process.myUserHandle()
        val profiles: List<UserHandle> = runCatching { userManager.userProfiles }.getOrDefault(listOf(myUser))
        val results = mutableListOf<AppInfo>()

        profiles.forEach { profile ->
            val serial = runCatching { userManager.getSerialNumberForUser(profile) }.getOrDefault(0L)
            val isWork = profile != myUser
            val activities = runCatching {
                launcherApps.getActivityList(null, profile)
            }.getOrDefault(emptyList())

            activities.forEach { info ->
                val pkg = info.applicationInfo.packageName
                if (pkg == context.packageName) return@forEach
                val key = "$pkg|$serial"
                val icon = iconCache[key] ?: runCatching {
                    val d = info.getBadgedIcon(0)
                    drawableToBitmap(d, 128).also { iconCache[key] = it }
                }.getOrNull()
                val installMs = runCatching {
                    context.packageManager.getPackageInfo(pkg, 0).firstInstallTime
                }.getOrDefault(0L)
                results.add(
                    AppInfo(
                        key = key,
                        packageName = pkg,
                        activityName = info.name,
                        label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: pkg,
                        userHandle = profile,
                        userSerial = serial,
                        isWorkProfile = isWork,
                        icon = icon,
                        usageTimeMs = usageMap[pkg] ?: 0L,
                        installTimeMs = installMs
                    )
                )
            }
        }
        results.distinctBy { it.key }.sortedBy { it.label.lowercase() }
    }

    fun clearCacheForPackage(packageName: String) {
        iconCache.keys.removeAll { it.startsWith("$packageName|") }
    }

    fun launchApp(app: AppInfo): Boolean {
        return runCatching {
            val user = app.userHandle ?: Process.myUserHandle()
            launcherApps.startMainActivity(
                ComponentName(app.packageName, app.activityName),
                user,
                null,
                null
            )
            true
        }.getOrElse {
            runCatching {
                val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                if (intent != null) {
                    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                    true
                } else false
            }.getOrDefault(false)
        }
    }

    fun getAppShortcuts(app: AppInfo): List<AppShortcutItem> {
        if (!launcherApps.hasShortcutHostPermission()) return emptyList()
        val user = app.userHandle ?: Process.myUserHandle()
        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                )
                setPackage(app.packageName)
            }
            launcherApps.getShortcuts(query, user)?.take(4)?.map { s ->
                AppShortcutItem(
                    id = s.id,
                    packageName = s.`package`,
                    label = s.shortLabel?.toString() ?: s.longLabel?.toString() ?: s.id,
                    userHandle = s.userHandle
                )
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    fun startShortcut(item: AppShortcutItem): Boolean {
        val user = item.userHandle ?: Process.myUserHandle()
        return runCatching {
            launcherApps.startShortcut(item.packageName, item.id, null, null, user)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(app: AppInfo) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", app.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun uninstallApp(app: AppInfo) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", app.packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    suspend fun searchContacts(query: String): List<ContactResult> = withContext(Dispatchers.IO) {
        if (query.trim().length < 2) return@withContext emptyList()
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return@withContext emptyList()

        val results = mutableListOf<ContactResult>()
        runCatching {
            val uri = Uri.withAppendedPath(
                ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI,
                Uri.encode(query.trim())
            )
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                val seen = mutableSetOf<Long>()
                while (cursor.moveToNext() && results.size < 6) {
                    val id = if (idIdx >= 0) cursor.getLong(idIdx) else continue
                    if (!seen.add(id)) continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val num = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                    if (name.isNotBlank()) {
                        results.add(ContactResult(id, name, num))
                    }
                }
            }
        }
        results
    }

    private fun loadUsageTimes(): Map<String, Long> {
        if (!PermissionHelper.hasUsageAccess(context)) return emptyMap()
        return runCatching {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val now = System.currentTimeMillis()
            val stats = usm.queryUsageStats(
                UsageStatsManager.INTERVAL_WEEKLY,
                now - 7L * 24 * 60 * 60 * 1000,
                now
            ) ?: return emptyMap()
            val map = mutableMapOf<String, Long>()
            stats.forEach { s ->
                map[s.packageName] = (map[s.packageName] ?: 0L) + s.totalTimeInForeground
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun registerPackageCallback(callback: LauncherApps.Callback) {
        runCatching { launcherApps.registerCallback(callback) }
    }

    fun unregisterPackageCallback(callback: LauncherApps.Callback) {
        runCatching { launcherApps.unregisterCallback(callback) }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
