package com.example.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val Context.awayTimeDataStore by preferencesDataStore(name = "launch_away_time")

@Immutable
data class AwayDayStat(
    val dateKey: String,
    val dayShort: String,
    val longestBreakMs: Long,
    val totalAwayMs: Long
)

@Immutable
data class AwayTimeState(
    val lastBreakMs: Long = 0L,
    val longestTodayMs: Long = 0L,
    val longestWeekMs: Long = 0L,
    val dailyStats: List<AwayDayStat> = emptyList(),
    val lastScreenOffAt: Long = 0L
)

/** Real screen-off/screen-on break tracker storing the last 7 days of Away Time locally in DataStore. */
object AwayTimeTracker {
    private val KEY_SCREEN_OFF_AT = longPreferencesKey("screen_off_at")
    private val KEY_DAYS_JSON = stringPreferencesKey("days_json")
    private val KEY_LAST_BREAK = longPreferencesKey("last_break_ms")

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private fun dayFmt() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private fun shortFmt() = SimpleDateFormat("EEE", Locale.US)

    private var registered = false
    private val _state = MutableStateFlow(AwayTimeState(dailyStats = emptyWeek()))
    val state: StateFlow<AwayTimeState> = _state.asStateFlow()

    fun ensureRegistered(context: Context) {
        if (registered) return
        val appCtx = context.applicationContext
        scope.launch { refreshFromStore(appCtx) }

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        val now = System.currentTimeMillis()
                        scope.launch {
                            runCatching {
                                appCtx.awayTimeDataStore.edit { it[KEY_SCREEN_OFF_AT] = now }
                            }
                        }
                    }
                    Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                        val now = System.currentTimeMillis()
                        scope.launch {
                            runCatching { recordWake(appCtx, now) }
                        }
                    }
                }
            }
        }
        runCatching {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_SCREEN_OFF)
                addAction(Intent.ACTION_SCREEN_ON)
                addAction(Intent.ACTION_USER_PRESENT)
            }
            ContextCompat.registerReceiver(
                appCtx,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            registered = true
        }
    }

    private suspend fun recordWake(context: Context, nowMs: Long) {
        runCatching {
            context.awayTimeDataStore.edit { prefs ->
                val offAt = prefs[KEY_SCREEN_OFF_AT] ?: 0L
                if (offAt <= 0L) return@edit
                val duration = (nowMs - offAt).coerceAtLeast(0L)
                prefs[KEY_SCREEN_OFF_AT] = 0L
                // Ignore tiny accidental wakes < 10 seconds
                if (duration < 10_000L) return@edit
                prefs[KEY_LAST_BREAK] = duration

                val todayKey = dayFmt().format(Date(nowMs))
                val existing = parseDays(prefs[KEY_DAYS_JSON].orEmpty()).toMutableMap()
                val prev = existing[todayKey]
                val newLongest = maxOf(prev?.longest ?: 0L, duration)
                val newTotal = (prev?.total ?: 0L) + duration
                existing[todayKey] = DayRaw(newLongest, newTotal)

                // Keep last 14 days
                val sortedKeys = existing.keys.sortedDescending().take(14)
                val arr = JSONArray()
                sortedKeys.forEach { k ->
                    val v = existing[k] ?: return@forEach
                    arr.put(JSONObject().apply {
                        put("date", k)
                        put("longest", v.longest)
                        put("total", v.total)
                    })
                }
                prefs[KEY_DAYS_JSON] = arr.toString()
            }
        }
        refreshFromStore(context)
    }

    suspend fun refreshFromStore(context: Context) {
        val prefs = runCatching {
            context.awayTimeDataStore.data
                .catch { emit(emptyPreferences()) }
                .first()
        }.getOrElse { emptyPreferences() }
        val rawMap = parseDays(prefs[KEY_DAYS_JSON].orEmpty())
        val lastBreak = prefs[KEY_LAST_BREAK] ?: 0L
        val offAt = prefs[KEY_SCREEN_OFF_AT] ?: 0L
        val cal = Calendar.getInstance()
        val week = mutableListOf<AwayDayStat>()
        for (i in 6 downTo 0) {
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -i) }
            val key = dayFmt().format(c.time)
            val short = shortFmt().format(c.time).uppercase().take(2)
            val d = rawMap[key]
            week.add(AwayDayStat(key, short, d?.longest ?: 0L, d?.total ?: 0L))
        }
        val todayKey = dayFmt().format(Date())
        val longestToday = rawMap[todayKey]?.longest ?: 0L
        val longestWeek = week.maxOfOrNull { it.longestBreakMs } ?: 0L
        _state.value = AwayTimeState(
            lastBreakMs = lastBreak,
            longestTodayMs = longestToday,
            longestWeekMs = longestWeek,
            dailyStats = week,
            lastScreenOffAt = offAt
        )
    }

    suspend fun clearHistory(context: Context) {
        runCatching {
            context.awayTimeDataStore.edit {
                it.remove(KEY_DAYS_JSON)
                it.remove(KEY_LAST_BREAK)
            }
        }
        refreshFromStore(context)
    }

    fun formatDuration(ms: Long): String {
        if (ms <= 0L) return "0m"
        val totalSec = ms / 1000L
        val h = totalSec / 3600L
        val m = (totalSec % 3600L) / 60L
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            m > 0 -> "${m}m"
            else -> "${totalSec}s"
        }
    }

    private data class DayRaw(val longest: Long, val total: Long)

    private fun parseDays(raw: String): Map<String, DayRaw> = runCatching {
        if (raw.isBlank()) return emptyMap()
        val arr = JSONArray(raw)
        buildMap {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val date = o.optString("date").takeIf { it.isNotBlank() } ?: continue
                put(date, DayRaw(o.optLong("longest", 0L), o.optLong("total", 0L)))
            }
        }
    }.getOrDefault(emptyMap())

    private fun emptyWeek(): List<AwayDayStat> {
        val cal = Calendar.getInstance()
        return (6 downTo 0).map { i ->
            val c = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -i) }
            AwayDayStat(dayFmt().format(c.time), shortFmt().format(c.time).uppercase().take(2), 0L, 0L)
        }
    }
}
