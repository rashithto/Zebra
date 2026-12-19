package com.example

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.example.ui.components.FrameTimeOverlay
import com.example.ui.components.LaunchAppIcon
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ActiveOverlay
import com.example.data.SurfaceStyle
import com.example.data.ThemeMode
import com.example.data.WidgetStyleConfig
import com.example.data.DynamicIslandSettings
import com.example.services.AwayTimeTracker
import com.example.services.BiometricHelper
import com.example.services.ControlPanelOverlayManager
import com.example.services.ControlPanelOverlayService
import com.example.services.DeviceTelemetryHelper
import com.example.services.DynamicIslandManager
import com.example.services.PrivacyIndicatorHelper
import com.example.ui.LauncherViewModel
import com.example.ui.screens.AlwaysOnClockScreen
import com.example.ui.screens.AppContextMenuDialog
import com.example.ui.screens.AppDrawerSheet
import com.example.ui.screens.AwayTimeScreen
import com.example.ui.screens.CaptureScreen
import com.example.ui.screens.CollectorScreen
import com.example.ui.screens.ControlPanelOverlay
import com.example.ui.screens.CustomizationScreen
import com.example.ui.screens.DynamicIslandSettingsScreen
import com.example.ui.screens.HiddenAppsManageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.HomeScreenActions
import com.example.ui.screens.HomeScreenState
import com.example.ui.screens.PermissionsOnboardingScreen
import com.example.ui.screens.SafeModeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WallpaperStudioScreen
import com.example.ui.screens.WidgetEditorSheet
import com.example.ui.screens.WidgetPickerScreen
import com.example.ui.theme.LaunchTheme
import com.example.ui.theme.LaunchTokens
import kotlinx.coroutines.delay

class MainActivity : FragmentActivity() {
    private val viewModel: LauncherViewModel by viewModels { LauncherViewModel.Factory(application) }
    private var appWidgetHost: AppWidgetHost? = null
    private var appWidgetManager: AppWidgetManager? = null
    private var pendingAppWidgetId: Int = -1
    private var inSafeMode: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        )
        runCatching { WindowCompat.setDecorFitsSystemWindows(window, false) }

        if (CrashLogger.shouldEnterSafeMode(this)) {
            inSafeMode = true
            LaunchServiceGuard.resetAll()
            setContent {
                val trace = remember { CrashLogger.readLastCrash(this@MainActivity).orEmpty() }
                SafeModeScreen(
                    stackTrace = trace,
                    onResetAllData = {
                        CrashLogger.resetAllAppData(this@MainActivity)
                        restartApp()
                    },
                    onStartNormally = {
                        CrashLogger.resetSafeMode(this@MainActivity)
                        restartApp()
                    }
                )
            }
            return
        }

        appWidgetManager = runCatching { AppWidgetManager.getInstance(this) }.getOrNull()
        appWidgetHost = runCatching { AppWidgetHost(this, APPWIDGET_HOST_ID) }.getOrNull()
        runCatching { DeviceTelemetryHelper.ensureStepCounterListening(this) }
        runCatching { AwayTimeTracker.ensureRegistered(this) }
        runCatching { PrivacyIndicatorHelper.ensureRegistered(this) }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val resolvedDark = when (settings.surfaceStyle) {
                SurfaceStyle.PURE_BLACK, SurfaceStyle.DARK_GRAY -> true
                SurfaceStyle.WHITE -> false
                SurfaceStyle.AUTO -> when (settings.themeMode) {
                    ThemeMode.DARK -> true
                    ThemeMode.LIGHT -> false
                    ThemeMode.SYSTEM -> systemDark
                }
            }
            LaunchedEffect(settings.hideStatusBar, settings.hideNavBar, resolvedDark) {
                runCatching {
                    val controller = WindowCompat.getInsetsController(window, window.decorView)
                    controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    controller.isAppearanceLightStatusBars = !resolvedDark
                    controller.isAppearanceLightNavigationBars = !resolvedDark
                    if (settings.hideStatusBar) controller.hide(WindowInsetsCompat.Type.statusBars())
                    else controller.show(WindowInsetsCompat.Type.statusBars())
                    if (settings.hideNavBar) controller.hide(WindowInsetsCompat.Type.navigationBars())
                    else controller.show(WindowInsetsCompat.Type.navigationBars())
                }
            }
            val parsedIsland = remember(settings.dynamicIslandJson) { DynamicIslandSettings.fromJson(settings.dynamicIslandJson) }
            LaunchedEffect(parsedIsland, settings.accentColorHex) {
                DynamicIslandManager.updateAccentColor(settings.accentColorHex.toInt())
                if (LaunchServiceGuard.isDynamicIslandArmed()) {
                    DynamicIslandManager.applySettings(this@MainActivity, parsedIsland)
                }
            }
            LaunchedEffect(
                settings.overlayPanelEnabled,
                settings.overlayEdgeStripEnabled,
                settings.overlayEdgeStripWidth,
                settings.overlayEdgeStripHeightDp,
                settings.overlayEdgeStripOffsetYDp,
                settings.overlayEdgeStripSensitivity,
                settings.overlayEdgeStripDoubleTap,
                settings.overlayEdgeStripTwoFingerSwipe,
                settings.overlayFloatingHandleEnabled,
                settings.overlayFloatingHandleAutoHide,
                settings.overlayFloatingHandleOffsetXDp,
                settings.overlayFloatingHandleOffsetYDp,
                settings.overlayHideInFullscreen,
                settings.overlayHideWhenKeyboardOpen,
                settings.overlayPillTriggerEnabled,
                settings.overlayHapticOnOpen
            ) {
                if (LaunchServiceGuard.isControlPanelArmed()) {
                    ControlPanelOverlayManager.applySettings(this@MainActivity, settings)
                }
                if (LaunchServiceGuard.isDynamicIslandArmed()) {
                    DynamicIslandManager.syncOverlayService(this@MainActivity)
                }
            }
            LaunchedEffect(Unit) {
                handleLaunchIntent(intent)
                CrashLogger.markStartupSucceeded(this@MainActivity)
            }
            LaunchTheme(
                themeMode = settings.themeMode,
                surfaceStyle = settings.surfaceStyle,
                accentColorHex = settings.accentColorHex,
                cornerRadiusDp = settings.cornerRadiusDp,
                outlineThicknessDp = settings.outlineThicknessDp,
                fontScale = settings.fontScale.multiplier,
                clockFont = settings.clockFont,
                labelFont = settings.labelFont,
                widgetFont = settings.widgetFont,
                iconScale = settings.iconScale,
                iconPaddingDp = settings.iconPaddingDp,
                iconBorderEnabled = settings.iconBorderEnabled,
                iconContrast = settings.iconContrast,
                iconTintEnabled = settings.iconTintEnabled,
                iconTintColorHex = settings.iconTintColorHex,
                iconTintStrength = settings.iconTintStrength,
                iconStyleMode = settings.iconStyleMode
            ) {
                LaunchRoot(
                    activity = this,
                    viewModel = viewModel,
                    appWidgetHost = appWidgetHost,
                    onAllocateAndPickWidget = ::pickSystemWidget
                )
            }
        }
    }

    private fun restartApp() {
        val restartIntent = packageManager.getLaunchIntentForPackage(packageName)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        } ?: Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        runCatching {
            startActivity(restartIntent)
            finish()
        }.onFailure { recreate() }
    }

    override fun onStart() {
        super.onStart()
        if (inSafeMode) return
        runCatching { appWidgetHost?.startListening() }
        viewModel.startSystemMonitoring()
    }

    override fun onResume() {
        super.onResume()
        if (inSafeMode) return
        runCatching { PrivacyIndicatorHelper.refresh(this) }
        viewModel.refreshPermissions()
        if (LaunchServiceGuard.isControlPanelArmed()) {
            ControlPanelOverlayManager.applySettings(this, viewModel.settings.value)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (inSafeMode) return
        setIntent(intent)
        handleLaunchIntent(intent)
    }

    private fun handleLaunchIntent(intent: Intent?) {
        val target = intent?.getStringExtra(ControlPanelOverlayService.EXTRA_OPEN_LAUNCH_OVERLAY) ?: return
        intent.removeExtra(ControlPanelOverlayService.EXTRA_OPEN_LAUNCH_OVERLAY)
        val overlay = runCatching { ActiveOverlay.valueOf(target) }.getOrNull() ?: return
        viewModel.setOverlay(overlay)
    }

    override fun onStop() {
        super.onStop()
        if (inSafeMode) return
        viewModel.stopSystemMonitoring()
        runCatching { appWidgetHost?.stopListening() }
    }

    private fun pickSystemWidget(): Intent {
        val id = runCatching { appWidgetHost?.allocateAppWidgetId() }.getOrNull() ?: -1
        pendingAppWidgetId = id
        if (id == -1) return Intent()
        return Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        }
    }

    fun handleWidgetPickResult(resultCode: Int, data: Intent?) {
        val id = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingAppWidgetId)
            ?: pendingAppWidgetId
        if (resultCode == RESULT_OK && id != -1) {
            val info = runCatching { appWidgetManager?.getAppWidgetInfo(id) }.getOrNull()
            if (info?.configure != null) {
                // Bind is complete; add directly and let user see/configure via system
                viewModel.addAndroidWidget(id)
            } else {
                viewModel.addAndroidWidget(id)
            }
        } else if (id != -1) {
            runCatching { appWidgetHost?.deleteAppWidgetId(id) }
        }
        pendingAppWidgetId = -1
    }

    companion object {
        private const val APPWIDGET_HOST_ID = 1024
    }
}

@Composable
private fun LaunchRoot(
    activity: MainActivity,
    viewModel: LauncherViewModel,
    appWidgetHost: AppWidgetHost?,
    onAllocateAndPickWidget: () -> Intent
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
    val filteredDrawerApps by viewModel.filteredDrawerApps.collectAsStateWithLifecycle()
    val drawerDragApp by viewModel.drawerDragApp.collectAsStateWithLifecycle()
    val appsByKey by viewModel.appsByKey.collectAsStateWithLifecycle()
    val homeItems by viewModel.homeItems.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val widgets by viewModel.widgets.collectAsStateWithLifecycle()
    val controlTiles by viewModel.controlTiles.collectAsStateWithLifecycle()
    val todos by viewModel.todos.collectAsStateWithLifecycle()
    val noteText by viewModel.noteText.collectAsStateWithLifecycle()
    val hiddenKeys by viewModel.hiddenAppKeys.collectAsStateWithLifecycle()
    val iconOverrides by viewModel.iconOverrides.collectAsStateWithLifecycle()
    val notificationCounts by viewModel.notificationCounts.collectAsStateWithLifecycle()
    val notificationsList by viewModel.notificationsList.collectAsStateWithLifecycle()
    val activeMedia by viewModel.activeMedia.collectAsStateWithLifecycle()
    val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
    val isEditMode by viewModel.isEditMode.collectAsStateWithLifecycle()
    val movingItem by viewModel.movingItem.collectAsStateWithLifecycle()
    val openFolderId by viewModel.openFolderId.collectAsStateWithLifecycle()
    val hiddenVaultUnlocked by viewModel.hiddenVaultUnlocked.collectAsStateWithLifecycle()
    val showHiddenInDrawer by viewModel.showHiddenInDrawer.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val contactResults by viewModel.contactResults.collectAsStateWithLifecycle()
    val mathResult by viewModel.mathResult.collectAsStateWithLifecycle()
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val permissions by viewModel.permissions.collectAsStateWithLifecycle()
    val torchOn by viewModel.torchOn.collectAsStateWithLifecycle()
    val batteryInfo by viewModel.batteryInfo.collectAsStateWithLifecycle()
    val liveSystemState by viewModel.liveSystemState.collectAsStateWithLifecycle()
    val stopwatchRunning by viewModel.stopwatchRunning.collectAsStateWithLifecycle()
    val stopwatchElapsedMs by viewModel.stopwatchElapsedMs.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val selectedApp by viewModel.selectedAppForMenu.collectAsStateWithLifecycle()
    val selectedHomeItem by viewModel.selectedHomeItemForMenu.collectAsStateWithLifecycle()
    val widgetConfigs by viewModel.widgetConfigs.collectAsStateWithLifecycle()
    val widgetPresets by viewModel.widgetPresets.collectAsStateWithLifecycle()
    val customThemePresets by viewModel.customThemePresets.collectAsStateWithLifecycle()
    val layoutProfiles by viewModel.layoutProfiles.collectAsStateWithLifecycle()
    val pinnedNotes by viewModel.pinnedNotes.collectAsStateWithLifecycle()
    val editingWidgetId by viewModel.editingWidgetId.collectAsStateWithLifecycle()
    val stopwatchLaps by viewModel.stopwatchLaps.collectAsStateWithLifecycle()
    val stepsCount by viewModel.stepsCount.collectAsStateWithLifecycle()
    val awayState by viewModel.awayState.collectAsStateWithLifecycle()
    val privacyState by viewModel.privacyState.collectAsStateWithLifecycle()
    val stickers by viewModel.stickers.collectAsStateWithLifecycle()
    val placedStickers by viewModel.placedStickers.collectAsStateWithLifecycle()
    val captures by viewModel.captures.collectAsStateWithLifecycle()
    val availableIconPacks by viewModel.availableIconPacks.collectAsStateWithLifecycle()
    var dragFingerOffset by remember { mutableStateOf(Offset.Zero) }

    val widgetPickLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        activity.handleWidgetPickResult(result.resultCode, result.data)
    }

    // Predictive back handling across overlays, widget editor, folders, edit mode, and moving state
    BackHandler(
        enabled = editingWidgetId != null || activeOverlay != ActiveOverlay.NONE || openFolderId != null || isEditMode || movingItem != null
    ) {
        if (editingWidgetId != null) viewModel.openWidgetEditor(null)
        else viewModel.navigateBack()
    }

    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2200L)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(stopwatchRunning, stopwatchElapsedMs) {
        DynamicIslandManager.updateStopwatch(stopwatchRunning, stopwatchElapsedMs)
    }

    fun requestHiddenUnlock() {
        if (settings.hiddenAppsLocked && !hiddenVaultUnlocked) {
            BiometricHelper.authenticate(
                activity = activity,
                onSuccess = { viewModel.setHiddenVaultUnlocked(true) },
                onError = { err ->
                    if (!BiometricHelper.canAuthenticate(activity)) {
                        viewModel.setHiddenVaultUnlocked(true)
                        viewModel.showMessage("No device lock set — opening hidden vault")
                    } else {
                        viewModel.showMessage(err)
                    }
                }
            )
        } else {
            viewModel.toggleShowHiddenInDrawer(true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val homeState = remember(
            settings, appsByKey, homeItems, folders, widgets, widgetConfigs,
            notificationCounts, iconOverrides, isEditMode, movingItem, openFolderId,
            weather, batteryInfo, todos, noteText, pinnedNotes,
            stopwatchElapsedMs, stopwatchRunning, stopwatchLaps, stepsCount,
            activeMedia, awayState, captures, placedStickers, privacyState,
            torchOn, liveSystemState, allApps, drawerDragApp
        ) {
            HomeScreenState(
                settings = settings,
                appsByKey = appsByKey,
                homeItems = homeItems,
                folders = folders,
                widgets = widgets,
                widgetConfigs = widgetConfigs,
                notificationCounts = notificationCounts,
                iconOverrides = iconOverrides,
                isEditMode = isEditMode,
                movingItem = movingItem,
                openFolderId = openFolderId,
                weather = weather,
                batteryInfo = batteryInfo,
                todos = todos,
                noteText = noteText,
                pinnedNotes = pinnedNotes,
                stopwatchElapsedMs = stopwatchElapsedMs,
                stopwatchRunning = stopwatchRunning,
                stopwatchLaps = stopwatchLaps,
                stepsCount = stepsCount,
                media = activeMedia,
                appWidgetHost = appWidgetHost,
                awayState = awayState,
                captures = captures,
                placedStickers = placedStickers,
                privacyState = privacyState,
                torchOn = torchOn,
                liveState = liveSystemState,
                allApps = allApps,
                drawerDragApp = drawerDragApp
            )
        }
        val homeActions = remember(viewModel) {
            HomeScreenActions(
                onPageChanged = viewModel::setCurrentPage,
                onSwipeUp = { viewModel.setOverlay(ActiveOverlay.DRAWER) },
                onSwipeDown = { viewModel.setOverlay(ActiveOverlay.CONTROL_PANEL) },
                onToggleTorch = viewModel::toggleTorch,
                onEnterEditMode = { viewModel.setEditMode(true) },
                onExitEditMode = { viewModel.setEditMode(false) },
                onLaunchApp = viewModel::launchApp,
                onOpenAppMenu = viewModel::openAppMenu,
                onOpenFolder = viewModel::openFolder,
                onCloseFolder = viewModel::closeFolder,
                onRenameFolder = viewModel::renameFolder,
                onRemoveAppFromFolder = viewModel::removeAppFromFolder,
                onRemoveHomeItem = viewModel::removeHomeItem,
                onDropMovingAt = viewModel::dropMovingItemAt,
                onAddPage = viewModel::addPage,
                onRemovePage = viewModel::removeLastPage,
                onUpdateGrid = { c, r -> viewModel.updateSettings { it.copy(gridColumns = c, gridRows = r) } },
                onOpenOverlay = viewModel::setOverlay,
                onEditWidget = { id -> viewModel.openWidgetEditor(id) },
                onResizeWidget = viewModel::resizeWidget,
                onRemoveWidget = viewModel::removeWidget,
                onRefreshWeather = viewModel::refreshWeather,
                onAddTodo = viewModel::addTodo,
                onToggleTodo = viewModel::setTodoDone,
                onDeleteTodo = viewModel::deleteTodo,
                onMoveTodo = viewModel::moveTodo,
                onSaveNote = viewModel::saveNote,
                onSavePinnedNote = viewModel::savePinnedNote,
                onToggleStopwatch = viewModel::toggleStopwatch,
                onResetStopwatch = viewModel::resetStopwatch,
                onLapStopwatch = viewModel::lapStopwatch,
                onShowMessage = viewModel::showMessage,
                onUpdatePlacedSticker = viewModel::updatePlacedSticker,
                onRemovePlacedSticker = viewModel::removePlacedSticker,
                onBatchMoveItems = viewModel::batchMoveItems,
                onBatchRemoveItems = viewModel::batchRemoveItems,
                onDismissControlPanelHint = { viewModel.updateSettings { it.copy(controlPanelHintDismissed = true) } },
                onAddBuiltInWidget = { type, c, r -> viewModel.addBuiltInWidget(type, c, r, closeSheet = false) },
                onDuplicateWidget = viewModel::duplicateWidget,
                onPickSystemWidget = {
                    runCatching { widgetPickLauncher.launch(onAllocateAndPickWidget()) }
                        .onFailure { viewModel.showMessage("Widget picker unavailable") }
                },
                onAddControlTile = viewModel::addControlTileToPanel,
                onUpdateSettings = viewModel::updateSettings,
                onApplyWallpaperColors = { viewModel.applyWallpaperColorsIfEnabled(forceEnable = true) },
                onAddAppToHome = viewModel::addAppToHome,
                onDropExternalAppAt = viewModel::dropExternalAppAt,
                onCancelDrawerDrag = viewModel::cancelDrawerDrag
            )
        }
        val hideHomeBehindOverlay = activeOverlay == ActiveOverlay.DRAWER ||
            activeOverlay == ActiveOverlay.CONTROL_PANEL ||
            activeOverlay == ActiveOverlay.NOTIFICATIONS_PANEL
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = if (hideHomeBehindOverlay) 0f else 1f }
        ) {
            HomeScreen(state = homeState, actions = homeActions)
        }

        val speedFactor = settings.animationSpeed.coerceIn(0.5f, 2.0f)
        val effectiveReduceMotion = settings.reduceMotion || settings.performanceMode
        val overlayStiffness = (Spring.StiffnessMediumLow * speedFactor).coerceIn(220f, 1200f)
        val overlayDamping = if (effectiveReduceMotion) {
            Spring.DampingRatioNoBouncy
        } else {
            (1.0f - settings.animationBounciness.coerceIn(0f, 1f) * 0.36f).coerceIn(0.64f, 1.0f)
        }
        val overlayFadeDuration = (200f / speedFactor).toInt().coerceIn(90, 360)

        // App Drawer (full-height fluid spring slide up)
        AnimatedVisibility(
            visible = activeOverlay == ActiveOverlay.DRAWER,
            enter = if (effectiveReduceMotion) fadeIn(tween(90)) else slideInVertically(
                initialOffsetY = { it },
                animationSpec = spring(dampingRatio = overlayDamping, stiffness = overlayStiffness)
            ) + fadeIn(tween(overlayFadeDuration)),
            exit = if (effectiveReduceMotion) fadeOut(tween(80)) else slideOutVertically(
                targetOffsetY = { it },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = overlayStiffness * 1.25f)
            ) + fadeOut(tween((overlayFadeDuration * 0.85f).toInt()))
        ) {
            AppDrawerSheet(
                allApps = filteredDrawerApps,
                hiddenAppKeys = hiddenKeys,
                settings = settings,
                notificationCounts = notificationCounts,
                iconOverrides = iconOverrides,
                searchQuery = searchQuery,
                contactResults = contactResults,
                mathResult = mathResult,
                showHiddenMode = showHiddenInDrawer,
                hiddenVaultUnlocked = hiddenVaultUnlocked,
                onSearchChange = viewModel::updateSearchQuery,
                onLaunchApp = viewModel::launchApp,
                onLongPressApp = { viewModel.openAppMenu(it, null) },
                onStartDragApp = { app, rootPos ->
                    dragFingerOffset = rootPos
                    viewModel.startDrawerDrag(app)
                },
                onToggleLayout = viewModel::setDrawerLayout,
                onToggleSort = viewModel::setDrawerSort,
                onRequestHiddenUnlock = ::requestHiddenUnlock,
                onExitHiddenMode = { viewModel.toggleShowHiddenInDrawer(false) },
                onOpenHiddenManage = { viewModel.setOverlay(ActiveOverlay.HIDDEN_MANAGE) },
                onDismiss = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
        }

        // Control Panel & Split Notifications Panel (full-height fluid spring slide down)
        AnimatedVisibility(
            visible = activeOverlay == ActiveOverlay.CONTROL_PANEL || activeOverlay == ActiveOverlay.NOTIFICATIONS_PANEL,
            enter = if (effectiveReduceMotion) fadeIn(tween(90)) else slideInVertically(
                initialOffsetY = { -it },
                animationSpec = spring(dampingRatio = overlayDamping, stiffness = overlayStiffness)
            ) + fadeIn(tween(overlayFadeDuration)),
            exit = if (effectiveReduceMotion) fadeOut(tween(80)) else slideOutVertically(
                targetOffsetY = { -it },
                animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = overlayStiffness * 1.25f)
            ) + fadeOut(tween((overlayFadeDuration * 0.85f).toInt()))
        ) {
            ControlPanelOverlay(
                tiles = controlTiles,
                torchOn = torchOn,
                media = activeMedia,
                notifications = notificationsList,
                batteryInfo = batteryInfo,
                settings = settings,
                initialTab = if (activeOverlay == ActiveOverlay.NOTIFICATIONS_PANEL) "NOTIFICATIONS" else "CONTROLS",
                privacyState = privacyState,
                liveState = liveSystemState,
                onShowMessage = viewModel::showMessage,
                onRefreshState = viewModel::refreshSystemState,
                onToggleTorch = viewModel::toggleTorch,
                onToggleTheme = {
                    val next = if (settings.themeMode == com.example.data.ThemeMode.LIGHT) {
                        com.example.data.ThemeMode.DARK
                    } else {
                        com.example.data.ThemeMode.LIGHT
                    }
                    viewModel.setThemeMode(next)
                },
                onSaveTiles = viewModel::saveControlTiles,
                onSaveLayoutJson = { json -> viewModel.updateSettings { it.copy(panelLayoutJson = json) } },
                onOpenOverlay = viewModel::setOverlay,
                onClose = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.SETTINGS, enter = fadeIn(), exit = fadeOut()) {
            SettingsScreen(
                settings = settings,
                hiddenCount = hiddenKeys.size,
                onUpdateSettings = viewModel::updateSettings,
                onOpenOverlay = viewModel::setOverlay,
                onSetWeatherCity = viewModel::setWeatherCity,
                onBuildBackupJson = viewModel::buildBackupJson,
                onBuildThemeJson = viewModel::buildThemeJson,
                onRestoreJson = viewModel::restoreBackupJson,
                onShowMessage = viewModel::showMessage,
                onRunSelfCheck = viewModel::runSelfCheck,
                onClose = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.CUSTOMIZATION, enter = fadeIn(), exit = fadeOut()) {
            CustomizationScreen(
                settings = settings,
                allApps = allApps,
                customThemePresets = customThemePresets,
                layoutProfiles = layoutProfiles,
                availableIconPacks = availableIconPacks,
                onSelectIconPack = viewModel::setIconPack,
                onApplyWallpaperColors = { viewModel.applyWallpaperColorsIfEnabled(forceEnable = true) },
                onUpdateSettings = viewModel::updateSettings,
                onApplyThemePreset = viewModel::applyThemePreset,
                onSaveThemePreset = viewModel::saveThemePreset,
                onSaveProfile = viewModel::saveProfile,
                onLoadProfile = viewModel::loadProfile,
                onDeleteProfile = viewModel::deleteProfile,
                onResetSection = viewModel::resetSection,
                onFullReset = viewModel::fullReset,
                onBuildBackupJson = viewModel::buildBackupJson,
                onRestoreJson = viewModel::restoreBackupJson,
                onShowMessage = viewModel::showMessage,
                onClose = { viewModel.setOverlay(ActiveOverlay.SETTINGS) }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.PERMISSIONS, enter = fadeIn(), exit = fadeOut()) {
            PermissionsOnboardingScreen(
                permissions = permissions,
                onRefresh = viewModel::refreshPermissions,
                onDone = {
                    viewModel.updateSettings { it.copy(onboardingDone = true) }
                    viewModel.setOverlay(ActiveOverlay.NONE)
                }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.WALLPAPER, enter = fadeIn(), exit = fadeOut()) {
            WallpaperStudioScreen(
                settings = settings,
                onShowMessage = viewModel::showMessage,
                onClose = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.WIDGET_PICKER, enter = fadeIn(), exit = fadeOut()) {
            WidgetPickerScreen(
                onAddBuiltIn = viewModel::addBuiltInWidget,
                onPickSystemWidget = {
                    runCatching { widgetPickLauncher.launch(onAllocateAndPickWidget()) }
                        .onFailure { viewModel.showMessage("Widget picker unavailable") }
                },
                onClose = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.HIDDEN_MANAGE, enter = fadeIn(), exit = fadeOut()) {
            HiddenAppsManageScreen(
                allApps = allApps,
                hiddenKeys = hiddenKeys,
                monochromeIcons = settings.monochromeIcons,
                onToggleHidden = viewModel::setAppHidden,
                onClose = { viewModel.setOverlay(ActiveOverlay.SETTINGS) }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.AOD, enter = fadeIn(), exit = fadeOut()) {
            AlwaysOnClockScreen(
                batteryInfo = batteryInfo,
                hasUnreadNotifications = notificationCounts.values.sum() > 0,
                onDismiss = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.AWAY_TIME, enter = fadeIn(), exit = fadeOut()) {
            AwayTimeScreen(
                awayState = awayState,
                onClearHistory = viewModel::clearAwayHistory,
                onClose = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.CAPTURE, enter = fadeIn(), exit = fadeOut()) {
            CaptureScreen(
                captures = captures,
                onAddNote = viewModel::addCaptureNote,
                onAddPhoto = viewModel::addCapturePhoto,
                onDeleteCapture = viewModel::deleteCapture,
                onShowMessage = viewModel::showMessage,
                onClose = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.COLLECTOR, enter = fadeIn(), exit = fadeOut()) {
            CollectorScreen(
                stickers = stickers,
                onCreateSticker = viewModel::createSticker,
                onPlaceSticker = viewModel::placeSticker,
                onDeleteSticker = viewModel::deleteSticker,
                onClose = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.DYNAMIC_ISLAND, enter = fadeIn(), exit = fadeOut()) {
            val currentIsland = remember(settings.dynamicIslandJson) { DynamicIslandSettings.fromJson(settings.dynamicIslandJson) }
            DynamicIslandSettingsScreen(
                islandSettings = currentIsland,
                allApps = allApps,
                onUpdateIsland = { transform ->
                    viewModel.updateSettings { s ->
                        val next = transform(DynamicIslandSettings.fromJson(s.dynamicIslandJson))
                        s.copy(dynamicIslandJson = next.toJson())
                    }
                },
                onShowMessage = viewModel::showMessage,
                onClose = { viewModel.setOverlay(ActiveOverlay.SETTINGS) }
            )
        }

        // Long-press app menu dialog
        val menuApp = selectedApp
        if (menuApp != null) {
            val shortcuts = remember(menuApp.key) { viewModel.getAppShortcuts(menuApp) }
            AppContextMenuDialog(
                app = menuApp,
                homeItem = selectedHomeItem,
                shortcuts = shortcuts,
                isHidden = menuApp.key in hiddenKeys,
                currentIconOverride = iconOverrides[menuApp.key] ?: "DEFAULT",
                onDismiss = { viewModel.openAppMenu(null, null) },
                onLaunchShortcut = viewModel::startShortcut,
                onMove = {
                    selectedHomeItem?.let { viewModel.startMovingItem(it) }
                },
                onAddToHome = { viewModel.addAppToHome(menuApp) },
                onAddToDock = { viewModel.addAppToDock(menuApp) },
                onRemoveFromHome = {
                    selectedHomeItem?.let { viewModel.removeHomeItem(it) }
                },
                onToggleHide = { viewModel.setAppHidden(menuApp.key, menuApp.key !in hiddenKeys) },
                onSetIconOverride = { code -> viewModel.setIconOverride(menuApp.key, code) },
                onAppInfo = { viewModel.appLoader.openAppInfo(menuApp) },
                onUninstall = { viewModel.appLoader.uninstallApp(menuApp) }
            )
        }

        // Per-widget live customization editor
        val targetWidget = widgets.firstOrNull { it.id == editingWidgetId }
        if (targetWidget != null) {
            WidgetEditorSheet(
                widget = targetWidget,
                initialConfig = widgetConfigs[targetWidget.id] ?: WidgetStyleConfig(
                    fontChoice = settings.widgetFont,
                    cornerRadiusDp = settings.cornerRadiusDp,
                    outlineThicknessDp = settings.outlineThicknessDp,
                    weatherUseFahrenheit = settings.weatherUseFahrenheit,
                    weatherAutoLocation = settings.weatherAutoLocation
                ),
                settings = settings,
                presets = widgetPresets,
                onUpdateConfig = { cfg -> viewModel.updateWidgetConfig(targetWidget.id, cfg) },
                onSetSize = { c, r -> viewModel.setWidgetSizeExact(targetWidget, c, r) },
                onDuplicate = { viewModel.duplicateWidget(targetWidget) },
                onRemove = { viewModel.removeWidget(targetWidget) },
                onResetDefault = { viewModel.resetWidgetConfig(targetWidget.id) },
                onSavePreset = viewModel::saveWidgetPreset,
                onApplyPresetToAll = viewModel::applyWidgetPresetToAll,
                onDismiss = { viewModel.openWidgetEditor(null) }
            )
        }

        // Floating icon preview while dragging from drawer (positioned in draw phase with zero recomposition)
        val dragging = drawerDragApp
        if (dragging != null) {
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            (dragFingerOffset.x - 84f).roundToInt(),
                            (dragFingerOffset.y - 160f).roundToInt()
                        )
                    }
                    .graphicsLayer {
                        scaleX = 1.12f
                        scaleY = 1.12f
                        alpha = 0.92f
                    }
            ) {
                LaunchAppIcon(
                    bitmap = dragging.icon,
                    label = dragging.label,
                    size = 58.dp,
                    monochrome = settings.monochromeIcons,
                    monochromeGlyph = dragging.monochromeGlyph,
                    showNotificationBadge = false,
                    iconShape = settings.iconShape
                )
            }
        }

        // Optional debug frame-time / FPS overlay
        if (settings.showFrameTimeOverlay) {
            FrameTimeOverlay(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 42.dp, start = 12.dp)
            )
        }
    }
}
