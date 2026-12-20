package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LauncherSettings
import com.example.data.PermissionKind
import com.example.services.CalendarHelper
import com.example.services.PermissionHelper
import com.example.ui.components.DotGridBackground
import com.example.ui.components.FlatCard
import com.example.ui.components.MonoPillChip
import com.example.ui.components.SectionHeader
import com.example.ui.components.styledSurface
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceMonoFontFamily

private data class PrivacyPermissionRow(
    val title: String,
    val granted: Boolean,
    val whatItUses: String,
    val withoutIt: String,
    val kind: PermissionKind
)

private data class InternetFeatureRow(
    val title: String,
    val active: Boolean,
    val detail: String
)

/**
 * Dedicated Privacy page listing all optional permissions, graceful limits without them,
 * and every feature that uses the internet.
 */
@Composable
fun PrivacyPageScreen(
    settings: LauncherSettings,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    var showA11yDisclosure by remember { mutableStateOf(false) }
    var resumeTick by remember { mutableStateOf(0) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionRows = remember(settings, resumeTick) {
        listOf(
            PrivacyPermissionRow(
                "Calendar (optional)",
                CalendarHelper.hasReadCalendar(context),
                "Reads today's and tomorrow's events on-device for the Calendar widget, Feed, and Dock panel.",
                "Calendar cards show a prompt instead of events.",
                PermissionKind.CALENDAR
            ),
            PrivacyPermissionRow(
                "Microphone (optional)",
                PermissionHelper.hasMicrophone(context),
                "Records local voice notes in the Voice widget and Capture.",
                "Voice recording stays disabled; all other widgets work.",
                PermissionKind.MICROPHONE
            ),
            PrivacyPermissionRow(
                "Approximate Location (optional)",
                PermissionHelper.hasLocation(context),
                "Used for automatic local weather via Open-Meteo.",
                "You can set a weather city manually.",
                PermissionKind.LOCATION
            ),
            PrivacyPermissionRow(
                "Usage Access (optional)",
                PermissionHelper.hasUsageAccess(context),
                "Powers screen time stats, app timers, and usage sorting strictly on-device.",
                "Drawer sorts alphabetically; timers and screen time show a prompt.",
                PermissionKind.USAGE_ACCESS
            ),
            PrivacyPermissionRow(
                "Notification Access (optional)",
                PermissionHelper.hasNotificationAccess(context),
                "Powers unread badges, live music mini player, and notifications panel.",
                "Media controls and unread dots stay hidden.",
                PermissionKind.NOTIFICATION_ACCESS
            ),
            PrivacyPermissionRow(
                "Accessibility (optional)",
                PermissionHelper.hasAccessibility(context),
                "Used only for lock screen, notification panel, quick settings, and your explicit tile toggle action.",
                "Launch stays completely usable without it.",
                PermissionKind.ACCESSIBILITY
            )
        )
    }

    val internetFeatures = remember(settings) {
        listOf(
            InternetFeatureRow("Weather (Open-Meteo)", true, "Fetches forecast for your chosen city or optional approximate location. Zero API key."),
            InternetFeatureRow("Online Search Shortcuts", settings.searchShortcutsEnabled, "Opens web/YouTube/Wikipedia queries only when you tap a search action."),
            InternetFeatureRow("Online App Category Lookup", settings.onlineCategoryLookupEnabled, "Optional (OFF by default). Looks up public store category metadata and caches it locally."),
            InternetFeatureRow("Online Album Artwork", settings.onlineAlbumArtEnabled, "Optional (OFF by default). Fetches song artwork from iTunes Search when local media art is missing.")
        )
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        DotGridBackground(modifier = Modifier.fillMaxSize())
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.Lock, null, tint = palette.accent)
                        Text("PRIVACY", style = MaterialTheme.typography.headlineMedium, fontFamily = SpaceMonoFontFamily, color = palette.onSurface)
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Outlined.Close, "Close Privacy", tint = palette.onSurface)
                    }
                }
            }
            item {
                Text(
                    "All permissions in Launch are optional. Data stays on your device unless you enable an internet feature below.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.muted
                )
            }
            item { SectionHeader("OPTIONAL PERMISSIONS", accentDot = true) }
            items(permissionRows) { row ->
                FlatCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(row.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = palette.onSurface, modifier = Modifier.weight(1f))
                            MonoPillChip(
                                label = if (row.granted) "Granted" else "Open",
                                selected = row.granted,
                                useAccent = !row.granted,
                                onClick = {
                                    if (row.kind == PermissionKind.ACCESSIBILITY && !row.granted) {
                                        showA11yDisclosure = true
                                    } else {
                                        PermissionHelper.openPermissionSettings(context, row.kind)
                                    }
                                }
                            )
                        }
                        Text(row.whatItUses, style = MaterialTheme.typography.bodySmall, color = palette.onSurface.copy(alpha = 0.85f))
                        Text("Without it: ${row.withoutIt}", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                    }
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                SectionHeader("FEATURES USING INTERNET", accentDot = true)
            }
            items(internetFeatures) { net ->
                FlatCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Outlined.Public, null, tint = if (net.active) palette.accent else palette.muted)
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("${net.title} · ${if (net.active) "ON" else "OFF"}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = palette.onSurface)
                            Text(net.detail, style = MaterialTheme.typography.bodySmall, color = palette.muted)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/**
 * Separate in-app Accessibility explanation dialog shown before opening system Accessibility Settings.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessibilityExplanationDialog(
    onProceed: () -> Unit,
    onCancel: () -> Unit
) {
    val palette = LaunchTokens.palette
    BasicAlertDialog(onDismissRequest = onCancel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .styledSurface(cornerRadiusDp = 28)
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Accessibility service disclosure", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.onSurface)
            Text(
                "Launch uses Android's Accessibility service ONLY when you ask it to:\n" +
                    "• Lock the screen\n" +
                    "• Open the notification panel\n" +
                    "• Open quick settings\n" +
                    "• Run your explicit Direct Toggle tile action",
                style = MaterialTheme.typography.bodySmall,
                color = palette.onSurface
            )
            Text(
                "Launch never reads, stores, or sends screen content except momentarily during a tile toggle you tap. The launcher stays fully usable without Accessibility.",
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                    Text("Not now")
                }
                Button(onClick = onProceed, modifier = Modifier.weight(1f)) {
                    Text("Open Settings")
                }
            }
        }
    }
}
