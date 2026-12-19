package com.example.ui

import android.app.Application
import android.content.pm.LauncherApps
import android.os.UserHandle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveOverlay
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
import com.example.services.AppLoader
import com.example.services.AwayTimeState
import com.example.services.AwayTimeTracker
import com.example.services.IconPackHelper
import com.example.services.IconPackInfo
import com.example.services.LaunchNotificationListenerService
import com.example.services.MathEvaluator
import com.example.services.PermissionHelper
import com.example.services.PrivacyIndicatorHelper
import com.example.services.PrivacyState
import com.example.services.SystemControlHelper
import com.example.services.WallpaperColorExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val context = application.applicationContext
    private val repository = LaunchRepository(LaunchDatabase.getInstance(context))
    private val settingsStore = SettingsStore(context)
    private val collectorStorage = CollectorStorage(context)
    private val captureStorage = CaptureStorage(context)
    val appLoader = AppLoader(context)
    private val weatherClient = WeatherClient()

    val settings: StateFlow<LauncherSettings> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, LauncherSettings())

    val awayState: StateFlow<AwayTimeState> = AwayTimeTracker.state
    val privacyState: StateFlow<PrivacyState> = PrivacyIndicatorHelper.state

    val stickers: StateFlow<List<CollectorSticker>> = collectorStorage.stickersFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val placedStickers: StateFlow<List<PlacedSticker>> = collectorStorage.placedFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val captures: StateFlow<List<CaptureItem>> = captureStorage.capturesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _availableIconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val availableIconPacks: StateFlow<List<IconPackInfo>> = _availableIconPacks.asStateFlow()

    val homeItems: StateFlow<List<HomeItemEntity>> = repository.homeItems
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val folders: StateFlow<List<FolderEntity>> = repository.folders
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val widgets: StateFlow<List<WidgetEntity>> = repository.widgets
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val controlTiles: StateFlow<List<ControlTileEntity>> = repository.controlTiles
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val todos: StateFlow<List<TodoEntity>> = repository.todos
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val noteText: StateFlow<String> = repository.note
        .combine(MutableStateFlow(Unit)) { note, _ -> note?.content.orEmpty() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, "")

    val hiddenAppKeys: StateFlow<Set<String>> = repository.hiddenApps
        .combine(MutableStateFlow(Unit)) { list, _ -> list.map { it.appKey }.toSet() }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    val iconOverrides: StateFlow<Map<String, String>> = repository.iconOverrides
        .combine(MutableStateFlow(Unit)) { list, _ -> list.associate { it.appKey to it.overrideCode } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

    val notificationCounts: StateFlow<Map<String, Int>> = LaunchNotificationListenerService.notificationCounts
    val notificationsList = LaunchNotificationListenerService.notificationsList
    val activeMedia: StateFlow<MediaTrackState> = LaunchNotificationListenerService.activeMedia

    val widgetConfigs: StateFlow<Map<Long, com.example.data.WidgetStyleConfig>> = settingsStore.widgetConfigsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())
    val widgetPresets: StateFlow<List<com.example.data.WidgetPreset>> = settingsStore.widgetPresetsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val customThemePresets: StateFlow<List<com.example.data.ThemePreset>> = settingsStore.themePresetsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val layoutProfiles: StateFlow<List<com.example.data.LayoutProfile>> = settingsStore.profilesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val pinnedNotes: StateFlow<List<String>> = settingsStore.pinnedNotesFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, listOf("", "", "", ""))

    private val _editingWidgetId = MutableStateFlow<Long?>(null)
    val editingWidgetId: StateFlow<Long?> = _editingWidgetId.asStateFlow()

    private val _stopwatchLaps = MutableStateFlow<List<Long>>(emptyList())
    val stopwatchLaps: StateFlow<List<Long>> = _stopwatchLaps.asStateFlow()

    val stepsCount: StateFlow<Int> = com.example.services.DeviceTelemetryHelper.stepsCount

    private val _allApps = MutableStateFlow<List<AppInfo>>(emptyList())
    val allApps: StateFlow<List<AppInfo>> = _allApps.asStateFlow()

    val appsByKey: StateFlow<Map<String, AppInfo>> = _allApps
        .combine(MutableStateFlow(Unit)) { list, _ -> list.associateBy { it.key } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyMap())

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

    private val _batteryInfo = MutableStateFlow(SystemControlHelper.getBatteryInfo(context))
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

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            if (packageName != null) appLoader.clearCacheForPackage(packageName)
            reloadApps()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) {
            reloadApps()
        }

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            if (packageName != null) appLoader.clearCacheForPackage(packageName)
            reloadApps()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            reloadApps()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) {
            reloadApps()
        }
    }

    init {
        appLoader.registerPackageCallback(packageCallback)
        viewModelScope.launch {
            repository.ensureDefaultsSeeded()
            _availableIconPacks.value = withContext(Dispatchers.IO) { IconPackHelper.discoverIconPacks(context) }
            val apps = applyIconPackIfSelected(appLoader.loadInstalledApps(includeUsage = true), settings.value.selectedIconPackPackage)
            _allApps.value = apps
            repository.seedInitialAppsIfEmpty(apps)
            if (appLoader.lastLoadSummary.isNotBlank()) showMessage(appLoader.lastLoadSummary)
            refreshPermissions()
            refreshWeather()
            applyWallpaperColorsIfEnabled()
        }
    }

    override fun onCleared() {
        super.onCleared()
        appLoader.unregisterPackageCallback(packageCallback)
        stopwatchJob?.cancel()
    }

    fun reloadApps() {
        viewModelScope.launch {
            _availableIconPacks.value = withContext(Dispatchers.IO) { IconPackHelper.discoverIconPacks(context) }
            val raw = appLoader.loadInstalledApps(includeUsage = true)
            _allApps.value = applyIconPackIfSelected(raw, settings.value.selectedIconPackPackage)
            if (appLoader.lastLoadSummary.isNotBlank()) showMessage(appLoader.lastLoadSummary)
            _batteryInfo.value = SystemControlHelper.getBatteryInfo(context)
        }
    }

    fun refreshBatteryOnly() {
        _batteryInfo.value = SystemControlHelper.getBatteryInfo(context)
    }

    private suspend fun applyIconPackIfSelected(apps: List<AppInfo>, packPkg: String?): List<AppInfo> {
        if (packPkg.isNullOrBlank()) return apps
        return withContext(Dispatchers.IO) {
            val iconMap = IconPackHelper.loadIconMap(context, packPkg)
            if (iconMap.isEmpty()) return@withContext apps
            apps.map { app ->
                val bmp = IconPackHelper.loadPackIconBitmap(context, packPkg, iconMap, app.packageName, app.activityName)
                if (bmp != null) {
                    app.copy(icon = bmp, monochromeGlyph = appLoader.extractGlyphFromBitmap(bmp, 128))
                } else app
            }
        }
    }

    fun setIconPack(packPkg: String?) {
        updateSettings { it.copy(selectedIconPackPackage = packPkg) }
        viewModelScope.launch {
            val raw = appLoader.loadInstalledApps(includeUsage = true)
            _allApps.value = applyIconPackIfSelected(raw, packPkg)
            showMessage(if (packPkg == null) "Default icons restored" else "Icon pack applied")
        }
    }

    fun applyWallpaperColorsIfEnabled(forceEnable: Boolean = false) {
        val enabled = forceEnable || settings.value.wallpaperColorsEnabled
        if (!enabled) return
        val result = WallpaperColorExtractor.extract(context)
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
        _batteryInfo.value = SystemControlHelper.getBatteryInfo(context)
    }

    fun showMessage(message: String) {
        _toastMessage.value = message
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

    fun addAppToHome(app: AppInfo) {
        viewModelScope.launch {
            val s = settings.value
            val page = _currentPage.value
            val occupied = homeItems.value.filter { !it.isDock && it.page == page }
                .map { it.row to it.col }.toMutableSet()
            widgets.value.filter { it.page == page }.forEach { w ->
                for (r in w.row until w.row + w.rowSpan) {
                    for (c in w.col until w.col + w.colSpan) occupied.add(r to c)
                }
            }
            var placed = false
            for (r in 0 until s.gridRows) {
                for (c in 0 until s.gridColumns) {
                    if ((r to c) !in occupied) {
                        repository.addAppToHome(app.key, page, r, c)
                        placed = true
                        break
                    }
                }
                if (placed) break
            }
            if (!placed) {
                repository.addAppToHome(app.key, page, s.gridRows - 1, s.gridColumns - 1)
            }
            showMessage("${app.label} added to Home")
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
        updateSettings { it.copy(pageCount = (it.pageCount + 1).coerceAtMost(6)) }
    }

    fun removeLastPage() {
        viewModelScope.launch {
            val next = (settings.value.pageCount - 1).coerceAtLeast(1)
            settingsStore.update { it.copy(pageCount = next) }
            repository.trimItemsPastPage(next)
            if (_currentPage.value >= next) _currentPage.value = next - 1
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
        val next = !_torchOn.value
        val ok = SystemControlHelper.setTorch(context, next)
        if (ok) _torchOn.value = next
        else showMessage("Flashlight unavailable")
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
                    delay(50)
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

    suspend fun buildBackupJson(): String =
        BackupManager.exportFullBackup(
            settings = settings.value,
            snapshot = repository.snapshotAll(),
            widgetConfigs = widgetConfigs.value,
            widgetPresets = widgetPresets.value,
            themePresets = customThemePresets.value,
            pinnedNotes = pinnedNotes.value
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
                showMessage(if (parsed.snapshot != null) "Full setup restored" else "Theme imported")
            }.onFailure {
                showMessage("Invalid backup file")
            }
        }
    }
}
