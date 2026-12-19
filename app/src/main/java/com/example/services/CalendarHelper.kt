package com.example.services

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Immutable
data class FeedCalendarEvent(
    val id: Long,
    val title: String,
    val beginMillis: Long,
    val endMillis: Long,
    val allDay: Boolean
) {
    fun formatRange(): String {
        if (allDay) return "All day"
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        return "${fmt.format(Date(beginMillis))} – ${fmt.format(Date(endMillis))}"
    }

    fun dayLabel(): String {
        val now = Calendar.getInstance()
        val ev = Calendar.getInstance().apply { timeInMillis = beginMillis }
        return when {
            now.get(Calendar.YEAR) == ev.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) == ev.get(Calendar.DAY_OF_YEAR) -> "Today"
            now.get(Calendar.YEAR) == ev.get(Calendar.YEAR) &&
                now.get(Calendar.DAY_OF_YEAR) + 1 == ev.get(Calendar.DAY_OF_YEAR) -> "Tomorrow"
            else -> SimpleDateFormat("EEE", Locale.getDefault()).format(Date(beginMillis))
        }
    }
}

object CalendarHelper {
    private const val TAG = "CalendarHelper"

    fun hasReadCalendar(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED

    /** Fetches real events for today and tomorrow. Returns empty list when denied or none exist. */
    suspend fun loadTodayAndTomorrowEvents(context: Context, maxItems: Int = 12): List<FeedCalendarEvent> =
        withContext(Dispatchers.IO) {
            if (!hasReadCalendar(context)) return@withContext emptyList()
            runCatching {
                val startCal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                val endMillis = startCal.timeInMillis + 2L * 86_400_000L
                val builder = CalendarContract.Instances.CONTENT_URI.buildUpon()
                ContentUris.appendId(builder, startCal.timeInMillis)
                ContentUris.appendId(builder, endMillis)
                val projection = arrayOf(
                    CalendarContract.Instances.EVENT_ID,
                    CalendarContract.Instances.TITLE,
                    CalendarContract.Instances.BEGIN,
                    CalendarContract.Instances.END,
                    CalendarContract.Instances.ALL_DAY
                )
                val out = mutableListOf<FeedCalendarEvent>()
                context.contentResolver.query(
                    builder.build(),
                    projection,
                    null,
                    null,
                    "${CalendarContract.Instances.BEGIN} ASC"
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(CalendarContract.Instances.EVENT_ID)
                    val titleIdx = cursor.getColumnIndex(CalendarContract.Instances.TITLE)
                    val beginIdx = cursor.getColumnIndex(CalendarContract.Instances.BEGIN)
                    val endIdx = cursor.getColumnIndex(CalendarContract.Instances.END)
                    val allDayIdx = cursor.getColumnIndex(CalendarContract.Instances.ALL_DAY)
                    while (cursor.moveToNext() && out.size < maxItems) {
                        val id = if (idIdx >= 0) cursor.getLong(idIdx) else out.size.toLong()
                        val title = if (titleIdx >= 0) cursor.getString(titleIdx)?.trim().orEmpty() else ""
                        val begin = if (beginIdx >= 0) cursor.getLong(beginIdx) else 0L
                        val end = if (endIdx >= 0) cursor.getLong(endIdx) else begin
                        val allDay = allDayIdx >= 0 && cursor.getInt(allDayIdx) == 1
                        if (title.isNotEmpty() && end >= System.currentTimeMillis() - 3_600_000L) {
                            out.add(FeedCalendarEvent(id, title, begin, end, allDay))
                        }
                    }
                }
                out
            }.onFailure {
                Log.d(TAG, "loadTodayAndTomorrowEvents failed: ${it.message}")
            }.getOrDefault(emptyList())
        }
}
