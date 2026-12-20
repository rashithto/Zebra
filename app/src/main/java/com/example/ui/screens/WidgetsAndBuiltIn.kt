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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Timer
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
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.BatteryVisualStyle
import com.example.data.BuiltInWidgetType
import com.example.data.CalendarVisualStyle
import com.example.data.CaptureItem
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
import com.example.services.AwayTimeState
import com.example.services.AwayTimeTracker
import com.example.services.DeviceTelemetryHelper
import com.example.services.LaunchNotificationListenerService
import com.example.services.SystemControlHelper
import androidx.compose.material.icons.outlined.FlashlightOff
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.FiberManualRecord
import com.example.ui.components.DotGridBackground
import com.example.ui.components.DotMatrixText
import com.example.ui.components.DotMatrixWeatherIcon
import com.example.ui.components.FlatCard
import com.example.ui.components.FrostedCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.styledSurface
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.GeistFontFamily
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.OffWhiteSurface
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SignalRed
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

@androidx.compose.runtime.Immutable
data class WidgetCallbacks(
    val onLongPressEdit: () -> Unit,
    val onResize: (Int, Int) -> Unit,
    val onDuplicate: () -> Unit = {},
    val onRemove: () -> Unit,
    val onRefreshWeather: () -> Unit,
    val onAddTodo: (String) -> Unit,
    val onToggleTodo: (Long, Boolean) -> Unit,
    val onDeleteTodo: (Long) -> Unit,
    val onMoveTodo: (Long, Boolean) -> Unit,
    val onSaveNote: (String) -> Unit,
    val onSavePinnedNote: (Int, String) -> Unit,
    val onToggleStopwatch: () -> Unit,
    val onResetStopwatch: () -> Unit,
    val onLapStopwatch: () -> Unit,
    val onOpenAwayTime: () -> Unit = {},
    val onOpenCapture: () -> Unit = {}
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
    awayState: AwayTimeState,
    captures: List<CaptureItem>,
    callbacks: WidgetCallbacks,
    modifier: Modifier = Modifier,
    stackWidgetTypesCsv: String? = null
) {
    val onLongPressEdit = callbacks.onLongPressEdit
    val onResize = callbacks.onResize
    val onDuplicate = callbacks.onDuplicate
    val onRemove = callbacks.onRemove
    val onRefreshWeather = callbacks.onRefreshWeather
    val onAddTodo = callbacks.onAddTodo
    val onToggleTodo = callbacks.onToggleTodo
    val onDeleteTodo = callbacks.onDeleteTodo
    val onMoveTodo = callbacks.onMoveTodo
    val onSaveNote = callbacks.onSaveNote
    val onSavePinnedNote = callbacks.onSavePinnedNote
    val onToggleStopwatch = callbacks.onToggleStopwatch
    val onResetStopwatch = callbacks.onResetStopwatch
    val onLapStopwatch = callbacks.onLapStopwatch
    val onOpenAwayTime = callbacks.onOpenAwayTime
    val onOpenCapture = callbacks.onOpenCapture
    val palette = LaunchTokens.palette
    val haptics = LocalHapticFeedback.current
    val fg = style.fgColorHex?.let { Color(it) } ?: palette.onSurface
    val accent = style.accentColorHex?.let { Color(it) } ?: palette.accent
    val effectiveAlpha = style.bgOpacity.coerceIn(0f, 1f)
    val isTextStatus = widget.isBuiltIn && widget.builtInType == BuiltInWidgetType.TEXT_STATUS.name
    val isRoundButton = widget.isBuiltIn && widget.builtInType == BuiltInWidgetType.TORCH_BUTTON.name
    val bgColor = when {
        isTextStatus -> Color.Transparent
        style.bgStyle == WidgetBgStyle.SOLID -> palette.frostedCard.copy(alpha = if (effectiveAlpha > 0f) effectiveAlpha else 0.86f)
        style.bgStyle == WidgetBgStyle.OUTLINE -> palette.frostedCard.copy(alpha = effectiveAlpha * 0.45f)
        else -> palette.frostedCard.copy(alpha = if (effectiveAlpha > 0f) effectiveAlpha else 0.58f)
    }
    val borderColor = when {
        isEditMode -> accent
        isTextStatus -> Color.Transparent
        style.bgStyle == WidgetBgStyle.OUTLINE -> fg.copy(alpha = 0.35f)
        else -> palette.frostedOutline
    }
    val borderWidth = if (isTextStatus && !isEditMode) 0.dp else if (isRoundButton) 0.dp else style.outlineThicknessDp.coerceAtLeast(1f).dp
    val cornerRadius = when {
        isRoundButton -> 100.dp
        widget.rowSpan >= 2 && widget.colSpan >= 4 -> palette.bigCardRadius
        else -> style.cornerRadiusDp.coerceAtLeast(24).dp
    }

    val isWeather = widget.isBuiltIn && widget.builtInType == BuiltInWidgetType.WEATHER.name
    val isClock = widget.isBuiltIn && (
        widget.builtInType == BuiltInWidgetType.CLOCK.name ||
            widget.builtInType == BuiltInWidgetType.ANALOG_CLOCK.name ||
            widget.builtInType == BuiltInWidgetType.CALM_CLOCK.name ||
            widget.builtInType == BuiltInWidgetType.OUTLINE_CLOCK.name
        )
    val minHeight = when {
        isWeather && widget.rowSpan == 1 && style.weatherShowForecast -> 122.dp
        isClock && widget.rowSpan == 2 -> 132.dp
        widget.rowSpan == 1 -> 98.dp
        widget.rowSpan == 2 -> 162.dp
        widget.rowSpan == 3 -> 228.dp
        else -> 284.dp
    }

    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(minHeight)
                .then(
                    if (isRoundButton) Modifier.clip(CircleShape)
                    else Modifier.styledSurface(
                        cornerRadiusDp = cornerRadius.value.toInt(),
                        baseBackground = if (isTextStatus) Color.Transparent else bgColor,
                        outlineColor = borderColor,
                        outlineWidth = borderWidth,
                        isInteracting = false
                    )
                )
                .combinedClickable(
                    onClick = {},
                    onLongClick = {
                        if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongPressEdit()
                    }
                )
        ) {
            if (widget.isBuiltIn) {
                @Composable
                fun renderBuiltInType(typeName: String?) {
                    val scrollable = settings.scrollableWidgetsEnabled &&
                        typeName != BuiltInWidgetType.TODO.name &&
                        typeName != BuiltInWidgetType.CAPTURE.name &&
                        typeName != BuiltInWidgetType.GAME_2048.name &&
                        typeName != BuiltInWidgetType.GAME_TICTACTOE.name &&
                        typeName != BuiltInWidgetType.GAME_REACTION.name &&
                        typeName != BuiltInWidgetType.PHOTOS.name
                    val bodyMod = if (scrollable) {
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    } else {
                        Modifier.fillMaxSize()
                    }
                    Box(modifier = bodyMod) {
                        when (typeName) {
                            BuiltInWidgetType.TEXT_STATUS.name -> TextStatusWidget(settings, weather, style, fg, accent)
                            BuiltInWidgetType.CLOCK.name -> DotClockWidget(style, fg, accent, weather = weather, batteryInfo = batteryInfo)
                            BuiltInWidgetType.ANALOG_CLOCK.name -> AnalogClockWidget(style, fg, accent)
                            BuiltInWidgetType.CALM_CLOCK.name -> CalmRadialClockWidget(fg, accent)
                            BuiltInWidgetType.OUTLINE_CLOCK.name -> OutlineClockWidget(fg, accent)
                            BuiltInWidgetType.DATE.name -> DateWidget(style, fg, accent)
                            BuiltInWidgetType.WEATHER.name -> WeatherWidget(weather, style, fg, accent, onRefreshWeather)
                            BuiltInWidgetType.BATTERY.name -> BatteryWidget(batteryInfo, style, fg, accent)
                            BuiltInWidgetType.CALENDAR.name -> {
                                if (style.calendarStyle == com.example.data.CalendarVisualStyle.UPCOMING) {
                                    EnhancedCalendarWidget(fg = fg, accent = accent)
                                } else {
                                    CalendarWidget(style, fg, accent)
                                }
                            }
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
                            BuiltInWidgetType.RECORD_PILL.name -> VoiceNotesWidget(fg = fg, accent = accent)
                            BuiltInWidgetType.TORCH_BUTTON.name -> TorchCircleWidget(fg = fg, accent = accent)
                            BuiltInWidgetType.MUSIC.name -> EnhancedMusicWidget(media, fg, accent, settings.onlineAlbumArtEnabled)
                            BuiltInWidgetType.COUNTDOWN.name -> CountdownWidget(style, fg, accent)
                            BuiltInWidgetType.AWAY_TIME.name -> AwayTimeWidget(awayState, style, fg, accent, onOpenAwayTime)
                            BuiltInWidgetType.CAPTURE.name -> CaptureWidget(captures, style, fg, accent, onOpenCapture)
                            BuiltInWidgetType.QUOTE.name -> QuoteWidget(style, fg, accent)
                            BuiltInWidgetType.STEPS.name -> StepsWidget(stepsCount, style, fg, accent)
                            BuiltInWidgetType.SYSTEM.name -> EnhancedSystemWidget(batteryInfo, fg, accent)
                            BuiltInWidgetType.CONTACTS.name -> QuickContactsWidget(style, fg, accent)
                            BuiltInWidgetType.TYPOGRAPHIC_CLOCK.name -> TypographicClockWidget(fg = fg, accent = accent)
                            BuiltInWidgetType.PHOTOS.name -> PhotosWidget(fg = fg, accent = accent, widgetId = widget.id)
                            BuiltInWidgetType.GAME_2048.name -> Game2048Widget(fg = fg, accent = accent)
                            BuiltInWidgetType.GAME_REACTION.name -> ReactionTesterWidget(fg = fg, accent = accent)
                            BuiltInWidgetType.GAME_TICTACTOE.name -> TicTacToeWidget(fg = fg, accent = accent)
                            else -> DotClockWidget(style, fg, accent, weather = weather, batteryInfo = batteryInfo)
                        }
                    }
                }

                val stackList = remember(widget.builtInType, stackWidgetTypesCsv, settings.stackWidgetsEnabled) {
                    if (!settings.stackWidgetsEnabled) listOfNotNull(widget.builtInType)
                    else {
                        val extras = stackWidgetTypesCsv.orEmpty()
                            .split(",")
                            .map { it.trim() }
                            .filter { it.isNotEmpty() }
                        (listOfNotNull(widget.builtInType) + extras).distinct().take(5)
                    }
                }

                if (stackList.size >= 2) {
                    val stackPagerState = rememberPagerState(pageCount = { stackList.size })
                    LaunchedEffect(settings.stackAutoRotateEnabled, stackList.size) {
                        if (settings.stackAutoRotateEnabled && stackList.size >= 2) {
                            while (true) {
                                delay(6000L)
                                val next = (stackPagerState.currentPage + 1) % stackList.size
                                runCatching { stackPagerState.animateScrollToPage(next) }
                            }
                        }
                    }
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (settings.stackVerticalSwipeEnabled) {
                            VerticalPager(
                                state = stackPagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { idx ->
                                renderBuiltInType(stackList[idx])
                            }
                        } else {
                            HorizontalPager(
                                state = stackPagerState,
                                modifier = Modifier.fillMaxSize()
                            ) { idx ->
                                renderBuiltInType(stackList[idx])
                            }
                        }
                        if (settings.stackVerticalSwipeEnabled) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .padding(end = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                repeat(stackList.size) { i ->
                                    Box(
                                        modifier = Modifier
                                            .size(if (i == stackPagerState.currentPage) 6.dp else 4.dp)
                                            .clip(CircleShape)
                                            .background(if (i == stackPagerState.currentPage) accent else fg.copy(alpha = 0.35f))
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                repeat(stackList.size) { i ->
                                    Box(
                                        modifier = Modifier
                                            .size(if (i == stackPagerState.currentPage) 6.dp else 4.dp)
                                            .clip(CircleShape)
                                            .background(if (i == stackPagerState.currentPage) accent else fg.copy(alpha = 0.35f))
                                    )
                                }
                            }
                        }
                    }
                } else {
                    renderBuiltInType(widget.builtInType)
                }
            } else {
                val context = LocalContext.current
                val host = appWidgetHost
                val awm = remember(context) { AppWidgetManager.getInstance(context) }
                val info = remember(widget.appWidgetId) { runCatching { awm.getAppWidgetInfo(widget.appWidgetId) }.getOrNull() }
                if (host != null && info != null) {
                    AndroidView(
                        factory = { ctx ->
                            runCatching {
                                host.createView(ctx, widget.appWidgetId, info).apply {
                                    setAppWidget(widget.appWidgetId, info)
                                }
                            }.getOrElse {
                                android.widget.TextView(ctx).apply {
                                    text = "Widget unavailable"
                                    gravity = android.view.Gravity.CENTER
                                    setTextColor(android.graphics.Color.GRAY)
                                }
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
            // 4 dot resize handles on corners
            val dotMod = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(accent)
                .border(1.5.dp, Color.White, CircleShape)
            Box(modifier = Modifier.align(Alignment.TopStart).padding(2.dp).then(dotMod))
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .then(dotMod)
                    .clickable { onResize(if (widget.colSpan >= 4) -2 else 2, 0) }
            )
            Box(modifier = Modifier.align(Alignment.BottomStart).padding(2.dp).then(dotMod))
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(2.dp)
                    .then(dotMod)
                    .clickable { onResize(if (widget.colSpan >= 4) -2 else 2, if (widget.rowSpan >= 2) -1 else 1) }
            )
            // Mini toolbar: Settings, Duplicate, Remove
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.inverseSurface),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onLongPressEdit) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Widget settings", tint = palette.onInverseSurface, modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onDuplicate) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate widget", tint = palette.onInverseSurface, modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.Close, contentDescription = "Remove widget", tint = accent, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun rememberVisibleNowMillis(tickMs: Long = 1000L): Long {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lifecycleOwner, tickMs) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (true) {
                now = System.currentTimeMillis()
                delay(tickMs.coerceAtLeast(1000L))
            }
        }
    }
    return now
}

@Composable
private fun DotClockWidget(
    style: WidgetStyleConfig,
    fg: Color,
    accent: Color,
    weather: WeatherState = WeatherState(),
    batteryInfo: Pair<Int, Boolean> = 0 to false
) {
    val palette = LaunchTokens.palette
    val now = rememberVisibleNowMillis(1000L)
    val date = remember(now / 1000L) { Date(now) }
    val pattern = remember(style.clockUse24h, style.clockShowSeconds) {
        buildString {
            append(if (style.clockUse24h) "HH:mm" else "hh:mm")
            if (style.clockShowSeconds) append(":ss")
        }
    }
    val timeFmt = remember(pattern) { SimpleDateFormat(pattern, Locale.getDefault()) }
    val amPmFmt = remember { SimpleDateFormat("a", Locale.getDefault()) }
    val weekdayFmt = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }
    val timeStr = remember(date, timeFmt) { timeFmt.format(date) }
    val amPm = remember(date, amPmFmt) { amPmFmt.format(date).uppercase() }
    val weekdayStr = remember(date, weekdayFmt) { weekdayFmt.format(date).uppercase() }
    val dateStr = remember(date, dateFmt) { dateFmt.format(date).uppercase() }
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

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        if (style.bgStyle != WidgetBgStyle.TRANSPARENT) {
            DotGridBackground(modifier = Modifier.matchParentSize(), dotColor = palette.dotSubtle.copy(alpha = 0.4f))
        }

        when (style.clockStyle) {
            ClockVisualStyle.GOOEY -> {
                // Original playful bold blob numerals that gently morph/wobble when the minute changes
                val minuteKey = (now / 60_000L)
                val pulse by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if ((minuteKey % 2L) == 0L) 1f else 0.94f,
                    animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.38f, stiffness = 240f),
                    label = "gooeyPulse"
                )
                val tilt by androidx.compose.animation.core.animateFloatAsState(
                    targetValue = if ((minuteKey % 2L) == 0L) -1.5f else 1.5f,
                    animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.42f, stiffness = 220f),
                    label = "gooeyTilt"
                )
                Column(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        timeStr.forEachIndexed { idx, ch ->
                            val isColon = ch == ':'
                            if (isColon) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 2.dp)) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(if (secBlink) accent else fg.copy(alpha = 0.55f)))
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(if (secBlink) fg else accent.copy(alpha = 0.65f)))
                                }
                            } else {
                                val rShape = if ((idx + minuteKey.toInt()) % 2 == 0) RoundedCornerShape(18.dp, 26.dp, 20.dp, 28.dp)
                                else RoundedCornerShape(26.dp, 16.dp, 26.dp, 18.dp)
                                Box(
                                    modifier = Modifier
                                        .size(width = (42f * pulse).dp, height = (54f / pulse.coerceAtLeast(0.88f)).dp)
                                        .clip(rShape)
                                        .background(if (idx == 0) accent else fg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ch.toString(),
                                        fontFamily = style.fontChoice.toFontFamily(),
                                        fontWeight = FontWeight.Black,
                                        fontSize = (28f * style.fontScale.multiplier).sp,
                                        color = if (idx == 0) Color.White else palette.background
                                    )
                                }
                            }
                        }
                    }
                    if (style.clockShowDate || style.clockShowWeekday) {
                        Text(
                            text = listOfNotNull(if (style.clockShowWeekday) weekdayStr else null, if (style.clockShowDate) dateStr else null, dualStr).joinToString(" · "),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.muted
                        )
                    }
                }
            }
            ClockVisualStyle.MICROGRAPHICS -> {
                // Original clean hardware-style clock with micro dot-labels for date, battery, and weather
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            MicroDotPill("$weekdayStr $dateStr", fg = fg, dotColor = accent)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            MicroDotPill("${batteryInfo.first}%", fg = fg, dotColor = if (batteryInfo.second) accent else fg.copy(alpha = 0.5f))
                            if (weather.tempC != null) {
                                MicroDotPill("${weather.tempC}°", fg = fg, dotColor = accent)
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = timeStr,
                            fontFamily = SpaceMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (42f * style.fontScale.multiplier).sp,
                            letterSpacing = (-1.5).sp,
                            color = fg
                        )
                        if (style.clockShowAmPm) {
                            Text(amPm, fontFamily = SpaceMonoFontFamily, fontSize = 11.sp, color = accent, modifier = Modifier.padding(bottom = 8.dp))
                        }
                    }
                    // Precision micro-tick rule bar
                    Canvas(modifier = Modifier.fillMaxWidth().height(10.dp)) {
                        val ticks = 28
                        val step = size.width / ticks
                        for (i in 0..ticks) {
                            val major = i % 7 == 0
                            drawLine(
                                color = if (i == (now / 2000L % ticks).toInt()) accent else fg.copy(alpha = if (major) 0.55f else 0.2f),
                                start = Offset(i * step, if (major) 0f else 4f),
                                end = Offset(i * step, size.height),
                                strokeWidth = if (major) 2f else 1f
                            )
                        }
                    }
                }
            }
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
            ClockVisualStyle.CALM_RADIAL -> CalmRadialClockWidget(fg = fg, accent = accent)
            ClockVisualStyle.OUTLINE_RING -> OutlineClockWidget(fg = fg, accent = accent)
            ClockVisualStyle.DIGITAL_DOT -> {
                // Stacked Doto tall numerals when compact, classic horizontal when wide
                val parts = timeStr.split(":")
                val hh = parts.getOrElse(0) { "12" }
                val mm = parts.getOrElse(1) { "00" }
                Column(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = hh,
                        fontFamily = DotoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = (46f * style.fontScale.multiplier).sp,
                        lineHeight = (44f * style.fontScale.multiplier).sp,
                        color = fg
                    )
                    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = mm,
                            fontFamily = DotoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = (46f * style.fontScale.multiplier).sp,
                            lineHeight = (44f * style.fontScale.multiplier).sp,
                            color = fg.copy(alpha = 0.88f)
                        )
                        if (style.clockShowAmPm) {
                            Text(amPm, fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = accent, modifier = Modifier.padding(bottom = 8.dp))
                        }
                    }
                    val sub = listOfNotNull(
                        if (style.clockShowWeekday) weekdayStr else null,
                        if (style.clockShowDate) dateStr else null,
                        dualStr
                    ).joinToString(" · ")
                    if (sub.isNotEmpty()) {
                        Text(sub, fontFamily = GeistMonoFontFamily, fontSize = 10.sp, letterSpacing = 0.7.sp, color = palette.muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun MicroDotPill(text: String, fg: Color, dotColor: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(dotColor))
        Text(text, fontFamily = GeistMonoFontFamily, fontSize = 9.sp, letterSpacing = 0.6.sp, color = fg.copy(alpha = 0.85f))
    }
}

/** Nothing OS 5.0 Date widget: huge Playfair Display serif day number + red serif weekday top-right. */
@Composable
private fun DateWidget(style: WidgetStyleConfig, fg: Color, accent: Color) {
    val palette = LaunchTokens.palette
    val nowMillis = rememberVisibleNowMillis(60_000L)
    val now = remember(nowMillis / 60_000L) { Date(nowMillis) }
    val dayFmt = remember { SimpleDateFormat("d", Locale.getDefault()) }
    val weekdayFmt = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val monthFmt = remember { SimpleDateFormat("MMMM", Locale.getDefault()) }
    val dayNum = remember(now, dayFmt) { dayFmt.format(now) }
    val weekday = remember(now, weekdayFmt) { weekdayFmt.format(now) }
    val month = remember(now, monthFmt) { monthFmt.format(now) }

    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 14.dp)) {
        Text(
            text = weekday,
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            color = SignalRed,
            modifier = Modifier.align(Alignment.TopEnd)
        )
        Text(
            text = dayNum,
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (64f * style.fontScale.multiplier).sp,
            lineHeight = (62f * style.fontScale.multiplier).sp,
            color = fg,
            modifier = Modifier.align(Alignment.BottomStart)
        )
        Text(
            text = month.uppercase(),
            fontFamily = GeistMonoFontFamily,
            fontSize = 10.sp,
            letterSpacing = 0.7.sp,
            color = palette.muted,
            modifier = Modifier.align(Alignment.BottomEnd).padding(bottom = 8.dp)
        )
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
                DotMatrixWeatherIcon(weather.conditionCode, color = fg, accentColor = accent, dotSize = 2.8.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(weather.city.uppercase(), fontFamily = GeistMonoFontFamily, fontSize = 10.sp, letterSpacing = 0.65.sp, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(fmt(weather.tempC), fontFamily = DotoFontFamily, fontWeight = FontWeight.Bold, fontSize = (24f * style.fontScale.multiplier).sp, color = fg)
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
                            Text(f.dayLabel, style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, lineHeight = 10.sp, color = palette.muted, maxLines = 1)
                            Text(fmt(f.highC), fontFamily = SpaceMonoFontFamily, fontSize = 9.sp, lineHeight = 11.sp, color = fg, maxLines = 1)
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
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "No calendar source connected",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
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
    // Dot-ring homescreen countdown timer with 1, 5, 10, 25 min presets
    val palette = LaunchTokens.palette
    var totalSec by remember { mutableLongStateOf(5 * 60L) }
    var remainingSec by remember { mutableLongStateOf(5 * 60L) }
    var running by remember { mutableStateOf(false) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner, running) {
        if (!running) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (running && remainingSec > 0L) {
                delay(1000L)
                remainingSec = (remainingSec - 1L).coerceAtLeast(0L)
                if (remainingSec == 0L) running = false
            }
        }
    }

    val progress = if (totalSec > 0L) remainingSec.toFloat() / totalSec.toFloat() else 0f
    val formatted = String.format(Locale.US, "%02d:%02d", remainingSec / 60L, remainingSec % 60L)

    Row(
        modifier = Modifier
            .fillMaxSize()
            .clickable {
                if (remainingSec == 0L) remainingSec = totalSec
                running = !running
            }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dots = 24
                val rad = size.minDimension / 2f - 6f
                val cx = size.width / 2f
                val cy = size.height / 2f
                val litCount = (progress * dots).roundToInt()
                for (i in 0 until dots) {
                    val angle = ((i.toFloat() / dots) * 360f - 90f) * PI / 180.0
                    val px = cx + (rad * cos(angle)).toFloat()
                    val py = cy + (rad * sin(angle)).toFloat()
                    val lit = i < litCount
                    drawCircle(
                        color = if (lit) (if (running) accent else fg) else fg.copy(alpha = 0.18f),
                        radius = if (lit) 3.0f else 2.0f,
                        center = Offset(px, py)
                    )
                }
            }
            Text(formatted, fontFamily = SpaceMonoFontFamily, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = fg)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(if (running) "TIMER" else "TAP START", style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = if (running) accent else palette.muted)
                Text("RST", fontFamily = SpaceMonoFontFamily, fontSize = 8.sp, color = palette.muted, modifier = Modifier.clickable { running = false; remainingSec = totalSec })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(1, 5, 10, 25).forEach { mins ->
                    val active = totalSec == mins * 60L
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (active) accent else palette.elevated)
                            .clickable {
                                running = false
                                totalSec = mins * 60L
                                remainingSec = mins * 60L
                            }
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text("${mins}m", fontFamily = SpaceMonoFontFamily, fontSize = 8.sp, color = if (active) Color.White else fg)
                    }
                }
            }
        }
    }
}

/** Nothing OS 5.0 Away widget: barcode-style bar chart, "Away" label, duration in Playfair Display serif, asterisk icon. */
@Composable
private fun AwayTimeWidget(
    awayState: AwayTimeState,
    style: WidgetStyleConfig,
    fg: Color,
    accent: Color,
    onOpen: () -> Unit
) {
    val palette = LaunchTokens.palette
    val bars = remember(awayState.dailyStats) {
        val src = awayState.dailyStats.map { it.longestBreakMs }.ifEmpty { listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L) }
        val maxV = src.maxOrNull()?.coerceAtLeast(1L) ?: 1L
        src.map { (it.toFloat() / maxV.toFloat()).coerceIn(0.18f, 1f) }
    }
    Column(
        modifier = Modifier.fillMaxSize().clickable(onClick = onOpen).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Away",
                fontFamily = GeistFontFamily,
                fontSize = 12.sp,
                color = palette.muted
            )
            Text(
                text = "*",
                fontFamily = DotoFontFamily,
                fontSize = 16.sp,
                color = fg
            )
        }
        // Barcode-style thin vertical bars
        Row(
            modifier = Modifier.fillMaxWidth().height(20.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            bars.forEachIndexed { idx, frac ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((20f * frac).dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(if (idx == bars.lastIndex) accent else fg.copy(alpha = 0.72f))
                )
            }
        }
        Text(
            text = AwayTimeTracker.formatDuration(awayState.longestTodayMs),
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = (24f * style.fontScale.multiplier).sp,
            color = fg
        )
    }
}

/** Nothing OS 5.0 Text Status Widget: multi-line uppercase mono with filled/outlined pills and dot glyphs. */
@Composable
private fun TextStatusWidget(
    settings: LauncherSettings,
    weather: WeatherState,
    style: WidgetStyleConfig,
    fg: Color,
    accent: Color
) {
    val context = LocalContext.current
    val now = rememberVisibleNowMillis(15_000L)
    val date = remember(now / 60_000L) { Date(now) }
    val dowFmt = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val dayFmt = remember { SimpleDateFormat("dd", Locale.getDefault()) }
    val monFmt = remember { SimpleDateFormat("MMM", Locale.getDefault()) }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dow = remember(date, dowFmt) { dowFmt.format(date).uppercase() }
    val day = remember(date, dayFmt) { dayFmt.format(date) }
    val mon = remember(date, monFmt) { monFmt.format(date).uppercase() }
    val time = remember(date, timeFmt) { timeFmt.format(date) }
    val tempVal = weather.tempC?.let { if (style.weatherUseFahrenheit) "${((it * 9f / 5f) + 32f).roundToInt()}" else "$it" } ?: "--"
    val unit = if (style.weatherUseFahrenheit) "F" else "C"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        if (settings.textStatusShowDate) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.clickable {
                    runCatching { context.startActivity(android.content.Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                }
            ) {
                StatusMonoWord(dow, fg)
                StatusPillFilled(day, fg)
                StatusPillOutlined(mon, fg)
                StatusMonoWord(time, fg)
            }
        }
        if (settings.textStatusShowWeather) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusMonoWord("${tempVal}°", fg)
                StatusPillFilled(unit, fg)
                Text("✸", fontFamily = DotoFontFamily, fontSize = 13.sp, color = accent)
                StatusPillOutlined(weather.conditionLabel.uppercase().ifEmpty { "CLEAR" }, fg)
            }
        }
        if (settings.textStatusShowEvent) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.clickable {
                    runCatching {
                        val intent = android.content.Intent(android.content.Intent.ACTION_MAIN).addCategory(android.content.Intent.CATEGORY_APP_CALENDAR).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                    }
                }
            ) {
                StatusMonoWord(style.countdownTitle.ifBlank { "TODAY FOCUS" }.uppercase().take(18), fg)
                StatusPillOutlined("→", fg)
            }
        }
        if (settings.textStatusShowCountdown) {
            val minsLeft = (((style.countdownTargetMillis - now).coerceAtLeast(0L)) / 60_000L)
            val label = when {
                minsLeft >= 1440 -> "${minsLeft / 1440}D"
                minsLeft >= 60 -> "${minsLeft / 60}H"
                else -> "${minsLeft}MIN"
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StatusMonoWord("STARTING", fg)
                StatusPillFilled(label, fg)
            }
        }
    }
}

@Composable
private fun StatusMonoWord(text: String, fg: Color) {
    Text(
        text = text,
        fontFamily = GeistMonoFontFamily,
        fontSize = 13.sp,
        letterSpacing = 0.8.sp,
        color = fg,
        maxLines = 1
    )
}

@Composable
private fun StatusPillFilled(text: String, fg: Color) {
    val bg = if (fg == Color.White || fg == OffWhiteSurface) OffWhiteSurface else Color(0xFF111111)
    val textColor = if (bg == OffWhiteSurface) Color(0xFF111111) else OffWhiteSurface
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontFamily = GeistMonoFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.6.sp,
            color = textColor,
            maxLines = 1
        )
    }
}

@Composable
private fun StatusPillOutlined(text: String, fg: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, fg.copy(alpha = 0.65f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            fontFamily = GeistMonoFontFamily,
            fontSize = 12.sp,
            letterSpacing = 0.6.sp,
            color = fg,
            maxLines = 1
        )
    }
}

/** Round frosted analog clock with thick rounded hands, thin second hand, and accent dot at bottom. */
@Composable
private fun AnalogClockWidget(style: WidgetStyleConfig, fg: Color, accent: Color) {
    val now = rememberVisibleNowMillis(1000L)
    val cal = remember(now / 1000L) { Calendar.getInstance().apply { timeInMillis = now } }
    val hr = cal.get(Calendar.HOUR)
    val min = cal.get(Calendar.MINUTE)
    val sec = cal.get(Calendar.SECOND)
    Box(modifier = Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(116.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f - 4f
            drawCircle(color = fg.copy(alpha = 0.12f), radius = r, style = Stroke(width = 2f))
            // Bottom accent dot
            drawCircle(color = accent, radius = 4.5f, center = Offset(cx, cy + r - 10f))
            val hrA = ((hr + min / 60.0) * 30.0 - 90.0) * PI / 180.0
            val minA = (min * 6.0 - 90.0) * PI / 180.0
            val secA = (sec * 6.0 - 90.0) * PI / 180.0
            drawLine(fg, Offset(cx, cy), Offset(cx + (r * 0.48f * cos(hrA)).toFloat(), cy + (r * 0.48f * sin(hrA)).toFloat()), strokeWidth = 10f, cap = StrokeCap.Round)
            drawLine(fg, Offset(cx, cy), Offset(cx + (r * 0.72f * cos(minA)).toFloat(), cy + (r * 0.72f * sin(minA)).toFloat()), strokeWidth = 7f, cap = StrokeCap.Round)
            if (style.clockShowSeconds) {
                drawLine(accent, Offset(cx, cy), Offset(cx + (r * 0.80f * cos(secA)).toFloat(), cy + (r * 0.80f * sin(secA)).toFloat()), strokeWidth = 2.5f, cap = StrokeCap.Round)
            }
            drawCircle(color = accent, radius = 5f, center = Offset(cx, cy))
        }
    }
}

/** Calm clock: frosted square with 8 thin radial pulsing lines. */
@Composable
private fun CalmRadialClockWidget(fg: Color, accent: Color) {
    val now = rememberVisibleNowMillis(1000L)
    val activeIdx = ((now / 1000L) % 8L).toInt()
    Box(modifier = Modifier.fillMaxSize().padding(18.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(110.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val inner = size.minDimension * 0.14f
            val outer = size.minDimension * 0.46f
            for (i in 0 until 8) {
                val a = (i * 45.0 - 90.0) * PI / 180.0
                val isLit = i == activeIdx
                val len = if (isLit) outer else outer * 0.86f
                drawLine(
                    color = if (isLit) accent else fg.copy(alpha = 0.55f),
                    start = Offset(cx + (inner * cos(a)).toFloat(), cy + (inner * sin(a)).toFloat()),
                    end = Offset(cx + (len * cos(a)).toFloat(), cy + (len * sin(a)).toFloat()),
                    strokeWidth = if (isLit) 3.5f else 2f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

/** Outline clock: thin colored ring + single diagonal bar indicating hour angle. */
@Composable
private fun OutlineClockWidget(fg: Color, accent: Color) {
    val cal = remember { Calendar.getInstance() }
    val angleDeg = (cal.get(Calendar.HOUR) * 30f + cal.get(Calendar.MINUTE) * 0.5f - 90f)
    val rad = angleDeg * PI / 180.0
    Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(106.dp)) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val r = size.minDimension / 2f - 6f
            drawCircle(color = accent, radius = r, style = Stroke(width = 3f))
            drawLine(
                color = fg,
                start = Offset(cx - (r * 0.65f * cos(rad)).toFloat(), cy - (r * 0.65f * sin(rad)).toFloat()),
                end = Offset(cx + (r * 0.65f * cos(rad)).toFloat(), cy + (r * 0.65f * sin(rad)).toFloat()),
                strokeWidth = 3f,
                cap = StrokeCap.Round
            )
        }
    }
}

/** Record pill: red round icon + "REC" in Doto/mono, tap opens voice Capture. */
@Composable
private fun RecordPillWidget(accent: Color, fg: Color, onOpenCapture: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClick = onOpenCapture)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(CircleShape).background(accent),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.FiberManualRecord, contentDescription = "Record voice note", tint = Color.White, modifier = Modifier.size(20.dp))
        }
        Text(
            text = "REC",
            fontFamily = DotoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            letterSpacing = 1.4.sp,
            color = fg
        )
    }
}

/** Round frosted Torch button, tinted with accent when on. */
@Composable
private fun TorchCircleWidget(fg: Color, accent: Color) {
    val context = LocalContext.current
    val palette = LaunchTokens.palette
    var isOn by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(if (isOn) accent else palette.frostedCard)
                .border(1.dp, if (isOn) accent else palette.frostedOutline, CircleShape)
                .clickable {
                    val next = !isOn
                    val ok = SystemControlHelper.setTorch(context, next)
                    if (ok) isOn = next
                },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isOn) Icons.Outlined.FlashlightOn else Icons.Outlined.FlashlightOff,
                contentDescription = "Toggle flashlight",
                tint = if (isOn) Color.White else fg,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun CaptureWidget(
    captures: List<CaptureItem>,
    style: WidgetStyleConfig,
    fg: Color,
    accent: Color,
    onOpen: () -> Unit
) {
    val palette = LaunchTokens.palette
    val latest = captures.firstOrNull()
    Column(
        modifier = Modifier.fillMaxSize().clickable(onClick = onOpen).padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(7.dp).clip(CircleShape).background(accent))
                Text("CAPTURE · ${captures.size}", style = MaterialTheme.typography.labelSmall, color = palette.muted)
            }
            Text("OPEN", fontFamily = SpaceMonoFontFamily, fontSize = 9.sp, color = accent)
        }
        Text(
            text = latest?.text ?: "Tap to capture a quick note, voice memo, or photo.",
            fontFamily = style.fontChoice.toFontFamily(),
            fontSize = 14.sp,
            color = if (latest != null) fg else palette.muted,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CaptureQuickPill(Icons.Outlined.EditNote, "Note", fg)
            CaptureQuickPill(Icons.Outlined.Mic, "Voice", accent)
            CaptureQuickPill(Icons.Outlined.Event, "Tag", fg)
        }
    }
}

@Composable
private fun CaptureQuickPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, tint: Color) {
    val palette = LaunchTokens.palette
    Row(
        modifier = Modifier.clip(RoundedCornerShape(50)).background(palette.elevated.copy(alpha = 0.7f)).padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(12.dp))
        Text(label, fontFamily = SpaceMonoFontFamily, fontSize = 9.sp, color = palette.onSurface)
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

private fun widgetPickerCategory(type: BuiltInWidgetType): String = when (type) {
    BuiltInWidgetType.CLOCK, BuiltInWidgetType.ANALOG_CLOCK, BuiltInWidgetType.CALM_CLOCK,
    BuiltInWidgetType.OUTLINE_CLOCK, BuiltInWidgetType.TYPOGRAPHIC_CLOCK, BuiltInWidgetType.DATE,
    BuiltInWidgetType.TEXT_STATUS -> "Clocks"
    BuiltInWidgetType.WEATHER, BuiltInWidgetType.CALENDAR -> "Weather & Cal"
    BuiltInWidgetType.MUSIC, BuiltInWidgetType.PHOTOS -> "Music & Photos"
    BuiltInWidgetType.TODO, BuiltInWidgetType.NOTES, BuiltInWidgetType.RECORD_PILL,
    BuiltInWidgetType.CAPTURE, BuiltInWidgetType.QUOTE, BuiltInWidgetType.CONTACTS -> "Notes & Voice"
    BuiltInWidgetType.BATTERY, BuiltInWidgetType.SYSTEM, BuiltInWidgetType.STEPS,
    BuiltInWidgetType.AWAY_TIME, BuiltInWidgetType.TORCH_BUTTON -> "System"
    BuiltInWidgetType.STOPWATCH, BuiltInWidgetType.COUNTDOWN -> "Timers"
    BuiltInWidgetType.GAME_2048, BuiltInWidgetType.GAME_REACTION, BuiltInWidgetType.GAME_TICTACTOE -> "Games"
}

@Composable
fun WidgetPickerScreen(
    onAddBuiltIn: (BuiltInWidgetType) -> Unit,
    onPickSystemWidget: () -> Unit,
    onClose: () -> Unit,
    settings: LauncherSettings = LauncherSettings(),
    onAddBuiltInSized: ((BuiltInWidgetType, Int, Int) -> Unit)? = null,
    onRecordRecentWidget: (BuiltInWidgetType) -> Unit = {}
) {
    val palette = LaunchTokens.palette
    val categories = listOf("All", "Clocks", "Weather & Cal", "Music & Photos", "Notes & Voice", "System", "Timers", "Games")
    val sizeFilters = listOf("All", "2×1", "2×2", "4×1", "4×2", "4×3")
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedSize by remember { mutableStateOf("All") }

    val recentWidgets = remember(settings.recentWidgetsCsv) {
        settings.recentWidgetsCsv.split(",")
            .mapNotNull { runCatching { BuiltInWidgetType.valueOf(it.trim()) }.getOrNull() }
            .distinct()
            .take(5)
    }

    val filtered = remember(query, selectedCategory, selectedSize) {
        BuiltInWidgetType.entries.filter { type ->
            val catOk = selectedCategory == "All" || widgetPickerCategory(type) == selectedCategory
            val sizeLabel = "${type.defaultColSpan}×${type.defaultRowSpan}"
            val sizeOk = selectedSize == "All" || sizeLabel == selectedSize
            val qOk = query.isBlank() || type.label.contains(query, ignoreCase = true) ||
                widgetPickerCategory(type).contains(query, ignoreCase = true)
            catOk && sizeOk && qOk
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        DotGridBackground(modifier = Modifier.fillMaxSize())
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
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
            Spacer(Modifier.height(8.dp))

            // Search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .styledSurface(cornerRadiusDp = 50, baseBackground = palette.elevated, outlineColor = palette.outline, outlineWidth = 1.dp)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search widgets (clock, 2048, photos…)", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = palette.onSurface, fontSize = 14.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Outlined.Close, "Clear search", tint = palette.muted, modifier = Modifier.size(16.dp))
                    }
                }
            }
            Spacer(Modifier.height(8.dp))

            // Category chips
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.forEach { cat ->
                    MonoPillChip(
                        label = cat,
                        selected = selectedCategory == cat,
                        useAccent = selectedCategory == cat,
                        onClick = { selectedCategory = cat }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))

            // Size chips
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                sizeFilters.forEach { sz ->
                    MonoPillChip(
                        label = if (sz == "All") "Any size" else sz,
                        selected = selectedSize == sz,
                        onClick = { selectedSize = sz }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (recentWidgets.isNotEmpty() && query.isBlank()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            SectionHeader("RECENT", accentDot = true)
                            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                recentWidgets.forEach { type ->
                                    MonoPillChip(
                                        label = type.label,
                                        selected = false,
                                        onClick = {
                                            onRecordRecentWidget(type)
                                            onAddBuiltIn(type)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    FlatCard(
                        cornerRadius = 22.dp,
                        backgroundColor = palette.inverseSurface,
                        borderColor = palette.inverseSurface,
                        onClick = onPickSystemWidget,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("ANDROID WIDGETS", style = MaterialTheme.typography.labelLarge, color = palette.onInverseSurface)
                                Text("Add any installed app widget", style = MaterialTheme.typography.bodySmall, color = palette.onInverseSurface.copy(alpha = 0.72f))
                            }
                            Icon(Icons.Outlined.Add, contentDescription = "Add system widget", tint = palette.onInverseSurface)
                        }
                    }
                }

                item {
                    SectionHeader("BUILT-IN (${filtered.size}) · ${settings.materialStyle.label.uppercase()}", accentDot = true)
                }

                items(filtered, key = { it.name }) { type ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .styledSurface(cornerRadiusDp = settings.cornerRadiusDp)
                            .clickable {
                                onRecordRecentWidget(type)
                                onAddBuiltIn(type)
                            }
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Large live preview banner
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.elevated.copy(alpha = 0.65f))
                                .border(1.dp, palette.outline.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            when (type) {
                                BuiltInWidgetType.TEXT_STATUS -> Text("SAT 19 · CLEAR 24°", fontFamily = GeistMonoFontFamily, fontSize = 14.sp, letterSpacing = 1.sp, color = palette.onSurface)
                                BuiltInWidgetType.CLOCK -> Text("10:08", fontFamily = DotoFontFamily, fontWeight = FontWeight.Bold, fontSize = 36.sp, color = palette.onSurface)
                                BuiltInWidgetType.TYPOGRAPHIC_CLOCK -> Text("Quarter past five", fontFamily = PlayfairDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = palette.onSurface)
                                BuiltInWidgetType.DATE -> Text("19", fontFamily = PlayfairDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 38.sp, color = SignalRed)
                                BuiltInWidgetType.ANALOG_CLOCK -> Box(Modifier.size(48.dp).border(2.dp, palette.onSurface, CircleShape), contentAlignment = Alignment.Center) { Box(Modifier.size(6.dp).background(SignalRed, CircleShape)) }
                                BuiltInWidgetType.CALM_CLOCK -> Box(Modifier.size(48.dp).background(palette.onSurface.copy(alpha = 0.14f), CircleShape), contentAlignment = Alignment.Center) { Box(Modifier.size(18.dp).background(palette.onSurface, CircleShape)) }
                                BuiltInWidgetType.OUTLINE_CLOCK -> Icon(Icons.Outlined.RadioButtonUnchecked, null, tint = palette.onSurface, modifier = Modifier.size(40.dp))
                                BuiltInWidgetType.WEATHER -> DotMatrixWeatherIcon(0, color = palette.onSurface, accentColor = palette.accent, dotSize = 3.2.dp)
                                BuiltInWidgetType.BATTERY -> Text("92%", fontFamily = DotoFontFamily, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = palette.onSurface)
                                BuiltInWidgetType.RECORD_PILL -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Icon(Icons.Outlined.FiberManualRecord, null, tint = SignalRed, modifier = Modifier.size(14.dp)); Text("VOICE NOTES", fontFamily = DotoFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = palette.onSurface) }
                                BuiltInWidgetType.TORCH_BUTTON -> Icon(Icons.Outlined.FlashlightOn, null, tint = palette.onSurface, modifier = Modifier.size(30.dp))
                                BuiltInWidgetType.COUNTDOWN -> Text("14 DAYS", fontFamily = DotoFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = palette.accent)
                                BuiltInWidgetType.AWAY_TIME -> Icon(Icons.Outlined.Bedtime, null, tint = palette.onSurface, modifier = Modifier.size(30.dp))
                                BuiltInWidgetType.CAPTURE -> Icon(Icons.Outlined.Mic, null, tint = palette.accent, modifier = Modifier.size(30.dp))
                                BuiltInWidgetType.MUSIC -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { Icon(Icons.Outlined.MusicNote, null, tint = palette.accent, modifier = Modifier.size(26.dp)); Text("Now Playing · Prev / Play / Next", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = palette.onSurface) }
                                BuiltInWidgetType.CALENDAR -> Text("Today & Tomorrow Events", fontFamily = GeistMonoFontFamily, fontSize = 12.sp, color = palette.onSurface)
                                BuiltInWidgetType.TODO -> Icon(Icons.Outlined.CheckCircle, null, tint = palette.onSurface, modifier = Modifier.size(28.dp))
                                BuiltInWidgetType.NOTES -> Icon(Icons.Outlined.EditNote, null, tint = palette.onSurface, modifier = Modifier.size(30.dp))
                                BuiltInWidgetType.STOPWATCH -> Text("00:42.8", fontFamily = DotoFontFamily, fontWeight = FontWeight.Bold, fontSize = 26.sp, color = palette.onSurface)
                                BuiltInWidgetType.QUOTE -> Text("“Less noise. More signal.”", fontFamily = PlayfairDisplayFontFamily, fontSize = 15.sp, color = palette.onSurface)
                                BuiltInWidgetType.STEPS -> Icon(Icons.Outlined.DirectionsWalk, null, tint = palette.onSurface, modifier = Modifier.size(30.dp))
                                BuiltInWidgetType.SYSTEM -> Text("BAT · RAM · STR · SCREEN TIME", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = palette.onSurface)
                                BuiltInWidgetType.CONTACTS -> Icon(Icons.Outlined.Person, null, tint = palette.onSurface, modifier = Modifier.size(30.dp))
                                BuiltInWidgetType.PHOTOS -> Text("Photo / Slideshow Picker", fontFamily = GeistMonoFontFamily, fontSize = 12.sp, color = palette.onSurface)
                                BuiltInWidgetType.GAME_2048 -> Text("2  4  8  16", fontFamily = DotoFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = palette.accent)
                                BuiltInWidgetType.GAME_REACTION -> Text("TAP · ms", fontFamily = DotoFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = palette.onSurface)
                                BuiltInWidgetType.GAME_TICTACTOE -> Text("X  O  X", fontFamily = DotoFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = palette.accent)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(type.label, style = MaterialTheme.typography.titleMedium, fontFamily = GeistFontFamily, color = palette.onSurface)
                                Text("${widgetPickerCategory(type).uppercase()} · ${type.defaultColSpan}×${type.defaultRowSpan}", style = MaterialTheme.typography.labelSmall, fontFamily = GeistMonoFontFamily, color = palette.muted)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (onAddBuiltInSized != null) {
                                    listOf(2 to 1, 2 to 2, 4 to 2).forEach { (c, r) ->
                                        MonoPillChip(
                                            label = "${c}×${r}",
                                            selected = type.defaultColSpan == c && type.defaultRowSpan == r,
                                            onClick = {
                                                onRecordRecentWidget(type)
                                                onAddBuiltInSized(type, c, r)
                                            }
                                        )
                                    }
                                } else {
                                    MonoPillChip(label = "Add", selected = true, useAccent = true, onClick = {
                                        onRecordRecentWidget(type)
                                        onAddBuiltIn(type)
                                    })
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}
