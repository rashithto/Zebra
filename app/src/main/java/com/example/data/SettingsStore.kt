package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.launchDataStore: DataStore<Preferences> by preferencesDataStore(name = "launch_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val SETTINGS_JSON = stringPreferencesKey("settings_json_v3")
        val WIDGET_CONFIGS_JSON = stringPreferencesKey("widget_configs_json")
        val WIDGET_PRESETS_JSON = stringPreferencesKey("widget_presets_json")
        val THEME_PRESETS_JSON = stringPreferencesKey("theme_presets_json")
        val PROFILES_JSON = stringPreferencesKey("layout_profiles_json")
        val PINNED_NOTES_JSON = stringPreferencesKey("pinned_notes_json")
        val EXTRAS_JSON = stringPreferencesKey("launcher_extras_json_v1")
    }

    private val safeData: Flow<Preferences> = context.launchDataStore.data
        .catch { emit(emptyPreferences()) }

    val settingsFlow: Flow<LauncherSettings> = safeData.map { p ->
        parseSettings(p[Keys.SETTINGS_JSON])
    }

    val widgetConfigsFlow: Flow<Map<Long, WidgetStyleConfig>> = safeData.map { p ->
        deserializeWidgetConfigs(p[Keys.WIDGET_CONFIGS_JSON].orEmpty())
    }

    val widgetPresetsFlow: Flow<List<WidgetPreset>> = safeData.map { p ->
        deserializeWidgetPresets(p[Keys.WIDGET_PRESETS_JSON].orEmpty())
    }

    val themePresetsFlow: Flow<List<ThemePreset>> = safeData.map { p ->
        deserializeThemePresets(p[Keys.THEME_PRESETS_JSON].orEmpty())
    }

    val profilesFlow: Flow<List<LayoutProfile>> = safeData.map { p ->
        parseProfiles(p[Keys.PROFILES_JSON].orEmpty())
    }

    val pinnedNotesFlow: Flow<List<String>> = safeData.map { p ->
        val list = deserializeStringList(p[Keys.PINNED_NOTES_JSON].orEmpty())
        if (list.isEmpty()) listOf("", "", "", "") else list
    }

    val extrasFlow: Flow<LauncherExtrasState> = safeData.map { p ->
        LauncherExtrasState.fromJsonString(p[Keys.EXTRAS_JSON])
    }

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        runCatching {
            context.launchDataStore.edit { p ->
                val current = parseSettings(p[Keys.SETTINGS_JSON])
                p[Keys.SETTINGS_JSON] = serializeSettings(transform(current))
            }
        }
    }

    suspend fun saveWidgetConfigs(map: Map<Long, WidgetStyleConfig>) {
        runCatching {
            context.launchDataStore.edit { p -> p[Keys.WIDGET_CONFIGS_JSON] = serializeWidgetConfigs(map) }
        }
    }

    suspend fun saveWidgetPresets(list: List<WidgetPreset>) {
        runCatching {
            context.launchDataStore.edit { p -> p[Keys.WIDGET_PRESETS_JSON] = serializeWidgetPresets(list) }
        }
    }

    suspend fun saveThemePresets(list: List<ThemePreset>) {
        runCatching {
            context.launchDataStore.edit { p -> p[Keys.THEME_PRESETS_JSON] = serializeThemePresets(list) }
        }
    }

    suspend fun saveProfiles(list: List<LayoutProfile>) {
        runCatching {
            context.launchDataStore.edit { p -> p[Keys.PROFILES_JSON] = serializeProfiles(list) }
        }
    }

    suspend fun savePinnedNotes(list: List<String>) {
        runCatching {
            context.launchDataStore.edit { p -> p[Keys.PINNED_NOTES_JSON] = serializeStringList(list) }
        }
    }

    suspend fun saveExtras(extras: LauncherExtrasState) {
        runCatching {
            context.launchDataStore.edit { p -> p[Keys.EXTRAS_JSON] = extras.toJsonString() }
        }
    }

    companion object {
        fun serializeSettings(s: LauncherSettings): String = JSONObject().apply {
            put("themeMode", s.themeMode.name)
            put("surfaceStyle", s.surfaceStyle.name)
            put("accentColorHex", s.accentColorHex)
            put("wallpaperColorsEnabled", s.wallpaperColorsEnabled)
            put("cornerRadiusDp", s.cornerRadiusDp)
            put("outlineThicknessDp", s.outlineThicknessDp.toDouble())
            put("iconSizeDp", s.iconSizeDp)
            put("iconScale", s.iconScale.toDouble())
            put("iconPaddingDp", s.iconPaddingDp)
            put("iconBorderEnabled", s.iconBorderEnabled)
            put("iconContrast", s.iconContrast.toDouble())
            put("iconShape", s.iconShape.name)
            put("iconStyleMode", s.iconStyleMode.name)
            put("monochromeIcons", s.monochromeIcons)
            put("iconTintEnabled", s.iconTintEnabled)
            put("iconTintColorHex", s.iconTintColorHex)
            put("iconTintStrength", s.iconTintStrength.toDouble())
            s.selectedIconPackPackage?.let { put("selectedIconPackPackage", it) }
            put("showLabelsOnHome", s.showLabelsOnHome)
            put("labelSizeSp", s.labelSizeSp)
            put("labelFont", s.labelFont.name)
            put("showNotificationDots", s.showNotificationDots)
            put("notificationBadgeStyle", s.notificationBadgeStyle.name)
            s.notificationBadgeColorHex?.let { put("notificationBadgeColorHex", it) }
            put("clockFont", s.clockFont.name)
            put("widgetFont", s.widgetFont.name)
            put("fontScale", s.fontScale.name)
            put("gridColumns", s.gridColumns)
            put("gridRows", s.gridRows)
            put("pageCount", s.pageCount)
            put("dockAppCount", s.dockAppCount)
            put("dockStyle", s.dockStyle.name)
            put("pageIndicatorStyle", s.pageIndicatorStyle.name)
            put("pageTransitionStyle", s.pageTransitionStyle.name)
            put("lockLayout", s.lockLayout)
            put("hideStatusBar", s.hideStatusBar)
            put("hideNavBar", s.hideNavBar)
            put("showPullHandle", s.showPullHandle)
            put("showGesturePill", s.showGesturePill)
            put("showHomeSearchPill", s.showHomeSearchPill)
            put("showTopStatusLine", s.showTopStatusLine)
            put("statusShowAlarm", s.statusShowAlarm)
            put("statusShowRinger", s.statusShowRinger)
            put("statusShowDnd", s.statusShowDnd)
            put("statusShowWifi", s.statusShowWifi)
            put("statusShowMobile", s.statusShowMobile)
            put("statusShowBluetooth", s.statusShowBluetooth)
            put("statusShowAirplane", s.statusShowAirplane)
            put("statusShowLocation", s.statusShowLocation)
            put("statusShowHotspot", s.statusShowHotspot)
            put("statusShowVpn", s.statusShowVpn)
            put("statusShowRotationLock", s.statusShowRotationLock)
            put("statusShowBatterySaver", s.statusShowBatterySaver)
            put("statusShowBattery", s.statusShowBattery)
            put("textStatusShowDate", s.textStatusShowDate)
            put("textStatusShowWeather", s.textStatusShowWeather)
            put("textStatusShowEvent", s.textStatusShowEvent)
            put("textStatusShowCountdown", s.textStatusShowCountdown)
            put("homeBgOpacity", s.homeBgOpacity.toDouble())
            put("dotGridOpacity", s.dotGridOpacity.toDouble())
            put("dotGridSpacingDp", s.dotGridSpacingDp)
            put("drawerLayout", s.drawerLayout.name)
            put("drawerColumns", s.drawerColumns)
            put("drawerRailSide", s.drawerRailSide.name)
            put("drawerBackgroundStyle", s.drawerBackgroundStyle.name)
            put("drawerSort", s.drawerSort.name)
            put("searchBarPosition", s.searchBarPosition.name)
            put("swipeDownAction", s.swipeDownAction.name)
            put("doubleTapToLock", s.doubleTapToLock)
            put("doubleTapControlPanel", s.doubleTapControlPanel)
            put("twoFingerSwipeDownPanel", s.twoFingerSwipeDownPanel)
            put("controlPanelHintDismissed", s.controlPanelHintDismissed)
            put("debugGestureToasts", s.debugGestureToasts)
            put("developerSectionUnlocked", s.developerSectionUnlocked)
            put("gestureSensitivity", s.gestureSensitivity.toDouble())
            put("gestureMapJson", s.gestureMapJson)
            put("dynamicIslandJson", s.dynamicIslandJson)
            put("panelTileShape", s.panelTileShape.name)
            put("panelTileScale", s.panelTileScale.toDouble())
            put("panelColumns", s.panelColumns)
            put("panelSplitMode", s.panelSplitMode)
            put("panelShowMediaCard", s.panelShowMediaCard)
            put("panelActiveUseAccent", s.panelActiveUseAccent)
            put("panelTileCornerDp", s.panelTileCornerDp)
            put("panelTileSpacingDp", s.panelTileSpacingDp)
            put("panelLayoutJson", s.panelLayoutJson)
            put("directTogglesEnabled", s.directTogglesEnabled)
            put("overlayPanelEnabled", s.overlayPanelEnabled)
            put("overlayEdgeStripEnabled", s.overlayEdgeStripEnabled)
            put("overlayEdgeStripWidth", s.overlayEdgeStripWidth.name)
            put("overlayEdgeStripHeightDp", s.overlayEdgeStripHeightDp)
            put("overlayEdgeStripOffsetYDp", s.overlayEdgeStripOffsetYDp)
            put("overlayEdgeStripSensitivity", s.overlayEdgeStripSensitivity.toDouble())
            put("overlayEdgeStripDoubleTap", s.overlayEdgeStripDoubleTap)
            put("overlayEdgeStripTwoFingerSwipe", s.overlayEdgeStripTwoFingerSwipe)
            put("overlayFloatingHandleEnabled", s.overlayFloatingHandleEnabled)
            put("overlayFloatingHandleAutoHide", s.overlayFloatingHandleAutoHide)
            put("overlayFloatingHandleOffsetXDp", s.overlayFloatingHandleOffsetXDp)
            put("overlayFloatingHandleOffsetYDp", s.overlayFloatingHandleOffsetYDp)
            put("overlayHideInFullscreen", s.overlayHideInFullscreen)
            put("overlayHideWhenKeyboardOpen", s.overlayHideWhenKeyboardOpen)
            put("overlayPillTriggerEnabled", s.overlayPillTriggerEnabled)
            put("overlayHapticOnOpen", s.overlayHapticOnOpen)
            put("navGesturesEnabled", s.navGesturesEnabled)
            put("navGestureLeftBack", s.navGestureLeftBack)
            put("navGestureRightBack", s.navGestureRightBack)
            put("navGestureBottomHome", s.navGestureBottomHome)
            put("navGestureBottomRecents", s.navGestureBottomRecents)
            put("navGestureSideWidthDp", s.navGestureSideWidthDp)
            put("navGestureBottomHeightDp", s.navGestureBottomHeightDp)
            put("navGestureSensitivity", s.navGestureSensitivity.toDouble())
            put("navGestureHideInLandscape", s.navGestureHideInLandscape)
            put("navGestureHideWhenKeyboardOpen", s.navGestureHideWhenKeyboardOpen)
            put("hapticFeedback", s.hapticFeedback)
            put("hapticStrength", s.hapticStrength.name)
            put("animationSpeed", s.animationSpeed.toDouble())
            put("animationBounciness", s.animationBounciness.toDouble())
            put("reduceMotion", s.reduceMotion)
            put("performanceMode", s.performanceMode)
            put("showFrameTimeOverlay", s.showFrameTimeOverlay)
            put("wallDotSpacing", s.wallDotSpacing)
            put("wallDotSize", s.wallDotSize.toDouble())
            put("wallHalftoneStrength", s.wallHalftoneStrength.toDouble())
            put("hiddenAppsLocked", s.hiddenAppsLocked)
            put("onboardingDone", s.onboardingDone)
            put("weatherCity", s.weatherCity)
            put("weatherLat", s.weatherLat)
            put("weatherLon", s.weatherLon)
            put("weatherUseFahrenheit", s.weatherUseFahrenheit)
            put("weatherAutoLocation", s.weatherAutoLocation)
            put("widgetDefaultBgStyle", s.widgetDefaultBgStyle.name)
            put("widgetTransparency", s.widgetTransparency.toDouble())
            put("globalWidgetStyleJson", s.globalWidgetStyleJson)
            put("scrollableWidgetsEnabled", s.scrollableWidgetsEnabled)
            put("overlappingWidgetsEnabled", s.overlappingWidgetsEnabled)
            put("stackWidgetsEnabled", s.stackWidgetsEnabled)
            put("stackAutoRotateEnabled", s.stackAutoRotateEnabled)
            put("stackVerticalSwipeEnabled", s.stackVerticalSwipeEnabled)
            put("folderStyle", s.folderStyle.name)
            s.homeLabelColorHex?.let { put("homeLabelColorHex", it) }
            put("homeLabelOutlineEnabled", s.homeLabelOutlineEnabled)
            put("homeLabelMaxLines", s.homeLabelMaxLines)
            put("infinitePageScrollEnabled", s.infinitePageScrollEnabled)
            put("wallpaperParallaxEnabled", s.wallpaperParallaxEnabled)
            s.layoutLockPinHash?.let { put("layoutLockPinHash", it) }
            put("iconSwipeGesturesEnabled", s.iconSwipeGesturesEnabled)
            put("dynamicCalendarIconEnabled", s.dynamicCalendarIconEnabled)
            put("dynamicClockIconEnabled", s.dynamicClockIconEnabled)
            put("drawerCategoriesEnabled", s.drawerCategoriesEnabled)
            put("drawerRecentRowEnabled", s.drawerRecentRowEnabled)
            put("drawerSuggestedRowEnabled", s.drawerSuggestedRowEnabled)
            put("drawerRecentlyInstalledEnabled", s.drawerRecentlyInstalledEnabled)
            put("drawerFavoritesRowEnabled", s.drawerFavoritesRowEnabled)
            put("drawerPagingMode", s.drawerPagingMode.name)
            put("drawerBlurOnOpenEnabled", s.drawerBlurOnOpenEnabled)
            put("drawerShowClearRecentsButton", s.drawerShowClearRecentsButton)
            put("workPrivateBadgeTabEnabled", s.workPrivateBadgeTabEnabled)
            put("dockSwipeActionsEnabled", s.dockSwipeActionsEnabled)
            put("dockDoubleTapAction", s.dockDoubleTapAction.name)
            put("volumeKeyShortcutsEnabled", s.volumeKeyShortcutsEnabled)
            put("shakeShortcutEnabled", s.shakeShortcutEnabled)
            put("voiceSearchEnabled", s.voiceSearchEnabled)
            put("clipboardSuggestionsEnabled", s.clipboardSuggestionsEnabled)
            put("recentSearchesEnabled", s.recentSearchesEnabled)
            put("searchShortcutsEnabled", s.searchShortcutsEnabled)
            put("feedPageEnabled", s.feedPageEnabled)
            put("feedCalendarEnabled", s.feedCalendarEnabled)
            put("wellbeingSummaryEnabled", s.wellbeingSummaryEnabled)
            put("appTimersEnabled", s.appTimersEnabled)
            put("focusModeEnabled", s.focusModeEnabled)
            put("autoThemeSchedule", s.autoThemeSchedule.name)
            put("autoThemeDarkStartHour", s.autoThemeDarkStartHour)
            put("autoThemeLightStartHour", s.autoThemeLightStartHour)
            put("nightDockTintEnabled", s.nightDockTintEnabled)
            put("contextualSuggestionsEnabled", s.contextualSuggestionsEnabled)
            put("batteryAwareModeEnabled", s.batteryAwareModeEnabled)
            put("batteryAwareThresholdPct", s.batteryAwareThresholdPct)
            s.customFontPath?.let { put("customFontPath", it) }
            put("customFontWeight", s.customFontWeight)
            put("globalFontScaleMultiplier", s.globalFontScaleMultiplier.toDouble())
            s.customSurfaceHex?.let { put("customSurfaceHex", it) }
            s.customTextHex?.let { put("customTextHex", it) }
            put("materialYouEnabled", s.materialYouEnabled)
            put("appTransitionStyle", s.appTransitionStyle.name)
            put("landscapeColumns", s.landscapeColumns)
            put("landscapeRows", s.landscapeRows)
            put("landscapeSeparateGridEnabled", s.landscapeSeparateGridEnabled)
            put("defaultLauncherCardEnabled", s.defaultLauncherCardEnabled)
            s.localBackupTreeUri?.let { put("localBackupTreeUri", it) }
            put("autoBackupIntervalHours", s.autoBackupIntervalHours)
            put("lastAutoBackupMillis", s.lastAutoBackupMillis)
            put("lastAutoBackupStatus", s.lastAutoBackupStatus)
            put("autoBackupPermissionRevoked", s.autoBackupPermissionRevoked)
            put("materialStyle", s.materialStyle.name)
            put("glowMode", s.glowMode.name)
            put("glowColorHex", s.glowColorHex)
            put("cornerShapeMode", s.cornerShapeMode.name)
            put("dockMode", s.dockMode.name)
            put("dockHiddenPagesCsv", s.dockHiddenPagesCsv)
            put("drawerAutoKeyboard", s.drawerAutoKeyboard)
            put("drawerFoldersEnabled", s.drawerFoldersEnabled)
            put("onlineCategoryLookupEnabled", s.onlineCategoryLookupEnabled)
            put("onlineAlbumArtEnabled", s.onlineAlbumArtEnabled)
            put("recentWidgetsCsv", s.recentWidgetsCsv)
            put("twoFingerPrivateSpaceEnabled", s.twoFingerPrivateSpaceEnabled)
        }.toString()

        fun parseSettings(raw: String?): LauncherSettings {
            if (raw.isNullOrBlank()) return LauncherSettings()
            return runCatching {
                val o = JSONObject(raw)
                LauncherSettings(
                    themeMode = enumOr(o.optString("themeMode"), ThemeMode.SYSTEM),
                    surfaceStyle = enumOr(o.optString("surfaceStyle"), SurfaceStyle.AUTO),
                    accentColorHex = o.optLong("accentColorHex", 0xFFD71921),
                    wallpaperColorsEnabled = o.optBoolean("wallpaperColorsEnabled", true),
                    cornerRadiusDp = o.optInt("cornerRadiusDp", 24).coerceIn(4, 40),
                    outlineThicknessDp = o.optDouble("outlineThicknessDp", 1.0).toFloat().coerceIn(0f, 3.0f),
                    iconSizeDp = o.optInt("iconSizeDp", 58).coerceIn(36, 76),
                    iconScale = o.optDouble("iconScale", 1.0).toFloat().coerceIn(0.75f, 1.35f),
                    iconPaddingDp = o.optInt("iconPaddingDp", 0).coerceIn(0, 12),
                    iconBorderEnabled = o.optBoolean("iconBorderEnabled", true),
                    iconContrast = o.optDouble("iconContrast", 1.25).toFloat().coerceIn(0.8f, 1.8f),
                    iconShape = enumOr(o.optString("iconShape"), IconShapeStyle.CIRCLE),
                    iconStyleMode = enumOr(o.optString("iconStyleMode"), IconStyleMode.TINTED),
                    monochromeIcons = o.optBoolean("monochromeIcons", true),
                    iconTintEnabled = o.optBoolean("iconTintEnabled", true),
                    iconTintColorHex = o.optLong("iconTintColorHex", 0xFFF1F1EC),
                    iconTintStrength = o.optDouble("iconTintStrength", 0.72).toFloat().coerceIn(0f, 1f),
                    selectedIconPackPackage = if (o.has("selectedIconPackPackage") && !o.isNull("selectedIconPackPackage")) o.optString("selectedIconPackPackage").takeIf { it.isNotBlank() } else null,
                    showLabelsOnHome = o.optBoolean("showLabelsOnHome", false),
                    labelSizeSp = o.optInt("labelSizeSp", 11).coerceIn(8, 16),
                    labelFont = enumOr(o.optString("labelFont"), FontChoice.SANS),
                    showNotificationDots = o.optBoolean("showNotificationDots", true),
                    notificationBadgeStyle = enumOr(o.optString("notificationBadgeStyle"), DotBadgeStyle.DOT),
                    notificationBadgeColorHex = if (o.has("notificationBadgeColorHex") && !o.isNull("notificationBadgeColorHex")) o.optLong("notificationBadgeColorHex", 0xFFA8A878) else 0xFFA8A878,
                    clockFont = enumOr(o.optString("clockFont"), FontChoice.DOT_MATRIX),
                    widgetFont = enumOr(o.optString("widgetFont"), FontChoice.DOT_MATRIX),
                    fontScale = enumOr(o.optString("fontScale"), FontScaleChoice.NORMAL),
                    gridColumns = o.optInt("gridColumns", 4).coerceIn(3, 8),
                    gridRows = o.optInt("gridRows", 6).coerceIn(4, 8),
                    pageCount = o.optInt("pageCount", 2).coerceIn(1, 10),
                    dockAppCount = o.optInt("dockAppCount", 4).coerceIn(3, 6),
                    dockStyle = enumOr(o.optString("dockStyle"), DockStyle.FLOATING),
                    pageIndicatorStyle = enumOr(o.optString("pageIndicatorStyle"), PageIndicatorStyle.DOTS),
                    pageTransitionStyle = enumOr(o.optString("pageTransitionStyle"), PageTransitionStyle.SLIDE),
                    lockLayout = o.optBoolean("lockLayout", false),
                    hideStatusBar = o.optBoolean("hideStatusBar", false),
                    hideNavBar = o.optBoolean("hideNavBar", false),
                    showPullHandle = o.optBoolean("showPullHandle", true),
                    showGesturePill = o.optBoolean("showGesturePill", true),
                    showHomeSearchPill = o.optBoolean("showHomeSearchPill", true),
                    showTopStatusLine = o.optBoolean("showTopStatusLine", true),
                    statusShowAlarm = o.optBoolean("statusShowAlarm", true),
                    statusShowRinger = o.optBoolean("statusShowRinger", true),
                    statusShowDnd = o.optBoolean("statusShowDnd", true),
                    statusShowWifi = o.optBoolean("statusShowWifi", true),
                    statusShowMobile = o.optBoolean("statusShowMobile", true),
                    statusShowBluetooth = o.optBoolean("statusShowBluetooth", true),
                    statusShowAirplane = o.optBoolean("statusShowAirplane", true),
                    statusShowLocation = o.optBoolean("statusShowLocation", true),
                    statusShowHotspot = o.optBoolean("statusShowHotspot", true),
                    statusShowVpn = o.optBoolean("statusShowVpn", true),
                    statusShowRotationLock = o.optBoolean("statusShowRotationLock", true),
                    statusShowBatterySaver = o.optBoolean("statusShowBatterySaver", true),
                    statusShowBattery = o.optBoolean("statusShowBattery", true),
                    textStatusShowDate = o.optBoolean("textStatusShowDate", true),
                    textStatusShowWeather = o.optBoolean("textStatusShowWeather", true),
                    textStatusShowEvent = o.optBoolean("textStatusShowEvent", true),
                    textStatusShowCountdown = o.optBoolean("textStatusShowCountdown", true),
                    homeBgOpacity = o.optDouble("homeBgOpacity", 0.0).toFloat().coerceIn(0f, 1f),
                    dotGridOpacity = o.optDouble("dotGridOpacity", 0.28).toFloat().coerceIn(0f, 1f),
                    dotGridSpacingDp = o.optInt("dotGridSpacingDp", 18).coerceIn(12, 32),
                    drawerLayout = enumOr(o.optString("drawerLayout"), DrawerLayout.GRID),
                    drawerColumns = o.optInt("drawerColumns", 4).coerceIn(3, 8),
                    drawerRailSide = enumOr(o.optString("drawerRailSide"), DrawerRailSide.RIGHT),
                    drawerBackgroundStyle = enumOr(o.optString("drawerBackgroundStyle"), DrawerBackgroundStyle.BLUR),
                    drawerSort = enumOr(o.optString("drawerSort"), DrawerSort.NAME),
                    searchBarPosition = enumOr(o.optString("searchBarPosition"), SearchBarPosition.BOTTOM),
                    swipeDownAction = enumOr(o.optString("swipeDownAction"), SwipeDownAction.CONTROL_PANEL),
                    doubleTapToLock = o.optBoolean("doubleTapToLock", true),
                    doubleTapControlPanel = o.optBoolean("doubleTapControlPanel", false),
                    twoFingerSwipeDownPanel = o.optBoolean("twoFingerSwipeDownPanel", true),
                    controlPanelHintDismissed = o.optBoolean("controlPanelHintDismissed", false),
                    debugGestureToasts = o.optBoolean("debugGestureToasts", false),
                    developerSectionUnlocked = o.optBoolean("developerSectionUnlocked", false),
                    gestureSensitivity = o.optDouble("gestureSensitivity", 0.5).toFloat().coerceIn(0.15f, 1.0f),
                    gestureMapJson = o.optString("gestureMapJson", serializeGestureMap(defaultGestureMap())),
                    dynamicIslandJson = o.optString("dynamicIslandJson", ""),
                    panelTileShape = enumOr(o.optString("panelTileShape"), TileShapeStyle.PILL),
                    panelTileScale = o.optDouble("panelTileScale", 1.0).toFloat().coerceIn(0.8f, 1.25f),
                    panelColumns = o.optInt("panelColumns", 4).coerceIn(3, 5),
                    panelSplitMode = o.optBoolean("panelSplitMode", false),
                    panelShowMediaCard = o.optBoolean("panelShowMediaCard", true),
                    panelActiveUseAccent = o.optBoolean("panelActiveUseAccent", true),
                    panelTileCornerDp = o.optInt("panelTileCornerDp", 24).coerceIn(8, 38),
                    panelTileSpacingDp = o.optInt("panelTileSpacingDp", 12).coerceIn(4, 20),
                    panelLayoutJson = o.optString("panelLayoutJson", ""),
                    directTogglesEnabled = o.optBoolean("directTogglesEnabled", false),
                    overlayPanelEnabled = o.optBoolean("overlayPanelEnabled", false),
                    overlayEdgeStripEnabled = o.optBoolean("overlayEdgeStripEnabled", true),
                    overlayEdgeStripWidth = enumOr(o.optString("overlayEdgeStripWidth"), EdgeStripWidth.FULL),
                    overlayEdgeStripHeightDp = o.optInt("overlayEdgeStripHeightDp", 24).coerceIn(12, 48),
                    overlayEdgeStripOffsetYDp = o.optInt("overlayEdgeStripOffsetYDp", 0).coerceIn(0, 200),
                    overlayEdgeStripSensitivity = o.optDouble("overlayEdgeStripSensitivity", 0.5).toFloat().coerceIn(0.15f, 1.0f),
                    overlayEdgeStripDoubleTap = o.optBoolean("overlayEdgeStripDoubleTap", false),
                    overlayEdgeStripTwoFingerSwipe = o.optBoolean("overlayEdgeStripTwoFingerSwipe", false),
                    overlayFloatingHandleEnabled = o.optBoolean("overlayFloatingHandleEnabled", false),
                    overlayFloatingHandleAutoHide = o.optBoolean("overlayFloatingHandleAutoHide", true),
                    overlayFloatingHandleOffsetXDp = o.optInt("overlayFloatingHandleOffsetXDp", 0).coerceIn(-180, 180),
                    overlayFloatingHandleOffsetYDp = o.optInt("overlayFloatingHandleOffsetYDp", 8).coerceIn(0, 240),
                    overlayHideInFullscreen = o.optBoolean("overlayHideInFullscreen", true),
                    overlayHideWhenKeyboardOpen = o.optBoolean("overlayHideWhenKeyboardOpen", true),
                    overlayPillTriggerEnabled = o.optBoolean("overlayPillTriggerEnabled", true),
                    overlayHapticOnOpen = o.optBoolean("overlayHapticOnOpen", true),
                    navGesturesEnabled = o.optBoolean("navGesturesEnabled", false),
                    navGestureLeftBack = o.optBoolean("navGestureLeftBack", true),
                    navGestureRightBack = o.optBoolean("navGestureRightBack", true),
                    navGestureBottomHome = o.optBoolean("navGestureBottomHome", true),
                    navGestureBottomRecents = o.optBoolean("navGestureBottomRecents", true),
                    navGestureSideWidthDp = o.optInt("navGestureSideWidthDp", 22).coerceIn(12, 48),
                    navGestureBottomHeightDp = o.optInt("navGestureBottomHeightDp", 22).coerceIn(12, 48),
                    navGestureSensitivity = o.optDouble("navGestureSensitivity", 0.5).toFloat().coerceIn(0.15f, 1.0f),
                    navGestureHideInLandscape = o.optBoolean("navGestureHideInLandscape", true),
                    navGestureHideWhenKeyboardOpen = o.optBoolean("navGestureHideWhenKeyboardOpen", true),
                    hapticFeedback = o.optBoolean("hapticFeedback", true),
                    hapticStrength = enumOr(o.optString("hapticStrength"), HapticStrength.LIGHT),
                    animationSpeed = o.optDouble("animationSpeed", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                    animationBounciness = o.optDouble("animationBounciness", 0.5).toFloat().coerceIn(0f, 1f),
                    reduceMotion = o.optBoolean("reduceMotion", false),
                    performanceMode = o.optBoolean("performanceMode", false),
                    showFrameTimeOverlay = o.optBoolean("showFrameTimeOverlay", false),
                    wallDotSpacing = o.optInt("wallDotSpacing", 24).coerceIn(10, 48),
                    wallDotSize = o.optDouble("wallDotSize", 2.5).toFloat().coerceIn(1f, 8f),
                    wallHalftoneStrength = o.optDouble("wallHalftoneStrength", 0.5).toFloat().coerceIn(0.1f, 1f),
                    hiddenAppsLocked = o.optBoolean("hiddenAppsLocked", false),
                    onboardingDone = o.optBoolean("onboardingDone", false),
                    weatherCity = o.optString("weatherCity", "Bengaluru"),
                    weatherLat = o.optDouble("weatherLat", 12.9716),
                    weatherLon = o.optDouble("weatherLon", 77.5946),
                    weatherUseFahrenheit = o.optBoolean("weatherUseFahrenheit", false),
                    weatherAutoLocation = o.optBoolean("weatherAutoLocation", false),
                    widgetDefaultBgStyle = enumOr(o.optString("widgetDefaultBgStyle"), WidgetBgStyle.TRANSPARENT),
                    widgetTransparency = o.optDouble("widgetTransparency", 0.62).toFloat().coerceIn(0f, 1f),
                    globalWidgetStyleJson = o.optString("globalWidgetStyleJson", ""),
                    scrollableWidgetsEnabled = o.optBoolean("scrollableWidgetsEnabled", false),
                    overlappingWidgetsEnabled = o.optBoolean("overlappingWidgetsEnabled", false),
                    stackWidgetsEnabled = o.optBoolean("stackWidgetsEnabled", false),
                    stackAutoRotateEnabled = o.optBoolean("stackAutoRotateEnabled", false),
                    stackVerticalSwipeEnabled = o.optBoolean("stackVerticalSwipeEnabled", false),
                    folderStyle = enumOr(o.optString("folderStyle"), FolderStyle.GRID),
                    homeLabelColorHex = if (o.has("homeLabelColorHex") && !o.isNull("homeLabelColorHex")) o.optLong("homeLabelColorHex") else null,
                    homeLabelOutlineEnabled = o.optBoolean("homeLabelOutlineEnabled", false),
                    homeLabelMaxLines = o.optInt("homeLabelMaxLines", 1).coerceIn(1, 2),
                    infinitePageScrollEnabled = o.optBoolean("infinitePageScrollEnabled", false),
                    wallpaperParallaxEnabled = o.optBoolean("wallpaperParallaxEnabled", false),
                    layoutLockPinHash = if (o.has("layoutLockPinHash") && !o.isNull("layoutLockPinHash")) o.optString("layoutLockPinHash").takeIf { it.isNotBlank() } else null,
                    iconSwipeGesturesEnabled = o.optBoolean("iconSwipeGesturesEnabled", false),
                    dynamicCalendarIconEnabled = o.optBoolean("dynamicCalendarIconEnabled", false),
                    dynamicClockIconEnabled = o.optBoolean("dynamicClockIconEnabled", false),
                    drawerCategoriesEnabled = o.optBoolean("drawerCategoriesEnabled", false),
                    drawerRecentRowEnabled = o.optBoolean("drawerRecentRowEnabled", false),
                    drawerSuggestedRowEnabled = o.optBoolean("drawerSuggestedRowEnabled", false),
                    drawerRecentlyInstalledEnabled = o.optBoolean("drawerRecentlyInstalledEnabled", false),
                    drawerFavoritesRowEnabled = o.optBoolean("drawerFavoritesRowEnabled", false),
                    drawerPagingMode = enumOr(o.optString("drawerPagingMode"), DrawerPagingMode.VERTICAL),
                    drawerBlurOnOpenEnabled = o.optBoolean("drawerBlurOnOpenEnabled", false),
                    drawerShowClearRecentsButton = o.optBoolean("drawerShowClearRecentsButton", false),
                    workPrivateBadgeTabEnabled = o.optBoolean("workPrivateBadgeTabEnabled", false),
                    dockSwipeActionsEnabled = o.optBoolean("dockSwipeActionsEnabled", false),
                    dockDoubleTapAction = enumOr(o.optString("dockDoubleTapAction"), GestureAction.NOTHING),
                    volumeKeyShortcutsEnabled = o.optBoolean("volumeKeyShortcutsEnabled", false),
                    shakeShortcutEnabled = o.optBoolean("shakeShortcutEnabled", false),
                    voiceSearchEnabled = o.optBoolean("voiceSearchEnabled", false),
                    clipboardSuggestionsEnabled = o.optBoolean("clipboardSuggestionsEnabled", false),
                    recentSearchesEnabled = o.optBoolean("recentSearchesEnabled", false),
                    searchShortcutsEnabled = o.optBoolean("searchShortcutsEnabled", false),
                    feedPageEnabled = o.optBoolean("feedPageEnabled", false),
                    feedCalendarEnabled = o.optBoolean("feedCalendarEnabled", false),
                    wellbeingSummaryEnabled = o.optBoolean("wellbeingSummaryEnabled", false),
                    appTimersEnabled = o.optBoolean("appTimersEnabled", false),
                    focusModeEnabled = o.optBoolean("focusModeEnabled", false),
                    autoThemeSchedule = enumOr(o.optString("autoThemeSchedule"), AutoThemeSchedule.OFF),
                    autoThemeDarkStartHour = o.optInt("autoThemeDarkStartHour", 20).coerceIn(0, 23),
                    autoThemeLightStartHour = o.optInt("autoThemeLightStartHour", 7).coerceIn(0, 23),
                    nightDockTintEnabled = o.optBoolean("nightDockTintEnabled", false),
                    contextualSuggestionsEnabled = o.optBoolean("contextualSuggestionsEnabled", false),
                    batteryAwareModeEnabled = o.optBoolean("batteryAwareModeEnabled", false),
                    batteryAwareThresholdPct = o.optInt("batteryAwareThresholdPct", 20).coerceIn(5, 50),
                    customFontPath = if (o.has("customFontPath") && !o.isNull("customFontPath")) o.optString("customFontPath").takeIf { it.isNotBlank() } else null,
                    customFontWeight = o.optInt("customFontWeight", 400).coerceIn(100, 900),
                    globalFontScaleMultiplier = o.optDouble("globalFontScaleMultiplier", 1.0).toFloat().coerceIn(0.8f, 1.4f),
                    customSurfaceHex = if (o.has("customSurfaceHex") && !o.isNull("customSurfaceHex")) o.optLong("customSurfaceHex") else null,
                    customTextHex = if (o.has("customTextHex") && !o.isNull("customTextHex")) o.optLong("customTextHex") else null,
                    materialYouEnabled = o.optBoolean("materialYouEnabled", false),
                    appTransitionStyle = enumOr(o.optString("appTransitionStyle"), AppTransitionStyle.DEFAULT),
                    landscapeColumns = o.optInt("landscapeColumns", 6).coerceIn(4, 9),
                    landscapeRows = o.optInt("landscapeRows", 4).coerceIn(3, 6),
                    landscapeSeparateGridEnabled = o.optBoolean("landscapeSeparateGridEnabled", false),
                    defaultLauncherCardEnabled = o.optBoolean("defaultLauncherCardEnabled", false),
                    localBackupTreeUri = if (o.has("localBackupTreeUri") && !o.isNull("localBackupTreeUri")) o.optString("localBackupTreeUri").takeIf { it.isNotBlank() } else null,
                    autoBackupIntervalHours = o.optInt("autoBackupIntervalHours", 0).coerceIn(0, 168),
                    lastAutoBackupMillis = o.optLong("lastAutoBackupMillis", 0L),
                    lastAutoBackupStatus = o.optString("lastAutoBackupStatus", "Never"),
                    autoBackupPermissionRevoked = o.optBoolean("autoBackupPermissionRevoked", false),
                    materialStyle = enumOr(o.optString("materialStyle"), SurfaceMaterialStyle.STANDARD),
                    glowMode = enumOr(o.optString("glowMode"), GlowMode.OFF),
                    glowColorHex = o.optLong("glowColorHex", 0xFFD71921),
                    cornerShapeMode = enumOr(o.optString("cornerShapeMode"), CornerShapeMode.ROUND),
                    dockMode = enumOr(o.optString("dockMode"), DockMode.APPS_ONLY),
                    dockHiddenPagesCsv = o.optString("dockHiddenPagesCsv", ""),
                    drawerAutoKeyboard = o.optBoolean("drawerAutoKeyboard", false),
                    drawerFoldersEnabled = o.optBoolean("drawerFoldersEnabled", false),
                    onlineCategoryLookupEnabled = o.optBoolean("onlineCategoryLookupEnabled", false),
                    onlineAlbumArtEnabled = o.optBoolean("onlineAlbumArtEnabled", false),
                    recentWidgetsCsv = o.optString("recentWidgetsCsv", ""),
                    twoFingerPrivateSpaceEnabled = o.optBoolean("twoFingerPrivateSpaceEnabled", false)
                )
            }.getOrDefault(LauncherSettings())
        }

        private inline fun <reified T : Enum<T>> enumOr(name: String, fallback: T): T =
            runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)

        private fun serializeProfiles(list: List<LayoutProfile>): String = JSONArray().apply {
            list.forEach { p ->
                put(JSONObject().apply {
                    put("name", p.name)
                    put("settingsJson", p.settingsJson)
                    put("savedAt", p.savedAt)
                })
            }
        }.toString()

        private fun parseProfiles(raw: String): List<LayoutProfile> = runCatching {
            if (raw.isBlank()) return emptyList()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val name = o.optString("name").takeIf { it.isNotBlank() } ?: continue
                    val settingsJson = o.optString("settingsJson", "")
                    add(LayoutProfile(name, settingsJson, o.optLong("savedAt", 0L)))
                }
            }
        }.getOrDefault(emptyList())
    }
}
