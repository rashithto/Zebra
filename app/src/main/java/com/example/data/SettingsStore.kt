package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.launchDataStore: DataStore<Preferences> by preferencesDataStore(name = "launch_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val SETTINGS_JSON = stringPreferencesKey("settings_json_v2")
        val WIDGET_CONFIGS_JSON = stringPreferencesKey("widget_configs_json")
        val WIDGET_PRESETS_JSON = stringPreferencesKey("widget_presets_json")
        val THEME_PRESETS_JSON = stringPreferencesKey("theme_presets_json")
        val PROFILES_JSON = stringPreferencesKey("layout_profiles_json")
        val PINNED_NOTES_JSON = stringPreferencesKey("pinned_notes_json")
    }

    val settingsFlow: Flow<LauncherSettings> = context.launchDataStore.data.map { p ->
        parseSettings(p[Keys.SETTINGS_JSON])
    }

    val widgetConfigsFlow: Flow<Map<Long, WidgetStyleConfig>> = context.launchDataStore.data.map { p ->
        deserializeWidgetConfigs(p[Keys.WIDGET_CONFIGS_JSON].orEmpty())
    }

    val widgetPresetsFlow: Flow<List<WidgetPreset>> = context.launchDataStore.data.map { p ->
        deserializeWidgetPresets(p[Keys.WIDGET_PRESETS_JSON].orEmpty())
    }

    val themePresetsFlow: Flow<List<ThemePreset>> = context.launchDataStore.data.map { p ->
        deserializeThemePresets(p[Keys.THEME_PRESETS_JSON].orEmpty())
    }

    val profilesFlow: Flow<List<LayoutProfile>> = context.launchDataStore.data.map { p ->
        parseProfiles(p[Keys.PROFILES_JSON].orEmpty())
    }

    val pinnedNotesFlow: Flow<List<String>> = context.launchDataStore.data.map { p ->
        val list = deserializeStringList(p[Keys.PINNED_NOTES_JSON].orEmpty())
        if (list.isEmpty()) listOf("", "", "", "") else list
    }

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        context.launchDataStore.edit { p ->
            val current = parseSettings(p[Keys.SETTINGS_JSON])
            p[Keys.SETTINGS_JSON] = serializeSettings(transform(current))
        }
    }

    suspend fun saveWidgetConfigs(map: Map<Long, WidgetStyleConfig>) {
        context.launchDataStore.edit { p -> p[Keys.WIDGET_CONFIGS_JSON] = serializeWidgetConfigs(map) }
    }

    suspend fun saveWidgetPresets(list: List<WidgetPreset>) {
        context.launchDataStore.edit { p -> p[Keys.WIDGET_PRESETS_JSON] = serializeWidgetPresets(list) }
    }

    suspend fun saveThemePresets(list: List<ThemePreset>) {
        context.launchDataStore.edit { p -> p[Keys.THEME_PRESETS_JSON] = serializeThemePresets(list) }
    }

    suspend fun saveProfiles(list: List<LayoutProfile>) {
        context.launchDataStore.edit { p -> p[Keys.PROFILES_JSON] = serializeProfiles(list) }
    }

    suspend fun savePinnedNotes(list: List<String>) {
        context.launchDataStore.edit { p -> p[Keys.PINNED_NOTES_JSON] = serializeStringList(list) }
    }

    companion object {
        fun serializeSettings(s: LauncherSettings): String = JSONObject().apply {
            put("themeMode", s.themeMode.name)
            put("surfaceStyle", s.surfaceStyle.name)
            put("accentColorHex", s.accentColorHex)
            put("cornerRadiusDp", s.cornerRadiusDp)
            put("outlineThicknessDp", s.outlineThicknessDp.toDouble())
            put("iconSizeDp", s.iconSizeDp)
            put("iconShape", s.iconShape.name)
            put("monochromeIcons", s.monochromeIcons)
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
            put("drawerLayout", s.drawerLayout.name)
            put("drawerColumns", s.drawerColumns)
            put("drawerRailSide", s.drawerRailSide.name)
            put("drawerBackgroundStyle", s.drawerBackgroundStyle.name)
            put("drawerSort", s.drawerSort.name)
            put("searchBarPosition", s.searchBarPosition.name)
            put("swipeDownAction", s.swipeDownAction.name)
            put("doubleTapToLock", s.doubleTapToLock)
            put("gestureSensitivity", s.gestureSensitivity.toDouble())
            put("gestureMapJson", s.gestureMapJson)
            put("panelTileShape", s.panelTileShape.name)
            put("panelTileScale", s.panelTileScale.toDouble())
            put("panelColumns", s.panelColumns)
            put("panelShowMediaCard", s.panelShowMediaCard)
            put("panelActiveUseAccent", s.panelActiveUseAccent)
            put("panelTileCornerDp", s.panelTileCornerDp)
            put("panelTileSpacingDp", s.panelTileSpacingDp)
            put("panelLayoutJson", s.panelLayoutJson)
            put("hapticFeedback", s.hapticFeedback)
            put("hapticStrength", s.hapticStrength.name)
            put("animationSpeed", s.animationSpeed.toDouble())
            put("animationBounciness", s.animationBounciness.toDouble())
            put("reduceMotion", s.reduceMotion)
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
            put("globalWidgetStyleJson", s.globalWidgetStyleJson)
        }.toString()

        fun parseSettings(raw: String?): LauncherSettings {
            if (raw.isNullOrBlank()) return LauncherSettings()
            return runCatching {
                val o = JSONObject(raw)
                LauncherSettings(
                    themeMode = enumOr(o.optString("themeMode"), ThemeMode.DARK),
                    surfaceStyle = enumOr(o.optString("surfaceStyle"), SurfaceStyle.PURE_BLACK),
                    accentColorHex = o.optLong("accentColorHex", 0xFFD71921),
                    cornerRadiusDp = o.optInt("cornerRadiusDp", 26).coerceIn(4, 40),
                    outlineThicknessDp = o.optDouble("outlineThicknessDp", 1.0).toFloat().coerceIn(0f, 3.0f),
                    iconSizeDp = o.optInt("iconSizeDp", 54).coerceIn(36, 72),
                    iconShape = enumOr(o.optString("iconShape"), IconShapeStyle.CIRCLE),
                    monochromeIcons = o.optBoolean("monochromeIcons", true),
                    showLabelsOnHome = o.optBoolean("showLabelsOnHome", true),
                    labelSizeSp = o.optInt("labelSizeSp", 11).coerceIn(8, 16),
                    labelFont = enumOr(o.optString("labelFont"), FontChoice.SANS),
                    showNotificationDots = o.optBoolean("showNotificationDots", true),
                    notificationBadgeStyle = enumOr(o.optString("notificationBadgeStyle"), DotBadgeStyle.NUMBER),
                    notificationBadgeColorHex = if (o.has("notificationBadgeColorHex") && !o.isNull("notificationBadgeColorHex")) o.getLong("notificationBadgeColorHex") else null,
                    clockFont = enumOr(o.optString("clockFont"), FontChoice.DOT_MATRIX),
                    widgetFont = enumOr(o.optString("widgetFont"), FontChoice.DOT_MATRIX),
                    fontScale = enumOr(o.optString("fontScale"), FontScaleChoice.NORMAL),
                    gridColumns = o.optInt("gridColumns", 4).coerceIn(3, 8),
                    gridRows = o.optInt("gridRows", 6).coerceIn(4, 8),
                    pageCount = o.optInt("pageCount", 2).coerceIn(1, 6),
                    dockAppCount = o.optInt("dockAppCount", 4).coerceIn(3, 6),
                    dockStyle = enumOr(o.optString("dockStyle"), DockStyle.FLOATING),
                    pageIndicatorStyle = enumOr(o.optString("pageIndicatorStyle"), PageIndicatorStyle.DOTS),
                    pageTransitionStyle = enumOr(o.optString("pageTransitionStyle"), PageTransitionStyle.SLIDE),
                    lockLayout = o.optBoolean("lockLayout", false),
                    hideStatusBar = o.optBoolean("hideStatusBar", false),
                    hideNavBar = o.optBoolean("hideNavBar", false),
                    drawerLayout = enumOr(o.optString("drawerLayout"), DrawerLayout.GRID),
                    drawerColumns = o.optInt("drawerColumns", 4).coerceIn(3, 8),
                    drawerRailSide = enumOr(o.optString("drawerRailSide"), DrawerRailSide.RIGHT),
                    drawerBackgroundStyle = enumOr(o.optString("drawerBackgroundStyle"), DrawerBackgroundStyle.SOLID),
                    drawerSort = enumOr(o.optString("drawerSort"), DrawerSort.NAME),
                    searchBarPosition = enumOr(o.optString("searchBarPosition"), SearchBarPosition.TOP),
                    swipeDownAction = enumOr(o.optString("swipeDownAction"), SwipeDownAction.CONTROL_PANEL),
                    doubleTapToLock = o.optBoolean("doubleTapToLock", true),
                    gestureSensitivity = o.optDouble("gestureSensitivity", 0.5).toFloat().coerceIn(0.15f, 1.0f),
                    gestureMapJson = o.optString("gestureMapJson", serializeGestureMap(defaultGestureMap())),
                    panelTileShape = enumOr(o.optString("panelTileShape"), TileShapeStyle.PILL),
                    panelTileScale = o.optDouble("panelTileScale", 1.0).toFloat().coerceIn(0.8f, 1.25f),
                    panelColumns = o.optInt("panelColumns", 4).coerceIn(3, 5),
                    panelShowMediaCard = o.optBoolean("panelShowMediaCard", true),
                    panelActiveUseAccent = o.optBoolean("panelActiveUseAccent", false),
                    panelTileCornerDp = o.optInt("panelTileCornerDp", 26).coerceIn(8, 38),
                    panelTileSpacingDp = o.optInt("panelTileSpacingDp", 10).coerceIn(4, 20),
                    panelLayoutJson = o.optString("panelLayoutJson", ""),
                    hapticFeedback = o.optBoolean("hapticFeedback", true),
                    hapticStrength = enumOr(o.optString("hapticStrength"), HapticStrength.LIGHT),
                    animationSpeed = o.optDouble("animationSpeed", 1.0).toFloat().coerceIn(0.5f, 2.0f),
                    animationBounciness = o.optDouble("animationBounciness", 0.5).toFloat().coerceIn(0f, 1f),
                    reduceMotion = o.optBoolean("reduceMotion", false),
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
                    globalWidgetStyleJson = o.optString("globalWidgetStyleJson", "")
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
                    val o = arr.getJSONObject(i)
                    add(LayoutProfile(o.getString("name"), o.getString("settingsJson"), o.optLong("savedAt", 0L)))
                }
            }
        }.getOrDefault(emptyList())
    }
}
