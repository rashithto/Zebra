package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.BatteryVisualStyle
import com.example.data.BuiltInWidgetType
import com.example.data.CalendarVisualStyle
import com.example.data.ClockVisualStyle
import com.example.data.DotShapeStyle
import com.example.data.FontChoice
import com.example.data.FontScaleChoice
import com.example.data.LauncherSettings
import com.example.data.MusicVisualStyle
import com.example.data.WidgetBgStyle
import com.example.data.WidgetEntity
import com.example.data.WidgetPreset
import com.example.data.WidgetStyleConfig
import com.example.ui.components.AccentColorWheelPicker
import com.example.ui.components.DotMatrixText
import com.example.ui.components.FlatCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.QUICK_ACCENT_SWATCHES
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceMonoFontFamily
import com.example.ui.theme.toFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetEditorSheet(
    widget: WidgetEntity,
    initialConfig: WidgetStyleConfig,
    settings: LauncherSettings,
    presets: List<WidgetPreset>,
    onUpdateConfig: (WidgetStyleConfig) -> Unit,
    onSetSize: (Int, Int) -> Unit,
    onDuplicate: () -> Unit,
    onRemove: () -> Unit,
    onResetDefault: () -> Unit,
    onSavePreset: (String, WidgetStyleConfig) -> Unit,
    onApplyPresetToAll: (WidgetPreset) -> Unit,
    onDismiss: () -> Unit,
    stackTypesCsv: String = "",
    onUpdateStackTypes: (String) -> Unit = {},
    onToggleStackAutoRotate: (Boolean) -> Unit = {},
    onToggleStackVertical: (Boolean) -> Unit = {}
) {
    val palette = LaunchTokens.palette
    var cfg by remember(widget.id, initialConfig) { mutableStateOf(initialConfig) }
    var showAccentWheel by remember { mutableStateOf(false) }
    var showPresetSave by remember { mutableStateOf(false) }
    var presetName by remember { mutableStateOf("") }
    var countdownDraft by remember(widget.id) { mutableStateOf(cfg.countdownTitle) }
    var contactsDraft by remember(widget.id) { mutableStateOf(cfg.quickContactsCsv) }

    fun push(transform: (WidgetStyleConfig) -> WidgetStyleConfig) {
        val next = transform(cfg)
        cfg = next
        onUpdateConfig(next)
    }

    val widgetType = remember(widget.builtInType) {
        runCatching { BuiltInWidgetType.valueOf(widget.builtInType ?: "") }.getOrNull()
    }
    val fgColor = cfg.fgColorHex?.let { Color(it) } ?: palette.onSurface
    val accentColor = cfg.accentColorHex?.let { Color(it) } ?: palette.accent
    val previewBg = when (cfg.bgStyle) {
        WidgetBgStyle.SOLID -> palette.card.copy(alpha = cfg.bgOpacity.coerceIn(0.15f, 1f))
        WidgetBgStyle.OUTLINE -> palette.card.copy(alpha = cfg.bgOpacity.coerceIn(0f, 1f))
        WidgetBgStyle.TRANSPARENT -> palette.card.copy(alpha = cfg.bgOpacity.coerceIn(0f, 0.85f))
    }
    val previewBorder = when (cfg.bgStyle) {
        WidgetBgStyle.SOLID -> palette.outline
        WidgetBgStyle.OUTLINE -> fgColor.copy(alpha = 0.55f)
        WidgetBgStyle.TRANSPARENT -> Color.Transparent
    }
    val previewOutlineDp = if (cfg.bgStyle == WidgetBgStyle.TRANSPARENT) 0.dp else cfg.outlineThicknessDp.dp

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.BottomCenter
        ) {
            FlatCard(
                cornerRadius = 30.dp,
                backgroundColor = palette.surface,
                borderColor = palette.outline,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 720.dp)
                    .padding(horizontal = 10.dp, vertical = 12.dp)
                    .clickable(enabled = false) {}
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = (widgetType?.label ?: "ANDROID WIDGET").uppercase(),
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = SpaceMonoFontFamily,
                                color = palette.onSurface
                            )
                            Text(
                                text = "${widget.colSpan}×${widget.rowSpan} · ${if (cfg.locked) "LOCKED" else "CUSTOMIZE"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (cfg.locked) palette.accent else palette.muted
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { push { it.copy(locked = !it.locked) } }) {
                                Icon(
                                    imageVector = if (cfg.locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                    contentDescription = if (cfg.locked) "Unlock position" else "Lock position",
                                    tint = if (cfg.locked) palette.accent else palette.muted
                                )
                            }
                            IconButton(onClick = { onDuplicate(); onDismiss() }) {
                                Icon(Icons.Outlined.ContentCopy, contentDescription = "Duplicate widget", tint = palette.onSurface)
                            }
                            IconButton(onClick = { onRemove(); onDismiss() }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove widget", tint = palette.accent)
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close editor", tint = palette.onSurface)
                            }
                        }
                    }

                    // Live preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp)
                            .height(94.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(palette.background)
                            .padding(10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        FlatCard(
                            cornerRadius = cfg.cornerRadiusDp.dp,
                            backgroundColor = previewBg,
                            borderColor = previewBorder,
                            outlineWidth = previewOutlineDp,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (cfg.fontChoice == FontChoice.DOT_MATRIX) {
                                        DotMatrixText(
                                            text = if (widgetType == BuiltInWidgetType.WEATHER) "24°" else "09:41",
                                            dotSize = cfg.dotSizeDp.coerceIn(2.5f, 5.2f).dp,
                                            dotGap = cfg.dotSpacingDp.coerceIn(0.8f, 2.6f).dp,
                                            charGap = 4.dp,
                                            color = fgColor,
                                            accentCharIndices = setOf(2),
                                            accentColor = accentColor,
                                            squareDots = cfg.dotShape == DotShapeStyle.SQUARE
                                        )
                                    } else {
                                        Text(
                                            text = if (widgetType == BuiltInWidgetType.WEATHER) "24°C" else "09:41",
                                            fontFamily = cfg.fontChoice.toFontFamily(),
                                            fontSize = (24f * cfg.fontScale.multiplier).sp,
                                            color = fgColor
                                        )
                                    }
                                    Text(
                                        text = (widgetType?.label ?: "PREVIEW").uppercase(),
                                        fontFamily = cfg.fontChoice.toFontFamily(),
                                        fontSize = (10f * cfg.fontScale.multiplier).sp,
                                        color = accentColor
                                    )
                                }
                                Text(
                                    text = "${widget.colSpan}×${widget.rowSpan}",
                                    fontFamily = SpaceMonoFontFamily,
                                    fontSize = 11.sp,
                                    color = palette.muted
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(color = palette.outline)

                    // Scrollable controls
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Size presets & steppers
                        SectionHeader("SIZE", accentDot = true)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(1 to 1, 2 to 2, 4 to 2, 4 to 4).forEach { (c, r) ->
                                MonoPillChip(
                                    label = "${c}×${r}",
                                    selected = widget.colSpan == c && widget.rowSpan == r,
                                    onClick = { onSetSize(c, r) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("W", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                IconButton(onClick = { onSetSize((widget.colSpan - 1).coerceAtLeast(1), widget.rowSpan) }) {
                                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease width", tint = palette.onSurface)
                                }
                                Text("${widget.colSpan}", fontFamily = SpaceMonoFontFamily, color = palette.onSurface)
                                IconButton(onClick = { onSetSize((widget.colSpan + 1).coerceAtMost(settings.gridColumns.coerceAtLeast(4)), widget.rowSpan) }) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Increase width", tint = palette.onSurface)
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("H", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                IconButton(onClick = { onSetSize(widget.colSpan, (widget.rowSpan - 1).coerceAtLeast(1)) }) {
                                    Icon(Icons.Outlined.Remove, contentDescription = "Decrease height", tint = palette.onSurface)
                                }
                                Text("${widget.rowSpan}", fontFamily = SpaceMonoFontFamily, color = palette.onSurface)
                                IconButton(onClick = { onSetSize(widget.colSpan, (widget.rowSpan + 1).coerceAtMost(4)) }) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Increase height", tint = palette.onSurface)
                                }
                            }
                        }

                        // Background & Font
                        SectionHeader("STYLE & FONT")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            WidgetBgStyle.entries.forEach { bg ->
                                MonoPillChip(
                                    label = bg.label,
                                    selected = cfg.bgStyle == bg,
                                    onClick = {
                                        val autoAlpha = when (bg) {
                                            WidgetBgStyle.TRANSPARENT -> 0f
                                            WidgetBgStyle.OUTLINE -> 0.1f
                                            WidgetBgStyle.SOLID -> 0.92f
                                        }
                                        push { it.copy(bgStyle = bg, bgOpacity = autoAlpha) }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Text("BACKGROUND OPACITY · ${(cfg.bgOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                        Slider(
                            value = cfg.bgOpacity.coerceIn(0f, 1f),
                            onValueChange = { v -> push { it.copy(bgOpacity = v) } },
                            valueRange = 0f..1f,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.onSurface,
                                activeTrackColor = palette.onSurface,
                                inactiveTrackColor = palette.outline
                            )
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FontChoice.entries.forEach { f ->
                                MonoPillChip(
                                    label = f.label,
                                    selected = cfg.fontChoice == f,
                                    onClick = { push { it.copy(fontChoice = f) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            FontScaleChoice.entries.forEach { fs ->
                                MonoPillChip(
                                    label = fs.label,
                                    selected = cfg.fontScale == fs,
                                    onClick = { push { it.copy(fontScale = fs) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Colors
                        Text("TEXT COLOR", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonoPillChip(
                                label = "Auto",
                                selected = cfg.fgColorHex == null,
                                onClick = { push { it.copy(fgColorHex = null) } }
                            )
                            QUICK_ACCENT_SWATCHES.forEach { hex ->
                                val selected = cfg.fgColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) palette.accent else palette.outline, CircleShape)
                                        .clickable { push { it.copy(fgColorHex = hex) } }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("ACCENT COLOR", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                            Text(
                                text = if (showAccentWheel) "HIDE WHEEL" else "COLOR WHEEL",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                modifier = Modifier.clickable { showAccentWheel = !showAccentWheel }
                            )
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MonoPillChip(
                                label = "Auto",
                                selected = cfg.accentColorHex == null,
                                onClick = { push { it.copy(accentColorHex = null) } }
                            )
                            QUICK_ACCENT_SWATCHES.forEach { hex ->
                                val selected = cfg.accentColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(if (selected) 2.5.dp else 1.dp, if (selected) palette.onSurface else palette.outline, CircleShape)
                                        .clickable { push { it.copy(accentColorHex = hex) } }
                                )
                            }
                        }
                        AnimatedVisibility(visible = showAccentWheel) {
                            AccentColorWheelPicker(
                                selectedColorHex = cfg.accentColorHex ?: palette.accent.toArgb().toLong() and 0xFFFFFFFFL,
                                onColorSelected = { hex -> push { it.copy(accentColorHex = hex) } }
                            )
                        }

                        // Shape & Dots
                        SectionHeader("SHAPE & DOT MATRIX")
                        SliderSetting("CORNER ROUNDNESS · ${cfg.cornerRadiusDp}dp", cfg.cornerRadiusDp.toFloat(), 4f..40f) {
                            push { c -> c.copy(cornerRadiusDp = it.toInt()) }
                        }
                        SliderSetting("OUTLINE · ${String.format("%.1f", cfg.outlineThicknessDp)}dp", cfg.outlineThicknessDp, 0f..3.5f) {
                            push { c -> c.copy(outlineThicknessDp = it) }
                        }
                        SliderSetting("DOT SIZE · ${String.format("%.1f", cfg.dotSizeDp)}dp", cfg.dotSizeDp, 2f..10f) {
                            push { c -> c.copy(dotSizeDp = it) }
                        }
                        SliderSetting("DOT SPACING · ${String.format("%.1f", cfg.dotSpacingDp)}dp", cfg.dotSpacingDp, 0.6f..4.5f) {
                            push { c -> c.copy(dotSpacingDp = it) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            DotShapeStyle.entries.forEach { ds ->
                                MonoPillChip(
                                    label = ds.label,
                                    selected = cfg.dotShape == ds,
                                    onClick = { push { it.copy(dotShape = ds) } },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Widget-specific options
                        when (widgetType) {
                            BuiltInWidgetType.CLOCK -> {
                                SectionHeader("CLOCK OPTIONS", accentDot = true)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    ClockVisualStyle.entries.forEach { st ->
                                        MonoPillChip(st.label, cfg.clockStyle == st, { push { it.copy(clockStyle = st) } }, Modifier.weight(1f))
                                    }
                                }
                                ToggleRow("24-hour clock", cfg.clockUse24h) { push { c -> c.copy(clockUse24h = it) } }
                                ToggleRow("Show seconds", cfg.clockShowSeconds) { push { c -> c.copy(clockShowSeconds = it) } }
                                ToggleRow("Show date", cfg.clockShowDate) { push { c -> c.copy(clockShowDate = it) } }
                                ToggleRow("Show weekday", cfg.clockShowWeekday) { push { c -> c.copy(clockShowWeekday = it) } }
                                ToggleRow("Show AM / PM", cfg.clockShowAmPm) { push { c -> c.copy(clockShowAmPm = it) } }
                                Text("DUAL TIME ZONE", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    listOf("" to "Off", "UTC" to "UTC", "America/New_York" to "NYC", "Europe/London" to "LON", "Asia/Tokyo" to "TYO", "Asia/Kolkata" to "BLR").forEach { (tz, label) ->
                                        MonoPillChip(label, cfg.clockDualZone == tz, { push { it.copy(clockDualZone = tz) } })
                                    }
                                }
                            }
                            BuiltInWidgetType.WEATHER -> {
                                SectionHeader("WEATHER OPTIONS", accentDot = true)
                                ToggleRow("Use Fahrenheit (°F)", cfg.weatherUseFahrenheit) { push { c -> c.copy(weatherUseFahrenheit = it) } }
                                ToggleRow("Auto location", cfg.weatherAutoLocation) { push { c -> c.copy(weatherAutoLocation = it) } }
                                ToggleRow("Show feels-like", cfg.weatherShowFeelsLike) { push { c -> c.copy(weatherShowFeelsLike = it) } }
                                ToggleRow("Show humidity", cfg.weatherShowHumidity) { push { c -> c.copy(weatherShowHumidity = it) } }
                                ToggleRow("Show wind", cfg.weatherShowWind) { push { c -> c.copy(weatherShowWind = it) } }
                                ToggleRow("Show 5-day forecast", cfg.weatherShowForecast) { push { c -> c.copy(weatherShowForecast = it) } }
                                Text("REFRESH INTERVAL", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf(15, 30, 60, 120).forEach { mins ->
                                        MonoPillChip("${mins}m", cfg.weatherRefreshMins == mins, { push { it.copy(weatherRefreshMins = mins) } }, Modifier.weight(1f))
                                    }
                                }
                            }
                            BuiltInWidgetType.BATTERY -> {
                                SectionHeader("BATTERY OPTIONS", accentDot = true)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    BatteryVisualStyle.entries.forEach { st ->
                                        MonoPillChip(st.label, cfg.batteryStyle == st, { push { it.copy(batteryStyle = st) } }, Modifier.weight(1f))
                                    }
                                }
                                ToggleRow("Show charging estimate", cfg.batteryShowEstimate) { push { c -> c.copy(batteryShowEstimate = it) } }
                                ToggleRow("Show connected BT devices", cfg.batteryShowBluetooth) { push { c -> c.copy(batteryShowBluetooth = it) } }
                            }
                            BuiltInWidgetType.CALENDAR -> {
                                SectionHeader("CALENDAR OPTIONS", accentDot = true)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    CalendarVisualStyle.entries.forEach { st ->
                                        MonoPillChip(st.label, cfg.calendarStyle == st, { push { it.copy(calendarStyle = st) } }, Modifier.weight(1f))
                                    }
                                }
                                ToggleRow("Start week on Monday", cfg.calendarStartMonday) { push { c -> c.copy(calendarStartMonday = it) } }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    listOf("ALL", "WORK", "PERSONAL").forEach { f ->
                                        MonoPillChip(f, cfg.calendarFilter == f, { push { it.copy(calendarFilter = f) } }, Modifier.weight(1f))
                                    }
                                }
                            }
                            BuiltInWidgetType.TODO -> {
                                SectionHeader("TO-DO OPTIONS", accentDot = true)
                                ToggleRow("Strikethrough completed", cfg.todoStrikethrough) { push { c -> c.copy(todoStrikethrough = it) } }
                                ToggleRow("Show count badge", cfg.todoShowCountBadge) { push { c -> c.copy(todoShowCountBadge = it) } }
                            }
                            BuiltInWidgetType.NOTES -> {
                                SectionHeader("NOTES OPTIONS", accentDot = true)
                                Text("PINNED NOTE SLOT", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    (0..3).forEach { slot ->
                                        MonoPillChip("Note ${slot + 1}", cfg.noteIndex == slot, { push { it.copy(noteIndex = slot) } }, Modifier.weight(1f))
                                    }
                                }
                                Text("NOTE TEXT COLOR", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    MonoPillChip("Auto", cfg.noteTextColorHex == null, { push { it.copy(noteTextColorHex = null) } })
                                    QUICK_ACCENT_SWATCHES.forEach { hex ->
                                        Box(
                                            modifier = Modifier
                                                .size(32.dp)
                                                .clip(CircleShape)
                                                .background(Color(hex))
                                                .border(if (cfg.noteTextColorHex == hex) 2.5.dp else 1.dp, palette.outline, CircleShape)
                                                .clickable { push { it.copy(noteTextColorHex = hex) } }
                                        )
                                    }
                                }
                            }
                            BuiltInWidgetType.MUSIC -> {
                                SectionHeader("MEDIA OPTIONS", accentDot = true)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    MusicVisualStyle.entries.forEach { st ->
                                        MonoPillChip(st.label, cfg.musicStyle == st, { push { it.copy(musicStyle = st) } }, Modifier.weight(1f))
                                    }
                                }
                            }
                            BuiltInWidgetType.COUNTDOWN -> {
                                SectionHeader("COUNTDOWN OPTIONS", accentDot = true)
                                OutlinedTextField(
                                    value = countdownDraft,
                                    onValueChange = {
                                        countdownDraft = it
                                        push { c -> c.copy(countdownTitle = it) }
                                    },
                                    label = { Text("Event title") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.onSurface,
                                        unfocusedBorderColor = palette.outline,
                                        focusedTextColor = palette.onSurface,
                                        unfocusedTextColor = palette.onSurface
                                    )
                                )
                                Text("TARGET DATE", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                                    listOf(7 to "+7d", 14 to "+14d", 30 to "+30d", 90 to "+90d", 365 to "+1y").forEach { (days, lbl) ->
                                        MonoPillChip(
                                            label = lbl,
                                            selected = false,
                                            onClick = { push { it.copy(countdownTargetMillis = System.currentTimeMillis() + days.toLong() * 86_400_000L) } }
                                        )
                                    }
                                }
                            }
                            BuiltInWidgetType.CONTACTS -> {
                                SectionHeader("QUICK CONTACTS", accentDot = true)
                                Text("Format: Name:Phone, Name:Phone (max 4). Leave empty to auto-load contacts.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                                OutlinedTextField(
                                    value = contactsDraft,
                                    onValueChange = {
                                        contactsDraft = it
                                        push { c -> c.copy(quickContactsCsv = it) }
                                    },
                                    label = { Text("Favorites CSV") },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.onSurface,
                                        unfocusedBorderColor = palette.outline,
                                        focusedTextColor = palette.onSurface,
                                        unfocusedTextColor = palette.onSurface
                                    )
                                )
                            }
                            else -> Unit
                        }

                        // Presets
                        SectionHeader("PRESETS")
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                onClick = { showPresetSave = !showPresetSave },
                                shape = RoundedCornerShape(50),
                                color = palette.elevated,
                                border = BorderStroke(1.dp, palette.outline),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Save, contentDescription = null, tint = palette.onSurface, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("SAVE PRESET", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                                }
                            }
                            Surface(
                                onClick = { onResetDefault(); onDismiss() },
                                shape = RoundedCornerShape(50),
                                color = palette.elevated,
                                border = BorderStroke(1.dp, palette.outline),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.RestartAlt, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("RESET", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                                }
                            }
                        }

                        AnimatedVisibility(visible = showPresetSave) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = presetName,
                                    onValueChange = { presetName = it },
                                    label = { Text("Preset name") },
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
                                    useAccent = true,
                                    onClick = {
                                        if (presetName.isNotBlank()) {
                                            onSavePreset(presetName, cfg)
                                            presetName = ""
                                            showPresetSave = false
                                        }
                                    }
                                )
                            }
                        }

                        if (presets.isNotEmpty()) {
                            Text("TAP TO APPLY TO ALL WIDGETS", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            ) {
                                presets.forEach { preset ->
                                    MonoPillChip(
                                        label = preset.name,
                                        selected = false,
                                        onClick = { onApplyPresetToAll(preset) }
                                    )
                                }
                            }
                        }

                        if (widget.isBuiltIn) {
                            val currentStack = remember(stackTypesCsv, widget.builtInType) {
                                stackTypesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() && it != widget.builtInType }.distinct().take(4)
                            }
                            val addableTypes = remember(currentStack, widget.builtInType) {
                                BuiltInWidgetType.entries.filter { it.name != widget.builtInType && it.name !in currentStack }
                            }
                            SectionHeader("Widget Stack (${currentStack.size + 1}/5)")
                            if (currentStack.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    currentStack.forEach { typeName ->
                                        val label = runCatching { BuiltInWidgetType.valueOf(typeName).label }.getOrDefault(typeName)
                                        MonoPillChip(
                                            label = "✕ $label",
                                            selected = true,
                                            onClick = {
                                                val next = currentStack.filterNot { it == typeName }
                                                onUpdateStackTypes(next.joinToString(","))
                                            }
                                        )
                                    }
                                }
                                ToggleRow(
                                    label = "Auto-rotate stack (every 6s)",
                                    checked = settings.stackAutoRotateEnabled,
                                    onCheckedChange = onToggleStackAutoRotate
                                )
                                ToggleRow(
                                    label = "Vertical swipe inside stack",
                                    checked = settings.stackVerticalSwipeEnabled,
                                    onCheckedChange = onToggleStackVertical
                                )
                            } else {
                                Text("Add up to 4 more widgets to swipe between in this slot.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                            }
                            if (currentStack.size < 4) {
                                Text("ADD TO STACK", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    addableTypes.forEach { type ->
                                        MonoPillChip(
                                            label = "+ ${type.label}",
                                            selected = false,
                                            onClick = {
                                                val next = (currentStack + type.name).distinct().take(4)
                                                onUpdateStackTypes(next.joinToString(","))
                                            }
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LaunchTokens.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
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
private fun SliderSetting(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val palette = LaunchTokens.palette
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.muted)
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = palette.onSurface,
                activeTrackColor = palette.onSurface,
                inactiveTrackColor = palette.outline
            )
        )
    }
}
