package com.example.ui

import android.app.Application
import android.content.pm.LauncherApps
import android.os.UserHandle
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.LaunchServiceGuard
import com.example.data.ActiveOverlay
import com.example.data.DynamicIslandSettings
import com.example.data.AppInfo
import com.example.data.AppShortcutItem
import com.example.data.BackupManager
import com.example.data.BuiltInWidgetType
import com.example.data.ContactResult
import com.example.data.ControlTileEntity
import com.example.data.DrawerLayout
import com.example.data.DrawerSort
import com.example.data.FolderEntity
import com.example.data.GestureAction
import com.example.data.GestureBinding
import com.example.data.GestureType
import com.example.data.HomeItemEntity
import com.example.data.LaunchDatabase
import com.example.data.LaunchRepository
import com.example.data.LauncherSettings
import com.example.data.MediaTrackState
import com.example.data.PermissionStatus
import com.example.data.SettingsStore
import com.example.data.SwipeDownAction
import com.example.data.ThemeMode
import com.example.data.TodoEntity
import com.example.data.WeatherClient
import com.example.data.WeatherState
import com.example.data.WidgetEntity
import com.example.data.deserializeGestureMap
import com.example.data.serializeGestureMap
import android.net.Uri
import com.example.data.CaptureItem
import com.example.data.CaptureKind
import com.example.data.CaptureStorage
import com.example.data.CollectorSticker
import com.example.data.CollectorStorage
import com.example.data.PlacedSticker
import com.example.data.StickerCropShape
import com.example.CrashLogger
import com.example.services.AppLoader
import com.example.services.AwayTimeState
import com.example.services.AwayTimeTracker
import com.example.services.ControlPanelOverlayManager
import com.example.services.DynamicIslandOverlayService
import com.example.services.IconPackHelper
import com.example.services.IconPackInfo
import com.example.services.LaunchAccessibilityService
import com.example.services.LaunchNotificationListenerService
import com.example.services.LiveSystemState
import com.example.services.LiveSystemStateMonitor
import com.example.services.MathEvaluator
import com.example.services.PermissionHelper
import com.example.services.PrivacyIndicatorHelper
import com.example.services.PrivacyState
import com.example.services.SystemControlHelper
import com.example.services.WallpaperColorExtractor
import com.example.ui.components.PreRenderedIconCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext

    private val repository by lazy { LaunchRepository(LaunchDatabase.getInstance(context)) }
    private val settingsStore by lazy { SettingsStore(context) }
    private val collectorStorage by lazy { CollectorStorage(context) }
    private val captureStorage by lazy { CaptureStorage(context) }
    val appLoader by lazy { AppLoader(context) }
    val liveSystemMonitor by lazy { LiveSystemStateMonitor(context) }
    private val weatherClient by lazy { WeatherClient() }

    @Volatile
    private var monitorInitialized = false

    @Volatile
    private var packageCallbackRegistered = false

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _startupError = MutableStateFlow<String?>(null)
    val startupError: StateFlow<String?> = _startupError.asStateFlow()

    private val _settings = MutableStateFlow(LauncherSettings())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private val _liveSystemState = MutableStateFlow(LiveSystemState())
    val liveSystemState: StateFlow<LiveSystemState> = _liveSystemState.asStateFlow()

    val awayState: StateFlow<AwayTimeState> = AwayTimeTracker.state
    val privacyState: StateFlow<PrivacyState> = PrivacyIndicatorHelper.state

    private val _stickers = MutableStateFlow<List<CollectorSticker>>(emptyList())
    val stickers: StateFlow<List<CollectorSticker>> = _stickers.asStateFlow()

    private val _placedStickers = MutableStateFlow<List<PlacedSticker>>(emptyList())
    val placedStickers: StateFlow<List<PlacedSticker>> = _placedStickers.asStateFlow()

    private val _captures = MutableStateFlow<List<CaptureItem>>(emptyList())
    val captures: StateFlow<List<CaptureItem>> = _captures.asStateFlow()

    private val _availableIconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val availableIconPacks: StateFlow<List<IconPackInfo>> = _availableIconPacks.asStateFlow()

    private val _homeItems = MutableStateFlow<List<HomeItemEntity>>(emptyList())
    val homeItems: StateFlow<List<HomeItemEntity>> = _homeItems.asStateFlow()

    private val _folders = MutableStateFlow<List<FolderEntity>>(emptyList())
    val folders: StateFlow<List<FolderEntity>> = _folders.asStateFlow()

    private val _widgets = MutableStateFlow<List<WidgetEntity>>(emptyList())
    val widgets: StateFlow<List<WidgetEntity>> = _widgets.asStateFlow()

    private val _controlTiles = MutableStateFlow<List<ControlTileEntity>>(emptyList())
    val controlTiles: StateFlow<List<ControlTileEntity>> = _controlTiles.asStateFlow()

    private val _todos = MutableStateFlow<List<TodoEntity>>(emptyList())
    val todos: StateFlow<List<TodoEntity>> = _todos.asStateFlow()

    private val _noteText = MutableStateFlow("")
    val noteText: StateFlow<String> = _noteText.asStateFlow()

    private val _hiddenAppKeys = MutableStateFlow<Set<String>>(emptySet())
    val hiddenAppKeys: StateFlow<Set<String>> = _hiddenAppKeys.asStateFlow()

    private val _iconOverrides = MutableStateFlow<Map<String, String>>(emptyMap())
    val iconOverrides: StateFlow<Map<String, String>> = _iconOverrides.asStateFlow()

    val notificationCounts: StateFlow<Map<String, Int>> = LaunchNotificationListenerService.notificationCounts
    val notificationsList = LaunchNotificationListenerService.notificationsList
    val activeMedia: StateFlow<MediaTrackState> = LaunchNotificationListenerService.activeMedia

    private val _widgetConfigs = MutableStateFlow<Map<Long, com.example.data.WidgetStyleConfig>>(emptyMap())
    val widgetConfigs: StateFlow<Map<Long, com.example.data.WidgetStyleConfig>> = _widgetConfigs.asStateFlow()

    private val _widgetPresets = MutableStateFlow<List<com.example.data.WidgetPreset>>(emptyList())
    val widgetPresets: StateFlow<List<com.example.data.WidgetPreset>> = _widgetPresets.asStateFlow()

    private val _customThemePresets = MutableStateFlow<List<com.example.data.ThemePreset>>(emptyList())
    val customThemePresets: StateFlow<List<com.example.data.ThemePreset>> = _customThemePresets.asStateFlow()

    private val _layoutProfiles = MutableStateFlow<List<com.example.data.LayoutProfile>>(emptyList())
    val layoutProfiles: StateFlow<List<com.example.data.LayoutProfile>> = _layoutProfiles.asStateFlow()

    private val _pinnedNotes = MutableStateFlow(listOf("", "", "", ""))
    val pinnedNotes: StateFlow<List<String>> = _pinnedNotes.asStateFlow()

    private val _extras = MutableStateFlow(com.example.data.LauncherExtrasState())
    val extras: StateFlow<com.example.data.LauncherExtrasState> = _extras.asStateFlow()

    private val _editingWidgetId = MutableStateFlow<Long?>(null)
    val editingWidgetId: StateFlow<Long?> = _editingWidgetId.asStateFlow()

    private val _stopwatchLaps = MutableStateFlow<List<Long>>(emptyList())
    val stopwatchLaps: StateFlow<List<Long>> = _stopwatchLaps.asStateFlow()

    val stepsCount: StateFlow<Int> = com.example.services.DeviceTelemetryHelper.stepsCount

    private val _allApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val allApps: StateFlow<List<AppInfo>> = _allApps.asStateFlow()

    private val _appsByKey = MutableStateFlow<Map<String, AppInfo>>(emptyMap())
    val appsByKey: StateFlow<Map<String, AppInfo>> = _appsByKey.asStateFlow()

    private val _activeOverlay = MutableStateFlow(ActiveOverlay.NONE)
    val activeOverlay: StateFlow<ActiveOverlay> = _activeOverlay.asStateFlow()

    private val _isEditMode = MutableStateFlow(false)
    val isEditMode: StateFlow<Boolean> = _isEditMode.asStateFlow()

    private val _currentPage = MutableStateFlow(0)
    val currentPage: StateFlow<Int> = _currentPage.asStateFlow()

    private val _openFolderId = MutableStateFlow<Long?>(null)
    val openFolderId: StateFlow<Long?> = _openFolderId.asStateFlow()

    private val _hiddenVaultUnlocked = MutableStateFlow(false)
    val hiddenVaultUnlocked: StateFlow<Boolean> = _hiddenVaultUnlocked.asStateFlow()

    private val _showHiddenInDrawer = MutableStateFlow(false)
    val showHiddenInDrawer: StateFlow<Boolean> = _showHiddenInDrawer.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _contactResults = MutableStateFlow<List<ContactResult>>(emptyList())
    val contactResults: StateFlow<List<ContactResult>> = _contactResults.asStateFlow()

    private val _mathResult = MutableStateFlow<String?>(null)
    val mathResult: StateFlow<String?> = _mathResult.asStateFlow()

    private val _weather = MutableStateFlow(WeatherState())
    val weather: StateFlow<WeatherState> = _weather.asStateFlow()

    private val _permissions = MutableStateFlow<List<PermissionStatus>>(emptyList())
    val permissions: StateFlow<List<PermissionStatus>> = _permissions.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _torchOn = MutableStateFlow(false)
    val torchOn: StateFlow<Boolean> = _torchOn.asStateFlow()

    private val _batteryInfo = MutableStateFlow(0 to false)
    val batteryInfo: StateFlow<Pair<Int, Boolean>> = _batteryInfo.asStateFlow()

    private val _stopwatchRunning = MutableStateFlow(false)
    val stopwatchRunning: StateFlow<Boolean> = _stopwatchRunning.asStateFlow()
    private val _stopwatchElapsedMs = MutableStateFlow(0L)
    val stopwatchElapsedMs: StateFlow<Long> = _stopwatchElapsedMs.asStateFlow()
    private var stopwatchJob: Job? = null
    private var contactSearchJob: Job? = null

    private val _movingItem = MutableStateFlow<HomeItemEntity?>(null)
    val movingItem: StateFlow<HomeItemEntity?> = _movingItem.asStateFlow()

    private val _selectedAppForMenu = MutableStateFlow<AppInfo?>(null)
    val selectedAppForMenu: StateFlow<AppInfo?> = _selectedAppForMenu.asStateFlow()

    private val _selectedHomeItemForMenu = MutableStateFlow<HomeItemEntity?>(null)
    val selectedHomeItemForMenu: StateFlow<HomeItemEntity?> = _selectedHomeItemForMenu.asStateFlow()

    private val _drawerDragApp = MutableStateFlow<AppInfo?>(null)
    val drawerDragApp: StateFlow<AppInfo?> = _drawerDragApp.asStateFlow()

    /** Filtered & sorted drawer apps computed off the main thread for jitter-free 120Hz scrolling. */
    val filteredDrawerApps: StateFlow<List<AppInfo>> = combine(
        _allApps,
        hiddenAppKeys,
        _searchQuery,
        settings,
        _showHiddenInDrawer
    ) { all, hidden, query, s, showHidden ->
        val base = if (showHidden) all.filter { it.key in hidden } else all.filter { it.key !in hidden }
        val q = query.trim().lowercase()
        val matching = if (q.isEmpty()) base else base.filter {
            it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
        }
        when (s.drawerSort) {
            DrawerSort.NAME -> matching.sortedBy { it.label.lowercase() }
            DrawerSort.USAGE -> matching.sortedWith(
                compareByDescending<AppInfo> { it.usageTimeMs }.thenBy { it.label.lowercase() }
            )
            DrawerSort.INSTALL_DATE -> matching.sortedWith(
                compareByDescending<AppInfo> { it.installTimeMs }.thenBy { it.label.lowercase() }
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            if (packageName != null) appLoader.clearCacheForPackage(packageName)
            PreRenderedIconCache.clear()
            reloadApps()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            PreRenderedIconCache.clear()
            reloadApps()
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            if (packageName != null) appLoader.clearCacheForPackage(packageName)
            PreRenderedIconCache.clear()
            reloadApps()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            PreRenderedIconCache.clear()
            reloadApps()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            PreRenderedIconCache.clear()
            reloadApps()
        }
    }

    init {
        viewModelScope.launch(Dispatchers.IO) {
            startStartupAsync()
        }
    }

    private fun recordStartupFailure(stage: String, throwable: Throwable) {
        val msg = "$stage: ${throwable.message ?: throwable::class.java.simpleName}"
        Log.d("LaunchStartup", msg, throwable)
        _startupError.value = _startupError.value?.let { "$it\n$msg" } ?: msg
    }

    private suspend fun startStartupAsync() {
        try {
            // 1. Safe in-memory derived index
            viewModelScope.launch(Dispatchers.Default) {
                runCatching {
                    _allApps.collect { list ->
                        _appsByKey.value = buildMap {
                            list.forEach { app ->
                                put(app.key, app)
                                putIfAbsent("${app.packageName}|${app.userSerial}", app)
                            }
                        }
                    }
                }.onFailure { recordStartupFailure("appsByKey", it) }
            }

            // 2. DataStore flows (each isolated so one error never blocks others)
            runCatching {
                val store = settingsStore
                if (CrashLogger.needsServiceReset(context)) {
                    LaunchServiceGuard.resetAll()
                    runCatching {
                        store.update { s ->
                            val island = DynamicIslandSettings.fromJson(s.dynamicIslandJson).copy(enabled = false)
                            s.copy(
                                overlayPanelEnabled = false,
                                navGesturesEnabled = false,
                                dynamicIslandJson = island.toJson()
                            )
                        }
                    }.onFailure { recordStartupFailure("serviceReset", it) }
                    CrashLogger.clearServiceResetFlag(context)
                }
                viewModelScope.launch(Dispatchers.IO) {
                    store.settingsFlow
                        .catch { recordStartupFailure("settingsFlow", it) }
                        .collect { _settings.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    store.widgetConfigsFlow
                        .catch { recordStartupFailure("widgetConfigsFlow", it) }
                        .collect { _widgetConfigs.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    store.widgetPresetsFlow
                        .catch { recordStartupFailure("widgetPresetsFlow", it) }
                        .collect { _widgetPresets.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    store.themePresetsFlow
                        .catch { recordStartupFailure("themePresetsFlow", it) }
                        .collect { _customThemePresets.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    store.profilesFlow
                        .catch { recordStartupFailure("profilesFlow", it) }
                        .collect { _layoutProfiles.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    store.pinnedNotesFlow
                        .catch { recordStartupFailure("pinnedNotesFlow", it) }
                        .collect { _pinnedNotes.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    store.extrasFlow
                        .catch { recordStartupFailure("extrasFlow", it) }
                        .collect { _extras.value = it }
                }
                // Wait briefly for initial settings snapshot before loading icon pack
                runCatching { _settings.value = store.settingsFlow.first() }
            }.onFailure { recordStartupFailure("settingsStore", it) }

            runCatching {
                val collector = collectorStorage
                viewModelScope.launch(Dispatchers.IO) {
                    collector.stickersFlow
                        .catch { recordStartupFailure("stickersFlow", it) }
                        .collect { _stickers.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    collector.placedFlow
                        .catch { recordStartupFailure("placedFlow", it) }
                        .collect { _placedStickers.value = it }
                }
            }.onFailure { recordStartupFailure("collectorStorage", it) }

            runCatching {
                val capture = captureStorage
                viewModelScope.launch(Dispatchers.IO) {
                    capture.capturesFlow
                        .catch { recordStartupFailure("capturesFlow", it) }
                        .collect { _captures.value = it }
                }
            }.onFailure { recordStartupFailure("captureStorage", it) }

            // 3. Room database initialization, seeding & flow observation off main thread
            runCatching {
                val repo = repository
                repo.ensureDefaultsSeeded()
                viewModelScope.launch(Dispatchers.IO) {
                    repo.homeItems
                        .catch { recordStartupFailure("homeItems", it) }
                        .collect { _homeItems.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    repo.folders
                        .catch { recordStartupFailure("folders", it) }
                        .collect { _folders.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    repo.widgets
                        .catch { recordStartupFailure("widgets", it) }
                        .collect { _widgets.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    repo.controlTiles
                        .catch { recordStartupFailure("controlTiles", it) }
                        .collect { _controlTiles.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    repo.todos
                        .catch { recordStartupFailure("todos", it) }
                        .collect { _todos.value = it }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    repo.note
                        .catch { recordStartupFailure("note", it) }
                        .collect { _noteText.value = it?.content.orEmpty() }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    repo.hiddenApps
                        .catch { recordStartupFailure("hiddenApps", it) }
                        .collect { list -> _hiddenAppKeys.value = list.map { it.appKey }.toSet() }
                }
                viewModelScope.launch(Dispatchers.IO) {
                    repo.iconOverrides
                        .catch { recordStartupFailure("iconOverrides", it) }
                        .collect { list -> _iconOverrides.value = list.associate { it.appKey to it.overrideCode } }
                }
            }.onFailure { recordStartupFailure("roomDatabase", it) }

            // 4. Live system state & battery
            runCatching {
                val monitor = liveSystemMonitor
                monitorInitialized = true
                viewModelScope.launch(Dispatchers.IO) {
                    monitor.state.collect { st ->
                        _liveSystemState.value = st
                        _batteryInfo.value = (st.batteryPct ?: 0) to (st.isCharging == true)
                        _torchOn.value = st.torchOn == true
                    }
                }
                monitor.refreshAll()
            }.onFailure { recordStartupFailure("liveSystemMonitor", it) }

            // 5. Installed apps, icons & package callback
            runCatching {
                appLoader.registerPackageCallback(packageCallback)
                packageCallbackRegistered = true
            }.onFailure { recordStartupFailure("packageCallback", it) }

            runCatching {
                _availableIconPacks.value = IconPackHelper.discoverIconPacks(context)
            }.onFailure { recordStartupFailure("iconPacks", it) }

            runCatching {
                val rawApps = appLoader.loadInstalledApps(includeUsage = true)
                val apps = applyIconPackIfSelected(rawApps, _settings.value.selectedIconPackPackage)
                _allApps.value = apps
                runCatching { repository.seedInitialAppsIfEmpty(apps) }
                    .onFailure { recordStartupFailure("seedApps", it) }
                if (appLoader.lastLoadSummary.isNotBlank()) Log.d("LaunchIcons", appLoader.lastLoadSummary)
            }.onFailure { recordStartupFailure("loadApps", it) }

            // 6. Permissions, weather & wallpaper colors
            runCatching { refreshPermissions() }.onFailure { recordStartupFailure("permissions", it) }
            runCatching { refreshWeather() }.onFailure { recordStartupFailure("weather", it) }
            runCatching { applyWallpaperColorsIfEnabled() }.onFailure { recordStartupFailure("wallpaperColors", it) }
        } catch (t: Throwable) {
            recordStartupFailure("startup", t)
        } finally {
            _isLoading.value = false
        }
    }

    fun startSystemMonitoring() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val monitor = liveSystemMonitor
                monitorInitialized = true
                monitor.start()
            }.onFailure { recordStartupFailure("startSystemMonitoring", it) }
        }
    }

    fun stopSystemMonitoring() {
        if (monitorInitialized) {
            runCatching { liveSystemMonitor.stop() }
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (monitorInitialized) {
            runCatching { liveSystemMonitor.stop() }
        }
        if (packageCallbackRegistered) {
            runCatching { appLoader.unregisterPackageCallback(packageCallback) }
        }
        stopwatchJob?.cancel()
        contactSearchJob?.cancel()
    }

    fun reloadApps() {
        viewModelScope.launch {
            runCatching {
                _availableIconPacks.value = withContext(Dispatchers.IO) { IconPackHelper.discoverIconPacks(context) }
                val raw = withContext(Dispatchers.IO) { appLoader.loadInstalledApps(includeUsage = true) }
                _allApps.value = applyIconPackIfSelected(raw, settings.value.selectedIconPackPackage)
                if (appLoader.lastLoadSummary.isNotBlank()) Log.d("LaunchIcons", appLoader.lastLoadSummary)
                liveSystemMonitor.refreshAll()
            }.onFailure { e ->
                Log.e("LauncherViewModel", "reloadApps failed", e)
            }
        }
    }

    fun refreshBatteryOnly() {
        refreshSystemState()
    }

    fun refreshSystemState() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { liveSystemMonitor.refreshAll() }
        }
    }

    private suspend fun applyIconPackIfSelected(apps: List<AppInfo>, packPkg: String?): List<AppInfo> {
        if (packPkg.isNullOrBlank()) return apps
        return withContext(Dispatchers.IO) {
            val iconMap = runCatching { IconPackHelper.loadIconMap(context, packPkg) }.getOrDefault(emptyMap())
            if (iconMap.isEmpty()) return@withContext apps
            apps.map { app ->
                val bmp = runCatching {
                    IconPackHelper.loadPackIconBitmap(context, packPkg, iconMap, app.packageName, app.activityName)
                }.getOrNull()
                if (bmp != null) {
                    app.copy(icon = bmp, monochromeGlyph = appLoader.extractGlyphFromBitmap(bmp, 128))
                } else app
            }
        }
    }

    fun setIconPack(packPkg: String?) {
        updateSettings { it.copy(selectedIconPackPackage = packPkg) }
        viewModelScope.launch {
            runCatching {
                PreRenderedIconCache.clear()
                val raw = withContext(Dispatchers.IO) { appLoader.loadInstalledApps(includeUsage = true) }
                _allApps.value = applyIconPackIfSelected(raw, packPkg)
                Log.d("LaunchIcons", if (packPkg == null) "Default icons restored" else "Icon pack applied: $packPkg")
            }.onFailure { e ->
                Log.e("LauncherViewModel", "setIconPack failed", e)
            }
        }
    }

    fun applyWallpaperColorsIfEnabled(forceEnable: Boolean = false) {
        if (!forceEnable && settings.value.performanceMode) return
        val enabled = forceEnable || settings.value.wallpaperColorsEnabled
        if (!enabled) return
        viewModelScope.launch(Dispatchers.IO) {
            val result = runCatching { WallpaperColorExtractor.extract(context) }.getOrNull()
            if (result != null) {
                updateSettings {
                    it.copy(
                        wallpaperColorsEnabled = true,
                        accentColorHex = result.accentHex,
                        iconTintColorHex = result.tintHex
                    )
                }
            }
        }
    }

    fun createSticker(uri: Uri, label: String, shape: StickerCropShape, cutoutBg: Boolean, monochrome: Boolean) {
        viewModelScope.launch {
            val sticker = collectorStorage.createStickerFromUri(uri, label, shape, cutoutBg, monochrome)
            showMessage(if (sticker != null) "Sticker saved to Collector" else "Could not create sticker")
        }
    }

    fun placeSticker(sticker: CollectorSticker) {
        viewModelScope.launch {
            collectorStorage.placeStickerOnHome(sticker, _currentPage.value)
            setOverlay(ActiveOverlay.NONE)
            showMessage("Sticker placed on page ${_currentPage.value + 1}")
        }
    }

    fun updatePlacedSticker(updated: PlacedSticker) {
        viewModelScope.launch { collectorStorage.updatePlacedSticker(updated) }
    }

    fun removePlacedSticker(instanceId: String) {
        viewModelScope.launch { collectorStorage.removePlacedSticker(instanceId) }
    }

    fun deleteSticker(stickerId: String) {
        viewModelScope.launch { collectorStorage.deleteSticker(stickerId) }
    }

    fun addCaptureNote(text: String, kind: CaptureKind) {
        viewModelScope.launch {
            val added = captureStorage.addNote(text, kind)
            if (added != null) showMessage("Captured (${added.tag})")
        }
    }

    fun addCapturePhoto(uri: Uri, caption: String) {
        viewModelScope.launch {
            val added = captureStorage.addPhoto(uri, caption)
            showMessage(if (added != null) "Photo captured" else "Could not save photo")
        }
    }

    fun deleteCapture(id: String) {
        viewModelScope.launch { captureStorage.deleteCapture(id) }
    }

    fun clearAwayHistory() {
        viewModelScope.launch {
            AwayTimeTracker.clearHistory(context)
            showMessage("Away Time history cleared")
        }
    }

    fun batchMoveItems(itemIds: Set<Long>, deltaPage: Int) {
        if (itemIds.isEmpty()) return
        val maxPage = (settings.value.pageCount - 1).coerceAtLeast(0)
        viewModelScope.launch {
            homeItems.value.filter { it.id in itemIds && !it.isDock }.forEach { item ->
                val targetPage = (item.page + deltaPage).coerceIn(0, maxPage)
                repository.moveHomeItem(item.id, targetPage, item.row, item.col, false, -1)
            }
            showMessage("Moved ${itemIds.size} item(s)")
        }
    }

    fun batchRemoveItems(itemIds: Set<Long>, widgetIds: Set<Long>) {
        if (itemIds.isEmpty() && widgetIds.isEmpty()) return
        viewModelScope.launch {
            homeItems.value.filter { it.id in itemIds }.forEach { item ->
                if (item.itemType == "FOLDER" && item.folderId != null) {
                    repository.deleteFolderAndItem(item.id, item.folderId)
                } else {
                    repository.removeHomeItem(item.id)
                }
            }
            widgetIds.forEach { wid -> repository.deleteWidget(wid) }
            showMessage("Removed ${itemIds.size + widgetIds.size} item(s)")
        }
    }

    fun refreshPermissions() {
        _permissions.value = PermissionHelper.checkAll(context)
        liveSystemMonitor.refreshAll()
    }

    fun runSelfCheck(): List<Pair<String, String>> {
        liveSystemMonitor.refreshAll()
        val st = liveSystemMonitor.state.value
        val perms = PermissionHelper.checkAll(context)
        val out = mutableListOf<Pair<String, String>>()
        out.add("STARTUP STATE" to if (_isLoading.value) "LOADING" else "READY")
        _startupError.value?.let { out.add("STARTUP ERROR" to "ERROR: ${it.take(120)}") }
        out.add("CRASH LOG" to if (CrashLogger.hasLastCrash(context)) "CRASH RECORDED" else "CLEAN")
        out.add("SERVICE: CONTROL PANEL" to ControlPanelOverlayManager.activeWindowMode.value)
        out.add("SERVICE: DYNAMIC ISLAND" to if (DynamicIslandOverlayService.isRunning.value) "RUNNING" else "STOPPED")
        out.add("SERVICE: ACCESSIBILITY" to if (LaunchAccessibilityService.isAvailable()) "CONNECTED" else "DISCONNECTED")
        out.add("SERVICE: NOTIF LISTENER" to if (LaunchNotificationListenerService.isConnected.value) "CONNECTED (${notificationsList.value.size})" else "DISCONNECTED")
        out.add("SERVICE: AWAY TIME" to "TRACKER (DATASTORE)")
        out.add("LOADED APPS" to "${_allApps.value.size} (${_allApps.value.count { it.isWorkProfile }} work)")
        out.add("ICON SUMMARY" to appLoader.lastLoadSummary.ifBlank { "Pending" })
        out.add("BATTERY (LIVE)" to "${st.batteryPct?.let { "$it%" } ?: "UNKNOWN"} · ${when (st.isCharging) { true -> "CHARGING"; false -> "DISCHARGING"; null -> "UNKNOWN" }}")
        out.add("BLUETOOTH" to when {
            !st.btPermissionGranted -> "HIDDEN · PERM: MISSING (BLUETOOTH_CONNECT)"
            st.bluetoothEnabled == null -> "UNKNOWN · PERM: GRANTED"
            st.bluetoothEnabled == false -> "OFF · PERM: GRANTED"
            st.bluetoothConnected == true -> "ON · CONNECTED (${st.bluetoothDeviceName ?: "device"}) · PERM: GRANTED"
            else -> "ON · IDLE · PERM: GRANTED"
        })
        out.add("WI-FI" to when {
            st.wifiConnected -> "CONNECTED · LVL ${st.wifiSignalLevel ?: "?"}/4${st.wifiSsid?.let { " · $it" } ?: ""} · LOC PERM: ${if (st.hasLocationPermission) "GRANTED" else "MISSING"}"
            st.wifiEnabled == true -> "ON (NOT CONNECTED) · LOC PERM: ${if (st.hasLocationPermission) "GRANTED" else "MISSING"}"
            st.wifiEnabled == false -> "OFF"
            else -> "UNKNOWN"
        })
        out.add("MOBILE / SIM" to when {
            !st.hasSim -> "NO SIM · PHONE PERM: ${if (st.hasReadPhoneState) "GRANTED" else "MISSING"}"
            st.mobileServiceState == "SOS" -> "SOS · ${st.carrierName ?: "—"} · DATA: ${when (st.mobileDataEnabled) { true -> "ON"; false -> "OFF"; null -> "UNKNOWN" }}"
            st.mobileServiceState == "NO SERVICE" -> "NO SERVICE · ${st.carrierName ?: "—"} · DATA: ${when (st.mobileDataEnabled) { true -> "ON"; false -> "OFF"; null -> "UNKNOWN" }}"
            st.mobileConnected -> "${st.mobileNetworkType ?: "DATA"} · LVL ${st.mobileSignalLevel ?: "?"}/4 · ${st.carrierName ?: "—"} · DATA: ${when (st.mobileDataEnabled) { true -> "ON"; false -> "OFF"; null -> "UNKNOWN" }}"
            else -> "DATA: ${when (st.mobileDataEnabled) { true -> "ON"; false -> "OFF"; null -> "UNKNOWN" }} · ${st.carrierName ?: "—"} · PHONE PERM: ${if (st.hasReadPhoneState) "GRANTED" else "MISSING"}"
        })
        out.add("AIRPLANE MODE" to when (st.airplaneModeOn) { true -> "ON"; false -> "OFF"; null -> "UNKNOWN" })
        out.add("DND FILTER" to "${SystemControlHelper.dndFilterLabel(st.dndFilterRaw)} (raw=${st.dndFilterRaw ?: "null"}) · ACTIVE=${when (st.dndEnabled) { true -> "YES"; false -> "NO"; null -> "UNKNOWN" }} · POLICY: ${if (st.hasDndPolicy) "GRANTED" else "MISSING"}")
        out.add("LOCATION" to "${when (st.locationEnabled) { true -> "ON"; false -> "OFF"; null -> "UNKNOWN" }} · PERM: ${if (st.hasLocationPermission) "GRANTED" else "MISSING"}")
        out.add("HOTSPOT" to when (st.hotspotEnabled) { true -> "ON"; false -> "OFF"; null -> "UNKNOWN" })
        out.add("VPN" to when (st.vpnActive) { true -> "ACTIVE"; false -> "OFF"; null -> "UNKNOWN" })
        out.add("NEXT ALARM" to (st.nextAlarmText?.let { "$it (${st.nextAlarmPackage ?: "unknown pkg"})" } ?: "NONE"))
        out.add("ROTATION LOCK" to "${when (st.rotationLocked) { true -> "LOCKED"; false -> "AUTO-ROTATE"; null -> "UNKNOWN" }} · WRITE_SETTINGS: ${if (st.hasWriteSettings) "GRANTED" else "MISSING"}")
        out.add("BATTERY SAVER" to when (st.batterySaverOn) { true -> "ON"; false -> "OFF"; null -> "UNKNOWN" })
        out.add("TORCH" to when (st.torchOn) { true -> "ON"; false -> "OFF"; null -> "UNKNOWN" })
        out.add("RINGER MODE" to "${st.ringerLabel?.uppercase() ?: "UNKNOWN"} (raw=${st.ringerMode ?: "null"})")
        out.add("BRIGHTNESS" to (st.brightnessFraction?.let { "${(it * 100).toInt()}%" } ?: "UNKNOWN"))
        out.add("VOLUME" to (st.volumeFraction?.let { "${(it * 100).toInt()}%" } ?: "UNKNOWN"))
        val a11yToggleStatus = com.example.services.AccessibilityToggleController.getAccessStatus(context)
        val restrictedState = com.example.services.AccessibilityToggleController.readRestrictedSettingsState(context)
        val openMethod = com.example.services.AccessibilityToggleController.getLastWorkingMethod(context)?.displayLabel ?: "NONE YET"
        val tilesFound = com.example.services.AccessibilityToggleController.getLastTilesFound(context)
        val lastToggleResult = com.example.services.AccessibilityToggleController.getLastResult(context)
        out.add("DIRECT TOGGLES" to if (settings.value.directTogglesEnabled) "ON" else "OFF")
        out.add("A11Y TOGGLE STATUS" to a11yToggleStatus.label.uppercase())
        out.add("RESTRICTED SETTINGS" to restrictedState)
        out.add("OPEN METHOD USED" to openMethod)
        out.add("TILES FOUND" to if (tilesFound.isEmpty()) "NONE YET" else tilesFound.joinToString(", "))
        out.add("LAST TOGGLE RESULT" to lastToggleResult)
        val s = settings.value
        val ex = extras.value
        val stackCount = ex.stackWidgetTypesCsv.count { (_, csv) -> csv.isNotBlank() }
        val swipeIconCount = ex.appConfigs.values.count {
            it.swipeUpAction != com.example.data.IconGestureAction.NONE || it.swipeDownAction != com.example.data.IconGestureAction.NONE
        }
        val activeTimersCount = ex.appConfigs.values.count { it.dailyTimerMinutes > 0 }
        val calPerm = com.example.services.CalendarHelper.hasReadCalendar(context)
        val usagePerm = PermissionHelper.hasUsageAccess(context)
        out.add("HOME EXTRAS" to "SCROLL=${s.scrollableWidgetsEnabled} OVERLAP=${s.overlappingWidgetsEnabled} STACK=${s.stackWidgetsEnabled} (stacked=$stackCount, autoRot=${s.stackAutoRotateEnabled}, vert=${s.stackVerticalSwipeEnabled}) INF=${s.infinitePageScrollEnabled} PARALLAX=${s.wallpaperParallaxEnabled}")
        out.add("FOLDER / LABELS" to "FOLDER=${s.folderStyle.name} OUTLINE=${s.homeLabelOutlineEnabled} LINES=${s.homeLabelMaxLines} PIN=${if (s.layoutLockPinHash != null) "SET" else "OFF"}")
        out.add("DYNAMIC ICONS" to "CAL=${s.dynamicCalendarIconEnabled} CLK=${s.dynamicClockIconEnabled} SWIPE_HOME=${s.iconSwipeGesturesEnabled} SWIPE_DOCK=${s.dockSwipeActionsEnabled} (configured=$swipeIconCount)")
        out.add("DRAWER EXTRAS" to "CAT=${s.drawerCategoriesEnabled} REC=${s.drawerRecentRowEnabled} SUG=${s.drawerSuggestedRowEnabled} NEW=${s.drawerRecentlyInstalledEnabled} FAV=${s.drawerFavoritesRowEnabled} PAGE=${s.drawerPagingMode.name} BLUR=${s.drawerBlurOnOpenEnabled}")
        out.add("SEARCH / GESTURES" to "VOICE=${s.voiceSearchEnabled} CLIP=${s.clipboardSuggestionsEnabled} RECS=${s.recentSearchesEnabled} SHORTCUTS=${s.searchShortcutsEnabled} VOL=${s.volumeKeyShortcutsEnabled} SHAKE=${s.shakeShortcutEnabled} DOCK2X=${s.dockDoubleTapAction.name}")
        out.add("FEED & SMART" to "FEED=${s.feedPageEnabled} FEED_CAL=${s.feedCalendarEnabled} (READ_CAL=${if (calPerm) "GRANTED" else "MISSING"}) (${ex.feedTasks.size} tasks, ${ex.rssFeedUrls.size} rss) WB=${s.wellbeingSummaryEnabled} TIMERS=${s.appTimersEnabled} (count=$activeTimersCount, USAGE=${if (usagePerm) "GRANTED" else "MISSING"}) FOCUS=${s.focusModeEnabled} THEME=${s.autoThemeSchedule.name} BATT_AWARE=${s.batteryAwareModeEnabled}@${s.batteryAwareThresholdPct}%")
        out.add("CUSTOM & BACKUP" to "MAT_YOU=${s.materialYouEnabled} FONT=${if (s.customFontPath != null) "CUSTOM" else "DEFAULT"} SCALE=${"%.2f".format(s.globalFontScaleMultiplier)}x TRANS=${s.appTransitionStyle.name} LAND=${s.landscapeSeparateGridEnabled} PRESETS=${ex.layoutPresets.size} LOCAL_BK=${if (s.localBackupTreeUri != null) "SET" else "OFF"} AUTO_H=${s.autoBackupIntervalHours} LAST_BK=${s.lastAutoBackupStatus} REVOKED=${s.autoBackupPermissionRevoked}")
        val recentCount = s.recentWidgetsCsv.split(",").count { it.isNotBlank() }
        val dockHidden = s.dockHiddenPagesCsv.ifBlank { "NONE" }
        out.add("SURFACE STYLE" to "STYLE=${s.materialStyle.name} GLOW=${s.glowMode.name}(#${s.glowColorHex.toString(16).uppercase()}) CORNER=${s.cornerShapeMode.name}")
        out.add("ADVANCED DOCK" to "MODE=${s.dockMode.name} HIDDEN_PAGES=$dockHidden")
        out.add("DRAWER & PRIVACY" to "AUTO_KB=${s.drawerAutoKeyboard} FOLDERS=${s.drawerFoldersEnabled} PRIV_SPACE=${s.twoFingerPrivateSpaceEnabled}")
        out.add("ONLINE & RECENTS" to "CAT_LOOKUP=${s.onlineCategoryLookupEnabled} ALBUM_ART=${s.onlineAlbumArtEnabled} RECENT_WIDGETS=$recentCount")
        perms.forEach { p ->
            out.add("PERM: ${p.kind.title.uppercase()}" to if (p.granted) "GRANTED" else "MISSING")
        }
        Log.d("LaunchSelfCheck", out.joinToString(" | ") { "${it.first}=${it.second}" })
        return out
    }

    fun showMessage(message: String) {
        Log.d("LaunchMsg", message)
    }

    fun clearMessage() {
        _toastMessage.value = null
    }

    fun setOverlay(overlay: ActiveOverlay) {
        _activeOverlay.value = overlay
        if (overlay != ActiveOverlay.DRAWER) {
            _searchQuery.value = ""
            _contactResults.value = emptyList()
            _mathResult.value = null
            _showHiddenInDrawer.value = false
            if (settings.value.hiddenAppsLocked) {
                _hiddenVaultUnlocked.value = false
            }
        }
        if (overlay == ActiveOverlay.PERMISSIONS || overlay == ActiveOverlay.CONTROL_PANEL) {
            refreshPermissions()
        }
    }

    fun navigateBack(): Boolean {
        return when {
            _openFolderId.value != null -> {
                _openFolderId.value = null
                true
            }
            _movingItem.value != null -> {
                _movingItem.value = null
                true
            }
            _activeOverlay.value == ActiveOverlay.HIDDEN_MANAGE -> {
                _activeOverlay.value = ActiveOverlay.SETTINGS
                true
            }
            _activeOverlay.value != ActiveOverlay.NONE -> {
                setOverlay(ActiveOverlay.NONE)
                true
            }
            _isEditMode.value -> {
                _isEditMode.value = false
                true
            }
            else -> false
        }
    }

    fun setCurrentPage(page: Int) {
        _currentPage.value = page.coerceIn(0, (settings.value.pageCount - 1).coerceAtLeast(0))
    }

    fun setEditMode(enabled: Boolean) {
        _isEditMode.value = enabled
        if (!enabled) _movingItem.value = null
    }

    fun startMovingItem(item: HomeItemEntity) {
        _movingItem.value = item
        _isEditMode.value = true
    }

    fun dropMovingItemAt(page: Int, row: Int, col: Int, isDock: Boolean = false, dockSlot: Int = -1) {
        val item = _movingItem.value ?: return
        viewModelScope.launch {
            val occupant = homeItems.value.firstOrNull {
                it.id != item.id &&
                    it.isDock == isDock &&
                    ((isDock && it.dockSlot == dockSlot) || (!isDock && it.page == page && it.row == row && it.col == col))
            }
            if (occupant != null && !isDock && item.itemType == "APP" && occupant.itemType == "APP" &&
                item.appKey != null && occupant.appKey != null
            ) {
                // Dropping one app on another creates a folder!
                repository.createFolder(
                    name = "Folder",
                    appKeys = listOf(occupant.appKey, item.appKey),
                    page = page,
                    row = row,
                    col = col
                )
                repository.removeHomeItem(occupant.id)
                repository.removeHomeItem(item.id)
                showMessage("Folder created")
            } else if (occupant != null && !isDock && item.itemType == "APP" && occupant.itemType == "FOLDER" &&
                item.appKey != null && occupant.folderId != null
            ) {
                val folder = folders.value.firstOrNull { it.id == occupant.folderId }
                if (folder != null) {
                    val keys = folder.appKeysCsv.split(",").filter { it.isNotBlank() } + item.appKey
                    repository.updateFolderApps(folder.id, keys)
                    repository.removeHomeItem(item.id)
                    showMessage("Added to ${folder.name}")
                }
            } else if (occupant != null) {
                // Swap positions cleanly
                repository.moveHomeItem(occupant.id, item.page, item.row, item.col, item.isDock, item.dockSlot)
                repository.moveHomeItem(item.id, page, row, col, isDock, dockSlot)
            } else {
                repository.moveHomeItem(item.id, page, row, col, isDock, dockSlot)
            }
            _movingItem.value = null
        }
    }

    fun startDrawerDrag(app: AppInfo) {
        _drawerDragApp.value = app
        _activeOverlay.value = ActiveOverlay.NONE
        _isEditMode.value = true
    }

    fun cancelDrawerDrag() {
        _drawerDragApp.value = null
    }

    private fun normalizeAppKeyMatch(existingKey: String?, app: AppInfo): Boolean {
        if (existingKey.isNullOrBlank()) return false
        return existingKey == app.key || existingKey == "${app.packageName}|${app.userSerial}"
    }

    fun dropExternalAppAt(
        app: AppInfo,
        page: Int,
        row: Int,
        col: Int,
        isDock: Boolean = false,
        dockSlot: Int = -1
    ) {
        viewModelScope.launch {
            runCatching {
                val safePage = page.coerceIn(0, (settings.value.pageCount - 1).coerceAtLeast(0))
                if (isDock) {
                    val slot = dockSlot.coerceIn(0, 3)
                    val occupant = homeItems.value.firstOrNull { it.isDock && it.dockSlot == slot }
                    val existingElsewhere = homeItems.value.firstOrNull { it.isDock && normalizeAppKeyMatch(it.appKey, app) }
                    if (existingElsewhere != null && existingElsewhere.id != occupant?.id) {
                        repository.moveHomeItem(existingElsewhere.id, 0, 0, slot, true, slot)
                        Log.d("LaunchHome", "DROP_DOCK MOVE key=${app.key} slot=$slot")
                        showMessage("Added to Dock")
                    } else {
                        if (occupant != null) repository.removeHomeItem(occupant.id)
                        repository.addAppToHome(app.key, 0, 0, slot, isDock = true, dockSlot = slot)
                        Log.d("LaunchHome", "DROP_DOCK OK key=${app.key} slot=$slot replaced=${occupant != null}")
                        showMessage(if (occupant != null) "Replaced Dock item" else "Added to Dock")
                    }
                } else {
                    val occupant = homeItems.value.firstOrNull {
                        !it.isDock && it.page == safePage && it.row == row && it.col == col
                    }
                    when {
                        occupant != null && occupant.itemType == "APP" && occupant.appKey != null && !normalizeAppKeyMatch(occupant.appKey, app) -> {
                            repository.createFolder(
                                name = "Folder",
                                appKeys = listOf(occupant.appKey, app.key),
                                page = safePage,
                                row = row,
                                col = col
                            )
                            repository.removeHomeItem(occupant.id)
                            Log.d("LaunchHome", "DROP_HOME FOLDER key=${app.key} with=${occupant.appKey} page=$safePage r=$row c=$col")
                            showMessage("Folder created")
                        }
                        occupant != null && occupant.itemType == "FOLDER" && occupant.folderId != null -> {
                            val folder = folders.value.firstOrNull { it.id == occupant.folderId }
                            if (folder != null) {
                                val keys = folder.appKeysCsv.split(",").filter { it.isNotBlank() } + app.key
                                repository.updateFolderApps(folder.id, keys.distinct())
                                Log.d("LaunchHome", "DROP_HOME ADDED_TO_FOLDER key=${app.key} folder=${folder.name}")
                                showMessage("Added to ${folder.name}")
                            }
                        }
                        else -> {
                            if (occupant != null) {
                                addAppToHome(app)
                            } else {
                                repository.addAppToHome(app.key, safePage, row, col)
                                Log.d("LaunchHome", "DROP_HOME OK key=${app.key} page=$safePage r=$row c=$col")
                                showMessage("Added to Home")
                            }
                        }
                    }
                }
            }.onFailure { err ->
                Log.e("LaunchHome", "DROP_FAIL key=${app.key} reason=${err.message}", err)
                showMessage("Could not add ${app.label}")
            }
            _drawerDragApp.value = null
            _isEditMode.value = false
        }
    }

    fun addAppToDock(app: AppInfo) {
        viewModelScope.launch {
            runCatching {
                val dockItems = homeItems.value.filter { it.isDock }
                if (dockItems.any { normalizeAppKeyMatch(it.appKey, app) }) {
                    Log.d("LaunchHome", "ADD_DOCK SKIP key=${app.key} reason=already_in_dock")
                    showMessage("${app.label} is already in Dock")
                    return@launch
                }
                val usedSlots = dockItems.map { it.dockSlot }.toSet()
                val freeSlot = (0 until 4).firstOrNull { it !in usedSlots }
                if (freeSlot != null) {
                    repository.addAppToHome(app.key, 0, 0, freeSlot, isDock = true, dockSlot = freeSlot)
                    Log.d("LaunchHome", "ADD_DOCK OK key=${app.key} slot=$freeSlot")
                    showMessage("Added to Dock")
                } else {
                    val victim = dockItems.maxByOrNull { it.dockSlot }
                    val targetSlot = victim?.dockSlot?.coerceIn(0, 3) ?: 3
                    if (victim != null) repository.removeHomeItem(victim.id)
                    repository.addAppToHome(app.key, 0, 0, targetSlot, isDock = true, dockSlot = targetSlot)
                    Log.d("LaunchHome", "ADD_DOCK REPLACE key=${app.key} slot=$targetSlot replaced=${victim?.appKey}")
                    showMessage("Replaced Dock item")
                }
            }.onFailure { err ->
                Log.e("LaunchHome", "ADD_DOCK FAIL key=${app.key} reason=${err.message}", err)
                showMessage("Could not add to Dock")
            }
        }
    }

    fun addAppToHome(app: AppInfo) {
        viewModelScope.launch {
            runCatching {
                val s = settings.value
                val currentItems = homeItems.value
                if (currentItems.any { !it.isDock && normalizeAppKeyMatch(it.appKey, app) }) {
                    Log.d("LaunchHome", "ADD_HOME SKIP key=${app.key} reason=already_on_home")
                    showMessage("${app.label} is already on Home")
                    return@launch
                }
                val cols = s.gridColumns.coerceAtLeast(1)
                val targetPage = _currentPage.value.coerceIn(0, (s.pageCount - 1).coerceAtLeast(0))

                fun visibleRowsForPage(p: Int): Int {
                    val hasWidgets = widgets.value.any { it.page == p }
                    return if (!hasWidgets) s.gridRows else 2.coerceAtLeast(s.gridRows - 3)
                }

                fun firstFreeCellOn(p: Int): Pair<Int, Int>? {
                    val rows = visibleRowsForPage(p)
                    val occupied = currentItems
                        .filter { !it.isDock && it.page == p }
                        .map { it.row to it.col }
                        .toSet()
                    for (r in 0 until rows) {
                        for (c in 0 until cols) {
                            if ((r to c) !in occupied) return r to c
                        }
                    }
                    return null
                }

                val cellOnCurrent = firstFreeCellOn(targetPage)
                if (cellOnCurrent != null) {
                    val (r, c) = cellOnCurrent
                    repository.addAppToHome(app.key, targetPage, r, c)
                    Log.d("LaunchHome", "ADD_HOME OK key=${app.key} page=$targetPage r=$r c=$c")
                    showMessage("Added to Home")
                } else {
                    val newPageIdx = s.pageCount.coerceAtLeast(1)
                    if (newPageIdx < 10) {
                        settingsStore.update { it.copy(pageCount = newPageIdx + 1) }
                        repository.addAppToHome(app.key, newPageIdx, 0, 0)
                        _currentPage.value = newPageIdx
                        Log.d("LaunchHome", "ADD_HOME NEW_PAGE key=${app.key} page=$newPageIdx r=0 c=0")
                        showMessage("Added to Home (new page)")
                    } else {
                        Log.w("LaunchHome", "ADD_HOME FAIL key=${app.key} reason=max_pages_full")
                        showMessage("Home screen is full")
                    }
                }
            }.onFailure { err ->
                Log.e("LaunchHome", "ADD_HOME FAIL key=${app.key} reason=${err.message}", err)
                showMessage("Could not add ${app.label}")
            }
        }
    }

    fun removeHomeItem(item: HomeItemEntity) {
        viewModelScope.launch {
            if (item.itemType == "FOLDER" && item.folderId != null) {
                repository.deleteFolderAndItem(item.id, item.folderId)
            } else {
                repository.removeHomeItem(item.id)
            }
        }
    }

    fun openFolder(folderId: Long) {
        _openFolderId.value = folderId
    }

    fun closeFolder() {
        _openFolderId.value = null
    }

    fun renameFolder(folderId: Long, newName: String) {
        val clean = newName.trim().take(24)
        if (clean.isBlank()) return
        viewModelScope.launch { repository.renameFolder(folderId, clean) }
    }

    fun addAppToFolder(folderId: Long, appKey: String) {
        viewModelScope.launch {
            val folder = folders.value.firstOrNull { it.id == folderId } ?: return@launch
            val list = folder.appKeysCsv.split(",").filter { it.isNotBlank() } + appKey
            repository.updateFolderApps(folderId, list)
        }
    }

    fun removeAppFromFolder(folderId: Long, appKey: String, popToHome: Boolean = false) {
        viewModelScope.launch {
            val folder = folders.value.firstOrNull { it.id == folderId } ?: return@launch
            val remaining = folder.appKeysCsv.split(",").filter { it.isNotBlank() && it != appKey }
            repository.updateFolderApps(folderId, remaining)
            if (popToHome) {
                appsByKey.value[appKey]?.let { addAppToHome(it) }
            }
            if (remaining.isEmpty()) {
                homeItems.value.firstOrNull { it.folderId == folderId }?.let {
                    repository.deleteFolderAndItem(it.id, folderId)
                }
                _openFolderId.value = null
            }
        }
    }

    fun launchApp(app: AppInfo) {
        val ok = appLoader.launchApp(app)
        if (!ok) showMessage("Could not launch ${app.label}")
        else if (_activeOverlay.value == ActiveOverlay.DRAWER) setOverlay(ActiveOverlay.NONE)
    }

    fun getAppShortcuts(app: AppInfo): List<AppShortcutItem> = appLoader.getAppShortcuts(app)

    fun startShortcut(shortcut: AppShortcutItem) {
        appLoader.startShortcut(shortcut)
        setOverlay(ActiveOverlay.NONE)
    }

    fun updateSearchQuery(q: String) {
        _searchQuery.value = q
        _mathResult.value = MathEvaluator.tryEvaluate(q)
        contactSearchJob?.cancel()
        if (q.trim().length < 2) {
            _contactResults.value = emptyList()
            return
        }
        contactSearchJob = viewModelScope.launch {
            delay(140)
            _contactResults.value = appLoader.searchContacts(q)
        }
    }

    fun setHiddenVaultUnlocked(unlocked: Boolean) {
        _hiddenVaultUnlocked.value = unlocked
        if (unlocked) _showHiddenInDrawer.value = true
    }

    fun toggleShowHiddenInDrawer(show: Boolean) {
        _showHiddenInDrawer.value = show
    }

    fun setAppHidden(appKey: String, hidden: Boolean) {
        viewModelScope.launch {
            repository.setHidden(appKey, hidden)
            if (hidden) {
                homeItems.value.filter { it.appKey == appKey }.forEach {
                    repository.removeHomeItem(it.id)
                }
                showMessage("App hidden")
            } else {
                showMessage("App restored")
            }
        }
    }

    fun setIconOverride(appKey: String, code: String) {
        viewModelScope.launch {
            repository.setIconOverride(appKey, code)
        }
    }

    fun openAppMenu(app: AppInfo?, homeItem: HomeItemEntity? = null) {
        _selectedAppForMenu.value = app
        _selectedHomeItemForMenu.value = homeItem
    }

    fun addPage() {
        updateSettings { it.copy(pageCount = (it.pageCount + 1).coerceAtMost(10)) }
    }

    fun removeLastPage() {
        viewModelScope.launch {
            val next = (settings.value.pageCount - 1).coerceAtLeast(1)
            settingsStore.update { it.copy(pageCount = next) }
            repository.trimItemsPastPage(next)
            if (_currentPage.value >= next) _currentPage.value = next - 1
        }
    }

    fun deletePageAt(pageToDelete: Int) {
        viewModelScope.launch {
            val count = settings.value.pageCount.coerceAtLeast(1)
            if (count <= 1 || pageToDelete !in 0 until count) return@launch
            homeItems.value.filter { !it.isDock }.forEach { item ->
                when {
                    item.page == pageToDelete -> repository.removeHomeItem(item.id)
                    item.page > pageToDelete -> repository.moveHomeItem(item.id, item.page - 1, item.row, item.col, false, item.dockSlot)
                }
            }
            widgets.value.forEach { w ->
                when {
                    w.page == pageToDelete -> repository.deleteWidget(w.id)
                    w.page > pageToDelete -> repository.updateWidgetBounds(w.id, w.page - 1, w.row, w.col, w.colSpan, w.rowSpan)
                }
            }
            val nextCount = (count - 1).coerceAtLeast(1)
            settingsStore.update { it.copy(pageCount = nextCount) }
            updateExtras { ex ->
                val newCols = ex.perPageGridCols.entries
                    .filter { it.key != pageToDelete }
                    .associate { (k, v) -> (if (k > pageToDelete) k - 1 else k) to v }
                val newBgs = ex.perPageBgHex.entries
                    .filter { it.key != pageToDelete }
                    .associate { (k, v) -> (if (k > pageToDelete) k - 1 else k) to v }
                ex.copy(perPageGridCols = newCols, perPageBgHex = newBgs)
            }
            if (_currentPage.value >= nextCount) _currentPage.value = nextCount - 1
        }
    }

    fun swapPages(pageA: Int, pageB: Int) {
        viewModelScope.launch {
            val count = settings.value.pageCount.coerceAtLeast(1)
            if (pageA == pageB || pageA !in 0 until count || pageB !in 0 until count) return@launch
            homeItems.value.filter { !it.isDock && (it.page == pageA || it.page == pageB) }.forEach { item ->
                val newPage = if (item.page == pageA) pageB else pageA
                repository.moveHomeItem(item.id, newPage, item.row, item.col, false, item.dockSlot)
            }
            widgets.value.filter { it.page == pageA || it.page == pageB }.forEach { w ->
                val newPage = if (w.page == pageA) pageB else pageA
                repository.updateWidgetBounds(w.id, newPage, w.row, w.col, w.colSpan, w.rowSpan)
            }
            updateExtras { ex ->
                val cols = ex.perPageGridCols.toMutableMap()
                val colA = cols[pageA]; val colB = cols[pageB]
                if (colB != null) cols[pageA] = colB else cols.remove(pageA)
                if (colA != null) cols[pageB] = colA else cols.remove(pageB)
                val bgs = ex.perPageBgHex.toMutableMap()
                val bgA = bgs[pageA]; val bgB = bgs[pageB]
                if (bgB != null) bgs[pageA] = bgB else bgs.remove(pageA)
                if (bgA != null) bgs[pageB] = bgA else bgs.remove(pageB)
                ex.copy(perPageGridCols = cols, perPageBgHex = bgs)
            }
        }
    }

    fun updateAppExtra(appKey: String, transform: (com.example.data.AppExtraConfig) -> com.example.data.AppExtraConfig) {
        updateExtras { ex ->
            val current = ex.appConfigs[appKey] ?: com.example.data.AppExtraConfig()
            ex.copy(appConfigs = ex.appConfigs + (appKey to transform(current)))
        }
    }

    fun recordRecentSearch(query: String) {
        val clean = query.trim()
        if (clean.length < 2) return
        updateExtras { ex ->
            val next = (listOf(clean) + ex.recentSearches.filterNot { it.equals(clean, true) }).take(10)
            ex.copy(recentSearches = next)
        }
    }

    fun addBuiltInWidget(type: BuiltInWidgetType, colSpan: Int? = null, rowSpan: Int? = null, closeSheet: Boolean = true) {
        viewModelScope.launch {
            val s = settings.value
            val newId = repository.addWidget(
                WidgetEntity(
                    page = _currentPage.value,
                    row = 0,
                    col = 0,
                    colSpan = (colSpan ?: type.defaultColSpan).coerceIn(1, s.gridColumns.coerceAtLeast(4)),
                    rowSpan = (rowSpan ?: type.defaultRowSpan).coerceIn(1, 4),
                    isBuiltIn = true,
                    builtInType = type.name
                )
            )
            val nextConfigs = widgetConfigs.value.toMutableMap()
            nextConfigs[newId] = com.example.data.WidgetStyleConfig(
                fontChoice = s.widgetFont,
                bgStyle = s.widgetDefaultBgStyle,
                bgOpacity = s.widgetTransparency,
                cornerRadiusDp = s.cornerRadiusDp,
                outlineThicknessDp = s.outlineThicknessDp,
                weatherUseFahrenheit = s.weatherUseFahrenheit,
                weatherAutoLocation = s.weatherAutoLocation
            )
            settingsStore.saveWidgetConfigs(nextConfigs)
            if (closeSheet) setOverlay(ActiveOverlay.NONE)
            showMessage("${type.label} widget added")
        }
    }

    fun addControlTileToPanel(type: com.example.data.ControlTileType) {
        viewModelScope.launch {
            val current = controlTiles.value
            if (current.any { it.tileType == type.name }) {
                showMessage("${type.label} already in Control Panel")
                return@launch
            }
            val next = current + ControlTileEntity(
                tileType = type.name,
                orderIndex = current.size,
                isWide = type.defaultWide
            )
            repository.saveControlTiles(next)
        }
    }

    fun addAndroidWidget(appWidgetId: Int, colSpan: Int = 4, rowSpan: Int = 2) {
        viewModelScope.launch {
            repository.addWidget(
                WidgetEntity(
                    page = _currentPage.value,
                    row = 0,
                    col = 0,
                    colSpan = colSpan.coerceIn(1, settings.value.gridColumns),
                    rowSpan = rowSpan.coerceIn(1, 4),
                    isBuiltIn = false,
                    builtInType = null,
                    appWidgetId = appWidgetId
                )
            )
            setOverlay(ActiveOverlay.NONE)
            showMessage("Widget added")
        }
    }

    fun resizeWidget(widget: WidgetEntity, deltaCol: Int, deltaRow: Int) {
        val nextCol = (widget.colSpan + deltaCol).coerceIn(1, settings.value.gridColumns)
        val nextRow = (widget.rowSpan + deltaRow).coerceIn(1, 4)
        viewModelScope.launch {
            repository.updateWidgetBounds(widget.id, widget.page, widget.row, widget.col, nextCol, nextRow)
        }
    }

    fun removeWidget(widget: WidgetEntity) {
        viewModelScope.launch { repository.deleteWidget(widget.id) }
    }

    fun saveControlTiles(tiles: List<ControlTileEntity>) {
        viewModelScope.launch { repository.saveControlTiles(tiles) }
    }

    fun toggleTorch() {
        val next = !(liveSystemMonitor.state.value.torchOn == true)
        val ok = SystemControlHelper.setTorch(context, next)
        if (ok) {
            _torchOn.value = next
            liveSystemMonitor.setTorchStateFromToggle(next)
        } else {
            Log.d("LaunchControl", "Flashlight unavailable")
        }
    }

    fun addTodo(text: String) {
        viewModelScope.launch { repository.addTodo(text) }
    }

    fun setTodoDone(id: Long, done: Boolean) {
        viewModelScope.launch { repository.setTodoDone(id, done) }
    }

    fun deleteTodo(id: Long) {
        viewModelScope.launch { repository.deleteTodo(id) }
    }

    fun saveNote(text: String) {
        viewModelScope.launch { repository.saveNote(text) }
    }

    fun toggleStopwatch() {
        if (_stopwatchRunning.value) {
            _stopwatchRunning.value = false
            stopwatchJob?.cancel()
        } else {
            _stopwatchRunning.value = true
            val startAt = System.currentTimeMillis() - _stopwatchElapsedMs.value
            stopwatchJob = viewModelScope.launch {
                while (_stopwatchRunning.value) {
                    _stopwatchElapsedMs.value = System.currentTimeMillis() - startAt
                    delay(1000L)
                }
            }
        }
    }

    fun resetStopwatch() {
        _stopwatchRunning.value = false
        stopwatchJob?.cancel()
        _stopwatchElapsedMs.value = 0L
        _stopwatchLaps.value = emptyList()
    }

    fun lapStopwatch() {
        val elapsed = _stopwatchElapsedMs.value
        if (elapsed > 0L) {
            _stopwatchLaps.value = (listOf(elapsed) + _stopwatchLaps.value).take(5)
        }
    }

    fun openWidgetEditor(widgetId: Long?) {
        _editingWidgetId.value = widgetId
    }

    fun updateWidgetConfig(widgetId: Long, config: com.example.data.WidgetStyleConfig) {
        viewModelScope.launch {
            val next = widgetConfigs.value.toMutableMap()
            next[widgetId] = config
            settingsStore.saveWidgetConfigs(next)
        }
    }

    fun resetWidgetConfig(widgetId: Long) {
        viewModelScope.launch {
            val next = widgetConfigs.value.toMutableMap()
            next.remove(widgetId)
            settingsStore.saveWidgetConfigs(next)
            showMessage("Widget reset to default")
        }
    }

    fun duplicateWidget(widget: WidgetEntity) {
        viewModelScope.launch {
            val newId = repository.addWidget(widget.copy(id = 0))
            widgetConfigs.value[widget.id]?.let { cfg ->
                val next = widgetConfigs.value.toMutableMap()
                next[newId] = cfg
                settingsStore.saveWidgetConfigs(next)
            }
            showMessage("Widget duplicated")
        }
    }

    fun setWidgetSizeExact(widget: WidgetEntity, colSpan: Int, rowSpan: Int) {
        viewModelScope.launch {
            repository.updateWidgetBounds(
                widget.id,
                widget.page,
                widget.row,
                widget.col,
                colSpan.coerceIn(1, settings.value.gridColumns.coerceAtLeast(4)),
                rowSpan.coerceIn(1, 4)
            )
        }
    }

    fun saveWidgetPreset(name: String, config: com.example.data.WidgetStyleConfig) {
        val clean = name.trim().take(20)
        if (clean.isBlank()) return
        viewModelScope.launch {
            val preset = com.example.data.WidgetPreset(
                id = "wp_${System.currentTimeMillis()}",
                name = clean,
                config = config
            )
            settingsStore.saveWidgetPresets(widgetPresets.value + preset)
            showMessage("Saved preset $clean")
        }
    }

    fun applyWidgetPresetToAll(preset: com.example.data.WidgetPreset) {
        viewModelScope.launch {
            val next = widgetConfigs.value.toMutableMap()
            widgets.value.forEach { w -> next[w.id] = preset.config }
            settingsStore.saveWidgetConfigs(next)
            showMessage("Applied ${preset.name} to all widgets")
        }
    }

    fun saveThemePreset(name: String) {
        val clean = name.trim().take(22)
        if (clean.isBlank()) return
        val s = settings.value
        viewModelScope.launch {
            val preset = com.example.data.ThemePreset(
                id = "tp_${System.currentTimeMillis()}",
                name = clean,
                surfaceStyle = s.surfaceStyle,
                accentHex = s.accentColorHex,
                cornerRadiusDp = s.cornerRadiusDp,
                outlineThicknessDp = s.outlineThicknessDp,
                fontChoice = s.clockFont,
                monochromeIcons = s.monochromeIcons,
                isBuiltIn = false
            )
            settingsStore.saveThemePresets(customThemePresets.value + preset)
            showMessage("Saved theme $clean")
        }
    }

    fun applyThemePreset(preset: com.example.data.ThemePreset) {
        updateSettings {
            it.copy(
                surfaceStyle = preset.surfaceStyle,
                accentColorHex = preset.accentHex,
                cornerRadiusDp = preset.cornerRadiusDp,
                outlineThicknessDp = preset.outlineThicknessDp,
                clockFont = preset.fontChoice,
                widgetFont = preset.fontChoice,
                monochromeIcons = preset.monochromeIcons
            )
        }
        showMessage("Theme: ${preset.name}")
    }

    fun saveProfile(name: String) {
        val clean = name.trim().take(20)
        if (clean.isBlank()) return
        viewModelScope.launch {
            val entry = com.example.data.LayoutProfile(
                name = clean,
                settingsJson = SettingsStore.serializeSettings(settings.value),
                savedAt = System.currentTimeMillis()
            )
            val filtered = layoutProfiles.value.filterNot { it.name.equals(clean, ignoreCase = true) }
            settingsStore.saveProfiles(filtered + entry)
            showMessage("Saved profile $clean")
        }
    }

    fun loadProfile(profile: com.example.data.LayoutProfile) {
        viewModelScope.launch {
            val parsed = SettingsStore.parseSettings(profile.settingsJson)
            settingsStore.update { parsed }
            showMessage("Loaded ${profile.name}")
        }
    }

    fun deleteProfile(name: String) {
        viewModelScope.launch {
            settingsStore.saveProfiles(layoutProfiles.value.filterNot { it.name == name })
        }
    }

    fun savePinnedNote(index: Int, text: String) {
        viewModelScope.launch {
            val list = pinnedNotes.value.toMutableList()
            while (list.size <= index) list.add("")
            list[index] = text
            settingsStore.savePinnedNotes(list)
        }
    }

    fun resetSection(section: String) {
        val d = LauncherSettings()
        updateSettings { s ->
            when (section) {
                "THEME" -> s.copy(themeMode = d.themeMode, surfaceStyle = d.surfaceStyle, accentColorHex = d.accentColorHex, cornerRadiusDp = d.cornerRadiusDp, outlineThicknessDp = d.outlineThicknessDp)
                "ICONS" -> s.copy(iconSizeDp = d.iconSizeDp, iconShape = d.iconShape, monochromeIcons = d.monochromeIcons, showLabelsOnHome = d.showLabelsOnHome, labelSizeSp = d.labelSizeSp, labelFont = d.labelFont, notificationBadgeStyle = d.notificationBadgeStyle, notificationBadgeColorHex = d.notificationBadgeColorHex)
                "FONTS" -> s.copy(clockFont = d.clockFont, widgetFont = d.widgetFont, labelFont = d.labelFont, fontScale = d.fontScale)
                "HOME" -> s.copy(gridColumns = d.gridColumns, gridRows = d.gridRows, dockAppCount = d.dockAppCount, dockStyle = d.dockStyle, pageIndicatorStyle = d.pageIndicatorStyle, pageTransitionStyle = d.pageTransitionStyle, lockLayout = d.lockLayout, hideStatusBar = d.hideStatusBar, hideNavBar = d.hideNavBar)
                "DRAWER" -> s.copy(drawerLayout = d.drawerLayout, drawerColumns = d.drawerColumns, drawerRailSide = d.drawerRailSide, drawerBackgroundStyle = d.drawerBackgroundStyle, drawerSort = d.drawerSort, searchBarPosition = d.searchBarPosition)
                "GESTURES" -> s.copy(swipeDownAction = d.swipeDownAction, doubleTapToLock = d.doubleTapToLock, gestureSensitivity = d.gestureSensitivity, gestureMapJson = d.gestureMapJson)
                "PANEL" -> s.copy(panelTileShape = d.panelTileShape, panelTileScale = d.panelTileScale, panelColumns = d.panelColumns, panelShowMediaCard = d.panelShowMediaCard, hapticFeedback = d.hapticFeedback, hapticStrength = d.hapticStrength)
                "ANIMATIONS" -> s.copy(animationSpeed = d.animationSpeed, animationBounciness = d.animationBounciness, reduceMotion = d.reduceMotion)
                "WALLPAPER" -> s.copy(wallDotSpacing = d.wallDotSpacing, wallDotSize = d.wallDotSize, wallHalftoneStrength = d.wallHalftoneStrength)
                else -> d
            }
        }
        showMessage("Reset $section")
    }

    fun fullReset() {
        viewModelScope.launch {
            settingsStore.update { LauncherSettings(onboardingDone = true) }
            settingsStore.saveWidgetConfigs(emptyMap())
            showMessage("Reset to defaults")
        }
    }

    fun moveTodo(todoId: Long, up: Boolean) {
        viewModelScope.launch {
            val list = todos.value.toMutableList()
            val idx = list.indexOfFirst { it.id == todoId }
            if (idx < 0) return@launch
            val swap = if (up) idx - 1 else idx + 1
            if (swap !in list.indices) return@launch
            val a = list[idx]
            val b = list[swap]
            repository.deleteTodo(a.id)
            repository.deleteTodo(b.id)
            repository.addTodo(b.text)
            repository.addTodo(a.text)
        }
    }

    fun refreshWeather() {
        val s = settings.value
        _weather.value = _weather.value.copy(isLoading = true, city = s.weatherCity)
        viewModelScope.launch {
            _weather.value = weatherClient.fetchWeather(s.weatherCity, s.weatherLat, s.weatherLon)
        }
    }

    fun setWeatherCity(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _weather.value = _weather.value.copy(isLoading = true)
            val resolved = weatherClient.resolveCity(query)
            if (resolved != null) {
                val (name, lat, lon) = resolved
                settingsStore.update {
                    it.copy(weatherCity = name, weatherLat = lat, weatherLon = lon)
                }
                _weather.value = weatherClient.fetchWeather(name, lat, lon)
                showMessage("Weather set to $name")
            } else {
                _weather.value = _weather.value.copy(isLoading = false, error = "City not found")
                showMessage("City not found")
            }
        }
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        viewModelScope.launch { settingsStore.update(transform) }
    }

    fun setThemeMode(mode: ThemeMode) = updateSettings { it.copy(themeMode = mode) }
    fun setDrawerLayout(layout: DrawerLayout) = updateSettings { it.copy(drawerLayout = layout) }
    fun setDrawerSort(sort: DrawerSort) = updateSettings { it.copy(drawerSort = sort) }
    fun setSwipeDownAction(action: SwipeDownAction) = updateSettings { s ->
        val next = deserializeGestureMap(s.gestureMapJson).toMutableMap()
        next[GestureType.SWIPE_DOWN] = GestureBinding(
            when (action) {
                SwipeDownAction.CONTROL_PANEL -> GestureAction.CONTROL_PANEL
                SwipeDownAction.NOTIFICATION_SHADE -> GestureAction.NOTIFICATION_SHADE
                SwipeDownAction.NOTHING -> GestureAction.NOTHING
            }
        )
        s.copy(swipeDownAction = action, gestureMapJson = serializeGestureMap(next))
    }

    fun updateExtras(transform: (com.example.data.LauncherExtrasState) -> com.example.data.LauncherExtrasState) {
        val next = transform(_extras.value)
        _extras.value = next
        viewModelScope.launch(Dispatchers.IO) {
            settingsStore.saveExtras(next)
        }
    }

    fun exportBackupSnapshotSync(): String {
        val snap = com.example.data.DatabaseSnapshot(
            homeItems = homeItems.value,
            folders = folders.value,
            widgets = widgets.value,
            controlTiles = controlTiles.value,
            hiddenApps = hiddenAppKeys.value.toList(),
            iconOverrides = iconOverrides.value.map { (k, v) -> com.example.data.IconOverrideEntity(k, v) }
        )
        return BackupManager.exportFullBackup(
            settings = settings.value,
            snapshot = snap,
            widgetConfigs = widgetConfigs.value,
            widgetPresets = widgetPresets.value,
            themePresets = customThemePresets.value,
            pinnedNotes = pinnedNotes.value,
            extras = extras.value
        )
    }

    suspend fun buildBackupJson(): String =
        BackupManager.exportFullBackup(
            settings = settings.value,
            snapshot = repository.snapshotAll(),
            widgetConfigs = widgetConfigs.value,
            widgetPresets = widgetPresets.value,
            themePresets = customThemePresets.value,
            pinnedNotes = pinnedNotes.value,
            extras = extras.value
        )

    fun buildThemeJson(): String = BackupManager.exportThemeOnly(settings.value)

    fun restoreBackupJson(json: String) {
        viewModelScope.launch {
            runCatching {
                val parsed = BackupManager.parseBackupFull(json, settings.value)
                settingsStore.update { parsed.settings }
                if (parsed.snapshot != null) repository.restoreAll(parsed.snapshot)
                parsed.widgetConfigs?.let { settingsStore.saveWidgetConfigs(it) }
                parsed.widgetPresets?.let { settingsStore.saveWidgetPresets(it) }
                parsed.themePresets?.let { settingsStore.saveThemePresets(it) }
                parsed.pinnedNotes?.let { settingsStore.savePinnedNotes(it) }
                parsed.extras?.let {
                    _extras.value = it
                    settingsStore.saveExtras(it)
                }
                showMessage(if (parsed.snapshot != null) "Full setup restored" else "Theme imported")
            }.onFailure {
                showMessage("Invalid backup file")
            }
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LauncherViewModel::class.java)) {
                return LauncherViewModel(application) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
