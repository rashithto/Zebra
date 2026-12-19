package com.example.ui.screens

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.UnfoldLess
import androidx.compose.material.icons.outlined.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.BatteryVisualStyle
import com.example.data.BuiltInWidgetType
import com.example.data.CalendarVisualStyle
import com.example.data.ClockVisualStyle
import com.example.data.DotShapeStyle
import com.example.data.FontChoice
import com.example.data.LauncherSettings
import com.example.data.MediaTrackState
import com.example.data.MusicVisualStyle
import com.example.data.TodoEntity
import com.example.data.WeatherState
import com.example.data.WidgetBgStyle
import com.example.data.WidgetEntity
import com.example.data.WidgetStyleConfig
import com.example.services.DeviceTelemetryHelper
import com.example.services.LaunchNotificationListenerService
import com.example.services.SystemControlHelper
import com.example.ui.components.DotGridBackground
import com.example.ui.components.DotMatrixText
import com.example.ui.components.DotMatrixWeatherIcon
import com.example.ui.components.FlatCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceMonoFontFamily
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val DAILY_QUOTES = listOf(
    "SIMPLICITY IS SUBTRACTING THE OBVIOUS.",
    "LESS NOISE. MORE SIGNAL.",
    "DESIGN IS HOW IT WORKS.",
    "FOCUS ON WHAT MOVES THE DOT.",
    "QUIET TOOLS LAST LONGER.",
    "MAKE ROOM FOR THOUGHT.",
    "PRECISION FEELS CALM."
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WidgetContainerCard(
    widget: WidgetEntity,
    style: WidgetStyleConfig,
    settings: LauncherSettings,
    isEditMode: Boolean,
    weather: WeatherState,
    batteryInfo: Pair<Int, Boolean>,
    todos: List<TodoEntity>,
    noteText: String,
    pinnedNotes: List<String>,
    stopwatchElapsedMs: Long,
    stopwatchRunning: Boolean,
    stopwatchLaps: List<Long>,
    stepsCount: Int,
    media: MediaTrackState,
    appWidgetHost: AppWidgetHost?,
    onLongPressEdit: () -> Unit,
    onResize: (Int, Int) -> Unit,
    onRemove: () -> Unit,
    onRefreshWeather: () -> Unit,
    onAddTodo: (String) -> Unit,
    onToggleTodo: (Long, Boolean) -> Unit,
    onDeleteTodo: (Long) -> Unit,
    onMoveTodo: (Long, Boolean) -> Unit,
    onSaveNote: (String) -> Unit,
    onSavePinnedNote: (Int, String) -> Unit,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LaunchTokens.palette
    val haptics = LocalHapticFeedback.current
    val fg = style.fgColorHex?.let { Color(it) } ?: palette.onSurface
    val accent = style.accentColorHex?.let { Color(it) } ?: palette.accent
    val bgColor = when (style.bgStyle) {
        WidgetBgStyle.SOLID -> palette.card.copy(alpha = 0.94f)
        WidgetBgStyle.OUTLINE -> Color.Transparent
        WidgetBgStyle.TRANSPARENT -> Color.Transparent
    }
    val borderColor = when {
        isEditMode -> accent
        style.bgStyle == WidgetBgStyle.OUTLINE -> fg.copy(alpha = 0.45f)
        style.bgStyle == WidgetBgStyle.TRANSPARENT -> Color.Transparent
        else -> palette.outline
    }
    val borderWidth = if (style.bgStyle == WidgetBgStyle.TRANSPARENT && !isEditMode) 0.dp else style.outlineThicknessDp.dp

    val minHeight = when (widget.rowSpan) {
        1 -> 100.dp
        2 -> 166.dp
        3 -> 228.dp
        else -> 284.dp
    }

    Box(modifier = modifier) {
        FlatCard(
            cornerRadius = style.cornerRadiusDp.dp,
            backgroundColor = bgColor,
            borderColor = borderColor,
            outlineWidth = borderWidth,
            modifier = Modifier
                .fillMaxWidth()
                .height(minHeight)
                .combinedClickable(
                    onClick = {},
                    onLongClick = {
                        if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressEdit()
                    }
                )
        ) {
            if (widget.isBuiltIn) {
                when (widget.builtInType) {
                    BuiltInWidgetType.CLOCK.name -> DotClockWidget(style, fg, accent)
                    BuiltInWidgetType.DATE.name -> DateWidget(style, fg, accent)
                    BuiltInWidgetType.WEATHER.name -> WeatherWidget(weather, style, fg, accent, onRefreshWeather)
                    BuiltInWidgetType.BATTERY.name -> BatteryWidget(batteryInfo, style, fg, accent)
                    BuiltInWidgetType.CALENDAR.name -> CalendarWidget(style, fg, accent)
                    BuiltInWidgetType.TODO.name -> TodoWidget(todos, style, fg, accent, onAddTodo, onToggleTodo, onDeleteTodo, onMoveTodo)
                    BuiltInWidgetType.NOTES.name -> {
                        val slot = style.noteIndex.coerceIn(0, 3)
                        val content = if (slot == 0) noteText else pinnedNotes.getOrElse(slot) { "" }
                        NotesWidget(
                            slot = slot,
                            noteText = content,
                            style = style,
                            fg = fg,
                            accent = accent,
                            onSave = { text ->
                                if (slot == 0) onSaveNote(text) else onSavePinnedNote(slot, text)
                            }
                        )
                    }
                    BuiltInWidgetType.STOPWATCH.name -> StopwatchWidget(
                        elapsedMs = stopwatchElapsedMs,
                        running = stopwatchRunning,
                        laps = stopwatchLaps,
                        style = style,
                        fg = fg,
                        accent = accent,
                        onToggle = onToggleStopwatch,
                        onReset = onResetStopwatch,
                        onLap = onLapStopwatch
                    )
                    BuiltInWidgetType.MUSIC.name -> MusicWidget(media, style, fg, accent)
                    BuiltInWidgetType.COUNTDOWN.name -> CountdownWidget(style, fg, accent)
                    BuiltInWidgetType.QUOTE.name -> QuoteWidget(style, fg, accent)
                    BuiltInWidgetType.STEPS.name -> StepsWidget(stepsCount, style, fg, accent)
                    BuiltInWidgetType.SYSTEM.name -> SystemUsageWidget(style, fg, accent)
                    BuiltInWidgetType.CONTACTS.name -> QuickContactsWidget(style, fg, accent)
                    else -> DotClockWidget(style, fg, accent)
                }
            } else {
                val context = LocalContext.current
                val host = appWidgetHost
                val awm = remember(context) { AppWidgetManager.getInstance(context) }
                val info = remember(widget.appWidgetId) { runCatching { awm.getAppWidgetInfo(widget.appWidgetId) }.getOrNull() }
                if (host != null && info != null) {
                    AndroidView(
                        factory = { ctx ->
                            host.createView(ctx, widget.appWidgetId, info).apply {
                                setAppWidget(widget.appWidgetId, info)
                            }
                        },
                        modifier = Modifier.fillMaxSize().padding(6.dp)
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Widget unavailable", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    }
                }
            }
        }

        if (isEditMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.inverseSurface),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onLongPressEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Widget settings", tint = palette.onInverseSurface, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = { onResize(if (widget.colSpan >= 4) -2 else 2, 0) }) {
                    Icon(
                        imageVector = if (widget.colSpan >= 4) Icons.Outlined.UnfoldLess else Icons.Outlined.UnfoldMore,
                        contentDescription = "Resize width",
                        tint = palette.onInverseSurface,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = { onResize(0, if (widget.rowSpan >= 3) -1 else 1) }) {
                    Icon(Icons.Outlined.Add, contentDescription = "Toggle height", tint = palette.onInverseSurface, modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.Close, contentDescription = "Remove widget", tint = accent, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun DotClockWidget(style: WidgetStyleConfig, fg: Color, accent: Color) {
    val palette = LaunchTokens.palette
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(style.clockShowSeconds) {
        while (true) {
            now = System.currentTimeMillis()
            delay(if (style.clockShowSeconds) 1000L else 1000L)
        }
    }
    val date = remember(now / 1000L) { Date(now) }
    val pattern = buildString {
        append(if (style.clockUse24h) "HH:mm" else "hh:mm")
        if (style.clockShowSeconds) append(":ss")
    }
    val timeStr = SimpleDateFormat(pattern, Locale.getDefault()).format(date)
    val amPm = SimpleDateFormat("a", Locale.getDefault()).format(date).uppercase()
    val weekdayStr = SimpleDateFormat("EEE", Locale.getDefault()).format(date).uppercase()
    val dateStr = SimpleDateFormat("dd MMM", Locale.getDefault()).format(date).uppercase()
    val secBlink = (now / 1000L) % 2L == 0L
    val dualStr = remember(now / 60_000L, style.clockDualZone, style.clockUse24h) {
        if (style.clockDualZone.isBlank()) null
        else runCatching {
            val fmt = SimpleDateFormat(if (style.clockUse24h) "HH:mm" else "hh:mm a", Locale.getDefault())
            fmt.timeZone = TimeZone.getTimeZone(style.clockDualZone)
            val short = style.clockDualZone.substringAfterLast('/').take(3).uppercase()
            "$short ${fmt.format(date)}"
        }.getOrNull()
    }

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
        DotGridBackground(modifier = Modifier.matchParentSize(), dotColor = palette.dotSubtle.copy(alpha = 0.45f))

        when (style.clockStyle) {
            ClockVisualStyle.ANALOG_DOT -> {
                val cal = Calendar.getInstance().apply { time = date }
                val hr = cal.get(Calendar.HOUR)
                val min = cal.get(Calendar.MINUTE)
                val sec = cal.get(Calendar.SECOND)
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Canvas(modifier = Modifier.size(106.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val rad = size.minDimension / 2f - 8f
                        for (i in 0 until 12) {
                            val a = (i * 30.0 - 90.0) * PI / 180.0
                            val dx = cx + (rad * cos(a)).toFloat()
                            val dy = cy + (rad * sin(a)).toFloat()
                            drawCircle(
                                color = if (i % 3 == 0) accent else fg.copy(alpha = 0.5f),
                                radius = if (i % 3 == 0) 3.8f else 2.2f,
                                center = Offset(dx, dy)
                            )
                        }
                        val hrA = ((hr + min / 60.0) * 30.0 - 90.0) * PI / 180.0
                        val minA = (min * 6.0 - 90.0) * PI / 180.0
                        drawLine(fg, Offset(cx, cy), Offset(cx + (rad * 0.52f * cos(hrA)).toFloat(), cy + (rad * 0.52f * sin(hrA)).toFloat()), strokeWidth = 5f, cap = StrokeCap.Round)
                        drawLine(fg, Offset(cx, cy), Offset(cx + (rad * 0.78f * cos(minA)).toFloat(), cy + (rad * 0.78f * sin(minA)).toFloat()), strokeWidth = 3f, cap = StrokeCap.Round)
                        if (style.clockShowSeconds) {
                            val secA = (sec * 6.0 - 90.0) * PI / 180.0
                            drawLine(accent, Offset(cx, cy), Offset(cx + (rad * 0.85f * cos(secA)).toFloat(), cy + (rad * 0.85f * sin(secA)).toFloat()), strokeWidth = 2f, cap = StrokeCap.Round)
                        }
                        drawCircle(accent, radius = 4f, center = Offset(cx, cy))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (style.clockShowWeekday) Text(weekdayStr, fontFamily = style.fontChoice.toFontFamily(), fontSize = (13f * style.fontScale.multiplier).sp, color = accent)
                        if (style.clockShowDate) Text(dateStr, fontFamily = style.fontChoice.toFontFamily(), fontSize = (15f * style.fontScale.multiplier).sp, color = fg)
                        if (dualStr != null) Text(dualStr, fontFamily = SpaceMonoFontFamily, fontSize = 11.sp, color = palette.muted)
                    }
                }
            }
            ClockVisualStyle.MINIMAL -> {
                Column(modifier = Modifier.align(Alignment.CenterStart), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = timeStr,
                            fontFamily = style.fontChoice.toFontFamily(),
                            fontWeight = FontWeight.Light,
                            fontSize = (42f * style.fontScale.multiplier).sp,
                            color = fg
                        )
                        if (style.clockShowAmPm) {
                            Text(amPm, fontFamily = SpaceMonoFontFamily, fontSize = 12.sp, color = accent, modifier = Modifier.padding(bottom = 8.dp))
                        }
                    }
                    val sub = listOfNotNull(
                        if (style.clockShowWeekday) weekdayStr else null,
                        if (style.clockShowDate) dateStr else null,
                        dualStr
                    ).joinToString(" · ")
                    if (sub.isNotEmpty()) Text(sub, style = MaterialTheme.typography.labelMedium, color = palette.muted)
                }
            }
            ClockVisualStyle.DIGITAL_DOT -> {
                Column(modifier = Modifier.align(Alignment.CenterStart), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DotMatrixText(
                            text = timeStr,
                            dotSize = (if (style.clockShowSeconds) style.dotSizeDp * 0.72f else style.dotSizeDp).coerceIn(2.6f, 7f).dp,
                            dotGap = style.dotSpacingDp.coerceIn(0.8f, 3f).dp,
                            charGap = 5.dp,
                            color = fg,
                            accentCharIndices = if (secBlink) setOf(2, 5) else emptySet(),
                            accentColor = accent,
                            squareDots = style.dotShape == DotShapeStyle.SQUARE
                        )
                        if (style.clockShowAmPm) {
                            Text(amPm, fontFamily = SpaceMonoFontFamily, fontSize = 11.sp, color = accent, modifier = Modifier.padding(bottom = 2.dp))
                        }
                    }
                    val sub = listOfNotNull(
                        if (style.clockShowWeekday) weekdayStr else null,
                        if (style.clockShowDate) dateStr else null,
                        dualStr
                    ).joinToString(" · ")
                    if (sub.isNotEmpty()) {
                        Text(sub, style = MaterialTheme.typography.labelLarge, fontFamily = style.fontChoice.toFontFamily(), color = palette.muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun DateWidget(style: WidgetStyleConfig, fg: Color, accent: Color) {
    val palette = LaunchTokens.palette
    val now = remember { Date() }
    val dayNum = SimpleDateFormat("dd", Locale.getDefault()).format(now)
    val month = SimpleDateFormat("MMM", Locale.getDefault()).format(now).uppercase()
    val weekday = SimpleDateFormat("EEEE", Locale.getDefault()).format(now).uppercase()

    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        DotMatrixText(
            text = dayNum,
            dotSize = style.dotSizeDp.coerceIn(3f, 5.8f).dp,
            dotGap = style.dotSpacingDp.coerceIn(0.8f, 2.2f).dp,
            color = fg,
            squareDots = style.dotShape == DotShapeStyle.SQUARE
        )
        Column(horizontalAlignment = Alignment.End) {
            Text(month, fontFamily = SpaceMonoFontFamily, fontSize = 13.sp, color = accent)
            Text(weekday, fontFamily = style.fontChoice.toFontFamily(), fontSize = 9.sp, color = palette.muted, maxLines = 1)
        }
    }
}

@Composable
private fun WeatherWidget(
    weather: WeatherState,
    style: WidgetStyleConfig,
    fg: Color,
    accent: Color,
    onRefresh: () -> Unit
) {
    val palette = LaunchTokens.palette
    fun fmt(c: Int?): String {
        if (c == null) return "--°"
        return if (style.weatherUseFahrenheit) "${((c * 9f / 5f) + 32f).roundToInt()}°F" else "$c°"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onRefresh)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DotMatrixWeatherIcon(weather.conditionCode, color = fg, accentColor = accent, dotSize = 2.6.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(weather.city.uppercase(), style = MaterialTheme.typography.labelSmall, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(fmt(weather.tempC), fontFamily = style.fontChoice.toFontFamily(), fontSize = (22f * style.fontScale.multiplier).sp, color = fg)
                }
                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh weather", tint = palette.muted, modifier = Modifier.size(14.dp))
            }

            val meta = buildList {
                if (style.weatherShowFeelsLike && weather.feelsLikeC != null) add("FEELS ${fmt(weather.feelsLikeC)}")
                if (style.weatherShowHumidity && weather.humidityPct != null) add("HUM ${weather.humidityPct}%")
                if (style.weatherShowWind && weather.windKph != null) add("${weather.windKph}KM/H")
            }.joinToString(" · ")
            if (meta.isNotEmpty()) {
                Text(meta, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            } else {
                Text(if (weather.isLoading) "UPDATING..." else weather.conditionLabel.uppercase(), style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = palette.muted, maxLines = 1)
            }

            if (style.weatherShowForecast && weather.forecast.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    weather.forecast.take(5).forEach { f ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(f.dayLabel, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = palette.muted)
                            Text(fmt(f.highC), fontFamily = SpaceMonoFontFamily, fontSize = 9.sp, color = fg)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BatteryWidget(
    batteryInfo: Pair<Int, Boolean>,
    style: WidgetStyleConfig,
    fg: Color,
    accent: Color
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val (pct, charging) = batteryInfo
    val btNames = remember(style.batteryShowBluetooth) {
        if (style.batteryShowBluetooth) DeviceTelemetryHelper.getConnectedBluetoothNames(context) else emptyList()
    }
    val estText = when {
        charging && pct < 100 -> "~${((100 - pct) * 0.7f).roundToInt().coerceAtLeast(3)}m left"
        charging -> "Full"
        else -> "~${(pct * 0.14f).roundToInt().coerceAtLeast(1)}h left"
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (charging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                    contentDescription = "Battery",
                    tint = if (charging || pct <= 20) accent else fg,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(if (charging) "CHARGING" else "BATTERY", style = MaterialTheme.typography.labelSmall, color = palette.muted)
            }
            if (style.batteryShowEstimate) {
                Text(estText, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = palette.muted)
            }
        }

        when (style.batteryStyle) {
            BatteryVisualStyle.RING -> {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(44.dp)) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawArc(palette.outline, -90f, 360f, false, style = Stroke(width = 5f, cap = StrokeCap.Round))
                            drawArc(if (pct <= 20 || charging) accent else fg, -90f, 360f * (pct / 100f), false, style = Stroke(width = 5f, cap = StrokeCap.Round))
                        }
                        Text("$pct", fontFamily = SpaceMonoFontFamily, fontSize = 11.sp, color = fg)
                    }
                    if (btNames.isNotEmpty()) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Bluetooth, null, tint = accent, modifier = Modifier.size(12.dp))
                                Text(" ${btNames.first()}", style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    } else {
                        Text("$pct%", fontFamily = style.fontChoice.toFontFamily(), fontSize = 20.sp, color = fg)
                    }
                }
            }
            BatteryVisualStyle.PERCENT -> {
                Text("$pct%", fontFamily = style.fontChoice.toFontFamily(), fontSize = (24f * style.fontScale.multiplier).sp, color = fg)
                if (btNames.isNotEmpty()) {
                    Text("BT · ${btNames.joinToString(", ")}", style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = accent, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            BatteryVisualStyle.DOT_BAR -> {
                Text("$pct%", fontFamily = style.fontChoice.toFontFamily(), fontSize = (22f * style.fontScale.multiplier).sp, color = fg)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
                    val totalDots = 10
                    val lit = (pct * totalDots) / 100
                    for (i in 0 until totalDots) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(5.dp)
                                .clip(if (style.dotShape == DotShapeStyle.SQUARE) RoundedCornerShape(1.dp) else CircleShape)
                                .background(
                                    when {
                                        i < lit && (pct <= 20 || charging) -> accent
                                        i < lit -> fg
                                        else -> palette.outline
                                    }
                                )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarWidget(style: WidgetStyleConfig, fg: Color, accent: Color) {
    val palette = LaunchTokens.palette
    val cal = remember { Calendar.getInstance() }
    val today = cal.get(Calendar.DAY_OF_MONTH)
    val monthTitle = remember { SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time).uppercase() }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.CalendarToday, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
                Text(monthTitle, style = MaterialTheme.typography.labelMedium, fontFamily = style.fontChoice.toFontFamily(), color = fg)
            }
            Text(style.calendarFilter, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = palette.muted)
        }

        if (style.calendarStyle == CalendarVisualStyle.UPCOMING) {
            val sampleEvents = remember(style.calendarFilter) {
                listOf(
                    "TODAY · 14:00" to "Design review",
                    "TMRW · 09:30" to "Focus block",
                    "FRI · 17:00" to "Weekly wrap"
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sampleEvents.forEachIndexed { idx, (whenStr, title) ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(if (idx == 0) accent else fg))
                        Text(whenStr, fontFamily = SpaceMonoFontFamily, fontSize = 9.sp, color = palette.muted)
                        Text(title, style = MaterialTheme.typography.bodySmall, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        } else {
            val headers = if (style.calendarStartMonday) listOf("M", "T", "W", "T", "F", "S", "S") else listOf("S", "M", "T", "W", "T", "F", "S")
            val firstDay = remember(style.calendarStartMonday) {
                val c = Calendar.getInstance()
                c.set(Calendar.DAY_OF_MONTH, 1)
                val dow = c.get(Calendar.DAY_OF_WEEK) // 1=Sun..7=Sat
                if (style.calendarStartMonday) (dow + 5) % 7 else dow - 1
            }
            val maxDays = remember { cal.getActualMaximum(Calendar.DAY_OF_MONTH) }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    headers.forEach { h ->
                        Text(h, fontFamily = SpaceMonoFontFamily, fontSize = 8.sp, color = palette.muted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                    }
                }
                val cells = List(firstDay) { 0 } + (1..maxDays).toList()
                cells.chunked(7).take(5).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (i in 0..6) {
                            val d = week.getOrElse(i) { 0 }
                            val isToday = d == today
                            Box(modifier = Modifier.weight(1f).height(17.dp), contentAlignment = Alignment.Center) {
                                if (d > 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(if (isToday) accent else Color.Transparent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "$d",
                                            fontFamily = SpaceMonoFontFamily,
                                            fontSize = 8.sp,
                                            color = if (isToday) Color.White else fg
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodoWidget(
    todos: List<TodoEntity>,
    style: WidgetStyleConfig,
    fg: Color,
    accent: Color,
    onAddTodo: (String) -> Unit,
    onToggleTodo: (Long, Boolean) -> Unit,
    onDeleteTodo: (Long) -> Unit,
    onMoveTodo: (Long, Boolean) -> Unit
) {
    val palette = LaunchTokens.palette
    var draft by remember { mutableStateOf("") }
    val pendingCount = remember(todos) { todos.count { !it.done } }
    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("TO-DO", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            if (style.todoShowCountBadge) {
                Spacer(Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (pendingCount > 0) accent else palette.outline)
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text("$pendingCount", fontFamily = SpaceMonoFontFamily, fontSize = 9.sp, color = Color.White)
                }
            }
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = draft,
                onValueChange = { draft = it },
                singleLine = true,
                textStyle = TextStyle(fontFamily = style.fontChoice.toFontFamily(), fontSize = (13f * style.fontScale.multiplier).sp, color = fg),
                cursorBrush = SolidColor(accent),
                decorationBox = { inner ->
                    Box(Modifier.fillMaxWidth()) {
                        if (draft.isEmpty()) Text("Add task...", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        inner()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                if (draft.isNotBlank()) {
                    onAddTodo(draft)
                    draft = ""
                }
            }) {
                Icon(Icons.Outlined.Add, contentDescription = "Add task", tint = accent, modifier = Modifier.size(18.dp))
            }
        }
        todos.take(4).forEachIndexed { idx, todo ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleTodo(todo.id, !todo.done) }
                    .padding(vertical = 2.dp)
            ) {
                Icon(
                    imageVector = if (todo.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = null,
                    tint = if (todo.done) accent else palette.muted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = todo.text,
                    fontFamily = style.fontChoice.toFontFamily(),
                    fontSize = (12f * style.fontScale.multiplier).sp,
                    textDecoration = if (todo.done && style.todoStrikethrough) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (todo.done) palette.muted else fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (idx > 0) {
                    Icon(
                        imageVector = Icons.Outlined.ArrowUpward,
                        contentDescription = "Move up",
                        tint = palette.muted,
                        modifier = Modifier.size(14.dp).clickable { onMoveTodo(todo.id, true) }
                    )
                    Spacer(Modifier.width(4.dp))
                }
                if (idx < todos.lastIndex) {
                    Icon(
                        imageVector = Icons.Outlined.ArrowDownward,
                        contentDescription = "Move down",
                        tint = palette.muted,
                        modifier = Modifier.size(14.dp).clickable { onMoveTodo(todo.id, false) }
                    )
                    Spacer(Modifier.width(4.dp))
                }
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete",
                    tint = palette.muted,
                    modifier = Modifier.size(14.dp).clickable { onDeleteTodo(todo.id) }
                )
            }
        }
    }
}

@Composable
private fun NotesWidget(
    slot: Int,
    noteText: String,
    style: WidgetStyleConfig,
    fg: Color,
    accent: Color,
    onSave: (String) -> Unit
) {
    val palette = LaunchTokens.palette
    val textColor = style.noteTextColorHex?.let { Color(it) } ?: fg
    var draft by remember(slot, noteText) { mutableStateOf(noteText) }
    Column(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("NOTE ${slot + 1}", style = MaterialTheme.typography.labelSmall, color = accent)
            Text("PINNED", style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = palette.muted)
        }
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = draft,
            onValueChange = {
                draft = it
                onSave(it)
            },
            textStyle = TextStyle(
                fontFamily = style.fontChoice.toFontFamily(),
                fontSize = (13f * style.fontScale.multiplier).sp,
                color = textColor
            ),
            cursorBrush = SolidColor(accent),
            decorationBox = { inner ->
                Box(Modifier.fillMaxSize()) {
                    if (draft.isEmpty()) Text("Tap to write...", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    inner()
                }
            },
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun StopwatchWidget(
    elapsedMs: Long,
    running: Boolean,
    laps: List<Long>,
    style: WidgetStyleConfig,
    fg: Color,
    accent: Color,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onLap: () -> Unit
) {
    val palette = LaunchTokens.palette
    val totalSec = elapsedMs / 1000
    val mins = totalSec / 60
    val secs = totalSec % 60
    val text = String.format(Locale.US, "%02d:%02d", mins, secs)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (running) "RUNNING" else "STOPWATCH", style = MaterialTheme.typography.labelSmall, color = if (running) accent else palette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (running) Text("LAP", style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.clickable(onClick = onLap))
                Text("RESET", style = MaterialTheme.typography.labelSmall, color = palette.muted, modifier = Modifier.clickable(onClick = onReset))
            }
        }
        DotMatrixText(
            text = text,
            dotSize = style.dotSizeDp.coerceIn(2.6f, 4.6f).dp,
            dotGap = style.dotSpacingDp.coerceIn(0.8f, 2f).dp,
            charGap = 4.dp,
            color = fg,
            accentCharIndices = if (running) setOf(2) else emptySet(),
            accentColor = accent,
            squareDots = style.dotShape == DotShapeStyle.SQUARE
        )
        if (laps.isNotEmpty()) {
            val l0 = laps.first() / 1000
            Text(
                text = "LAP ${laps.size}: ${String.format(Locale.US, "%02d:%02d", l0 / 60, l0 % 60)}",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 8.sp,
                color = palette.muted
            )
        }
    }
}

@Composable
private fun MusicWidget(media: MediaTrackState, style: WidgetStyleConfig, fg: Color, accent: Color) {
    val palette = LaunchTokens.palette
    if (style.musicStyle == MusicVisualStyle.FULL) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(palette.elevated).border(1.dp, palette.outline, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.MusicNote, null, tint = if (media.isPlaying) accent else palette.muted, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(media.title, fontFamily = style.fontChoice.toFontFamily(), fontSize = 14.sp, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(media.artist, style = MaterialTheme.typography.labelSmall, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { LaunchNotificationListenerService.skipPrevious() }) {
                    Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous", tint = fg)
                }
                Surface(
                    onClick = { LaunchNotificationListenerService.playPause() },
                    shape = CircleShape,
                    color = if (media.isPlaying) accent else palette.inverseSurface,
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(if (media.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = "Play or pause", tint = if (media.isPlaying) Color.White else palette.onInverseSurface)
                    }
                }
                IconButton(onClick = { LaunchNotificationListenerService.skipNext() }) {
                    Icon(Icons.Outlined.SkipNext, contentDescription = "Next", tint = fg)
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = if (media.isPlaying) accent else palette.muted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(media.title, fontFamily = style.fontChoice.toFontFamily(), fontSize = 13.sp, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(media.artist, style = MaterialTheme.typography.labelSmall, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { LaunchNotificationListenerService.skipPrevious() }) {
                Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous", tint = fg, modifier = Modifier.size(18.dp))
            }
            IconButton(onClick = { LaunchNotificationListenerService.playPause() }) {
                Icon(if (media.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = "Play or pause", tint = fg, modifier = Modifier.size(22.dp))
            }
            IconButton(onClick = { LaunchNotificationListenerService.skipNext() }) {
                Icon(Icons.Outlined.SkipNext, contentDescription = "Next", tint = fg, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun CountdownWidget(style: WidgetStyleConfig, fg: Color, accent: Color) {
    val palette = LaunchTokens.palette
    val daysLeft = ((style.countdownTargetMillis - System.currentTimeMillis()) / 86_400_000L).coerceAtLeast(0L)
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(Icons.Outlined.Event, null, tint = accent, modifier = Modifier.size(13.dp))
            Text(style.countdownTitle.uppercase(), style = MaterialTheme.typography.labelSmall, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            DotMatrixText(
                text = daysLeft.toString().padStart(2, '0'),
                dotSize = style.dotSizeDp.coerceIn(2.6f, 4.4f).dp,
                dotGap = style.dotSpacingDp.coerceIn(0.8f, 1.8f).dp,
                color = fg,
                squareDots = style.dotShape == DotShapeStyle.SQUARE
            )
            Text("DAYS", style = MaterialTheme.typography.labelSmall, color = accent, modifier = Modifier.padding(bottom = 2.dp))
        }
    }
}

@Composable
private fun QuoteWidget(style: WidgetStyleConfig, fg: Color, accent: Color) {
    val palette = LaunchTokens.palette
    val dayOfYear = remember { Calendar.getInstance().get(Calendar.DAY_OF_YEAR) }
    val quote = DAILY_QUOTES[dayOfYear % DAILY_QUOTES.size]
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(Icons.Outlined.FormatQuote, null, tint = accent, modifier = Modifier.size(22.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(quote, fontFamily = style.fontChoice.toFontFamily(), fontSize = (12f * style.fontScale.multiplier).sp, color = fg, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("DAILY SIGNAL", style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = palette.muted)
        }
    }
}

@Composable
private fun StepsWidget(stepsCount: Int, style: WidgetStyleConfig, fg: Color, accent: Color) {
    val palette = LaunchTokens.palette
    val goal = 10_000
    val frac = (stepsCount.toFloat() / goal).coerceIn(0f, 1f)
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Outlined.DirectionsWalk, null, tint = accent, modifier = Modifier.size(14.dp))
            Text("STEPS", style = MaterialTheme.typography.labelSmall, color = palette.muted)
        }
        Text("$stepsCount", fontFamily = style.fontChoice.toFontFamily(), fontSize = (20f * style.fontScale.multiplier).sp, color = fg)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.fillMaxWidth()) {
            val total = 10
            val lit = (frac * total).roundToInt()
            repeat(total) { i ->
                Box(
                    Modifier.weight(1f).height(4.dp).clip(CircleShape)
                        .background(if (i < lit) accent else palette.outline)
                )
            }
        }
    }
}

@Composable
private fun SystemUsageWidget(style: WidgetStyleConfig, fg: Color, accent: Color) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val usage = remember { DeviceTelemetryHelper.getSystemUsage(context) }
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(Icons.Outlined.Memory, null, tint = accent, modifier = Modifier.size(13.dp))
            Text("SYSTEM", style = MaterialTheme.typography.labelSmall, color = palette.muted)
        }
        UsageBar("RAM", "${usage.ramPct}%", usage.ramPct / 100f, fg, accent)
        UsageBar("ROM", "${usage.storagePct}%", usage.storagePct / 100f, fg, accent)
    }
}

@Composable
private fun UsageBar(label: String, value: String, fraction: Float, fg: Color, accent: Color) {
    val palette = LaunchTokens.palette
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontFamily = SpaceMonoFontFamily, fontSize = 8.sp, color = palette.muted)
            Text(value, fontFamily = SpaceMonoFontFamily, fontSize = 8.sp, color = fg)
        }
        Box(modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(palette.outline)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.04f, 1f))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(if (fraction > 0.85f) accent else fg)
            )
        }
    }
}

@Composable
private fun QuickContactsWidget(style: WidgetStyleConfig, fg: Color, accent: Color) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val entries = remember(style.quickContactsCsv) {
        style.quickContactsCsv.split(",")
            .mapNotNull { token ->
                val parts = token.split(":")
                if (parts.size >= 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    parts[0].trim() to parts[1].trim()
                } else null
            }.take(4)
    }
    Row(
        modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (entries.isEmpty()) {
            Icon(Icons.Outlined.Person, null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Long-press to add 4 quick contacts", style = MaterialTheme.typography.labelSmall, color = palette.muted)
        } else {
            entries.forEach { (name, phone) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { SystemControlHelper.dialContact(context, phone) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(palette.elevated)
                            .border(1.dp, palette.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Phone, contentDescription = "Call $name", tint = fg, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(name.take(8).uppercase(), fontFamily = style.fontChoice.toFontFamily(), fontSize = 9.sp, color = fg, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun WidgetPickerScreen(
    onAddBuiltIn: (BuiltInWidgetType) -> Unit,
    onPickSystemWidget: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LaunchTokens.palette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        DotGridBackground(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("WIDGETS", style = MaterialTheme.typography.headlineMedium, fontFamily = SpaceMonoFontFamily, color = palette.onSurface)
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.onSurface)
                }
            }
            Spacer(Modifier.height(14.dp))

            FlatCard(
                cornerRadius = 24.dp,
                backgroundColor = palette.inverseSurface,
                borderColor = palette.inverseSurface,
                onClick = onPickSystemWidget,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("ANDROID WIDGETS", style = MaterialTheme.typography.labelLarge, color = palette.onInverseSurface)
                        Text("Add any installed app widget with resize handles", style = MaterialTheme.typography.bodyMedium, color = palette.onInverseSurface.copy(alpha = 0.7f))
                    }
                    Icon(Icons.Outlined.Add, contentDescription = "Add system widget", tint = palette.onInverseSurface)
                }
            }

            Spacer(Modifier.height(18.dp))
            SectionHeader("BUILT-IN DOT-MATRIX WIDGETS (${BuiltInWidgetType.entries.size})", accentDot = true)
            Spacer(Modifier.height(10.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(BuiltInWidgetType.entries) { type ->
                    FlatCard(
                        cornerRadius = 22.dp,
                        onClick = { onAddBuiltIn(type) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(type.label.uppercase(), style = MaterialTheme.typography.titleMedium, fontFamily = SpaceMonoFontFamily, color = palette.onSurface)
                                Text("${type.defaultColSpan}×${type.defaultRowSpan} · LONG-PRESS TO CUSTOMIZE", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                            }
                            Surface(
                                shape = CircleShape,
                                color = palette.elevated,
                                border = BorderStroke(1.dp, palette.outline),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Add ${type.label}", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
