package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppInfo
import com.example.data.BUILT_IN_THEME_PRESETS
import com.example.data.DockStyle
import com.example.data.DotBadgeStyle
import com.example.data.DrawerBackgroundStyle
import com.example.data.DrawerLayout
import com.example.data.DrawerRailSide
import com.example.data.DrawerSort
import com.example.data.FontChoice
import com.example.data.FontScaleChoice
import com.example.data.GestureAction
import com.example.data.GestureBinding
import com.example.data.GestureType
import com.example.data.HapticStrength
import com.example.data.IconShapeStyle
import com.example.data.LauncherSettings
import com.example.data.LayoutProfile
import com.example.data.PageIndicatorStyle
import com.example.data.PageTransitionStyle
import com.example.data.SearchBarPosition
import com.example.data.SurfaceStyle
import com.example.data.ThemePreset
import com.example.data.TileShapeStyle
import com.example.data.WidgetBgStyle
import com.example.data.deserializeGestureMap
import com.example.data.serializeGestureMap
import com.example.services.IconPackInfo
import com.example.services.SystemControlHelper
import com.example.ui.components.AccentColorWheelPicker
import com.example.ui.components.DotGridBackground
import com.example.ui.components.DotMatrixText
import com.example.ui.components.FlatCard
import com.example.ui.components.LaunchAppIcon
import com.example.ui.components.MonoPillChip
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceMonoFontFamily
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.launch

private val CUSTOM_SECTIONS = listOf(
    "THEME", "ICONS", "FONTS", "HOME", "DRAWER", "GESTURES", "PANEL", "MOTION", "WALLS", "PROFILES"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizationScreen(
    settings: LauncherSettings,
    allApps: List<AppInfo>,
    customThemePresets: List<ThemePreset>,
    layoutProfiles: List<LayoutProfile>,
    availableIconPacks: List<IconPackInfo> = emptyList(),
    onSelectIconPack: (String?) -> Unit = {},
    onApplyWallpaperColors: () -> Unit = {},
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onApplyThemePreset: (ThemePreset) -> Unit,
    onSaveThemePreset: (String) -> Unit,
    onSaveProfile: (String) -> Unit,
    onLoadProfile: (LayoutProfile) -> Unit,
    onDeleteProfile: (String) -> Unit,
    onResetSection: (String) -> Unit,
    onFullReset: () -> Unit,
    onBuildBackupJson: suspend () -> String,
    onRestoreJson: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeSection by remember { mutableStateOf("THEME") }
    var presetNameDraft by remember { mutableStateOf("") }
    var profileNameDraft by remember { mutableStateOf("") }
    var pickingAppForGesture by remember { mutableStateOf<GestureType?>(null) }

    val exportAllLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onBuildBackupJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    onShowMessage("Full setup exported")
                }.onFailure { onShowMessage("Export failed") }
            }
        }
    }

    val importAllLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (text != null) onRestoreJson(text)
            }.onFailure { onShowMessage("Could not read file") }
        }
    }

    val gestureMap = remember(settings.gestureMapJson) { deserializeGestureMap(settings.gestureMapJson) }
    val badgeColor = settings.notificationBadgeColorHex?.let { Color(it) } ?: palette.accent

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        DotGridBackground(modifier = Modifier.fillMaxSize())

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(palette.accent))
                    Spacer(Modifier.width(8.dp))
                    Text("CUSTOMIZE", style = MaterialTheme.typography.headlineMedium, fontFamily = SpaceMonoFontFamily, color = palette.onSurface)
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close Customization", tint = palette.onSurface)
                }
            }

            // LIVE PREVIEW CARD
            FlatCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                cornerRadius = settings.cornerRadiusDp.dp,
                outlineWidth = settings.outlineThicknessDp.dp,
                borderColor = palette.outline,
                backgroundColor = palette.card
            ) {
                Box(modifier = Modifier.padding(14.dp)) {
                    DotGridBackground(
                        modifier = Modifier.matchParentSize(),
                        dotColor = palette.dotSubtle.copy(alpha = (settings.dotGridOpacity * 0.85f).coerceIn(0f, 1f)),
                        spacing = settings.dotGridSpacingDp.coerceIn(10, 40).dp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            when (settings.clockFont) {
                                FontChoice.DOT_MATRIX -> DotMatrixText("10:08", dotSize = 3.2.dp, dotGap = 1.2.dp, charGap = 3.4.dp, color = palette.onSurface, accentCharIndices = setOf(2), accentColor = palette.accent)
                                else -> Text("10:08", fontFamily = settings.clockFont.toFontFamily(), fontSize = (24 * settings.fontScale.multiplier).sp, color = palette.onSurface)
                            }
                            Text(
                                "LIVE PREVIEW · ${settings.surfaceStyle.label.uppercase()}",
                                fontFamily = settings.labelFont.toFontFamily(),
                                fontSize = (settings.labelSizeSp - 1).coerceAtLeast(8).sp,
                                color = palette.muted
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            val sampleApps = allApps.take(2)
                            for (i in 0..1) {
                                val app = sampleApps.getOrNull(i)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    LaunchAppIcon(
                                        bitmap = app?.icon,
                                        label = app?.label ?: if (i == 0) "Mail" else "Cam",
                                        size = (settings.iconSizeDp * 0.72f).coerceIn(32f, 48f).dp,
                                        monochrome = settings.monochromeIcons,
                                        notificationCount = if (i == 0) 3 else 0,
                                        showNotificationBadge = settings.showNotificationDots,
                                        iconShape = settings.iconShape,
                                        badgeStyle = settings.notificationBadgeStyle,
                                        badgeColor = badgeColor
                                    )
                                    if (settings.showLabelsOnHome) {
                                        Text(
                                            text = (app?.label ?: if (i == 0) "Mail" else "Cam").take(6),
                                            fontFamily = settings.labelFont.toFontFamily(),
                                            fontSize = (settings.labelSizeSp * 0.85f).sp,
                                            color = palette.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CUSTOM_SECTIONS.forEach { sec ->
                    MonoPillChip(
                        label = sec,
                        selected = activeSection == sec,
                        useAccent = activeSection == sec,
                        onClick = { activeSection = sec }
                    )
                }
            }

            // Active section controls
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeSection) {
                    "THEME" -> {
                        SectionHeader("SURFACE STYLE", accentDot = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            SurfaceStyle.entries.forEach { s ->
                                MonoPillChip(s.label, selected = settings.surfaceStyle == s, onClick = { onUpdateSettings { it.copy(surfaceStyle = s) } }, modifier = Modifier.weight(1f))
                            }
                        }
                        FlatCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CustomSwitchRow(
                                    title = "Wallpaper-aware colors",
                                    subtitle = "Extract accent & tint colors from your current wallpaper",
                                    checked = settings.wallpaperColorsEnabled
                                ) { enabled ->
                                    if (enabled) onApplyWallpaperColors()
                                    else onUpdateSettings { s -> s.copy(wallpaperColorsEnabled = false) }
                                }
                            }
                        }
                        SectionHeader("ACCENT COLOR")
                        FlatCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                AccentColorWheelPicker(
                                    selectedColorHex = settings.accentColorHex,
                                    onColorSelected = { hex -> onUpdateSettings { it.copy(accentColorHex = hex, wallpaperColorsEnabled = false) } }
                                )
                            }
                        }
                        SectionHeader("PRESETS")
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            (BUILT_IN_THEME_PRESETS + customThemePresets).chunked(2).forEach { pair ->
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    pair.forEach { preset ->
                                        FlatCard(
                                            modifier = Modifier.weight(1f),
                                            onClick = { onApplyThemePreset(preset) }
                                        ) {
                                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Box(Modifier.size(16.dp).clip(CircleShape).background(Color(preset.accentHex)).border(1.dp, palette.outline, CircleShape))
                                                Spacer(Modifier.width(8.dp))
                                                Text(preset.name, style = MaterialTheme.typography.labelMedium, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = presetNameDraft,
                                    onValueChange = { presetNameDraft = it },
                                    label = { Text("Create my own preset") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.onSurface, unfocusedBorderColor = palette.outline, focusedTextColor = palette.onSurface, unfocusedTextColor = palette.onSurface)
                                )
                                MonoPillChip("Save", selected = true, onClick = {
                                    onSaveThemePreset(presetNameDraft)
                                    presetNameDraft = ""
                                })
                            }
                        }
                        CustomSliderCard("CORNER ROUNDNESS · ${settings.cornerRadiusDp}dp", settings.cornerRadiusDp.toFloat(), 4f..38f) {
                            onUpdateSettings { s -> s.copy(cornerRadiusDp = it.toInt()) }
                        }
                        CustomSliderCard("OUTLINE THICKNESS · ${String.format("%.1f", settings.outlineThicknessDp)}dp", settings.outlineThicknessDp, 0f..3f) {
                            onUpdateSettings { s -> s.copy(outlineThicknessDp = it) }
                        }
                        CustomSliderCard("WALLPAPER OVERLAY OPACITY · ${(settings.homeBgOpacity * 100).toInt()}%", settings.homeBgOpacity, 0f..1f) {
                            onUpdateSettings { s -> s.copy(homeBgOpacity = it) }
                        }
                        CustomSliderCard("DOT GRID OPACITY · ${(settings.dotGridOpacity * 100).toInt()}%", settings.dotGridOpacity, 0f..1f) {
                            onUpdateSettings { s -> s.copy(dotGridOpacity = it) }
                        }
                        CustomSliderCard("DOT GRID SPACING · ${settings.dotGridSpacingDp}dp", settings.dotGridSpacingDp.toFloat(), 12f..32f) {
                            onUpdateSettings { s -> s.copy(dotGridSpacingDp = it.toInt()) }
                        }
                        ResetSectionButton("THEME") { onResetSection("THEME") }
                    }

                    "ICONS" -> {
                        SectionHeader("ICON SHAPE", accentDot = true)
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconShapeStyle.entries.forEach { sh ->
                                MonoPillChip(sh.label, selected = settings.iconShape == sh, onClick = { onUpdateSettings { it.copy(iconShape = sh) } })
                            }
                        }
                        CustomSliderCard("ICON SIZE · ${settings.iconSizeDp}dp", settings.iconSizeDp.toFloat(), 36f..72f) {
                            onUpdateSettings { s -> s.copy(iconSizeDp = it.toInt()) }
                        }
                        CustomSliderCard("ICON FILL ZOOM · ${(settings.iconScale * 100).toInt()}%", settings.iconScale, 0.75f..1.35f) {
                            onUpdateSettings { s -> s.copy(iconScale = it) }
                        }
                        CustomSliderCard("ICON PADDING · ${settings.iconPaddingDp}dp", settings.iconPaddingDp.toFloat(), 0f..12f) {
                            onUpdateSettings { s -> s.copy(iconPaddingDp = it.toInt()) }
                        }
                        CustomSliderCard("MONO CONTRAST · ${String.format("%.2f", settings.iconContrast)}", settings.iconContrast, 0.8f..1.8f) {
                            onUpdateSettings { s -> s.copy(iconContrast = it) }
                        }
                        FlatCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CustomSwitchRow("Monochrome icons", "Toggle off for original icons", settings.monochromeIcons) {
                                    onUpdateSettings { s -> s.copy(monochromeIcons = it) }
                                }
                                CustomSwitchRow("Tinted icons", "Apply one tint color across all icons", settings.iconTintEnabled) {
                                    onUpdateSettings { s -> s.copy(iconTintEnabled = it) }
                                }
                                if (settings.iconTintEnabled) {
                                    Text("TINT COLOR", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                    AccentColorWheelPicker(
                                        selectedColorHex = settings.iconTintColorHex,
                                        onColorSelected = { hex -> onUpdateSettings { it.copy(iconTintColorHex = hex) } }
                                    )
                                    Text("TINT STRENGTH · ${(settings.iconTintStrength * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                    Slider(
                                        value = settings.iconTintStrength,
                                        onValueChange = { onUpdateSettings { s -> s.copy(iconTintStrength = it) } },
                                        valueRange = 0.1f..1f
                                    )
                                }
                                CustomSwitchRow("Icon outline ring", "Subtle border around monochrome icons", settings.iconBorderEnabled) {
                                    onUpdateSettings { s -> s.copy(iconBorderEnabled = it) }
                                }
                                CustomSwitchRow("Show home labels", "App & folder names under icons", settings.showLabelsOnHome) {
                                    onUpdateSettings { s -> s.copy(showLabelsOnHome = it) }
                                }
                                Text("LABEL SIZE · ${settings.labelSizeSp}sp", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Slider(value = settings.labelSizeSp.toFloat(), onValueChange = { onUpdateSettings { s -> s.copy(labelSizeSp = it.toInt()) } }, valueRange = 8f..16f)
                                Text("LABEL FONT", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FontChoice.entries.forEach { f ->
                                        MonoPillChip(f.label, selected = settings.labelFont == f, onClick = { onUpdateSettings { it.copy(labelFont = f) } }, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        SectionHeader("ICON PACKS")
                        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MonoPillChip(
                                label = "Default",
                                selected = settings.selectedIconPackPackage.isNullOrBlank(),
                                onClick = { onSelectIconPack(null) }
                            )
                            availableIconPacks.forEach { pack ->
                                MonoPillChip(
                                    label = pack.label.take(14),
                                    selected = settings.selectedIconPackPackage == pack.packageName,
                                    onClick = { onSelectIconPack(pack.packageName) }
                                )
                            }
                        }
                        if (availableIconPacks.isEmpty()) {
                            Text(
                                "Install any ADW/Nova/Lawnchair-compatible icon pack to pick it here.",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.muted
                            )
                        }
                        SectionHeader("NOTIFICATION BADGE")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DotBadgeStyle.entries.forEach { b ->
                                MonoPillChip(b.label, selected = settings.notificationBadgeStyle == b, onClick = { onUpdateSettings { it.copy(notificationBadgeStyle = b) } }, modifier = Modifier.weight(1f))
                            }
                        }
                        FlatCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp)) {
                                Text("BADGE COLOR", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Spacer(Modifier.height(8.dp))
                                AccentColorWheelPicker(
                                    selectedColorHex = settings.notificationBadgeColorHex ?: settings.accentColorHex,
                                    onColorSelected = { hex -> onUpdateSettings { it.copy(notificationBadgeColorHex = hex) } }
                                )
                            }
                        }
                        ResetSectionButton("ICONS") { onResetSection("ICONS") }
                    }

                    "FONTS" -> {
                        SectionHeader("TYPOGRAPHY", accentDot = true)
                        FlatCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("CLOCK FONT", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FontChoice.entries.forEach { f ->
                                        MonoPillChip(f.label, selected = settings.clockFont == f, onClick = { onUpdateSettings { it.copy(clockFont = f) } }, modifier = Modifier.weight(1f))
                                    }
                                }
                                Text("LABEL FONT", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FontChoice.entries.forEach { f ->
                                        MonoPillChip(f.label, selected = settings.labelFont == f, onClick = { onUpdateSettings { it.copy(labelFont = f) } }, modifier = Modifier.weight(1f))
                                    }
                                }
                                Text("WIDGET FONT", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FontChoice.entries.forEach { f ->
                                        MonoPillChip(f.label, selected = settings.widgetFont == f, onClick = { onUpdateSettings { it.copy(widgetFont = f) } }, modifier = Modifier.weight(1f))
                                    }
                                }
                                Text("FONT SIZE SCALE", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FontScaleChoice.entries.forEach { sc ->
                                        MonoPillChip(sc.label, selected = settings.fontScale == sc, onClick = { onUpdateSettings { it.copy(fontScale = sc) } }, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        ResetSectionButton("FONTS") { onResetSection("FONTS") }
                    }

                    "HOME" -> {
                        SectionHeader("GRID UP TO 8×8", accentDot = true)
                        CustomSliderCard("HOME COLUMNS · ${settings.gridColumns}", settings.gridColumns.toFloat(), 3f..8f) {
                            onUpdateSettings { s -> s.copy(gridColumns = it.toInt()) }
                        }
                        CustomSliderCard("HOME ROWS · ${settings.gridRows}", settings.gridRows.toFloat(), 4f..8f) {
                            onUpdateSettings { s -> s.copy(gridRows = it.toInt()) }
                        }
                        CustomSliderCard("DOCK APPS · ${settings.dockAppCount}", settings.dockAppCount.toFloat(), 3f..6f) {
                            onUpdateSettings { s -> s.copy(dockAppCount = it.toInt()) }
                        }
                        SectionHeader("DOCK & PAGES")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DockStyle.entries.forEach { ds ->
                                MonoPillChip(ds.label, selected = settings.dockStyle == ds, onClick = { onUpdateSettings { it.copy(dockStyle = ds) } }, modifier = Modifier.weight(1f))
                            }
                        }
                        Text("PAGE INDICATOR", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            PageIndicatorStyle.entries.forEach { pi ->
                                MonoPillChip(pi.label, selected = settings.pageIndicatorStyle == pi, onClick = { onUpdateSettings { it.copy(pageIndicatorStyle = pi) } }, modifier = Modifier.weight(1f))
                            }
                        }
                        Text("PAGE TRANSITION", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            PageTransitionStyle.entries.forEach { pt ->
                                MonoPillChip(pt.label, selected = settings.pageTransitionStyle == pt, onClick = { onUpdateSettings { it.copy(pageTransitionStyle = pt) } }, modifier = Modifier.weight(1f))
                            }
                        }
                        FlatCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("DEFAULT WIDGET BACKGROUND", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    WidgetBgStyle.entries.forEach { bg ->
                                        MonoPillChip(
                                            bg.label,
                                            selected = settings.widgetDefaultBgStyle == bg,
                                            onClick = {
                                                val alpha = when (bg) {
                                                    WidgetBgStyle.TRANSPARENT -> 0f
                                                    WidgetBgStyle.OUTLINE -> 0f
                                                    WidgetBgStyle.SOLID -> 0.92f
                                                }
                                                onUpdateSettings { it.copy(widgetDefaultBgStyle = bg, widgetTransparency = alpha) }
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Text("WIDGET OPACITY · ${(settings.widgetTransparency * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Slider(
                                    value = settings.widgetTransparency,
                                    onValueChange = { onUpdateSettings { s -> s.copy(widgetTransparency = it) } },
                                    valueRange = 0f..1f
                                )
                                CustomSwitchRow("Top Control Panel pull handle", "Pull or tap below status bar to open Launch Control Panel", settings.showPullHandle) { onUpdateSettings { s -> s.copy(showPullHandle = it) } }
                                CustomSwitchRow("Bottom gesture bar", "Swipe up drawer, down panel, left/right pages, double-tap lock", settings.showGesturePill) { onUpdateSettings { s -> s.copy(showGesturePill = it) } }
                                CustomSwitchRow("Lock layout", "Prevent accidental drags and edits", settings.lockLayout) { onUpdateSettings { s -> s.copy(lockLayout = it) } }
                                CustomSwitchRow("Hide status bar", "Immersive home screen top edge", settings.hideStatusBar) { onUpdateSettings { s -> s.copy(hideStatusBar = it) } }
                                CustomSwitchRow("Hide navigation bar", "Immersive bottom gesture bar", settings.hideNavBar) { onUpdateSettings { s -> s.copy(hideNavBar = it) } }
                            }
                        }
                        FlatCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = palette.outline,
                            onClick = { SystemControlHelper.openSystemPanel(context, "system_navigation") }
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text("SYSTEM NAVIGATION → GESTURES", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                                    Text(
                                        "Android restricts apps from switching navigation mode directly. Tap to open HyperOS / System Navigation settings and pick Gestures.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.muted
                                    )
                                }
                                Text("OPEN", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                            }
                        }
                        ResetSectionButton("HOME") { onResetSection("HOME") }
                    }

                    "DRAWER" -> {
                        SectionHeader("APP DRAWER", accentDot = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DrawerLayout.entries.forEach { l ->
                                MonoPillChip(l.name, selected = settings.drawerLayout == l, onClick = { onUpdateSettings { it.copy(drawerLayout = l) } }, modifier = Modifier.weight(1f))
                            }
                        }
                        CustomSliderCard("DRAWER COLUMNS · ${settings.drawerColumns}", settings.drawerColumns.toFloat(), 3f..8f) {
                            onUpdateSettings { s -> s.copy(drawerColumns = it.toInt()) }
                        }
                        Text("A–Z RAIL SIDE", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DrawerRailSide.entries.forEach { side ->
                                MonoPillChip(side.label, selected = settings.drawerRailSide == side, onClick = { onUpdateSettings { it.copy(drawerRailSide = side) } }, modifier = Modifier.weight(1f))
                            }
                        }
                        Text("BACKGROUND", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DrawerBackgroundStyle.entries.forEach { bg ->
                                MonoPillChip(bg.label, selected = settings.drawerBackgroundStyle == bg, onClick = { onUpdateSettings { it.copy(drawerBackgroundStyle = bg) } }, modifier = Modifier.weight(1f))
                            }
                        }
                        Text("SORT BY", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            DrawerSort.entries.forEach { st ->
                                MonoPillChip(if (st == DrawerSort.INSTALL_DATE) "Installed" else st.name, selected = settings.drawerSort == st, onClick = { onUpdateSettings { it.copy(drawerSort = st) } }, modifier = Modifier.weight(1f))
                            }
                        }
                        Text("SEARCH BAR POSITION", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            SearchBarPosition.entries.forEach { pos ->
                                MonoPillChip(pos.label, selected = settings.searchBarPosition == pos, onClick = { onUpdateSettings { it.copy(searchBarPosition = pos) } }, modifier = Modifier.weight(1f))
                            }
                        }
                        ResetSectionButton("DRAWER") { onResetSection("DRAWER") }
                    }

                    "GESTURES" -> {
                        SectionHeader("ASSIGNABLE GESTURES", accentDot = true)
                        CustomSliderCard("SENSITIVITY · ${(settings.gestureSensitivity * 100).toInt()}%", settings.gestureSensitivity, 0.15f..1.0f) {
                            onUpdateSettings { s -> s.copy(gestureSensitivity = it) }
                        }
                        GestureType.entries.forEach { g ->
                            val binding = gestureMap[g] ?: GestureBinding(GestureAction.NOTHING)
                            FlatCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(g.label.uppercase(), style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        GestureAction.entries.forEach { act ->
                                            MonoPillChip(
                                                label = if (act == GestureAction.APP && binding.action == GestureAction.APP) {
                                                    allApps.firstOrNull { it.key == binding.appKey }?.label?.take(8) ?: "App"
                                                } else act.label,
                                                selected = binding.action == act,
                                                useAccent = binding.action == act && act != GestureAction.NOTHING,
                                                onClick = {
                                                    if (act == GestureAction.APP) {
                                                        pickingAppForGesture = g
                                                    } else {
                                                        val next = gestureMap.toMutableMap()
                                                        next[g] = GestureBinding(act)
                                                        onUpdateSettings { s ->
                                                            val syncedSwipe = if (g == GestureType.SWIPE_DOWN) {
                                                                when (act) {
                                                                    GestureAction.CONTROL_PANEL -> com.example.data.SwipeDownAction.CONTROL_PANEL
                                                                    GestureAction.NOTIFICATION_SHADE -> com.example.data.SwipeDownAction.NOTIFICATION_SHADE
                                                                    GestureAction.NOTHING -> com.example.data.SwipeDownAction.NOTHING
                                                                    else -> s.swipeDownAction
                                                                }
                                                            } else s.swipeDownAction
                                                            s.copy(
                                                                swipeDownAction = syncedSwipe,
                                                                gestureMapJson = serializeGestureMap(next)
                                                            )
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        ResetSectionButton("GESTURES") { onResetSection("GESTURES") }
                    }

                    "PANEL" -> {
                        SectionHeader("CONTROL PANEL", accentDot = true)
                        FlatCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                CustomSwitchRow(
                                    title = "Split Notifications & Control Panel",
                                    subtitle = "Left swipe down opens Notifications, right opens Control Panel",
                                    checked = settings.panelSplitMode
                                ) {
                                    onUpdateSettings { s -> s.copy(panelSplitMode = it) }
                                }
                                CustomSwitchRow("Use accent red for active tiles", "Highlight active toggles in accent color", settings.panelActiveUseAccent) {
                                    onUpdateSettings { s -> s.copy(panelActiveUseAccent = it) }
                                }
                                CustomSwitchRow("Show Media card tile", "Include media player in Quick Settings", settings.panelShowMediaCard) {
                                    onUpdateSettings { s -> s.copy(panelShowMediaCard = it) }
                                }
                                Text("DEFAULT TILE SHAPE", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    TileShapeStyle.entries.forEach { sh ->
                                        MonoPillChip(sh.label, selected = settings.panelTileShape == sh, onClick = { onUpdateSettings { it.copy(panelTileShape = sh) } }, modifier = Modifier.weight(1f))
                                    }
                                }
                                Text("HAPTICS STRENGTH", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    HapticStrength.entries.forEach { hs ->
                                        MonoPillChip(hs.label, selected = settings.hapticStrength == hs, onClick = { onUpdateSettings { it.copy(hapticStrength = hs, hapticFeedback = hs != HapticStrength.OFF) } }, modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                        CustomSliderCard("TILE CORNER ROUNDNESS · ${settings.panelTileCornerDp}dp", settings.panelTileCornerDp.toFloat(), 8f..38f) {
                            onUpdateSettings { s -> s.copy(panelTileCornerDp = it.toInt()) }
                        }
                        CustomSliderCard("TILE SPACING · ${settings.panelTileSpacingDp}dp", settings.panelTileSpacingDp.toFloat(), 4f..20f) {
                            onUpdateSettings { s -> s.copy(panelTileSpacingDp = it.toInt()) }
                        }
                        ResetSectionButton("PANEL") { onResetSection("PANEL") }
                    }

                    "MOTION" -> {
                        SectionHeader("ANIMATIONS", accentDot = true)
                        CustomSliderCard("SPEED · ${String.format("%.1f", settings.animationSpeed)}×", settings.animationSpeed, 0.5f..2.0f) {
                            onUpdateSettings { s -> s.copy(animationSpeed = it) }
                        }
                        CustomSliderCard("BOUNCINESS · ${(settings.animationBounciness * 100).toInt()}%", settings.animationBounciness, 0f..1f) {
                            onUpdateSettings { s -> s.copy(animationBounciness = it) }
                        }
                        FlatCard(modifier = Modifier.fillMaxWidth()) {
                            Box(Modifier.padding(16.dp)) {
                                CustomSwitchRow("Reduce motion", "Disable jiggle & heavy spring bounces", settings.reduceMotion) {
                                    onUpdateSettings { s -> s.copy(reduceMotion = it) }
                                }
                            }
                        }
                        ResetSectionButton("ANIMATIONS") { onResetSection("ANIMATIONS") }
                    }

                    "WALLS" -> {
                        SectionHeader("WALLPAPER DEFAULTS", accentDot = true)
                        CustomSliderCard("DOT SPACING · ${settings.wallDotSpacing}px", settings.wallDotSpacing.toFloat(), 10f..48f) {
                            onUpdateSettings { s -> s.copy(wallDotSpacing = it.toInt()) }
                        }
                        CustomSliderCard("DOT SIZE · ${String.format("%.1f", settings.wallDotSize)}px", settings.wallDotSize, 1f..8f) {
                            onUpdateSettings { s -> s.copy(wallDotSize = it) }
                        }
                        CustomSliderCard("PHOTO HALFTONE STRENGTH · ${(settings.wallHalftoneStrength * 100).toInt()}%", settings.wallHalftoneStrength, 0.1f..1f) {
                            onUpdateSettings { s -> s.copy(wallHalftoneStrength = it) }
                        }
                        ResetSectionButton("WALLPAPER") { onResetSection("WALLPAPER") }
                    }

                    "PROFILES" -> {
                        SectionHeader("SAVE & SWITCH LAYOUT PROFILES", accentDot = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            listOf("Work", "Night", "Minimal").forEach { name ->
                                MonoPillChip(name, selected = false, onClick = { onSaveProfile(name) }, modifier = Modifier.weight(1f))
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = profileNameDraft,
                                onValueChange = { profileNameDraft = it },
                                label = { Text("Custom profile name") },
                                singleLine = true,
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = palette.onSurface, unfocusedBorderColor = palette.outline, focusedTextColor = palette.onSurface, unfocusedTextColor = palette.onSurface)
                            )
                            MonoPillChip("Save", selected = true, onClick = {
                                onSaveProfile(profileNameDraft)
                                profileNameDraft = ""
                            })
                        }
                        layoutProfiles.forEach { prof ->
                            FlatCard(modifier = Modifier.fillMaxWidth(), onClick = { onLoadProfile(prof) }) {
                                Row(Modifier.padding(14.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Save, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text(prof.name.uppercase(), style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                                    }
                                    IconButton(onClick = { onDeleteProfile(prof.name) }) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete profile", tint = palette.muted, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                        SectionHeader("WHOLE SETUP TRANSFER")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FlatCard(modifier = Modifier.weight(1f), onClick = { runCatching { exportAllLauncher.launch("launch-full-setup.json") } }) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    Icon(Icons.Outlined.Upload, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("EXPORT ALL", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                                }
                            }
                            FlatCard(modifier = Modifier.weight(1f), onClick = { runCatching { importAllLauncher.launch(arrayOf("application/json", "*/*")) } }) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("IMPORT ALL", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                                }
                            }
                        }
                        FlatCard(
                            modifier = Modifier.fillMaxWidth(),
                            borderColor = palette.accent,
                            onClick = onFullReset
                        ) {
                            Row(Modifier.padding(16.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                                Icon(Icons.Outlined.Restore, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("FULL RESET TO DEFAULTS", style = MaterialTheme.typography.labelLarge, color = palette.accent)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }

        // App Picker dialog when assigning a gesture to "Open App"
        pickingAppForGesture?.let { g ->
            BasicAlertDialog(onDismissRequest = { pickingAppForGesture = null }) {
                FlatCard(cornerRadius = 28.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp).height(420.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("PICK APP · ${g.label.uppercase()}", style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                        allApps.forEach { app ->
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                                    val next = gestureMap.toMutableMap()
                                    next[g] = GestureBinding(GestureAction.APP, app.key)
                                    onUpdateSettings { it.copy(gestureMapJson = serializeGestureMap(next)) }
                                    pickingAppForGesture = null
                                }.padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LaunchAppIcon(app.icon, app.label, 34.dp, settings.monochromeIcons)
                                Spacer(Modifier.width(10.dp))
                                Text(app.label, style = MaterialTheme.typography.bodyLarge, color = palette.onSurface, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomSliderCard(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val palette = LaunchTokens.palette
    FlatCard(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = palette.muted)
            Slider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onChange,
                valueRange = range,
                colors = SliderDefaults.colors(
                    thumbColor = palette.onSurface,
                    activeTrackColor = palette.onSurface,
                    inactiveTrackColor = palette.outline
                )
            )
        }
    }
}

@Composable
private fun CustomSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LaunchTokens.palette
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = palette.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onInverseSurface,
                checkedTrackColor = palette.inverseSurface,
                uncheckedThumbColor = palette.muted,
                uncheckedTrackColor = palette.elevated,
                uncheckedBorderColor = palette.outline
            )
        )
    }
}

@Composable
private fun ResetSectionButton(section: String, onClick: () -> Unit) {
    val palette = LaunchTokens.palette
    FlatCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(14.dp).fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Restore, contentDescription = null, tint = palette.muted, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("RESET $section", style = MaterialTheme.typography.labelMedium, color = palette.muted)
        }
    }
}
