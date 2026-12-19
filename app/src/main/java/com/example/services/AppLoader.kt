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
import android.util.Log
import android.util.LruCache
import androidx.core.content.ContextCompat
import com.example.data.AppInfo
import com.example.data.AppShortcutItem
import com.example.data.ContactResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Loads installed launchable apps across personal & work profiles with LRU bitmap & monochrome glyph caching for 120Hz scrolling. */
class AppLoader(private val context: Context) {
    private val launcherApps: LauncherApps? by lazy {
        runCatching { context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps }.getOrNull()
    }
    private val userManager: UserManager? by lazy {
        runCatching { context.getSystemService(Context.USER_SERVICE) as? UserManager }.getOrNull()
    }
    private val iconCache = object : LruCache<String, Bitmap>(24 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }
    private val glyphCache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    private val composedIconCache = object : LruCache<String, Bitmap>(28 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    @Volatile
    var lastLoadSummary: String = ""
        private set

    suspend fun loadInstalledApps(includeUsage: Boolean = true): List<AppInfo> = withContext(Dispatchers.IO) {
        val usageMap = if (includeUsage) loadUsageTimes() else emptyMap()
        val myUser = Process.myUserHandle()
        val profiles: List<UserHandle> = runCatching { userManager?.userProfiles }.getOrNull() ?: listOf(myUser)
        val densityDpi = context.resources.displayMetrics.densityDpi
        val results = mutableListOf<AppInfo>()

        var monoCount = 0
        var silhouetteCount = 0
        var originalCount = 0
        var letterCount = 0

        profiles.forEach { profile ->
            val serial = runCatching { userManager?.getSerialNumberForUser(profile) }.getOrNull() ?: 0L
            val isWork = profile != myUser
            val activities = runCatching {
                launcherApps?.getActivityList(null, profile)
            }.getOrNull().orEmpty()

            activities.forEach { info ->
                val pkg = runCatching { info?.applicationInfo?.packageName }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: return@forEach
                if (pkg == context.packageName) return@forEach
                val activityName = runCatching { info.name }.getOrNull()
                    ?.takeIf { it.isNotBlank() } ?: return@forEach
                val key = "$pkg|$activityName|$serial"
                val cacheKey = "$key|v3"

                var drawable: Drawable? = null
                val icon = iconCache.get(cacheKey) ?: runCatching {
                    val d = info.getIcon(densityDpi)
                        ?: runCatching { context.packageManager.getActivityIcon(info.componentName) }.getOrNull()
                        ?: runCatching { context.packageManager.getApplicationIcon(pkg) }.getOrNull()
                    drawable = d
                    if (d != null) drawableToBitmap(d, 192).also { iconCache.put(cacheKey, it) } else null
                }.getOrNull()

                val cachedGlyph = glyphCache.get(cacheKey)
                val glyphResult = if (cachedGlyph != null) {
                    GlyphResult(cachedGlyph, GlyphSource.SILHOUETTE)
                } else {
                    val d = drawable ?: runCatching { info.getIcon(densityDpi) }.getOrNull()
                    val extracted = if (d != null) extractMonochromeGlyph(d, icon, 128) else GlyphResult(null, GlyphSource.ORIGINAL)
                    extracted.bitmap?.let { glyphCache.put(cacheKey, it) }
                    extracted
                }

                when {
                    icon == null && glyphResult.bitmap == null -> letterCount++
                    glyphResult.source == GlyphSource.MONOCHROME -> monoCount++
                    glyphResult.source == GlyphSource.SILHOUETTE -> silhouetteCount++
                    else -> originalCount++
                }

                val installMs = runCatching {
                    context.packageManager.getPackageInfo(pkg, 0).firstInstallTime
                }.getOrDefault(0L)
                results.add(
                    AppInfo(
                        key = key,
                        packageName = pkg,
                        activityName = activityName,
                        label = info.label?.toString()?.takeIf { it.isNotBlank() } ?: pkg,
                        userHandle = profile,
                        userSerial = serial,
                        isWorkProfile = isWork,
                        icon = icon,
                        monochromeGlyph = glyphResult.bitmap,
                        usageTimeMs = usageMap[pkg] ?: 0L,
                        installTimeMs = installMs
                    )
                )
            }
        }
        lastLoadSummary = "Icons: ${monoCount} mono · ${silhouetteCount} sil · ${originalCount} orig" +
            if (letterCount > 0) " · ${letterCount} letter" else ""
        Log.d("LaunchIcons", lastLoadSummary)
        results.distinctBy { it.key }.sortedBy { it.label.lowercase() }
    }

    fun clearCacheForPackage(packageName: String) {
        val prefix = "$packageName|"
        iconCache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { iconCache.remove(it) }
        glyphCache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { glyphCache.remove(it) }
        composedIconCache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { composedIconCache.remove(it) }
    }

    fun launchApp(app: AppInfo): Boolean {
        return runCatching {
            val la = launcherApps ?: error("LauncherApps unavailable")
            val user = app.userHandle ?: Process.myUserHandle()
            la.startMainActivity(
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
        val la = launcherApps ?: return emptyList()
        if (!runCatching { la.hasShortcutHostPermission() }.getOrDefault(false)) return emptyList()
        val user = app.userHandle ?: Process.myUserHandle()
        return runCatching {
            val query = LauncherApps.ShortcutQuery().apply {
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST
                )
                setPackage(app.packageName)
            }
            la.getShortcuts(query, user)?.take(4)?.mapNotNull { s ->
                val sPkg = s?.`package`?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val sId = s.id?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                AppShortcutItem(
                    id = sId,
                    packageName = sPkg,
                    label = s.shortLabel?.toString() ?: s.longLabel?.toString() ?: sId,
                    userHandle = s.userHandle
                )
            }.orEmpty()
        }.getOrDefault(emptyList())
    }

    fun startShortcut(item: AppShortcutItem): Boolean {
        val la = launcherApps ?: return false
        val user = item.userHandle ?: Process.myUserHandle()
        return runCatching {
            la.startShortcut(item.packageName, item.id, null, null, user)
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
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
            val now = System.currentTimeMillis()
            val stats = usm.queryUsageStats(
                UsageStatsManager.INTERVAL_WEEKLY,
                now - 7L * 24 * 60 * 60 * 1000,
                now
            ) ?: return emptyMap()
            val map = mutableMapOf<String, Long>()
            stats.forEach { s ->
                val pkg = s?.packageName?.takeIf { it.isNotBlank() } ?: return@forEach
                map[pkg] = (map[pkg] ?: 0L) + s.totalTimeInForeground
            }
            map
        }.getOrDefault(emptyMap())
    }

    fun registerPackageCallback(callback: LauncherApps.Callback) {
        runCatching { launcherApps?.registerCallback(callback) }
    }

    fun unregisterPackageCallback(callback: LauncherApps.Callback) {
        runCatching { launcherApps?.unregisterCallback(callback) }
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        val safeSize = sizePx.coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private enum class GlyphSource { MONOCHROME, SILHOUETTE, ORIGINAL }
    private data class GlyphResult(val bitmap: Bitmap?, val source: GlyphSource)

    /** Shared glyph extractor so icon packs go through the exact same silhouette/anti-blob checks. */
    fun extractGlyphFromBitmap(src: Bitmap, sizePx: Int = 128): Bitmap? {
        if (src.width <= 0 || src.height <= 0) return null
        val safeSize = sizePx.coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(src, safeSize, safeSize, true)
        return convertBitmapToWhiteSilhouette(scaled)
    }

    /**
     * API 33+: draws native AdaptiveIconDrawable monochrome layer first.
     * Otherwise extracts a crisp silhouette from the foreground/icon using transparency or
     * outer-border RGB color distance. Returns null whenever the result looks like a solid blob
     * or rounded square so LaunchAppIcon falls back to the real full-color icon inside the circle.
     */
    private fun extractMonochromeGlyph(drawable: Drawable, fallbackBitmap: Bitmap?, sizePx: Int): GlyphResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && drawable is AdaptiveIconDrawable) {
            drawable.monochrome?.let { mono ->
                val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                mono.mutate().apply {
                    colorFilter = PorterDuffColorFilter(AndroidColor.WHITE, PorterDuff.Mode.SRC_IN)
                    setBounds(0, 0, sizePx, sizePx)
                    draw(canvas)
                }
                val fillRatio = visiblePixelRatio(bmp)
                if (fillRatio in 0.02f..0.72f) {
                    return GlyphResult(bmp, GlyphSource.MONOCHROME)
                }
            }
            drawable.foreground?.let { fg ->
                val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                // Inset foreground slightly so adaptive bleed doesn't fill the outer ring
                val pad = (sizePx * 0.06f).toInt()
                fg.mutate().apply {
                    setBounds(pad, pad, sizePx - pad, sizePx - pad)
                    draw(canvas)
                }
                val sil = convertBitmapToWhiteSilhouette(bmp)
                if (sil != null) return GlyphResult(sil, GlyphSource.SILHOUETTE)
            }
        }
        val sil = fallbackBitmap?.let { extractGlyphFromBitmap(it, sizePx) }
        return if (sil != null) GlyphResult(sil, GlyphSource.SILHOUETTE) else GlyphResult(null, GlyphSource.ORIGINAL)
    }

    private fun convertBitmapToWhiteSilhouette(src: Bitmap): Bitmap? {
        val w = src.width
        val h = src.height
        val total = w * h
        val pixels = IntArray(total)
        src.getPixels(pixels, 0, w, 0, 0, w, h)

        var opaqueCount = 0
        var borderSamples = 0
        var borderR = 0L
        var borderG = 0L
        var borderB = 0L
        val borderMargin = (w * 0.14f).toInt().coerceAtLeast(2)

        for (y in 0 until h) {
            for (x in 0 until w) {
                val p = pixels[y * w + x]
                val a = (p ushr 24) and 0xFF
                if (a > 96) {
                    opaqueCount++
                    val onEdge = x < borderMargin || x >= w - borderMargin || y < borderMargin || y >= h - borderMargin
                    if (onEdge) {
                        borderR += (p ushr 16) and 0xFF
                        borderG += (p ushr 8) and 0xFF
                        borderB += p and 0xFF
                        borderSamples++
                    }
                }
            }
        }
        if (opaqueCount == 0) return null

        val opaqueRatio = opaqueCount.toFloat() / total.toFloat()
        // If the icon has an opaque rounded square / full background, subtract the dominant edge RGB color
        val needsColorSubtraction = opaqueRatio > 0.52f && borderSamples > 0
        val bgR = if (borderSamples > 0) (borderR / borderSamples).toInt() else 255
        val bgG = if (borderSamples > 0) (borderG / borderSamples).toInt() else 255
        val bgB = if (borderSamples > 0) (borderB / borderSamples).toInt() else 255

        val out = IntArray(total)
        var drawn = 0
        var ringDrawn = 0
        var ringTotal = 0
        for (y in 0 until h) {
            for (x in 0 until w) {
                val idx = y * w + x
                val p = pixels[idx]
                val a = (p ushr 24) and 0xFF
                if (a < 64) {
                    out[idx] = AndroidColor.TRANSPARENT
                    continue
                }
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val keep = if (needsColorSubtraction) {
                    val dr = kotlin.math.abs(r - bgR)
                    val dg = kotlin.math.abs(g - bgG)
                    val db = kotlin.math.abs(b - bgB)
                    (dr + dg + db) > 72
                } else {
                    true
                }
                val onEdge = x < borderMargin || x >= w - borderMargin || y < borderMargin || y >= h - borderMargin
                if (onEdge) ringTotal++
                if (keep) {
                    out[idx] = ((if (needsColorSubtraction) 255 else a) shl 24) or 0x00FFFFFF
                    drawn++
                    if (onEdge) ringDrawn++
                } else {
                    out[idx] = AndroidColor.TRANSPARENT
                }
            }
        }

        val drawnRatio = drawn.toFloat() / total.toFloat()
        val ringRatio = if (ringTotal > 0) ringDrawn.toFloat() / ringTotal.toFloat() else 0f
        // Reject empty masks, solid blobs, and filled rounded squares -> caller shows real full-color icon!
        if (drawnRatio < 0.025f || drawnRatio > 0.58f || ringRatio > 0.72f) {
            return null
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun visiblePixelRatio(bmp: Bitmap): Float {
        val w = bmp.width
        val h = bmp.height
        val step = (w / 32).coerceAtLeast(1)
        var hit = 0
        var total = 0
        for (y in 0 until h step step) {
            for (x in 0 until w step step) {
                total++
                if ((bmp.getPixel(x, y) ushr 24) > 80) hit++
            }
        }
        return if (total == 0) 0f else hit.toFloat() / total.toFloat()
    }
}
