package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DockMode
import com.example.data.LauncherSettings
import com.example.data.MediaTrackState
import com.example.data.WeatherState
import com.example.services.CalendarHelper
import com.example.services.FeedCalendarEvent
import com.example.services.LaunchNotificationListenerService
import com.example.services.SystemStatsHelper
import com.example.ui.components.MonoPillChip
import com.example.ui.components.styledSurface
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import kotlinx.coroutines.launch

enum class DockPanelType(val label: String) {
    WEATHER("Weather"),
    CALENDAR("Calendar"),
    BATTERY("Battery")
}

/**
 * Advanced Dock extensions rendered cleanly alongside HomeDock:
 * - Dock modes: Apps+Search and Apps+Music mini player (prev / play-pause / next / title)
 * - Expandable Weather / Calendar / Battery panels that slide up from the dock and collapse on tap outside or swipe down
 * - Always respects the active surface style (Standard / Blur / Liquid Glass)
 */
@Composable
fun AdvancedDockExtras(
    settings: LauncherSettings,
    weather: WeatherState,
    batteryInfo: Pair<Int, Boolean>,
    media: MediaTrackState,
    isInteracting: Boolean,
    onOpenSearch: () -> Unit,
    onRefreshWeather: () -> Unit,
    expandedPanel: DockPanelType?,
    onSelectPanel: (DockPanelType?) -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dragAccum by remember { mutableFloatStateOf(0f) }

    var hasCalPerm by remember { mutableStateOf(CalendarHelper.hasReadCalendar(context)) }
    var calEvents by remember { mutableStateOf<List<FeedCalendarEvent>>(emptyList()) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasCalPerm = CalendarHelper.hasReadCalendar(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val calLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCalPerm = granted
        if (granted) scope.launch { calEvents = CalendarHelper.loadTodayAndTomorrowEvents(context) }
    }
    LaunchedEffect(expandedPanel, hasCalPerm) {
        if (expandedPanel == DockPanelType.CALENDAR && hasCalPerm) {
            calEvents = CalendarHelper.loadTodayAndTomorrowEvents(context)
        }
    }

    // Slide-up expandable dock panel
    AnimatedVisibility(
        visible = expandedPanel != null,
        enter = slideInVertically { it / 2 },
        exit = slideOutVertically { it / 2 }
    ) {
        val panel = expandedPanel ?: return@AnimatedVisibility
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
                .styledSurface(cornerRadiusDp = settings.cornerRadiusDp, isInteracting = isInteracting)
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { dragAccum = 0f },
                        onDragEnd = {
                            if (dragAccum > 60f) onSelectPanel(null)
                            dragAccum = 0f
                        },
                        onVerticalDrag = { _, dy -> if (dy > 0f) dragAccum += dy }
                    )
                }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.accent))
                    Text(panel.label.uppercase(), fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = palette.onSurface)
                }
                IconButton(onClick = { onSelectPanel(null) }) {
                    Icon(Icons.Outlined.Close, "Collapse panel", tint = palette.muted, modifier = Modifier.size(18.dp))
                }
            }
            when (panel) {
                DockPanelType.WEATHER -> {
                    val temp = weather.tempC?.let { if (settings.weatherUseFahrenheit) "${(it * 9 / 5) + 32}°F" else "$it°C" } ?: "—"
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("$temp · ${weather.conditionLabel}", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                            Text("${weather.city} · Humidity ${weather.humidityPct ?: "—"}% · Wind ${weather.windKph ?: "—"} km/h", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                        MonoPillChip("Refresh", selected = false, onClick = onRefreshWeather)
                    }
                }
                DockPanelType.CALENDAR -> {
                    if (!hasCalPerm) {
                        Text("Optional: allow Read Calendar to view today's and tomorrow's events here.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        MonoPillChip("Allow Calendar", selected = true, useAccent = true, onClick = {
                            runCatching { calLauncher.launch(Manifest.permission.READ_CALENDAR) }
                        })
                    } else if (calEvents.isEmpty()) {
                        Text("No events today or tomorrow.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    } else {
                        calEvents.take(4).forEach { ev ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(ev.title, style = MaterialTheme.typography.bodySmall, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                Text(ev.formatRange(), fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = palette.accent)
                            }
                        }
                    }
                }
                DockPanelType.BATTERY -> {
                    val stats = remember(expandedPanel, batteryInfo.first) { SystemStatsHelper.read(context) }
                    Text(
                        "${batteryInfo.first}% · ${if (batteryInfo.second) "Charging" else "Discharging"}",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.onSurface
                    )
                    Text(
                        "RAM ${"%.1f".format(stats.ramUsedGb)}/${"%.0f".format(stats.ramTotalGb)} GB · Storage ${"%.0f".format(stats.storageUsedGb)}/${"%.0f".format(stats.storageTotalGb)} GB",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                }
            }
        }
    }

    // Dock mode accessory bar (only rendered in Apps+Search or Apps+Music mode)
    when (settings.dockMode) {
        DockMode.APPS_ONLY -> Unit
        DockMode.APPS_SEARCH -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .styledSurface(cornerRadiusDp = settings.cornerRadiusDp, isInteracting = isInteracting)
                    .clickable(onClick = onOpenSearch)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.Search, "Search", tint = palette.muted, modifier = Modifier.size(18.dp))
                    Text("Search apps, contacts & web", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onSelectPanel(if (expandedPanel == DockPanelType.WEATHER) null else DockPanelType.WEATHER) }) {
                        Icon(Icons.Outlined.WbSunny, "Weather panel", tint = if (expandedPanel == DockPanelType.WEATHER) palette.accent else palette.muted, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onSelectPanel(if (expandedPanel == DockPanelType.CALENDAR) null else DockPanelType.CALENDAR) }) {
                        Icon(Icons.Outlined.CalendarToday, "Calendar panel", tint = if (expandedPanel == DockPanelType.CALENDAR) palette.accent else palette.muted, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { onSelectPanel(if (expandedPanel == DockPanelType.BATTERY) null else DockPanelType.BATTERY) }) {
                        Icon(Icons.Outlined.BatteryStd, "Battery panel", tint = if (expandedPanel == DockPanelType.BATTERY) palette.accent else palette.muted, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
        DockMode.APPS_MUSIC -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .styledSurface(cornerRadiusDp = settings.cornerRadiusDp, isInteracting = isInteracting)
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.MusicNote, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(media.title, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(media.artist, style = MaterialTheme.typography.labelSmall, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { LaunchNotificationListenerService.skipPrevious() }) {
                        Icon(Icons.Outlined.SkipPrevious, "Previous track", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = { LaunchNotificationListenerService.playPause() }) {
                        Icon(if (media.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Play or pause", tint = palette.accent, modifier = Modifier.size(22.dp))
                    }
                    IconButton(onClick = { LaunchNotificationListenerService.skipNext() }) {
                        Icon(Icons.Outlined.SkipNext, "Next track", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    // Panel quick pills for Apps+Music or Apps+Search quick toggling when desired
    if (settings.dockMode != DockMode.APPS_ONLY) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            DockPanelType.entries.forEach { p ->
                MonoPillChip(
                    label = p.label,
                    selected = expandedPanel == p,
                    useAccent = expandedPanel == p,
                    onClick = { onSelectPanel(if (expandedPanel == p) null else p) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
