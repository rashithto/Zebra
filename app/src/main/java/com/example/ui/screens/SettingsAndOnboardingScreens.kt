package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.CrashLogger
import com.example.LaunchServiceGuard
import com.example.data.ActiveOverlay
import com.example.data.AppInfo
import com.example.data.EdgeStripWidth
import com.example.data.GestureAction
import com.example.data.GestureBinding
import com.example.data.GestureType
import com.example.data.LauncherSettings
import com.example.data.PermissionKind
import com.example.data.PermissionStatus
import com.example.data.SwipeDownAction
import com.example.data.ThemeMode
import com.example.data.deserializeGestureMap
import com.example.data.serializeGestureMap
import com.example.services.ControlPanelOverlayManager
import com.example.services.LaunchAccessibilityService
import androidx.compose.runtime.collectAsState
import com.example.services.AccessibilityToggleController
import com.example.services.DirectToggleAccessStatus
import com.example.services.PermissionHelper
import com.example.services.SystemControlHelper
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.data.IconStyleMode
import com.example.ui.components.DotGridBackground
import com.example.ui.components.FlatCard
import com.example.ui.components.FrostedCard
import com.example.ui.components.LaunchAppIcon
import com.example.ui.components.MonoPillChip
import com.example.ui.components.NothingThinSlider
import com.example.ui.components.NothingToggleSwitch
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GeistFontFamily
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceMonoFontFamily
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    hiddenCount: Int,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onSetWeatherCity: (String) -> Unit,
    onBuildBackupJson: suspend () -> String,
    onBuildThemeJson: () -> String,
    onRestoreJson: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onRunSelfCheck: () -> List<Pair<String, String>> = { emptyList() },
    extras: com.example.data.LauncherExtrasState = com.example.data.LauncherExtrasState(),
    allApps: List<com.example.data.AppInfo> = emptyList(),
    onUpdateExtras: ((com.example.data.LauncherExtrasState) -> com.example.data.LauncherExtrasState) -> Unit = {},
    onExportBackupJsonSync: () -> String = { "" },
    onOpenPageOverview: () -> Unit = {},
    onClose: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var cityDraft by remember(settings.weatherCity) { mutableStateOf(settings.weatherCity) }
    var versionTapCount by remember { mutableStateOf(0) }
    var selfCheckReport by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    var lastCrash by remember { mutableStateOf(CrashLogger.readLastCrash(context)) }
    var copiedCrash by remember { mutableStateOf(false) }
    var showA11yExplanation by remember { mutableStateOf(false) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onBuildBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    onShowMessage("Backup saved")
                }.onFailure { onShowMessage("Export failed") }
            }
        }
    }

    val exportThemeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = onBuildThemeJson()
                context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                onShowMessage("Theme exported")
            }.onFailure { onShowMessage("Theme export failed") }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (text != null) onRestoreJson(text)
            }.onFailure { onShowMessage("Could not read file") }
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

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 28.sp,
                    color = palette.onSurface
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_settings_button")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Settings", tint = palette.onSurface)
                }
            }

            // Default home shortcut
            FlatCard(
                cornerRadius = 24.dp,
                backgroundColor = palette.inverseSurface,
                borderColor = palette.inverseSurface,
                onClick = { PermissionHelper.openPermissionSettings(context, PermissionKind.DEFAULT_HOME) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("SET AS DEFAULT HOME", style = MaterialTheme.typography.labelLarge, color = palette.onInverseSurface)
                        Text(
                            if (PermissionHelper.isDefaultHome(context)) "Launch is active" else "Tap to choose Launch",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.onInverseSurface.copy(alpha = 0.72f)
                        )
                    }
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = palette.onInverseSurface)
                }
            }

            // Full Customization Studio card
            FlatCard(
                cornerRadius = 24.dp,
                backgroundColor = palette.card,
                borderColor = palette.accent,
                onClick = { onOpenOverlay(ActiveOverlay.CUSTOMIZATION) },
                modifier = Modifier.fillMaxWidth().testTag("open_customization_button")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(7.dp).clip(CircleShape).background(palette.accent))
                            Text("CUSTOMIZATION STUDIO", style = MaterialTheme.typography.labelLarge, fontFamily = SpaceMonoFontFamily, color = palette.onSurface)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Theme, accent wheel, icons, fonts, grid, drawer, gestures, panel, animations & profiles",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.muted
                        )
                    }
                    Text("OPEN", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                }
            }

            SectionHeader("APPEARANCE", accentDot = true)
            FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("THEME", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        ThemeMode.entries.forEach { mode ->
                            MonoPillChip(
                                label = mode.name,
                                selected = settings.themeMode == mode,
                                onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text("ICON STYLE", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        IconStyleMode.entries.forEach { mode ->
                            MonoPillChip(
                                label = mode.label,
                                selected = settings.iconStyleMode == mode,
                                useAccent = settings.iconStyleMode == mode,
                                onClick = {
                                    onUpdateSettings {
                                        it.copy(
                                            iconStyleMode = mode,
                                            monochromeIcons = mode != IconStyleMode.ORIGINAL
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    SettingSwitchRow(
                        title = "Monochrome icons",
                        subtitle = "Turn off to show original colorful icons",
                        checked = settings.monochromeIcons,
                        onCheckedChange = {
                            onUpdateSettings { s ->
                                s.copy(
                                    monochromeIcons = it,
                                    iconStyleMode = if (it) IconStyleMode.TINTED else IconStyleMode.ORIGINAL
                                )
                            }
                        }
                    )
                    SettingSwitchRow(
                        title = "Home labels",
                        subtitle = "Hidden by default for a clean Nothing look",
                        checked = settings.showLabelsOnHome,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(showLabelsOnHome = it) } }
                    )
                    SettingSwitchRow(
                        title = "Notification dots & counts",
                        subtitle = "Sage-olive 10dp badge (requires Notification Access)",
                        checked = settings.showNotificationDots,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(showNotificationDots = it) } }
                    )
                    SettingSwitchRow(
                        title = "Home Search pill",
                        subtitle = "Frosted Search bar below the dock",
                        checked = settings.showHomeSearchPill,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(showHomeSearchPill = it) } }
                    )
                    SettingSwitchRow(
                        title = "Top mono status line",
                        subtitle = "Carrier, connectivity icons & pill battery",
                        checked = settings.showTopStatusLine,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(showTopStatusLine = it) } }
                    )
                    Text("ICON SIZE · ${settings.iconSizeDp}dp", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    NothingThinSlider(
                        value = settings.iconSizeDp.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(iconSizeDp = v.toInt()) } },
                        valueRange = 42f..64f
                    )
                    Text("TEXT STATUS LINES", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    SettingSwitchRow("Date & time", "FRI [25] [JUL] 10:27", settings.textStatusShowDate) { v -> onUpdateSettings { it.copy(textStatusShowDate = v) } }
                    SettingSwitchRow("Weather", "23°[C] ✸ [SUNNY]", settings.textStatusShowWeather) { v -> onUpdateSettings { it.copy(textStatusShowWeather = v) } }
                    SettingSwitchRow("Event / title", "WEEKLY SYNC [→]", settings.textStatusShowEvent) { v -> onUpdateSettings { it.copy(textStatusShowEvent = v) } }
                    SettingSwitchRow("Countdown", "STARTING [3MIN]", settings.textStatusShowCountdown) { v -> onUpdateSettings { it.copy(textStatusShowCountdown = v) } }
                }
            }

            SectionHeader("STATUS LINE", accentDot = true)
            FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Icons appear only when their real system state is active and readable.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                    SettingSwitchRow("Alarm", "Shown only when a future alarm is set", settings.statusShowAlarm) { v -> onUpdateSettings { it.copy(statusShowAlarm = v) } }
                    SettingSwitchRow("Silent / Vibrate", "Hidden in normal ringer mode", settings.statusShowRinger) { v -> onUpdateSettings { it.copy(statusShowRinger = v) } }
                    SettingSwitchRow("Do Not Disturb", "Hidden when interruption filter is ALL", settings.statusShowDnd) { v -> onUpdateSettings { it.copy(statusShowDnd = v) } }
                    SettingSwitchRow("Wi-Fi", "Shown only when connected with signal", settings.statusShowWifi) { v -> onUpdateSettings { it.copy(statusShowWifi = v) } }
                    SettingSwitchRow("Mobile data", "Network type & signal bars", settings.statusShowMobile) { v -> onUpdateSettings { it.copy(statusShowMobile = v) } }
                    SettingSwitchRow("Bluetooth", "Requires Nearby devices permission", settings.statusShowBluetooth) { v -> onUpdateSettings { it.copy(statusShowBluetooth = v) } }
                    SettingSwitchRow("Airplane mode", "Shown when airplane mode is on", settings.statusShowAirplane) { v -> onUpdateSettings { it.copy(statusShowAirplane = v) } }
                    SettingSwitchRow("Location", "Shown when location services are on", settings.statusShowLocation) { v -> onUpdateSettings { it.copy(statusShowLocation = v) } }
                    SettingSwitchRow("Hotspot", "Shown when Wi-Fi hotspot is active", settings.statusShowHotspot) { v -> onUpdateSettings { it.copy(statusShowHotspot = v) } }
                    SettingSwitchRow("VPN", "Shown when a VPN transport is active", settings.statusShowVpn) { v -> onUpdateSettings { it.copy(statusShowVpn = v) } }
                    SettingSwitchRow("Rotation lock", "Shown when auto-rotate is off", settings.statusShowRotationLock) { v -> onUpdateSettings { it.copy(statusShowRotationLock = v) } }
                    SettingSwitchRow("Battery saver", "Shown when power save mode is on", settings.statusShowBatterySaver) { v -> onUpdateSettings { it.copy(statusShowBatterySaver = v) } }
                    SettingSwitchRow("Battery & charging", "Exact % from system battery broadcast", settings.statusShowBattery) { v -> onUpdateSettings { it.copy(statusShowBattery = v) } }
                }
            }

            SectionHeader("GRID & GESTURES")
            FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("HOME COLUMNS", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3, 4, 5).forEach { cols ->
                            MonoPillChip(
                                label = "$cols COL",
                                selected = settings.gridColumns == cols,
                                onClick = { onUpdateSettings { it.copy(gridColumns = cols) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text("SWIPE DOWN ACTION", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(
                            SwipeDownAction.CONTROL_PANEL to "Launch Panel",
                            SwipeDownAction.NOTIFICATION_SHADE to "System notif.",
                            SwipeDownAction.NOTHING to "Nothing"
                        ).forEach { (action, label) ->
                            MonoPillChip(
                                label = label,
                                selected = settings.swipeDownAction == action,
                                onClick = {
                                    val gAct = when (action) {
                                        SwipeDownAction.CONTROL_PANEL -> GestureAction.CONTROL_PANEL
                                        SwipeDownAction.NOTIFICATION_SHADE -> GestureAction.NOTIFICATION_SHADE
                                        SwipeDownAction.NOTHING -> GestureAction.NOTHING
                                    }
                                    onUpdateSettings { s ->
                                        val next = deserializeGestureMap(s.gestureMapJson).toMutableMap()
                                        next[GestureType.SWIPE_DOWN] = GestureBinding(gAct)
                                        s.copy(
                                            swipeDownAction = action,
                                            gestureMapJson = serializeGestureMap(next)
                                        )
                                    }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text(
                        text = "Launch Panel works without Accessibility permission. Only \"System notif.\" calls the system shade.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                    SettingSwitchRow(
                        title = "Two-finger swipe down → Control Panel",
                        subtitle = "Alternative gesture from anywhere on Home",
                        checked = settings.twoFingerSwipeDownPanel,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(twoFingerSwipeDownPanel = it) } }
                    )
                    SettingSwitchRow(
                        title = "Double-tap → Control Panel",
                        subtitle = "Opens Launch's panel instead of locking screen",
                        checked = settings.doubleTapControlPanel,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(doubleTapControlPanel = it) } }
                    )
                    SettingSwitchRow(
                        title = "Double-tap to lock",
                        subtitle = "Uses Launch Accessibility service",
                        checked = settings.doubleTapToLock,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(doubleTapToLock = it) } }
                    )
                    SettingSwitchRow(
                        title = "Performance mode",
                        subtitle = "Reduces blur/transparency, simplifies animations & stops wallpaper color updates",
                        checked = settings.performanceMode,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(performanceMode = it, reduceMotion = if (it) true else s.reduceMotion) } }
                    )
                    SettingSwitchRow(
                        title = "Haptic ticks",
                        subtitle = "Subtle tactile feedback on gestures & A–Z rail",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(hapticFeedback = it) } }
                    )
                }
            }

            SectionHeader("CONTROL PANEL OVER APPS", accentDot = true)
            ControlPanelOverAppsCard(
                settings = settings,
                onUpdateSettings = onUpdateSettings
            )

            SectionHeader("NAVIGATION GESTURES", accentDot = true)
            NavigationGesturesCard(
                settings = settings,
                onUpdateSettings = onUpdateSettings
            )

            SectionHeader("DYNAMIC ISLAND", accentDot = true)
            FlatCard(
                cornerRadius = 26.dp,
                onClick = { onOpenOverlay(ActiveOverlay.DYNAMIC_ISLAND) },
                modifier = Modifier.fillMaxWidth().testTag("open_dynamic_island_settings")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Camera Pill & Live Activities", style = MaterialTheme.typography.titleMedium, color = palette.onSurface)
                        Text("Music, timer, calls, charging, nav, recording & notifications around the punch-hole.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    }
                    Text("OPEN", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                }
            }

            SectionHeader("CONTROL PANEL")
            var hasBluetoothPerm by remember { mutableStateOf(PermissionHelper.hasBluetooth(context)) }
            val btPermLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) {
                hasBluetoothPerm = PermissionHelper.hasBluetooth(context)
            }
            if (!hasBluetoothPerm) {
                FlatCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth().testTag("bt_permission_card")) {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("BLUETOOTH PERMISSION MISSING", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                            Text(
                                "Bluetooth status icon is hidden until Nearby devices permission is granted.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted
                            )
                        }
                        MonoPillChip(
                            label = "Allow",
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
                                    }.onFailure {
                                        PermissionHelper.openPermissionSettings(context, PermissionKind.BLUETOOTH)
                                    }
                                } else {
                                    PermissionHelper.openPermissionSettings(context, PermissionKind.BLUETOOTH)
                                }
                            },
                            modifier = Modifier.testTag("bt_permission_allow_button")
                        )
                    }
                }
            }
            FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                var directToggleStatus by remember { mutableStateOf<String?>(null) }
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingSwitchRow(
                        title = "Split Notifications & Control Panel",
                        subtitle = "Swipe down left for Notifications, right for Control Panel",
                        checked = settings.panelSplitMode,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(panelSplitMode = it) } }
                    )
                    SettingSwitchRow(
                        title = "Red active tiles",
                        subtitle = "Highlight active Quick Settings tiles with accent color",
                        checked = settings.panelActiveUseAccent,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(panelActiveUseAccent = it) } }
                    )
                    SettingSwitchRow(
                        title = "Show media card",
                        subtitle = "Display media controls inside the Control Panel",
                        checked = settings.panelShowMediaCard,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(panelShowMediaCard = it) } }
                    )
                    val a11yConnected by LaunchAccessibilityService.isConnected.collectAsState()
                    val directToggleLifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
                    androidx.compose.runtime.DisposableEffect(directToggleLifecycle) {
                        val obs = androidx.lifecycle.LifecycleEventObserver { _, event ->
                            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                                directToggleStatus = AccessibilityToggleController.getAccessStatus(context).label
                            }
                        }
                        directToggleLifecycle.lifecycle.addObserver(obs)
                        onDispose { directToggleLifecycle.lifecycle.removeObserver(obs) }
                    }
                    val directToggleAccess = remember(a11yConnected, directToggleStatus) {
                        AccessibilityToggleController.getAccessStatus(context)
                    }
                    SettingSwitchRow(
                        title = "Direct toggles",
                        subtitle = "Uses Accessibility when you tap Wi-Fi, mobile data, Bluetooth, airplane, hotspot, or location tiles. Falls back to Settings if unavailable.",
                        checked = settings.directTogglesEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateSettings { s -> s.copy(directTogglesEnabled = enabled) }
                            directToggleStatus = AccessibilityToggleController.getAccessStatus(context).label
                        }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.elevated)
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ACCESSIBILITY STATUS", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                            Text(
                                text = directToggleAccess.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontFamily = GeistMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = if (directToggleAccess == DirectToggleAccessStatus.READY) palette.accent else palette.onSurface
                            )
                        }
                        Text(
                            "App info > ⋮ > Allow restricted settings, then enable Launch in Accessibility",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                        Text(
                            "Privacy: Screen content is read only during a toggle action and is never stored or logged.",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            MonoPillChip(
                                label = "App info",
                                selected = false,
                                onClick = {
                                    AccessibilityToggleController.openAppInfo(context)
                                    directToggleStatus = AccessibilityToggleController.getAccessStatus(context).label
                                },
                                modifier = Modifier.weight(1f).testTag("direct_toggle_app_info_button")
                            )
                            MonoPillChip(
                                label = "Accessibility settings",
                                selected = directToggleAccess == DirectToggleAccessStatus.READY,
                                useAccent = directToggleAccess == DirectToggleAccessStatus.READY,
                                onClick = {
                                    showA11yExplanation = true
                                },
                                modifier = Modifier.weight(1f).testTag("direct_toggle_accessibility_button")
                            )
                        }
                    }
                    if (showA11yExplanation) {
                        AccessibilityExplanationDialog(
                            onProceed = {
                                showA11yExplanation = false
                                AccessibilityToggleController.openAccessibilitySettings(context)
                                directToggleStatus = AccessibilityToggleController.getAccessStatus(context).label
                            },
                            onCancel = { showA11yExplanation = false }
                        )
                    }
                    Text("TILE CORNER ROUNDNESS · ${settings.panelTileCornerDp}dp", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    Slider(
                        value = settings.panelTileCornerDp.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(panelTileCornerDp = v.toInt()) } },
                        valueRange = 8f..36f,
                        colors = SliderDefaults.colors(thumbColor = palette.onSurface, activeTrackColor = palette.onSurface)
                    )
                    Text("TILE SPACING · ${settings.panelTileSpacingDp}dp", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    Slider(
                        value = settings.panelTileSpacingDp.toFloat(),
                        onValueChange = { v -> onUpdateSettings { it.copy(panelTileSpacingDp = v.toInt()) } },
                        valueRange = 4f..18f,
                        colors = SliderDefaults.colors(thumbColor = palette.onSurface, activeTrackColor = palette.onSurface)
                    )
                    Text(
                        "Tip: Swiping from the very top status bar always opens HyperOS Control Center. Swipe down anywhere below the status bar (or tap the top pill handle) to open Launch's Control Panel. Long-press any tile to open its full system settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted
                    )
                }
            }

            SectionHeader("PRIVACY & HIDDEN APPS")
            FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SettingSwitchRow(
                        title = "Fingerprint lock",
                        subtitle = "Require biometric or device PIN for Hidden Apps",
                        checked = settings.hiddenAppsLocked,
                        onCheckedChange = { onUpdateSettings { s -> s.copy(hiddenAppsLocked = it) } }
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenOverlay(ActiveOverlay.HIDDEN_MANAGE) },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(10.dp))
                            Text("Manage hidden apps", style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
                        }
                        Text("$hiddenCount", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                    }
                }
            }

            SectionHeader("WEATHER (OPEN-METEO)")
            FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = cityDraft,
                        onValueChange = { cityDraft = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.onSurface,
                            unfocusedBorderColor = palette.outline,
                            focusedTextColor = palette.onSurface,
                            unfocusedTextColor = palette.onSurface
                        )
                    )
                    MonoPillChip(
                        label = "Save",
                        selected = true,
                        onClick = { onSetWeatherCity(cityDraft) }
                    )
                }
            }

            SectionHeader("EXTRAS & HYPEROS SETUP")
            FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MonoPillChip("Away Time", selected = false, onClick = { onOpenOverlay(ActiveOverlay.AWAY_TIME) }, modifier = Modifier.weight(1f))
                        MonoPillChip("Capture", selected = false, onClick = { onOpenOverlay(ActiveOverlay.CAPTURE) }, modifier = Modifier.weight(1f))
                        MonoPillChip("Collector", selected = false, onClick = { onOpenOverlay(ActiveOverlay.COLLECTOR) }, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MonoPillChip("Wallpapers", selected = false, onClick = { onOpenOverlay(ActiveOverlay.WALLPAPER) }, modifier = Modifier.weight(1f))
                        MonoPillChip("AOD Clock", selected = false, onClick = { onOpenOverlay(ActiveOverlay.AOD) }, modifier = Modifier.weight(1f))
                        MonoPillChip("Permissions", selected = false, onClick = { onOpenOverlay(ActiveOverlay.PERMISSIONS) }, modifier = Modifier.weight(1f))
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.elevated)
                            .clickable { SystemControlHelper.openSystemPanel(context, "system_navigation") }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                            Text("SYSTEM NAVIGATION (GESTURES)", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                            Text(
                                "Open Android / HyperOS settings to switch from 3-button bar to Gestures.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.muted
                            )
                        }
                        Text("OPEN", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(palette.elevated)
                            .clickable { SystemControlHelper.openSystemPanel(context, "hyperos_autostart") }
                            .padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Outlined.Info, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("POCO F6 / HYPEROS 2 TIPS", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                            Text(
                                "1. Enable Autostart for Launch so HyperOS does not kill the launcher.\n2. Set Battery Saver to \"No restrictions\" in App Info.\n3. Allow Accessibility & Notification Access under Permissions.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.muted
                            )
                        }
                    }
                }
            }

            SectionHeader("BACKUP & THEME TRANSFER")
            FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FlatCard(
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.elevated,
                            cornerRadius = 18.dp,
                            onClick = {
                                runCatching { exportBackupLauncher.launch("launch-backup.json") }
                                    .onFailure { onShowMessage("File picker unavailable") }
                            }
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                Icon(Icons.Outlined.Upload, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("BACKUP", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                            }
                        }
                        FlatCard(
                            modifier = Modifier.weight(1f),
                            backgroundColor = palette.elevated,
                            cornerRadius = 18.dp,
                            onClick = {
                                runCatching { importJsonLauncher.launch(arrayOf("application/json", "*/*")) }
                                    .onFailure { onShowMessage("File picker unavailable") }
                            }
                        ) {
                            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                Icon(Icons.Outlined.Download, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("RESTORE", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        MonoPillChip(
                            "Export Theme",
                            selected = false,
                            onClick = {
                                runCatching { exportThemeLauncher.launch("launch-theme.json") }
                                    .onFailure { onShowMessage("File picker unavailable") }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        MonoPillChip(
                            "Import Theme",
                            selected = false,
                            onClick = {
                                runCatching { importJsonLauncher.launch(arrayOf("application/json", "*/*")) }
                                    .onFailure { onShowMessage("File picker unavailable") }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (settings.developerSectionUnlocked) {
                SectionHeader("DEVELOPER", accentDot = true)
                val crashText = lastCrash
                if (crashText != null) {
                    FlatCard(
                        cornerRadius = 26.dp,
                        borderColor = palette.accent,
                        modifier = Modifier.fillMaxWidth().testTag("last_crash_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(palette.accent)
                                )
                                Text(
                                    text = "Launch crashed last time",
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = palette.onSurface
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 220.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(palette.elevated)
                                    .verticalScroll(rememberScrollState())
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = crashText,
                                    fontFamily = GeistMonoFontFamily,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    color = palette.onSurface
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                MonoPillChip(
                                    label = if (copiedCrash) "Copied" else "Copy",
                                    selected = copiedCrash,
                                    useAccent = copiedCrash,
                                    onClick = {
                                        runCatching {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                            cm?.setPrimaryClip(ClipData.newPlainText("Launch crash", crashText))
                                            copiedCrash = true
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("copy_crash_button")
                                )
                                MonoPillChip(
                                    label = "Share",
                                    selected = false,
                                    onClick = {
                                        runCatching {
                                            val share = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(Intent.EXTRA_SUBJECT, "Launch crash report")
                                                putExtra(Intent.EXTRA_TEXT, crashText)
                                            }
                                            context.startActivity(
                                                Intent.createChooser(share, "Share crash report")
                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                            )
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("share_crash_button")
                                )
                                MonoPillChip(
                                    label = "Clear",
                                    selected = false,
                                    onClick = {
                                        CrashLogger.clearLastCrash(context)
                                        lastCrash = null
                                        copiedCrash = false
                                    },
                                    modifier = Modifier.weight(1f).testTag("clear_crash_button")
                                )
                            }
                        }
                    }
                }
                FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingSwitchRow(
                            title = "Frame-time overlay",
                            subtitle = "Shows live FPS, average ms & jank count",
                            checked = settings.showFrameTimeOverlay,
                            onCheckedChange = { onUpdateSettings { s -> s.copy(showFrameTimeOverlay = it) } }
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            MonoPillChip(
                                label = "Run self-check",
                                selected = true,
                                useAccent = true,
                                onClick = { selfCheckReport = onRunSelfCheck() },
                                modifier = Modifier.weight(1f).testTag("run_self_check_button")
                            )
                            MonoPillChip(
                                label = "Hide section",
                                selected = false,
                                onClick = {
                                    versionTapCount = 0
                                    selfCheckReport = emptyList()
                                    onUpdateSettings { s -> s.copy(developerSectionUnlocked = false) }
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (selfCheckReport.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(palette.elevated)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "SELF-CHECK REPORT",
                                    fontFamily = SpaceMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = palette.accent
                                )
                                selfCheckReport.forEach { (label, value) ->
                                    val needsAttention = value.startsWith("MISSING", ignoreCase = true) ||
                                        value.startsWith("DENIED", ignoreCase = true) ||
                                        value.startsWith("ERROR", ignoreCase = true) ||
                                        value.startsWith("STOPPED", ignoreCase = true) ||
                                        value.equals("OFF", ignoreCase = true) ||
                                        value.startsWith("DISCONNECTED", ignoreCase = true) ||
                                        value.startsWith("CRASH", ignoreCase = true)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Text(
                                            text = label,
                                            fontFamily = GeistMonoFontFamily,
                                            fontSize = 10.sp,
                                            color = palette.muted,
                                            modifier = Modifier.weight(0.45f).padding(end = 8.dp)
                                        )
                                        Text(
                                            text = value,
                                            fontFamily = GeistMonoFontFamily,
                                            fontSize = 10.sp,
                                            color = if (needsAttention) palette.accent else palette.onSurface,
                                            modifier = Modifier.weight(0.55f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            EnhancementSettingsSection(
                settings = settings,
                extras = extras,
                allApps = allApps,
                onUpdateSettings = onUpdateSettings,
                onUpdateExtras = onUpdateExtras,
                onExportBackupJson = onExportBackupJsonSync,
                onShareText = { name, json ->
                    runCatching {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Launch preset: $name")
                            putExtra(Intent.EXTRA_TEXT, json)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share preset"))
                    }
                },
                onOpenPageOverview = onOpenPageOverview,
                onShowMessage = onShowMessage,
                onOpenPrivacy = { onOpenOverlay(ActiveOverlay.PRIVACY) }
            )

            // Version footer (tap 7x to unlock hidden Developer section)
            FlatCard(
                cornerRadius = 20.dp,
                backgroundColor = palette.elevated,
                onClick = {
                    if (!settings.developerSectionUnlocked) {
                        val next = versionTapCount + 1
                        if (next >= 7) {
                            versionTapCount = 0
                            onUpdateSettings { s -> s.copy(developerSectionUnlocked = true) }
                        } else {
                            versionTapCount = next
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("settings_version_footer")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "LAUNCH",
                        fontFamily = SpaceMonoFontFamily,
                        fontSize = 11.sp,
                        color = palette.onSurface
                    )
                    Text(
                        text = when {
                            settings.developerSectionUnlocked -> "DEVELOPER UNLOCKED"
                            versionTapCount > 0 -> "${7 - versionTapCount} taps left"
                            else -> "VERSION"
                        },
                        fontFamily = GeistMonoFontFamily,
                        fontSize = 10.sp,
                        color = palette.muted
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ControlPanelOverAppsCard(
    settings: LauncherSettings,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val hasOverlay = PermissionHelper.hasOverlayPermission(context)
    val hasA11y = LaunchAccessibilityService.isAvailable() || PermissionHelper.hasAccessibility(context)
    val modeLabel = ControlPanelOverlayManager.activeModeLabel(context)

    FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Short onboarding note explaining Android's status-bar limitation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.elevated)
                    .padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Swipe down from just below the status bar, or use the pill or Quick Settings tile. Swipes starting inside the status bar itself always open the system panel and can't be blocked.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }

            SettingSwitchRow(
                title = "Control Panel over apps",
                subtitle = "Active mode: $modeLabel",
                checked = settings.overlayPanelEnabled && LaunchServiceGuard.isControlPanelArmed() && ControlPanelOverlayManager.canShowOverlay(context),
                onCheckedChange = { enabled ->
                    if (enabled && !ControlPanelOverlayManager.canShowOverlay(context)) {
                        LaunchServiceGuard.armControlPanel(false)
                        onUpdateSettings { s -> s.copy(overlayPanelEnabled = false) }
                        PermissionHelper.openPermissionSettings(context, PermissionKind.OVERLAY)
                    } else {
                        LaunchServiceGuard.armControlPanel(enabled)
                        val nextSettings = settings.copy(overlayPanelEnabled = enabled)
                        onUpdateSettings { s -> s.copy(overlayPanelEnabled = enabled) }
                        ControlPanelOverlayManager.applySettings(context, nextSettings)
                    }
                }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MonoPillChip(
                    label = "Test",
                    selected = true,
                    useAccent = true,
                    onClick = {
                        if (ControlPanelOverlayManager.canShowOverlay(context)) {
                            ControlPanelOverlayManager.openOverlay(context)
                        } else {
                            PermissionHelper.openPermissionSettings(context, PermissionKind.OVERLAY)
                        }
                    },
                    modifier = Modifier.weight(1f).testTag("test_overlay_panel_button")
                )
                MonoPillChip(
                    label = if (hasOverlay) "Overlay OK" else "Overlay perm",
                    selected = hasOverlay,
                    onClick = { PermissionHelper.openPermissionSettings(context, PermissionKind.OVERLAY) },
                    modifier = Modifier.weight(1f)
                )
                MonoPillChip(
                    label = if (hasA11y) "A11y OK" else "A11y (opt.)",
                    selected = hasA11y,
                    onClick = { PermissionHelper.openPermissionSettings(context, PermissionKind.ACCESSIBILITY) },
                    modifier = Modifier.weight(1f)
                )
            }

            SettingSwitchRow(
                title = "Edge strip trigger",
                subtitle = "Invisible strip right below the status bar",
                checked = settings.overlayEdgeStripEnabled,
                onCheckedChange = { onUpdateSettings { s -> s.copy(overlayEdgeStripEnabled = it) } }
            )

            if (settings.overlayEdgeStripEnabled) {
                Text("STRIP WIDTH", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    EdgeStripWidth.entries.forEach { w ->
                        MonoPillChip(
                            label = w.label,
                            selected = settings.overlayEdgeStripWidth == w,
                            onClick = { onUpdateSettings { s -> s.copy(overlayEdgeStripWidth = w) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text("STRIP HEIGHT · ${settings.overlayEdgeStripHeightDp}dp", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                NothingThinSlider(
                    value = settings.overlayEdgeStripHeightDp.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(overlayEdgeStripHeightDp = v.toInt()) } },
                    valueRange = 12f..48f
                )
                Text("POSITION BELOW STATUS BAR · ${settings.overlayEdgeStripOffsetYDp}dp", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                NothingThinSlider(
                    value = settings.overlayEdgeStripOffsetYDp.toFloat(),
                    onValueChange = { v -> onUpdateSettings { it.copy(overlayEdgeStripOffsetYDp = v.toInt()) } },
                    valueRange = 0f..200f
                )
                Text("SWIPE SENSITIVITY · ${(settings.overlayEdgeStripSensitivity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                NothingThinSlider(
                    value = settings.overlayEdgeStripSensitivity,
                    onValueChange = { v -> onUpdateSettings { it.copy(overlayEdgeStripSensitivity = v) } },
                    valueRange = 0.15f..1.0f
                )
                SettingSwitchRow(
                    title = "Double-tap strip to open",
                    subtitle = "Optional alternative to swiping down",
                    checked = settings.overlayEdgeStripDoubleTap,
                    onCheckedChange = { onUpdateSettings { s -> s.copy(overlayEdgeStripDoubleTap = it) } }
                )
                SettingSwitchRow(
                    title = "Two-finger swipe down",
                    subtitle = "Swipe down with 2 fingers from the strip",
                    checked = settings.overlayEdgeStripTwoFingerSwipe,
                    onCheckedChange = { onUpdateSettings { s -> s.copy(overlayEdgeStripTwoFingerSwipe = it) } }
                )
            }

            SettingSwitchRow(
                title = "Dynamic Island pill trigger",
                subtitle = "Swipe down on the pill or tap it when idle",
                checked = settings.overlayPillTriggerEnabled,
                onCheckedChange = { onUpdateSettings { s -> s.copy(overlayPillTriggerEnabled = it) } }
            )
            SettingSwitchRow(
                title = "Floating dot-handle",
                subtitle = "Optional movable handle at top center",
                checked = settings.overlayFloatingHandleEnabled,
                onCheckedChange = { onUpdateSettings { s -> s.copy(overlayFloatingHandleEnabled = it) } }
            )
            if (settings.overlayFloatingHandleEnabled) {
                SettingSwitchRow(
                    title = "Auto-hide handle after 3s",
                    subtitle = "Fades out when idle, wakes on touch",
                    checked = settings.overlayFloatingHandleAutoHide,
                    onCheckedChange = { onUpdateSettings { s -> s.copy(overlayFloatingHandleAutoHide = it) } }
                )
            }
            SettingSwitchRow(
                title = "Hide in full-screen / landscape",
                subtitle = "Hides edge strip & handle during games or videos",
                checked = settings.overlayHideInFullscreen,
                onCheckedChange = { onUpdateSettings { s -> s.copy(overlayHideInFullscreen = it) } }
            )
            SettingSwitchRow(
                title = "Hide when keyboard is open",
                subtitle = "Avoids interfering while typing",
                checked = settings.overlayHideWhenKeyboardOpen,
                onCheckedChange = { onUpdateSettings { s -> s.copy(overlayHideWhenKeyboardOpen = it) } }
            )
            SettingSwitchRow(
                title = "Haptic tick on open",
                subtitle = "Subtle vibration when overlay opens",
                checked = settings.overlayHapticOnOpen,
                onCheckedChange = { onUpdateSettings { s -> s.copy(overlayHapticOnOpen = it) } }
            )

            // HyperOS / Xiaomi background reliability shortcuts
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.elevated)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("HYPEROS / POCO F6 SETUP", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                Text(
                    "Enable Autostart, allow \"Display pop-up windows while running in the background\", and set Battery saver to \"No restrictions\" so HyperOS doesn't kill the overlay.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    MonoPillChip(
                        label = "Autostart",
                        selected = false,
                        onClick = { SystemControlHelper.openSystemPanel(context, "hyperos_autostart") },
                        modifier = Modifier.weight(1f)
                    )
                    MonoPillChip(
                        label = "Pop-ups",
                        selected = false,
                        onClick = { SystemControlHelper.openSystemPanel(context, "hyperos_popup") },
                        modifier = Modifier.weight(1f)
                    )
                    MonoPillChip(
                        label = "Battery",
                        selected = false,
                        onClick = { SystemControlHelper.openSystemPanel(context, "battery_unrestricted") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun NavigationGesturesCard(
    settings: LauncherSettings,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val hasA11y = LaunchAccessibilityService.isAvailable() || PermissionHelper.hasAccessibility(context)

    FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!hasA11y) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.elevated)
                        .clickable { PermissionHelper.openPermissionSettings(context, PermissionKind.ACCESSIBILITY) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("ACCESSIBILITY REQUIRED", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                        Text(
                            "Enable Launch Accessibility service to use Back, Home & Recents edge gestures. Never reads screen content.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.muted
                        )
                    }
                    Text("OPEN", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                }
            }

            SettingSwitchRow(
                title = "Navigation gestures",
                subtitle = if (hasA11y) "Edge Back, bottom Home & hold Recents" else "Requires Accessibility service",
                checked = settings.navGesturesEnabled && hasA11y && LaunchServiceGuard.isNavGesturesArmed(),
                onCheckedChange = { enabled ->
                    if (enabled && !hasA11y) {
                        LaunchServiceGuard.armNavGestures(false)
                        onUpdateSettings { s -> s.copy(navGesturesEnabled = false) }
                        PermissionHelper.openPermissionSettings(context, PermissionKind.ACCESSIBILITY)
                    } else {
                        LaunchServiceGuard.armNavGestures(enabled)
                        onUpdateSettings { s -> s.copy(navGesturesEnabled = enabled) }
                    }
                }
            )

            Text("ACTIONS", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            SettingSwitchRow(
                title = "Left edge swipe → Back",
                subtitle = "Swipe inward from the left edge",
                checked = settings.navGestureLeftBack,
                onCheckedChange = { onUpdateSettings { s -> s.copy(navGestureLeftBack = it) } }
            )
            SettingSwitchRow(
                title = "Right edge swipe → Back",
                subtitle = "Swipe inward from the right edge",
                checked = settings.navGestureRightBack,
                onCheckedChange = { onUpdateSettings { s -> s.copy(navGestureRightBack = it) } }
            )
            SettingSwitchRow(
                title = "Bottom swipe up → Home",
                subtitle = "Swipe up quickly from the bottom strip",
                checked = settings.navGestureBottomHome,
                onCheckedChange = { onUpdateSettings { s -> s.copy(navGestureBottomHome = it) } }
            )
            SettingSwitchRow(
                title = "Bottom swipe up & hold → Recents",
                subtitle = "Swipe up and pause briefly (~0.3s)",
                checked = settings.navGestureBottomRecents,
                onCheckedChange = { onUpdateSettings { s -> s.copy(navGestureBottomRecents = it) } }
            )

            Text("SIDE STRIP WIDTH · ${settings.navGestureSideWidthDp}dp", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            NothingThinSlider(
                value = settings.navGestureSideWidthDp.toFloat(),
                onValueChange = { v -> onUpdateSettings { it.copy(navGestureSideWidthDp = v.toInt()) } },
                valueRange = 12f..48f
            )
            Text("BOTTOM STRIP HEIGHT · ${settings.navGestureBottomHeightDp}dp", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            NothingThinSlider(
                value = settings.navGestureBottomHeightDp.toFloat(),
                onValueChange = { v -> onUpdateSettings { it.copy(navGestureBottomHeightDp = v.toInt()) } },
                valueRange = 12f..48f
            )
            Text("SENSITIVITY · ${(settings.navGestureSensitivity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            NothingThinSlider(
                value = settings.navGestureSensitivity,
                onValueChange = { v -> onUpdateSettings { it.copy(navGestureSensitivity = v) } },
                valueRange = 0.15f..1.0f
            )

            SettingSwitchRow(
                title = "Hide in landscape video & games",
                subtitle = "Disables strips automatically in landscape orientation",
                checked = settings.navGestureHideInLandscape,
                onCheckedChange = { onUpdateSettings { s -> s.copy(navGestureHideInLandscape = it) } }
            )
            SettingSwitchRow(
                title = "Hide when keyboard is open",
                subtitle = "Prevents accidental Back/Home while typing",
                checked = settings.navGestureHideWhenKeyboardOpen,
                onCheckedChange = { onUpdateSettings { s -> s.copy(navGestureHideWhenKeyboardOpen = it) } }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(palette.elevated)
                    .padding(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(Icons.Outlined.Info, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "The system's 3-button bar can't be hidden by Launch. Use the Second Space trick to hide it",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }
        }
    }
}

@Composable
internal fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LaunchTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
        }
        NothingToggleSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun PermissionsOnboardingScreen(
    permissions: List<PermissionStatus>,
    onRefresh: () -> Unit,
    onDone: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current

    val contactsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onRefresh() }
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onRefresh() }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onRefresh() }
    val btLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { onRefresh() }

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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Security, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Permissions",
                        fontFamily = GeistFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 28.sp,
                        color = palette.onSurface
                    )
                }
                IconButton(onClick = onDone) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.onSurface)
                }
            }
            Text(
                "Every special permission is optional. Missing ones disable only their matching feature without crashing Launch.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(permissions, key = { it.kind.name }) { item ->
                    FlatCard(
                        cornerRadius = 24.dp,
                        borderColor = if (item.granted) palette.outline else palette.outline,
                        onClick = {
                            when (item.kind) {
                                PermissionKind.CONTACTS -> runCatching { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) }
                                PermissionKind.LOCATION -> runCatching { locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
                                PermissionKind.MICROPHONE -> runCatching { micLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                                PermissionKind.BLUETOOTH -> {
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                        runCatching {
                                            btLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.BLUETOOTH_CONNECT,
                                                    Manifest.permission.BLUETOOTH_SCAN
                                                )
                                            )
                                        }
                                    } else {
                                        onRefresh()
                                    }
                                }
                                else -> PermissionHelper.openPermissionSettings(context, item.kind)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(item.kind.title.uppercase(), style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                                Spacer(Modifier.height(4.dp))
                                Text(item.kind.description, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (item.granted) palette.inverseSurface else palette.accent)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (item.granted) "OK" else "OPEN",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (item.granted) palette.onInverseSurface else androidx.compose.ui.graphics.Color.White
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            MonoPillChip(
                label = "Continue to Launch",
                selected = true,
                onClick = onDone,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun HiddenAppsManageScreen(
    allApps: List<AppInfo>,
    hiddenKeys: Set<String>,
    monochromeIcons: Boolean,
    onToggleHidden: (String, Boolean) -> Unit,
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
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(palette.accent))
                    Spacer(Modifier.width(8.dp))
                    Text("HIDDEN APPS", style = MaterialTheme.typography.headlineMedium, fontFamily = SpaceMonoFontFamily, color = palette.onSurface)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Done", tint = palette.onSurface)
                }
            }
            Text(
                "Tap any app to hide it from your home screen and app drawer.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(allApps, key = { it.key }) { app ->
                    val isHidden = app.key in hiddenKeys
                    FlatCard(
                        cornerRadius = 20.dp,
                        borderColor = if (isHidden) palette.accent else palette.outline,
                        onClick = { onToggleHidden(app.key, !isHidden) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp).fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            LaunchAppIcon(
                                bitmap = app.icon,
                                label = app.label,
                                size = 40.dp,
                                monochrome = monochromeIcons
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(app.label, style = MaterialTheme.typography.bodyLarge, color = palette.onSurface, modifier = Modifier.weight(1f))
                            Icon(
                                imageVector = if (isHidden) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (isHidden) "Hidden" else "Visible",
                                tint = if (isHidden) palette.accent else palette.muted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
