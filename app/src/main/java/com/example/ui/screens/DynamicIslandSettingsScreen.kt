package com.example.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AppInfo
import com.example.LaunchServiceGuard
import com.example.data.DynamicIslandSettings
import com.example.data.IslandActivity
import com.example.data.IslandActivityType
import com.example.data.IslandSnapPosition
import com.example.data.PermissionKind
import com.example.services.DynamicIslandManager
import com.example.services.PermissionHelper
import com.example.ui.components.DotGridBackground
import com.example.ui.components.FrostedCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.NothingThinSlider
import com.example.ui.components.NothingToggleSwitch
import com.example.ui.components.SectionHeader
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.GeistFontFamily
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SignalRed

@Composable
fun DynamicIslandSettingsScreen(
    islandSettings: DynamicIslandSettings,
    allApps: List<AppInfo>,
    onUpdateIsland: ((DynamicIslandSettings) -> DynamicIslandSettings) -> Unit,
    onShowMessage: (String) -> Unit,
    onClose: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val islandState by DynamicIslandManager.state.collectAsStateWithLifecycle()
    var hasOverlay by remember { mutableStateOf(PermissionHelper.hasOverlayPermission(context)) }
    var appFilter by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        hasOverlay = PermissionHelper.hasOverlayPermission(context)
        onDispose { DynamicIslandManager.clearPreview() }
    }

    val filteredApps = remember(allApps, appFilter) {
        val q = appFilter.trim()
        if (q.isEmpty()) allApps.take(40)
        else allApps.filter {
            it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
        }.take(40)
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
                    text = "Dynamic Island",
                    fontFamily = GeistFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 28.sp,
                    color = palette.onSurface
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("close_dynamic_island_button")) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close", tint = palette.onSurface)
                }
            }

            // Live pure-black pill preview
            val previewAct = islandState.previewActivity
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(palette.frostedCard),
                contentAlignment = when (islandSettings.snapPosition) {
                    IslandSnapPosition.LEFT -> Alignment.TopStart
                    IslandSnapPosition.CENTER -> Alignment.TopCenter
                    IslandSnapPosition.RIGHT -> Alignment.TopEnd
                }
            ) {
                DynamicIslandPreviewPill(
                    activity = previewAct,
                    expanded = islandState.expanded,
                    settings = islandSettings,
                    accent = palette.accent,
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(top = (islandSettings.verticalOffsetDp.coerceIn(6, 28)).dp)
                        .clickable { DynamicIslandManager.toggleExpanded() }
                        .testTag("dynamic_island_preview_pill")
                )
            }

            // Overlay permission onboarding card
            if (!hasOverlay) {
                FrostedCard(
                    cornerRadius = 24.dp,
                    borderColor = palette.accent,
                    backgroundColor = palette.frostedSheet,
                    onClick = {
                        PermissionHelper.openPermissionSettings(context, PermissionKind.OVERLAY)
                        onShowMessage("Enable Display over other apps, then return")
                    },
                    modifier = Modifier.fillMaxWidth().testTag("overlay_permission_card")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Layers, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow overlay permission", fontFamily = GeistFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = palette.onSurface)
                            Text("Required to float the pill around your front camera over other apps. Touch-through when idle.", style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                        Text("ENABLE", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = palette.accent)
                    }
                }
            }

            // Master switch + Test button
            FrostedCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    IslandToggleRow(
                        title = "Enable Dynamic Island",
                        subtitle = if (hasOverlay) "Touch-through when idle · Poco F6 punch-hole" else "Grant overlay permission first",
                        checked = islandSettings.enabled && hasOverlay && LaunchServiceGuard.isDynamicIslandArmed(),
                        onCheckedChange = { want ->
                            hasOverlay = PermissionHelper.hasOverlayPermission(context)
                            if (want && !hasOverlay) {
                                LaunchServiceGuard.armDynamicIsland(false)
                                onShowMessage("Grant Display over other apps first")
                                PermissionHelper.openPermissionSettings(context, PermissionKind.OVERLAY)
                                onUpdateIsland { it.copy(enabled = false) }
                            } else {
                                LaunchServiceGuard.armDynamicIsland(want)
                                val next = islandSettings.copy(enabled = want)
                                onUpdateIsland { it.copy(enabled = want) }
                                DynamicIslandManager.applySettings(context, next)
                            }
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.accent,
                            onClick = {
                                val next = DynamicIslandManager.cyclePreview()
                                onShowMessage("Preview: ${next.type.label}")
                            },
                            modifier = Modifier.weight(1f).height(48.dp).testTag("test_dynamic_island_button")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.PlayArrow, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Test activity", fontFamily = GeistFontFamily, fontSize = 14.sp, color = Color.White)
                            }
                        }
                        if (previewAct != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = palette.elevated,
                                border = BorderStroke(1.dp, palette.outline),
                                onClick = { DynamicIslandManager.clearPreview() },
                                modifier = Modifier.height(48.dp).padding(horizontal = 2.dp)
                            ) {
                                Box(modifier = Modifier.padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
                                    Text("Stop", fontFamily = GeistFontFamily, fontSize = 14.sp, color = palette.onSurface)
                                }
                            }
                        }
                    }
                }
            }

            SectionHeader("POSITION & SIZE")
            FrostedCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("CAMERA ALIGNMENT", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, letterSpacing = 0.7.sp, color = palette.muted)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        IslandSnapPosition.entries.forEach { pos ->
                            MonoPillChip(
                                label = pos.label,
                                selected = islandSettings.snapPosition == pos,
                                onClick = { onUpdateIsland { it.copy(snapPosition = pos) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Text("WIDTH · ${islandSettings.pillWidthDp}dp", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = palette.muted)
                    NothingThinSlider(
                        value = islandSettings.pillWidthDp.toFloat(),
                        onValueChange = { v -> onUpdateIsland { it.copy(pillWidthDp = v.toInt()) } },
                        valueRange = 110f..260f
                    )
                    Text("HEIGHT · ${islandSettings.pillHeightDp}dp", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = palette.muted)
                    NothingThinSlider(
                        value = islandSettings.pillHeightDp.toFloat(),
                        onValueChange = { v -> onUpdateIsland { it.copy(pillHeightDp = v.toInt()) } },
                        valueRange = 28f..48f
                    )
                    Text("VERTICAL OFFSET · ${islandSettings.verticalOffsetDp}dp", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = palette.muted)
                    NothingThinSlider(
                        value = islandSettings.verticalOffsetDp.toFloat(),
                        onValueChange = { v -> onUpdateIsland { it.copy(verticalOffsetDp = v.toInt()) } },
                        valueRange = -8f..60f
                    )
                    Text("ANIMATION SPEED · ${String.format("%.1f", islandSettings.animationSpeed)}×", fontFamily = GeistMonoFontFamily, fontSize = 11.sp, color = palette.muted)
                    NothingThinSlider(
                        value = islandSettings.animationSpeed,
                        onValueChange = { v -> onUpdateIsland { it.copy(animationSpeed = v) } },
                        valueRange = 0.5f..2.0f
                    )
                    IslandToggleRow(
                        title = "Hide on full-screen video & games",
                        subtitle = "Automatically hides in landscape fullscreen",
                        checked = islandSettings.hideOnFullscreen,
                        onCheckedChange = { v -> onUpdateIsland { it.copy(hideOnFullscreen = v) } }
                    )
                }
            }

            SectionHeader("LIVE ACTIVITIES")
            FrostedCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    IslandToggleRow("Music", "Album art, dot equalizer & playback controls", islandSettings.showMusic) { v -> onUpdateIsland { it.copy(showMusic = v) } }
                    IslandToggleRow("Timer & stopwatch", "Dot-ring countdown & Doto digits", islandSettings.showTimer) { v -> onUpdateIsland { it.copy(showTimer = v) } }
                    IslandToggleRow("Incoming call", "Caller name with Answer / Decline", islandSettings.showCall) { v -> onUpdateIsland { it.copy(showCall = v) } }
                    IslandToggleRow("Charging", "Pop-up percentage when plugged in", islandSettings.showCharging) { v -> onUpdateIsland { it.copy(showCharging = v) } }
                    IslandToggleRow("Navigation (Maps)", "Next turn arrow & distance", islandSettings.showNavigation) { v -> onUpdateIsland { it.copy(showNavigation = v) } }
                    IslandToggleRow("Recording & voice note", "Red dot, REC & elapsed time", islandSettings.showRecording) { v -> onUpdateIsland { it.copy(showRecording = v) } }
                    IslandToggleRow("Notifications", "Compact sender pill from allowed apps", islandSettings.showNotifications) { v -> onUpdateIsland { it.copy(showNotifications = v) } }
                }
            }

            SectionHeader("NOTIFICATION ALLOW LIST")
            FrostedCard(cornerRadius = 26.dp, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (islandSettings.allowedNotificationPackages.isEmpty()) "All apps allowed (tap to restrict to specific apps)"
                        else "${islandSettings.allowedNotificationPackages.size} app(s) allowed",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted
                    )
                    OutlinedTextField(
                        value = appFilter,
                        onValueChange = { appFilter = it },
                        placeholder = { Text("Filter apps", fontFamily = GeistFontFamily) },
                        leadingIcon = { Icon(Icons.Outlined.Search, null, modifier = Modifier.size(18.dp)) },
                        singleLine = true,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth()
                    )
                    filteredApps.forEach { app ->
                        val checked = app.packageName in islandSettings.allowedNotificationPackages
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onUpdateIsland { cur ->
                                        val next = cur.allowedNotificationPackages.toMutableSet()
                                        if (checked) next.remove(app.packageName) else next.add(app.packageName)
                                        cur.copy(allowedNotificationPackages = next)
                                    }
                                }
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, fontFamily = GeistFontFamily, fontSize = 14.sp, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, fontFamily = GeistMonoFontFamily, fontSize = 10.sp, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            NothingToggleSwitch(checked = checked, onCheckedChange = {
                                onUpdateIsland { cur ->
                                    val next = cur.allowedNotificationPackages.toMutableSet()
                                    if (it) next.add(app.packageName) else next.remove(app.packageName)
                                    cur.copy(allowedNotificationPackages = next)
                                }
                            })
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun IslandToggleRow(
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
            Text(title, fontFamily = GeistFontFamily, fontSize = 15.sp, color = palette.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.muted)
        }
        NothingToggleSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DynamicIslandPreviewPill(
    activity: IslandActivity?,
    expanded: Boolean,
    settings: DynamicIslandSettings,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val w = when {
        activity == null -> 56.dp
        expanded -> 290.dp
        else -> settings.pillWidthDp.dp
    }
    val h = when {
        activity == null -> 28.dp
        expanded -> 96.dp
        else -> settings.pillHeightDp.dp
    }
    Box(
        modifier = modifier
            .animateContentSize(spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium))
            .width(w)
            .height(h)
            .clip(RoundedCornerShape(if (expanded) 28.dp else 50.dp))
            .background(Color.Black)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        if (activity == null) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF1F1F1F)))
        } else if (expanded) {
            Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(activity.title, fontFamily = GeistFontFamily, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1)
                    Text(activity.subtitle, fontFamily = GeistFontFamily, fontSize = 12.sp, color = Color.White.copy(alpha = 0.65f), maxLines = 1)
                }
                if (activity.type == IslandActivityType.CALL) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.weight(1f).height(28.dp).clip(CircleShape).background(SignalRed), contentAlignment = Alignment.Center) {
                            Text("Decline", fontFamily = GeistFontFamily, fontSize = 11.sp, color = Color.White)
                        }
                        Box(Modifier.weight(1f).height(28.dp).clip(CircleShape).background(Color(0xFF34C759)), contentAlignment = Alignment.Center) {
                            Text("Answer", fontFamily = GeistFontFamily, fontSize = 11.sp, color = Color.White)
                        }
                    }
                } else {
                    Text(
                        text = activity.elapsedText.ifEmpty { if (activity.batteryPct > 0) "${activity.batteryPct}%" else activity.type.label },
                        fontFamily = DotoFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                }
            }
        } else {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier.size(8.dp).clip(CircleShape).background(
                            if (activity.type == IslandActivityType.RECORDING || activity.type == IslandActivityType.CAPTURE) SignalRed else accent
                        )
                    )
                    Text(
                        text = if (activity.type == IslandActivityType.RECORDING || activity.type == IslandActivityType.CAPTURE) "REC" else activity.title,
                        fontFamily = if (activity.type == IslandActivityType.RECORDING) DotoFontFamily else GeistFontFamily,
                        fontSize = 11.sp,
                        color = if (activity.type == IslandActivityType.RECORDING) SignalRed else Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = activity.elapsedText.ifEmpty { if (activity.batteryPct > 0) "${activity.batteryPct}%" else activity.navArrow },
                    fontFamily = DotoFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (activity.type == IslandActivityType.CHARGING) Color(0xFF7BE382) else Color.White
                )
            }
        }
    }
}
