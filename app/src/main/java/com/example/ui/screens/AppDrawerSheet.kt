package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppInfo
import com.example.data.ContactResult
import com.example.data.DrawerBackgroundStyle
import com.example.data.DrawerLayout
import com.example.data.DrawerRailSide
import com.example.data.DrawerSort
import com.example.data.LauncherSettings
import com.example.data.SearchBarPosition
import com.example.services.PermissionHelper
import com.example.services.SystemControlHelper
import com.example.ui.components.DotGridBackground
import com.example.ui.components.DotMatrixText
import com.example.ui.components.FlatCard
import com.example.ui.components.LaunchAppIcon
import com.example.ui.components.MonoPillChip
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.GeistFontFamily
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.SpaceMonoFontFamily
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.launch

private val ALPHABET = (listOf("#") + ('A'..'Z').map { it.toString() })

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppDrawerSheet(
    allApps: List<AppInfo>,
    hiddenAppKeys: Set<String>,
    settings: LauncherSettings,
    notificationCounts: Map<String, Int>,
    iconOverrides: Map<String, String>,
    searchQuery: String,
    contactResults: List<ContactResult>,
    mathResult: String?,
    showHiddenMode: Boolean,
    hiddenVaultUnlocked: Boolean,
    onSearchChange: (String) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onStartDragApp: (AppInfo, Offset) -> Unit = { _, _ -> },
    onToggleLayout: (DrawerLayout) -> Unit,
    onToggleSort: (DrawerSort) -> Unit,
    onRequestHiddenUnlock: () -> Unit,
    onExitHiddenMode: () -> Unit,
    onOpenHiddenManage: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var hasContactsPerm by remember { mutableStateOf(PermissionHelper.hasContacts(context)) }
    val contactsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPerm = granted
        if (granted && searchQuery.isNotBlank()) onSearchChange(searchQuery)
    }

    // Receive pre-filtered & pre-sorted list directly from ViewModel (computed on Dispatchers.Default)
    val filteredApps = allApps

    val letterIndexMap = remember(filteredApps) {
        val map = mutableMapOf<String, Int>()
        filteredApps.forEachIndexed { idx, app ->
            map.putIfAbsent(app.indexLetter, idx)
        }
        map
    }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    var activeScrubLetter by remember { mutableStateOf<String?>(null) }
    var railHeightPx by remember { mutableStateOf(1) }

    val drawerBg = if (settings.performanceMode || settings.drawerBackgroundStyle == DrawerBackgroundStyle.SOLID) {
        palette.background
    } else when (settings.drawerBackgroundStyle) {
        DrawerBackgroundStyle.SOLID -> palette.background
        DrawerBackgroundStyle.BLUR -> palette.background.copy(alpha = 0.96f)
        DrawerBackgroundStyle.TRANSPARENT -> palette.background.copy(alpha = 0.92f)
    }
    val badgeColor = remember(settings.notificationBadgeColorHex, palette.badgeDefault) {
        settings.notificationBadgeColorHex?.let { androidx.compose.ui.graphics.Color(it) } ?: palette.badgeDefault
    }
    val searchAtBottom = settings.searchBarPosition == SearchBarPosition.BOTTOM
    val railOnLeft = settings.drawerRailSide == DrawerRailSide.LEFT

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(drawerBg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
    ) {
        if (settings.drawerBackgroundStyle == DrawerBackgroundStyle.SOLID) {
            DotGridBackground(
                modifier = Modifier.fillMaxSize(),
                dotColor = palette.dotSubtle.copy(alpha = settings.dotGridOpacity.coerceIn(0f, 1f)),
                spacing = settings.dotGridSpacingDp.coerceIn(10, 40).dp
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Top bar: drawer title, hidden apps vault trigger, close
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (showHiddenMode) palette.accent else palette.onSurface)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (showHiddenMode) "HIDDEN VAULT" else "ALL APPS",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (showHiddenMode) palette.accent else palette.onSurface
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${filteredApps.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.muted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showHiddenMode) {
                        MonoPillChip(
                            label = "Manage",
                            selected = false,
                            onClick = onOpenHiddenManage
                        )
                        IconButton(onClick = onExitHiddenMode) {
                            Icon(Icons.Outlined.Visibility, contentDescription = "Back to all apps", tint = palette.onSurface)
                        }
                    } else {
                        IconButton(
                            onClick = {
                                if (settings.hiddenAppsLocked && !hiddenVaultUnlocked) {
                                    onRequestHiddenUnlock()
                                } else {
                                    onRequestHiddenUnlock()
                                }
                            },
                            modifier = Modifier.testTag("hidden_vault_button")
                        ) {
                            Icon(
                                imageVector = if (settings.hiddenAppsLocked) Icons.Outlined.Lock else Icons.Outlined.VisibilityOff,
                                contentDescription = "Hidden apps",
                                tint = if (hiddenAppKeys.isNotEmpty()) palette.onSurface else palette.muted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_drawer_button")
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close drawer", tint = palette.onSurface)
                    }
                }
            }

            // Unified Search bar (apps, contacts, calculator, web) — shown at top unless configured bottom
            if (!searchAtBottom) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.card,
                    border = BorderStroke(1.dp, if (searchQuery.isNotEmpty()) palette.onSurface else palette.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(52.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search",
                            tint = palette.muted,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search apps, contacts, 24*7, web",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.muted
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontSize = 15.sp,
                                    color = palette.onSurface
                                ),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("drawer_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = palette.muted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Controls strip: Grid/List toggle + Sort by Name/Usage/Date
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MonoPillChip(
                        label = "Name",
                        selected = settings.drawerSort == DrawerSort.NAME,
                        onClick = { onToggleSort(DrawerSort.NAME) },
                        modifier = Modifier.testTag("sort_name_chip")
                    )
                    MonoPillChip(
                        label = "Usage",
                        selected = settings.drawerSort == DrawerSort.USAGE,
                        onClick = { onToggleSort(DrawerSort.USAGE) },
                        modifier = Modifier.testTag("sort_usage_chip")
                    )
                    MonoPillChip(
                        label = "New",
                        selected = settings.drawerSort == DrawerSort.INSTALL_DATE,
                        onClick = { onToggleSort(DrawerSort.INSTALL_DATE) },
                        modifier = Modifier.testTag("sort_date_chip")
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.card)
                        .border(1.dp, palette.outline, RoundedCornerShape(50))
                ) {
                    IconButton(
                        onClick = { onToggleLayout(DrawerLayout.GRID) },
                        modifier = Modifier.testTag("drawer_grid_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.GridView,
                            contentDescription = "Grid view",
                            tint = if (settings.drawerLayout == DrawerLayout.GRID) palette.onSurface else palette.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = { onToggleLayout(DrawerLayout.LIST) },
                        modifier = Modifier.testTag("drawer_list_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.List,
                            contentDescription = "List view",
                            tint = if (settings.drawerLayout == DrawerLayout.LIST) palette.onSurface else palette.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Live Calculator result card
            AnimatedVisibility(visible = mathResult != null) {
                if (mathResult != null) {
                    FlatCard(
                        cornerRadius = 22.dp,
                        borderColor = palette.onSurface,
                        backgroundColor = palette.card,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.Calculate, contentDescription = "Calculator", tint = palette.accent, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(searchQuery, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                            }
                            Text(
                                text = "= $mathResult",
                                fontFamily = SpaceMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp,
                                color = palette.onSurface
                            )
                        }
                    }
                }
            }

            // Contacts search results (or compact permission prompt when typing)
            AnimatedVisibility(visible = searchQuery.trim().length >= 2 && (contactResults.isNotEmpty() || !hasContactsPerm)) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    if (!hasContactsPerm) {
                        FlatCard(
                            cornerRadius = 18.dp,
                            onClick = { runCatching { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) } },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.Person, contentDescription = null, tint = palette.muted, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    "Allow Contacts permission to search people",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.muted,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("ALLOW", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                            }
                        }
                    } else if (contactResults.isNotEmpty()) {
                        FlatCard(cornerRadius = 20.dp, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                                contactResults.forEach { contact ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clickable { SystemControlHelper.dialContact(context, contact.phoneNumber) }
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Outlined.Person, contentDescription = null, tint = palette.muted, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(contact.displayName, style = MaterialTheme.typography.bodyMedium, color = palette.onSurface, maxLines = 1)
                                            Text(contact.phoneNumber, style = MaterialTheme.typography.labelSmall, color = palette.muted, maxLines = 1)
                                        }
                                        Icon(Icons.Outlined.Phone, contentDescription = "Call ${contact.displayName}", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Apps List/Grid + A–Z Fast-scroll rail
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                if (filteredApps.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (showHiddenMode) "NO HIDDEN APPS" else "NO MATCHES",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.muted
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (showHiddenMode) "Long-press any app and choose Hide App to lock it here."
                            else "Try searching the web below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.muted,
                            textAlign = TextAlign.Center
                        )
                        if (searchQuery.isNotBlank() && !showHiddenMode) {
                            Spacer(Modifier.height(16.dp))
                            MonoPillChip(
                                label = "Search web: $searchQuery",
                                selected = true,
                                onClick = { SystemControlHelper.openWebSearch(context, searchQuery) }
                            )
                        }
                    }
                } else if (settings.drawerLayout == DrawerLayout.GRID) {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(settings.drawerColumns.coerceIn(3, 6)),
                        contentPadding = PaddingValues(
                            start = if (railOnLeft) 34.dp else 16.dp,
                            end = if (railOnLeft) 16.dp else 34.dp,
                            top = 6.dp,
                            bottom = 24.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize().testTag("drawer_grid")
                    ) {
                        items(
                            items = filteredApps,
                            key = { it.key },
                            contentType = { "app_grid" }
                        ) { app ->
                            var itemRootPos by remember { mutableStateOf(Offset.Zero) }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .onGloballyPositioned { itemRootPos = it.positionInRoot() }
                                    .height(if (settings.iconSizeDp >= 56) 92.dp else 84.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .pointerInput(app.key, settings.hapticFeedback) {
                                        val touchSlop = viewConfiguration.touchSlop
                                        val longPressMs = viewConfiguration.longPressTimeoutMillis
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            var movedBeforeLp = false
                                            var released = false
                                            val lpReached = withTimeoutOrNull(longPressMs) {
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                                                    if (!ch.pressed) {
                                                        released = true
                                                        return@withTimeoutOrNull false
                                                    }
                                                    if ((ch.position - down.position).getDistance() > touchSlop) {
                                                        movedBeforeLp = true
                                                        return@withTimeoutOrNull false
                                                    }
                                                }
                                                false
                                            } == null
                                            if (released && !movedBeforeLp) {
                                                onLaunchApp(app)
                                            } else if (lpReached) {
                                                if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!ch.pressed) {
                                                        onLongPressApp(app)
                                                        break
                                                    }
                                                    if ((ch.position - down.position).getDistance() > touchSlop) {
                                                        ch.consume()
                                                        onStartDragApp(app, itemRootPos + ch.position)
                                                        break
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    .padding(vertical = 4.dp)
                            ) {
                                LaunchAppIcon(
                                    bitmap = app.icon,
                                    label = app.label,
                                    size = settings.iconSizeDp.coerceIn(44, 62).dp,
                                    monochrome = settings.monochromeIcons,
                                    monochromeGlyph = app.monochromeGlyph,
                                    overrideCode = iconOverrides[app.key],
                                    notificationCount = notificationCounts[app.packageName] ?: 0,
                                    showNotificationBadge = settings.showNotificationDots,
                                    isWorkProfile = app.isWorkProfile,
                                    iconShape = settings.iconShape,
                                    badgeStyle = settings.notificationBadgeStyle,
                                    badgeColor = badgeColor
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    text = app.label,
                                    fontFamily = settings.labelFont.toFontFamily(),
                                    fontSize = settings.labelSizeSp.coerceIn(9, 15).sp,
                                    color = palette.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = if (railOnLeft) 36.dp else 16.dp,
                            end = if (railOnLeft) 16.dp else 36.dp,
                            top = 6.dp,
                            bottom = 24.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxSize().testTag("drawer_list")
                    ) {
                        items(
                            items = filteredApps,
                            key = { it.key },
                            contentType = { "app_list" }
                        ) { app ->
                            var itemRootPos by remember { mutableStateOf(Offset.Zero) }
                            Row(
                                modifier = Modifier
                                    .onGloballyPositioned { itemRootPos = it.positionInRoot() }
                                    .fillMaxWidth()
                                    .height(60.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .pointerInput(app.key, settings.hapticFeedback) {
                                        val touchSlop = viewConfiguration.touchSlop
                                        val longPressMs = viewConfiguration.longPressTimeoutMillis
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            var movedBeforeLp = false
                                            var released = false
                                            val lpReached = withTimeoutOrNull(longPressMs) {
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                                                    if (!ch.pressed) {
                                                        released = true
                                                        return@withTimeoutOrNull false
                                                    }
                                                    if ((ch.position - down.position).getDistance() > touchSlop) {
                                                        movedBeforeLp = true
                                                        return@withTimeoutOrNull false
                                                    }
                                                }
                                                false
                                            } == null
                                            if (released && !movedBeforeLp) {
                                                onLaunchApp(app)
                                            } else if (lpReached) {
                                                if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                while (true) {
                                                    val ev = awaitPointerEvent()
                                                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (!ch.pressed) {
                                                        onLongPressApp(app)
                                                        break
                                                    }
                                                    if ((ch.position - down.position).getDistance() > touchSlop) {
                                                        ch.consume()
                                                        onStartDragApp(app, itemRootPos + ch.position)
                                                        break
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LaunchAppIcon(
                                    bitmap = app.icon,
                                    label = app.label,
                                    size = 44.dp,
                                    monochrome = settings.monochromeIcons,
                                    monochromeGlyph = app.monochromeGlyph,
                                    overrideCode = iconOverrides[app.key],
                                    notificationCount = notificationCounts[app.packageName] ?: 0,
                                    showNotificationBadge = settings.showNotificationDots,
                                    isWorkProfile = app.isWorkProfile,
                                    iconShape = settings.iconShape,
                                    badgeStyle = settings.notificationBadgeStyle,
                                    badgeColor = badgeColor
                                )
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        app.label,
                                        fontFamily = settings.labelFont.toFontFamily(),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (app.isWorkProfile) {
                                        Text("WORK PROFILE", style = MaterialTheme.typography.labelMedium, fontSize = 9.sp, color = palette.muted)
                                    }
                                }
                                Text(
                                    text = app.indexLetter,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.muted
                                )
                            }
                        }
                    }
                }

                // A–Z fast-scroll rail (left or right side per settings)
                if (settings.drawerSort == DrawerSort.NAME && searchQuery.isEmpty() && filteredApps.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .align(if (railOnLeft) Alignment.CenterStart else Alignment.CenterEnd)
                            .fillMaxHeight()
                            .width(26.dp)
                            .padding(vertical = 8.dp, horizontal = 2.dp)
                            .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                            .pointerInput(filteredApps, settings.drawerLayout) {
                                detectVerticalDragGestures(
                                    onDragStart = { offset ->
                                        val idx = ((offset.y / railHeightPx) * ALPHABET.size)
                                            .toInt()
                                            .coerceIn(0, ALPHABET.lastIndex)
                                        val letter = ALPHABET[idx]
                                        if (letter != activeScrubLetter) {
                                            activeScrubLetter = letter
                                            if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            letterIndexMap[letter]?.let { target ->
                                                scope.launch {
                                                    if (settings.drawerLayout == DrawerLayout.GRID) gridState.scrollToItem(target)
                                                    else listState.scrollToItem(target)
                                                }
                                            }
                                        }
                                    },
                                    onDragEnd = { activeScrubLetter = null },
                                    onDragCancel = { activeScrubLetter = null },
                                    onVerticalDrag = { change, _ ->
                                        change.consume()
                                        val idx = ((change.position.y / railHeightPx) * ALPHABET.size)
                                            .toInt()
                                            .coerceIn(0, ALPHABET.lastIndex)
                                        val letter = ALPHABET[idx]
                                        if (letter != activeScrubLetter) {
                                            activeScrubLetter = letter
                                            if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            letterIndexMap[letter]?.let { target ->
                                                scope.launch {
                                                    if (settings.drawerLayout == DrawerLayout.GRID) gridState.scrollToItem(target)
                                                    else listState.scrollToItem(target)
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                            .testTag("az_fast_scroll_rail"),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ALPHABET.forEach { letter ->
                            val isActive = letter == activeScrubLetter
                            val available = letter in letterIndexMap
                            Text(
                                text = letter,
                                fontFamily = DotoFontFamily,
                                fontSize = if (isActive) 12.sp else 9.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                color = when {
                                    isActive -> palette.accent
                                    available -> palette.onSurface
                                    else -> palette.muted.copy(alpha = 0.4f)
                                },
                                modifier = Modifier.clickable {
                                    letterIndexMap[letter]?.let { target ->
                                        scope.launch {
                                            if (settings.drawerLayout == DrawerLayout.GRID) gridState.scrollToItem(target)
                                            else listState.scrollToItem(target)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                // Floating dot-matrix letter indicator when scrubbing the A–Z rail
                androidx.compose.animation.AnimatedVisibility(
                    visible = activeScrubLetter != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    activeScrubLetter?.let { ch ->
                        FlatCard(
                            cornerRadius = 28.dp,
                            backgroundColor = palette.card,
                            borderColor = palette.accent,
                            modifier = Modifier.size(96.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                DotMatrixText(
                                    text = ch,
                                    dotSize = 6.dp,
                                    dotGap = 2.dp,
                                    color = palette.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Bottom quick web search bar when typing
            AnimatedVisibility(visible = searchQuery.isNotBlank() && !showHiddenMode) {
                Surface(
                    onClick = { SystemControlHelper.openWebSearch(context, searchQuery) },
                    shape = RoundedCornerShape(50),
                    color = palette.inverseSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Outlined.TravelExplore, contentDescription = null, tint = palette.onInverseSurface, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "SEARCH WEB: ${searchQuery.uppercase()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onInverseSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            // Optional bottom search bar when user moves it down
            if (searchAtBottom) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = palette.elevated,
                    border = BorderStroke(1.dp, if (searchQuery.isNotEmpty()) palette.onSurface else palette.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .height(52.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search", tint = palette.muted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (searchQuery.isEmpty()) {
                                Text("Search apps, contacts, 24*7, web", style = MaterialTheme.typography.bodyMedium, color = palette.muted)
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = onSearchChange,
                                singleLine = true,
                                textStyle = TextStyle(fontFamily = SpaceGroteskFontFamily, fontSize = 15.sp, color = palette.onSurface),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier.fillMaxWidth().testTag("drawer_search_input_bottom")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search", tint = palette.muted, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
