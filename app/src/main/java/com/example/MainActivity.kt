package com.example

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ActiveOverlay
import com.example.data.WidgetStyleConfig
import com.example.services.BiometricHelper
import com.example.services.DeviceTelemetryHelper
import com.example.ui.LauncherViewModel
import com.example.ui.screens.AlwaysOnClockScreen
import com.example.ui.screens.AppContextMenuDialog
import com.example.ui.screens.AppDrawerSheet
import com.example.ui.screens.ControlPanelOverlay
import com.example.ui.screens.CustomizationScreen
import com.example.ui.screens.HiddenAppsManageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PermissionsOnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WallpaperStudioScreen
import com.example.ui.screens.WidgetEditorSheet
import com.example.ui.screens.WidgetPickerScreen
import com.example.ui.theme.LaunchTheme
import com.example.ui.theme.LaunchTokens
import kotlinx.coroutines.delay

class MainActivity : FragmentActivity() {
    private val viewModel: LauncherViewModel by viewModels()
    private lateinit var appWidgetHost: AppWidgetHost
    private lateinit var appWidgetManager: AppWidgetManager
    private var pendingAppWidgetId: Int = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appWidgetManager = AppWidgetManager.getInstance(this)
        appWidgetHost = AppWidgetHost(this, APPWIDGET_HOST_ID)
        DeviceTelemetryHelper.ensureStepCounterListening(this)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            LaunchedEffect(settings.hideStatusBar, settings.hideNavBar) {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                if (settings.hideStatusBar) controller.hide(WindowInsetsCompat.Type.statusBars())
                else controller.show(WindowInsetsCompat.Type.statusBars())
                if (settings.hideNavBar) controller.hide(WindowInsetsCompat.Type.navigationBars())
                else controller.show(WindowInsetsCompat.Type.navigationBars())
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
                widgetFont = settings.widgetFont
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

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost.startListening() }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
        viewModel.reloadApps()
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost.stopListening() }
    }

    private fun pickSystemWidget(): Intent {
        val id = appWidgetHost.allocateAppWidgetId()
        pendingAppWidgetId = id
        return Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        }
    }

    fun handleWidgetPickResult(resultCode: Int, data: Intent?) {
        val id = data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingAppWidgetId)
            ?: pendingAppWidgetId
        if (resultCode == RESULT_OK && id != -1) {
            val info = runCatching { appWidgetManager.getAppWidgetInfo(id) }.getOrNull()
            if (info?.configure != null) {
                // Bind is complete; add directly and let user see/configure via system
                viewModel.addAndroidWidget(id)
            } else {
                viewModel.addAndroidWidget(id)
            }
        } else if (id != -1) {
            runCatching { appWidgetHost.deleteAppWidgetId(id) }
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
    appWidgetHost: AppWidgetHost,
    onAllocateAndPickWidget: () -> Intent
) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val allApps by viewModel.allApps.collectAsStateWithLifecycle()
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
        HomeScreen(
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
            onShowMessage = viewModel::showMessage
        )

        // App Drawer (spring slide up)
        AnimatedVisibility(
            visible = activeOverlay == ActiveOverlay.DRAWER,
            enter = slideInVertically(
                initialOffsetY = { it / 2 },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(spring(stiffness = Spring.StiffnessMedium)),
            exit = slideOutVertically(
                targetOffsetY = { it / 2 },
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            ) + fadeOut()
        ) {
            AppDrawerSheet(
                allApps = allApps,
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
                onToggleLayout = viewModel::setDrawerLayout,
                onToggleSort = viewModel::setDrawerSort,
                onRequestHiddenUnlock = ::requestHiddenUnlock,
                onExitHiddenMode = { viewModel.toggleShowHiddenInDrawer(false) },
                onOpenHiddenManage = { viewModel.setOverlay(ActiveOverlay.HIDDEN_MANAGE) },
                onDismiss = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
        }

        // Control Panel (spring slide down)
        AnimatedVisibility(
            visible = activeOverlay == ActiveOverlay.CONTROL_PANEL,
            enter = slideInVertically(
                initialOffsetY = { -it / 2 },
                animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            ) + fadeIn(),
            exit = slideOutVertically(
                targetOffsetY = { -it / 2 },
                animationSpec = spring(stiffness = Spring.StiffnessMedium)
            ) + fadeOut()
        ) {
            ControlPanelOverlay(
                tiles = controlTiles,
                torchOn = torchOn,
                media = activeMedia,
                notifications = notificationsList,
                batteryInfo = batteryInfo,
                settings = settings,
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
                onClose = { viewModel.setOverlay(ActiveOverlay.NONE) }
            )
        }

        AnimatedVisibility(visible = activeOverlay == ActiveOverlay.CUSTOMIZATION, enter = fadeIn(), exit = fadeOut()) {
            CustomizationScreen(
                settings = settings,
                allApps = allApps,
                customThemePresets = customThemePresets,
                layoutProfiles = layoutProfiles,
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

        // Minimal monochrome toast pill
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 110.dp)
        ) {
            val palette = LaunchTokens.palette
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.inverseSurface,
                modifier = Modifier.background(palette.inverseSurface, RoundedCornerShape(50))
            ) {
                Text(
                    text = toastMessage.orEmpty().uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.onInverseSurface,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                )
            }
        }
    }
}
