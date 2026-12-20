package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppInfo
import com.example.data.AppTransitionStyle
import com.example.data.AutoThemeSchedule
import com.example.data.DrawerPagingMode
import com.example.data.FolderStyle
import com.example.data.GestureAction
import com.example.data.HomeShortcutItem
import com.example.data.LauncherExtrasState
import com.example.data.LauncherSettings
import com.example.data.NamedLayoutPreset
import com.example.data.PageTransitionStyle
import com.example.data.PermissionKind
import com.example.data.ShortcutKind
import com.example.services.AppMetaHelper
import com.example.services.AutoBackupScheduler
import com.example.services.CustomFontManager
import com.example.services.IconPackHelper
import com.example.services.LayoutPinHelper
import com.example.services.LocalBackupHelper
import com.example.services.PermissionHelper
import com.example.ui.components.FlatCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import java.util.UUID

/**
 * Modular Settings section exposing all optional power-launcher features (all OFF by default).
 * Never touches status line or Control Panel toggles.
 */
@Composable
fun EnhancementSettingsSection(
    settings: LauncherSettings,
    extras: LauncherExtrasState,
    allApps: List<AppInfo>,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onUpdateExtras: ((LauncherExtrasState) -> LauncherExtrasState) -> Unit,
    onExportBackupJson: () -> String,
    onShareText: (String, String) -> Unit,
    onOpenPageOverview: () -> Unit,
    onShowMessage: (String) -> Unit,
    onOpenPrivacy: () -> Unit = {}
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    var showA11yDisclosure by remember { mutableStateOf(false) }

    var pinDraft by remember { mutableStateOf("") }
    var presetName by remember { mutableStateOf("") }
    var shortcutLabel by remember { mutableStateOf("") }
    var shortcutTarget by remember { mutableStateOf("") }
    var shortcutKind by remember { mutableStateOf(ShortcutKind.CONTACT_CALL) }

    val installedIconPacks = remember { IconPackHelper.discoverIconPacks(context) }
    val isDefaultHome = remember { PermissionHelper.isDefaultHome(context) }

    val fontPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val savedPath = CustomFontManager.importFontFromUri(context, uri)
            if (savedPath != null) {
                onUpdateSettings { it.copy(customFontPath = savedPath) }
                onShowMessage("Custom font loaded")
            } else {
                onShowMessage("Could not load font file")
            }
        }
    }

    val scope = rememberCoroutineScope()
    var backingUpNow by remember { mutableStateOf(false) }

    val backupTreePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            onUpdateSettings {
                it.copy(
                    localBackupTreeUri = uri.toString(),
                    autoBackupPermissionRevoked = false,
                    lastAutoBackupStatus = "Folder connected"
                )
            }
            val ok = LocalBackupHelper.writeBackupToTree(
                context,
                uri.toString(),
                "launch_backup_${System.currentTimeMillis()}.json",
                onExportBackupJson()
            )
            if (ok) {
                val now = System.currentTimeMillis()
                onUpdateSettings {
                    it.copy(
                        lastAutoBackupMillis = now,
                        lastAutoBackupStatus = "Success",
                        autoBackupPermissionRevoked = false
                    )
                }
                AutoBackupScheduler.syncSchedule(context, settings.autoBackupIntervalHours)
                onShowMessage("Local backup saved")
            } else {
                onUpdateSettings { it.copy(lastAutoBackupStatus = "Write failed") }
                onShowMessage("Local backup folder could not be written")
            }
        }
    }

    // Default launcher check card
    if (settings.defaultLauncherCardEnabled && !isDefaultHome) {
        FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Outlined.Home, contentDescription = null, tint = palette.accent)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Set Launch as Home", style = MaterialTheme.typography.titleSmall, color = palette.onSurface)
                        Text("Tap to choose your default launcher.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                    }
                }
                MonoPillChip(
                    label = "Set",
                    selected = true,
                    useAccent = true,
                    onClick = { PermissionHelper.openPermissionSettings(context, PermissionKind.DEFAULT_HOME) },
                    modifier = Modifier.testTag("set_default_home_chip")
                )
            }
        }
    }

    SectionHeader("LOOK & SURFACE STYLE")
    FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("SURFACE STYLE", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                com.example.data.SurfaceMaterialStyle.entries.forEach { st ->
                    MonoPillChip(
                        label = st.label,
                        selected = settings.materialStyle == st,
                        useAccent = true,
                        onClick = { onUpdateSettings { it.copy(materialStyle = st) } },
                        modifier = Modifier.testTag("surface_style_${st.name.lowercase()}")
                    )
                }
            }
            Text(
                "Standard keeps the current look. Blur uses RenderEffect on Android 12+ and Liquid Glass adds a subtle AGSL refraction edge on Android 13+, falling back smoothly while scrolling or on low battery.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )

            Text("GLOW", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                com.example.data.GlowMode.entries.forEach { gm ->
                    MonoPillChip(
                        label = gm.label,
                        selected = settings.glowMode == gm,
                        useAccent = true,
                        onClick = { onUpdateSettings { it.copy(glowMode = gm) } }
                    )
                }
            }
            if (settings.glowMode != com.example.data.GlowMode.OFF) {
                val glowSwatches = listOf(0xFF4FC3F7L, 0xFFFFB74DL, 0xFF81C784L, 0xFFCE93D8L, 0xFFFF8A65L, 0xFFE53935L)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    glowSwatches.forEach { hex ->
                        val active = settings.glowColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onUpdateSettings { it.copy(glowColorHex = hex) } },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (active) 30.dp else 24.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                            )
                        }
                    }
                }
            }

            Text("CORNER SHAPE", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                com.example.data.CornerShapeMode.entries.forEach { cs ->
                    MonoPillChip(
                        label = cs.label,
                        selected = settings.cornerShapeMode == cs,
                        useAccent = true,
                        onClick = { onUpdateSettings { it.copy(cornerShapeMode = cs) } }
                    )
                }
            }

            Text("DOCK MODE", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                com.example.data.DockMode.entries.forEach { dm ->
                    MonoPillChip(
                        label = dm.label,
                        selected = settings.dockMode == dm,
                        useAccent = true,
                        onClick = { onUpdateSettings { it.copy(dockMode = dm) } }
                    )
                }
            }

            Text("HIDE DOCK ON PAGES", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            val hiddenSet = settings.dockHiddenPagesCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
            ) {
                (0 until settings.pageCount.coerceAtLeast(1)).forEach { pageIdx ->
                    val isHidden = pageIdx in hiddenSet
                    MonoPillChip(
                        label = "Page ${pageIdx + 1}",
                        selected = isHidden,
                        useAccent = isHidden,
                        onClick = {
                            val next = if (isHidden) hiddenSet - pageIdx else hiddenSet + pageIdx
                            onUpdateSettings { it.copy(dockHiddenPagesCsv = next.sorted().joinToString(",")) }
                        }
                    )
                }
            }

            SettingSwitchRow(
                "Drawer auto-keyboard & Enter launch",
                "Focus search on open and press Enter to launch the first match",
                settings.drawerAutoKeyboard
            ) { v -> onUpdateSettings { it.copy(drawerAutoKeyboard = v) } }

            SettingSwitchRow(
                "Folders in app drawer",
                "Show your home folders as quick chips at the top of the drawer",
                settings.drawerFoldersEnabled
            ) { v -> onUpdateSettings { it.copy(drawerFoldersEnabled = v) } }

            SettingSwitchRow(
                "Two-finger swipe for Private Space",
                "Swipe down with two fingers on Home to open Private Space (Android 15+)",
                settings.twoFingerPrivateSpaceEnabled
            ) { v -> onUpdateSettings { it.copy(twoFingerPrivateSpaceEnabled = v) } }

            SettingSwitchRow(
                "Online category lookup",
                "Optional Play Store metadata lookup to refine drawer categories",
                settings.onlineCategoryLookupEnabled
            ) { v -> onUpdateSettings { it.copy(onlineCategoryLookupEnabled = v) } }

            SettingSwitchRow(
                "Online album artwork",
                "Optional lookup for higher-res music widget artwork when missing",
                settings.onlineAlbumArtEnabled
            ) { v -> onUpdateSettings { it.copy(onlineAlbumArtEnabled = v) } }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                MonoPillChip(
                    label = "Privacy page",
                    selected = false,
                    onClick = onOpenPrivacy,
                    modifier = Modifier.testTag("open_privacy_page_button")
                )
                MonoPillChip(
                    label = "Accessibility info",
                    selected = false,
                    onClick = { showA11yDisclosure = true },
                    modifier = Modifier.testTag("open_a11y_disclosure_button")
                )
            }
        }
    }

    if (showA11yDisclosure) {
        AccessibilityExplanationDialog(
            onProceed = {
                showA11yDisclosure = false
                PermissionHelper.openPermissionSettings(context, PermissionKind.ACCESSIBILITY)
            },
            onCancel = { showA11yDisclosure = false }
        )
    }

    SectionHeader("HOME EXTRAS & WIDGETS")
    FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingSwitchRow("Scrollable widgets", "Allow widgets to scroll inside their cell", settings.scrollableWidgetsEnabled) { v ->
                onUpdateSettings { it.copy(scrollableWidgetsEnabled = v) }
            }
            SettingSwitchRow("Overlapping widgets", "Allow widgets to overlap on grid", settings.overlappingWidgetsEnabled) { v ->
                onUpdateSettings { it.copy(overlappingWidgetsEnabled = v) }
            }
            SettingSwitchRow("Stack widgets (carousel)", "Swipe between multiple widgets in one slot", settings.stackWidgetsEnabled) { v ->
                onUpdateSettings { it.copy(stackWidgetsEnabled = v) }
            }
            SettingSwitchRow("Infinite page scroll", "Wrap seamlessly from last page back to page 1", settings.infinitePageScrollEnabled) { v ->
                onUpdateSettings { it.copy(infinitePageScrollEnabled = v) }
            }
            SettingSwitchRow("Wallpaper parallax", "Shift wallpaper smoothly across home pages", settings.wallpaperParallaxEnabled) { v ->
                onUpdateSettings { it.copy(wallpaperParallaxEnabled = v) }
            }
            SettingSwitchRow("Icon swipe up/down actions", "Swipe vertically on icons for second app, folder, or menu", settings.iconSwipeGesturesEnabled) { v ->
                onUpdateSettings { it.copy(iconSwipeGesturesEnabled = v) }
            }
            SettingSwitchRow("Dynamic calendar icon", "Show today's live date on Calendar", settings.dynamicCalendarIconEnabled) { v ->
                onUpdateSettings { it.copy(dynamicCalendarIconEnabled = v) }
            }
            SettingSwitchRow("Dynamic clock icon", "Show live hands on Clock", settings.dynamicClockIconEnabled) { v ->
                onUpdateSettings { it.copy(dynamicClockIconEnabled = v) }
            }
            SettingSwitchRow("Label outline (shadow-free)", "Draw crisp outline behind home labels", settings.homeLabelOutlineEnabled) { v ->
                onUpdateSettings { it.copy(homeLabelOutlineEnabled = v) }
            }
            SettingSwitchRow("Two-line home labels", "Allow up to 2 lines under icons", settings.homeLabelMaxLines == 2) { v ->
                onUpdateSettings { it.copy(homeLabelMaxLines = if (v) 2 else 1) }
            }
            Text("FOLDER STYLE", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                FolderStyle.entries.forEach { st ->
                    MonoPillChip(
                        label = st.label,
                        selected = settings.folderStyle == st,
                        useAccent = settings.folderStyle == st,
                        onClick = { onUpdateSettings { it.copy(folderStyle = st) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Text("LABEL COLOR", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val swatches = listOf<Long?>(null, 0xFFFFFFFF, 0xFF000000, 0xFFD71921, 0xFFA8A878, 0xFF90CAF9)
                swatches.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(hex?.let { Color(it) } ?: palette.onSurface)
                            .clickable { onUpdateSettings { it.copy(homeLabelColorHex = hex) } }
                    )
                }
            }
            MonoPillChip(
                label = "Open Page Overview",
                selected = false,
                onClick = onOpenPageOverview,
                modifier = Modifier.testTag("settings_open_page_overview")
            )
            Text(
                if (settings.layoutLockPinHash != null) "LAYOUT LOCK PIN · SET" else "LAYOUT LOCK PIN · NOT SET",
                style = MaterialTheme.typography.labelMedium,
                color = palette.muted
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = palette.elevated, modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = pinDraft,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinDraft = it },
                        textStyle = TextStyle(color = palette.onSurface, fontSize = 14.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.padding(10.dp),
                        decorationBox = { inner ->
                            if (pinDraft.isEmpty()) Text("4-6 digit PIN", color = palette.muted, fontSize = 13.sp)
                            inner()
                        }
                    )
                }
                MonoPillChip(
                    label = "Set PIN",
                    selected = false,
                    onClick = {
                        if (pinDraft.length >= 4) {
                            onUpdateSettings { it.copy(layoutLockPinHash = LayoutPinHelper.hashPin(pinDraft), lockLayout = true) }
                            pinDraft = ""
                            onShowMessage("Layout PIN enabled")
                        }
                    }
                )
                if (settings.layoutLockPinHash != null) {
                    MonoPillChip(
                        label = "Clear",
                        selected = false,
                        onClick = { onUpdateSettings { it.copy(layoutLockPinHash = null) } }
                    )
                }
            }
        }
    }

    SectionHeader("HOME SHORTCUTS")
    FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                ShortcutKind.entries.forEach { k ->
                    MonoPillChip(label = k.label, selected = shortcutKind == k, onClick = { shortcutKind = k })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(shape = RoundedCornerShape(12.dp), color = palette.elevated, modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = shortcutLabel,
                        onValueChange = { shortcutLabel = it },
                        textStyle = TextStyle(color = palette.onSurface, fontSize = 13.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.padding(10.dp),
                        decorationBox = { inner ->
                            if (shortcutLabel.isEmpty()) Text("Label", color = palette.muted, fontSize = 12.sp)
                            inner()
                        }
                    )
                }
                Surface(shape = RoundedCornerShape(12.dp), color = palette.elevated, modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = shortcutTarget,
                        onValueChange = { shortcutTarget = it },
                        textStyle = TextStyle(color = palette.onSurface, fontSize = 13.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.padding(10.dp),
                        decorationBox = { inner ->
                            if (shortcutTarget.isEmpty()) Text("Phone / URL / action", color = palette.muted, fontSize = 12.sp)
                            inner()
                        }
                    )
                }
            }
            MonoPillChip(
                label = "Add Shortcut (${extras.homeShortcuts.size})",
                selected = false,
                onClick = {
                    val lbl = shortcutLabel.trim().ifEmpty { shortcutKind.label }
                    val tgt = shortcutTarget.trim()
                    if (tgt.isNotEmpty() || shortcutKind == ShortcutKind.SETTINGS) {
                        onUpdateExtras { ex ->
                            ex.copy(homeShortcuts = ex.homeShortcuts + HomeShortcutItem(UUID.randomUUID().toString(), shortcutKind, lbl, tgt))
                        }
                        shortcutLabel = ""; shortcutTarget = ""
                        onShowMessage("Shortcut added")
                    }
                }
            )
        }
    }

    SectionHeader("DRAWER, SEARCH & GESTURES")
    FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingSwitchRow("Category tabs", "Auto-sort into Social, Games, Tools, Media, Shopping", settings.drawerCategoriesEnabled) { v ->
                onUpdateSettings { it.copy(drawerCategoriesEnabled = v) }
            }
            SettingSwitchRow("Recently used row", "Show recently opened apps at top of drawer", settings.drawerRecentRowEnabled) { v ->
                onUpdateSettings { it.copy(drawerRecentRowEnabled = v) }
            }
            SettingSwitchRow("Suggested apps row", "Time-of-day & on-device usage suggestions", settings.drawerSuggestedRowEnabled) { v ->
                onUpdateSettings { it.copy(drawerSuggestedRowEnabled = v) }
            }
            SettingSwitchRow("Recently installed row", "Highlight newest installed apps", settings.drawerRecentlyInstalledEnabled) { v ->
                onUpdateSettings { it.copy(drawerRecentlyInstalledEnabled = v) }
            }
            SettingSwitchRow("Favorites row", "Pin favorite apps at the top of drawer", settings.drawerFavoritesRowEnabled) { v ->
                onUpdateSettings { it.copy(drawerFavoritesRowEnabled = v) }
            }
            SettingSwitchRow("Work / Private badge & tab", "Separate work/private apps with a badge and tab", settings.workPrivateBadgeTabEnabled) { v ->
                onUpdateSettings { it.copy(workPrivateBadgeTabEnabled = v) }
            }
            SettingSwitchRow("Blur-on-open drawer", "Apply frosted blur behind drawer when opened", settings.drawerBlurOnOpenEnabled) { v ->
                onUpdateSettings { it.copy(drawerBlurOnOpenEnabled = v) }
            }
            SettingSwitchRow("Show clear recents button", "Add button to clear recent searches/recents row", settings.drawerShowClearRecentsButton) { v ->
                onUpdateSettings { it.copy(drawerShowClearRecentsButton = v) }
            }
            Text("DRAWER PAGING", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                DrawerPagingMode.entries.forEach { m ->
                    MonoPillChip(
                        label = m.label,
                        selected = settings.drawerPagingMode == m,
                        useAccent = settings.drawerPagingMode == m,
                        onClick = { onUpdateSettings { it.copy(drawerPagingMode = m) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            SettingSwitchRow("Dock icon swipe up/down", "Swipe vertically on dock icons to open second app", settings.dockSwipeActionsEnabled) { v ->
                onUpdateSettings { it.copy(dockSwipeActionsEnabled = v) }
            }
            Text("DOUBLE-TAP DOCK ACTION", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(GestureAction.NOTHING, GestureAction.SEARCH, GestureAction.DRAWER, GestureAction.LOCK_SCREEN, GestureAction.TORCH).forEach { act ->
                    MonoPillChip(label = act.label, selected = settings.dockDoubleTapAction == act, onClick = {
                        onUpdateSettings { it.copy(dockDoubleTapAction = act) }
                    })
                }
            }
            SettingSwitchRow("Volume key shortcuts", "Long/quick volume key triggers search while on Home", settings.volumeKeyShortcutsEnabled) { v ->
                onUpdateSettings { it.copy(volumeKeyShortcutsEnabled = v) }
            }
            SettingSwitchRow("Shake shortcut", "Shake phone on Home to open Search/Drawer", settings.shakeShortcutEnabled) { v ->
                onUpdateSettings { it.copy(shakeShortcutEnabled = v) }
            }
            SettingSwitchRow("Voice search mic button", "Use system speech recognizer from search bar", settings.voiceSearchEnabled) { v ->
                onUpdateSettings { it.copy(voiceSearchEnabled = v) }
            }
            SettingSwitchRow("Clipboard suggestions", "Offer search/open for copied text or URL", settings.clipboardSuggestionsEnabled) { v ->
                onUpdateSettings { it.copy(clipboardSuggestionsEnabled = v) }
            }
            SettingSwitchRow("Recent searches", "Remember recent drawer queries (clearable)", settings.recentSearchesEnabled) { v ->
                onUpdateSettings { it.copy(recentSearchesEnabled = v) }
            }
            if (extras.recentSearches.isNotEmpty()) {
                MonoPillChip(label = "Clear recent searches (${extras.recentSearches.size})", selected = false, onClick = {
                    onUpdateExtras { it.copy(recentSearches = emptyList()) }
                })
            }
            SettingSwitchRow("Search shortcuts (g / yt / w)", "Support prefix search & unit converter in drawer", settings.searchShortcutsEnabled) { v ->
                onUpdateSettings { it.copy(searchShortcutsEnabled = v) }
            }
        }
    }

    SectionHeader("FEED & SMART FEATURES")
    FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingSwitchRow("Left-side Feed page", "Swipe right from page 1 for weather, tasks, notes, RSS & stats", settings.feedPageEnabled) { v ->
                onUpdateSettings { it.copy(feedPageEnabled = v) }
            }
            SettingSwitchRow("Show calendar events in Feed", "Opt-in READ_CALENDAR for today & tomorrow events", settings.feedCalendarEnabled) { v ->
                onUpdateSettings { it.copy(feedCalendarEnabled = v) }
            }
            SettingSwitchRow("Digital wellbeing summary", "Show on-device screen time summary card", settings.wellbeingSummaryEnabled) { v ->
                onUpdateSettings { it.copy(wellbeingSummaryEnabled = v) }
            }
            SettingSwitchRow("App timers lock overlay", "Lock apps that reach their configured daily minute limit", settings.appTimersEnabled) { v ->
                onUpdateSettings { it.copy(appTimersEnabled = v) }
            }
            if (settings.appTimersEnabled && !PermissionHelper.hasUsageAccess(context)) {
                Surface(shape = RoundedCornerShape(14.dp), color = palette.elevated, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Usage Access required", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                            Text("Needed to enforce daily app timers while screen is on. Timers fall back gracefully without it.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                        MonoPillChip(label = "Grant", selected = true, useAccent = true, onClick = {
                            PermissionHelper.openPermissionSettings(context, PermissionKind.USAGE_ACCESS)
                        })
                    }
                }
            }
            SettingSwitchRow("Focus mode", "Hide focus-selected apps from home & drawer", settings.focusModeEnabled) { v ->
                onUpdateSettings { it.copy(focusModeEnabled = v) }
            }
            SettingSwitchRow("Night dock tint", "Subtle dim tint on the dock at night / dark mode", settings.nightDockTintEnabled) { v ->
                onUpdateSettings { it.copy(nightDockTintEnabled = v) }
            }
            SettingSwitchRow("Contextual suggestions", "Suggest music with headphones & clock when charging at night", settings.contextualSuggestionsEnabled) { v ->
                onUpdateSettings { it.copy(contextualSuggestionsEnabled = v) }
            }
            SettingSwitchRow("Battery-aware mode", "Reduce motion & blur automatically below ${settings.batteryAwareThresholdPct}%", settings.batteryAwareModeEnabled) { v ->
                onUpdateSettings { it.copy(batteryAwareModeEnabled = v) }
            }
            if (settings.batteryAwareModeEnabled) {
                Text("BATTERY THRESHOLD · ${settings.batteryAwareThresholdPct}%", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                Slider(
                    value = settings.batteryAwareThresholdPct.toFloat(),
                    onValueChange = { onUpdateSettings { s -> s.copy(batteryAwareThresholdPct = it.toInt()) } },
                    valueRange = 5f..50f,
                    colors = SliderDefaults.colors(thumbColor = palette.onSurface, activeTrackColor = palette.onSurface)
                )
            }
            Text("AUTO DARK / LIGHT SCHEDULE", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                AutoThemeSchedule.entries.forEach { sched ->
                    MonoPillChip(
                        label = sched.label,
                        selected = settings.autoThemeSchedule == sched,
                        useAccent = settings.autoThemeSchedule == sched,
                        onClick = { onUpdateSettings { it.copy(autoThemeSchedule = sched) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (settings.wellbeingSummaryEnabled || settings.appTimersEnabled) {
                val topUsed = remember(allApps.size) { AppMetaHelper.readPerAppScreenTime(context, 4) }
                if (!PermissionHelper.hasUsageAccess(context)) {
                    Surface(shape = RoundedCornerShape(14.dp), color = palette.elevated, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Usage Access needed for screen time", style = MaterialTheme.typography.bodySmall, color = palette.muted, modifier = Modifier.weight(1f))
                            MonoPillChip(label = "Grant", selected = false, onClick = {
                                PermissionHelper.openPermissionSettings(context, PermissionKind.USAGE_ACCESS)
                            })
                        }
                    }
                } else if (topUsed.isNotEmpty()) {
                    topUsed.forEach { (pkg, ms) ->
                        val name = allApps.firstOrNull { it.packageName == pkg }?.label ?: pkg.substringAfterLast('.')
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(name, style = MaterialTheme.typography.bodySmall, color = palette.onSurface)
                            Text("${ms / 60_000L}m today", style = MaterialTheme.typography.labelSmall, fontFamily = GeistMonoFontFamily, color = palette.muted)
                        }
                    }
                }
            }
        }
    }

    SectionHeader("CUSTOMIZATION, THEME & BACKUP")
    FlatCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SettingSwitchRow("Material You (dynamic color)", "Use Android 12+ wallpaper-derived dynamic palette", settings.materialYouEnabled) { v ->
                onUpdateSettings { it.copy(materialYouEnabled = v) }
            }
            SettingSwitchRow("Show default launcher card", "Display one-tap 'Set as Home' card if not default", settings.defaultLauncherCardEnabled) { v ->
                onUpdateSettings { it.copy(defaultLauncherCardEnabled = v) }
            }
            SettingSwitchRow("Separate landscape / tablet grid", "Use ${settings.landscapeColumns}×${settings.landscapeRows} in landscape", settings.landscapeSeparateGridEnabled) { v ->
                onUpdateSettings { it.copy(landscapeSeparateGridEnabled = v) }
            }
            if (settings.landscapeSeparateGridEnabled) {
                Text("LANDSCAPE COLUMNS · ${settings.landscapeColumns}", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                Slider(
                    value = settings.landscapeColumns.toFloat(),
                    onValueChange = { onUpdateSettings { s -> s.copy(landscapeColumns = it.toInt()) } },
                    valueRange = 4f..9f,
                    colors = SliderDefaults.colors(thumbColor = palette.onSurface, activeTrackColor = palette.onSurface)
                )
            }
            Text("SCROLL EFFECT", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PageTransitionStyle.entries.forEach { st ->
                    MonoPillChip(label = st.label, selected = settings.pageTransitionStyle == st, onClick = {
                        onUpdateSettings { it.copy(pageTransitionStyle = st) }
                    })
                }
            }
            Text("APP OPEN / CLOSE ANIMATION", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                AppTransitionStyle.entries.forEach { st ->
                    MonoPillChip(
                        label = st.label,
                        selected = settings.appTransitionStyle == st,
                        onClick = { onUpdateSettings { it.copy(appTransitionStyle = st) } },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Text("COLOR THEME BUILDER (SURFACE / TEXT)", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf<Long?>(null, 0xFF000000, 0xFF101216, 0xFF1C1917, 0xFFF7F7F2).forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(hex?.let { Color(it) } ?: palette.background)
                            .clickable { onUpdateSettings { it.copy(customSurfaceHex = hex) } }
                    )
                }
                Spacer(Modifier.width(8.dp))
                listOf<Long?>(null, 0xFFFFFFFF, 0xFFE5E5EA, 0xFF111111, 0xFFD71921).forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(hex?.let { Color(it) } ?: palette.onSurface)
                            .clickable { onUpdateSettings { it.copy(customTextHex = hex) } }
                    )
                }
            }
            Text("CUSTOM FONT (TTF / OTF)", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoPillChip(label = "Pick TTF/OTF", selected = settings.customFontPath != null, onClick = {
                    runCatching { fontPicker.launch(arrayOf("font/*", "application/octet-stream", "*/*")) }
                })
                if (settings.customFontPath != null) {
                    MonoPillChip(label = "Reset font", selected = false, onClick = {
                        onUpdateSettings { it.copy(customFontPath = null) }
                    })
                }
            }
            Text("FONT SCALE · ${"%.2f".format(settings.globalFontScaleMultiplier)}x · WEIGHT ${settings.customFontWeight}", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Slider(
                value = settings.globalFontScaleMultiplier,
                onValueChange = { onUpdateSettings { s -> s.copy(globalFontScaleMultiplier = it) } },
                valueRange = 0.8f..1.4f,
                colors = SliderDefaults.colors(thumbColor = palette.onSurface, activeTrackColor = palette.onSurface)
            )
            Text("ICON PACK BROWSER (${installedIconPacks.size} found)", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MonoPillChip(
                    label = "Default",
                    selected = settings.selectedIconPackPackage == null,
                    onClick = { onUpdateSettings { it.copy(selectedIconPackPackage = null) } }
                )
                installedIconPacks.forEach { pack ->
                    MonoPillChip(
                        label = pack.label,
                        selected = settings.selectedIconPackPackage == pack.packageName,
                        onClick = { onUpdateSettings { it.copy(selectedIconPackPackage = pack.packageName) } }
                    )
                }
            }
            Text("LAYOUT PRESETS & LOCAL BACKUP", style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(12.dp), color = palette.elevated, modifier = Modifier.weight(1f)) {
                    BasicTextField(
                        value = presetName,
                        onValueChange = { presetName = it },
                        textStyle = TextStyle(color = palette.onSurface, fontSize = 13.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.padding(10.dp),
                        decorationBox = { inner ->
                            if (presetName.isEmpty()) Text("Preset name", color = palette.muted, fontSize = 12.sp)
                            inner()
                        }
                    )
                }
                MonoPillChip(label = "Save", selected = false, onClick = {
                    val name = presetName.trim().ifEmpty { "Preset ${extras.layoutPresets.size + 1}" }
                    val json = com.example.data.SettingsStore.serializeSettings(settings)
                    onUpdateExtras { ex ->
                        ex.copy(layoutPresets = ex.layoutPresets + NamedLayoutPreset(UUID.randomUUID().toString(), name, json, System.currentTimeMillis()))
                    }
                    presetName = ""
                    onShowMessage("Preset saved")
                })
            }
            extras.layoutPresets.forEach { preset ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(preset.name, style = MaterialTheme.typography.bodySmall, color = palette.onSurface, modifier = Modifier.weight(1f))
                    MonoPillChip(label = "Load", selected = false, onClick = {
                        val loaded = com.example.data.SettingsStore.parseSettings(preset.settingsJson)
                        onUpdateSettings { loaded }
                        onShowMessage("Loaded ${preset.name}")
                    })
                    MonoPillChip(label = "Dup", selected = false, onClick = {
                        onUpdateExtras { ex ->
                            ex.copy(layoutPresets = ex.layoutPresets + preset.copy(id = UUID.randomUUID().toString(), name = "${preset.name} copy", savedAt = System.currentTimeMillis()))
                        }
                    })
                    MonoPillChip(label = "Share", selected = false, onClick = {
                        onShareText(preset.name, preset.settingsJson)
                    })
                }
            }
            val lastBackupTimeLabel = remember(settings.lastAutoBackupMillis) {
                if (settings.lastAutoBackupMillis <= 0L) "Never"
                else SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(settings.lastAutoBackupMillis))
            }
            Text(
                "AUTO-BACKUP (WORKMANAGER) · Last: $lastBackupTimeLabel (${settings.lastAutoBackupStatus})",
                style = MaterialTheme.typography.labelMedium,
                color = palette.muted
            )
            if (settings.autoBackupPermissionRevoked && !settings.localBackupTreeUri.isNullOrBlank()) {
                Surface(shape = RoundedCornerShape(14.dp), color = palette.elevated, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Backup folder permission revoked", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                            Text("Re-select your backup folder so scheduled backups can save.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                        MonoPillChip(label = "Reconnect", selected = true, useAccent = true, onClick = {
                            runCatching { backupTreePicker.launch(null) }
                        })
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(0 to "Off", 24 to "Daily", 168 to "Weekly").forEach { (hours, label) ->
                    MonoPillChip(
                        label = label,
                        selected = settings.autoBackupIntervalHours == hours,
                        useAccent = hours > 0 && settings.autoBackupIntervalHours == hours,
                        onClick = {
                            onUpdateSettings { it.copy(autoBackupIntervalHours = hours) }
                            AutoBackupScheduler.syncSchedule(context, hours)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                MonoPillChip(
                    label = if (settings.localBackupTreeUri != null) "Change Folder" else "Pick Backup Folder",
                    selected = settings.localBackupTreeUri != null && !settings.autoBackupPermissionRevoked,
                    onClick = { runCatching { backupTreePicker.launch(null) } },
                    modifier = Modifier.weight(1f)
                )
                MonoPillChip(
                    label = if (backingUpNow) "Backing up…" else "Backup now",
                    selected = false,
                    onClick = {
                        if (settings.localBackupTreeUri == null) {
                            runCatching { backupTreePicker.launch(null) }
                        } else if (!backingUpNow) {
                            backingUpNow = true
                            scope.launch {
                                val (_, msg) = AutoBackupScheduler.performBackupNow(context)
                                backingUpNow = false
                                onShowMessage(msg)
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
