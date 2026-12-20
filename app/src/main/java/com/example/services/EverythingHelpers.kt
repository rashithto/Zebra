package com.example.services

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.UserManager
import android.provider.Settings
import android.util.Log
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

/** Pure Kotlin helper converting clock times into natural English words for the Typographic Clock widget. */
object TypographicClockFormatter {
    private val NUMBERS = listOf(
        "twelve", "one", "two", "three", "four", "five",
        "six", "seven", "eight", "nine", "ten", "eleven",
        "twelve", "thirteen", "fourteen", "quarter", "sixteen",
        "seventeen", "eighteen", "nineteen", "twenty",
        "twenty-one", "twenty-two", "twenty-three", "twenty-four",
        "twenty-five", "twenty-six", "twenty-seven", "twenty-eight", "twenty-nine",
        "half"
    )

    fun format(hour24: Int, minute: Int): String {
        val m = minute.coerceIn(0, 59)
        val h12 = ((hour24 % 12) + 12) % 12
        val nextH12 = (h12 + 1) % 12
        val hourWord = NUMBERS[if (h12 == 0) 0 else h12]
        val nextWord = NUMBERS[if (nextH12 == 0) 0 else nextH12]

        return when {
            m == 0 -> "$hourWord o'clock"
            m == 15 -> "quarter past $hourWord"
            m == 30 -> "half past $hourWord"
            m == 45 -> "quarter to $nextWord"
            m < 30 -> "${NUMBERS[m]} past $hourWord"
            else -> "${NUMBERS[60 - m]} to $nextWord"
        }
    }
}

/** Opens Android 15+ Private Space when available, otherwise falls back safely to system Settings. */
object PrivateSpaceHelper {
    private const val TAG = "PrivateSpaceHelper"

    fun openPrivateSpace(context: Context): String {
        // Android 15 (API 35) Private Space settings / profile discovery
        if (Build.VERSION.SDK_INT >= 35) {
            val openedSettings = runCatching {
                val intent = Intent("android.settings.PRIVATE_SPACE_SETTINGS").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (openedSettings) return "Opened Private Space settings"

            runCatching {
                val um = context.getSystemService(Context.USER_SERVICE) as? UserManager
                val la = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
                if (um != null && la != null && um.userProfiles.size > 1) {
                    val alt = um.userProfiles.lastOrNull()
                    if (alt != null && alt != android.os.Process.myUserHandle()) {
                        val acts = la.getActivityList(null, alt)
                        val first = acts.firstOrNull()
                        if (first != null) {
                            la.startMainActivity(first.componentName, alt, null, null)
                            return "Opened secondary profile"
                        }
                    }
                }
            }.onFailure { Log.d(TAG, "Profile lookup failed: ${it.message}") }
        }

        val fallback = runCatching {
            val i = Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(i)
            true
        }.getOrDefault(false)
        return if (fallback) {
            if (Build.VERSION.SDK_INT >= 35) "Opened Security settings for Private Space"
            else "Private Space requires Android 15+; opened Security settings"
        } else {
            "Private Space unavailable on this device"
        }
    }
}

/** Real device storage, RAM, and screen-time reader for the System widget. */
data class SystemStatsSnapshot(
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 0f,
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val screenTimeMinutesToday: Long? = null
)

object SystemStatsHelper {
    fun read(context: Context): SystemStatsSnapshot {
        var usedGb = 0f
        var totalGb = 0f
        runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.toFloat()
            val avail = stat.availableBytes.toFloat()
            totalGb = total / (1024f * 1024f * 1024f)
            usedGb = (total - avail) / (1024f * 1024f * 1024f)
        }
        var ramUsed = 0f
        var ramTotal = 0f
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            if (am != null) {
                val mi = ActivityManager.MemoryInfo()
                am.getMemoryInfo(mi)
                ramTotal = mi.totalMem.toFloat() / (1024f * 1024f * 1024f)
                ramUsed = (mi.totalMem - mi.availMem).toFloat() / (1024f * 1024f * 1024f)
            }
        }
        val screenTimeMin = if (PermissionHelper.hasUsageAccess(context)) {
            runCatching {
                AppMetaHelper.readPerAppScreenTime(context, 40).sumOf { it.second } / 60_000L
            }.getOrNull()
        } else null
        return SystemStatsSnapshot(usedGb, totalGb, ramUsed, ramTotal, screenTimeMin)
    }
}

/** Cached bitmap loader for Photos widget using zero-permission Photo Picker URIs. */
object PhotoBitmapCache {
    private val cache = object : LruCache<String, Bitmap>(16) {}

    fun loadDownsampled(context: Context, uriStr: String, maxSize: Int = 720): Bitmap? {
        if (uriStr.isBlank() || maxSize <= 0) return null
        cache.get(uriStr)?.let { if (!it.isRecycled) return it }
        return runCatching {
            val uri = Uri.parse(uriStr)
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            if (opts.outWidth <= 0 || opts.outHeight <= 0) return@runCatching null
            var sample = 1
            while (opts.outWidth / sample > maxSize || opts.outHeight / sample > maxSize) sample *= 2
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
            if (bmp != null) cache.put(uriStr, bmp)
            bmp
        }.getOrNull()
    }
}

/** Opt-in online album artwork lookup using iTunes Search API (no API key required) with in-memory LRU cache. */
object OnlineAlbumArtFetcher {
    private const val TAG = "OnlineAlbumArt"
    private val cache = object : LruCache<String, Bitmap>(12) {}

    suspend fun fetchArtwork(title: String, artist: String): Bitmap? = withContext(Dispatchers.IO) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || cleanTitle.equals("Nothing playing", ignoreCase = true)) return@withContext null
        val key = "$cleanTitle|${artist.trim()}".lowercase(Locale.ROOT)
        cache.get(key)?.let { return@withContext it }

        runCatching {
            val query = URLEncoder.encode("$cleanTitle $artist".trim(), "UTF-8")
            val url = URL("https://itunes.apple.com/search?term=$query&entity=song&limit=1")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
            }
            val body = try {
                conn.inputStream.bufferedReader().use { it.readText() }
            } finally {
                conn.disconnect()
            }
            val results = JSONObject(body).optJSONArray("results") ?: return@runCatching null
            if (results.length() == 0) return@runCatching null
            val artUrl = results.getJSONObject(0).optString("artworkUrl100", "")
                .replace("100x100bb", "300x300bb")
            if (!artUrl.startsWith("https://")) return@runCatching null
            val imgConn = (URL(artUrl).openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
            }
            val bmp = try {
                imgConn.inputStream.use { BitmapFactory.decodeStream(it) }
            } finally {
                imgConn.disconnect()
            }
            if (bmp != null) cache.put(key, bmp)
            bmp
        }.onFailure { Log.d(TAG, "Artwork lookup skipped: ${it.message}") }.getOrNull()
    }
}

/** Opt-in online category lookup via lightweight metadata heuristics cached in memory. */
object OnlineCategoryLookup {
    private const val NEGATIVE_SENTINEL = "__NONE__"
    private val cache = java.util.concurrent.ConcurrentHashMap<String, String>()

    fun getCached(packageName: String): String? = cache[packageName]?.takeUnless { it == NEGATIVE_SENTINEL }

    suspend fun lookupCategory(packageName: String, enabled: Boolean): String? = withContext(Dispatchers.IO) {
        if (!enabled || packageName.isBlank()) return@withContext null
        cache[packageName]?.let { return@withContext it.takeUnless { v -> v == NEGATIVE_SENTINEL } }
        runCatching {
            val url = URL("https://play.google.com/store/apps/details?id=${URLEncoder.encode(packageName, "UTF-8")}&hl=en")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 3500
                readTimeout = 3500
                setRequestProperty("User-Agent", "Mozilla/5.0")
            }
            val snippet = try {
                if (conn.responseCode != 200) {
                    cache[packageName] = NEGATIVE_SENTINEL
                    return@runCatching null
                }
                conn.inputStream.bufferedReader().use { it.readText().take(60_000) }
            } finally {
                conn.disconnect()
            }
            val mapped = when {
                snippet.contains("\"applicationCategory\":\"GAME", ignoreCase = true) -> "GAMES"
                snippet.contains("\"applicationCategory\":\"SOCIAL", ignoreCase = true) -> "SOCIAL"
                snippet.contains("\"applicationCategory\":\"COMMUNICATION", ignoreCase = true) -> "SOCIAL"
                snippet.contains("\"applicationCategory\":\"SHOPPING", ignoreCase = true) -> "SHOPPING"
                snippet.contains("\"applicationCategory\":\"VIDEO", ignoreCase = true) ||
                    snippet.contains("\"applicationCategory\":\"MUSIC", ignoreCase = true) -> "MEDIA"
                snippet.contains("\"applicationCategory\":\"TOOLS", ignoreCase = true) ||
                    snippet.contains("\"applicationCategory\":\"PRODUCTIVITY", ignoreCase = true) -> "TOOLS"
                else -> null
            }
            cache[packageName] = mapped ?: NEGATIVE_SENTINEL
            mapped
        }.onFailure {
            cache[packageName] = NEGATIVE_SENTINEL
        }.getOrNull()
    }
}

/** Simple on-device voice notes recorder & player for the Voice widget (requires optional RECORD_AUDIO). */
object VoiceRecorderHelper {
    private const val TAG = "VoiceRecorderHelper"
    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null
    private var currentFile: File? = null

    private var playingFile: File? = null

    private fun dir(context: Context): File = File(context.filesDir, "voice_notes").apply { mkdirs() }

    fun listRecordings(context: Context): List<File> =
        dir(context).listFiles { f -> f.extension == "m4a" && f.length() > 0L }
            ?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun startRecording(context: Context): File? {
        stopRecording()
        stopPlayback()
        var out: File? = null
        var r: MediaRecorder? = null
        return runCatching {
            val file = File(dir(context), "voice_${System.currentTimeMillis()}.m4a")
            out = file
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            r = rec
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            currentFile = file
            file
        }.onFailure {
            Log.d(TAG, "startRecording failed: ${it.message}")
            runCatching { r?.release() }
            runCatching { out?.delete() }
            recorder = null
            currentFile = null
        }.getOrNull()
    }

    fun stopRecording(): File? {
        val f = currentFile
        val r = recorder
        recorder = null
        currentFile = null
        var stoppedOk = false
        try {
            if (r != null) {
                runCatching {
                    r.stop()
                    stoppedOk = true
                }.onFailure { Log.d(TAG, "stopRecording note: ${it.message}") }
            }
        } finally {
            runCatching { r?.release() }
        }
        if (!stoppedOk || (f != null && f.length() == 0L)) {
            runCatching { f?.delete() }
            return null
        }
        return f
    }

    fun play(file: File, onComplete: () -> Unit = {}) {
        stopPlayback()
        if (!file.exists() || file.length() == 0L) {
            onComplete()
            return
        }
        runCatching {
            playingFile = file
            player = MediaPlayer().apply {
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    stopPlayback()
                    onComplete()
                }
                prepare()
                start()
            }
        }.onFailure {
            Log.d(TAG, "play failed: ${it.message}")
            stopPlayback()
            onComplete()
        }
    }

    fun stopPlayback() {
        val p = player
        player = null
        playingFile = null
        if (p != null) {
            try {
                runCatching { p.stop() }
            } finally {
                runCatching { p.release() }
            }
        }
    }

    fun delete(file: File) {
        if (playingFile?.absolutePath == file.absolutePath) {
            stopPlayback()
        }
        runCatching { file.delete() }
    }
}

/** Pure game logic for 2048 & Tic-Tac-Toe widgets (unit-testable). */
object MiniGamesLogic {
    fun slideLineLeft(line: IntArray): Pair<IntArray, Int> {
        val nonZero = line.filter { it != 0 }
        val result = IntArray(4)
        var scoreGain = 0
        var i = 0
        var out = 0
        while (i < nonZero.size) {
            if (i + 1 < nonZero.size && nonZero[i] == nonZero[i + 1]) {
                val merged = nonZero[i] * 2
                result[out++] = merged
                scoreGain += merged
                i += 2
            } else {
                result[out++] = nonZero[i]
                i += 1
            }
        }
        return result to scoreGain
    }

    fun has2048Moves(grid: IntArray): Boolean {
        if (grid.size != 16) return false
        if (grid.any { it == 0 }) return true
        for (r in 0 until 4) {
            for (c in 0 until 4) {
                val v = grid[r * 4 + c]
                if (c < 3 && grid[r * 4 + c + 1] == v) return true
                if (r < 3 && grid[(r + 1) * 4 + c] == v) return true
            }
        }
        return false
    }

    fun checkTicTacToeWinner(board: List<String>): String? {
        val wins = listOf(
            listOf(0, 1, 2), listOf(3, 4, 5), listOf(6, 7, 8),
            listOf(0, 3, 6), listOf(1, 4, 7), listOf(2, 5, 8),
            listOf(0, 4, 8), listOf(2, 4, 6)
        )
        for (w in wins) {
            val a = board[w[0]]
            if (a.isNotEmpty() && a == board[w[1]] && a == board[w[2]]) return a
        }
        return if (board.none { it.isEmpty() }) "DRAW" else null
    }

    fun bestAiMove(board: List<String>, ai: String = "O", human: String = "X"): Int? {
        val empty = board.indices.filter { board[it].isEmpty() }
        if (empty.isEmpty()) return null
        // Win if possible
        for (i in empty) {
            val copy = board.toMutableList().apply { this[i] = ai }
            if (checkTicTacToeWinner(copy) == ai) return i
        }
        // Block human win
        for (i in empty) {
            val copy = board.toMutableList().apply { this[i] = human }
            if (checkTicTacToeWinner(copy) == human) return i
        }
        // Prefer center, then corners
        if (4 in empty) return 4
        return listOf(0, 2, 6, 8).firstOrNull { it in empty } ?: empty.first()
    }
}
