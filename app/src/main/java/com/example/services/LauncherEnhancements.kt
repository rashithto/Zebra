package com.example.services

import android.app.usage.UsageStatsManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.Settings
import android.util.Log
import android.util.Patterns
import androidx.compose.ui.text.font.FontFamily
import com.example.data.AppCategory
import com.example.data.AppInfo
import com.example.data.AutoThemeSchedule
import com.example.data.HomeShortcutItem
import com.example.data.RssArticle
import com.example.data.ShortcutKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.File
import java.io.StringReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.text.DecimalFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

private const val TAG = "LaunchExtras"

/** On-device app categorization without network or tracking. */
object AppCategoryHelper {
    private val socialKw = listOf("whatsapp", "telegram", "instagram", "facebook", "twitter", "x.", "tiktok", "snapchat", "discord", "reddit", "signal", "messenger", "linkedin", "threads", "wechat", "viber")
    private val gameKw = listOf("game", "chess", "roblox", "minecraft", "pubg", "cod", "fortnite", "clash", "candy", "arcade", "racing", "puzzle", "unity", "epic", "steam")
    private val mediaKw = listOf("spotify", "music", "youtube", "netflix", "video", "vlc", "podcast", "plex", "twitch", "prime", "disney", "hotstar", "gallery", "photo", "camera", "radio", "audiobook")
    private val shopKw = listOf("amazon", "flipkart", "ebay", "etsy", "shopify", "myntra", "walmart", "aliexpress", "target", "pay", "wallet", "bank", "upi", "swiggy", "zomato", "uber", "instacart")
    private val toolKw = listOf("calc", "clock", "calendar", "note", "file", "manager", "settings", "compass", "measure", "translate", "terminal", "ssh", "scanner", "pdf", "vpn", "browser", "chrome", "firefox", "maps")

    fun classify(app: AppInfo, customCategory: String? = null): AppCategory {
        if (app.isWorkProfile) return AppCategory.WORK
        if (!customCategory.isNullOrBlank()) {
            AppCategory.entries.firstOrNull { it.name.equals(customCategory, true) || it.label.equals(customCategory, true) }
                ?.let { return it }
        }
        val hay = "${app.packageName} ${app.label}".lowercase(Locale.ROOT)
        return when {
            socialKw.any { hay.contains(it) } -> AppCategory.SOCIAL
            gameKw.any { hay.contains(it) } -> AppCategory.GAMES
            mediaKw.any { hay.contains(it) } -> AppCategory.MEDIA
            shopKw.any { hay.contains(it) } -> AppCategory.SHOPPING
            toolKw.any { hay.contains(it) } -> AppCategory.TOOLS
            else -> AppCategory.TOOLS
        }
    }
}

/** On-device time-of-day, usage, and contextual suggestions. */
object SmartSuggestionsHelper {
    data class ContextualSuggestion(
        val title: String,
        val subtitle: String,
        val targetAction: String // "MUSIC" | "CLOCK" | "NONE"
    )

    fun suggestedApps(apps: List<AppInfo>, maxCount: Int = 5): List<AppInfo> {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return apps.sortedByDescending { app ->
            val usageScore = (app.usageTimeMs / 60_000L).coerceAtMost(600L).toFloat()
            val cat = AppCategoryHelper.classify(app)
            val timeBoost = when (hour) {
                in 6..10 -> if (cat == AppCategory.TOOLS || cat == AppCategory.MEDIA) 40f else 0f
                in 11..17 -> if (cat == AppCategory.WORK || cat == AppCategory.TOOLS || cat == AppCategory.SOCIAL) 45f else 0f
                in 18..22 -> if (cat == AppCategory.MEDIA || cat == AppCategory.GAMES || cat == AppCategory.SOCIAL) 45f else 0f
                else -> if (cat == AppCategory.MEDIA) 35f else 0f
            }
            usageScore + timeBoost
        }.take(maxCount)
    }

    fun isHeadphonesConnected(context: Context): Boolean = runCatching {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        outputs.any { d ->
            d.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                d.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                d.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                d.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && d.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
    }.getOrDefault(false)

    fun evaluateContext(context: Context, isCharging: Boolean): ContextualSuggestion? {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        if (isCharging && (hour >= 22 || hour <= 5)) {
            return ContextualSuggestion(
                title = "Night charging",
                subtitle = "Open calm clock screen",
                targetAction = "CLOCK"
            )
        }
        if (isHeadphonesConnected(context)) {
            return ContextualSuggestion(
                title = "Headphones connected",
                subtitle = "Jump to your music apps",
                targetAction = "MUSIC"
            )
        }
        return null
    }
}

/** Real APK size, last-used timestamp, and system shortcut intents. */
object AppMetaHelper {
    data class AppRuntimeMeta(
        val sizeBytes: Long,
        val lastUsedMillis: Long
    )

    fun readMeta(context: Context, packageName: String): AppRuntimeMeta {
        val size = runCatching {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            File(info.sourceDir).length()
        }.getOrDefault(0L)
        val lastUsed = runCatching {
            if (!PermissionHelper.hasUsageAccess(context)) return@runCatching 0L
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return@runCatching 0L
            val now = System.currentTimeMillis()
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_WEEKLY, now - 7L * 86_400_000L, now)
            stats?.filter { it.packageName == packageName }?.maxOfOrNull { it.lastTimeUsed } ?: 0L
        }.getOrDefault(0L)
        return AppRuntimeMeta(size, lastUsed)
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "—"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1000.0) String.format(Locale.US, "%.2f GB", mb / 1024.0)
        else String.format(Locale.US, "%.1f MB", mb)
    }

    fun formatLastUsed(millis: Long): String {
        if (millis <= 0L) return "Unknown"
        val diffMin = ((System.currentTimeMillis() - millis) / 60_000L).coerceAtLeast(0L)
        return when {
            diffMin < 1L -> "Just now"
            diffMin < 60L -> "${diffMin}m ago"
            diffMin < 1440L -> "${diffMin / 60L}h ago"
            else -> "${diffMin / 1440L}d ago"
        }
    }

    fun readPerAppScreenTime(context: Context, maxItems: Int = 8): List<Pair<String, Long>> = runCatching {
        if (!PermissionHelper.hasUsageAccess(context)) return emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyList()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, cal.timeInMillis, System.currentTimeMillis())
        stats.orEmpty()
            .filter { it.totalTimeInForeground >= 60_000L }
            .groupBy { it.packageName }
            .mapValues { (_, list) -> list.sumOf { it.totalTimeInForeground } }
            .entries
            .sortedByDescending { it.value }
            .take(maxItems)
            .map { (pkg, ms) -> pkg to ms }
    }.getOrDefault(emptyList())

    fun openAppDetailsForForceStop(context: Context, packageName: String) {
        runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure { Log.d(TAG, "openAppDetails failed: ${it.message}") }
    }
}

/** Search shortcuts ("g query", "yt query", etc.) and lightweight unit converter. */
object SearchShortcutParser {
    data class SearchShortcutAction(val label: String, val url: String)

    fun parseSiteShortcut(rawQuery: String): SearchShortcutAction? {
        val q = rawQuery.trim()
        val space = q.indexOf(' ')
        if (space <= 0 || space >= q.lastIndex) return null
        val prefix = q.substring(0, space).lowercase(Locale.ROOT)
        val term = q.substring(space + 1).trim()
        if (term.isEmpty()) return null
        val encoded = Uri.encode(term)
        return when (prefix) {
            "g" -> SearchShortcutAction("Google: $term", "https://www.google.com/search?q=$encoded")
            "yt" -> SearchShortcutAction("YouTube: $term", "https://www.youtube.com/results?search_query=$encoded")
            "ddg" -> SearchShortcutAction("DuckDuckGo: $term", "https://duckduckgo.com/?q=$encoded")
            "w" -> SearchShortcutAction("Wikipedia: $term", "https://en.wikipedia.org/wiki/Special:Search?search=$encoded")
            "m" -> SearchShortcutAction("Maps: $term", "https://maps.google.com/?q=$encoded")
            else -> null
        }
    }

    fun convertUnits(rawQuery: String): String? {
        val m = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*([a-zA-Z]+)\s+(?:to|in)\s+([a-zA-Z]+)\s*$""")
            .find(rawQuery.trim().lowercase(Locale.ROOT)) ?: return null
        val value = m.groupValues[1].toDoubleOrNull() ?: return null
        val from = m.groupValues[2]
        val to = m.groupValues[3]
        val converted: Double = when (from to to) {
            "km" to "mi" -> value * 0.621371
            "mi" to "km" -> value / 0.621371
            "c" to "f" -> value * 9.0 / 5.0 + 32.0
            "f" to "c" -> (value - 32.0) * 5.0 / 9.0
            "kg" to "lb" -> value * 2.20462
            "lb" to "kg" -> value / 2.20462
            "cm" to "in" -> value / 2.54
            "in" to "cm" -> value * 2.54
            "m" to "ft" -> value * 3.28084
            "ft" to "m" -> value / 3.28084
            else -> return null
        }
        val fmt = DecimalFormat("#.##")
        return "${fmt.format(value)} $from = ${fmt.format(converted)} $to"
    }
}

/** Reads clipboard safely only when Clipboard suggestions setting is enabled. */
object ClipboardSuggestionHelper {
    data class ClipSuggestion(val text: String, val isUrl: Boolean)

    fun read(context: Context): ClipSuggestion? = runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val item = cm.primaryClip?.takeIf { cm.primaryClip!!.itemCount > 0 }?.getItemAt(0) ?: return null
        val txt = item.coerceToText(context)?.toString()?.trim()?.takeIf { it.isNotBlank() && it.length <= 240 }
            ?: return null
        val isUrl = Patterns.WEB_URL.matcher(txt).matches() && (txt.startsWith("http://") || txt.startsWith("https://"))
        ClipSuggestion(txt, isUrl)
    }.getOrNull()
}

/** Minimal on-device RSS/Atom XML parser for user-added feeds (no tracking, no hardcoded stories). */
object LocalRssClient {
    suspend fun fetchFeeds(urls: List<String>, maxPerFeed: Int = 5): List<RssArticle> = withContext(Dispatchers.IO) {
        val out = mutableListOf<RssArticle>()
        for (rawUrl in urls.take(6)) {
            val urlStr = rawUrl.trim()
            if (!urlStr.startsWith("http://") && !urlStr.startsWith("https://")) continue
            runCatching {
                val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 5000
                    readTimeout = 5000
                    requestMethod = "GET"
                }
                try {
                    val xml = conn.inputStream.bufferedReader().use { it.readText() }
                    out.addAll(parseXml(xml, URL(urlStr).host ?: urlStr, maxPerFeed))
                } finally {
                    conn.disconnect()
                }
            }.onFailure { Log.d(TAG, "RSS fetch failed for $urlStr: ${it.message}") }
        }
        out
    }

    internal fun parseXml(xml: String, source: String, maxItems: Int): List<RssArticle> = runCatching {
        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(xml))
        val items = mutableListOf<RssArticle>()
        var inItem = false
        var tag = ""
        var title = ""
        var link = ""
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && items.size < maxItems) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    tag = parser.name.lowercase(Locale.ROOT)
                    if (tag == "item" || tag == "entry") {
                        inItem = true; title = ""; link = ""
                    } else if (inItem && tag == "link") {
                        parser.getAttributeValue(null, "href")?.takeIf { it.isNotBlank() }?.let { link = it }
                    }
                }
                XmlPullParser.TEXT -> if (inItem) {
                    val txt = parser.text?.trim().orEmpty()
                    if (txt.isNotEmpty()) {
                        if (tag == "title" && title.isEmpty()) title = txt
                        if (tag == "link" && link.isEmpty()) link = txt
                    }
                }
                XmlPullParser.END_TAG -> {
                    val end = parser.name.lowercase(Locale.ROOT)
                    if ((end == "item" || end == "entry") && inItem) {
                        if (title.isNotBlank()) items.add(RssArticle(title, link, source))
                        inItem = false
                    }
                    tag = ""
                }
            }
            event = parser.next()
        }
        items
    }.getOrDefault(emptyList())
}

/** On-device dark/light schedule (custom hours or solar sunset estimate). */
object ThemeScheduleHelper {
    fun shouldBeDarkNow(
        schedule: AutoThemeSchedule,
        darkStartHour: Int,
        lightStartHour: Int,
        lat: Double,
        lon: Double
    ): Boolean? {
        if (schedule == AutoThemeSchedule.OFF) return null
        val cal = Calendar.getInstance()
        val hourFloat = cal.get(Calendar.HOUR_OF_DAY) + cal.get(Calendar.MINUTE) / 60.0
        return when (schedule) {
            AutoThemeSchedule.OFF -> null
            AutoThemeSchedule.TIME -> {
                if (darkStartHour > lightStartHour) hourFloat >= darkStartHour || hourFloat < lightStartHour
                else hourFloat >= darkStartHour && hourFloat < lightStartHour
            }
            AutoThemeSchedule.SUNSET -> {
                val (sunrise, sunset) = estimateSunriseSunsetHours(cal.get(Calendar.DAY_OF_YEAR), lat, lon)
                hourFloat >= sunset || hourFloat < sunrise
            }
        }
    }

    internal fun estimateSunriseSunsetHours(dayOfYear: Int, lat: Double, lon: Double): Pair<Double, Double> {
        val clampedLat = lat.coerceIn(-60.0, 60.0)
        val decl = Math.toRadians(23.44 * sin(Math.toRadians(360.0 / 365.0 * (dayOfYear - 81))))
        val latRad = Math.toRadians(clampedLat)
        val cosH = (-tan(latRad) * tan(decl)).coerceIn(-0.99, 0.99)
        val halfDayHours = Math.toDegrees(kotlin.math.acos(cosH)) / 15.0
        val tzOffsetHours = java.util.TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 3_600_000.0
        val solarNoon = (12.0 - lon / 15.0 + tzOffsetHours).let { ((it % 24.0) + 24.0) % 24.0 }
        return (solarNoon - halfDayHours).coerceIn(3.0, 10.0) to (solarNoon + halfDayHours).coerceIn(15.0, 22.0)
    }
}

/** SHA-256 layout lock PIN helper (never stores raw PIN). */
object LayoutPinHelper {
    fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest("launch_pin:$pin".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(input: String, storedHash: String?): Boolean {
        if (storedHash.isNullOrBlank()) return true
        return hashPin(input.trim()) == storedHash
    }
}

/** Loads user-selected TTF/OTF font files strictly on-device. */
object CustomFontManager {
    private var cachedPath: String? = null
    private var cachedFamily: FontFamily? = null

    fun importFontFromUri(context: Context, uri: Uri): String? = runCatching {
        val outFile = File(context.filesDir, "custom_user_font.ttf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            outFile.outputStream().use { output -> input.copyTo(output) }
        } ?: return null
        cachedPath = null
        cachedFamily = null
        outFile.absolutePath
    }.onFailure { Log.d(TAG, "importFontFromUri failed: ${it.message}") }.getOrNull()

    fun getFontFamily(path: String?): FontFamily? {
        if (path.isNullOrBlank()) return null
        if (cachedPath == path && cachedFamily != null) return cachedFamily
        return runCatching {
            val f = File(path)
            if (!f.exists() || f.length() == 0L) return null
            val tf = Typeface.createFromFile(f)
            FontFamily(tf).also {
                cachedPath = path
                cachedFamily = it
            }
        }.onFailure { Log.d(TAG, "Custom font load failed: ${it.message}") }.getOrNull()
    }
}

/** Cloud-free local SAF folder backup helper. */
object LocalBackupHelper {
    fun writeBackupToTree(context: Context, treeUriStr: String, fileName: String, json: String): Boolean = runCatching {
        val treeUri = Uri.parse(treeUriStr)
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        val createdUri = DocumentsContract.createDocument(
            context.contentResolver,
            parentDocUri,
            "application/json",
            fileName
        ) ?: return false
        context.contentResolver.openOutputStream(createdUri)?.use { os ->
            os.write(json.toByteArray(Charsets.UTF_8))
        }
        true
    }.onFailure { Log.d(TAG, "writeBackupToTree failed: ${it.message}") }.getOrDefault(false)
}

/** Lifecycle-safe shake detector using accelerometer. */
class ShakeGestureDetector(
    private val context: Context,
    private val onShake: () -> Unit
) : SensorEventListener {
    private var lastTriggerMs = 0L
    private var registered = false
    private val sensorManager by lazy {
        runCatching { context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }.getOrNull()
    }

    fun start() {
        if (registered) return
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        runCatching {
            sensorManager?.registerListener(this, sensor, SensorManager.SENSOR_DELAY_UI)
            registered = true
        }
    }

    fun stop() {
        if (!registered) return
        runCatching { sensorManager?.unregisterListener(this) }
        registered = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val v = event?.values ?: return
        val gForce = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]) / SensorManager.GRAVITY_EARTH
        val now = System.currentTimeMillis()
        if (gForce > 2.7f && now - lastTriggerMs > 1200L) {
            lastTriggerMs = now
            onShake()
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}

/** Executes custom home shortcuts (call, SMS, website, file, settings). */
object ShortcutExecutor {
    fun launch(context: Context, shortcut: HomeShortcutItem) {
        val intent = when (shortcut.kind) {
            ShortcutKind.CONTACT_CALL -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(shortcut.target)}"))
            ShortcutKind.CONTACT_SMS -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(shortcut.target)}"))
            ShortcutKind.WEBSITE -> {
                val url = if (shortcut.target.startsWith("http")) shortcut.target else "https://${shortcut.target}"
                Intent(Intent.ACTION_VIEW, Uri.parse(url))
            }
            ShortcutKind.FILE -> Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(shortcut.target), "*/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            ShortcutKind.SETTINGS -> Intent(shortcut.target.ifBlank { Settings.ACTION_SETTINGS })
        }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure { Log.d(TAG, "Shortcut launch failed (${shortcut.kind}): ${it.message}") }
    }
}
