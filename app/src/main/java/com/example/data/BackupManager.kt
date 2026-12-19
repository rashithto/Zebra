package com.example.data

import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
    fun exportFullBackup(
        settings: LauncherSettings,
        snapshot: DatabaseSnapshot,
        widgetConfigs: Map<Long, WidgetStyleConfig> = emptyMap(),
        widgetPresets: List<WidgetPreset> = emptyList(),
        themePresets: List<ThemePreset> = emptyList(),
        pinnedNotes: List<String> = emptyList(),
        extras: LauncherExtrasState? = null
    ): String {
        val root = JSONObject()
        root.put("version", 3)
        root.put("type", "launch_backup")
        root.put("theme", serializeTheme(settings))
        root.put("fullSettings", JSONObject(SettingsStore.serializeSettings(settings)))
        root.put("widgetConfigs", JSONObject(serializeWidgetConfigs(widgetConfigs)))
        root.put("widgetPresets", JSONArray(serializeWidgetPresets(widgetPresets)))
        root.put("themePresets", JSONArray(serializeThemePresets(themePresets)))
        root.put("pinnedNotes", JSONArray(pinnedNotes))
        extras?.let { root.put("extras", JSONObject(it.toJsonString())) }
        root.put("homeItems", JSONArray().apply {
            snapshot.homeItems.forEach { h ->
                put(JSONObject().apply {
                    put("id", h.id)
                    put("page", h.page)
                    put("row", h.row)
                    put("col", h.col)
                    put("isDock", h.isDock)
                    put("dockSlot", h.dockSlot)
                    put("itemType", h.itemType)
                    put("appKey", h.appKey)
                    put("folderId", h.folderId)
                })
            }
        })
        root.put("folders", JSONArray().apply {
            snapshot.folders.forEach { f ->
                put(JSONObject().apply {
                    put("id", f.id)
                    put("name", f.name)
                    put("appKeysCsv", f.appKeysCsv)
                })
            }
        })
        root.put("widgets", JSONArray().apply {
            snapshot.widgets.forEach { w ->
                put(JSONObject().apply {
                    put("id", w.id)
                    put("page", w.page)
                    put("row", w.row)
                    put("col", w.col)
                    put("colSpan", w.colSpan)
                    put("rowSpan", w.rowSpan)
                    put("isBuiltIn", w.isBuiltIn)
                    put("builtInType", w.builtInType)
                    put("appWidgetId", w.appWidgetId)
                })
            }
        })
        root.put("controlTiles", JSONArray().apply {
            snapshot.controlTiles.forEach { t ->
                put(JSONObject().apply {
                    put("tileType", t.tileType)
                    put("orderIndex", t.orderIndex)
                    put("isWide", t.isWide)
                    put("enabled", t.enabled)
                })
            }
        })
        root.put("hiddenApps", JSONArray(snapshot.hiddenApps))
        root.put("iconOverrides", JSONArray().apply {
            snapshot.iconOverrides.forEach { o ->
                put(JSONObject().apply {
                    put("appKey", o.appKey)
                    put("overrideCode", o.overrideCode)
                })
            }
        })
        return root.toString(2)
    }

    fun exportThemeOnly(settings: LauncherSettings): String {
        val root = JSONObject()
        root.put("version", 2)
        root.put("type", "launch_theme")
        root.put("theme", serializeTheme(settings))
        return root.toString(2)
    }

    private fun serializeTheme(settings: LauncherSettings) = JSONObject().apply {
        put("themeMode", settings.themeMode.name)
        put("surfaceStyle", settings.surfaceStyle.name)
        put("accentColorHex", settings.accentColorHex)
        put("cornerRadiusDp", settings.cornerRadiusDp)
        put("outlineThicknessDp", settings.outlineThicknessDp.toDouble())
        put("iconSizeDp", settings.iconSizeDp)
        put("iconShape", settings.iconShape.name)
        put("monochromeIcons", settings.monochromeIcons)
        put("showLabelsOnHome", settings.showLabelsOnHome)
        put("clockFont", settings.clockFont.name)
        put("labelFont", settings.labelFont.name)
        put("widgetFont", settings.widgetFont.name)
    }

    data class ParsedBackup(
        val settings: LauncherSettings,
        val snapshot: DatabaseSnapshot?,
        val widgetConfigs: Map<Long, WidgetStyleConfig>?,
        val widgetPresets: List<WidgetPreset>?,
        val themePresets: List<ThemePreset>?,
        val pinnedNotes: List<String>?,
        val extras: LauncherExtrasState? = null
    )

    fun parseBackupFull(jsonString: String, current: LauncherSettings): ParsedBackup {
        val root = JSONObject(jsonString)
        var nextSettings = root.optJSONObject("fullSettings")?.let {
            SettingsStore.parseSettings(it.toString())
        } ?: current

        root.optJSONObject("theme")?.let { t ->
            nextSettings = nextSettings.copy(
                themeMode = runCatching { ThemeMode.valueOf(t.optString("themeMode", nextSettings.themeMode.name)) }.getOrDefault(nextSettings.themeMode),
                surfaceStyle = runCatching { SurfaceStyle.valueOf(t.optString("surfaceStyle", nextSettings.surfaceStyle.name)) }.getOrDefault(nextSettings.surfaceStyle),
                accentColorHex = t.optLong("accentColorHex", nextSettings.accentColorHex),
                cornerRadiusDp = t.optInt("cornerRadiusDp", nextSettings.cornerRadiusDp),
                outlineThicknessDp = t.optDouble("outlineThicknessDp", nextSettings.outlineThicknessDp.toDouble()).toFloat(),
                iconSizeDp = t.optInt("iconSizeDp", nextSettings.iconSizeDp).coerceIn(36, 72),
                iconShape = runCatching { IconShapeStyle.valueOf(t.optString("iconShape", nextSettings.iconShape.name)) }.getOrDefault(nextSettings.iconShape),
                monochromeIcons = t.optBoolean("monochromeIcons", nextSettings.monochromeIcons),
                showLabelsOnHome = t.optBoolean("showLabelsOnHome", nextSettings.showLabelsOnHome),
                clockFont = runCatching { FontChoice.valueOf(t.optString("clockFont", nextSettings.clockFont.name)) }.getOrDefault(nextSettings.clockFont),
                labelFont = runCatching { FontChoice.valueOf(t.optString("labelFont", nextSettings.labelFont.name)) }.getOrDefault(nextSettings.labelFont),
                widgetFont = runCatching { FontChoice.valueOf(t.optString("widgetFont", nextSettings.widgetFont.name)) }.getOrDefault(nextSettings.widgetFont)
            )
        }
        if (root.optString("type") == "launch_theme") {
            return ParsedBackup(nextSettings, null, null, null, null, null)
        }

        val homeItems = buildList {
            val arr = root.optJSONArray("homeItems") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val appKey = if (o.has("appKey") && !o.isNull("appKey")) o.optString("appKey").takeIf { it.isNotBlank() } else null
                val folderId = if (o.has("folderId") && !o.isNull("folderId")) o.optLong("folderId", -1L).takeIf { it >= 0L } else null
                add(
                    HomeItemEntity(
                        o.optLong("id", 0),
                        o.optInt("page", 0),
                        o.optInt("row", 0),
                        o.optInt("col", 0),
                        o.optBoolean("isDock", false),
                        o.optInt("dockSlot", -1),
                        o.optString("itemType", "APP"),
                        appKey,
                        folderId
                    )
                )
            }
        }
        val folders = buildList {
            val arr = root.optJSONArray("folders") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                add(FolderEntity(o.optLong("id", 0), o.optString("name", "Folder"), o.optString("appKeysCsv", "")))
            }
        }
        val widgets = buildList {
            val arr = root.optJSONArray("widgets") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val builtInType = if (o.has("builtInType") && !o.isNull("builtInType")) o.optString("builtInType").takeIf { it.isNotBlank() } else null
                add(
                    WidgetEntity(
                        o.optLong("id", 0),
                        o.optInt("page", 0),
                        o.optInt("row", 0),
                        o.optInt("col", 0),
                        o.optInt("colSpan", 2),
                        o.optInt("rowSpan", 1),
                        o.optBoolean("isBuiltIn", true),
                        builtInType,
                        o.optInt("appWidgetId", -1)
                    )
                )
            }
        }
        val controlTiles = buildList {
            val arr = root.optJSONArray("controlTiles") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val tileType = o.optString("tileType").takeIf { it.isNotBlank() } ?: continue
                add(ControlTileEntity(tileType, o.optInt("orderIndex", i), o.optBoolean("isWide", false), o.optBoolean("enabled", true)))
            }
        }
        val hiddenApps = buildList {
            val arr = root.optJSONArray("hiddenApps") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val key = arr.optString(i, "").takeIf { it.isNotBlank() } ?: continue
                add(key)
            }
        }
        val iconOverrides = buildList {
            val arr = root.optJSONArray("iconOverrides") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val appKey = o.optString("appKey").takeIf { it.isNotBlank() } ?: continue
                add(IconOverrideEntity(appKey, o.optString("overrideCode", "DEFAULT")))
            }
        }
        return ParsedBackup(
            settings = nextSettings,
            snapshot = DatabaseSnapshot(homeItems, folders, widgets, controlTiles, hiddenApps, iconOverrides),
            widgetConfigs = root.optJSONObject("widgetConfigs")?.let { deserializeWidgetConfigs(it.toString()) },
            widgetPresets = root.optJSONArray("widgetPresets")?.let { deserializeWidgetPresets(it.toString()) },
            themePresets = root.optJSONArray("themePresets")?.let { deserializeThemePresets(it.toString()) },
            pinnedNotes = root.optJSONArray("pinnedNotes")?.let { deserializeStringList(it.toString()) },
            extras = root.optJSONObject("extras")?.let { LauncherExtrasState.fromJsonString(it.toString()) }
        )
    }
}
