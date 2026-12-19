package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppInfo
import com.example.data.FeedCardConfig
import com.example.data.FeedCardType
import com.example.data.FeedTaskItem
import com.example.data.LauncherExtrasState
import com.example.data.RssArticle
import com.example.data.WeatherState
import com.example.services.AppMetaHelper
import com.example.services.LiveSystemState
import com.example.services.LocalRssClient
import com.example.services.PermissionHelper
import com.example.ui.components.FlatCard
import com.example.ui.components.MonoPillChip
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import android.Manifest
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.services.CalendarHelper
import com.example.services.FeedCalendarEvent
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Left-side Feed page (swipe right from page 0 when enabled in Settings).
 * Every card is reorderable, resizable (normal/tall), and hideable — zero fake data.
 */
@Composable
fun FeedPageScreen(
    weather: WeatherState,
    liveState: LiveSystemState,
    allApps: List<AppInfo>,
    extras: LauncherExtrasState,
    calendarEnabled: Boolean = false,
    onEnableCalendar: () -> Unit = {},
    onUpdateExtras: ((LauncherExtrasState) -> LauncherExtrasState) -> Unit,
    onRefreshWeather: () -> Unit,
    onCloseToHome: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var editingFeed by remember { mutableStateOf(false) }
    var newTaskText by remember { mutableStateOf("") }
    var newRssUrl by remember { mutableStateOf("") }
    var rssArticles by remember { mutableStateOf<List<RssArticle>>(emptyList()) }
    var rssLoading by remember { mutableStateOf(false) }
    var hasCalendarPerm by remember { mutableStateOf(CalendarHelper.hasReadCalendar(context)) }
    var calendarEvents by remember { mutableStateOf<List<FeedCalendarEvent>>(emptyList()) }
    var calendarLoaded by remember { mutableStateOf(false) }

    val calendarLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCalendarPerm = granted
        if (granted && calendarEnabled) {
            scope.launch {
                calendarEvents = CalendarHelper.loadTodayAndTomorrowEvents(context)
                calendarLoaded = true
            }
        }
    }

    LaunchedEffect(hasCalendarPerm, calendarEnabled) {
        if (calendarEnabled && hasCalendarPerm) {
            calendarEvents = CalendarHelper.loadTodayAndTomorrowEvents(context)
            calendarLoaded = true
        } else {
            calendarEvents = emptyList()
            calendarLoaded = false
        }
    }

    val screenTimeRows = remember(allApps.size) {
        AppMetaHelper.readPerAppScreenTime(context, maxItems = 5)
    }

    LaunchedEffect(extras.rssFeedUrls) {
        if (extras.rssFeedUrls.isNotEmpty()) {
            rssLoading = true
            rssArticles = LocalRssClient.fetchFeeds(extras.rssFeedUrls)
            rssLoading = false
        } else {
            rssArticles = emptyList()
        }
    }

    val orderedCards = remember(extras.feedCards) {
        extras.feedCards.sortedBy { it.order }
    }
    val visibleCards = remember(orderedCards, editingFeed) {
        if (editingFeed) orderedCards else orderedCards.filter { it.enabled }
    }

    fun moveCard(index: Int, delta: Int) {
        val list = orderedCards.toMutableList()
        val target = index + delta
        if (target !in list.indices) return
        val tmp = list[index]
        list[index] = list[target]
        list[target] = tmp
        onUpdateExtras { ex -> ex.copy(feedCards = list.mapIndexed { i, c -> c.copy(order = i) }) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.94f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("FEED", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoPillChip(
                    label = if (editingFeed) "Done" else "Edit cards",
                    selected = editingFeed,
                    useAccent = editingFeed,
                    onClick = { editingFeed = !editingFeed },
                    modifier = Modifier.testTag("feed_edit_cards")
                )
                MonoPillChip(
                    label = "Home",
                    selected = false,
                    onClick = onCloseToHome
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            itemsIndexed(visibleCards, key = { _, c -> c.type.name }) { idx, card ->
                val minHeight = if (card.tall) 188.dp else 96.dp
                FlatCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(card.type.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = palette.muted)
                            if (editingFeed) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { moveCard(idx, -1) }) {
                                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", tint = palette.onSurface)
                                    }
                                    IconButton(onClick = { moveCard(idx, 1) }) {
                                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", tint = palette.onSurface)
                                    }
                                    IconButton(onClick = {
                                        onUpdateExtras { ex ->
                                            ex.copy(feedCards = ex.feedCards.map { if (it.type == card.type) it.copy(tall = !it.tall) else it })
                                        }
                                    }) {
                                        Icon(
                                            if (card.tall) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                            contentDescription = "Resize card",
                                            tint = palette.onSurface
                                        )
                                    }
                                    IconButton(onClick = {
                                        onUpdateExtras { ex ->
                                            ex.copy(feedCards = ex.feedCards.map { if (it.type == card.type) it.copy(enabled = !it.enabled) else it })
                                        }
                                    }) {
                                        Icon(Icons.Outlined.VisibilityOff, contentDescription = "Toggle card visibility", tint = if (card.enabled) palette.onSurface else palette.accent)
                                    }
                                }
                            }
                        }
                        if (!card.enabled && editingFeed) {
                            Text("Hidden (tap eye icon to restore)", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        } else {
                            Box(modifier = Modifier.fillMaxWidth().height(minHeight).padding(top = 2.dp)) {
                                when (card.type) {
                                    FeedCardType.WEATHER -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column {
                                                Text(
                                                    weather.tempC?.let { "${it}°C" } ?: "—",
                                                    style = MaterialTheme.typography.headlineMedium,
                                                    color = palette.onSurface
                                                )
                                                Text("${weather.city} · ${weather.conditionLabel}", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                            }
                                            IconButton(onClick = onRefreshWeather) {
                                                Icon(Icons.Outlined.Refresh, contentDescription = "Refresh weather", tint = palette.onSurface)
                                            }
                                        }
                                    }
                                    FeedCardType.CALENDAR -> {
                                        if (!calendarEnabled) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    "Show calendar events: enable to display today's and tomorrow's events on-device using Read Calendar permission. No data leaves your phone.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.muted
                                                )
                                                MonoPillChip(
                                                    label = "Show calendar events",
                                                    selected = true,
                                                    useAccent = true,
                                                    onClick = {
                                                        onEnableCalendar()
                                                        if (!hasCalendarPerm) {
                                                            runCatching { calendarLauncher.launch(Manifest.permission.READ_CALENDAR) }
                                                        }
                                                    },
                                                    modifier = Modifier.testTag("feed_enable_calendar_btn")
                                                )
                                            }
                                        } else if (!hasCalendarPerm) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(
                                                    "Show calendar events: grant Read Calendar permission to display today's and tomorrow's events on-device. Nothing leaves your phone.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.muted
                                                )
                                                MonoPillChip(
                                                    label = "Allow Calendar",
                                                    selected = true,
                                                    useAccent = true,
                                                    onClick = { runCatching { calendarLauncher.launch(Manifest.permission.READ_CALENDAR) } },
                                                    modifier = Modifier.testTag("feed_allow_calendar_btn")
                                                )
                                            }
                                        } else if (calendarEvents.isEmpty() && calendarLoaded) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "No events today or tomorrow.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.muted
                                                )
                                                IconButton(onClick = {
                                                    scope.launch { calendarEvents = CalendarHelper.loadTodayAndTomorrowEvents(context) }
                                                }) {
                                                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh events", tint = palette.onSurface)
                                                }
                                            }
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                                calendarEvents.take(if (card.tall) 6 else 3).forEach { ev ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            ev.title,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = palette.onSurface,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.weight(1f)
                                                        )
                                                        Spacer(Modifier.width(8.dp))
                                                        Text(
                                                            "${ev.dayLabel()} · ${ev.formatRange()}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontFamily = GeistMonoFontFamily,
                                                            color = palette.muted
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    FeedCardType.BATTERY -> {
                                        val pctText = liveState.batteryPct?.let { "$it%" } ?: "—"
                                        val chargeText = when (liveState.isCharging) {
                                            true -> "Charging"
                                            false -> "Discharging"
                                            null -> "Unknown"
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(pctText, style = MaterialTheme.typography.headlineMedium, color = palette.onSurface)
                                            Text(chargeText, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                        }
                                    }
                                    FeedCardType.NOTES -> {
                                        BasicTextField(
                                            value = extras.feedQuickNote,
                                            onValueChange = { txt -> onUpdateExtras { it.copy(feedQuickNote = txt) } },
                                            textStyle = TextStyle(color = palette.onSurface, fontSize = 14.sp),
                                            cursorBrush = SolidColor(palette.accent),
                                            modifier = Modifier.fillMaxSize(),
                                            decorationBox = { inner ->
                                                if (extras.feedQuickNote.isEmpty()) {
                                                    Text("Write a quick note (saved on-device)…", color = palette.muted, fontSize = 14.sp)
                                                }
                                                inner()
                                            }
                                        )
                                    }
                                    FeedCardType.TASKS -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = palette.elevated,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    BasicTextField(
                                                        value = newTaskText,
                                                        onValueChange = { newTaskText = it },
                                                        textStyle = TextStyle(color = palette.onSurface, fontSize = 13.sp),
                                                        cursorBrush = SolidColor(palette.accent),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                        decorationBox = { inner ->
                                                            if (newTaskText.isEmpty()) Text("New task…", color = palette.muted, fontSize = 13.sp)
                                                            inner()
                                                        }
                                                    )
                                                }
                                                IconButton(onClick = {
                                                    val t = newTaskText.trim()
                                                    if (t.isNotEmpty()) {
                                                        onUpdateExtras { ex ->
                                                            ex.copy(feedTasks = ex.feedTasks + FeedTaskItem(UUID.randomUUID().toString(), t, false, null))
                                                        }
                                                        newTaskText = ""
                                                    }
                                                }) {
                                                    Icon(Icons.Outlined.Add, contentDescription = "Add task", tint = palette.onSurface)
                                                }
                                            }
                                            extras.feedTasks.take(if (card.tall) 6 else 2).forEach { task ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    IconButton(onClick = {
                                                        onUpdateExtras { ex ->
                                                            ex.copy(feedTasks = ex.feedTasks.map { if (it.id == task.id) it.copy(done = !it.done) else it })
                                                        }
                                                    }) {
                                                        Icon(
                                                            if (task.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                                            contentDescription = "Toggle task",
                                                            tint = if (task.done) palette.accent else palette.onSurface
                                                        )
                                                    }
                                                    Text(
                                                        task.title,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (task.done) palette.muted else palette.onSurface,
                                                        textDecoration = if (task.done) TextDecoration.LineThrough else null,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    IconButton(onClick = {
                                                        onUpdateExtras { ex -> ex.copy(feedTasks = ex.feedTasks.filterNot { it.id == task.id }) }
                                                    }) {
                                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task", tint = palette.muted)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    FeedCardType.NEWS_RSS -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                                Surface(shape = RoundedCornerShape(12.dp), color = palette.elevated, modifier = Modifier.weight(1f)) {
                                                    BasicTextField(
                                                        value = newRssUrl,
                                                        onValueChange = { newRssUrl = it },
                                                        textStyle = TextStyle(color = palette.onSurface, fontSize = 12.sp),
                                                        cursorBrush = SolidColor(palette.accent),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                        decorationBox = { inner ->
                                                            if (newRssUrl.isEmpty()) Text("Add RSS feed URL (https://…)", color = palette.muted, fontSize = 12.sp)
                                                            inner()
                                                        }
                                                    )
                                                }
                                                IconButton(onClick = {
                                                    val u = newRssUrl.trim()
                                                    if (u.startsWith("http")) {
                                                        onUpdateExtras { ex -> ex.copy(rssFeedUrls = (ex.rssFeedUrls + u).distinct()) }
                                                        newRssUrl = ""
                                                    }
                                                }) {
                                                    Icon(Icons.Outlined.Add, contentDescription = "Add RSS feed", tint = palette.onSurface)
                                                }
                                                IconButton(onClick = {
                                                    scope.launch {
                                                        rssLoading = true
                                                        rssArticles = LocalRssClient.fetchFeeds(extras.rssFeedUrls)
                                                        rssLoading = false
                                                    }
                                                }) {
                                                    Icon(Icons.Outlined.Refresh, contentDescription = "Reload RSS", tint = palette.onSurface)
                                                }
                                            }
                                            when {
                                                extras.rssFeedUrls.isEmpty() -> Text("No RSS feeds added yet.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                                rssLoading -> Text("Loading feeds…", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                                rssArticles.isEmpty() -> Text("No articles fetched from ${extras.rssFeedUrls.size} feed(s).", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                                else -> rssArticles.take(if (card.tall) 5 else 2).forEach { art ->
                                                    Text(
                                                        text = "${art.source}: ${art.title}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = palette.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.clickable {
                                                            if (art.link.startsWith("http")) {
                                                                runCatching {
                                                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(art.link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                                                }
                                                            }
                                                        }.padding(vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    FeedCardType.SCREEN_TIME -> {
                                        if (!PermissionHelper.hasUsageAccess(context)) {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("Usage Access permission required for on-device screen time and app timers.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                                MonoPillChip(
                                                    label = "Grant Usage Access",
                                                    selected = true,
                                                    onClick = {
                                                        runCatching {
                                                            context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                                        }
                                                    }
                                                )
                                            }
                                        } else if (screenTimeRows.isEmpty()) {
                                            Text("No foreground app usage recorded today yet.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                screenTimeRows.take(if (card.tall) 5 else 3).forEach { (pkg, ms) ->
                                                    val label = allApps.firstOrNull { it.packageName == pkg }?.label ?: pkg.substringAfterLast('.')
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text(label, style = MaterialTheme.typography.bodySmall, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                                        Spacer(Modifier.width(8.dp))
                                                        Text("${ms / 60_000L}m", style = MaterialTheme.typography.labelSmall, fontFamily = GeistMonoFontFamily, color = palette.muted)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    FeedCardType.CONTACTS -> {
                                        val contactShortcuts = extras.homeShortcuts.filter { it.kind == com.example.data.ShortcutKind.CONTACT_CALL || it.kind == com.example.data.ShortcutKind.CONTACT_SMS }
                                        if (contactShortcuts.isEmpty()) {
                                            Text("Add a contact shortcut from Settings > Power Features.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                        } else {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                contactShortcuts.take(4).forEach { s ->
                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = palette.elevated,
                                                        border = BorderStroke(1.dp, palette.outline),
                                                        modifier = Modifier.clickable { com.example.services.ShortcutExecutor.launch(context, s) }
                                                    ) {
                                                        Row(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(Icons.Outlined.Phone, contentDescription = s.label, tint = palette.onSurface)
                                                            Spacer(Modifier.width(4.dp))
                                                            Text(s.label, style = MaterialTheme.typography.labelSmall, color = palette.onSurface)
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
                }
            }
        }
    }
}
