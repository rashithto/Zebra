package com.example.ui.screens

import android.appwidget.AppWidgetHost
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.Wallpaper
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.window.DialogProperties
import com.example.data.ActiveOverlay
import com.example.data.AppInfo
import com.example.data.DockStyle
import com.example.data.FolderEntity
import com.example.data.GestureAction
import com.example.data.GestureBinding
import com.example.data.GestureType
import com.example.data.HomeItemEntity
import com.example.data.LauncherSettings
import com.example.data.MediaTrackState
import com.example.data.PageIndicatorStyle
import com.example.data.PageTransitionStyle
import com.example.data.SwipeDownAction
import com.example.data.TodoEntity
import com.example.data.WeatherState
import com.example.data.WidgetEntity
import com.example.data.WidgetStyleConfig
import com.example.data.deserializeGestureMap
import com.example.services.LaunchAccessibilityService
import com.example.services.PermissionHelper
import com.example.ui.components.DotGridBackground
import com.example.ui.components.FlatCard
import com.example.ui.components.LaunchAppIcon
import com.example.ui.components.MonoPillChip
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.SpaceMonoFontFamily
import com.example.ui.theme.toFontFamily
import kotlin.math.absoluteValue

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    settings: LauncherSettings,
    appsByKey: Map<String, AppInfo>,
    homeItems: List<HomeItemEntity>,
    folders: List<FolderEntity>,
    widgets: List<WidgetEntity>,
    widgetConfigs: Map<Long, WidgetStyleConfig>,
    notificationCounts: Map<String, Int>,
    iconOverrides: Map<String, String>,
    isEditMode: Boolean,
    movingItem: HomeItemEntity?,
    openFolderId: Long?,
    weather: WeatherState,
    batteryInfo: Pair<Int, Boolean>,
    todos: List<TodoEntity>,
    noteText: String,
    pinnedNotes: List<String>,
    stopwatchElapsedMs: Long,
    stopwatchRunning: Boolean,
    stopwatchLaps: List<Long>,
    stepsCount: Int,
    media: MediaTrackState,
    appWidgetHost: AppWidgetHost?,
    onPageChanged: (Int) -> Unit,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit,
    onToggleTorch: () -> Unit,
    onEnterEditMode: () -> Unit,
    onExitEditMode: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenAppMenu: (AppInfo, HomeItemEntity?) -> Unit,
    onOpenFolder: (Long) -> Unit,
    onCloseFolder: () -> Unit,
    onRenameFolder: (Long, String) -> Unit,
    onRemoveAppFromFolder: (Long, String, Boolean) -> Unit,
    onRemoveHomeItem: (HomeItemEntity) -> Unit,
    onDropMovingAt: (Int, Int, Int, Boolean, Int) -> Unit,
    onAddPage: () -> Unit,
    onRemovePage: () -> Unit,
    onUpdateGrid: (Int, Int) -> Unit,
    onOpenOverlay: (ActiveOverlay) -> Unit,
    onEditWidget: (Long) -> Unit,
    onResizeWidget: (WidgetEntity, Int, Int) -> Unit,
    onRemoveWidget: (WidgetEntity) -> Unit,
    onRefreshWeather: () -> Unit,
    onAddTodo: (String) -> Unit,
    onToggleTodo: (Long, Boolean) -> Unit,
    onDeleteTodo: (Long) -> Unit,
    onMoveTodo: (Long, Boolean) -> Unit,
    onSaveNote: (String) -> Unit,
    onSavePinnedNote: (Int, String) -> Unit,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val pageCount = settings.pageCount.coerceAtLeast(1)
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val gestureMap = remember(settings.gestureMapJson) { deserializeGestureMap(settings.gestureMapJson) }
    val dragThreshold = remember(settings.gestureSensitivity) {
        (170f - settings.gestureSensitivity.coerceIn(0f, 1f) * 110f).coerceIn(55f, 180f)
    }

    fun dispatchGesture(binding: GestureBinding?) {
        val b = binding ?: return
        when (b.action) {
            GestureAction.DRAWER -> onSwipeUp()
            GestureAction.CONTROL_PANEL -> onSwipeDown()
            GestureAction.NOTIFICATION_SHADE -> {
                if (!PermissionHelper.expandNotificationShade(context)) onSwipeDown()
            }
            GestureAction.LOCK_SCREEN -> {
                if (!LaunchAccessibilityService.lockScreen()) {
                    onShowMessage("Enable Launch Accessibility to lock screen")
                }
            }
            GestureAction.EDIT_MODE -> {
                if (settings.lockLayout) onShowMessage("Layout is locked in Settings")
                else onEnterEditMode()
            }
            GestureAction.SEARCH -> onSwipeUp()
            GestureAction.TORCH -> onToggleTorch()
            GestureAction.APP -> b.appKey?.let { appsByKey[it] }?.let(onLaunchApp)
            GestureAction.NOTHING -> Unit
        }
    }

    LaunchedEffect(pagerState.currentPage) {
        onPageChanged(pagerState.currentPage)
    }

    var verticalDragAccum by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = 0.88f))
            .pointerInput(gestureMap, isEditMode, settings.lockLayout) {
                detectTapGestures(
                    onDoubleTap = {
                        if (!isEditMode) {
                            if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            dispatchGesture(gestureMap[GestureType.DOUBLE_TAP])
                        }
                    },
                    onLongPress = {
                        if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        dispatchGesture(gestureMap[GestureType.LONG_PRESS])
                    }
                )
            }
            .pointerInput(gestureMap, dragThreshold, isEditMode) {
                if (!isEditMode) {
                    detectVerticalDragGestures(
                        onDragStart = { verticalDragAccum = 0f },
                        onDragEnd = {
                            if (verticalDragAccum < -dragThreshold) {
                                if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                dispatchGesture(gestureMap[GestureType.SWIPE_UP])
                            } else if (verticalDragAccum > dragThreshold) {
                                if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (settings.swipeDownAction == SwipeDownAction.NOTIFICATION_SHADE &&
                                    gestureMap[GestureType.SWIPE_DOWN]?.action == GestureAction.CONTROL_PANEL
                                ) {
                                    val expanded = PermissionHelper.expandNotificationShade(context)
                                    if (!expanded) onSwipeDown()
                                } else {
                                    dispatchGesture(gestureMap[GestureType.SWIPE_DOWN])
                                }
                            }
                            verticalDragAccum = 0f
                        },
                        onVerticalDrag = { _, dragAmount ->
                            verticalDragAccum += dragAmount
                        }
                    )
                }
            }
            .pointerInput(gestureMap, settings.lockLayout) {
                detectTransformGestures { _, _, zoom, _ ->
                    if (zoom < 0.86f && !isEditMode) {
                        dispatchGesture(gestureMap[GestureType.PINCH_IN])
                    } else if (zoom > 1.16f) {
                        if (isEditMode) onExitEditMode()
                        else dispatchGesture(gestureMap[GestureType.PINCH_OUT])
                    }
                }
            }
    ) {
        DotGridBackground(modifier = Modifier.fillMaxSize())

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp)
        ) {
            // Subtle top utility strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (movingItem != null) {
                    FlatCard(
                        cornerRadius = 50.dp,
                        borderColor = palette.accent,
                        backgroundColor = palette.card,
                        onClick = { onExitEditMode() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(palette.accent)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "TAP A SLOT TO PLACE",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSurface
                            )
                        }
                    }
                } else {
                    Text(
                        text = if (isEditMode) "EDIT MODE" else "LAUNCH",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isEditMode) palette.accent else palette.muted,
                        modifier = Modifier.padding(start = 6.dp)
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isEditMode) {
                        MonoPillChip(
                            label = "Done",
                            selected = true,
                            useAccent = true,
                            onClick = onExitEditMode,
                            modifier = Modifier.testTag("edit_done_button")
                        )
                    } else {
                        IconButton(
                            onClick = { onOpenOverlay(ActiveOverlay.CONTROL_PANEL) },
                            modifier = Modifier.testTag("open_control_panel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = "Open Control Panel",
                                tint = palette.muted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { onOpenOverlay(ActiveOverlay.SETTINGS) },
                            modifier = Modifier.testTag("open_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Open Settings",
                                tint = palette.muted,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Swipeable home pages with customizable transition style
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val pageItems = remember(homeItems, page) {
                    homeItems.filter { !it.isDock && it.page == page }
                }
                val pageWidgets = remember(widgets, page) {
                    widgets.filter { it.page == page }
                }
                val offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            if (!settings.reduceMotion) {
                                when (settings.pageTransitionStyle) {
                                    PageTransitionStyle.SLIDE -> Unit
                                    PageTransitionStyle.FADE -> {
                                        alpha = (1f - offset.absoluteValue * 0.9f).coerceIn(0.1f, 1f)
                                    }
                                    PageTransitionStyle.STACK -> {
                                        val s = (1f - offset.absoluteValue * 0.14f).coerceIn(0.86f, 1f)
                                        scaleX = s
                                        scaleY = s
                                        alpha = (1f - offset.absoluteValue * 0.5f).coerceIn(0.4f, 1f)
                                    }
                                    PageTransitionStyle.DOT_DISSOLVE -> {
                                        val s = (1f - offset.absoluteValue * 0.08f).coerceIn(0.92f, 1f)
                                        scaleX = s
                                        scaleY = s
                                        alpha = (1f - offset.absoluteValue * 1.1f).coerceIn(0f, 1f)
                                    }
                                }
                            }
                        }
                ) {
                    HomePageGrid(
                        page = page,
                        settings = settings,
                        pageItems = pageItems,
                        pageWidgets = pageWidgets,
                        widgetConfigs = widgetConfigs,
                        appsByKey = appsByKey,
                        folders = folders,
                        notificationCounts = notificationCounts,
                        iconOverrides = iconOverrides,
                        isEditMode = isEditMode,
                        movingItem = movingItem,
                        weather = weather,
                        batteryInfo = batteryInfo,
                        todos = todos,
                        noteText = noteText,
                        pinnedNotes = pinnedNotes,
                        stopwatchElapsedMs = stopwatchElapsedMs,
                        stopwatchRunning = stopwatchRunning,
                        stopwatchLaps = stopwatchLaps,
                        stepsCount = stepsCount,
                        media = media,
                        appWidgetHost = appWidgetHost,
                        onLaunchApp = onLaunchApp,
                        onOpenAppMenu = onOpenAppMenu,
                        onOpenFolder = onOpenFolder,
                        onDropMovingAt = { r, c -> onDropMovingAt(page, r, c, false, -1) },
                        onRemoveHomeItem = onRemoveHomeItem,
                        onEditWidget = onEditWidget,
                        onResizeWidget = onResizeWidget,
                        onRemoveWidget = onRemoveWidget,
                        onRefreshWeather = onRefreshWeather,
                        onAddTodo = onAddTodo,
                        onToggleTodo = onToggleTodo,
                        onDeleteTodo = onDeleteTodo,
                        onMoveTodo = onMoveTodo,
                        onSaveNote = onSaveNote,
                        onSavePinnedNote = onSavePinnedNote,
                        onToggleStopwatch = onToggleStopwatch,
                        onResetStopwatch = onResetStopwatch,
                        onLapStopwatch = onLapStopwatch
                    )
                }
            }

            // Edit mode controls bar OR Page indicator dots
            AnimatedVisibility(visible = isEditMode) {
                EditModeToolbar(
                    settings = settings,
                    onAddPage = onAddPage,
                    onRemovePage = onRemovePage,
                    onUpdateGrid = onUpdateGrid,
                    onOpenWidgets = { onOpenOverlay(ActiveOverlay.WIDGET_PICKER) },
                    onOpenWallpapers = { onOpenOverlay(ActiveOverlay.WALLPAPER) },
                    onOpenSettings = { onOpenOverlay(ActiveOverlay.SETTINGS) }
                )
            }

            if (!isEditMode) {
                // Customizable page indicators + drawer swipe pill hint
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when (settings.pageIndicatorStyle) {
                        PageIndicatorStyle.DOTS -> {
                            repeat(pageCount) { index ->
                                val selected = index == pagerState.currentPage
                                val width by animateDpAsState(
                                    targetValue = if (selected) 20.dp else 6.dp,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "dotWidth"
                                )
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .height(6.dp)
                                        .width(width)
                                        .clip(CircleShape)
                                        .background(if (selected) palette.onSurface else palette.outline)
                                )
                            }
                        }
                        PageIndicatorStyle.LINE -> {
                            repeat(pageCount) { index ->
                                val selected = index == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 2.dp)
                                        .width(24.dp)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) palette.accent else palette.outline)
                                )
                            }
                        }
                        PageIndicatorStyle.NUMBER -> {
                            Text(
                                text = "${pagerState.currentPage + 1} / $pageCount",
                                fontFamily = SpaceMonoFontFamily,
                                fontSize = 11.sp,
                                color = palette.muted
                            )
                        }
                        PageIndicatorStyle.HIDDEN -> Unit
                    }
                    Spacer(Modifier.width(12.dp))
                    // Direct tap button to open drawer as accessible complement to swipe-up
                    Surface(
                        onClick = onSwipeUp,
                        shape = RoundedCornerShape(50),
                        color = palette.card,
                        border = BorderStroke(1.dp, palette.outline),
                        modifier = Modifier
                            .testTag("drawer_pill_button")
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Apps,
                                contentDescription = "Open App Drawer",
                                tint = palette.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "APPS",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSurface
                            )
                        }
                    }
                }
            }

            // 4-app flat monochrome Dock
            HomeDock(
                settings = settings,
                dockItems = homeItems.filter { it.isDock },
                appsByKey = appsByKey,
                notificationCounts = notificationCounts,
                iconOverrides = iconOverrides,
                isMoving = movingItem != null,
                onLaunchApp = onLaunchApp,
                onOpenAppMenu = onOpenAppMenu,
                onDropDockSlot = { slot -> onDropMovingAt(0, 0, slot, true, slot) }
            )
            Spacer(Modifier.height(6.dp))
        }

        // Folder dot-dissolve pop-up grid overlay
        val activeFolder = folders.firstOrNull { it.id == openFolderId }
        AnimatedVisibility(
            visible = activeFolder != null,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) + scaleIn(
                initialScale = 0.82f,
                animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
            ),
            exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) + scaleOut(targetScale = 0.88f)
        ) {
            if (activeFolder != null) {
                FolderPopupDialog(
                    folder = activeFolder,
                    appsByKey = appsByKey,
                    settings = settings,
                    notificationCounts = notificationCounts,
                    iconOverrides = iconOverrides,
                    onDismiss = onCloseFolder,
                    onRename = { onRenameFolder(activeFolder.id, it) },
                    onLaunchApp = {
                        onLaunchApp(it)
                        onCloseFolder()
                    },
                    onRemoveApp = { appKey, popToHome ->
                        onRemoveAppFromFolder(activeFolder.id, appKey, popToHome)
                    }
                )
            }
        }
    }
}

@Composable
private fun HomePageGrid(
    page: Int,
    settings: LauncherSettings,
    pageItems: List<HomeItemEntity>,
    pageWidgets: List<WidgetEntity>,
    widgetConfigs: Map<Long, WidgetStyleConfig>,
    appsByKey: Map<String, AppInfo>,
    folders: List<FolderEntity>,
    notificationCounts: Map<String, Int>,
    iconOverrides: Map<String, String>,
    isEditMode: Boolean,
    movingItem: HomeItemEntity?,
    weather: WeatherState,
    batteryInfo: Pair<Int, Boolean>,
    todos: List<TodoEntity>,
    noteText: String,
    pinnedNotes: List<String>,
    stopwatchElapsedMs: Long,
    stopwatchRunning: Boolean,
    stopwatchLaps: List<Long>,
    stepsCount: Int,
    media: MediaTrackState,
    appWidgetHost: AppWidgetHost?,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenAppMenu: (AppInfo, HomeItemEntity?) -> Unit,
    onOpenFolder: (Long) -> Unit,
    onDropMovingAt: (Int, Int) -> Unit,
    onRemoveHomeItem: (HomeItemEntity) -> Unit,
    onEditWidget: (Long) -> Unit,
    onResizeWidget: (WidgetEntity, Int, Int) -> Unit,
    onRemoveWidget: (WidgetEntity) -> Unit,
    onRefreshWeather: () -> Unit,
    onAddTodo: (String) -> Unit,
    onToggleTodo: (Long, Boolean) -> Unit,
    onDeleteTodo: (Long) -> Unit,
    onMoveTodo: (Long, Boolean) -> Unit,
    onSaveNote: (String) -> Unit,
    onSavePinnedNote: (Int, String) -> Unit,
    onToggleStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit
) {
    val palette = LaunchTokens.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Render widgets cleanly at the top section of the page
        if (pageWidgets.isNotEmpty()) {
            val fullWidthWidgets = pageWidgets.filter { it.colSpan >= settings.gridColumns.coerceAtMost(4) }
            val halfWidgets = pageWidgets.filter { it.colSpan < settings.gridColumns.coerceAtMost(4) }

            fullWidthWidgets.forEach { widget ->
                WidgetContainerCard(
                    widget = widget,
                    style = widgetConfigs[widget.id] ?: WidgetStyleConfig(
                        fontChoice = settings.widgetFont,
                        cornerRadiusDp = settings.cornerRadiusDp,
                        outlineThicknessDp = settings.outlineThicknessDp,
                        weatherUseFahrenheit = settings.weatherUseFahrenheit,
                        weatherAutoLocation = settings.weatherAutoLocation
                    ),
                    settings = settings,
                    isEditMode = isEditMode,
                    weather = weather,
                    batteryInfo = batteryInfo,
                    todos = todos,
                    noteText = noteText,
                    pinnedNotes = pinnedNotes,
                    stopwatchElapsedMs = stopwatchElapsedMs,
                    stopwatchRunning = stopwatchRunning,
                    stopwatchLaps = stopwatchLaps,
                    stepsCount = stepsCount,
                    media = media,
                    appWidgetHost = appWidgetHost,
                    onLongPressEdit = { onEditWidget(widget.id) },
                    onResize = { dc, dr -> onResizeWidget(widget, dc, dr) },
                    onRemove = { onRemoveWidget(widget) },
                    onRefreshWeather = onRefreshWeather,
                    onAddTodo = onAddTodo,
                    onToggleTodo = onToggleTodo,
                    onDeleteTodo = onDeleteTodo,
                    onMoveTodo = onMoveTodo,
                    onSaveNote = onSaveNote,
                    onSavePinnedNote = onSavePinnedNote,
                    onToggleStopwatch = onToggleStopwatch,
                    onResetStopwatch = onResetStopwatch,
                    onLapStopwatch = onLapStopwatch,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (halfWidgets.isNotEmpty()) {
                halfWidgets.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { widget ->
                            WidgetContainerCard(
                                widget = widget,
                                style = widgetConfigs[widget.id] ?: WidgetStyleConfig(
                                    fontChoice = settings.widgetFont,
                                    cornerRadiusDp = settings.cornerRadiusDp,
                                    outlineThicknessDp = settings.outlineThicknessDp,
                                    weatherUseFahrenheit = settings.weatherUseFahrenheit,
                                    weatherAutoLocation = settings.weatherAutoLocation
                                ),
                                settings = settings,
                                isEditMode = isEditMode,
                                weather = weather,
                                batteryInfo = batteryInfo,
                                todos = todos,
                                noteText = noteText,
                                pinnedNotes = pinnedNotes,
                                stopwatchElapsedMs = stopwatchElapsedMs,
                                stopwatchRunning = stopwatchRunning,
                                stopwatchLaps = stopwatchLaps,
                                stepsCount = stepsCount,
                                media = media,
                                appWidgetHost = appWidgetHost,
                                onLongPressEdit = { onEditWidget(widget.id) },
                                onResize = { dc, dr -> onResizeWidget(widget, dc, dr) },
                                onRemove = { onRemoveWidget(widget) },
                                onRefreshWeather = onRefreshWeather,
                                onAddTodo = onAddTodo,
                                onToggleTodo = onToggleTodo,
                                onDeleteTodo = onDeleteTodo,
                                onMoveTodo = onMoveTodo,
                                onSaveNote = onSaveNote,
                                onSavePinnedNote = onSavePinnedNote,
                                onToggleStopwatch = onToggleStopwatch,
                                onResetStopwatch = onResetStopwatch,
                                onLapStopwatch = onLapStopwatch,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))

        // App & Folder Grid (editable rows/columns, supports tap-to-drop drag & move!)
        val gridRows = if (pageWidgets.isEmpty()) settings.gridRows else 2.coerceAtLeast(settings.gridRows - 3)
        val itemsBySlot = remember(pageItems) {
            pageItems.associateBy { it.row to it.col }
        }
        val extraUnmapped = remember(pageItems, gridRows, settings.gridColumns) {
            pageItems.filter { it.row >= gridRows || it.col >= settings.gridColumns }
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (r in 0 until gridRows) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (c in 0 until settings.gridColumns) {
                        val item = itemsBySlot[r to c]
                        val isMovingThis = item != null && item.id == movingItem?.id
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (settings.showLabelsOnHome) 82.dp else 68.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .then(
                                    if (movingItem != null || isEditMode) {
                                        Modifier.border(
                                            1.dp,
                                            if (movingItem != null) palette.outline else palette.outline.copy(alpha = 0.45f),
                                            RoundedCornerShape(20.dp)
                                        )
                                    } else Modifier
                                )
                                .clickable(enabled = movingItem != null) {
                                    onDropMovingAt(r, c)
                                }
                                .alpha(if (isMovingThis) 0.35f else 1f),
                            contentAlignment = Alignment.Center
                        ) {
                            if (item != null) {
                                HomeGridItemCell(
                                    item = item,
                                    settings = settings,
                                    appsByKey = appsByKey,
                                    folders = folders,
                                    notificationCounts = notificationCounts,
                                    iconOverrides = iconOverrides,
                                    isEditMode = isEditMode,
                                    onLaunchApp = onLaunchApp,
                                    onOpenAppMenu = onOpenAppMenu,
                                    onOpenFolder = onOpenFolder,
                                    onRemove = { onRemoveHomeItem(item) },
                                    onTapWhileMoving = { onDropMovingAt(r, c) },
                                    isMoving = movingItem != null
                                )
                            }
                        }
                    }
                }
            }
            if (extraUnmapped.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    extraUnmapped.take(settings.gridColumns).forEach { item ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            HomeGridItemCell(
                                item = item,
                                settings = settings,
                                appsByKey = appsByKey,
                                folders = folders,
                                notificationCounts = notificationCounts,
                                iconOverrides = iconOverrides,
                                isEditMode = isEditMode,
                                onLaunchApp = onLaunchApp,
                                onOpenAppMenu = onOpenAppMenu,
                                onOpenFolder = onOpenFolder,
                                onRemove = { onRemoveHomeItem(item) },
                                onTapWhileMoving = {},
                                isMoving = movingItem != null
                            )
                        }
                    }
                    repeat((settings.gridColumns - extraUnmapped.size).coerceAtLeast(0)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeGridItemCell(
    item: HomeItemEntity,
    settings: LauncherSettings,
    appsByKey: Map<String, AppInfo>,
    folders: List<FolderEntity>,
    notificationCounts: Map<String, Int>,
    iconOverrides: Map<String, String>,
    isEditMode: Boolean,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenAppMenu: (AppInfo, HomeItemEntity?) -> Unit,
    onOpenFolder: (Long) -> Unit,
    onRemove: () -> Unit,
    onTapWhileMoving: () -> Unit,
    isMoving: Boolean
) {
    val palette = LaunchTokens.palette
    val haptics = LocalHapticFeedback.current
    val iconSize = settings.iconSizeDp.dp

    if (item.itemType == "FOLDER" && item.folderId != null) {
        val folder = folders.firstOrNull { it.id == item.folderId } ?: return
        val folderApps = folder.appKeysCsv.split(",")
            .mapNotNull { appsByKey[it.trim()] }
        val badgeSum = folderApps.sumOf { notificationCounts[it.packageName] ?: 0 }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .combinedClickable(
                    onClick = {
                        if (isMoving) onTapWhileMoving()
                        else onOpenFolder(folder.id)
                    },
                    onLongClick = {
                        if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onOpenFolder(folder.id)
                    }
                )
                .padding(vertical = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(iconSize)
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.card)
                    .border(1.dp, palette.outline, RoundedCornerShape(18.dp))
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    for (r in 0..1) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (c in 0..1) {
                                val app = folderApps.getOrNull(r * 2 + c)
                                if (app != null) {
                                    LaunchAppIcon(
                                        bitmap = app.icon,
                                        label = app.label,
                                        size = (iconSize - 18.dp) / 2,
                                        monochrome = settings.monochromeIcons,
                                        overrideCode = iconOverrides[app.key],
                                        showNotificationBadge = false
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size((iconSize - 18.dp) / 2)
                                            .clip(CircleShape)
                                            .background(palette.dotSubtle)
                                    )
                                }
                            }
                        }
                    }
                }
                if (badgeSum > 0 && settings.showNotificationDots) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(palette.accent)
                    )
                }
            }
                if (settings.showLabelsOnHome) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = folder.name,
                        fontFamily = settings.labelFont.toFontFamily(),
                        fontSize = settings.labelSizeSp.coerceIn(9, 15).sp,
                        color = palette.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            val app = appsByKey[item.appKey] ?: return
            val count = notificationCounts[app.packageName] ?: 0
            val badgeColor = settings.notificationBadgeColorHex?.let { Color(it) } ?: palette.accent
            Box(contentAlignment = Alignment.TopEnd) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .combinedClickable(
                            onClick = {
                                if (isMoving) onTapWhileMoving()
                                else onLaunchApp(app)
                            },
                            onLongClick = {
                                if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenAppMenu(app, item)
                            }
                        )
                        .padding(vertical = 4.dp)
                ) {
                    LaunchAppIcon(
                        bitmap = app.icon,
                        label = app.label,
                        size = iconSize,
                        monochrome = settings.monochromeIcons,
                        overrideCode = iconOverrides[app.key],
                        notificationCount = count,
                        showNotificationBadge = settings.showNotificationDots,
                        isWorkProfile = app.isWorkProfile,
                        iconShape = settings.iconShape,
                        badgeStyle = settings.notificationBadgeStyle,
                        badgeColor = badgeColor
                    )
                    if (settings.showLabelsOnHome) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = app.label,
                            fontFamily = settings.labelFont.toFontFamily(),
                            fontSize = settings.labelSizeSp.coerceIn(9, 15).sp,
                            color = palette.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                    }
                }
            if (isEditMode && !isMoving) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(palette.inverseSurface)
                        .clickable(onClick = onRemove),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Remove ${app.label}",
                        tint = palette.onInverseSurface,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeDock(
    settings: LauncherSettings,
    dockItems: List<HomeItemEntity>,
    appsByKey: Map<String, AppInfo>,
    notificationCounts: Map<String, Int>,
    iconOverrides: Map<String, String>,
    isMoving: Boolean,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenAppMenu: (AppInfo, HomeItemEntity?) -> Unit,
    onDropDockSlot: (Int) -> Unit
) {
    val palette = LaunchTokens.palette
    val haptics = LocalHapticFeedback.current
    val bySlot = remember(dockItems) { dockItems.associateBy { it.dockSlot } }
    val dockCount = settings.dockAppCount.coerceIn(3, 6)
    val badgeColor = settings.notificationBadgeColorHex?.let { Color(it) } ?: palette.accent

    FlatCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_dock"),
        cornerRadius = if (settings.dockStyle == DockStyle.EDGE_TO_EDGE) 18.dp else settings.cornerRadiusDp.coerceAtLeast(18).dp,
        backgroundColor = palette.card.copy(alpha = 0.94f),
        borderColor = if (settings.dockStyle == DockStyle.EDGE_TO_EDGE) Color.Transparent else palette.outline
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (slot in 0 until dockCount) {
                val item = bySlot[slot]
                val app = item?.appKey?.let { appsByKey[it] }
                Box(
                    modifier = Modifier
                        .size(if (dockCount >= 5) 48.dp else 56.dp)
                        .clip(CircleShape)
                        .then(
                            if (isMoving) Modifier.border(1.dp, palette.accent, CircleShape)
                            else Modifier
                        )
                        .combinedClickable(
                            onClick = {
                                if (isMoving) onDropDockSlot(slot)
                                else if (app != null) onLaunchApp(app)
                            },
                            onLongClick = {
                                if (app != null && item != null) {
                                    if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenAppMenu(app, item)
                                }
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (app != null) {
                        LaunchAppIcon(
                            bitmap = app.icon,
                            label = app.label,
                            size = if (dockCount >= 5) 42.dp else 50.dp,
                            monochrome = settings.monochromeIcons,
                            overrideCode = iconOverrides[app.key],
                            notificationCount = notificationCounts[app.packageName] ?: 0,
                            showNotificationBadge = settings.showNotificationDots,
                            isWorkProfile = app.isWorkProfile,
                            iconShape = settings.iconShape,
                            badgeStyle = settings.notificationBadgeStyle,
                            badgeColor = badgeColor
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(palette.outline)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EditModeToolbar(
    settings: LauncherSettings,
    onAddPage: () -> Unit,
    onRemovePage: () -> Unit,
    onUpdateGrid: (Int, Int) -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val palette = LaunchTokens.palette
    FlatCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        cornerRadius = 26.dp,
        backgroundColor = palette.card,
        borderColor = palette.outline
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("PAGES", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    Spacer(Modifier.width(8.dp))
                    IconButton(onClick = onRemovePage) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Remove page", tint = palette.onSurface)
                    }
                    Text(
                        text = "${settings.pageCount}",
                        fontFamily = SpaceMonoFontFamily,
                        color = palette.onSurface
                    )
                    IconButton(onClick = onAddPage) {
                        Icon(Icons.Outlined.Add, contentDescription = "Add page", tint = palette.onSurface)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.GridView, contentDescription = null, tint = palette.muted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    listOf(4, 5).forEach { cols ->
                        MonoPillChip(
                            label = "${cols}×${settings.gridRows}",
                            selected = settings.gridColumns == cols,
                            onClick = { onUpdateGrid(cols, settings.gridRows) },
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlatCard(
                    modifier = Modifier.weight(1f),
                    backgroundColor = palette.elevated,
                    cornerRadius = 18.dp,
                    onClick = onOpenWidgets
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.Widgets, contentDescription = "Widgets", tint = palette.onSurface, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("WIDGETS", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                    }
                }
                FlatCard(
                    modifier = Modifier.weight(1f),
                    backgroundColor = palette.elevated,
                    cornerRadius = 18.dp,
                    onClick = onOpenWallpapers
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.Wallpaper, contentDescription = "Wallpapers", tint = palette.onSurface, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("WALLS", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                    }
                }
                FlatCard(
                    modifier = Modifier.weight(1f),
                    backgroundColor = palette.elevated,
                    cornerRadius = 18.dp,
                    onClick = onOpenSettings
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = palette.onSurface, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("SETTINGS", style = MaterialTheme.typography.labelMedium, color = palette.onSurface)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderPopupDialog(
    folder: FolderEntity,
    appsByKey: Map<String, AppInfo>,
    settings: LauncherSettings,
    notificationCounts: Map<String, Int>,
    iconOverrides: Map<String, String>,
    onDismiss: () -> Unit,
    onRename: (String) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onRemoveApp: (String, Boolean) -> Unit
) {
    val palette = LaunchTokens.palette
    var editingName by remember { mutableStateOf(false) }
    var nameDraft by remember(folder.name) { mutableStateOf(folder.name) }
    val folderApps = remember(folder.appKeysCsv, appsByKey) {
        folder.appKeysCsv.split(",").mapNotNull { appsByKey[it.trim()] }
    }
    val dotReveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "folderReveal"
    )

    BasicAlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.72f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            FlatCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .graphicsLayer {
                        scaleX = 0.9f + 0.1f * dotReveal
                        scaleY = 0.9f + 0.1f * dotReveal
                        alpha = dotReveal
                    }
                    .clickable(enabled = false) {},
                cornerRadius = 32.dp,
                backgroundColor = palette.card,
                borderColor = palette.outline
            ) {
                Box {
                    DotGridBackground(modifier = Modifier.matchParentSize())
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (editingName) {
                                OutlinedTextField(
                                    value = nameDraft,
                                    onValueChange = { nameDraft = it },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.onSurface,
                                        unfocusedBorderColor = palette.outline,
                                        focusedTextColor = palette.onSurface,
                                        unfocusedTextColor = palette.onSurface
                                    )
                                )
                                IconButton(onClick = {
                                    onRename(nameDraft)
                                    editingName = false
                                }) {
                                    Text("OK", style = MaterialTheme.typography.labelMedium, color = palette.accent)
                                }
                            } else {
                                Text(
                                    text = folder.name.uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = SpaceMonoFontFamily,
                                    color = palette.onSurface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { editingName = true }
                                )
                                IconButton(onClick = { editingName = true }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Rename folder", tint = palette.muted, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Outlined.Close, contentDescription = "Close folder", tint = palette.onSurface)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(folderApps, key = { it.key }) { app ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable { onLaunchApp(app) }
                                        .padding(4.dp)
                                ) {
                                    LaunchAppIcon(
                                        bitmap = app.icon,
                                        label = app.label,
                                        size = 54.dp,
                                        monochrome = settings.monochromeIcons,
                                        overrideCode = iconOverrides[app.key],
                                        notificationCount = notificationCounts[app.packageName] ?: 0,
                                        showNotificationBadge = settings.showNotificationDots,
                                        isWorkProfile = app.isWorkProfile
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "REMOVE",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 8.sp,
                                        color = palette.muted,
                                        modifier = Modifier
                                            .clickable { onRemoveApp(app.key, true) }
                                            .padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Shared long-press context menu for apps (Home & Drawer) with real shortcuts and per-app icon override. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContextMenuDialog(
    app: AppInfo,
    homeItem: HomeItemEntity?,
    shortcuts: List<com.example.data.AppShortcutItem>,
    isHidden: Boolean,
    currentIconOverride: String,
    onDismiss: () -> Unit,
    onLaunchShortcut: (com.example.data.AppShortcutItem) -> Unit,
    onMove: () -> Unit,
    onAddToHome: () -> Unit,
    onRemoveFromHome: () -> Unit,
    onToggleHide: () -> Unit,
    onSetIconOverride: (String) -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val palette = LaunchTokens.palette
    var showOverrides by remember { mutableStateOf(false) }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        FlatCard(
            cornerRadius = 28.dp,
            backgroundColor = palette.card,
            borderColor = palette.outline,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LaunchAppIcon(
                        bitmap = app.icon,
                        label = app.label,
                        size = 44.dp,
                        monochrome = currentIconOverride != "ORIGINAL",
                        overrideCode = currentIconOverride.takeIf { it != "DEFAULT" }
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(app.label, style = MaterialTheme.typography.titleMedium, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                if (shortcuts.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = palette.outline)
                    Spacer(Modifier.height(8.dp))
                    Text("SHORTCUTS", style = MaterialTheme.typography.labelMedium, color = palette.muted)
                    Spacer(Modifier.height(6.dp))
                    shortcuts.forEach { sc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onLaunchShortcut(sc)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(palette.accent))
                            Spacer(Modifier.width(10.dp))
                            Text(sc.label, style = MaterialTheme.typography.bodyMedium, color = palette.onSurface)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = palette.outline)
                Spacer(Modifier.height(6.dp))

                if (homeItem != null) {
                    MenuActionRow(Icons.Outlined.DriveFileMove, "Move / Drag on Home") {
                        onMove(); onDismiss()
                    }
                    MenuActionRow(Icons.Outlined.Close, "Remove from Home") {
                        onRemoveFromHome(); onDismiss()
                    }
                } else {
                    MenuActionRow(Icons.Outlined.Add, "Add to Home Screen") {
                        onAddToHome(); onDismiss()
                    }
                }

                MenuActionRow(Icons.Outlined.Palette, "Icon Override") {
                    showOverrides = !showOverrides
                }
                AnimatedVisibility(visible = showOverrides) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "DEFAULT" to "Mono",
                            "ORIGINAL" to "Orig",
                            "MONO_LETTER" to "A",
                            "RED_DOT" to "●",
                            "RING" to "○"
                        ).forEach { (code, label) ->
                            val selected = currentIconOverride == code
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) palette.inverseSurface else palette.elevated)
                                    .clickable { onSetIconOverride(code) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) palette.onInverseSurface else palette.onSurface
                                )
                            }
                        }
                    }
                }

                MenuActionRow(
                    Icons.Outlined.VisibilityOff,
                    if (isHidden) "Unhide App" else "Hide App"
                ) {
                    onToggleHide(); onDismiss()
                }
                MenuActionRow(Icons.Outlined.Info, "App Info") {
                    onAppInfo(); onDismiss()
                }
                MenuActionRow(Icons.Outlined.DeleteOutline, "Uninstall", tint = palette.accent) {
                    onUninstall(); onDismiss()
                }
            }
        }
    }
}

@Composable
private fun MenuActionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color? = null,
    onClick: () -> Unit
) {
    val palette = LaunchTokens.palette
    val color = tint ?: palette.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}
