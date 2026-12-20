package com.example.ui.screens

import android.appwidget.AppWidgetHost
import android.util.Log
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.unit.IntOffset
import com.example.data.AppExtraConfig
import com.example.data.FolderStyle
import com.example.data.HomeShortcutItem
import com.example.data.IconGestureAction
import com.example.data.LauncherExtrasState
import com.example.data.CaptureItem
import com.example.data.PlacedSticker
import com.example.data.SurfaceMaterialStyle
import com.example.services.AppMetaHelper
import com.example.services.AwayTimeState
import com.example.services.LiveSystemState
import com.example.services.OnlineCategoryLookup
import com.example.services.PrivateSpaceHelper
import com.example.ui.components.styledSurface
import com.example.services.PrivacyState
import com.example.services.LaunchAccessibilityService
import com.example.services.PermissionHelper
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import java.util.Calendar
import android.media.AudioManager
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.BluetoothConnected
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.ScreenLockRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.VpnKey
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.runtime.mutableLongStateOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.example.ui.components.DotGridBackground
import com.example.ui.components.FlatCard
import com.example.ui.components.FrostedCard
import com.example.ui.components.LaunchAppIcon
import com.example.ui.components.MonoPillChip
import com.example.ui.theme.DotoFontFamily
import com.example.ui.theme.GeistFontFamily
import com.example.ui.theme.GeistMonoFontFamily
import com.example.ui.theme.LaunchTokens
import com.example.ui.theme.OffWhiteSurface
import com.example.ui.theme.SpaceMonoFontFamily
import com.example.ui.theme.toFontFamily
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

@Immutable
data class HomeScreenState(
    val settings: LauncherSettings,
    val appsByKey: Map<String, AppInfo>,
    val homeItems: List<HomeItemEntity>,
    val folders: List<FolderEntity>,
    val widgets: List<WidgetEntity>,
    val widgetConfigs: Map<Long, WidgetStyleConfig>,
    val notificationCounts: Map<String, Int>,
    val iconOverrides: Map<String, String>,
    val isEditMode: Boolean,
    val movingItem: HomeItemEntity?,
    val openFolderId: Long?,
    val weather: WeatherState,
    val batteryInfo: Pair<Int, Boolean>,
    val todos: List<TodoEntity>,
    val noteText: String,
    val pinnedNotes: List<String>,
    val stopwatchElapsedMs: Long,
    val stopwatchRunning: Boolean,
    val stopwatchLaps: List<Long>,
    val stepsCount: Int,
    val media: MediaTrackState,
    val appWidgetHost: AppWidgetHost?,
    val awayState: AwayTimeState = AwayTimeState(),
    val captures: List<CaptureItem> = emptyList(),
    val placedStickers: List<PlacedSticker> = emptyList(),
    val privacyState: PrivacyState = PrivacyState(),
    val torchOn: Boolean = false,
    val liveState: LiveSystemState = LiveSystemState(),
    val allApps: List<AppInfo> = emptyList(),
    val drawerDragApp: AppInfo? = null,
    val extras: LauncherExtrasState = LauncherExtrasState()
)

@Immutable
data class HomeScreenActions(
    val onPageChanged: (Int) -> Unit,
    val onSwipeUp: () -> Unit,
    val onSwipeDown: () -> Unit,
    val onToggleTorch: () -> Unit,
    val onEnterEditMode: () -> Unit,
    val onExitEditMode: () -> Unit,
    val onLaunchApp: (AppInfo) -> Unit,
    val onOpenAppMenu: (AppInfo, HomeItemEntity?) -> Unit,
    val onOpenFolder: (Long) -> Unit,
    val onCloseFolder: () -> Unit,
    val onRenameFolder: (Long, String) -> Unit,
    val onRemoveAppFromFolder: (Long, String, Boolean) -> Unit,
    val onRemoveHomeItem: (HomeItemEntity) -> Unit,
    val onDropMovingAt: (Int, Int, Int, Boolean, Int) -> Unit,
    val onAddPage: () -> Unit,
    val onRemovePage: () -> Unit,
    val onUpdateGrid: (Int, Int) -> Unit,
    val onOpenOverlay: (ActiveOverlay) -> Unit,
    val onEditWidget: (Long) -> Unit,
    val onResizeWidget: (WidgetEntity, Int, Int) -> Unit,
    val onRemoveWidget: (WidgetEntity) -> Unit,
    val onRefreshWeather: () -> Unit,
    val onAddTodo: (String) -> Unit,
    val onToggleTodo: (Long, Boolean) -> Unit,
    val onDeleteTodo: (Long) -> Unit,
    val onMoveTodo: (Long, Boolean) -> Unit,
    val onSaveNote: (String) -> Unit,
    val onSavePinnedNote: (Int, String) -> Unit,
    val onToggleStopwatch: () -> Unit,
    val onResetStopwatch: () -> Unit,
    val onLapStopwatch: () -> Unit,
    val onShowMessage: (String) -> Unit,
    val onUpdatePlacedSticker: (PlacedSticker) -> Unit = {},
    val onRemovePlacedSticker: (String) -> Unit = {},
    val onBatchMoveItems: (Set<Long>, Int) -> Unit = { _, _ -> },
    val onBatchRemoveItems: (Set<Long>, Set<Long>) -> Unit = { _, _ -> },
    val onDismissControlPanelHint: () -> Unit = {},
    val onAddBuiltInWidget: (com.example.data.BuiltInWidgetType, Int, Int) -> Unit = { _, _, _ -> },
    val onDuplicateWidget: (WidgetEntity) -> Unit = {},
    val onPickSystemWidget: () -> Unit = {},
    val onAddControlTile: (com.example.data.ControlTileType) -> Unit = {},
    val onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit = {},
    val onApplyWallpaperColors: () -> Unit = {},
    val onAddAppToHome: (AppInfo) -> Unit = {},
    val onDropExternalAppAt: (AppInfo, Int, Int, Int, Boolean, Int) -> Unit = { _, _, _, _, _, _ -> },
    val onCancelDrawerDrag: () -> Unit = {},
    val onOpenPageOverview: () -> Unit = {},
    val onOpenFeedPage: () -> Unit = {},
    val onTriggerIconGesture: (AppInfo, HomeItemEntity?, IconGestureAction, String?) -> Unit = { _, _, _, _ -> }
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: HomeScreenState,
    actions: HomeScreenActions
) {
    val settings = state.settings
    val appsByKey = state.appsByKey
    val homeItems = state.homeItems
    val folders = state.folders
    val widgets = state.widgets
    val isEditMode = state.isEditMode
    val movingItem = state.movingItem
    val openFolderId = state.openFolderId
    val notificationCounts = state.notificationCounts
    val iconOverrides = state.iconOverrides
    val placedStickers = state.placedStickers
    val privacyState = state.privacyState

    val onPageChanged = actions.onPageChanged
    val onSwipeUp = actions.onSwipeUp
    val onSwipeDown = actions.onSwipeDown
    val onToggleTorch = actions.onToggleTorch
    val onEnterEditMode = actions.onEnterEditMode
    val onExitEditMode = actions.onExitEditMode
    val onLaunchApp = actions.onLaunchApp
    val onOpenAppMenu = actions.onOpenAppMenu
    val onOpenFolder = actions.onOpenFolder
    val onCloseFolder = actions.onCloseFolder
    val onRenameFolder = actions.onRenameFolder
    val onRemoveAppFromFolder = actions.onRemoveAppFromFolder
    val onDropMovingAt = actions.onDropMovingAt
    val onAddPage = actions.onAddPage
    val onRemovePage = actions.onRemovePage
    val onUpdateGrid = actions.onUpdateGrid
    val onOpenOverlay = actions.onOpenOverlay
    val onShowMessage = actions.onShowMessage
    val onUpdatePlacedSticker = actions.onUpdatePlacedSticker
    val onRemovePlacedSticker = actions.onRemovePlacedSticker
    val onBatchMoveItems = actions.onBatchMoveItems
    val onBatchRemoveItems = actions.onBatchRemoveItems
    val onDismissControlPanelHint = actions.onDismissControlPanelHint

    val palette = LaunchTokens.palette
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val pageCount = settings.pageCount.coerceAtLeast(1)
    val pagerState = rememberPagerState(pageCount = { pageCount })
    val gestureMap = remember(settings.gestureMapJson) { deserializeGestureMap(settings.gestureMapJson) }
    val minSwipeDownPx = remember(density) { with(density) { 48.dp.toPx() } }
    val dragThreshold = remember(settings.gestureSensitivity, minSwipeDownPx) {
        val base = (135f - settings.gestureSensitivity.coerceIn(0f, 1f) * 85f)
        maxOf(minSwipeDownPx, base)
    }

    fun showDebugToast(msg: String) {
        Log.d("LaunchGesture", msg)
    }

    fun openLaunchControlPanel(splitLeft: Boolean = false) {
        Log.d("LaunchGesture", "Control Panel opened (splitLeft=$splitLeft)")
        if (splitLeft && settings.panelSplitMode) onOpenOverlay(ActiveOverlay.NOTIFICATIONS_PANEL)
        else onSwipeDown()
    }

    var batchSelectMode by remember(isEditMode) { mutableStateOf(false) }
    var selectedItemIds by remember(isEditMode) { mutableStateOf<Set<Long>>(emptySet()) }
    var selectedWidgetIds by remember(isEditMode) { mutableStateOf<Set<Long>>(emptySet()) }
    var expandedDockPanel by remember { mutableStateOf<DockPanelType?>(null) }
    var showGlassHomeMenu by remember { mutableStateOf(false) }
    var glassWidgetMenuTarget by remember { mutableStateOf<WidgetEntity?>(null) }

    androidx.activity.compose.BackHandler(enabled = expandedDockPanel != null) {
        expandedDockPanel = null
    }

    LaunchedEffect(settings.onlineCategoryLookupEnabled, state.allApps.size) {
        if (settings.onlineCategoryLookupEnabled && state.allApps.isNotEmpty()) {
            state.allApps.take(15).forEach { app ->
                OnlineCategoryLookup.lookupCategory(app.packageName, enabled = true)
            }
        }
    }

    fun dispatchGesture(binding: GestureBinding?) {
        val b = binding ?: return
        when (b.action) {
            GestureAction.DRAWER -> onSwipeUp()
            GestureAction.CONTROL_PANEL -> openLaunchControlPanel()
            GestureAction.NOTIFICATION_SHADE -> {
                if (settings.swipeDownAction == SwipeDownAction.NOTIFICATION_SHADE) {
                    PermissionHelper.expandNotificationShade(context, userExplicitlyRequested = true)
                }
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background.copy(alpha = settings.homeBgOpacity.coerceIn(0f, 1f)))
            .pointerInput(gestureMap, isEditMode, settings.lockLayout, settings.doubleTapControlPanel) {
                detectTapGestures(
                    onDoubleTap = {
                        if (!isEditMode) {
                            if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (settings.doubleTapControlPanel) {
                                showDebugToast("Gesture consumed")
                                openLaunchControlPanel()
                            } else {
                                dispatchGesture(gestureMap[GestureType.DOUBLE_TAP])
                            }
                        }
                    },
                    onLongPress = {
                        if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val lpAction = gestureMap[GestureType.LONG_PRESS]?.action
                        if (!isEditMode && settings.materialStyle != SurfaceMaterialStyle.STANDARD &&
                            (lpAction == null || lpAction == GestureAction.EDIT_MODE)
                        ) {
                            showGlassHomeMenu = true
                        } else {
                            dispatchGesture(gestureMap[GestureType.LONG_PRESS])
                        }
                    }
                )
            }
            // Intercept vertical swipes (>48dp downward) & two-finger swipe down on Initial pass above pager
            .pointerInput(
                gestureMap,
                minSwipeDownPx,
                dragThreshold,
                isEditMode,
                settings.swipeDownAction,
                settings.panelSplitMode,
                settings.twoFingerSwipeDownPanel,
                settings.twoFingerPrivateSpaceEnabled,
                settings.debugGestureToasts
            ) {
                if (!isEditMode) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val downX = down.position.x
                        var totalDx = 0f
                        var totalDy = 0f
                        var lockedHorizontal = false
                        var triggered = false
                        var seenTwoFingers = false
                        var twoFingerStartY = down.position.y
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            if (event.changes.size >= 2) {
                                if (!seenTwoFingers) {
                                    seenTwoFingers = true
                                    twoFingerStartY = event.changes.map { it.position.y }.average().toFloat()
                                }
                                val currentAvgY = event.changes.map { it.position.y }.average().toFloat()
                                if (!triggered && (settings.twoFingerPrivateSpaceEnabled || settings.twoFingerSwipeDownPanel) &&
                                    (currentAvgY - twoFingerStartY) > minSwipeDownPx
                                ) {
                                    triggered = true
                                    event.changes.forEach { it.consume() }
                                    if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showDebugToast("Gesture consumed")
                                    if (settings.twoFingerPrivateSpaceEnabled) {
                                        PrivateSpaceHelper.openPrivateSpace(context)
                                    } else {
                                        openLaunchControlPanel(splitLeft = downX < size.width / 2f)
                                    }
                                } else if (triggered) {
                                    event.changes.forEach { it.consume() }
                                }
                                if (event.changes.none { it.pressed }) break
                                continue
                            }
                            if (seenTwoFingers) {
                                if (event.changes.none { it.pressed }) break
                                continue
                            }
                            val change = event.changes.firstOrNull() ?: break
                            if (!change.pressed) break
                            val delta = change.positionChange()
                            totalDx += delta.x
                            totalDy += delta.y
                            if (!triggered && !lockedHorizontal) {
                                if (abs(totalDx) > 38f && abs(totalDx) > abs(totalDy) * 1.15f) {
                                    lockedHorizontal = true
                                } else if (totalDy > minSwipeDownPx && totalDy > abs(totalDx) * 1.25f) {
                                    triggered = true
                                    change.consume()
                                    if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when (settings.swipeDownAction) {
                                        SwipeDownAction.NOTHING -> Unit
                                        SwipeDownAction.NOTIFICATION_SHADE -> {
                                            showDebugToast("Gesture consumed")
                                            PermissionHelper.expandNotificationShade(context, userExplicitlyRequested = true)
                                        }
                                        SwipeDownAction.CONTROL_PANEL -> {
                                            val swipeDownBinding = gestureMap[GestureType.SWIPE_DOWN]
                                            if (swipeDownBinding?.action != GestureAction.NOTHING) {
                                                showDebugToast("Gesture consumed")
                                                openLaunchControlPanel(splitLeft = downX < size.width / 2f)
                                            }
                                        }
                                    }
                                } else if (totalDy < -dragThreshold && abs(totalDy) > abs(totalDx) * 1.35f) {
                                    triggered = true
                                    change.consume()
                                    if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    dispatchGesture(gestureMap[GestureType.SWIPE_UP])
                                }
                            } else if (triggered) {
                                change.consume()
                            }
                        }
                    }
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
        DotGridBackground(
            modifier = Modifier.fillMaxSize(),
            dotColor = palette.dotSubtle.copy(alpha = settings.dotGridOpacity.coerceIn(0f, 1f)),
            spacing = settings.dotGridSpacingDp.coerceIn(10, 40).dp
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp)
        ) {
            // Top Nothing-style mono status line (carrier left, BT/Wi-Fi/signal/pill battery right)
            if (settings.showTopStatusLine && !isEditMode && movingItem == null) {
                NothingStatusLine(
                    liveState = state.liveState,
                    settings = settings
                )
            }
            // Subtle top utility strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (state.drawerDragApp != null) {
                    FrostedCard(
                        cornerRadius = 50.dp,
                        borderColor = palette.accent,
                        backgroundColor = palette.frostedSheet,
                        onClick = { actions.onCancelDrawerDrag() }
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
                                text = "TAP A SLOT TO DROP ${state.drawerDragApp.label.uppercase().take(12)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.onSurface
                            )
                        }
                    }
                } else if (movingItem != null) {
                    FrostedCard(
                        cornerRadius = 50.dp,
                        borderColor = palette.accent,
                        backgroundColor = palette.frostedSheet,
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
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }

                // Centered dot-handle inside safe area to open Launch's Control Panel without triggering system shade
                if (settings.showPullHandle && !isEditMode && movingItem == null) {
                    var handleDrag by remember { mutableFloatStateOf(0f) }
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .width(96.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                openLaunchControlPanel()
                            }
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { handleDrag = 0f },
                                    onDragEnd = {
                                        if (handleDrag > 20f) {
                                            if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            showDebugToast("Gesture consumed")
                                            openLaunchControlPanel()
                                        }
                                        handleDrag = 0f
                                    },
                                    onVerticalDrag = { _, dy -> handleDrag += dy }
                                )
                            }
                            .testTag("control_panel_pull_handle"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(3) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(palette.onSurface.copy(alpha = 0.42f))
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (privacyState.anyActive && !isEditMode) {
                        PrivacyDotsBadge(privacyState = privacyState)
                    }
                    if (isEditMode) {
                        MonoPillChip(
                            label = "Pages",
                            selected = false,
                            onClick = actions.onOpenPageOverview,
                            modifier = Modifier.testTag("edit_page_overview_button")
                        )
                        MonoPillChip(
                            label = if (batchSelectMode) "Select ●" else "Select",
                            selected = batchSelectMode,
                            useAccent = batchSelectMode,
                            onClick = {
                                batchSelectMode = !batchSelectMode
                                if (!batchSelectMode) {
                                    selectedItemIds = emptySet()
                                    selectedWidgetIds = emptySet()
                                }
                            },
                            modifier = Modifier.testTag("edit_batch_select_button")
                        )
                        MonoPillChip(
                            label = "Done",
                            selected = true,
                            useAccent = true,
                            onClick = onExitEditMode,
                            modifier = Modifier.testTag("edit_done_button")
                        )
                    } else {
                        IconButton(
                            onClick = { openLaunchControlPanel() },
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

            // Short Control Panel gesture onboarding card (dismissible)
            AnimatedVisibility(visible = !settings.controlPanelHintDismissed && !isEditMode && movingItem == null) {
                FrostedCard(
                    cornerRadius = 20.dp,
                    backgroundColor = palette.frostedCard,
                    borderColor = palette.frostedOutline,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("control_panel_onboarding_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(palette.accent)
                        )
                        Text(
                            text = "Swipe down from just below the status bar to open Launch's Control Panel. Swipes that start at the very top edge open the system panel.",
                            fontFamily = GeistFontFamily,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            color = palette.onSurface.copy(alpha = 0.88f),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissControlPanelHint,
                            modifier = Modifier.testTag("dismiss_control_panel_hint_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Dismiss hint",
                                tint = palette.muted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Swipeable home pages with 120Hz draw-phase transitions (offset read inside graphicsLayer)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
            HorizontalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val pageItems = remember(homeItems, page) {
                    homeItems.filter { !it.isDock && it.page == page }
                }
                val pageWidgets = remember(widgets, page) {
                    widgets.filter { it.page == page }
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .let { m ->
                            val bgHex = state.extras.perPageBgHex[page]
                            if (bgHex != null) m.background(Color(bgHex).copy(alpha = 0.25f)) else m
                        }
                        .graphicsLayer {
                            if (!settings.performanceMode && !settings.reduceMotion && settings.pageTransitionStyle != PageTransitionStyle.SLIDE) {
                                val offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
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
                                    PageTransitionStyle.CUBE -> {
                                        rotationY = (offset * -28f).coerceIn(-45f, 45f)
                                        cameraDistance = 12f * this.size.width.coerceAtLeast(1f) / 100f
                                        alpha = (1f - offset.absoluteValue * 0.45f).coerceIn(0.4f, 1f)
                                    }
                                }
                            }
                            if (settings.wallpaperParallaxEnabled && !settings.reduceMotion) {
                                val offset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                translationX += -offset * 12f
                            }
                        }
                ) {
                    HomePageGrid(
                        page = page,
                        pageItems = pageItems,
                        pageWidgets = pageWidgets,
                        state = state,
                        actions = actions,
                        batchSelectMode = batchSelectMode,
                        selectedItemIds = selectedItemIds,
                        selectedWidgetIds = selectedWidgetIds,
                        onToggleSelectItem = { id ->
                            selectedItemIds = if (id in selectedItemIds) selectedItemIds - id else selectedItemIds + id
                        },
                        onToggleSelectWidget = { id ->
                            selectedWidgetIds = if (id in selectedWidgetIds) selectedWidgetIds - id else selectedWidgetIds + id
                        },
                        onLongPressWidget = { w ->
                            if (settings.materialStyle != SurfaceMaterialStyle.STANDARD) {
                                glassWidgetMenuTarget = w
                            } else {
                                actions.onEditWidget(w.id)
                            }
                        }
                    )

                    // Placed Collector Stickers overlay for this page
                    val pageStickers = remember(placedStickers, page) {
                        placedStickers.filter { it.page == page }
                    }
                    if (pageStickers.isNotEmpty()) {
                        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                            val maxW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
                            val maxH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
                            pageStickers.forEach { st ->
                                val bmp by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(initialValue = null, key1 = st.filePath) {
                                    value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                        runCatching { BitmapFactory.decodeFile(st.filePath) }.getOrNull()
                                    }
                                }
                                val stickerBmp = bmp
                                if (stickerBmp != null) {
                                    var curX by remember(st.instanceId, st.xFraction) { mutableFloatStateOf(st.xFraction) }
                                    var curY by remember(st.instanceId, st.yFraction) { mutableFloatStateOf(st.yFraction) }
                                    var curScale by remember(st.instanceId, st.scale) { mutableFloatStateOf(st.scale) }
                                    var curRot by remember(st.instanceId, st.rotationDeg) { mutableFloatStateOf(st.rotationDeg) }
                                    val basePx = with(androidx.compose.ui.platform.LocalDensity.current) { 116.dp.toPx() }
                                    Box(
                                        modifier = Modifier
                                            .offset {
                                                IntOffset(
                                                    (curX * maxW - basePx / 2f).roundToInt(),
                                                    (curY * maxH - basePx / 2f).roundToInt()
                                                )
                                            }
                                            .size(116.dp)
                                            .graphicsLayer {
                                                scaleX = curScale
                                                scaleY = curScale
                                                rotationZ = curRot
                                            }
                                            .then(
                                                if (isEditMode) {
                                                    Modifier.pointerInput(st.instanceId) {
                                                        detectTransformGestures { _, pan, zoom, rotation ->
                                                            curX = (curX + pan.x / maxW).coerceIn(0.05f, 0.95f)
                                                            curY = (curY + pan.y / maxH).coerceIn(0.05f, 0.95f)
                                                            curScale = (curScale * zoom).coerceIn(0.45f, 2.4f)
                                                            curRot = (curRot + rotation) % 360f
                                                            onUpdatePlacedSticker(
                                                                st.copy(
                                                                    xFraction = curX,
                                                                    yFraction = curY,
                                                                    scale = curScale,
                                                                    rotationDeg = curRot
                                                                )
                                                            )
                                                        }
                                                    }
                                                } else Modifier
                                            )
                                    ) {
                                        Image(
                                            bitmap = stickerBmp.asImageBitmap(),
                                            contentDescription = "Collector sticker",
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        if (isEditMode) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(palette.inverseSurface)
                                                    .clickable { onRemovePlacedSticker(st.instanceId) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Close,
                                                    contentDescription = "Remove sticker",
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(14.dp)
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
                // Collapse expanded dock panel only when tapping outside (over the pager area)
                if (expandedDockPanel != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                indication = null
                            ) { expandedDockPanel = null }
                    )
                }
            }

            // Batch Editing Bar when multi-selecting items/widgets in Edit Mode
            AnimatedVisibility(visible = isEditMode && batchSelectMode && (selectedItemIds.isNotEmpty() || selectedWidgetIds.isNotEmpty())) {
                FlatCard(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    cornerRadius = 22.dp,
                    borderColor = palette.accent,
                    backgroundColor = palette.inverseSurface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${selectedItemIds.size + selectedWidgetIds.size} SEL",
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.onInverseSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            MonoPillChip("◀", selected = false, onClick = {
                                onBatchMoveItems(selectedItemIds, -1)
                            })
                            MonoPillChip("▶", selected = false, onClick = {
                                onBatchMoveItems(selectedItemIds, 1)
                            })
                            MonoPillChip("Remove", selected = true, useAccent = true, onClick = {
                                onBatchRemoveItems(selectedItemIds, selectedWidgetIds)
                                selectedItemIds = emptySet()
                                selectedWidgetIds = emptySet()
                            })
                        }
                    }
                }
            }

            // Frosted Edit Mode Bottom Sheet (slides up with spring animation)
            AnimatedVisibility(
                visible = isEditMode,
                enter = androidx.compose.animation.slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
                ) + fadeIn(),
                exit = androidx.compose.animation.slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                ) + fadeOut()
            ) {
                HomeEditSheet(
                    settings = settings,
                    currentPage = pagerState.currentPage,
                    torchOn = state.torchOn,
                    allApps = state.allApps,
                    onAddAppToHome = actions.onAddAppToHome,
                    onAddPage = onAddPage,
                    onRemovePage = onRemovePage,
                    onAddWidget = actions.onAddBuiltInWidget,
                    onPickSystemWidget = actions.onPickSystemWidget,
                    onToggleTorch = onToggleTorch,
                    onAddControlTile = actions.onAddControlTile,
                    onUpdateSettings = actions.onUpdateSettings,
                    onApplyWallpaperColors = actions.onApplyWallpaperColors,
                    onOpenOverlay = onOpenOverlay,
                    onShowMessage = onShowMessage,
                    onClose = onExitEditMode
                )
            }

            if (!isEditMode) {
                // Clean page indicator dots directly above the dock (active white, others faded)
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
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .size(if (selected) 7.dp else 5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) palette.onSurface
                                            else palette.onSurface.copy(alpha = 0.28f)
                                        )
                                )
                            }
                        }
                        PageIndicatorStyle.LINE -> {
                            repeat(pageCount) { index ->
                                val selected = index == pagerState.currentPage
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .width(22.dp)
                                        .height(3.dp)
                                        .clip(CircleShape)
                                        .background(if (selected) palette.onSurface else palette.onSurface.copy(alpha = 0.25f))
                                )
                            }
                        }
                        PageIndicatorStyle.NUMBER -> {
                            Text(
                                text = "${pagerState.currentPage + 1} / $pageCount",
                                fontFamily = GeistMonoFontFamily,
                                fontSize = 11.sp,
                                letterSpacing = 0.7.sp,
                                color = palette.muted
                            )
                        }
                        PageIndicatorStyle.HIDDEN -> Unit
                    }
                }
            }

            // 4-circle Dock (optionally hidden on chosen pages + Advanced Dock modes/panels)
            val dockHiddenPages = remember(settings.dockHiddenPagesCsv) {
                settings.dockHiddenPagesCsv.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
            }
            val showDockHere = pagerState.currentPage !in dockHiddenPages
            LaunchedEffect(showDockHere) {
                if (!showDockHere) expandedDockPanel = null
            }
            if (showDockHere) {
                AdvancedDockExtras(
                    settings = settings,
                    weather = state.weather,
                    batteryInfo = state.batteryInfo,
                    media = state.media,
                    isInteracting = pagerState.isScrollInProgress,
                    onOpenSearch = onSwipeUp,
                    onRefreshWeather = actions.onRefreshWeather,
                    expandedPanel = expandedDockPanel,
                    onSelectPanel = { expandedDockPanel = it }
                )
                val dockItemsMemo = remember(homeItems) { homeItems.filter { it.isDock } }
                HomeDock(
                    settings = settings,
                    dockItems = dockItemsMemo,
                    appsByKey = appsByKey,
                    notificationCounts = notificationCounts,
                    iconOverrides = iconOverrides,
                    isMoving = movingItem != null || state.drawerDragApp != null,
                    extras = state.extras,
                    onLaunchApp = onLaunchApp,
                    onOpenAppMenu = onOpenAppMenu,
                    onTriggerIconGesture = actions.onTriggerIconGesture,
                    onDropDockSlot = { slot ->
                        val ext = state.drawerDragApp
                        if (ext != null) actions.onDropExternalAppAt(ext, 0, 0, slot, true, slot)
                        else onDropMovingAt(0, 0, slot, true, slot)
                    }
                )
            }

            // Below dock: frosted pill search bar (magnifier left, "Search" centered in Geist)
            if (settings.showHomeSearchPill && !isEditMode) {
                Spacer(Modifier.height(10.dp))
                FrostedCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("home_search_pill"),
                    cornerRadius = 50.dp,
                    backgroundColor = palette.frostedCard,
                    borderColor = palette.frostedOutline,
                    outlineWidth = 1.dp,
                    onClick = onSwipeUp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = "Search apps",
                            tint = palette.onSurface.copy(alpha = 0.72f),
                            modifier = Modifier
                                .size(20.dp)
                                .align(Alignment.CenterStart)
                        )
                        Text(
                            text = "Search",
                            fontFamily = GeistFontFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Normal,
                            color = palette.onSurface.copy(alpha = 0.78f),
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }
            }

            // Built-in Launch bottom gesture bar (swipe up = drawer, down = control panel, left/right = page, double-tap = lock)
            if (settings.showGesturePill && !isEditMode) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .pointerInput(gestureMap, pageCount) {
                            detectTapGestures(
                                onDoubleTap = {
                                    if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    dispatchGesture(gestureMap[GestureType.DOUBLE_TAP])
                                }
                            )
                        }
                        .pointerInput(pageCount, pagerState.currentPage, dragThreshold) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                var dx = 0f
                                var dy = 0f
                                var fired = false
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val ch = ev.changes.firstOrNull() ?: break
                                    if (!ch.pressed) break
                                    val d = ch.positionChange()
                                    dx += d.x
                                    dy += d.y
                                    if (!fired) {
                                        if (abs(dy) > 36f && abs(dy) > abs(dx) * 1.2f) {
                                            fired = true
                                            ch.consume()
                                            if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            if (dy < 0f) onSwipeUp() else onSwipeDown()
                                        } else if (abs(dx) > 48f && abs(dx) > abs(dy) * 1.2f) {
                                            fired = true
                                            ch.consume()
                                            val target = if (dx < 0f) {
                                                if (settings.infinitePageScrollEnabled && pagerState.currentPage == pageCount - 1) 0
                                                else (pagerState.currentPage + 1).coerceAtMost(pageCount - 1)
                                            } else {
                                                if (settings.feedPageEnabled && pagerState.currentPage == 0) {
                                                    actions.onOpenFeedPage()
                                                    -1
                                                } else if (settings.infinitePageScrollEnabled && pagerState.currentPage == 0) {
                                                    pageCount - 1
                                                } else {
                                                    (pagerState.currentPage - 1).coerceAtLeast(0)
                                                }
                                            }
                                            if (target >= 0 && target != pagerState.currentPage) {
                                                if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                scope.launch { pagerState.animateScrollToPage(target) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        .testTag("launch_gesture_bar"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(108.dp)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(palette.onSurface.copy(alpha = 0.36f))
                    )
                }
            } else {
                Spacer(Modifier.height(6.dp))
            }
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
                    customBgColor = state.extras.folderBgColorHex[activeFolder.id]?.let { Color(it) },
                    customTitleColor = state.extras.folderTitleColorHex[activeFolder.id]?.let { Color(it) },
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

        // Dedicated invisible 24dp gesture strip directly below the status bar for reliable Control Panel pull
        if (!isEditMode && movingItem == null && openFolderId == null && settings.swipeDownAction == SwipeDownAction.CONTROL_PANEL) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .fillMaxWidth()
                    .height(24.dp)
                    .pointerInput(settings.panelSplitMode, settings.debugGestureToasts) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var dy = 0f
                            var fired = false
                            while (true) {
                                val ev = awaitPointerEvent()
                                val ch = ev.changes.firstOrNull() ?: break
                                if (!ch.pressed) break
                                dy += ch.positionChange().y
                                if (!fired && dy > 22f) {
                                    fired = true
                                    ch.consume()
                                    if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    showDebugToast("Gesture consumed")
                                    openLaunchControlPanel(splitLeft = down.position.x < size.width / 2f)
                                } else if (fired) {
                                    ch.consume()
                                }
                            }
                        }
                    }
                    .testTag("top_edge_control_panel_strip")
            )
        }

        if (showGlassHomeMenu && settings.materialStyle != SurfaceMaterialStyle.STANDARD) {
            GlassMenuDialog(
                title = "Home",
                subtitle = settings.materialStyle.label,
                items = listOf(
                    GlassMenuItem(Icons.Outlined.Widgets, "Widgets") { onOpenOverlay(ActiveOverlay.WIDGET_PICKER) },
                    GlassMenuItem(Icons.Outlined.Wallpaper, "Wallpaper") { onOpenOverlay(ActiveOverlay.WALLPAPER) },
                    GlassMenuItem(Icons.Outlined.Edit, "Edit home") { onEnterEditMode() },
                    GlassMenuItem(Icons.Outlined.GridView, "Page overview") { actions.onOpenPageOverview() },
                    GlassMenuItem(Icons.Outlined.Settings, "Settings") { onOpenOverlay(ActiveOverlay.SETTINGS) },
                    GlassMenuItem(Icons.Outlined.Info, "Privacy") { onOpenOverlay(ActiveOverlay.PRIVACY) }
                ),
                onDismiss = { showGlassHomeMenu = false }
            )
        }

        val gwTarget = glassWidgetMenuTarget
        if (gwTarget != null && settings.materialStyle != SurfaceMaterialStyle.STANDARD) {
            val wTitle = gwTarget.builtInType?.let {
                runCatching { com.example.data.BuiltInWidgetType.valueOf(it).label }.getOrNull()
            } ?: "Widget"
            GlassMenuDialog(
                title = wTitle,
                subtitle = "${gwTarget.colSpan}×${gwTarget.rowSpan} widget",
                items = listOf(
                    GlassMenuItem(Icons.Outlined.Tune, "Customize") { actions.onEditWidget(gwTarget.id) },
                    GlassMenuItem(Icons.Outlined.Add, "Duplicate") { actions.onDuplicateWidget(gwTarget) },
                    GlassMenuItem(Icons.Outlined.DeleteOutline, "Remove", destructive = true) { actions.onRemoveWidget(gwTarget) }
                ),
                onDismiss = { glassWidgetMenuTarget = null }
            )
        }
    }
}

@Composable
private fun HomePageGrid(
    page: Int,
    pageItems: List<HomeItemEntity>,
    pageWidgets: List<WidgetEntity>,
    state: HomeScreenState,
    actions: HomeScreenActions,
    batchSelectMode: Boolean,
    selectedItemIds: Set<Long>,
    selectedWidgetIds: Set<Long>,
    onToggleSelectItem: (Long) -> Unit,
    onToggleSelectWidget: (Long) -> Unit,
    onLongPressWidget: (WidgetEntity) -> Unit = { actions.onEditWidget(it.id) }
) {
    val settings = state.settings
    val widgetConfigs = state.widgetConfigs
    val appsByKey = state.appsByKey
    val folders = state.folders
    val notificationCounts = state.notificationCounts
    val iconOverrides = state.iconOverrides
    val isEditMode = state.isEditMode
    val movingItem = state.movingItem
    val weather = state.weather
    val batteryInfo = state.batteryInfo
    val todos = state.todos
    val noteText = state.noteText
    val pinnedNotes = state.pinnedNotes
    val stopwatchElapsedMs = state.stopwatchElapsedMs
    val stopwatchRunning = state.stopwatchRunning
    val stopwatchLaps = state.stopwatchLaps
    val stepsCount = state.stepsCount
    val media = state.media
    val appWidgetHost = state.appWidgetHost
    val awayState = state.awayState
    val captures = state.captures

    val onLaunchApp = actions.onLaunchApp
    val onOpenAppMenu = actions.onOpenAppMenu
    val onOpenFolder = actions.onOpenFolder
    val onDropMovingAt: (Int, Int) -> Unit = { r, c ->
        val ext = state.drawerDragApp
        if (ext != null) actions.onDropExternalAppAt(ext, page, r, c, false, -1)
        else actions.onDropMovingAt(page, r, c, false, -1)
    }
    val isPlacingAny = movingItem != null || state.drawerDragApp != null
    val onRemoveHomeItem = actions.onRemoveHomeItem
    val onEditWidget = actions.onEditWidget
    val onResizeWidget = actions.onResizeWidget
    val onRemoveWidget = actions.onRemoveWidget
    val onOpenAwayTime: () -> Unit = { actions.onOpenOverlay(ActiveOverlay.AWAY_TIME) }
    val onOpenCapture: () -> Unit = { actions.onOpenOverlay(ActiveOverlay.CAPTURE) }

    val palette = LaunchTokens.palette
    val fullWidthWidgets = remember(pageWidgets, settings.gridColumns) {
        pageWidgets.filter { it.colSpan >= settings.gridColumns.coerceAtMost(4) }
    }
    val halfWidgets = remember(pageWidgets, settings.gridColumns) {
        pageWidgets.filter { it.colSpan < settings.gridColumns.coerceAtMost(4) }
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Render widgets cleanly at the top section of the page
        if (pageWidgets.isNotEmpty()) {

            fullWidthWidgets.forEach { widget ->
                val isSelected = widget.id in selectedWidgetIds
                WidgetContainerCard(
                    widget = widget,
                    style = widgetConfigs[widget.id] ?: WidgetStyleConfig(
                        fontChoice = settings.widgetFont,
                        bgStyle = settings.widgetDefaultBgStyle,
                        bgOpacity = settings.widgetTransparency,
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
                    awayState = awayState,
                    captures = captures,
                    callbacks = WidgetCallbacks(
                        onLongPressEdit = {
                            if (batchSelectMode) onToggleSelectWidget(widget.id)
                            else onLongPressWidget(widget)
                        },
                        onResize = { dc, dr -> onResizeWidget(widget, dc, dr) },
                        onDuplicate = { actions.onDuplicateWidget(widget) },
                        onRemove = { onRemoveWidget(widget) },
                        onRefreshWeather = actions.onRefreshWeather,
                        onAddTodo = actions.onAddTodo,
                        onToggleTodo = actions.onToggleTodo,
                        onDeleteTodo = actions.onDeleteTodo,
                        onMoveTodo = actions.onMoveTodo,
                        onSaveNote = actions.onSaveNote,
                        onSavePinnedNote = actions.onSavePinnedNote,
                        onToggleStopwatch = actions.onToggleStopwatch,
                        onResetStopwatch = actions.onResetStopwatch,
                        onLapStopwatch = actions.onLapStopwatch,
                        onOpenAwayTime = onOpenAwayTime,
                        onOpenCapture = onOpenCapture
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (batchSelectMode) {
                                Modifier
                                    .border(
                                        if (isSelected) 2.dp else 1.dp,
                                        if (isSelected) palette.accent else palette.outline,
                                        RoundedCornerShape(settings.cornerRadiusDp.dp)
                                    )
                                    .clickable { onToggleSelectWidget(widget.id) }
                            } else Modifier
                        ),
                    stackWidgetTypesCsv = state.extras.stackWidgetTypesCsv[widget.id]
                )
            }

            if (halfWidgets.isNotEmpty()) {
                halfWidgets.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { widget ->
                            val isSelected = widget.id in selectedWidgetIds
                            WidgetContainerCard(
                                widget = widget,
                                style = widgetConfigs[widget.id] ?: WidgetStyleConfig(
                                    fontChoice = settings.widgetFont,
                                    bgStyle = settings.widgetDefaultBgStyle,
                                    bgOpacity = settings.widgetTransparency,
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
                                awayState = awayState,
                                captures = captures,
                                callbacks = WidgetCallbacks(
                                    onLongPressEdit = {
                                        if (batchSelectMode) onToggleSelectWidget(widget.id)
                                        else onLongPressWidget(widget)
                                    },
                                    onResize = { dc, dr -> onResizeWidget(widget, dc, dr) },
                                    onDuplicate = { actions.onDuplicateWidget(widget) },
                                    onRemove = { onRemoveWidget(widget) },
                                    onRefreshWeather = actions.onRefreshWeather,
                                    onAddTodo = actions.onAddTodo,
                                    onToggleTodo = actions.onToggleTodo,
                                    onDeleteTodo = actions.onDeleteTodo,
                                    onMoveTodo = actions.onMoveTodo,
                                    onSaveNote = actions.onSaveNote,
                                    onSavePinnedNote = actions.onSavePinnedNote,
                                    onToggleStopwatch = actions.onToggleStopwatch,
                                    onResetStopwatch = actions.onResetStopwatch,
                                    onLapStopwatch = actions.onLapStopwatch,
                                    onOpenAwayTime = onOpenAwayTime,
                                    onOpenCapture = onOpenCapture
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (batchSelectMode) {
                                            Modifier
                                                .border(
                                                    if (isSelected) 2.dp else 1.dp,
                                                    if (isSelected) palette.accent else palette.outline,
                                                    RoundedCornerShape(settings.cornerRadiusDp.dp)
                                                )
                                                .clickable { onToggleSelectWidget(widget.id) }
                                        } else Modifier
                                    ),
                                stackWidgetTypesCsv = state.extras.stackWidgetTypesCsv[widget.id]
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
                        val isBatchSelected = item != null && item.id in selectedItemIds
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(if (settings.showLabelsOnHome) 82.dp else 68.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .then(
                                    if (isBatchSelected) {
                                        Modifier.border(2.dp, palette.accent, RoundedCornerShape(20.dp))
                                    } else if (isPlacingAny || isEditMode) {
                                        Modifier.border(
                                            1.dp,
                                            if (isPlacingAny) palette.accent.copy(alpha = 0.72f) else palette.outline.copy(alpha = 0.45f),
                                            RoundedCornerShape(20.dp)
                                        )
                                    } else Modifier
                                )
                                .clickable(enabled = isPlacingAny || (batchSelectMode && item != null)) {
                                    if (batchSelectMode && item != null) onToggleSelectItem(item.id)
                                    else onDropMovingAt(r, c)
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
                                    onLaunchApp = { app ->
                                        if (batchSelectMode) onToggleSelectItem(item.id)
                                        else onLaunchApp(app)
                                    },
                                    onOpenAppMenu = onOpenAppMenu,
                                    onOpenFolder = { fid ->
                                        if (batchSelectMode) onToggleSelectItem(item.id)
                                        else onOpenFolder(fid)
                                    },
                                    onRemove = { onRemoveHomeItem(item) },
                                    extras = state.extras,
                                    onTapWhileMoving = {
                                        if (batchSelectMode) onToggleSelectItem(item.id)
                                        else onDropMovingAt(r, c)
                                    },
                                    isMoving = isPlacingAny,
                                    onTriggerIconGesture = actions.onTriggerIconGesture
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
                                isMoving = movingItem != null,
                                extras = state.extras,
                                onTriggerIconGesture = actions.onTriggerIconGesture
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
    isMoving: Boolean,
    extras: LauncherExtrasState = LauncherExtrasState(),
    onTriggerIconGesture: (AppInfo, HomeItemEntity?, IconGestureAction, String?) -> Unit = { _, _, _, _ -> }
) {
    val palette = LaunchTokens.palette
    val haptics = LocalHapticFeedback.current
    val iconSize = settings.iconSizeDp.dp
    val customLabelColor = settings.homeLabelColorHex?.let { Color(it) } ?: palette.onSurface

    if (item.itemType == "FOLDER" && item.folderId != null) {
        val folder = folders.firstOrNull { it.id == item.folderId } ?: return
        val folderApps = folder.appKeysCsv.split(",")
            .mapNotNull { appsByKey[it.trim()] }
        val badgeSum = folderApps.sumOf { notificationCounts[it.packageName] ?: 0 }
        val folderBg = extras.folderBgColorHex[folder.id]?.let { Color(it) } ?: palette.frostedCard
        val folderTitleColor = extras.folderTitleColorHex[folder.id]?.let { Color(it) } ?: customLabelColor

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
            val folderShape = if (settings.folderStyle == FolderStyle.LARGE_PREVIEW) RoundedCornerShape(18.dp) else CircleShape
            Box(
                modifier = Modifier
                    .size(if (settings.folderStyle == FolderStyle.LARGE_PREVIEW) iconSize + 10.dp else iconSize + 4.dp)
                    .clip(folderShape)
                    .background(folderBg)
                    .border(1.dp, palette.frostedOutline, folderShape)
                    .padding(6.dp),
                contentAlignment = Alignment.Center
            ) {
                when (settings.folderStyle) {
                    FolderStyle.STACK -> {
                        folderApps.take(3).reversed().forEachIndexed { idx, app ->
                            Box(
                                modifier = Modifier
                                    .offset(x = ((idx - 1) * 4).dp, y = ((1 - idx) * 3).dp)
                            ) {
                                LaunchAppIcon(
                                    bitmap = app.icon,
                                    label = app.label,
                                    size = iconSize - 16.dp,
                                    monochrome = settings.monochromeIcons,
                                    monochromeGlyph = app.monochromeGlyph,
                                    overrideCode = iconOverrides[app.key],
                                    showNotificationBadge = false
                                )
                            }
                        }
                    }
                    FolderStyle.LARGE_PREVIEW -> {
                        folderApps.firstOrNull()?.let { lead ->
                            LaunchAppIcon(
                                bitmap = lead.icon,
                                label = lead.label,
                                size = iconSize - 4.dp,
                                monochrome = settings.monochromeIcons,
                                monochromeGlyph = lead.monochromeGlyph,
                                overrideCode = iconOverrides[lead.key],
                                showNotificationBadge = false
                            )
                        }
                    }
                    FolderStyle.GRID -> {
                        // Center 2x3 tiny dots
                        Column(
                            verticalArrangement = Arrangement.spacedBy(2.5.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            repeat(3) {
                                Row(horizontalArrangement = Arrangement.spacedBy(2.5.dp)) {
                                    repeat(2) {
                                        Box(
                                            modifier = Modifier
                                                .size(2.5.dp)
                                                .clip(CircleShape)
                                                .background(palette.onSurface.copy(alpha = 0.45f))
                                        )
                                    }
                                }
                            }
                        }
                        val positions = listOf(
                            Alignment.TopStart,
                            Alignment.TopEnd,
                            Alignment.CenterStart,
                            Alignment.CenterEnd,
                            Alignment.BottomStart,
                            Alignment.BottomEnd
                        )
                        positions.forEachIndexed { idx, align ->
                            val app = folderApps.getOrNull(idx)
                            if (app != null) {
                                Box(modifier = Modifier.align(align).padding(1.dp)) {
                                    LaunchAppIcon(
                                        bitmap = app.icon,
                                        label = app.label,
                                        size = (iconSize - 18.dp) / 2.2f,
                                        monochrome = settings.monochromeIcons,
                                        monochromeGlyph = app.monochromeGlyph,
                                        overrideCode = iconOverrides[app.key],
                                        showNotificationBadge = false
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
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(settings.notificationBadgeColorHex?.let { Color(it) } ?: palette.badgeDefault)
                            .border(1.5.dp, palette.background, CircleShape)
                    )
                }
            }
            if (settings.showLabelsOnHome) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = folder.name,
                    fontFamily = GeistFontFamily,
                    fontSize = settings.labelSizeSp.coerceIn(9, 15).sp,
                    color = folderTitleColor,
                    maxLines = settings.homeLabelMaxLines.coerceIn(1, 2),
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    } else {
        val app = appsByKey[item.appKey] ?: return
        val appExtra = extras.appConfigs[app.key]
        val displayLabel = appExtra?.customLabel ?: app.label
        val count = notificationCounts[app.packageName] ?: 0
        val badgeColor = settings.notificationBadgeColorHex?.let { Color(it) } ?: palette.badgeDefault
        val isCalendarApp = settings.dynamicCalendarIconEnabled &&
            (app.packageName.contains("calendar", true) || app.label.contains("calendar", true))
        val isClockApp = settings.dynamicClockIconEnabled &&
            (app.packageName.contains("clock", true) || app.packageName.contains("deskclock", true) || app.label.equals("clock", true))
        val todayNum = remember(isCalendarApp) {
            if (isCalendarApp) Calendar.getInstance().get(Calendar.DAY_OF_MONTH).toString() else null
        }
        val clockTime = remember(isClockApp) {
            if (isClockApp) {
                val c = Calendar.getInstance()
                String.format("%02d:%02d", c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE))
            } else null
        }
        Box(contentAlignment = Alignment.TopEnd) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .iconVerticalSwipeGesture(
                        enabled = settings.iconSwipeGesturesEnabled && !isMoving && !isEditMode,
                        swipeUpAction = appExtra?.swipeUpAction ?: IconGestureAction.NONE,
                        swipeDownAction = appExtra?.swipeDownAction ?: IconGestureAction.NONE,
                        onSwipeUp = {
                            if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTriggerIconGesture(app, item, appExtra?.swipeUpAction ?: IconGestureAction.NONE, appExtra?.swipeUpTarget)
                        },
                        onSwipeDown = {
                            if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTriggerIconGesture(app, item, appExtra?.swipeDownAction ?: IconGestureAction.NONE, appExtra?.swipeDownTarget)
                        }
                    )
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
                Box(contentAlignment = Alignment.Center) {
                    LaunchAppIcon(
                        bitmap = app.icon,
                        label = displayLabel,
                        size = iconSize,
                        monochrome = settings.monochromeIcons,
                        monochromeGlyph = app.monochromeGlyph,
                        overrideCode = iconOverrides[app.key],
                        notificationCount = count,
                        showNotificationBadge = settings.showNotificationDots,
                        isWorkProfile = app.isWorkProfile,
                        iconShape = settings.iconShape,
                        badgeStyle = settings.notificationBadgeStyle,
                        badgeColor = badgeColor
                    )
                    if (todayNum != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 2.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.inverseSurface)
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                        ) {
                            Text(todayNum, fontSize = 8.sp, fontWeight = FontWeight.Bold, color = palette.onInverseSurface)
                        }
                    } else if (clockTime != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 2.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(palette.inverseSurface)
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                        ) {
                            Text(clockTime, fontSize = 7.sp, fontFamily = GeistMonoFontFamily, color = palette.onInverseSurface)
                        }
                    }
                }
                if (settings.showLabelsOnHome) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = displayLabel,
                        fontFamily = settings.labelFont.toFontFamily(),
                        fontSize = settings.labelSizeSp.coerceIn(9, 15).sp,
                        color = customLabelColor,
                        maxLines = settings.homeLabelMaxLines.coerceIn(1, 2),
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .padding(horizontal = 2.dp)
                            .then(
                                if (settings.homeLabelOutlineEnabled) Modifier
                                    .border(0.5.dp, palette.outline, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                else Modifier
                            )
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
                        contentDescription = "Remove $displayLabel",
                        tint = palette.onInverseSurface,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

private fun Modifier.iconVerticalSwipeGesture(
    enabled: Boolean,
    swipeUpAction: IconGestureAction,
    swipeDownAction: IconGestureAction,
    onSwipeUp: () -> Unit,
    onSwipeDown: () -> Unit
): Modifier {
    if (!enabled || (swipeUpAction == IconGestureAction.NONE && swipeDownAction == IconGestureAction.NONE)) {
        return this
    }
    return this.then(
        Modifier.pointerInput(enabled, swipeUpAction, swipeDownAction) {
            val thresholdPx = 24.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                var totalDx = 0f
                var totalDy = 0f
                var fired = false
                var decidedHorizontal = false
                while (true) {
                    val ev = awaitPointerEvent(PointerEventPass.Main)
                    val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                    if (!ch.pressed) break
                    val delta = ch.positionChange()
                    totalDx += delta.x
                    totalDy += delta.y
                    if (!fired && !decidedHorizontal) {
                        if (abs(totalDx) > thresholdPx * 0.6f && abs(totalDx) > abs(totalDy)) {
                            decidedHorizontal = true
                        } else if (abs(totalDy) > thresholdPx && abs(totalDy) > abs(totalDx) * 1.3f) {
                            val isUp = totalDy < 0f
                            val action = if (isUp) swipeUpAction else swipeDownAction
                            if (action != IconGestureAction.NONE) {
                                fired = true
                                ch.consume()
                                if (isUp) onSwipeUp() else onSwipeDown()
                            } else {
                                decidedHorizontal = true
                            }
                        }
                    } else if (fired) {
                        ch.consume()
                    }
                }
            }
        }
    )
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
    extras: LauncherExtrasState = LauncherExtrasState(),
    onLaunchApp: (AppInfo) -> Unit,
    onOpenAppMenu: (AppInfo, HomeItemEntity?) -> Unit,
    onTriggerIconGesture: (AppInfo, HomeItemEntity?, IconGestureAction, String?) -> Unit = { _, _, _, _ -> },
    onDropDockSlot: (Int) -> Unit
) {
    val palette = LaunchTokens.palette
    val haptics = LocalHapticFeedback.current
    val bySlot = remember(dockItems) { dockItems.associateBy { it.dockSlot } }
    val dockCount = settings.dockAppCount.coerceIn(3, 6)
    val badgeColor = settings.notificationBadgeColorHex?.let { Color(it) } ?: palette.badgeDefault

    // Nothing OS 5.0 dock: 4 circle icons (optional night tint when enabled in Settings)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (settings.nightDockTintEnabled) Modifier
                    .clip(RoundedCornerShape(32.dp))
                    .background(Color.Black.copy(alpha = 0.28f))
                else Modifier
            )
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .testTag("home_dock"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (slot in 0 until dockCount) {
            val item = bySlot[slot]
            val app = item?.appKey?.let { appsByKey[it] }
            val appExtra = app?.let { extras.appConfigs[it.key] }
            Box(
                modifier = Modifier
                    .size(if (dockCount >= 5) 52.dp else 60.dp)
                    .clip(CircleShape)
                    .then(
                        if (isMoving) Modifier.border(1.dp, palette.accent, CircleShape)
                        else Modifier
                    )
                    .iconVerticalSwipeGesture(
                        enabled = settings.dockSwipeActionsEnabled && !isMoving && app != null,
                        swipeUpAction = appExtra?.swipeUpAction ?: IconGestureAction.NONE,
                        swipeDownAction = appExtra?.swipeDownAction ?: IconGestureAction.NONE,
                        onSwipeUp = {
                            if (app != null) {
                                if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTriggerIconGesture(app, item, appExtra?.swipeUpAction ?: IconGestureAction.NONE, appExtra?.swipeUpTarget)
                            }
                        },
                        onSwipeDown = {
                            if (app != null) {
                                if (settings.hapticFeedback) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onTriggerIconGesture(app, item, appExtra?.swipeDownAction ?: IconGestureAction.NONE, appExtra?.swipeDownTarget)
                            }
                        }
                    )
                    .combinedClickable(
                        onClick = {
                            if (isMoving) onDropDockSlot(slot)
                            else if (app != null) onLaunchApp(app)
                        },
                        onLongClick = {
                            if (app != null) {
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
                        size = if (dockCount >= 5) 48.dp else 56.dp,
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
                } else {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(palette.onSurface.copy(alpha = 0.28f))
                    )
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
    onOpenCollector: () -> Unit,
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
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        Icon(Icons.Outlined.Widgets, contentDescription = "Widgets", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("WIDGETS", style = MaterialTheme.typography.labelSmall, color = palette.onSurface)
                    }
                }
                FlatCard(
                    modifier = Modifier.weight(1f),
                    backgroundColor = palette.elevated,
                    cornerRadius = 18.dp,
                    onClick = onOpenCollector
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Outlined.Palette, contentDescription = "Stickers", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("STICKERS", style = MaterialTheme.typography.labelSmall, color = palette.onSurface)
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
                        Icon(Icons.Outlined.Wallpaper, contentDescription = "Wallpapers", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("WALLS", style = MaterialTheme.typography.labelSmall, color = palette.onSurface)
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
                        Icon(Icons.Outlined.Settings, contentDescription = "Settings", tint = palette.onSurface, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.height(4.dp))
                        Text("SETTINGS", style = MaterialTheme.typography.labelSmall, color = palette.onSurface)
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
    customBgColor: Color? = null,
    customTitleColor: Color? = null,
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
            FrostedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .graphicsLayer {
                        scaleX = 0.9f + 0.1f * dotReveal
                        scaleY = 0.9f + 0.1f * dotReveal
                        alpha = dotReveal
                    }
                    .clickable(enabled = false) {},
                cornerRadius = 36.dp,
                backgroundColor = customBgColor ?: palette.frostedSheet,
                borderColor = palette.frostedOutline,
                outlineWidth = 1.dp
            ) {
                Box {
                    DotGridBackground(
                        modifier = Modifier.matchParentSize(),
                        dotColor = palette.dotSubtle.copy(alpha = 0.25f)
                    )
                    Column(modifier = Modifier.padding(22.dp)) {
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
                                        unfocusedBorderColor = palette.frostedOutline,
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
                                    text = folder.name,
                                    fontFamily = GeistFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 22.sp,
                                    color = customTitleColor ?: palette.onSurface,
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
                                        size = 56.dp,
                                        monochrome = settings.monochromeIcons,
                                        monochromeGlyph = app.monochromeGlyph,
                                        overrideCode = iconOverrides[app.key],
                                        notificationCount = notificationCounts[app.packageName] ?: 0,
                                        showNotificationBadge = settings.showNotificationDots,
                                        isWorkProfile = app.isWorkProfile,
                                        badgeColor = settings.notificationBadgeColorHex?.let { Color(it) } ?: palette.badgeDefault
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
    notificationCount: Int = 0,
    appExtra: AppExtraConfig = AppExtraConfig(),
    allApps: List<AppInfo> = emptyList(),
    folders: List<FolderEntity> = emptyList(),
    homeShortcuts: List<HomeShortcutItem> = emptyList(),
    onUpdateAppExtra: ((AppExtraConfig) -> AppExtraConfig) -> Unit = {},
    onDismiss: () -> Unit,
    onLaunchShortcut: (com.example.data.AppShortcutItem) -> Unit,
    onMove: () -> Unit,
    onAddToHome: () -> Unit,
    onAddToDock: () -> Unit = {},
    onRemoveFromHome: () -> Unit,
    onToggleHide: () -> Unit,
    onSetIconOverride: (String) -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit
) {
    val palette = LaunchTokens.palette
    val context = LocalContext.current
    var showOverrides by remember { mutableStateOf(false) }
    var showSwipeConfig by remember { mutableStateOf(false) }
    var editingLabel by remember { mutableStateOf(false) }
    var labelDraft by remember(appExtra.customLabel, app.label) { mutableStateOf(appExtra.customLabel ?: app.label) }
    val runtimeMeta = remember(app.packageName) { AppMetaHelper.readMeta(context, app.packageName) }

    BasicAlertDialog(onDismissRequest = onDismiss) {
        val useGlass = palette.materialStyle != SurfaceMaterialStyle.STANDARD
        val menuMod = if (useGlass) {
            Modifier.fillMaxWidth().styledSurface(cornerRadiusDp = 28)
        } else {
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(palette.card)
                .border(1.dp, palette.outline, RoundedCornerShape(28.dp))
        }
        Box(modifier = menuMod) {
            Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState())) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LaunchAppIcon(
                        bitmap = app.icon,
                        label = app.label,
                        size = 44.dp,
                        monochrome = currentIconOverride != "ORIGINAL",
                        monochromeGlyph = app.monochromeGlyph,
                        overrideCode = currentIconOverride.takeIf { it != "DEFAULT" }
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(appExtra.customLabel ?: app.label, style = MaterialTheme.typography.titleMedium, color = palette.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = palette.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${AppMetaHelper.formatBytes(runtimeMeta.sizeBytes)} · Used: ${AppMetaHelper.formatLastUsed(runtimeMeta.lastUsedMillis)} · Notifs: $notificationCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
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
                    MenuActionRow(Icons.Outlined.Add, "Add to Home") {
                        onAddToHome(); onDismiss()
                    }
                }
                MenuActionRow(Icons.Outlined.Apps, "Add to Dock") {
                    onAddToDock(); onDismiss()
                }
                MenuActionRow(Icons.Outlined.Edit, "Custom Label") {
                    editingLabel = !editingLabel
                }
                AnimatedVisibility(visible = editingLabel) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = labelDraft,
                            onValueChange = { labelDraft = it },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            placeholder = { Text(app.label) }
                        )
                        MonoPillChip(
                            label = "Save",
                            selected = true,
                            onClick = {
                                val cleaned = labelDraft.trim().takeIf { it.isNotEmpty() && it != app.label }
                                onUpdateAppExtra { it.copy(customLabel = cleaned) }
                                editingLabel = false
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MonoPillChip(
                        label = if (appExtra.isFavorite) "Fav ★" else "Fav",
                        selected = appExtra.isFavorite,
                        onClick = { onUpdateAppExtra { it.copy(isFavorite = !it.isFavorite) } },
                        modifier = Modifier.weight(1f)
                    )
                    MonoPillChip(
                        label = if (appExtra.lockedBiometric) "Locked" else "Lock",
                        selected = appExtra.lockedBiometric,
                        onClick = { onUpdateAppExtra { it.copy(lockedBiometric = !it.lockedBiometric) } },
                        modifier = Modifier.weight(1f)
                    )
                    MonoPillChip(
                        label = if (appExtra.hiddenFromSearch) "No Search" else "Searchable",
                        selected = appExtra.hiddenFromSearch,
                        onClick = { onUpdateAppExtra { it.copy(hiddenFromSearch = !it.hiddenFromSearch) } },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Daily App Timer configuration
                Spacer(Modifier.height(6.dp))
                Text(
                    "DAILY TIMER (${if (appExtra.dailyTimerMinutes > 0) "${appExtra.dailyTimerMinutes}m" else "Off"})",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.muted
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0, 15, 30, 60, 120).forEach { mins ->
                        MonoPillChip(
                            label = if (mins == 0) "Off" else "${mins}m",
                            selected = appExtra.dailyTimerMinutes == mins,
                            useAccent = mins > 0 && appExtra.dailyTimerMinutes == mins,
                            onClick = { onUpdateAppExtra { it.copy(dailyTimerMinutes = mins) } }
                        )
                    }
                }

                // Swipe Up / Swipe Down icon gestures configuration
                MenuActionRow(Icons.Outlined.Tune, "Swipe Up / Down Actions") {
                    showSwipeConfig = !showSwipeConfig
                }
                AnimatedVisibility(visible = showSwipeConfig) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SwipeActionPickerBlock(
                            title = "SWIPE UP",
                            selectedAction = appExtra.swipeUpAction,
                            selectedTarget = appExtra.swipeUpTarget,
                            allApps = allApps.filter { it.key != app.key },
                            folders = folders,
                            homeShortcuts = homeShortcuts,
                            onActionChange = { act -> onUpdateAppExtra { it.copy(swipeUpAction = act, swipeUpTarget = null) } },
                            onTargetChange = { tgt -> onUpdateAppExtra { it.copy(swipeUpTarget = tgt) } }
                        )
                        SwipeActionPickerBlock(
                            title = "SWIPE DOWN",
                            selectedAction = appExtra.swipeDownAction,
                            selectedTarget = appExtra.swipeDownTarget,
                            allApps = allApps.filter { it.key != app.key },
                            folders = folders,
                            homeShortcuts = homeShortcuts,
                            onActionChange = { act -> onUpdateAppExtra { it.copy(swipeDownAction = act, swipeDownTarget = null) } },
                            onTargetChange = { tgt -> onUpdateAppExtra { it.copy(swipeDownTarget = tgt) } }
                        )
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
                MenuActionRow(Icons.Outlined.Info, "App Info / Force Stop") {
                    AppMetaHelper.openAppDetailsForForceStop(context, app.packageName); onDismiss()
                }
                MenuActionRow(Icons.Outlined.DeleteOutline, "Uninstall", tint = palette.accent) {
                    onUninstall(); onDismiss()
                }
            }
        }
    }
}

@Composable
private fun SwipeActionPickerBlock(
    title: String,
    selectedAction: IconGestureAction,
    selectedTarget: String?,
    allApps: List<AppInfo>,
    folders: List<FolderEntity>,
    homeShortcuts: List<HomeShortcutItem>,
    onActionChange: (IconGestureAction) -> Unit,
    onTargetChange: (String?) -> Unit
) {
    val palette = LaunchTokens.palette
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = palette.muted)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconGestureAction.entries.forEach { act ->
                MonoPillChip(
                    label = act.label,
                    selected = selectedAction == act,
                    onClick = { onActionChange(act) }
                )
            }
        }
        when (selectedAction) {
            IconGestureAction.OPEN_APP -> {
                if (allApps.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        allApps.take(20).forEach { targetApp ->
                            MonoPillChip(
                                label = targetApp.label,
                                selected = selectedTarget == targetApp.key,
                                onClick = { onTargetChange(targetApp.key) }
                            )
                        }
                    }
                }
            }
            IconGestureAction.OPEN_FOLDER -> {
                if (folders.isEmpty()) {
                    Text("No folders yet", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        folders.forEach { folder ->
                            MonoPillChip(
                                label = folder.name,
                                selected = selectedTarget == folder.id.toString(),
                                onClick = { onTargetChange(folder.id.toString()) }
                            )
                        }
                    }
                }
            }
            IconGestureAction.SHORTCUT -> {
                if (homeShortcuts.isEmpty()) {
                    Text("No shortcuts added yet", style = MaterialTheme.typography.labelSmall, color = palette.muted)
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        homeShortcuts.forEach { sc ->
                            MonoPillChip(
                                label = sc.label,
                                selected = selectedTarget == sc.id,
                                onClick = { onTargetChange(sc.id) }
                            )
                        }
                    }
                }
            }
            else -> Unit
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

/** Nothing OS 5.0 mono top status line backed strictly by LiveSystemState (zero fake/static icons). */
@Composable
private fun NothingStatusLine(
    liveState: LiveSystemState,
    settings: LauncherSettings = LauncherSettings()
) {
    val palette = LaunchTokens.palette
    val tint = palette.onSurface.copy(alpha = 0.85f)
    val dimTint = palette.onSurface.copy(alpha = 0.38f)
    val lifecycleOwner = LocalLifecycleOwner.current

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val current = System.currentTimeMillis()
                now = current
                val delayMs = (60_000L - (current % 60_000L) + 50L).coerceIn(500L, 61_000L)
                delay(delayMs)
            }
        }
    }
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeText = remember(now / 60_000L, timeFmt) { timeFmt.format(Date(now)) }

    val carrierOrState: String? = when {
        liveState.airplaneModeOn == true -> "AIRPLANE"
        liveState.mobileServiceState == "SOS" -> "SOS"
        liveState.mobileServiceState == "NO SERVICE" -> "No service"
        liveState.hasSim && !liveState.carrierName.isNullOrBlank() -> liveState.carrierName
        else -> null
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Text(
                text = timeText,
                fontFamily = GeistMonoFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                color = tint,
                maxLines = 1
            )
            if (carrierOrState != null) {
                Text(
                    text = carrierOrState,
                    fontFamily = GeistMonoFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 0.6.sp,
                    color = if (carrierOrState == "SOS") palette.accent else tint.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (settings.statusShowAlarm && liveState.nextAlarmText != null) {
                Icon(
                    imageVector = Icons.Outlined.Alarm,
                    contentDescription = "Next alarm ${liveState.nextAlarmText}",
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowRinger && liveState.ringerMode == AudioManager.RINGER_MODE_SILENT) {
                Icon(
                    imageVector = Icons.Outlined.NotificationsOff,
                    contentDescription = "Silent mode",
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            } else if (settings.statusShowRinger && liveState.ringerMode == AudioManager.RINGER_MODE_VIBRATE) {
                Icon(
                    imageVector = Icons.Outlined.Vibration,
                    contentDescription = "Vibrate mode",
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowVpn && liveState.vpnActive == true) {
                Icon(
                    imageVector = Icons.Outlined.VpnKey,
                    contentDescription = "VPN active",
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowHotspot && liveState.hotspotEnabled == true) {
                Icon(
                    imageVector = Icons.Outlined.WifiTethering,
                    contentDescription = "Hotspot on",
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowLocation && liveState.locationEnabled == true) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = "Location on",
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowRotationLock && liveState.rotationLocked == true) {
                Icon(
                    imageVector = Icons.Outlined.ScreenLockRotation,
                    contentDescription = "Rotation locked",
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowDnd && liveState.dndEnabled == true) {
                Icon(
                    imageVector = Icons.Outlined.DoNotDisturbOn,
                    contentDescription = "Do Not Disturb on",
                    tint = palette.accent,
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowBatterySaver && liveState.batterySaverOn == true) {
                Icon(
                    imageVector = Icons.Outlined.BatterySaver,
                    contentDescription = "Battery saver on",
                    tint = palette.accent,
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowAirplane && liveState.airplaneModeOn == true) {
                Icon(
                    imageVector = Icons.Outlined.AirplanemodeActive,
                    contentDescription = "Airplane mode on",
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowBluetooth && liveState.btPermissionGranted && liveState.bluetoothEnabled == true) {
                val connected = liveState.bluetoothConnected == true
                Icon(
                    imageVector = if (connected) Icons.Outlined.BluetoothConnected else Icons.Outlined.Bluetooth,
                    contentDescription = if (connected) "Bluetooth connected" else "Bluetooth on",
                    tint = if (connected) tint else tint.copy(alpha = 0.55f),
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowWifi && liveState.wifiConnected) {
                val wifiAlpha = when (liveState.wifiSignalLevel) {
                    4 -> 1f
                    3 -> 0.86f
                    2 -> 0.70f
                    1 -> 0.52f
                    0 -> 0.36f
                    else -> 0.75f
                }
                Icon(
                    imageVector = Icons.Outlined.Wifi,
                    contentDescription = "Wi-Fi signal ${liveState.wifiSignalLevel ?: "unknown"}",
                    tint = tint.copy(alpha = wifiAlpha),
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowMobile && liveState.hasSim && liveState.mobileConnected && liveState.airplaneModeOn != true) {
                val netType = liveState.mobileNetworkType
                if (!netType.isNullOrBlank()) {
                    Text(
                        text = netType,
                        fontFamily = GeistMonoFontFamily,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = tint,
                        maxLines = 1
                    )
                }
                val cellAlpha = when (liveState.mobileSignalLevel) {
                    4 -> 1f
                    3 -> 0.86f
                    2 -> 0.70f
                    1 -> 0.52f
                    0 -> 0.36f
                    else -> 0.75f
                }
                Icon(
                    imageVector = Icons.Outlined.SignalCellularAlt,
                    contentDescription = "Mobile data ${netType ?: "active"}",
                    tint = tint.copy(alpha = cellAlpha),
                    modifier = Modifier.size(12.dp)
                )
            }
            if (settings.statusShowBattery) {
                // Pill-shaped live battery indicator (from sticky ACTION_BATTERY_CHANGED)
                val pct = liveState.batteryPct
                val charging = liveState.isCharging == true
                val low = pct != null && pct <= 20
                if (pct != null) {
                    Box(
                        modifier = Modifier
                            .height(16.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (charging) palette.accent else palette.onSurface.copy(alpha = 0.14f))
                            .border(1.dp, tint.copy(alpha = 0.3f), RoundedCornerShape(50))
                            .padding(horizontal = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(1.dp)
                        ) {
                            if (charging) {
                                Icon(
                                    imageVector = Icons.Outlined.Bolt,
                                    contentDescription = "Charging",
                                    tint = Color.White,
                                    modifier = Modifier.size(9.dp)
                                )
                            }
                            Text(
                                text = "${pct.coerceIn(0, 100)}%",
                                fontFamily = GeistMonoFontFamily,
                                fontSize = 9.sp,
                                letterSpacing = 0.3.sp,
                                color = when {
                                    charging -> Color.White
                                    low -> palette.accent
                                    else -> tint
                                }
                            )
                        }
                    }
                } else {
                    Text(
                        text = "—",
                        fontFamily = GeistMonoFontFamily,
                        fontSize = 10.sp,
                        color = dimTint
                    )
                }
            }
        }
    }
}

