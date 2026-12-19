package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BrightnessHigh
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FiberManualRecord
import androidx.compose.material.icons.outlined.FlashlightOn
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ScreenLockRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ActiveOverlay
import com.example.data.BuiltInWidgetType
import com.example.data.ControlTileType
import com.example.data.FontChoice
import com.example.data.IconShapeStyle
import com.example.data.IconStyleMode
import com.example.data.LauncherSettings
import com.example.data.PermissionKind
import com.example.data.ThemeMode
import com.example.data.WallpaperStyle
import com.example.services.PermissionHelper
import com.example.services.SystemControlHelper
import com.example.ui.components.DotMatrixWeatherIcon
import com.example.ui.components.FrostedCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.NothingThinSlider
import com.example.ui.components.NothingToggleSwitch
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.GeistFontFamily
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.SignalRed

private enum class EditSheetTab(val label: String) {
    WIDGETS("Widgets"),
    APPS("Apps"),
    QUICK_SETTINGS("Quick Settings"),
    WALLPAPER("Wallpaper"),
    STYLE("Style"),
    SETTINGS("Settings")
}

private enum class WidgetCategory(val label: String) {
    CLOCKS("Clocks"),
    WEATHER("Weather"),
    AWAY_TIME("Away Time"),
    MUSIC("Music"),
    CALENDAR("Calendar"),
    TODO("To-do"),
    NOTES("Notes"),
    BATTERY("Battery"),
    TIMER("Timer"),
    DATE("Date"),
    TEXT_STATUS("Text status"),
    CAPTURE("Capture"),
    STICKERS("Stickers"),
    ANDROID("Android widgets")
}

private data class QuickShortcutItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val controlTileType: ControlTileType? = null,
    val requiredPerm: PermissionKind? = null
)

@Composable
fun HomeEditSheet(
    settings: LauncherSettings,
    currentPage: Int,
    torchOn: Boolean,
    allApps: List<com.example.data.AppInfo> = emptyList(),
    onAddAppToHome: (com.example.data.AppInfo) -> Unit = {},
    onAddPage: () -> Unit,
    onRemovePage: () -> Unit,
    onAddWidget: (BuiltInWidgetType, Int, Int) -> Unit,
    onPickSystemWidget: () -> Unit,
    onToggleTorch: () -> Unit,
    onAddControlTile: (ControlTileType) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onApplyWallpaperColors: () -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LaunchTokens.palette
    val haptics = LocalHapticFeedback.current
    var activeTab by remember { mutableStateOf(EditSheetTab.WIDGETS) }
    var dragAccum by remember { mutableFloatStateOf(0f) }

    Surface(
        shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp),
        color = palette.frostedSheet,
        border = BorderStroke(1.dp, palette.frostedOutline),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 390.dp)
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragAccum = 0f },
                    onDragEnd = {
                        if (dragAccum > 70f) onClose()
                        dragAccum = 0f
                    },
                    onVerticalDrag = { _, dy -> if (dy > 0f) dragAccum += dy }
                )
            }
            .testTag("home_edit_bottom_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Grab handle
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(38.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.onSurface.copy(alpha = 0.28f))
            )

            // Top row: page remove (-), page dots, page add (+), Done
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = {
                        if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRemovePage()
                    }, modifier = Modifier.testTag("sheet_remove_page_button")) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Remove page", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        repeat(settings.pageCount.coerceAtLeast(1)) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == currentPage) 7.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == currentPage) palette.onSurface else palette.onSurface.copy(alpha = 0.28f))
                            )
                        }
                    }
                    IconButton(onClick = {
                        if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onAddPage()
                    }, modifier = Modifier.testTag("sheet_add_page_button")) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add page", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                    }
                }
                MonoPillChip(
                    label = "Done",
                    selected = true,
                    useAccent = true,
                    onClick = onClose,
                    modifier = Modifier.testTag("sheet_done_button")
                )
            }

            // Pill-style tab row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                EditSheetTab.entries.forEach { tab ->
                    MonoPillChip(
                        label = tab.label,
                        selected = activeTab == tab,
                        useAccent = activeTab == tab,
                        onClick = {
                            if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (tab == EditSheetTab.SETTINGS) {
                                onOpenOverlay(ActiveOverlay.SETTINGS)
                            } else {
                                activeTab = tab
                            }
                        },
                        modifier = Modifier.testTag("edit_tab_${tab.name.lowercase()}")
                    )
                }
            }

            // Tab Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (activeTab) {
                    EditSheetTab.WIDGETS -> EditWidgetsTab(
                        onAddWidget = onAddWidget,
                        onPickSystemWidget = onPickSystemWidget,
                        onOpenCollector = { onOpenOverlay(ActiveOverlay.COLLECTOR) }
                    )
                    EditSheetTab.APPS -> EditAppsTab(
                        allApps = allApps,
                        settings = settings,
                        onAddAppToHome = onAddAppToHome
                    )
                    EditSheetTab.QUICK_SETTINGS -> EditQuickSettingsTab(
                        settings = settings,
                        torchOn = torchOn,
                        onToggleTorch = onToggleTorch,
                        onPlaceTorchButton = { onAddWidget(BuiltInWidgetType.TORCH_BUTTON, 1, 1) },
                        onAddControlTile = onAddControlTile,
                        onUpdateSettings = onUpdateSettings,
                        onShowMessage = onShowMessage
                    )
                    EditSheetTab.WALLPAPER -> EditWallpaperTab(
                        settings = settings,
                        onUpdateSettings = onUpdateSettings,
                        onApplyWallpaperColors = onApplyWallpaperColors,
                        onOpenWallpaperStudio = { onOpenOverlay(ActiveOverlay.WALLPAPER) }
                    )
                    EditSheetTab.STYLE -> EditStyleTab(
                        settings = settings,
                        onUpdateSettings = onUpdateSettings
                    )
                    EditSheetTab.SETTINGS -> {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.accent,
                            onClick = { onOpenOverlay(ActiveOverlay.SETTINGS) },
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("Open Launch Settings", fontFamily = GeistFontFamily, fontSize = 15.sp, color = Color.White)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun EditWidgetsTab(
    onAddWidget: (BuiltInWidgetType, Int, Int) -> Unit,
    onPickSystemWidget: () -> Unit,
    onOpenCollector: () -> Unit
) {
    val palette = LaunchTokens.palette
    var search by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(WidgetCategory.CLOCKS) }

    OutlinedTextField(
        value = search,
        onValueChange = { search = it },
        placeholder = { Text("Search widgets", fontFamily = GeistFontFamily, fontSize = 14.sp) },
        leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp)) },
        singleLine = true,
        shape = RoundedCornerShape(50),
        modifier = Modifier.fillMaxWidth().testTag("edit_widget_search")
    )

    // Horizontal widget categories
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WidgetCategory.entries.forEach { cat ->
            MonoPillChip(
                label = cat.label,
                selected = selectedCategory == cat,
                onClick = {
                    when (cat) {
                        WidgetCategory.ANDROID -> onPickSystemWidget()
                        WidgetCategory.STICKERS -> onOpenCollector()
                        else -> selectedCategory = cat
                    }
                }
            )
        }
    }

    val matchingTypes = remember(selectedCategory, search) {
        val q = search.trim()
        if (q.isNotEmpty()) {
            BuiltInWidgetType.entries.filter { it.label.contains(q, ignoreCase = true) }
        } else {
            when (selectedCategory) {
                WidgetCategory.CLOCKS -> listOf(
                    BuiltInWidgetType.CLOCK,
                    BuiltInWidgetType.ANALOG_CLOCK,
                    BuiltInWidgetType.CALM_CLOCK,
                    BuiltInWidgetType.OUTLINE_CLOCK
                )
                WidgetCategory.WEATHER -> listOf(BuiltInWidgetType.WEATHER)
                WidgetCategory.AWAY_TIME -> listOf(BuiltInWidgetType.AWAY_TIME)
                WidgetCategory.MUSIC -> listOf(BuiltInWidgetType.MUSIC)
                WidgetCategory.CALENDAR -> listOf(BuiltInWidgetType.CALENDAR)
                WidgetCategory.TODO -> listOf(BuiltInWidgetType.TODO)
                WidgetCategory.NOTES -> listOf(BuiltInWidgetType.NOTES)
                WidgetCategory.BATTERY -> listOf(BuiltInWidgetType.BATTERY)
                WidgetCategory.TIMER -> listOf(BuiltInWidgetType.COUNTDOWN, BuiltInWidgetType.STOPWATCH)
                WidgetCategory.DATE -> listOf(BuiltInWidgetType.DATE)
                WidgetCategory.TEXT_STATUS -> listOf(BuiltInWidgetType.TEXT_STATUS)
                WidgetCategory.CAPTURE -> listOf(BuiltInWidgetType.CAPTURE, BuiltInWidgetType.RECORD_PILL)
                WidgetCategory.STICKERS, WidgetCategory.ANDROID -> emptyList()
            }
        }
    }

    if (matchingTypes.isEmpty()) {
        FrostedCard(
            cornerRadius = 22.dp,
            onClick = { if (selectedCategory == WidgetCategory.STICKERS) onOpenCollector() else onPickSystemWidget() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.padding(18.dp).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (selectedCategory == WidgetCategory.STICKERS) "Open Collector Stickers" else "Browse Installed Android Widgets",
                    fontFamily = GeistFontFamily,
                    fontSize = 14.sp,
                    color = palette.accent
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            matchingTypes.forEach { type ->
                FrostedCard(
                    cornerRadius = 22.dp,
                    backgroundColor = palette.frostedCard,
                    borderColor = palette.frostedOutline,
                    onClick = { onAddWidget(type, type.defaultColSpan, type.defaultRowSpan) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 64.dp, height = 44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.elevated),
                            contentAlignment = Alignment.Center
                        ) {
                            when (type) {
                                BuiltInWidgetType.TEXT_STATUS -> Text("WED 18", fontFamily = GeistMonoFontFamily, fontSize = 9.sp, color = palette.onSurface)
                                BuiltInWidgetType.CLOCK -> Text("10:08", fontFamily = DotoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.onSurface)
                                BuiltInWidgetType.DATE -> Text("18", fontFamily = PlayfairDisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = SignalRed)
                                BuiltInWidgetType.WEATHER -> DotMatrixWeatherIcon(0, color = palette.onSurface, accentColor = palette.accent, dotSize = 2.dp)
                                BuiltInWidgetType.BATTERY -> Text("92%", fontFamily = DotoFontFamily, fontSize = 13.sp, color = palette.onSurface)
                                BuiltInWidgetType.AWAY_TIME -> Icon(Icons.Outlined.Bedtime, null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                BuiltInWidgetType.RECORD_PILL -> Icon(Icons.Outlined.FiberManualRecord, null, tint = SignalRed, modifier = Modifier.size(16.dp))
                                BuiltInWidgetType.TORCH_BUTTON -> Icon(Icons.Outlined.FlashlightOn, null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                BuiltInWidgetType.ANALOG_CLOCK, BuiltInWidgetType.CALM_CLOCK, BuiltInWidgetType.OUTLINE_CLOCK ->
                                    Icon(Icons.Outlined.RadioButtonUnchecked, null, tint = palette.onSurface, modifier = Modifier.size(20.dp))
                                BuiltInWidgetType.MUSIC -> Icon(Icons.Outlined.MusicNote, null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                BuiltInWidgetType.CALENDAR -> Icon(Icons.Outlined.CalendarToday, null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                BuiltInWidgetType.TODO -> Icon(Icons.Outlined.CheckCircle, null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                BuiltInWidgetType.NOTES -> Icon(Icons.Outlined.EditNote, null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                BuiltInWidgetType.COUNTDOWN, BuiltInWidgetType.STOPWATCH -> Icon(Icons.Outlined.Timer, null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                BuiltInWidgetType.CAPTURE -> Icon(Icons.Outlined.Mic, null, tint = SignalRed, modifier = Modifier.size(18.dp))
                                else -> Icon(Icons.Outlined.Add, null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(type.label, fontFamily = GeistFontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, color = palette.onSurface)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                listOf(1 to 1, 2 to 1, 2 to 2, 4 to 2).forEach { (c, r) ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .background(palette.elevated)
                                            .border(1.dp, palette.frostedOutline, RoundedCornerShape(50))
                                            .clickable { onAddWidget(type, c, r) }
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text("${c}×${r}", fontFamily = GeistMonoFontFamily, fontSize = 9.sp, color = palette.onSurface)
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditQuickSettingsTab(
    settings: LauncherSettings,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onPlaceTorchButton: () -> Unit,
    onAddControlTile: (ControlTileType) -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onShowMessage: (String) -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val hasWriteSettings = remember { PermissionHelper.hasWriteSettings(context) }
    val hasDnd = remember { PermissionHelper.hasDndPolicy(context) }

    var brightness by remember { mutableFloatStateOf(SystemControlHelper.getBrightnessFraction(context)) }
    var volume by remember { mutableFloatStateOf(SystemControlHelper.getVolumeFraction(context)) }

    if (!hasWriteSettings || !hasDnd) {
        FrostedCard(
            cornerRadius = 18.dp,
            borderColor = palette.accent,
            backgroundColor = palette.frostedCard,
            onClick = {
                PermissionHelper.openPermissionSettings(
                    context,
                    if (!hasWriteSettings) PermissionKind.WRITE_SETTINGS else PermissionKind.DND_POLICY
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(12.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (!hasWriteSettings) "Allow Modify System Settings for brightness & rotation" else "Allow DND access for direct Do Not Disturb",
                    fontFamily = GeistFontFamily,
                    fontSize = 12.sp,
                    color = palette.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text("FIX", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = palette.accent)
            }
        }
    }

    // Inline Brightness & Volume sliders
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Outlined.BrightnessHigh, null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
        NothingThinSlider(
            value = brightness,
            onValueChange = { v ->
                brightness = v
                if (!SystemControlHelper.setBrightnessFraction(context, v)) {
                    PermissionHelper.openPermissionSettings(context, PermissionKind.WRITE_SETTINGS)
                }
            },
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f)
        )
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.AutoMirrored.Outlined.VolumeUp, null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
        NothingThinSlider(
            value = volume,
            onValueChange = { v ->
                volume = v
                SystemControlHelper.setVolumeFraction(context, v)
            },
            valueRange = 0f..1f,
            modifier = Modifier.weight(1f)
        )
    }

    val items = remember {
        listOf(
            QuickShortcutItem("wifi", "Wi-Fi", Icons.Outlined.Wifi, ControlTileType.WIFI),
            QuickShortcutItem("bt", "Bluetooth", Icons.Outlined.Bluetooth, ControlTileType.BLUETOOTH),
            QuickShortcutItem("airplane", "Airplane", Icons.Outlined.AirplanemodeActive, ControlTileType.AIRPLANE),
            QuickShortcutItem("data", "Mobile data", Icons.Outlined.DataUsage, ControlTileType.MOBILE_DATA),
            QuickShortcutItem("torch", "Torch", Icons.Outlined.FlashlightOn, ControlTileType.TORCH),
            QuickShortcutItem("dnd", "DND", Icons.Outlined.DoNotDisturbOn, ControlTileType.DND, PermissionKind.DND_POLICY),
            QuickShortcutItem("rotate", "Rotation", Icons.Outlined.ScreenLockRotation, ControlTileType.ROTATION, PermissionKind.WRITE_SETTINGS),
            QuickShortcutItem("saver", "Saver", Icons.Outlined.BatterySaver, ControlTileType.BATTERY_SAVER),
            QuickShortcutItem("bright", "Brightness", Icons.Outlined.BrightnessHigh, ControlTileType.BRIGHTNESS, PermissionKind.WRITE_SETTINGS),
            QuickShortcutItem("volume", "Volume", Icons.AutoMirrored.Outlined.VolumeUp, ControlTileType.VOLUME),
            QuickShortcutItem("hotspot", "Hotspot", Icons.Outlined.WifiTethering),
            QuickShortcutItem("location", "Location", Icons.Outlined.LocationOn, ControlTileType.LOCATION, PermissionKind.LOCATION),
            QuickShortcutItem("dark", "Dark mode", Icons.Outlined.Contrast, ControlTileType.DARK_MODE),
            QuickShortcutItem("sound", "Sound", Icons.AutoMirrored.Outlined.VolumeUp, ControlTileType.SOUND),
            QuickShortcutItem("timeout", "Timeout", Icons.Outlined.Timer),
            QuickShortcutItem("record", "Record", Icons.Outlined.Videocam),
            QuickShortcutItem("calc", "Calculator", Icons.Outlined.Calculate),
            QuickShortcutItem("camera", "Camera", Icons.Outlined.CameraAlt),
            QuickShortcutItem("alarm", "Alarm", Icons.Outlined.AccessAlarm),
            QuickShortcutItem("timer", "Timer", Icons.Outlined.Timer)
        )
    }

    Text("Tap to toggle/open · Long-press to add to Control Panel (Torch also places on Home)", fontFamily = GeistFontFamily, fontSize = 11.sp, color = palette.muted)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.chunked(4).forEach { rowItems ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowItems.forEach { qs ->
                    val active = (qs.id == "torch" && torchOn) ||
                        (qs.id == "dark" && settings.themeMode == ThemeMode.DARK)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (active) palette.accent else palette.frostedCard,
                        border = BorderStroke(1.dp, palette.frostedOutline),
                        modifier = Modifier
                            .weight(1f)
                            .height(64.dp)
                            .combinedClickable(
                                onClick = {
                                    if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    executeQuickShortcut(context, qs.id, settings, onToggleTorch, onUpdateSettings, onShowMessage)
                                },
                                onLongClick = {
                                    if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (qs.id == "torch") {
                                        onPlaceTorchButton()
                                        onShowMessage("Torch button added to Home")
                                    } else if (qs.controlTileType != null) {
                                        onAddControlTile(qs.controlTileType)
                                        onShowMessage("${qs.label} added to Control Panel")
                                    } else {
                                        onShowMessage("${qs.label} shortcut ready")
                                    }
                                }
                            )
                    ) {
                        Column(
                            modifier = Modifier.padding(6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                qs.icon,
                                contentDescription = qs.label,
                                tint = if (active) Color.White else palette.onSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                qs.label,
                                fontFamily = GeistFontFamily,
                                fontSize = 10.sp,
                                color = if (active) Color.White else palette.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun executeQuickShortcut(
    context: Context,
    id: String,
    settings: LauncherSettings,
    onToggleTorch: () -> Unit,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onShowMessage: (String) -> Unit
) {
    fun launch(intent: Intent, fallbackMsg: String) {
        runCatching { context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .onFailure { onShowMessage(fallbackMsg) }
    }
    when (id) {
        "wifi" -> launch(Intent(Settings.Panel.ACTION_WIFI), "Wi-Fi panel unavailable")
        "bt" -> launch(Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Bluetooth settings unavailable")
        "airplane" -> launch(Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS), "Airplane settings unavailable")
        "data" -> launch(Intent(Settings.ACTION_DATA_ROAMING_SETTINGS), "Mobile data settings unavailable")
        "torch" -> onToggleTorch()
        "dnd" -> {
            if (!SystemControlHelper.toggleDnd(context)) {
                launch(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS), "Grant DND access")
            }
        }
        "rotate" -> {
            if (!SystemControlHelper.toggleRotationLock(context)) {
                PermissionHelper.openPermissionSettings(context, PermissionKind.WRITE_SETTINGS)
            }
        }
        "saver" -> launch(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS), "Battery saver settings unavailable")
        "bright" -> launch(Intent(Settings.ACTION_DISPLAY_SETTINGS), "Display settings unavailable")
        "volume" -> launch(Intent(Settings.ACTION_SOUND_SETTINGS), "Sound settings unavailable")
        "hotspot" -> launch(Intent(Settings.ACTION_WIRELESS_SETTINGS), "Hotspot settings unavailable")
        "location" -> launch(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), "Location settings unavailable")
        "dark" -> {
            val next = if (settings.themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
            onUpdateSettings { it.copy(themeMode = next) }
        }
        "sound" -> {
            runCatching {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return@runCatching
                am.ringerMode = when (am.ringerMode) {
                    AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                    AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
                    else -> AudioManager.RINGER_MODE_NORMAL
                }
                onShowMessage("Sound mode updated")
            }.onFailure { launch(Intent(Settings.ACTION_SOUND_SETTINGS), "Sound settings unavailable") }
        }
        "timeout" -> launch(Intent(Settings.ACTION_DISPLAY_SETTINGS), "Display settings unavailable")
        "record" -> launch(Intent(Settings.ACTION_SETTINGS), "Open system screen recorder from top shade")
        "calc" -> launch(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR),
            "Calculator app not found"
        )
        "camera" -> launch(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "Camera app unavailable")
        "alarm" -> launch(Intent(AlarmClock.ACTION_SHOW_ALARMS), "Clock app unavailable")
        "timer" -> launch(Intent(AlarmClock.ACTION_SET_TIMER), "Timer app unavailable")
    }
}

@Composable
private fun EditWallpaperTab(
    settings: LauncherSettings,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onApplyWallpaperColors: () -> Unit,
    onOpenWallpaperStudio: () -> Unit
) {
    val palette = LaunchTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WallpaperStyle.entries.forEach { st ->
            MonoPillChip(label = st.label, selected = false, onClick = onOpenWallpaperStudio)
        }
    }
    FrostedCard(cornerRadius = 22.dp, onClick = onOpenWallpaperStudio, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.Wallpaper, null, tint = palette.accent, modifier = Modifier.size(20.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Generated wallpapers & My photos", fontFamily = GeistFontFamily, fontSize = 14.sp, color = palette.onSurface)
                Text("Pastel grain, glossy swirl, halftone, or photo picker", style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
            Text("OPEN", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = palette.accent)
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Wallpaper-aware colors", fontFamily = GeistFontFamily, fontSize = 14.sp, color = palette.onSurface)
            Text("Extract accent & tint from current wallpaper", style = MaterialTheme.typography.bodySmall, color = palette.muted)
        }
        NothingToggleSwitch(
            checked = settings.wallpaperColorsEnabled,
            onCheckedChange = { on ->
                onUpdateSettings { it.copy(wallpaperColorsEnabled = on) }
                if (on) onApplyWallpaperColors()
            }
        )
    }
}

@Composable
private fun EditStyleTab(
    settings: LauncherSettings,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    val palette = LaunchTokens.palette
    Text("ICON SHAPE", fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = palette.muted)
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconShapeStyle.entries.forEach { sh ->
            MonoPillChip(sh.label, selected = settings.iconShape == sh, onClick = { onUpdateSettings { it.copy(iconShape = sh) } })
        }
    }
    Text("ICON STYLE", fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = palette.muted)
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        IconStyleMode.entries.forEach { mode ->
            MonoPillChip(mode.label, selected = settings.iconStyleMode == mode, onClick = { onUpdateSettings { it.copy(iconStyleMode = mode) } })
        }
    }
    Text("ICON SIZE · ${settings.iconSizeDp}dp", fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = palette.muted)
    NothingThinSlider(
        value = settings.iconSizeDp.toFloat(),
        onValueChange = { v -> onUpdateSettings { it.copy(iconSizeDp = v.toInt()) } },
        valueRange = 40f..74f
    )
    Text("WIDGET TRANSPARENCY · ${(settings.widgetTransparency * 100).toInt()}%", fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = palette.muted)
    NothingThinSlider(
        value = settings.widgetTransparency,
        onValueChange = { v -> onUpdateSettings { it.copy(widgetTransparency = v) } },
        valueRange = 0f..1f
    )
    Text("FONT", fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = palette.muted)
    Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        FontChoice.entries.forEach { f ->
            MonoPillChip(f.label, selected = settings.widgetFont == f, onClick = { onUpdateSettings { it.copy(widgetFont = f) } })
        }
    }
}

@Composable
private fun EditAppsTab(
    allApps: List<com.example.data.AppInfo>,
    settings: LauncherSettings,
    onAddAppToHome: (com.example.data.AppInfo) -> Unit
) {
    val palette = LaunchTokens.palette
    val haptics = LocalHapticFeedback.current
    var query by remember { mutableStateOf("") }
    val filtered = remember(allApps, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) allApps
        else allApps.filter { it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q) }
    }

    OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text("Search apps to add", fontFamily = GeistFontFamily, fontSize = 14.sp) },
        leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp)) },
        singleLine = true,
        shape = RoundedCornerShape(50),
        modifier = Modifier.fillMaxWidth().testTag("edit_apps_search")
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        filtered.chunked(4).forEach { rowApps ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rowApps.forEach { app ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onAddAppToHome(app)
                            }
                            .padding(vertical = 6.dp)
                            .testTag("edit_add_app_${app.packageName}")
                    ) {
                        com.example.ui.components.LaunchAppIcon(
                            bitmap = app.icon,
                            label = app.label,
                            size = 44.dp,
                            monochrome = settings.monochromeIcons,
                            monochromeGlyph = app.monochromeGlyph,
                            showNotificationBadge = false,
                            isWorkProfile = app.isWorkProfile,
                            iconShape = settings.iconShape
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = app.label,
                            fontFamily = GeistFontFamily,
                            fontSize = 10.sp,
                            color = palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                repeat((4 - rowApps.size).coerceAtLeast(0)) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
