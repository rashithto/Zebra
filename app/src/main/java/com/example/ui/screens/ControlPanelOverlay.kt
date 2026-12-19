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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.BatteryStd
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.Bolt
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
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ScreenLockRotation
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiTethering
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
import androidx.compose.runtime.rememberCoroutineScope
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
import android.Manifest
import android.media.AudioManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import com.example.data.ActiveOverlay
import com.example.data.ControlTileEntity
import com.example.data.ControlTileType
import com.example.data.LauncherSettings
import com.example.data.MediaTrackState
import com.example.data.NotificationEntry
import com.example.data.PanelTileSize
import com.example.data.PermissionKind
import com.example.data.ThemeMode
import com.example.services.BluetoothHelper
import com.example.services.BtDeviceItem
import com.example.services.LaunchNotificationListenerService
import com.example.services.LiveSystemState
import com.example.services.PermissionHelper
import com.example.services.PrivacyState
import com.example.services.AccessibilityToggleController
import com.example.services.DirectToggleAccessStatus
import com.example.services.SystemControlHelper
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Hearing
import androidx.compose.material.icons.outlined.NoiseControlOff
import androidx.compose.material.icons.outlined.SpatialAudioOff
import com.example.ui.components.DotGridBackground
import com.example.ui.components.DotMatrixText
import com.example.ui.components.FlatCard
import com.example.ui.components.FrostedCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.NothingToggleSwitch
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.GeistFontFamily
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceMonoFontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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
    PanelItem(ControlTileType.MOBILE_DATA, PanelTileSize.WIDE),
    PanelItem(ControlTileType.BLUETOOTH, PanelTileSize.WIDE),
    PanelItem(ControlTileType.HOTSPOT, PanelTileSize.SMALL),
    PanelItem(ControlTileType.AIRPLANE, PanelTileSize.SMALL),
    PanelItem(ControlTileType.BRIGHTNESS, PanelTileSize.TALL),
    PanelItem(ControlTileType.VOLUME, PanelTileSize.TALL),
    PanelItem(ControlTileType.TORCH, PanelTileSize.LARGE),
    PanelItem(ControlTileType.DND, PanelTileSize.SMALL),
    PanelItem(ControlTileType.ROTATION, PanelTileSize.SMALL),
    PanelItem(ControlTileType.BATTERY_SAVER, PanelTileSize.SMALL),
    PanelItem(ControlTileType.MEDIA, PanelTileSize.WIDE)
)

private fun parsePanelLayout(json: String): List<PanelItem> = runCatching {
    if (json.isBlank()) return defaultPanelItems()
    val arr = JSONArray(json)
    val parsed = buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val t = runCatching { ControlTileType.valueOf(o.optString("type", "")) }.getOrNull() ?: continue
            val s = runCatching { PanelTileSize.valueOf(o.optString("size", "")) }.getOrDefault(t.defaultSize)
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun ControlPanelOverlay(
    tiles: List<ControlTileEntity>,
    torchOn: Boolean,
    media: MediaTrackState,
    notifications: List<NotificationEntry>,
    batteryInfo: Pair<Int, Boolean>,
    settings: LauncherSettings,
    initialTab: String = "CONTROLS",
    privacyState: PrivacyState = PrivacyState(),
    liveState: LiveSystemState = LiveSystemState(),
    onShowMessage: (String) -> Unit = {},
    onRefreshState: () -> Unit = {},
    onToggleTorch: () -> Unit,
    onToggleTheme: () -> Unit,
    onSaveTiles: (List<ControlTileEntity>) -> Unit,
    onSaveLayoutJson: (String) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    isSystemOverlay: Boolean = false,
    onClose: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    var editing by remember { mutableStateOf(false) }
    var items by remember(settings.panelLayoutJson) { mutableStateOf(parsePanelLayout(settings.panelLayoutJson)) }
    var showAddTray by remember { mutableStateOf(false) }
    var showBluetoothSheet by remember { mutableStateOf(false) }
    var sizeMenuTarget by remember { mutableStateOf<PanelItem?>(null) }

    var brightness by remember { mutableStateOf<Float?>(liveState.brightnessFraction) }
    var volume by remember { mutableStateOf<Float?>(liveState.volumeFraction) }
    LaunchedEffect(liveState.brightnessFraction) { brightness = liveState.brightnessFraction }
    LaunchedEffect(liveState.volumeFraction) { volume = liveState.volumeFraction }
    var swipeCloseAccum by remember { mutableFloatStateOf(0f) }

    // Refresh real system state immediately whenever returning from a Settings panel or resuming.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshState()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val hasNotifAccess = remember(notifications) { PermissionHelper.hasNotificationAccess(context) }

    // Shared edit-mode jiggle transition created ONLY when actively editing (zero idle animations!)
    val effectiveJiggle = rememberSharedJiggleAngle(editing && !settings.reduceMotion && !settings.performanceMode)

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val current = System.currentTimeMillis()
                now = current
                val delayMs = (60_000L - (current % 60_000L) + 50L).coerceIn(500L, 61_000L)
                delay(delayMs)
            }
        }
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dateFmt = remember { SimpleDateFormat("EEE, dd MMM", Locale.getDefault()) }
    val date = remember(now / 60_000L) { Date(now) }
    val timeStr = remember(date, timeFmt) { timeFmt.format(date) }
    val dateStr = remember(date, dateFmt) { dateFmt.format(date).uppercase() }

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

    fun tileSettingsTarget(type: ControlTileType): String? = when (type) {
        ControlTileType.WIFI -> "wifi"
        ControlTileType.BLUETOOTH -> "bluetooth"
        ControlTileType.MOBILE_DATA -> "data"
        ControlTileType.HOTSPOT -> "hotspot"
        ControlTileType.AIRPLANE -> "airplane"
        ControlTileType.DND -> "dnd"
        ControlTileType.ROTATION -> "rotation"
        ControlTileType.BRIGHTNESS -> "brightness"
        ControlTileType.VOLUME -> "volume"
        ControlTileType.SOUND -> "sound"
        ControlTileType.DARK_MODE -> "dark"
        ControlTileType.BATTERY_SAVER -> "battery_saver"
        ControlTileType.LOCATION -> "location"
        ControlTileType.TORCH -> "torch"
        else -> null
    }

    val isDirectToggleBusy by AccessibilityToggleController.isRunningState.collectAsState()

    fun runDirectOrOpen(target: String) {
        if (isDirectToggleBusy || AccessibilityToggleController.isRunning()) return
        val canUseA11y = settings.directTogglesEnabled &&
            AccessibilityToggleController.isTargetSupported(target) &&
            AccessibilityToggleController.getAccessStatus(context) == DirectToggleAccessStatus.READY
        if (canUseA11y) {
            val isDarkSurface = palette.background.red < 0.5f
            scope.launch {
                val res = SystemControlHelper.tryDirectToggle(context, target, darkTheme = isDarkSurface)
                onRefreshState()
                if (!res.succeeded && res.reason != "Busy" && !res.reason.startsWith("Cancelled")) {
                    SystemControlHelper.openSystemPanel(context, target)
                    if (isSystemOverlay) onClose()
                }
            }
        } else {
            SystemControlHelper.openSystemPanel(context, target)
            if (isSystemOverlay) onClose()
        }
    }

    fun handleTileTap(type: ControlTileType) {
        if (isDirectToggleBusy || AccessibilityToggleController.isRunning()) return
        tickHaptic()
        when (type) {
            ControlTileType.TORCH -> onToggleTorch()
            ControlTileType.DND -> {
                val hasPerm = PermissionHelper.hasDndPolicy(context)
                SystemControlHelper.toggleDnd(context)
                onRefreshState()
                if (isSystemOverlay && !hasPerm) onClose()
            }
            ControlTileType.ROTATION -> {
                val hasPerm = PermissionHelper.hasWriteSettings(context)
                SystemControlHelper.toggleRotationLock(context)
                onRefreshState()
                if (isSystemOverlay && !hasPerm) onClose()
            }
            ControlTileType.SOUND -> {
                val hasPerm = PermissionHelper.hasDndPolicy(context)
                SystemControlHelper.cycleRingerMode(context)
                onRefreshState()
                if (isSystemOverlay && !hasPerm) onClose()
            }
            ControlTileType.DARK_MODE -> onToggleTheme()
            ControlTileType.WIFI -> runDirectOrOpen("wifi")
            ControlTileType.BLUETOOTH -> runDirectOrOpen("bluetooth")
            ControlTileType.AIRPLANE -> runDirectOrOpen("airplane")
            ControlTileType.MOBILE_DATA -> runDirectOrOpen("data")
            ControlTileType.HOTSPOT -> runDirectOrOpen("hotspot")
            ControlTileType.LOCATION -> runDirectOrOpen("location")
            ControlTileType.BATTERY_SAVER -> {
                SystemControlHelper.openSystemPanel(context, "battery_saver")
                if (isSystemOverlay) onClose()
            }
            ControlTileType.AOD -> onOpenOverlay(ActiveOverlay.AOD)
            ControlTileType.WALLPAPER -> onOpenOverlay(ActiveOverlay.WALLPAPER)
            ControlTileType.SETTINGS -> onOpenOverlay(ActiveOverlay.SETTINGS)
            ControlTileType.BRIGHTNESS, ControlTileType.VOLUME, ControlTileType.MEDIA -> Unit
        }
    }

    fun isTileActive(type: ControlTileType): Boolean = when (type) {
        ControlTileType.WIFI -> liveState.wifiEnabled == true
        ControlTileType.BLUETOOTH -> liveState.btPermissionGranted && liveState.bluetoothEnabled == true
        ControlTileType.AIRPLANE -> liveState.airplaneModeOn == true
        ControlTileType.MOBILE_DATA -> liveState.hasSim && liveState.mobileDataEnabled == true && liveState.airplaneModeOn != true
        ControlTileType.HOTSPOT -> liveState.hotspotEnabled == true
        ControlTileType.BATTERY_SAVER -> liveState.batterySaverOn == true
        ControlTileType.TORCH -> liveState.torchOn == true
        ControlTileType.DND -> liveState.dndEnabled == true
        ControlTileType.ROTATION -> liveState.rotationLocked == true
        ControlTileType.SOUND -> liveState.ringerMuted == true
        ControlTileType.LOCATION -> liveState.locationEnabled == true
        ControlTileType.DARK_MODE -> settings.themeMode == ThemeMode.DARK
        ControlTileType.MEDIA -> media.isPlaying
        else -> false
    }

    fun tileSubtitle(type: ControlTileType): String = when (type) {
        ControlTileType.TORCH -> when (liveState.torchOn) {
            true -> "On"
            false -> "Off"
            null -> "—"
        }
        ControlTileType.DND -> when (liveState.dndEnabled) {
            true -> "On"
            false -> "Off"
            null -> "—"
        }
        ControlTileType.ROTATION -> when (liveState.rotationLocked) {
            true -> "Locked"
            false -> "Auto"
            null -> "—"
        }
        ControlTileType.SOUND -> liveState.ringerLabel ?: "—"
        ControlTileType.DARK_MODE -> if (settings.themeMode == ThemeMode.DARK) "Dark" else "Light"
        ControlTileType.BRIGHTNESS -> brightness?.let { "${(it * 100).roundToInt()}%" } ?: "—"
        ControlTileType.VOLUME -> volume?.let { "${(it * 100).roundToInt()}%" } ?: "—"
        ControlTileType.MEDIA -> media.artist
        ControlTileType.WIFI -> when {
            liveState.wifiConnected && !liveState.wifiSsid.isNullOrBlank() -> liveState.wifiSsid
            liveState.wifiConnected -> "On"
            liveState.wifiEnabled == true -> "On"
            liveState.wifiEnabled == false -> "Off"
            else -> "—"
        }
        ControlTileType.BLUETOOTH -> when {
            !liveState.btPermissionGranted -> "Permission needed"
            liveState.bluetoothConnected == true -> liveState.bluetoothDeviceName ?: "Connected"
            liveState.bluetoothEnabled == true -> "On"
            liveState.bluetoothEnabled == false -> "Off"
            else -> "—"
        }
        ControlTileType.MOBILE_DATA -> when {
            !liveState.hasSim -> "No SIM"
            liveState.airplaneModeOn == true -> "Airplane"
            liveState.mobileDataEnabled == false -> "Off"
            liveState.mobileServiceState == "SOS" -> "SOS"
            liveState.mobileServiceState == "NO SERVICE" -> "No service"
            liveState.mobileDataEnabled == true -> {
                listOfNotNull(liveState.carrierName, liveState.mobileNetworkType)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                    .ifBlank { "On" }
            }
            else -> "—"
        }
        ControlTileType.HOTSPOT -> when (liveState.hotspotEnabled) {
            true -> "On"
            false -> "Off"
            null -> "—"
        }
        ControlTileType.AIRPLANE -> when (liveState.airplaneModeOn) {
            true -> "On"
            false -> "Off"
            null -> "—"
        }
        ControlTileType.LOCATION -> when (liveState.locationEnabled) {
            true -> "On"
            false -> "Off"
            null -> "—"
        }
        ControlTileType.BATTERY_SAVER -> when (liveState.batterySaverOn) {
            true -> "On"
            false -> "Off"
            null -> "—"
        }
        ControlTileType.AOD -> "Clock"
        ControlTileType.WALLPAPER -> "Studio"
        ControlTileType.SETTINGS -> "Launch"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (settings.performanceMode) palette.background else palette.background.copy(alpha = 0.96f))
            .clickable(onClick = onClose)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        DotGridBackground(
            modifier = Modifier.fillMaxSize(),
            dotColor = if (editing) palette.onSurface.copy(alpha = 0.14f) else palette.dotSubtle.copy(alpha = 0.24f)
        )

        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: Dot-Matrix Clock, Battery, Privacy Dots, Edit / Settings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { swipeCloseAccum = 0f },
                                onDragEnd = {
                                    if (swipeCloseAccum < -42f) onClose()
                                    swipeCloseAccum = 0f
                                },
                                onVerticalDrag = { _, dy -> swipeCloseAccum += dy }
                            )
                        },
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(dateStr, style = MaterialTheme.typography.labelMedium, color = palette.muted)
                            if (settings.statusShowBattery) {
                                Text("·", color = palette.muted)
                                val pct = liveState.batteryPct
                                val charging = liveState.isCharging == true
                                val low = pct != null && pct <= 20
                                if (pct != null) {
                                    Icon(
                                        if (charging) Icons.Outlined.Bolt else Icons.Outlined.BatteryStd,
                                        contentDescription = if (charging) "Charging" else "Battery",
                                        tint = if (charging || low) palette.accent else palette.onSurface,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "$pct%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (low) palette.accent else palette.onSurface
                                    )
                                } else {
                                    Text("—", style = MaterialTheme.typography.labelMedium, color = palette.muted.copy(alpha = 0.5f))
                                }
                            }
                            if (settings.statusShowAlarm && liveState.nextAlarmText != null) {
                                Icon(Icons.Outlined.Alarm, contentDescription = "Next alarm ${liveState.nextAlarmText}", tint = palette.onSurface.copy(alpha = 0.8f), modifier = Modifier.size(12.dp))
                            }
                            if (settings.statusShowRinger && liveState.ringerMode == AudioManager.RINGER_MODE_SILENT) {
                                Icon(Icons.Outlined.NotificationsOff, contentDescription = "Silent mode", tint = palette.onSurface.copy(alpha = 0.8f), modifier = Modifier.size(12.dp))
                            } else if (settings.statusShowRinger && liveState.ringerMode == AudioManager.RINGER_MODE_VIBRATE) {
                                Icon(Icons.Outlined.Vibration, contentDescription = "Vibrate mode", tint = palette.onSurface.copy(alpha = 0.8f), modifier = Modifier.size(12.dp))
                            }
                            if (settings.statusShowVpn && liveState.vpnActive == true) {
                                Icon(Icons.Outlined.VpnKey, contentDescription = "VPN active", tint = palette.onSurface.copy(alpha = 0.8f), modifier = Modifier.size(12.dp))
                            }
                            if (settings.statusShowHotspot && liveState.hotspotEnabled == true) {
                                Icon(Icons.Outlined.WifiTethering, contentDescription = "Hotspot on", tint = palette.onSurface.copy(alpha = 0.8f), modifier = Modifier.size(12.dp))
                            }
                            if (settings.statusShowLocation && liveState.locationEnabled == true) {
                                Icon(Icons.Outlined.LocationOn, contentDescription = "Location on", tint = palette.onSurface.copy(alpha = 0.8f), modifier = Modifier.size(12.dp))
                            }
                            if (settings.statusShowRotationLock && liveState.rotationLocked == true) {
                                Icon(Icons.Outlined.ScreenLockRotation, contentDescription = "Rotation locked", tint = palette.onSurface.copy(alpha = 0.8f), modifier = Modifier.size(12.dp))
                            }
                            if (settings.statusShowDnd && liveState.dndEnabled == true) {
                                Icon(Icons.Outlined.DoNotDisturbOn, contentDescription = "DND on", tint = palette.accent, modifier = Modifier.size(12.dp))
                            }
                            if (settings.statusShowBatterySaver && liveState.batterySaverOn == true) {
                                Icon(Icons.Outlined.BatterySaver, contentDescription = "Battery saver on", tint = palette.accent, modifier = Modifier.size(12.dp))
                            }
                            if (settings.statusShowAirplane && liveState.airplaneModeOn == true) {
                                Icon(Icons.Outlined.AirplanemodeActive, contentDescription = "Airplane mode on", tint = palette.onSurface.copy(alpha = 0.8f), modifier = Modifier.size(12.dp))
                            }
                            if (settings.statusShowBluetooth && liveState.btPermissionGranted && liveState.bluetoothEnabled == true) {
                                val btConn = liveState.bluetoothConnected == true
                                Icon(
                                    if (btConn) Icons.Outlined.BluetoothConnected else Icons.Outlined.Bluetooth,
                                    contentDescription = if (btConn) "Bluetooth connected" else "Bluetooth on",
                                    tint = palette.onSurface.copy(alpha = if (btConn) 0.9f else 0.55f),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            if (settings.statusShowWifi && liveState.wifiConnected) {
                                val wifiAlpha = when (liveState.wifiSignalLevel) {
                                    4 -> 1f; 3 -> 0.86f; 2 -> 0.7f; 1 -> 0.52f; 0 -> 0.36f; else -> 0.75f
                                }
                                Icon(Icons.Outlined.Wifi, contentDescription = "Wi-Fi", tint = palette.onSurface.copy(alpha = wifiAlpha), modifier = Modifier.size(12.dp))
                            }
                            if (settings.statusShowMobile && liveState.hasSim && liveState.mobileConnected && liveState.airplaneModeOn != true) {
                                liveState.mobileNetworkType?.takeIf { it.isNotBlank() }?.let { net ->
                                    Text(net, fontFamily = GeistMonoFontFamily, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = palette.onSurface)
                                }
                                Icon(Icons.Outlined.SignalCellularAlt, contentDescription = "Mobile data", tint = palette.onSurface.copy(alpha = 0.85f), modifier = Modifier.size(12.dp))
                            } else if (settings.statusShowMobile && (liveState.mobileServiceState == "SOS" || liveState.mobileServiceState == "NO SERVICE")) {
                                Text(liveState.mobileServiceState, fontFamily = GeistMonoFontFamily, fontSize = 9.sp, color = if (liveState.mobileServiceState == "SOS") palette.accent else palette.muted)
                            }
                            if (privacyState.anyActive) {
                                Spacer(Modifier.width(2.dp))
                                PrivacyDotsBadge(privacyState = privacyState)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (editing && activeTab == "CONTROLS") {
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
                            if (activeTab == "CONTROLS") {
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
                            }
                            CircularHeaderButton(
                                icon = Icons.Outlined.Settings,
                                description = "Settings",
                                active = false,
                                onClick = { onOpenOverlay(ActiveOverlay.SETTINGS) }
                            )
                        }
                    }
                }

                // Segmented switcher when split mode or user wants focused shade
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MonoPillChip(
                        label = "CONTROLS",
                        selected = activeTab == "CONTROLS",
                        useAccent = activeTab == "CONTROLS" && settings.panelActiveUseAccent,
                        onClick = { activeTab = "CONTROLS" },
                        modifier = Modifier.weight(1f).testTag("panel_tab_controls")
                    )
                    MonoPillChip(
                        label = if (notifications.isEmpty()) "NOTIFICATIONS" else "NOTIFS · ${notifications.size}",
                        selected = activeTab == "NOTIFICATIONS",
                        useAccent = activeTab == "NOTIFICATIONS" && settings.panelActiveUseAccent,
                        onClick = {
                            editing = false
                            activeTab = "NOTIFICATIONS"
                        },
                        modifier = Modifier.weight(1f).testTag("panel_tab_notifications")
                    )
                }

                if (activeTab == "CONTROLS") {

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
                            val bg by animateColorAsState(if (active) activeBg else palette.frostedCard, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium), label = "tbg")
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
                                // Tile Body (tap = honest action, long-press = full Settings page)
                                val isInteractiveGridTile = item.type != ControlTileType.BRIGHTNESS &&
                                    item.type != ControlTileType.VOLUME &&
                                    item.type != ControlTileType.MEDIA
                                val tileModifier = if (isInteractiveGridTile) {
                                    Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(cornerDp))
                                        .combinedClickable(
                                            onClick = {
                                                if (editing) sizeMenuTarget = item
                                                else handleTileTap(item.type)
                                            },
                                            onLongClick = {
                                                if (editing) {
                                                    sizeMenuTarget = item
                                                } else {
                                                    tickHaptic()
                                                    tileSettingsTarget(item.type)?.let { target ->
                                                        SystemControlHelper.openFullSettings(context, target)
                                                        if (isSystemOverlay) onClose()
                                                    }
                                                }
                                            }
                                        )
                                } else {
                                    Modifier.fillMaxSize()
                                }
                                Surface(
                                    shape = RoundedCornerShape(cornerDp),
                                    color = bg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (editing) palette.accent else if (active) bg else palette.frostedOutline
                                    ),
                                    shadowElevation = 0.dp,
                                    modifier = tileModifier
                                ) {
                                    when (item.type) {
                                        ControlTileType.BRIGHTNESS -> SliderTileContent(
                                            icon = Icons.Outlined.BrightnessHigh,
                                            label = "BRIGHTNESS",
                                            value = brightness ?: 0f,
                                            isUnknown = brightness == null,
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
                                            icon = if ((volume ?: 1f) <= 0.02f) Icons.AutoMirrored.Outlined.VolumeOff else Icons.AutoMirrored.Outlined.VolumeUp,
                                            label = "VOLUME",
                                            value = volume ?: 0f,
                                            isUnknown = volume == null,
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
                                            icon = tileIcon(item.type, active, liveState),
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

                } // end CONTROLS tab

                if (!settings.panelSplitMode || activeTab == "NOTIFICATIONS") {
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
                                    PermissionHelper.expandNotificationShade(context, userExplicitlyRequested = true)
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
                            androidx.compose.runtime.key(notif.key) {
                                NotificationShadeCard(
                                    entry = notif,
                                    cornerDp = cornerDp,
                                    onOpen = {
                                        LaunchNotificationListenerService.openNotification(notif.key, context, notif.packageName)
                                        onClose()
                                    },
                                    onAction = { idx ->
                                        LaunchNotificationListenerService.invokeNotificationAction(notif.key, idx, context)
                                        if (notif.actions.getOrNull(idx)?.hasRemoteInput == true) onClose()
                                    },
                                    onDismiss = { LaunchNotificationListenerService.dismissNotification(notif.key) }
                                )
                            }
                        }
                    }
                }
                } // end NOTIFICATIONS conditional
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

        // Size Picker Menu (inline modal in system overlay mode to avoid child-window BadTokenException)
        sizeMenuTarget?.let { target ->
            val modalBody: @Composable () -> Unit = {
                FlatCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth().clickable(enabled = false) {}) {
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
            if (isSystemOverlay) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { sizeMenuTarget = null }
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) { modalBody() }
            } else {
                BasicAlertDialog(onDismissRequest = { sizeMenuTarget = null }) { modalBody() }
            }
        }

        // Plus button: Add Tile tray
        if (showAddTray) {
            val existingTypes = items.map { it.type }.toSet()
            val available = ControlTileType.entries.filter { it !in existingTypes }
            val trayBody: @Composable () -> Unit = {
                FlatCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth().clickable(enabled = false) {}) {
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
            if (isSystemOverlay) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { showAddTray = false }
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) { trayBody() }
            } else {
                BasicAlertDialog(onDismissRequest = { showAddTray = false }) { trayBody() }
            }
        }

        if (showBluetoothSheet && !isSystemOverlay) {
            BluetoothDevicesSheet(
                onShowMessage = onShowMessage,
                onDismiss = { showBluetoothSheet = false }
            )
        }
    }
}

@Composable
fun PrivacyDotsBadge(privacyState: PrivacyState, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(LaunchTokens.palette.card)
            .border(1.dp, LaunchTokens.palette.outline, RoundedCornerShape(50))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (privacyState.cameraInUse) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF28C840)))
        }
        if (privacyState.micInUse) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFFF9F0A)))
        }
        if (privacyState.locationActive) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF4F8DFF)))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BluetoothDevicesSheet(
    onShowMessage: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    var hasBtPerm by remember { mutableStateOf(PermissionHelper.hasBluetooth(context)) }
    var paired by remember(hasBtPerm) { mutableStateOf(BluetoothHelper.getPairedDevices(context)) }
    val nearby by BluetoothHelper.nearbyDevices.collectAsState()
    val scanning by BluetoothHelper.isScanning.collectAsState()

    val btPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasBtPerm = PermissionHelper.hasBluetooth(context)
        paired = BluetoothHelper.getPairedDevices(context)
    }

    DisposableEffect(Unit) {
        onDispose { BluetoothHelper.stopDiscovery(context) }
    }

    var ancMode by remember { mutableStateOf("ANC") } // ANC | TRANSPARENCY | OFF
    var ancLevel by remember { mutableStateOf("Mid") } // Low | Mid | High | Adaptive
    val btEnabled = BluetoothHelper.isEnabled(context)

    BasicAlertDialog(onDismissRequest = onDismiss) {
        FrostedCard(
            cornerRadius = 36.dp,
            backgroundColor = palette.frostedSheet,
            borderColor = palette.frostedOutline,
            outlineWidth = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header: "Connect" title in Geist + close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Connect",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 24.sp,
                        color = palette.onSurface
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.onSurface)
                    }
                }

                // Bluetooth toggle row
                FrostedCard(
                    cornerRadius = 24.dp,
                    backgroundColor = palette.frostedCard,
                    borderColor = palette.frostedOutline,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier.size(38.dp).clip(CircleShape).background(if (btEnabled) palette.accent else palette.onSurface.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Bluetooth, contentDescription = null, tint = if (btEnabled) Color.White else palette.onSurface, modifier = Modifier.size(18.dp))
                            }
                            Text("Bluetooth", fontFamily = GeistFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = palette.onSurface)
                        }
                        NothingToggleSwitch(
                            checked = btEnabled,
                            onCheckedChange = { SystemControlHelper.openSystemPanel(context, "bluetooth") }
                        )
                    }
                }

                if (!hasBtPerm) {
                    Text(
                        "Grant Nearby Devices to list paired and nearby Bluetooth audio accessories here.",
                        fontFamily = GeistFontFamily,
                        fontSize = 13.sp,
                        color = palette.muted
                    )
                    MonoPillChip(
                        label = "Grant Nearby Devices",
                        selected = true,
                        useAccent = true,
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                runCatching {
                                    btPermLauncher.launch(
                                        arrayOf(
                                            Manifest.permission.BLUETOOTH_CONNECT,
                                            Manifest.permission.BLUETOOTH_SCAN
                                        )
                                    )
                                }
                            } else {
                                hasBtPerm = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    val featured = paired.firstOrNull { it.isConnected } ?: paired.firstOrNull()
                    if (featured != null) {
                        // Featured device card with chevron
                        FrostedCard(
                            cornerRadius = 24.dp,
                            backgroundColor = palette.frostedCard,
                            borderColor = palette.frostedOutline,
                            onClick = { onShowMessage(BluetoothHelper.toggleDeviceConnection(context, featured)) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.weight(1f)) {
                                    Box(
                                        modifier = Modifier.size(44.dp).clip(CircleShape).background(palette.onSurface.copy(alpha = 0.08f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.Headphones, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(22.dp))
                                    }
                                    Column {
                                        Text(featured.name, fontFamily = GeistFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = if (featured.isConnected) "Connected · Tap to toggle" else "Paired · Tap to connect",
                                            fontFamily = GeistFontFamily,
                                            fontSize = 12.sp,
                                            color = palette.muted
                                        )
                                    }
                                }
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = palette.muted, modifier = Modifier.size(20.dp))
                            }
                        }

                        // Noise control row (3 circles) + 4-segment bar (vendor-gated fallback note)
                        if (featured.isConnected) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf(
                                    Triple("ANC", "Noise Cancellation", Icons.Outlined.SpatialAudioOff),
                                    Triple("TRANS", "Transparency", Icons.Outlined.Hearing),
                                    Triple("OFF", "Off", Icons.Outlined.NoiseControlOff)
                                ).forEach { (id, desc, icon) ->
                                    val sel = ancMode == id
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(CircleShape)
                                                .background(if (sel) palette.accent else palette.frostedCard)
                                                .border(1.dp, if (sel) palette.accent else palette.frostedOutline, CircleShape)
                                                .clickable { ancMode = id },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(icon, contentDescription = desc, tint = if (sel) Color.White else palette.onSurface, modifier = Modifier.size(22.dp))
                                        }
                                        Text(
                                            text = if (id == "ANC") "Cancel" else if (id == "TRANS") "Transp." else "Off",
                                            fontFamily = GeistFontFamily,
                                            fontSize = 11.sp,
                                            color = palette.muted
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.frostedCard)
                                    .border(1.dp, palette.frostedOutline, RoundedCornerShape(50))
                                    .padding(4.dp),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf("Low", "Mid", "High", "Adaptive").forEach { lvl ->
                                    val sel = ancLevel == lvl
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (sel) palette.inverseSurface else Color.Transparent)
                                            .clickable { ancLevel = lvl },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = lvl,
                                            fontFamily = GeistFontFamily,
                                            fontSize = 11.sp,
                                            color = if (sel) palette.onInverseSurface else palette.muted,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "Earbud battery L/R and live ANC require the manufacturer's proprietary Bluetooth profile.",
                                fontFamily = GeistFontFamily,
                                fontSize = 11.sp,
                                color = palette.muted
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MonoPillChip(
                            label = if (scanning) "Stop Scan" else "Scan Nearby",
                            selected = scanning,
                            useAccent = scanning,
                            onClick = {
                                if (scanning) BluetoothHelper.stopDiscovery(context)
                                else BluetoothHelper.startDiscovery(context)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MonoPillChip(
                            label = "Refresh",
                            selected = false,
                            onClick = { paired = BluetoothHelper.getPairedDevices(context) }
                        )
                    }

                    if (paired.size > 1) {
                        Text("PAIRED DEVICES", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, letterSpacing = 0.66.sp, color = palette.muted)
                        paired.drop(1).forEach { dev ->
                            BtDeviceRow(dev) {
                                val msg = BluetoothHelper.toggleDeviceConnection(context, dev)
                                onShowMessage(msg)
                            }
                        }
                    } else if (paired.isEmpty()) {
                        Text("No paired devices found.", fontFamily = GeistFontFamily, fontSize = 13.sp, color = palette.muted)
                    }

                    if (nearby.isNotEmpty() || scanning) {
                        Text(
                            if (scanning) "NEARBY (SCANNING...)" else "NEARBY",
                            fontFamily = GeistMonoFontFamily,
                            fontSize = 11.sp,
                            letterSpacing = 0.66.sp,
                            color = palette.muted
                        )
                        nearby.forEach { dev ->
                            BtDeviceRow(dev) {
                                val msg = BluetoothHelper.toggleDeviceConnection(context, dev)
                                onShowMessage(msg)
                            }
                        }
                    }
                }

                MonoPillChip(
                    label = "Bluetooth settings",
                    selected = false,
                    onClick = {
                        SystemControlHelper.openSystemPanel(context, "bluetooth")
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun BtDeviceRow(item: BtDeviceItem, onClick: () -> Unit) {
    val palette = LaunchTokens.palette
    FlatCard(
        cornerRadius = 18.dp,
        backgroundColor = if (item.isConnected) palette.inverseSurface else palette.elevated,
        borderColor = if (item.isConnected) palette.accent else palette.outline,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (item.isConnected) palette.onInverseSurface else palette.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    when {
                        item.isConnected -> "CONNECTED · TAP TO DISCONNECT"
                        item.isPaired -> "PAIRED · TAP TO CONNECT"
                        else -> "NEARBY · TAP TO PAIR"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.isConnected) palette.onInverseSurface.copy(alpha = 0.72f) else palette.muted
                )
            }
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (item.isConnected) palette.accent else palette.outline)
            )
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
    isUnknown: Boolean = false,
    size: PanelTileSize,
    onValueChange: (Float) -> Unit
) {
    val palette = LaunchTokens.palette
    val clamped = value.coerceIn(0f, 1f)
    val labelText = if (isUnknown) "—" else "${(clamped * 100).roundToInt()}%"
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
                    .fillMaxHeight(if (isUnknown) 0.0f else clamped.coerceAtLeast(0.08f))
                    .background(palette.inverseSurface)
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    labelText,
                    fontFamily = SpaceMonoFontFamily,
                    fontSize = 11.sp,
                    color = if (isUnknown) palette.muted else if (clamped > 0.85f) palette.onInverseSurface else palette.onSurface
                )
                Icon(
                    icon,
                    contentDescription = label,
                    tint = if (!isUnknown && clamped > 0.16f) palette.onInverseSurface else palette.onSurface,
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
                    .fillMaxWidth(if (isUnknown) 0.0f else clamped.coerceAtLeast(0.08f))
                    .background(palette.inverseSurface)
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Icon(icon, contentDescription = label, tint = if (!isUnknown && clamped > 0.2f) palette.onInverseSurface else palette.onSurface, modifier = Modifier.size(20.dp))
                Text(
                    labelText,
                    fontFamily = SpaceMonoFontFamily,
                    fontSize = 11.sp,
                    color = if (isUnknown) palette.muted else if (clamped > 0.82f) palette.onInverseSurface else palette.onSurface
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
private fun rememberSharedJiggleAngle(enabled: Boolean): Float {
    if (!enabled) return 0f
    val jiggleTransition = rememberInfiniteTransition(label = "tileJiggle")
    val jiggleAngle by jiggleTransition.animateFloat(
        initialValue = -1.1f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(tween(150), RepeatMode.Reverse),
        label = "jiggleAngle"
    )
    return jiggleAngle
}

@Composable
private fun NotificationShadeCard(
    entry: NotificationEntry,
    cornerDp: Dp,
    onOpen: () -> Unit,
    onAction: (Int) -> Unit = {},
    onDismiss: () -> Unit
) {
    val palette = LaunchTokens.palette
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeLabel = remember(entry.postTime, timeFmt) {
        timeFmt.format(Date(entry.postTime))
    }
    var swipeOffsetX by remember(entry.key) { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (entry.isClearable) {
                    Modifier.pointerInput(entry.key) {
                        detectHorizontalDragGestures(
                            onDragEnd = {
                                if (kotlin.math.abs(swipeOffsetX) > size.width * 0.30f) {
                                    onDismiss()
                                } else {
                                    swipeOffsetX = 0f
                                }
                            },
                            onDragCancel = { swipeOffsetX = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                swipeOffsetX += dragAmount
                            }
                        )
                    }
                } else Modifier
            )
            .offset { IntOffset(swipeOffsetX.roundToInt(), 0) }
            .graphicsLayer {
                alpha = (1f - (kotlin.math.abs(swipeOffsetX) / 520f)).coerceIn(0.25f, 1f)
            }
    ) {
        FlatCard(cornerRadius = cornerDp, onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = if (entry.actions.isNotEmpty()) 6.dp else 12.dp)
                        .fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(Modifier.size(6.dp).clip(CircleShape).background(palette.accent))
                            Text(
                                entry.appLabel.uppercase(),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Text("· $timeLabel", style = MaterialTheme.typography.labelMedium, fontSize = 9.sp, color = palette.muted)
                            if (!entry.isClearable) {
                                Text("· ONGOING", style = MaterialTheme.typography.labelSmall, fontSize = 8.sp, color = palette.muted)
                            }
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
                if (entry.actions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        entry.actions.forEach { act ->
                            Text(
                                text = act.title.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(palette.elevated)
                                    .border(1.dp, palette.outline, RoundedCornerShape(50))
                                    .clickable { onAction(act.index) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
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

private fun tileIcon(
    type: ControlTileType,
    active: Boolean,
    liveState: LiveSystemState = LiveSystemState()
): ImageVector = when (type) {
    ControlTileType.WIFI -> Icons.Outlined.Wifi
    ControlTileType.BLUETOOTH -> if (liveState.btPermissionGranted && liveState.bluetoothConnected == true) {
        Icons.Outlined.BluetoothConnected
    } else {
        Icons.Outlined.Bluetooth
    }
    ControlTileType.BRIGHTNESS -> Icons.Outlined.BrightnessHigh
    ControlTileType.VOLUME -> Icons.AutoMirrored.Outlined.VolumeUp
    ControlTileType.MEDIA -> Icons.Outlined.MusicNote
    ControlTileType.TORCH -> Icons.Outlined.FlashlightOn
    ControlTileType.DND -> Icons.Outlined.DoNotDisturbOn
    ControlTileType.ROTATION -> if (liveState.rotationLocked == true) Icons.Outlined.ScreenLockRotation else Icons.Outlined.ScreenRotation
    ControlTileType.BATTERY_SAVER -> Icons.Outlined.BatterySaver
    ControlTileType.AIRPLANE -> Icons.Outlined.AirplanemodeActive
    ControlTileType.MOBILE_DATA -> Icons.Outlined.SignalCellularAlt
    ControlTileType.HOTSPOT -> Icons.Outlined.WifiTethering
    ControlTileType.SOUND -> if (active) Icons.Outlined.Vibration else Icons.AutoMirrored.Outlined.VolumeUp
    ControlTileType.LOCATION -> Icons.Outlined.LocationOn
    ControlTileType.DARK_MODE -> Icons.Outlined.Contrast
    ControlTileType.AOD -> Icons.Outlined.Bedtime
    ControlTileType.WALLPAPER -> Icons.Outlined.Wallpaper
    ControlTileType.SETTINGS -> Icons.Outlined.Settings
}
