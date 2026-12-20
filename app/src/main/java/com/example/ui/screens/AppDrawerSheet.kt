package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.speech.RecognizerIntent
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.blur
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
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoCamera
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
import com.example.data.AppCategory
import com.example.data.AppInfo
import com.example.data.ContactResult
import com.example.data.DrawerBackgroundStyle
import com.example.data.DrawerLayout
import com.example.data.DrawerPagingMode
import com.example.data.DrawerRailSide
import com.example.data.DrawerSort
import com.example.data.LauncherExtrasState
import com.example.data.LauncherSettings
import com.example.data.SearchBarPosition
import com.example.services.AppCategoryHelper
import com.example.services.ClipboardSuggestionHelper
import com.example.services.PermissionHelper
import com.example.services.SearchShortcutParser
import com.example.services.SmartSuggestionsHelper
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import com.example.data.FolderEntity
import com.example.data.SurfaceMaterialStyle
import com.example.ui.components.applyIdleBackgroundBlur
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
    onDismiss: () -> Unit,
    extras: LauncherExtrasState = LauncherExtrasState(),
    isCharging: Boolean = false,
    onRecordSearch: (String) -> Unit = {},
    onClearRecentSearches: () -> Unit = {},
    onOpenClockScreen: () -> Unit = {},
    onClearRecentsRequested: () -> Unit = {},
    folders: List<FolderEntity> = emptyList(),
    onOpenFolder: (Long) -> Unit = {}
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

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        val spoken = matches?.firstOrNull()?.trim()
        if (!spoken.isNullOrBlank()) {
            onSearchChange(spoken)
            if (settings.recentSearchesEnabled) onRecordSearch(spoken)
        }
    }

    var selectedCategory by remember { mutableStateOf("ALL") }
    val categoryTabs = remember(settings.drawerCategoriesEnabled, settings.workPrivateBadgeTabEnabled, extras.customCategories) {
        buildList {
            if (settings.drawerCategoriesEnabled) {
                add("ALL" to "All")
                add(AppCategory.SOCIAL.name to "Social")
                add(AppCategory.GAMES.name to "Games")
                add(AppCategory.TOOLS.name to "Tools")
                add(AppCategory.MEDIA.name to "Media")
                add(AppCategory.SHOPPING.name to "Shopping")
                extras.customCategories.forEach { custom ->
                    if (custom.isNotBlank()) add("CUSTOM:$custom" to custom)
                }
            }
            if (settings.workPrivateBadgeTabEnabled) {
                if (isEmpty()) add("ALL" to "All")
                add(AppCategory.WORK.name to "Work")
            }
        }
    }

    // Receive pre-filtered & pre-sorted list directly from ViewModel (computed on Dispatchers.Default)
    // Apply optional Focus Mode, Hidden-from-Search, and Category filtering strictly when enabled.
    val filteredApps = remember(
        allApps, searchQuery, selectedCategory, settings.focusModeEnabled,
        settings.drawerCategoriesEnabled, settings.workPrivateBadgeTabEnabled, extras
    ) {
        allApps.filter { app ->
            val cfg = extras.appConfigs[app.key]
            if (settings.focusModeEnabled && app.key in extras.focusModeHiddenApps) return@filter false
            if (searchQuery.isNotBlank() && cfg?.hiddenFromSearch == true) return@filter false
            if ((settings.drawerCategoriesEnabled || settings.workPrivateBadgeTabEnabled) &&
                searchQuery.isBlank() && selectedCategory != "ALL"
            ) {
                if (selectedCategory.startsWith("CUSTOM:")) {
                    val target = selectedCategory.removePrefix("CUSTOM:")
                    return@filter cfg?.customCategory.equals(target, ignoreCase = true)
                }
                val cat = AppCategoryHelper.classify(app, cfg?.customCategory)
                return@filter cat.name == selectedCategory
            }
            true
        }
    }

    val letterIndexMap = remember(filteredApps) {
        val map = mutableMapOf<String, Int>()
        filteredApps.forEachIndexed { idx, app ->
            map.putIfAbsent(app.indexLetter, idx)
        }
        map
    }

    val favoriteApps = remember(allApps, extras.appConfigs, settings.drawerFavoritesRowEnabled) {
        if (!settings.drawerFavoritesRowEnabled) emptyList()
        else allApps.filter { extras.appConfigs[it.key]?.isFavorite == true }.take(6)
    }
    val recentApps = remember(allApps, settings.drawerRecentRowEnabled) {
        if (!settings.drawerRecentRowEnabled) emptyList()
        else allApps.sortedByDescending { it.usageTimeMs }.take(5)
    }
    val suggestedApps = remember(allApps, settings.drawerSuggestedRowEnabled) {
        if (!settings.drawerSuggestedRowEnabled) emptyList()
        else SmartSuggestionsHelper.suggestedApps(allApps, maxCount = 5)
    }
    val newlyInstalledApps = remember(allApps, settings.drawerRecentlyInstalledEnabled) {
        if (!settings.drawerRecentlyInstalledEnabled) emptyList()
        else allApps.sortedByDescending { it.installTimeMs }.take(5)
    }
    val contextualSuggestion = remember(settings.contextualSuggestionsEnabled, isCharging) {
        if (settings.contextualSuggestionsEnabled) SmartSuggestionsHelper.evaluateContext(context, isCharging) else null
    }
    val clipboardSuggestion = remember(settings.clipboardSuggestionsEnabled, searchQuery) {
        if (settings.clipboardSuggestionsEnabled && searchQuery.isEmpty()) ClipboardSuggestionHelper.read(context) else null
    }
    val unitConversion = remember(settings.searchShortcutsEnabled, searchQuery) {
        if (settings.searchShortcutsEnabled && searchQuery.isNotBlank()) SearchShortcutParser.convertUnits(searchQuery) else null
    }
    val searchShortcutAction = remember(settings.searchShortcutsEnabled, searchQuery) {
        if (settings.searchShortcutsEnabled && searchQuery.isNotBlank()) SearchShortcutParser.parseSiteShortcut(searchQuery) else null
    }

    val gridState = rememberLazyGridState()
    val listState = rememberLazyListState()
    var activeScrubLetter by remember { mutableStateOf<String?>(null) }
    var railHeightPx by remember { mutableStateOf(1) }

    val drawerBg = if (settings.performanceMode || settings.drawerBackgroundStyle == DrawerBackgroundStyle.SOLID) {
        palette.background
    } else when (settings.drawerBackgroundStyle) {
        DrawerBackgroundStyle.SOLID -> palette.background
        DrawerBackgroundStyle.BLUR -> palette.background.copy(alpha = if (settings.drawerBlurOnOpenEnabled) 0.88f else 0.96f)
        DrawerBackgroundStyle.TRANSPARENT -> palette.background.copy(alpha = 0.88f)
    }
    val badgeColor = remember(settings.notificationBadgeColorHex, palette.badgeDefault) {
        settings.notificationBadgeColorHex?.let { androidx.compose.ui.graphics.Color(it) } ?: palette.badgeDefault
    }
    val searchAtBottom = settings.searchBarPosition == SearchBarPosition.BOTTOM
    val railOnLeft = settings.drawerRailSide == DrawerRailSide.LEFT

    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(settings.drawerAutoKeyboard) {
        if (settings.drawerAutoKeyboard) {
            kotlinx.coroutines.delay(120L)
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val drawerIsScrolling = gridState.isScrollInProgress || listState.isScrollInProgress
    val shouldBlurDrawer = !settings.performanceMode &&
        !palette.performanceReduced &&
        (settings.drawerBackgroundStyle == DrawerBackgroundStyle.BLUR ||
            settings.materialStyle != SurfaceMaterialStyle.STANDARD)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .imePadding()
    ) {
        // Blur/glass applies strictly to the background layer — never to foreground icons or text.
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(drawerBg)
                .applyIdleBackgroundBlur(
                    enabled = shouldBlurDrawer && settings.drawerBlurOnOpenEnabled,
                    isInteracting = drawerIsScrolling,
                    radiusPx = 28f,
                    useLiquidShader = settings.materialStyle == SurfaceMaterialStyle.LIQUID_GLASS
                )
        ) {
            if (settings.drawerBackgroundStyle == DrawerBackgroundStyle.SOLID) {
                DotGridBackground(
                    modifier = Modifier.fillMaxSize(),
                    dotColor = palette.dotSubtle.copy(alpha = settings.dotGridOpacity.coerceIn(0f, 1f)),
                    spacing = settings.dotGridSpacingDp.coerceIn(10, 40).dp
                )
            }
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
                    if (settings.drawerShowClearRecentsButton && !showHiddenMode) {
                        IconButton(
                            onClick = onClearRecentsRequested,
                            modifier = Modifier.testTag("drawer_clear_recents_button")
                        ) {
                            Icon(Icons.Outlined.CleaningServices, contentDescription = "Reset search & recents", tint = palette.muted, modifier = Modifier.size(19.dp))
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
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        val first = filteredApps.firstOrNull()
                                        if (first != null) {
                                            if (settings.recentSearchesEnabled && searchQuery.isNotBlank()) onRecordSearch(searchQuery)
                                            onLaunchApp(first)
                                        }
                                    }
                                ),
                                textStyle = TextStyle(
                                    fontFamily = SpaceGroteskFontFamily,
                                    fontSize = 15.sp,
                                    color = palette.onSurface
                                ),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester)
                                    .testTag("drawer_search_input")
                            )
                        }
                        if (settings.searchShortcutsEnabled && searchQuery.isEmpty()) {
                            IconButton(onClick = {
                                val clip = ClipboardSuggestionHelper.read(context)
                                if (clip != null) onSearchChange(clip.text)
                            }) {
                                Icon(Icons.Outlined.ContentPaste, contentDescription = "Paste clipboard", tint = palette.muted, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = {
                                runCatching {
                                    context.startActivity(Intent("android.media.action.STILL_IMAGE_CAMERA").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                                }
                            }) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = "Camera search", tint = palette.muted, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (settings.voiceSearchEnabled && searchQuery.isEmpty()) {
                            IconButton(
                                onClick = {
                                    runCatching {
                                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Search apps or web")
                                        }
                                        voiceLauncher.launch(intent)
                                    }
                                },
                                modifier = Modifier.testTag("drawer_voice_search")
                            ) {
                                Icon(Icons.Outlined.Mic, contentDescription = "Voice search", tint = palette.onSurface, modifier = Modifier.size(19.dp))
                            }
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

            // Category tabs (Social, Games, Tools, Media, Shopping, Custom, Work) when enabled
            if (settings.drawerFoldersEnabled && folders.isNotEmpty() && searchQuery.isEmpty() && !showHiddenMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    folders.forEach { folder ->
                        MonoPillChip(
                            label = "📁 ${folder.name}",
                            selected = false,
                            onClick = { onOpenFolder(folder.id) }
                        )
                    }
                }
            }
            if (categoryTabs.isNotEmpty() && searchQuery.isEmpty() && !showHiddenMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categoryTabs.forEach { (key, label) ->
                        MonoPillChip(
                            label = label,
                            selected = selectedCategory == key,
                            useAccent = selectedCategory == key,
                            onClick = { selectedCategory = key }
                        )
                    }
                }
            }

            // Clipboard suggestion pill
            if (clipboardSuggestion != null) {
                Surface(
                    onClick = {
                        if (clipboardSuggestion.isUrl) {
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(clipboardSuggestion.text)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        } else {
                            onSearchChange(clipboardSuggestion.text)
                            if (settings.recentSearchesEnabled) onRecordSearch(clipboardSuggestion.text)
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = palette.elevated,
                    border = BorderStroke(1.dp, palette.outline),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.ContentPaste, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (clipboardSuggestion.isUrl) "Open copied link: ${clipboardSuggestion.text}" else "Search copied: ${clipboardSuggestion.text}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Contextual suggestion pill (headphones -> music, night charging -> clock)
            if (contextualSuggestion != null) {
                Surface(
                    onClick = {
                        when (contextualSuggestion.targetAction) {
                            "CLOCK" -> onOpenClockScreen()
                            "MUSIC" -> selectedCategory = AppCategory.MEDIA.name
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = palette.card,
                    border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(contextualSuggestion.title, style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                            Text(contextualSuggestion.subtitle, style = MaterialTheme.typography.labelSmall, color = palette.muted)
                        }
                        Text("OPEN", style = MaterialTheme.typography.labelSmall, color = palette.accent)
                    }
                }
            }

            // Recent searches chips
            if (settings.recentSearchesEnabled && searchQuery.isEmpty() && !showHiddenMode && extras.recentSearches.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    extras.recentSearches.take(6).forEach { q ->
                        MonoPillChip(label = q, selected = false, onClick = { onSearchChange(q) })
                    }
                    MonoPillChip(label = "Clear", selected = false, onClick = onClearRecentSearches)
                }
            }

            // Optional Favorites / Recents / Suggested / Recently Installed compact rows
            if (searchQuery.isEmpty() && !showHiddenMode) {
                val quickSections = listOfNotNull(
                    favoriteApps.takeIf { it.isNotEmpty() }?.let { "FAVORITES" to it },
                    suggestedApps.takeIf { it.isNotEmpty() }?.let { "SUGGESTED" to it },
                    recentApps.takeIf { it.isNotEmpty() }?.let { "RECENT" to it },
                    newlyInstalledApps.takeIf { it.isNotEmpty() }?.let { "NEW" to it }
                )
                quickSections.forEach { (title, list) ->
                    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                        Text(
                            title,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 2.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(list, key = { "${title}_${it.key}" }) { app ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .width(56.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .combinedClickable(
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onLongPressApp(app) }
                                        )
                                        .padding(vertical = 2.dp)
                                ) {
                                    LaunchAppIcon(
                                        bitmap = app.icon,
                                        label = app.label,
                                        size = 40.dp,
                                        monochrome = settings.monochromeIcons,
                                        monochromeGlyph = app.monochromeGlyph,
                                        overrideCode = iconOverrides[app.key],
                                        showNotificationBadge = false,
                                        isWorkProfile = app.isWorkProfile,
                                        iconShape = settings.iconShape
                                    )
                                    Text(
                                        extras.appConfigs[app.key]?.customLabel ?: app.label,
                                        fontSize = 10.sp,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Live Unit Converter result card (when searchShortcutsEnabled)
            AnimatedVisibility(visible = unitConversion != null) {
                unitConversion?.let { conv ->
                    FlatCard(
                        cornerRadius = 18.dp,
                        borderColor = palette.accent,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Calculate, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(conv, style = MaterialTheme.typography.labelLarge, color = palette.onSurface)
                        }
                    }
                }
            }

            // Site search shortcut chip (g / yt / ddg / w / m)
            AnimatedVisibility(visible = searchShortcutAction != null) {
                searchShortcutAction?.let { act ->
                    Surface(
                        onClick = {
                            if (settings.recentSearchesEnabled) onRecordSearch(searchQuery)
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(act.url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = palette.inverseSurface,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 3.dp)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.TravelExplore, contentDescription = null, tint = palette.onInverseSurface, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(act.label, style = MaterialTheme.typography.labelMedium, color = palette.onInverseSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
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
                } else if (settings.drawerPagingMode == DrawerPagingMode.HORIZONTAL && settings.drawerLayout == DrawerLayout.GRID) {
                    val cols = settings.drawerColumns.coerceIn(3, 6)
                    val perPage = cols * 5
                    val pages = remember(filteredApps, perPage) { filteredApps.chunked(perPage).ifEmpty { listOf(emptyList()) } }
                    val hPagerState = rememberPagerState(pageCount = { pages.size })
                    Column(modifier = Modifier.fillMaxSize()) {
                        HorizontalPager(
                            state = hPagerState,
                            modifier = Modifier.weight(1f).fillMaxWidth()
                        ) { pageIdx ->
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(cols),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(pages[pageIdx], key = { it.key }) { app ->
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier
                                            .height(84.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .combinedClickable(
                                                onClick = { onLaunchApp(app) },
                                                onLongClick = { onLongPressApp(app) }
                                            )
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
                                            text = extras.appConfigs[app.key]?.customLabel ?: app.label,
                                            fontFamily = settings.labelFont.toFontFamily(),
                                            fontSize = settings.labelSizeSp.coerceIn(9, 15).sp,
                                            color = palette.onSurface,
                                            maxLines = settings.homeLabelMaxLines.coerceIn(1, 2),
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                        if (pages.size > 1) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.Center
                            ) {
                                repeat(pages.size) { i ->
                                    Box(
                                        modifier = Modifier
                                            .padding(horizontal = 3.dp)
                                            .size(if (i == hPagerState.currentPage) 7.dp else 5.dp)
                                            .clip(CircleShape)
                                            .background(if (i == hPagerState.currentPage) palette.onSurface else palette.muted.copy(alpha = 0.4f))
                                    )
                                }
                            }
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
