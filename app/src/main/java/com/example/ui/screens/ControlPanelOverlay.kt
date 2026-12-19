package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveOverlay
import com.example.data.ControlTileEntity
import com.example.data.ControlTileType
import com.example.data.LauncherSettings
import com.example.data.MediaTrackState
import com.example.data.NotificationEntry
import com.example.data.PanelTileSize
import com.example.data.PermissionKind
import com.example.data.ThemeMode
import com.example.services.LaunchNotificationListenerService
import com.example.services.PermissionHelper
import com.example.services.SystemControlHelper
import com.example.ui.components.DotGridBackground
import com.example.ui.components.DotMatrixText
import com.example.ui.components.FlatCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceMonoFontFamily
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private data class PanelItem(
    val type: ControlTileType,
    val size: PanelTileSize
)

private data class PlacedPanelItem(
    val item: PanelItem,
    val index: Int,
    val row: Int,
    val col: Int
)

private fun defaultPanelItems(): List<PanelItem> = listOf(
    PanelItem(ControlTileType.WIFI, PanelTileSize.WIDE),
    PanelItem(ControlTileType.BLUETOOTH, PanelTileSize.WIDE),
    PanelItem(ControlTileType.BRIGHTNESS, PanelTileSize.TALL),
    PanelItem(ControlTileType.VOLUME, PanelTileSize.TALL),
    PanelItem(ControlTileType.TORCH, PanelTileSize.LARGE),
    PanelItem(ControlTileType.DND, PanelTileSize.SMALL),
    PanelItem(ControlTileType.ROTATION, PanelTileSize.SMALL),
    PanelItem(ControlTileType.BATTERY_SAVER, PanelTileSize.SMALL),
    PanelItem(ControlTileType.AIRPLANE, PanelTileSize.SMALL),
    PanelItem(ControlTileType.MOBILE_DATA, PanelTileSize.WIDE),
    PanelItem(ControlTileType.MEDIA, PanelTileSize.WIDE)
)

private fun parsePanelLayout(json: String): List<PanelItem> = runCatching {
    if (json.isBlank()) return defaultPanelItems()
    val arr = JSONArray(json)
    val parsed = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val t = runCatching { ControlTileType.valueOf(o.getString("type")) }.getOrNull() ?: continue
            val s = runCatching { PanelTileSize.valueOf(o.getString("size")) }.getOrDefault(t.defaultSize)
            val safeSize = if (s in t.allowedSizes) s else t.allowedSizes.first()
            add(PanelItem(t, safeSize))
        }
    }
    if (parsed.isEmpty()) defaultPanelItems() else parsed.distinctBy { it.type }
}.getOrDefault(defaultPanelItems())

private fun serializePanelLayout(items: List<PanelItem>): String = JSONArray().apply {
    items.forEach { it ->
        put(JSONObject().apply {
            put("type", it.type.name)
            put("size", it.size.name)
        })
    }
}.toString()

/** 4-column first-fit bin packer so resized tiles reflow cleanly with ZERO overlap. */
private fun packPanelGrid(items: List<PanelItem>, cols: Int = 4): Pair<List<PlacedPanelItem>, Int> {
    val occupied = mutableSetOf<Pair<Int, Int>>()
    val placed = mutableListOf<PlacedPanelItem>()
    var maxRow = 1
    items.forEachIndexed { idx, item ->
        val cs = item.size.colSpan.coerceAtMost(cols)
        val rs = item.size.rowSpan
        var foundRow = -1
        var foundCol = -1
        var r = 0
        while (foundRow < 0 && r < 40) {
            for (c in 0..(cols - cs)) {
                var fits = true
                for (dr in 0 until rs) {
                    for (dc in 0 until cs) {
                        if ((r + dr to c + dc) in occupied) {
                            fits = false
                            break
                        }
                    }
                    if (!fits) break
                }
                if (fits) {
                    foundRow = r
                    foundCol = c
                    break
                }
            }
            r++
        }
        if (foundRow >= 0) {
            for (dr in 0 until rs) {
                for (dc in 0 until cs) {
                    occupied.add(foundRow + dr to foundCol + dc)
                }
            }
            if (foundRow + rs > maxRow) maxRow = foundRow + rs
            placed.add(PlacedPanelItem(item, idx, foundRow, foundCol))
        }
    }
    return placed to maxRow
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ControlPanelOverlay(
    tiles: List<ControlTileEntity>,
    torchOn: Boolean,
    media: MediaTrackState,
    notifications: List<NotificationEntry>,
    batteryInfo: Pair<Int, Boolean>,
    settings: LauncherSettings,
    onToggleTorch: () -> Unit,
    onToggleTheme: () -> Unit,
    onSaveTiles: (List<ControlTileEntity>) -> Unit,
    onSaveLayoutJson: (String) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onClose: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    var editing by remember { mutableStateOf(false) }
    var items by remember(settings.panelLayoutJson) { mutableStateOf(parsePanelLayout(settings.panelLayoutJson)) }
    var showAddTray by remember { mutableStateOf(false) }
    var sizeMenuTarget by remember { mutableStateOf<PanelItem?>(null) }

    var dndOn by remember { mutableStateOf(SystemControlHelper.isDndEnabled(context)) }
    var autoRotateOn by remember { mutableStateOf(SystemControlHelper.isAutoRotateOn(context)) }
    var ringerLabel by remember { mutableStateOf(SystemControlHelper.getRingerLabel(context)) }
    var ringerMuted by remember { mutableStateOf(SystemControlHelper.isRingerMuted(context)) }
    var brightness by remember { mutableFloatStateOf(SystemControlHelper.getBrightnessFraction(context)) }
    var volume by remember { mutableFloatStateOf(SystemControlHelper.getVolumeFraction(context)) }
    var swipeCloseAccum by remember { mutableFloatStateOf(0f) }

    val hasNotifAccess = remember(notifications) { PermissionHelper.hasNotificationAccess(context) }

    // Subtle edit-mode jiggle
    val jiggleTransition = rememberInfiniteTransition(label = "tileJiggle")
    val jiggleAngle by jiggleTransition.animateFloat(
        initialValue = -1.1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(150), RepeatMode.Reverse),
        label = "jiggleAngle"
    )
    val effectiveJiggle = if (editing && !settings.reduceMotion) jiggleAngle else 0f

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(15_000L)
        }
    }
    val date = remember(now / 60_000L) { Date(now) }
    val timeStr = remember(date) { SimpleDateFormat("HH:mm", Locale.getDefault()).format(date) }
    val dateStr = remember(date) { SimpleDateFormat("EEE, dd MMM", Locale.getDefault()).format(date).uppercase() }

    val visibleItems = remember(items, settings.panelShowMediaCard) {
        if (settings.panelShowMediaCard) items else items.filterNot { it.type == ControlTileType.MEDIA }
    }
    val (placed, rowCount) = remember(visibleItems) { packPanelGrid(visibleItems, cols = 4) }

    val cornerDp = settings.panelTileCornerDp.dp
    val spacingDp = settings.panelTileSpacingDp.dp
    val useAccentActive = settings.panelActiveUseAccent

    fun tickHaptic() {
        if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    fun persist(next: List<PanelItem>) {
        items = next
        onSaveLayoutJson(serializePanelLayout(next))
    }

    fun handleTileTap(type: ControlTileType) {
        tickHaptic()
        when (type) {
            ControlTileType.TORCH -> onToggleTorch()
            ControlTileType.DND -> {
                SystemControlHelper.toggleDnd(context)
                dndOn = SystemControlHelper.isDndEnabled(context)
            }
            ControlTileType.ROTATION -> {
                SystemControlHelper.toggleRotationLock(context)
                autoRotateOn = SystemControlHelper.isAutoRotateOn(context)
            }
            ControlTileType.SOUND -> {
                SystemControlHelper.cycleRingerMode(context)
                ringerLabel = SystemControlHelper.getRingerLabel(context)
                ringerMuted = SystemControlHelper.isRingerMuted(context)
            }
            ControlTileType.DARK_MODE -> onToggleTheme()
            ControlTileType.WIFI -> SystemControlHelper.openSystemPanel(context, "wifi")
            ControlTileType.BLUETOOTH -> SystemControlHelper.openSystemPanel(context, "bluetooth")
            ControlTileType.AIRPLANE -> SystemControlHelper.openSystemPanel(context, "airplane")
            ControlTileType.MOBILE_DATA -> SystemControlHelper.openSystemPanel(context, "data")
            ControlTileType.LOCATION -> SystemControlHelper.openSystemPanel(context, "location")
            ControlTileType.BATTERY_SAVER -> SystemControlHelper.openSystemPanel(context, "battery_saver")
            ControlTileType.AOD -> onOpenOverlay(ActiveOverlay.AOD)
            ControlTileType.WALLPAPER -> onOpenOverlay(ActiveOverlay.WALLPAPER)
            ControlTileType.SETTINGS -> onOpenOverlay(ActiveOverlay.SETTINGS)
            ControlTileType.BRIGHTNESS, ControlTileType.VOLUME, ControlTileType.MEDIA -> Unit
        }
    }

    fun isTileActive(type: ControlTileType): Boolean = when (type) {
        ControlTileType.TORCH -> torchOn
        ControlTileType.DND -> dndOn
        ControlTileType.ROTATION -> !autoRotateOn
        ControlTileType.SOUND -> ringerMuted
        ControlTileType.DARK_MODE -> settings.themeMode == ThemeMode.DARK
        ControlTileType.MEDIA -> media.isPlaying
        else -> false
    }

    fun tileSubtitle(type: ControlTileType): String = when (type) {
        ControlTileType.TORCH -> if (torchOn) "ON" else "OFF"
        ControlTileType.DND -> if (dndOn) "ACTIVE" else "OFF"
        ControlTileType.ROTATION -> if (!autoRotateOn) "LOCKED" else "AUTO"
        ControlTileType.SOUND -> ringerLabel.uppercase()
        ControlTileType.DARK_MODE -> if (settings.themeMode == ThemeMode.DARK) "DARK" else "LIGHT"
        ControlTileType.BRIGHTNESS -> "${(brightness * 100).roundToInt()}%"
        ControlTileType.VOLUME -> "${(volume * 100).roundToInt()}%"
        ControlTileType.MEDIA -> media.artist
        ControlTileType.WIFI -> "System panel"
        ControlTileType.BLUETOOTH -> "Devices"
        ControlTileType.MOBILE_DATA -> "Network"
        ControlTileType.AIRPLANE -> "Mode"
        ControlTileType.LOCATION -> "GPS"
        ControlTileType.BATTERY_SAVER -> "Power"
        ControlTileType.AOD -> "Clock"
        ControlTileType.WALLPAPER -> "Studio"
        ControlTileType.SETTINGS -> "Launch"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.98f))
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        DotGridBackground(
            modifier = Modifier.fillMaxSize(),
            dotColor = if (editing) palette.onSurface.copy(alpha = 0.14f) else palette.dotSubtle
        )

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Dot-Matrix Clock, Battery, Edit / Add / Reset / Settings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DotMatrixText(
                            text = timeStr,
                            dotSize = 3.2.dp,
                            dotGap = 1.2.dp,
                            charGap = 3.6.dp,
                            color = palette.onSurface,
                            accentCharIndices = setOf(2),
                            accentColor = palette.accent
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(dateStr, style = MaterialTheme.typography.labelMedium, color = palette.muted)
                            Text("·", color = palette.muted)
                            val (pct, charging) = batteryInfo
                            Icon(
                                if (charging) Icons.Outlined.BatteryChargingFull else Icons.Outlined.BatteryStd,
                                contentDescription = "Battery",
                                tint = if (charging || pct <= 20) palette.accent else palette.onSurface,
                                modifier = Modifier.size(13.dp)
                            )
                            Text("$pct%", style = MaterialTheme.typography.labelMedium, color = if (pct <= 20) palette.accent else palette.onSurface)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (editing) {
                            CircularHeaderButton(
                                icon = Icons.Outlined.Add,
                                description = "Add tile",
                                active = false,
                                onClick = { showAddTray = true }
                            )
                            MonoPillChip(
                                label = "Done",
                                selected = true,
                                useAccent = true,
                                onClick = {
                                    persist(items)
                                    editing = false
                                },
                                modifier = Modifier.testTag("control_done_button")
                            )
                        } else {
                            CircularHeaderButton(
                                icon = Icons.Outlined.Edit,
                                description = "Edit Quick Settings",
                                active = false,
                                onClick = {
                                    tickHaptic()
                                    editing = true
                                },
                                modifier = Modifier.testTag("control_edit_button")
                            )
                            CircularHeaderButton(
                                icon = Icons.Outlined.Settings,
                                description = "Settings",
                                active = false,
                                onClick = { onOpenOverlay(ActiveOverlay.SETTINGS) }
                            )
                        }
                    }
                }

                // Edit Mode helper strip with Reset
                AnimatedVisibility(visible = editing, enter = fadeIn(), exit = fadeOut()) {
                    FlatCard(
                        cornerRadius = 20.dp,
                        borderColor = palette.accent,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Drag ● handle to resize · Tap tile for sizes · Long-press to reorder",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                "RESET",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        tickHaptic()
                                        persist(defaultPanelItems())
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // REAL 4-Column Reflowing Grid (Small 1x1, Wide 2x1, Tall 1x2, Large 2x2)
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val totalW = maxWidth
                    val cellW = (totalW - spacingDp * 3) / 4f
                    val cellH = (cellW * 0.96f).coerceIn(72.dp, 92.dp)
                    val gridH = cellH * rowCount + spacingDp * (rowCount - 1).coerceAtLeast(0)

                    Box(modifier = Modifier.fillMaxWidth().height(gridH)) {
                        placed.forEach { p ->
                            val item = p.item
                            val targetX = (cellW + spacingDp) * p.col
                            val targetY = (cellH + spacingDp) * p.row
                            val targetW = cellW * item.size.colSpan + spacingDp * (item.size.colSpan - 1)
                            val targetH = cellH * item.size.rowSpan + spacingDp * (item.size.rowSpan - 1)

                            val animX by animateDpAsState(targetX, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow), label = "tx")
                            val animY by animateDpAsState(targetY, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow), label = "ty")
                            val animW by animateDpAsState(targetW, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow), label = "tw")
                            val animH by animateDpAsState(targetH, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow), label = "th")

                            val active = isTileActive(item.type)
                            val activeBg = if (useAccentActive) palette.accent else palette.inverseSurface
                            val activeFg = if (useAccentActive) Color.White else palette.onInverseSurface
                            val bg by animateColorAsState(if (active) activeBg else palette.card, spring(stiffness = Spring.StiffnessMedium), label = "tbg")
                            val fg = if (active) activeFg else palette.onSurface

                            var dragAccumX by remember(item.type) { mutableFloatStateOf(0f) }
                            var dragAccumY by remember(item.type) { mutableFloatStateOf(0f) }
                            var reorderAccumX by remember(item.type) { mutableFloatStateOf(0f) }

                            Box(
                                modifier = Modifier
                                    .offset(x = animX, y = animY)
                                    .size(width = animW, height = animH)
                                    .graphicsLayer {
                                        rotationZ = if (p.index % 2 == 0) effectiveJiggle else -effectiveJiggle
                                    }
                                    .then(
                                        if (editing) {
                                            Modifier.pointerInput(item.type, items) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = {
                                                        reorderAccumX = 0f
                                                        tickHaptic()
                                                    },
                                                    onDrag = { change, drag ->
                                                        change.consume()
                                                        reorderAccumX += drag.x
                                                        val thresh = with(density) { cellW.toPx() * 0.7f }
                                                        if (reorderAccumX > thresh && p.index < items.lastIndex) {
                                                            val next = items.toMutableList()
                                                            val tmp = next[p.index + 1]
                                                            next[p.index + 1] = next[p.index]
                                                            next[p.index] = tmp
                                                            persist(next)
                                                            reorderAccumX = 0f
                                                            tickHaptic()
                                                        } else if (reorderAccumX < -thresh && p.index > 0) {
                                                            val next = items.toMutableList()
                                                            val tmp = next[p.index - 1]
                                                            next[p.index - 1] = next[p.index]
                                                            next[p.index] = tmp
                                                            persist(next)
                                                            reorderAccumX = 0f
                                                            tickHaptic()
                                                        }
                                                    }
                                                )
                                            }
                                        } else Modifier
                                    )
                            ) {
                                // Tile Body
                                Surface(
                                    onClick = {
                                        if (editing) sizeMenuTarget = item
                                        else handleTileTap(item.type)
                                    },
                                    shape = RoundedCornerShape(cornerDp),
                                    color = bg,
                                    border = BorderStroke(
                                        palette.outlineThickness.coerceAtLeast(1.dp),
                                        if (editing) palette.accent else if (active) bg else palette.outline
                                    ),
                                    shadowElevation = 0.dp,
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    when (item.type) {
                                        ControlTileType.BRIGHTNESS -> SliderTileContent(
                                            icon = Icons.Outlined.BrightnessHigh,
                                            label = "BRIGHTNESS",
                                            value = brightness,
                                            size = item.size,
                                            onValueChange = { v ->
                                                brightness = v
                                                val ok = SystemControlHelper.setBrightnessFraction(context, v)
                                                if (!ok && !PermissionHelper.hasWriteSettings(context)) {
                                                    PermissionHelper.openPermissionSettings(context, PermissionKind.WRITE_SETTINGS)
                                                }
                                            }
                                        )
                                        ControlTileType.VOLUME -> SliderTileContent(
                                            icon = if (volume <= 0.02f) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                                            label = "VOLUME",
                                            value = volume,
                                            size = item.size,
                                            onValueChange = { v ->
                                                volume = v
                                                SystemControlHelper.setVolumeFraction(context, v)
                                            }
                                        )
                                        ControlTileType.MEDIA -> MediaTileContent(
                                            media = media,
                                            size = item.size
                                        )
                                        else -> StandardToggleContent(
                                            label = item.type.label,
                                            subtitle = tileSubtitle(item.type),
                                            icon = tileIcon(item.type, active),
                                            size = item.size,
                                            active = active,
                                            fg = fg
                                        )
                                    }
                                }

                                // Edit mode: Minus remove badge (top-right)
                                if (editing) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = 4.dp, y = (-4).dp)
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(palette.inverseSurface)
                                            .border(1.dp, palette.background, CircleShape)
                                            .clickable {
                                                tickHaptic()
                                                persist(items.filterNot { it.type == item.type })
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Remove, contentDescription = "Remove ${item.type.label}", tint = palette.onInverseSurface, modifier = Modifier.size(14.dp))
                                    }

                                    // Edit mode: Dot resize handle (bottom-right) with drag-to-snap!
                                    if (item.type.allowedSizes.size > 1) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(4.dp)
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(palette.background.copy(alpha = 0.85f))
                                                .border(1.dp, palette.accent, CircleShape)
                                                .pointerInput(item.type, item.size) {
                                                    detectDragGestures(
                                                        onDragStart = {
                                                            dragAccumX = 0f
                                                            dragAccumY = 0f
                                                        },
                                                        onDrag = { change, drag ->
                                                            change.consume()
                                                            dragAccumX += drag.x
                                                            dragAccumY += drag.y
                                                            val stepPx = with(density) { (cellW * 0.65f).toPx() }
                                                            val curCol = item.size.colSpan
                                                            val curRow = item.size.rowSpan
                                                            val wantCol = if (dragAccumX > stepPx) 2 else if (dragAccumX < -stepPx) 1 else curCol
                                                            val wantRow = if (dragAccumY > stepPx) 2 else if (dragAccumY < -stepPx) 1 else curRow
                                                            val match = item.type.allowedSizes.firstOrNull {
                                                                it.colSpan == wantCol && it.rowSpan == wantRow
                                                            }
                                                            if (match != null && match != item.size) {
                                                                tickHaptic()
                                                                val next = items.toMutableList()
                                                                val idx = next.indexOfFirst { it.type == item.type }
                                                                if (idx >= 0) {
                                                                    next[idx] = item.copy(size = match)
                                                                    persist(next)
                                                                }
                                                                dragAccumX = 0f
                                                                dragAccumY = 0f
                                                            }
                                                        }
                                                    )
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Box(Modifier.size(7.dp).clip(CircleShape).background(palette.accent))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Notification Panel
                SectionHeader(
                    title = if (notifications.isEmpty()) "NOTIFICATIONS" else "NOTIFICATIONS · ${notifications.size}",
                    accentDot = notifications.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (notifications.any { it.isClearable }) {
                                Text(
                                    "CLEAR ALL",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { LaunchNotificationListenerService.clearAllNotifications() }.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                "SYSTEM SHADE",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.muted,
                                modifier = Modifier.clip(RoundedCornerShape(50)).clickable {
                                    PermissionHelper.expandNotificationShade(context)
                                    onClose()
                                }.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                )

                if (!hasNotifAccess) {
                    FlatCard(
                        cornerRadius = cornerDp,
                        onClick = { PermissionHelper.openPermissionSettings(context, PermissionKind.NOTIFICATION_ACCESS) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.NotificationsNone, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("ENABLE NOTIFICATION ACCESS", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                                Text("Show live notification cards inside Launch.", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                            }
                            Text("GRANT", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                        }
                    }
                } else if (notifications.isEmpty()) {
                    FlatCard(cornerRadius = cornerDp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(18.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(palette.outline))
                            Spacer(Modifier.width(10.dp))
                            Text("NO NOTIFICATIONS", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        notifications.forEach { notif ->
                            NotificationShadeCard(
                                entry = notif,
                                cornerDp = cornerDp,
                                onOpen = {
                                    LaunchNotificationListenerService.openNotification(notif.key)
                                    onClose()
                                },
                                onDismiss = { LaunchNotificationListenerService.dismissNotification(notif.key) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // Bottom drag handle to close
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .clickable(onClick = onClose)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { swipeCloseAccum = 0f },
                            onDragEnd = {
                                if (swipeCloseAccum < -50f) onClose()
                                swipeCloseAccum = 0f
                            },
                            onVerticalDrag = { _, delta -> swipeCloseAccum += delta }
                        )
                    }
                    .testTag("close_control_panel_button"),
                contentAlignment = Alignment.Center
            ) {
                Box(Modifier.width(46.dp).height(4.dp).clip(CircleShape).background(palette.outline))
            }
        }

        // Size Picker Menu (when tapping a tile in Edit Mode)
        sizeMenuTarget?.let { target ->
            BasicAlertDialog(onDismissRequest = { sizeMenuTarget = null }) {
                FlatCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("RESIZE · ${target.type.label.uppercase()}", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                        target.type.allowedSizes.forEach { size ->
                            val isSelected = size == target.size
                            MonoPillChip(
                                label = size.label,
                                selected = isSelected,
                                useAccent = isSelected,
                                onClick = {
                                    tickHaptic()
                                    val next = items.toMutableList()
                                    val idx = next.indexOfFirst { it.type == target.type }
                                    if (idx >= 0) {
                                        next[idx] = target.copy(size = size)
                                        persist(next)
                                    }
                                    sizeMenuTarget = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }

        // Plus button: Add Tile tray
        if (showAddTray) {
            val existingTypes = items.map { it.type }.toSet()
            val available = ControlTileType.entries.filter { it !in existingTypes }
            BasicAlertDialog(onDismissRequest = { showAddTray = false }) {
                FlatCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("ADD TILES", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                            IconButton(onClick = { showAddTray = false }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.onSurface)
                            }
                        }
                        if (available.isEmpty()) {
                            Text("All tiles are already on the panel.", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                        } else {
                            available.chunked(2).forEach { pair ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    pair.forEach { t ->
                                        FlatCard(
                                            cornerRadius = 18.dp,
                                            backgroundColor = palette.elevated,
                                            onClick = {
                                                tickHaptic()
                                                persist(items + PanelItem(t, t.defaultSize))
                                                showAddTray = false
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(tileIcon(t, false), contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(t.label.uppercase(), style = MaterialTheme.typography.labelMedium, color = palette.onSurface, maxLines = 1)
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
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
private fun StandardToggleContent(
    label: String,
    subtitle: String,
    icon: ImageVector,
    size: PanelTileSize,
    active: Boolean,
    fg: Color
) {
    when (size) {
        PanelTileSize.SMALL -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(24.dp))
        }
        PanelTileSize.WIDE -> Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, color = fg.copy(alpha = 0.65f), maxLines = 1)
            }
        }
        PanelTileSize.TALL -> Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(26.dp))
            Text(label.uppercase(), style = MaterialTheme.typography.labelMedium, fontSize = 9.sp, color = fg, maxLines = 1)
        }
        PanelTileSize.LARGE -> Column(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(fg.copy(alpha = if (active) 0.16f else 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(24.dp))
            }
            Column {
                Text(label.uppercase(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = fg)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = fg.copy(alpha = 0.68f))
            }
        }
    }
}

@Composable
private fun SliderTileContent(
    icon: ImageVector,
    label: String,
    value: Float,
    size: PanelTileSize,
    onValueChange: (Float) -> Unit
) {
    val palette = LaunchTokens.palette
    val clamped = value.coerceIn(0f, 1f)
    val isVertical = size == PanelTileSize.TALL || size == PanelTileSize.LARGE

    if (isVertical) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onValueChange((1f - offset.y / sizePxHeight(this)).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        onValueChange((1f - change.position.y / sizePxHeight(this)).coerceIn(0f, 1f))
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(clamped.coerceAtLeast(0.08f))
                    .background(palette.inverseSurface)
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "${(clamped * 100).roundToInt()}%",
                    fontFamily = SpaceMonoFontFamily,
                    fontSize = 11.sp,
                    color = if (clamped > 0.85f) palette.onInverseSurface else palette.onSurface
                )
                Icon(
                    icon,
                    contentDescription = label,
                    tint = if (clamped > 0.16f) palette.onInverseSurface else palette.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onValueChange((change.position.x / sizePxWidth(this)).coerceIn(0f, 1f))
                    }
                }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(clamped.coerceAtLeast(0.08f))
                    .background(palette.inverseSurface)
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(icon, contentDescription = label, tint = if (clamped > 0.2f) palette.onInverseSurface else palette.onSurface, modifier = Modifier.size(20.dp))
                Text(
                    "${(clamped * 100).roundToInt()}%",
                    fontFamily = SpaceMonoFontFamily,
                    fontSize = 11.sp,
                    color = if (clamped > 0.82f) palette.onInverseSurface else palette.onSurface
                )
            }
        }
    }
}

private fun sizePxHeight(scope: androidx.compose.ui.input.pointer.PointerInputScope): Float =
    scope.size.height.toFloat().coerceAtLeast(1f)

private fun sizePxWidth(scope: androidx.compose.ui.input.pointer.PointerInputScope): Float =
    scope.size.width.toFloat().coerceAtLeast(1f)

@Composable
private fun MediaTileContent(
    media: MediaTrackState,
    size: PanelTileSize
) {
    val palette = LaunchTokens.palette
    val fg = if (media.isPlaying) palette.onInverseSurface else palette.onSurface
    if (size == PanelTileSize.LARGE) {
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = if (media.isPlaying) fg else palette.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("MEDIA", style = MaterialTheme.typography.labelMedium, color = fg.copy(alpha = 0.7f))
            }
            Column {
                Text(media.title, style = MaterialTheme.typography.titleMedium, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(media.artist, style = MaterialTheme.typography.bodyMedium, color = fg.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { LaunchNotificationListenerService.skipPrevious() }) {
                    Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous", tint = fg, modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { LaunchNotificationListenerService.playPause() }) {
                    Icon(if (media.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = "Play/Pause", tint = fg, modifier = Modifier.size(26.dp))
                }
                IconButton(onClick = { LaunchNotificationListenerService.skipNext() }) {
                    Icon(Icons.Outlined.SkipNext, contentDescription = "Next", tint = fg, modifier = Modifier.size(20.dp))
                }
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(media.title, style = MaterialTheme.typography.labelLarge, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(media.artist, style = MaterialTheme.typography.labelSmall, fontSize = 9.sp, color = fg.copy(alpha = 0.65f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { LaunchNotificationListenerService.playPause() }) {
                Icon(if (media.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, contentDescription = "Play/Pause", tint = fg, modifier = Modifier.size(22.dp))
            }
        }
    }
}

@Composable
private fun NotificationShadeCard(
    entry: NotificationEntry,
    cornerDp: Dp,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LaunchTokens.palette
    val timeLabel = remember(entry.postTime) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(entry.postTime))
    }

    FlatCard(cornerRadius = cornerDp, onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp).fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(Modifier.size(6.dp).clip(CircleShape).background(palette.accent))
                    Text(entry.appLabel.uppercase(), style = MaterialTheme.typography.labelMedium, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                    Text("· $timeLabel", style = MaterialTheme.typography.labelMedium, fontSize = 9.sp, color = palette.muted)
                }
                Text(entry.title, style = MaterialTheme.typography.titleMedium, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (entry.text.isNotBlank()) {
                    Text(entry.text, style = MaterialTheme.typography.bodyMedium, color = palette.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            if (entry.isClearable) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Dismiss", tint = palette.muted, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun CircularHeaderButton(
    icon: ImageVector,
    description: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LaunchTokens.palette
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (active) palette.inverseSurface else palette.card,
        border = BorderStroke(1.dp, if (active) palette.inverseSurface else palette.outline),
        shadowElevation = 0.dp,
        modifier = modifier.size(48.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = if (active) palette.onInverseSurface else palette.onSurface, modifier = Modifier.size(20.dp))
        }
    }
}

private fun tileIcon(type: ControlTileType, active: Boolean): ImageVector = when (type) {
    ControlTileType.WIFI -> Icons.Outlined.Wifi
    ControlTileType.BLUETOOTH -> Icons.Outlined.Bluetooth
    ControlTileType.BRIGHTNESS -> Icons.Outlined.BrightnessHigh
    ControlTileType.VOLUME -> Icons.AutoMirrored.Outlined.VolumeUp
    ControlTileType.MEDIA -> Icons.Outlined.MusicNote
    ControlTileType.TORCH -> Icons.Outlined.FlashlightOn
    ControlTileType.DND -> Icons.Outlined.DoNotDisturbOn
    ControlTileType.ROTATION -> Icons.Outlined.ScreenRotation
    ControlTileType.BATTERY_SAVER -> Icons.Outlined.BatterySaver
    ControlTileType.AIRPLANE -> Icons.Outlined.AirplanemodeActive
    ControlTileType.MOBILE_DATA -> Icons.Outlined.DataUsage
    ControlTileType.SOUND -> if (active) Icons.Outlined.Vibration else Icons.AutoMirrored.Outlined.VolumeUp
    ControlTileType.LOCATION -> Icons.Outlined.LocationOn
    ControlTileType.DARK_MODE -> Icons.Outlined.Contrast
    ControlTileType.AOD -> Icons.Outlined.Bedtime
    ControlTileType.WALLPAPER -> Icons.Outlined.Wallpaper
    ControlTileType.SETTINGS -> Icons.Outlined.Settings
}
