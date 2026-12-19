package com.example.data

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

enum class FolderStyle(val label: String) {
    GRID("Grid"),
    STACK("Stack"),
    LARGE_PREVIEW("Large")
}

enum class DrawerPagingMode(val label: String) {
    VERTICAL("Vertical"),
    HORIZONTAL("Horizontal")
}

enum class AppCategory(val label: String) {
    ALL("All"),
    SOCIAL("Social"),
    GAMES("Games"),
    TOOLS("Tools"),
    MEDIA("Media"),
    SHOPPING("Shopping"),
    WORK("Work"),
    PRIVATE("Private")
}

enum class AppTransitionStyle(val label: String) {
    DEFAULT("Default"),
    SCALE("Scale"),
    SLIDE_UP("Slide"),
    FADE("Fade")
}

enum class IconGestureAction(val label: String) {
    NONE("None"),
    OPEN_APP("Second app"),
    OPEN_FOLDER("Folder"),
    SHORTCUT("Shortcut"),
    QUICK_MENU("Quick menu")
}

enum class ShortcutKind(val label: String) {
    CONTACT_CALL("Call contact"),
    CONTACT_SMS("Message contact"),
    WEBSITE("Website"),
    FILE("File"),
    SETTINGS("Settings page")
}

enum class FeedCardType(val label: String) {
    WEATHER("Weather"),
    CALENDAR("Calendar"),
    TASKS("Tasks"),
    NOTES("Quick notes"),
    NEWS_RSS("News (RSS)"),
    SCREEN_TIME("Screen time"),
    BATTERY("Battery"),
    CONTACTS("Favorite contacts")
}

enum class AutoThemeSchedule(val label: String) {
    OFF("Off"),
    SUNSET("Sunset"),
    TIME("Custom time")
}

@Immutable
data class FeedCardConfig(
    val type: FeedCardType,
    val enabled: Boolean = true,
    val order: Int = type.ordinal,
    val tall: Boolean = false
)

@Immutable
data class HomeShortcutItem(
    val id: String,
    val kind: ShortcutKind,
    val label: String,
    val target: String,
    val page: Int = 0
)

@Immutable
data class AppExtraConfig(
    val customLabel: String? = null,
    val swipeUpAction: IconGestureAction = IconGestureAction.NONE,
    val swipeUpTarget: String? = null,
    val swipeDownAction: IconGestureAction = IconGestureAction.NONE,
    val swipeDownTarget: String? = null,
    val lockedBiometric: Boolean = false,
    val hiddenFromSearch: Boolean = false,
    val customCategory: String? = null,
    val dailyTimerMinutes: Int = 0, // 0 = no limit
    val isFavorite: Boolean = false
)

@Immutable
data class RssArticle(
    val title: String,
    val link: String,
    val source: String
)

@Immutable
data class FeedTaskItem(
    val id: String,
    val title: String,
    val done: Boolean = false,
    val reminderAtMillis: Long? = null
)

@Immutable
data class NamedLayoutPreset(
    val id: String,
    val name: String,
    val settingsJson: String,
    val savedAt: Long
)

@Immutable
data class LauncherExtrasState(
    val appConfigs: Map<String, AppExtraConfig> = emptyMap(),
    val customCategories: List<String> = emptyList(),
    val homeShortcuts: List<HomeShortcutItem> = emptyList(),
    val recentSearches: List<String> = emptyList(),
    val pinnedSearchQueries: List<String> = emptyList(),
    val rssFeedUrls: List<String> = emptyList(),
    val feedCards: List<FeedCardConfig> = defaultFeedCards(),
    val feedTasks: List<FeedTaskItem> = emptyList(),
    val feedQuickNote: String = "",
    val focusModeHiddenApps: Set<String> = emptySet(),
    val folderBgColorHex: Map<Long, Long> = emptyMap(),
    val folderTitleColorHex: Map<Long, Long> = emptyMap(),
    val stackWidgetTypesCsv: Map<Long, String> = emptyMap(),
    val perPageGridCols: Map<Int, Int> = emptyMap(),
    val perPageBgHex: Map<Int, Long> = emptyMap(),
    val layoutPresets: List<NamedLayoutPreset> = emptyList()
) {
    fun toJsonString(): String = JSONObject().apply {
        put("appConfigs", JSONObject().apply {
            appConfigs.forEach { (k, v) ->
                put(k, JSONObject().apply {
                    v.customLabel?.let { put("customLabel", it) }
                    put("swipeUpAction", v.swipeUpAction.name)
                    v.swipeUpTarget?.let { put("swipeUpTarget", it) }
                    put("swipeDownAction", v.swipeDownAction.name)
                    v.swipeDownTarget?.let { put("swipeDownTarget", it) }
                    put("lockedBiometric", v.lockedBiometric)
                    put("hiddenFromSearch", v.hiddenFromSearch)
                    v.customCategory?.let { put("customCategory", it) }
                    put("dailyTimerMinutes", v.dailyTimerMinutes)
                    put("isFavorite", v.isFavorite)
                })
            }
        })
        put("customCategories", JSONArray(customCategories))
        put("homeShortcuts", JSONArray().apply {
            homeShortcuts.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id)
                    put("kind", s.kind.name)
                    put("label", s.label)
                    put("target", s.target)
                    put("page", s.page)
                })
            }
        })
        put("recentSearches", JSONArray(recentSearches))
        put("pinnedSearchQueries", JSONArray(pinnedSearchQueries))
        put("rssFeedUrls", JSONArray(rssFeedUrls))
        put("feedCards", JSONArray().apply {
            feedCards.forEach { c ->
                put(JSONObject().apply {
                    put("type", c.type.name)
                    put("enabled", c.enabled)
                    put("order", c.order)
                    put("tall", c.tall)
                })
            }
        })
        put("feedTasks", JSONArray().apply {
            feedTasks.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("done", t.done)
                    t.reminderAtMillis?.let { put("reminderAtMillis", it) }
                })
            }
        })
        put("feedQuickNote", feedQuickNote)
        put("focusModeHiddenApps", JSONArray(focusModeHiddenApps.toList()))
        put("folderBgColorHex", JSONObject().apply { folderBgColorHex.forEach { (k, v) -> put(k.toString(), v) } })
        put("folderTitleColorHex", JSONObject().apply { folderTitleColorHex.forEach { (k, v) -> put(k.toString(), v) } })
        put("stackWidgetTypesCsv", JSONObject().apply { stackWidgetTypesCsv.forEach { (k, v) -> put(k.toString(), v) } })
        put("perPageGridCols", JSONObject().apply { perPageGridCols.forEach { (k, v) -> put(k.toString(), v) } })
        put("perPageBgHex", JSONObject().apply { perPageBgHex.forEach { (k, v) -> put(k.toString(), v) } })
        put("layoutPresets", JSONArray().apply {
            layoutPresets.forEach { p ->
                put(JSONObject().apply {
                    put("id", p.id)
                    put("name", p.name)
                    put("settingsJson", p.settingsJson)
                    put("savedAt", p.savedAt)
                })
            }
        })
    }.toString()

    companion object {
        fun defaultFeedCards(): List<FeedCardConfig> =
            FeedCardType.entries.mapIndexed { idx, t -> FeedCardConfig(t, enabled = true, order = idx, tall = false) }

        fun fromJsonString(raw: String?): LauncherExtrasState {
            if (raw.isNullOrBlank()) return LauncherExtrasState()
            return runCatching {
                val o = JSONObject(raw)
                val appConfigs = buildMap {
                    val obj = o.optJSONObject("appConfigs") ?: JSONObject()
                    obj.keys().forEach { k ->
                        val v = obj.optJSONObject(k) ?: return@forEach
                        put(
                            k,
                            AppExtraConfig(
                                customLabel = if (v.has("customLabel") && !v.isNull("customLabel")) v.optString("customLabel").takeIf { it.isNotBlank() } else null,
                                swipeUpAction = runCatching { IconGestureAction.valueOf(v.optString("swipeUpAction")) }.getOrDefault(IconGestureAction.NONE),
                                swipeUpTarget = if (v.has("swipeUpTarget") && !v.isNull("swipeUpTarget")) v.optString("swipeUpTarget").takeIf { it.isNotBlank() } else null,
                                swipeDownAction = runCatching { IconGestureAction.valueOf(v.optString("swipeDownAction")) }.getOrDefault(IconGestureAction.NONE),
                                swipeDownTarget = if (v.has("swipeDownTarget") && !v.isNull("swipeDownTarget")) v.optString("swipeDownTarget").takeIf { it.isNotBlank() } else null,
                                lockedBiometric = v.optBoolean("lockedBiometric", false),
                                hiddenFromSearch = v.optBoolean("hiddenFromSearch", false),
                                customCategory = if (v.has("customCategory") && !v.isNull("customCategory")) v.optString("customCategory").takeIf { it.isNotBlank() } else null,
                                dailyTimerMinutes = v.optInt("dailyTimerMinutes", 0).coerceIn(0, 720),
                                isFavorite = v.optBoolean("isFavorite", false)
                            )
                        )
                    }
                }
                val shortcuts = buildList {
                    val arr = o.optJSONArray("homeShortcuts") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val s = arr.optJSONObject(i) ?: continue
                        val id = s.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val kind = runCatching { ShortcutKind.valueOf(s.optString("kind")) }.getOrDefault(ShortcutKind.WEBSITE)
                        add(HomeShortcutItem(id, kind, s.optString("label", kind.label), s.optString("target", ""), s.optInt("page", 0)))
                    }
                }
                val cards = buildList {
                    val arr = o.optJSONArray("feedCards") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val c = arr.optJSONObject(i) ?: continue
                        val type = runCatching { FeedCardType.valueOf(c.optString("type")) }.getOrNull() ?: continue
                        add(FeedCardConfig(type, c.optBoolean("enabled", true), c.optInt("order", i), c.optBoolean("tall", false)))
                    }
                }.ifEmpty { defaultFeedCards() }.sortedBy { it.order }

                val tasks = buildList {
                    val arr = o.optJSONArray("feedTasks") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val t = arr.optJSONObject(i) ?: continue
                        val id = t.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val reminder = if (t.has("reminderAtMillis") && !t.isNull("reminderAtMillis")) t.optLong("reminderAtMillis") else null
                        add(FeedTaskItem(id, t.optString("title", ""), t.optBoolean("done", false), reminder))
                    }
                }
                val presets = buildList {
                    val arr = o.optJSONArray("layoutPresets") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val p = arr.optJSONObject(i) ?: continue
                        val id = p.optString("id").takeIf { it.isNotBlank() } ?: continue
                        add(NamedLayoutPreset(id, p.optString("name", "Preset"), p.optString("settingsJson", ""), p.optLong("savedAt", 0L)))
                    }
                }
                fun readLongLongMap(name: String): Map<Long, Long> = buildMap {
                    val m = o.optJSONObject(name) ?: return@buildMap
                    m.keys().forEach { k -> k.toLongOrNull()?.let { id -> put(id, m.optLong(k)) } }
                }
                fun readLongStringMap(name: String): Map<Long, String> = buildMap {
                    val m = o.optJSONObject(name) ?: return@buildMap
                    m.keys().forEach { k -> k.toLongOrNull()?.let { id -> put(id, m.optString(k)) } }
                }
                fun readIntIntMap(name: String): Map<Int, Int> = buildMap {
                    val m = o.optJSONObject(name) ?: return@buildMap
                    m.keys().forEach { k -> k.toIntOrNull()?.let { id -> put(id, m.optInt(k)) } }
                }
                fun readIntLongMap(name: String): Map<Int, Long> = buildMap {
                    val m = o.optJSONObject(name) ?: return@buildMap
                    m.keys().forEach { k -> k.toIntOrNull()?.let { id -> put(id, m.optLong(k)) } }
                }
                fun readStringList(name: String): List<String> = buildList {
                    val arr = o.optJSONArray(name) ?: return@buildList
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i, "").trim()
                        if (v.isNotEmpty()) add(v)
                    }
                }

                LauncherExtrasState(
                    appConfigs = appConfigs,
                    customCategories = readStringList("customCategories"),
                    homeShortcuts = shortcuts,
                    recentSearches = readStringList("recentSearches"),
                    pinnedSearchQueries = readStringList("pinnedSearchQueries"),
                    rssFeedUrls = readStringList("rssFeedUrls"),
                    feedCards = cards,
                    feedTasks = tasks,
                    feedQuickNote = o.optString("feedQuickNote", ""),
                    focusModeHiddenApps = readStringList("focusModeHiddenApps").toSet(),
                    folderBgColorHex = readLongLongMap("folderBgColorHex"),
                    folderTitleColorHex = readLongLongMap("folderTitleColorHex"),
                    stackWidgetTypesCsv = readLongStringMap("stackWidgetTypesCsv"),
                    perPageGridCols = readIntIntMap("perPageGridCols"),
                    perPageBgHex = readIntLongMap("perPageBgHex"),
                    layoutPresets = presets
                )
            }.getOrDefault(LauncherExtrasState())
        }
    }
}
