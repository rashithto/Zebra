package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowLeft
import androidx.compose.material.icons.outlined.ArrowRight
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MediaTrackState
import com.example.data.PermissionKind
import com.example.services.CalendarHelper
import com.example.services.FeedCalendarEvent
import com.example.services.LaunchNotificationListenerService
import com.example.services.MiniGamesLogic
import com.example.services.OnlineAlbumArtFetcher
import com.example.services.PermissionHelper
import com.example.services.PhotoBitmapCache
import com.example.services.SystemStatsHelper
import com.example.services.TypographicClockFormatter
import com.example.services.VoiceRecorderHelper
import com.example.ui.components.MonoPillChip
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.PlayfairDisplayFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.util.Calendar
import kotlin.random.Random

/** Word clock widget displaying natural phrases like "quarter past five". */
@Composable
fun TypographicClockWidget(fg: Color, accent: Color) {
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            tick = System.currentTimeMillis()
            val delayMs = (60_000L - (tick % 60_000L) + 100L).coerceIn(1000L, 61_000L)
            delay(delayMs)
        }
    }
    val phrase = remember(tick / 60_000L) {
        val cal = Calendar.getInstance()
        TypographicClockFormatter.format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }
    val words = remember(phrase) { phrase.split(" ") }
    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text("IT IS", fontFamily = GeistMonoFontFamily, fontSize = 10.sp, letterSpacing = 1.6.sp, color = fg.copy(alpha = 0.55f))
        Spacer(Modifier.height(4.dp))
        Text(
            text = phrase.replaceFirstChar { it.uppercase() },
            fontFamily = PlayfairDisplayFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (words.size >= 4) 24.sp else 28.sp,
            lineHeight = 30.sp,
            color = fg
        )
        Spacer(Modifier.height(6.dp))
        Box(modifier = Modifier.size(width = 28.dp, height = 3.dp).clip(CircleShape).background(accent))
    }
}

/** Single-photo or slideshow Photos widget using the zero-permission Android Photo Picker. */
@Composable
fun PhotosWidget(fg: Color, accent: Color, widgetId: Long = 0L) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("launch_photos_widget", android.content.Context.MODE_PRIVATE) }
    val prefKey = remember(widgetId) { if (widgetId == 0L) "uris" else "uris_$widgetId" }
    var uris by remember(prefKey) {
        mutableStateOf(
            (prefs.getString(prefKey, null) ?: if (widgetId == 0L) prefs.getString("uris", "") else "")
                .orEmpty().split("|").filter { it.isNotBlank() }
        )
    }
    var currentIndex by remember { mutableIntStateOf(0) }
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 8)
    ) { picked ->
        if (picked.isNotEmpty()) {
            val saved = picked.map { uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                uri.toString()
            }
            uris = saved
            currentIndex = 0
            prefs.edit().putString(prefKey, saved.joinToString("|")).apply()
        }
    }

    LaunchedEffect(uris, currentIndex) {
        if (uris.isNotEmpty()) {
            val startIdx = currentIndex % uris.size
            var loaded: Bitmap? = null
            var foundIdx = startIdx
            for (offset in uris.indices) {
                val idx = (startIdx + offset) % uris.size
                val candidate = PhotoBitmapCache.loadDownsampled(context, uris[idx], maxSize = 640)
                if (candidate != null) {
                    loaded = candidate
                    foundIdx = idx
                    break
                }
            }
            bitmap = loaded
            if (uris.size > 1 && loaded != null) {
                delay(5000L)
                currentIndex = (foundIdx + 1) % uris.size
            }
        } else {
            bitmap = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable {
                runCatching {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }
            },
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "Chosen photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            if (uris.size > 1) {
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    uris.forEachIndexed { idx, _ ->
                        Box(
                            modifier = Modifier
                                .size(if (idx == currentIndex % uris.size) 6.dp else 4.dp)
                                .clip(CircleShape)
                                .background(if (idx == currentIndex % uris.size) accent else Color.White.copy(alpha = 0.65f))
                        )
                    }
                }
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = "Pick photos", tint = fg.copy(alpha = 0.7f), modifier = Modifier.size(28.dp))
                Text("Tap to pick photo or slideshow", style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.7f))
            }
        }
    }
}

/** Playable 2048 mini-game widget with directional buttons, score, and reset. */
@Composable
fun Game2048Widget(fg: Color, accent: Color) {
    fun spawnTile(grid: IntArray): IntArray {
        val copy = grid.copyOf()
        val empties = copy.indices.filter { copy[it] == 0 }
        if (empties.isNotEmpty()) {
            copy[empties[Random.nextInt(empties.size)]] = if (Random.nextFloat() < 0.9f) 2 else 4
        }
        return copy
    }

    fun newBoard(): IntArray = spawnTile(spawnTile(IntArray(16)))

    var board by remember { mutableStateOf(newBoard()) }
    var score by remember { mutableIntStateOf(0) }

    fun move(dir: Int) { // 0=left, 1=right, 2=up, 3=down
        val next = IntArray(16)
        var gain = 0
        for (i in 0 until 4) {
            val line = IntArray(4) { j ->
                when (dir) {
                    0 -> board[i * 4 + j]
                    1 -> board[i * 4 + (3 - j)]
                    2 -> board[j * 4 + i]
                    else -> board[(3 - j) * 4 + i]
                }
            }
            val (slid, g) = MiniGamesLogic.slideLineLeft(line)
            gain += g
            for (j in 0 until 4) {
                when (dir) {
                    0 -> next[i * 4 + j] = slid[j]
                    1 -> next[i * 4 + (3 - j)] = slid[j]
                    2 -> next[j * 4 + i] = slid[j]
                    else -> next[(3 - j) * 4 + i] = slid[j]
                }
            }
        }
        if (!next.contentEquals(board)) {
            board = spawnTile(next)
            score += gain
        }
    }

    val isGameOver = remember(board) { !MiniGamesLogic.has2048Moves(board) }

    Column(modifier = Modifier.fillMaxSize().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (isGameOver) "2048 · GAME OVER ($score)" else "2048 · $score",
                fontFamily = GeistMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (isGameOver) accent else fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { board = newBoard(); score = 0 }) {
                Icon(Icons.Outlined.Refresh, "Reset", tint = accent, modifier = Modifier.size(16.dp))
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { move(0) }) { Icon(Icons.Outlined.ArrowLeft, "Left", tint = fg, modifier = Modifier.size(18.dp)) }
            IconButton(onClick = { move(2) }) { Icon(Icons.Outlined.ArrowUpward, "Up", tint = fg, modifier = Modifier.size(18.dp)) }
            IconButton(onClick = { move(3) }) { Icon(Icons.Outlined.ArrowDownward, "Down", tint = fg, modifier = Modifier.size(18.dp)) }
            IconButton(onClick = { move(1) }) { Icon(Icons.Outlined.ArrowRight, "Right", tint = fg, modifier = Modifier.size(18.dp)) }
        }
        Column(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (r in 0 until 4) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until 4) {
                        val v = board[r * 4 + c]
                        val bg = when {
                            v == 0 -> fg.copy(alpha = 0.08f)
                            v >= 64 -> accent.copy(alpha = 0.72f)
                            v >= 16 -> accent.copy(alpha = 0.36f)
                            else -> fg.copy(alpha = 0.2f)
                        }
                        Box(
                            modifier = Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(8.dp)).background(bg),
                            contentAlignment = Alignment.Center
                        ) {
                            if (v > 0) {
                                Text(v.toString(), fontFamily = GeistMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = if (v >= 64) Color.White else fg)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Reaction tester widget measuring tap response time in milliseconds. */
@Composable
fun ReactionTesterWidget(fg: Color, accent: Color) {
    var phase by remember { mutableStateOf("IDLE") } // IDLE, WAIT, GO, TOO_SOON, RESULT
    var goTimeMs by remember { mutableLongStateOf(0L) }
    var lastMs by remember { mutableLongStateOf(0L) }
    var bestMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(phase) {
        if (phase == "WAIT") {
            delay(Random.nextLong(1400L, 3800L))
            if (phase == "WAIT") {
                goTimeMs = System.currentTimeMillis()
                phase = "GO"
            }
        }
    }

    val boxBg = when (phase) {
        "GO" -> Color(0xFF1B8E5A).copy(alpha = 0.85f)
        "WAIT" -> accent.copy(alpha = 0.35f)
        else -> Color.Transparent
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(boxBg)
            .clickable {
                when (phase) {
                    "IDLE", "RESULT", "TOO_SOON" -> phase = "WAIT"
                    "WAIT" -> phase = "TOO_SOON"
                    "GO" -> {
                        val delta = (System.currentTimeMillis() - goTimeMs).coerceAtLeast(1L)
                        lastMs = delta
                        if (bestMs == 0L || delta < bestMs) bestMs = delta
                        phase = "RESULT"
                    }
                }
            }
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val headline = when (phase) {
                "IDLE" -> "Tap to test"
                "WAIT" -> "Wait..."
                "GO" -> "TAP NOW!"
                "TOO_SOON" -> "Too soon"
                else -> "${lastMs} ms"
            }
            Text(headline, fontFamily = DotoFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = if (phase == "GO") Color.White else fg, textAlign = TextAlign.Center)
            if (bestMs > 0L) {
                Text("Best: ${bestMs} ms", fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = if (phase == "GO") Color.White.copy(alpha = 0.85f) else fg.copy(alpha = 0.6f))
            }
        }
    }
}

/** Playable Tic-Tac-Toe widget vs smart local AI. */
@Composable
fun TicTacToeWidget(fg: Color, accent: Color) {
    var board by remember { mutableStateOf(List(9) { "" }) }
    val winner = remember(board) { MiniGamesLogic.checkTicTacToeWinner(board) }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(
                when (winner) {
                    "X" -> "You win!"
                    "O" -> "AI wins"
                    "DRAW" -> "Draw"
                    else -> "Tic-Tac-Toe"
                },
                fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = fg
            )
            IconButton(onClick = { board = List(9) { "" } }) {
                Icon(Icons.Outlined.Refresh, contentDescription = "Reset game", tint = accent, modifier = Modifier.size(16.dp))
            }
        }
        Column(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (r in 0 until 3) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (c in 0 until 3) {
                        val idx = r * 3 + c
                        val mark = board[idx]
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(8.dp))
                                .background(fg.copy(alpha = 0.09f))
                                .clickable(enabled = mark.isEmpty() && winner == null) {
                                    val afterHuman = board.toMutableList().apply { this[idx] = "X" }
                                    if (MiniGamesLogic.checkTicTacToeWinner(afterHuman) == null) {
                                        val aiIdx = MiniGamesLogic.bestAiMove(afterHuman)
                                        if (aiIdx != null) afterHuman[aiIdx] = "O"
                                    }
                                    board = afterHuman
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                mark,
                                fontFamily = DotoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = if (mark == "X") accent else fg
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Enhanced Music widget with album art, optional online artwork, progress bar, and live controls. */
@Composable
fun EnhancedMusicWidget(
    media: MediaTrackState,
    fg: Color,
    accent: Color,
    onlineArtworkEnabled: Boolean
) {
    val context = LocalContext.current
    var hasNotif by remember { mutableStateOf(PermissionHelper.hasNotificationAccess(context)) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasNotif = PermissionHelper.hasNotificationAccess(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    var onlineArt by remember(media.title, media.artist, onlineArtworkEnabled) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(media.title, media.artist, media.artBitmap, onlineArtworkEnabled) {
        if (media.artBitmap == null && onlineArtworkEnabled && media.hasActiveSession) {
            onlineArt = OnlineAlbumArtFetcher.fetchArtwork(media.title, media.artist)
        } else {
            onlineArt = null
        }
    }

    val art = media.artBitmap ?: onlineArt
    val progress = if (media.durationMs > 0L) (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.SpaceBetween) {
        if (!hasNotif) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Grant Notification Access for live music", style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.7f), modifier = Modifier.weight(1f))
                MonoPillChip("Allow", selected = true, useAccent = true, onClick = {
                    PermissionHelper.openPermissionSettings(context, PermissionKind.NOTIFICATION_ACCESS)
                })
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp)).background(fg.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (art != null) {
                        Image(bitmap = art.asImageBitmap(), contentDescription = "Album art", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Outlined.MusicNote, null, tint = accent, modifier = Modifier.size(22.dp))
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(media.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(media.artist, style = MaterialTheme.typography.labelSmall, color = fg.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                IconButton(onClick = { LaunchNotificationListenerService.skipPrevious() }) {
                    Icon(Icons.Outlined.SkipPrevious, "Previous", tint = fg, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { LaunchNotificationListenerService.playPause() }) {
                    Icon(if (media.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Play or pause", tint = accent, modifier = Modifier.size(24.dp))
                }
                IconButton(onClick = { LaunchNotificationListenerService.skipNext() }) {
                    Icon(Icons.Outlined.SkipNext, "Next", tint = fg, modifier = Modifier.size(20.dp))
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                color = accent,
                trackColor = fg.copy(alpha = 0.15f),
                modifier = Modifier.fillMaxWidth().height(3.dp).clip(CircleShape)
            )
        }
    }
}

/** Calendar events widget with real READ_CALENDAR permission card (never fake data). */
@Composable
fun EnhancedCalendarWidget(fg: Color, accent: Color) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var hasPerm by remember { mutableStateOf(CalendarHelper.hasReadCalendar(context)) }
    var events by remember { mutableStateOf<List<FeedCalendarEvent>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasPerm = CalendarHelper.hasReadCalendar(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPerm = granted
        if (granted) {
            scope.launch {
                events = CalendarHelper.loadTodayAndTomorrowEvents(context)
                loaded = true
            }
        }
    }
    LaunchedEffect(hasPerm) {
        if (hasPerm) {
            events = CalendarHelper.loadTodayAndTomorrowEvents(context)
            loaded = true
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("CALENDAR", fontFamily = GeistMonoFontFamily, fontSize = 10.sp, letterSpacing = 1.2.sp, color = fg.copy(alpha = 0.6f))
        if (!hasPerm) {
            Text("Optional: allow Read Calendar to show today's and tomorrow's events on-device.", style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.72f))
            MonoPillChip("Allow Calendar", selected = true, useAccent = true, onClick = {
                runCatching { launcher.launch(Manifest.permission.READ_CALENDAR) }
            })
        } else if (events.isEmpty() && loaded) {
            Text("No upcoming events today or tomorrow.", style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.65f))
        } else {
            events.take(4).forEach { ev ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(ev.title, style = MaterialTheme.typography.bodySmall, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(8.dp))
                    Text(ev.formatRange(), fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = accent)
                }
            }
        }
    }
}

/** Inline Voice Recorder & Player widget with optional RECORD_AUDIO permission card. */
@Composable
fun VoiceNotesWidget(fg: Color, accent: Color) {
    val context = LocalContext.current
    var hasMic by remember { mutableStateOf(PermissionHelper.hasMicrophone(context)) }
    var isRecording by remember { mutableStateOf(false) }
    val latestIsRecording by androidx.compose.runtime.rememberUpdatedState(isRecording)
    var playingName by remember { mutableStateOf<String?>(null) }
    var recordings by remember { mutableStateOf(VoiceRecorderHelper.listRecordings(context)) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                hasMic = PermissionHelper.hasMicrophone(context)
                recordings = VoiceRecorderHelper.listRecordings(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasMic = granted
    }
    DisposableEffect(Unit) {
        onDispose {
            if (latestIsRecording) VoiceRecorderHelper.stopRecording()
            VoiceRecorderHelper.stopPlayback()
        }
    }

    Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!hasMic) {
            Text("Microphone permission needed to record voice notes.", style = MaterialTheme.typography.bodySmall, color = fg.copy(alpha = 0.7f))
            MonoPillChip("Allow Mic", selected = true, useAccent = true, onClick = {
                runCatching { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
            })
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(if (isRecording) "Recording…" else "Voice Notes (${recordings.size})", fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = if (isRecording) accent else fg)
                IconButton(onClick = {
                    if (isRecording) {
                        VoiceRecorderHelper.stopRecording()
                        isRecording = false
                        recordings = VoiceRecorderHelper.listRecordings(context)
                    } else {
                        isRecording = VoiceRecorderHelper.startRecording(context) != null
                    }
                }) {
                    Icon(if (isRecording) Icons.Outlined.Stop else Icons.Outlined.Mic, "Record or stop", tint = accent, modifier = Modifier.size(20.dp))
                }
            }
            recordings.take(2).forEach { file ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(file.nameWithoutExtension.takeLast(8), fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = fg, maxLines = 1, modifier = Modifier.weight(1f))
                    IconButton(onClick = {
                        if (playingName == file.name) {
                            VoiceRecorderHelper.stopPlayback()
                            playingName = null
                        } else {
                            playingName = file.name
                            VoiceRecorderHelper.play(file) { playingName = null }
                        }
                    }) {
                        Icon(if (playingName == file.name) Icons.Outlined.Stop else Icons.Outlined.PlayArrow, "Play", tint = fg, modifier = Modifier.size(16.dp))
                    }
                    IconButton(onClick = {
                        if (playingName == file.name) playingName = null
                        VoiceRecorderHelper.delete(file)
                        recordings = VoiceRecorderHelper.listRecordings(context)
                    }) {
                        Icon(Icons.Outlined.DeleteOutline, "Delete", tint = fg.copy(alpha = 0.6f), modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}

/** Real System stats widget showing Battery, Storage, RAM, and UsageStats screen time. */
@Composable
fun EnhancedSystemWidget(batteryInfo: Pair<Int, Boolean>, fg: Color, accent: Color) {
    val context = LocalContext.current
    var resumeTick by remember { mutableIntStateOf(0) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val stats = remember(resumeTick, batteryInfo.first) { SystemStatsHelper.read(context) }
    val hasUsage = remember(resumeTick) { PermissionHelper.hasUsageAccess(context) }

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("SYSTEM", fontFamily = GeistMonoFontFamily, fontSize = 10.sp, letterSpacing = 1.2.sp, color = fg.copy(alpha = 0.6f))
        Text("BAT ${batteryInfo.first}%${if (batteryInfo.second) " ⚡" else ""} · RAM ${"%.1f".format(stats.ramUsedGb)}/${"%.0f".format(stats.ramTotalGb)}G", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = fg)
        Text("STR ${"%.0f".format(stats.storageUsedGb)}/${"%.0f".format(stats.storageTotalGb)}G", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = fg.copy(alpha = 0.8f))
        if (hasUsage && stats.screenTimeMinutesToday != null) {
            Text("SCREEN ${stats.screenTimeMinutesToday}m today", fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = accent)
        } else {
            MonoPillChip(
                label = "Allow Usage Access",
                selected = false,
                useAccent = true,
                onClick = { PermissionHelper.openPermissionSettings(context, PermissionKind.USAGE_ACCESS) }
            )
        }
    }
}
