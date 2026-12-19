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
import android.graphics.Color as AndroidColor
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.ContactsContract
import android.provider.Settings
import android.util.LruCache
import androidx.core.content.ContextCompat
import com.example.data.AppInfo
import com.example.data.AppShortcutItem
import com.example.data.ContactResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loads installed launchable apps across personal & work profiles with LRU bitmap & monochrome glyph caching for 120Hz scrolling. */
class AppLoader(private val context: Context) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val iconCache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }
    private val glyphCache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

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
                var drawable: Drawable? = null
                val icon = iconCache.get(key) ?: runCatching {
                    val d = info.getBadgedIcon(0)
                    drawable = d
                    drawableToBitmap(d, 192).also { iconCache.put(key, it) }
                }.getOrNull()
                val glyph = glyphCache.get(key) ?: runCatching {
                    val d = drawable ?: info.getBadgedIcon(0)
                    extractMonochromeGlyph(d, icon, 128)?.also { glyphCache.put(key, it) }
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
                        monochromeGlyph = glyph,
                        usageTimeMs = usageMap[pkg] ?: 0L,
                        installTimeMs = installMs
                    )
                )
            }
        }
        results.distinctBy { it.key }.sortedBy { it.label.lowercase() }
    }

    fun clearCacheForPackage(packageName: String) {
        val prefix = "$packageName|"
        iconCache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { iconCache.remove(it) }
        glyphCache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { glyphCache.remove(it) }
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

    /**
     * Extracts the app's native Android 13+ adaptive monochrome layer when available.
     * Falls back to a single-color alpha mask from an adaptive foreground or luminance threshold
     * so every icon renders as a crisp centered glyph inside the Nothing-style circle.
     */
    private fun extractMonochromeGlyph(drawable: Drawable, fallbackBitmap: Bitmap?, sizePx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            drawable.monochrome?.let { mono ->
                val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                val pad = (sizePx * -0.18f).toInt()
                mono.mutate().apply {
                    colorFilter = PorterDuffColorFilter(AndroidColor.WHITE, PorterDuff.Mode.SRC_IN)
                    setBounds(pad, pad, sizePx - pad, sizePx - pad)
                    draw(canvas)
                }
                if (hasVisiblePixels(bmp)) return bmp
            }
            drawable.foreground?.let { fg ->
                val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                val pad = (sizePx * -0.16f).toInt()
                fg.mutate().apply {
                    setBounds(pad, pad, sizePx - pad, sizePx - pad)
                    draw(canvas)
                }
                return convertBitmapToWhiteSilhouette(bmp)
            }
        }
        return fallbackBitmap?.let { src ->
            val scaled = Bitmap.createScaledBitmap(src, sizePx, sizePx, true)
            convertBitmapToWhiteSilhouette(scaled)
        }
    }

    private fun convertBitmapToWhiteSilhouette(src: Bitmap): Bitmap? {
        val w = src.width
        val h = src.height
        val pixels = IntArray(w * h)
        src.getPixels(pixels, 0, w, 0, 0, w, h)
        var opaqueCount = 0
        var brightSum = 0L
        for (p in pixels) {
            val a = (p ushr 24) and 0xFF
            if (a > 120) {
                opaqueCount++
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                brightSum += (r * 30 + g * 59 + b * 11) / 100
            }
        }
        if (opaqueCount == 0) return null
        val avgLum = (brightSum / opaqueCount).toInt()
        val out = IntArray(w * h)
        val isFilledSquare = opaqueCount > (w * h * 0.80f)
        var drawn = 0
        for (i in pixels.indices) {
            val p = pixels[i]
            val a = (p ushr 24) and 0xFF
            if (a < 48) {
                out[i] = AndroidColor.TRANSPARENT
                continue
            }
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            val lum = (r * 30 + g * 59 + b * 11) / 100
            val keep = if (isFilledSquare) {
                val dist = kotlin.math.abs(lum - avgLum)
                dist > 38
            } else {
                true
            }
            if (keep) {
                val alpha = if (isFilledSquare) a.coerceAtLeast(210) else a
                out[i] = (alpha shl 24) or 0x00FFFFFF
                drawn++
            } else {
                out[i] = AndroidColor.TRANSPARENT
            }
        }
        if (drawn < (w * h * 0.015f)) return null
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun hasVisiblePixels(bmp: Bitmap): Boolean {
        val step = (bmp.width / 16).coerceAtLeast(1)
        for (y in 0 until bmp.height step step) {
            for (x in 0 until bmp.width step step) {
                if ((bmp.getPixel(x, y) ushr 24) > 80) return true
            }
        }
        return false
    }
}
