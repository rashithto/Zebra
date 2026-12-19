package com.example.data

import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject

enum class SurfaceStyle(val label: String) {
    PURE_BLACK("Pure Black"),
    DARK_GRAY("Dark Gray"),
    WHITE("White"),
    AUTO("Auto")
}

enum class IconShapeStyle(val label: String) {
    CIRCLE("Circle"),
    ROUNDED_SQUARE("Rounded"),
    SQUIRCLE("Squircle"),
    SQUARE("Square"),
    DOT_MATRIX("Dot Matrix")
}

enum class IconStyleMode(val label: String) {
    TINTED("Tinted"),
    ORIGINAL("Original"),
    DARK_CIRCLES("Dark"),
    OUTLINE_ONLY("Outline")
}

enum class DotBadgeStyle(val label: String) {
    DOT("Dot"),
    NUMBER("Number"),
    HIDDEN("Hidden")
}

enum class FontChoice(val label: String) {
    DOT_MATRIX("Dot"),
    MONO("Mono"),
    SANS("Sans")
}

enum class FontScaleChoice(val label: String, val multiplier: Float) {
    SMALL("Small", 0.88f),
    NORMAL("Normal", 1.0f),
    LARGE("Large", 1.15f)
}

enum class DockStyle(val label: String) {
    FLOATING("Floating"),
    EDGE_TO_EDGE("Edge")
}

enum class PageIndicatorStyle(val label: String) {
    DOTS("Dots"),
    LINE("Line"),
    NUMBER("Number"),
    HIDDEN("Hidden")
}

enum class PageTransitionStyle(val label: String) {
    SLIDE("Slide"),
    FADE("Fade"),
    STACK("Stack"),
    CUBE("Cube"),
    DOT_DISSOLVE("Dot")
}

enum class DrawerRailSide(val label: String) {
    RIGHT("Right"),
    LEFT("Left")
}

enum class DrawerBackgroundStyle(val label: String) {
    SOLID("Solid"),
    BLUR("Blur"),
    TRANSPARENT("Clear")
}

enum class SearchBarPosition(val label: String) {
    TOP("Top"),
    BOTTOM("Bottom")
}

enum class GestureType(val label: String) {
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down"),
    SWIPE_LEFT("Swipe Left"),
    SWIPE_RIGHT("Swipe Right"),
    DOUBLE_TAP("Double Tap"),
    LONG_PRESS("Long Press"),
    PINCH_IN("Pinch In"),
    PINCH_OUT("Pinch Out")
}

enum class GestureAction(val label: String) {
    DRAWER("Drawer"),
    NOTIFICATION_SHADE("Shade"),
    CONTROL_PANEL("Panel"),
    LOCK_SCREEN("Lock"),
    EDIT_MODE("Edit Mode"),
    SEARCH("Search"),
    TORCH("Torch"),
    APP("Open App"),
    NOTHING("Nothing")
}

enum class HapticStrength(val label: String) {
    OFF("Off"),
    LIGHT("Light"),
    MEDIUM("Medium"),
    STRONG("Strong")
}

enum class TileShapeStyle(val label: String) {
    PILL("Pill"),
    CIRCLE("Circle"),
    SQUARE("Rounded")
}

enum class WidgetBgStyle(val label: String) {
    SOLID("Solid"),
    OUTLINE("Outline"),
    TRANSPARENT("Clear")
}

enum class DotShapeStyle(val label: String) {
    CIRCLE("Circle"),
    SQUARE("Square")
}

enum class ClockVisualStyle(val label: String) {
    DIGITAL_DOT("Dot"),
    GOOEY("Gooey"),
    MICROGRAPHICS("Micro"),
    ANALOG_DOT("Analog"),
    CALM_RADIAL("Calm"),
    OUTLINE_RING("Outline"),
    MINIMAL("Minimal")
}

enum class BatteryVisualStyle(val label: String) {
    PERCENT("Percent"),
    DOT_BAR("Dot Bar"),
    RING("Ring")
}

enum class CalendarVisualStyle(val label: String) {
    MONTH("Month"),
    UPCOMING("Events")
}

enum class MusicVisualStyle(val label: String) {
    COMPACT("Compact"),
    FULL("Full")
}

@Immutable
data class GestureBinding(
    val action: GestureAction,
    val appKey: String? = null
)

@Immutable
data class ThemePreset(
    val id: String,
    val name: String,
    val surfaceStyle: SurfaceStyle,
    val accentHex: Long,
    val cornerRadiusDp: Int,
    val outlineThicknessDp: Float,
    val fontChoice: FontChoice = FontChoice.MONO,
    val monochromeIcons: Boolean = true,
    val isBuiltIn: Boolean = false
)

val BUILT_IN_THEME_PRESETS = listOf(
    ThemePreset("classic", "Classic Nothing", SurfaceStyle.PURE_BLACK, 0xFFD71921, 26, 1.0f, FontChoice.DOT_MATRIX, true, true),
    ThemePreset("pure_mono", "Pure Mono", SurfaceStyle.PURE_BLACK, 0xFFFFFFFF, 22, 1.0f, FontChoice.MONO, true, true),
    ThemePreset("red_alert", "Red Alert", SurfaceStyle.DARK_GRAY, 0xFFFF2424, 18, 1.5f, FontChoice.DOT_MATRIX, true, true),
    ThemePreset("paper", "Paper", SurfaceStyle.WHITE, 0xFFD71921, 28, 1.0f, FontChoice.SANS, true, true)
)

@Immutable
data class WidgetStyleConfig(
    val locked: Boolean = false,
    val fgColorHex: Long? = null, // null = theme onSurface
    val accentColorHex: Long? = null, // null = theme accent
    val fontChoice: FontChoice = FontChoice.DOT_MATRIX,
    val fontScale: FontScaleChoice = FontScaleChoice.NORMAL,
    val bgStyle: WidgetBgStyle = WidgetBgStyle.TRANSPARENT,
    val bgOpacity: Float = 0.0f, // 0f transparent, 1f solid
    val cornerRadiusDp: Int = 26,
    val outlineThicknessDp: Float = 1.0f,
    val dotSizeDp: Float = 5.5f,
    val dotSpacingDp: Float = 1.8f,
    val dotShape: DotShapeStyle = DotShapeStyle.CIRCLE,
    // Clock options
    val clockUse24h: Boolean = true,
    val clockShowSeconds: Boolean = false,
    val clockShowDate: Boolean = true,
    val clockShowWeekday: Boolean = true,
    val clockShowAmPm: Boolean = false,
    val clockStyle: ClockVisualStyle = ClockVisualStyle.DIGITAL_DOT,
    val clockDualZone: String = "", // e.g. "UTC", "America/New_York", "Europe/London"
    // Weather options
    val weatherUseFahrenheit: Boolean = false,
    val weatherAutoLocation: Boolean = false,
    val weatherRefreshMins: Int = 30,
    val weatherShowFeelsLike: Boolean = true,
    val weatherShowHumidity: Boolean = true,
    val weatherShowWind: Boolean = true,
    val weatherShowForecast: Boolean = true,
    // Battery options
    val batteryStyle: BatteryVisualStyle = BatteryVisualStyle.DOT_BAR,
    val batteryShowEstimate: Boolean = true,
    val batteryShowBluetooth: Boolean = true,
    // Calendar options
    val calendarStyle: CalendarVisualStyle = CalendarVisualStyle.MONTH,
    val calendarStartMonday: Boolean = true,
    val calendarFilter: String = "ALL", // "ALL" | "WORK" | "PERSONAL"
    // To-Do options
    val todoStrikethrough: Boolean = true,
    val todoShowCountBadge: Boolean = true,
    // Notes options
    val noteIndex: Int = 0,
    val noteTextColorHex: Long? = null,
    // Music options
    val musicStyle: MusicVisualStyle = MusicVisualStyle.COMPACT,
    // Countdown options
    val countdownTitle: String = "Launch Day",
    val countdownTargetMillis: Long = System.currentTimeMillis() + 14L * 86_400_000L,
    // Contacts options
    val quickContactsCsv: String = ""
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("locked", locked)
        fgColorHex?.let { put("fgColorHex", it) }
        accentColorHex?.let { put("accentColorHex", it) }
        put("fontChoice", fontChoice.name)
        put("fontScale", fontScale.name)
        put("bgStyle", bgStyle.name)
        put("bgOpacity", bgOpacity.toDouble())
        put("cornerRadiusDp", cornerRadiusDp)
        put("outlineThicknessDp", outlineThicknessDp.toDouble())
        put("dotSizeDp", dotSizeDp.toDouble())
        put("dotSpacingDp", dotSpacingDp.toDouble())
        put("dotShape", dotShape.name)
        put("clockUse24h", clockUse24h)
        put("clockShowSeconds", clockShowSeconds)
        put("clockShowDate", clockShowDate)
        put("clockShowWeekday", clockShowWeekday)
        put("clockShowAmPm", clockShowAmPm)
        put("clockStyle", clockStyle.name)
        put("clockDualZone", clockDualZone)
        put("weatherUseFahrenheit", weatherUseFahrenheit)
        put("weatherAutoLocation", weatherAutoLocation)
        put("weatherRefreshMins", weatherRefreshMins)
        put("weatherShowFeelsLike", weatherShowFeelsLike)
        put("weatherShowHumidity", weatherShowHumidity)
        put("weatherShowWind", weatherShowWind)
        put("weatherShowForecast", weatherShowForecast)
        put("batteryStyle", batteryStyle.name)
        put("batteryShowEstimate", batteryShowEstimate)
        put("batteryShowBluetooth", batteryShowBluetooth)
        put("calendarStyle", calendarStyle.name)
        put("calendarStartMonday", calendarStartMonday)
        put("calendarFilter", calendarFilter)
        put("todoStrikethrough", todoStrikethrough)
        put("todoShowCountBadge", todoShowCountBadge)
        put("noteIndex", noteIndex)
        noteTextColorHex?.let { put("noteTextColorHex", it) }
        put("musicStyle", musicStyle.name)
        put("countdownTitle", countdownTitle)
        put("countdownTargetMillis", countdownTargetMillis)
        put("quickContactsCsv", quickContactsCsv)
    }

    companion object {
        fun fromJson(o: JSONObject): WidgetStyleConfig = WidgetStyleConfig(
            locked = o.optBoolean("locked", false),
            fgColorHex = if (o.has("fgColorHex") && !o.isNull("fgColorHex")) runCatching { o.getLong("fgColorHex") }.getOrNull() else null,
            accentColorHex = if (o.has("accentColorHex") && !o.isNull("accentColorHex")) runCatching { o.getLong("accentColorHex") }.getOrNull() else null,
            fontChoice = runCatching { FontChoice.valueOf(o.optString("fontChoice")) }.getOrDefault(FontChoice.DOT_MATRIX),
            fontScale = runCatching { FontScaleChoice.valueOf(o.optString("fontScale")) }.getOrDefault(FontScaleChoice.NORMAL),
            bgStyle = runCatching { WidgetBgStyle.valueOf(o.optString("bgStyle")) }.getOrDefault(WidgetBgStyle.TRANSPARENT),
            bgOpacity = o.optDouble("bgOpacity", 0.0).toFloat().coerceIn(0f, 1f),
            cornerRadiusDp = o.optInt("cornerRadiusDp", 26).coerceIn(4, 40),
            outlineThicknessDp = o.optDouble("outlineThicknessDp", 1.0).toFloat().coerceIn(0f, 3.5f),
            dotSizeDp = o.optDouble("dotSizeDp", 5.5).toFloat().coerceIn(2f, 10f),
            dotSpacingDp = o.optDouble("dotSpacingDp", 1.8).toFloat().coerceIn(0.6f, 4.5f),
            dotShape = runCatching { DotShapeStyle.valueOf(o.optString("dotShape")) }.getOrDefault(DotShapeStyle.CIRCLE),
            clockUse24h = o.optBoolean("clockUse24h", true),
            clockShowSeconds = o.optBoolean("clockShowSeconds", false),
            clockShowDate = o.optBoolean("clockShowDate", true),
            clockShowWeekday = o.optBoolean("clockShowWeekday", true),
            clockShowAmPm = o.optBoolean("clockShowAmPm", false),
            clockStyle = runCatching { ClockVisualStyle.valueOf(o.optString("clockStyle")) }.getOrDefault(ClockVisualStyle.DIGITAL_DOT),
            clockDualZone = o.optString("clockDualZone", ""),
            weatherUseFahrenheit = o.optBoolean("weatherUseFahrenheit", false),
            weatherAutoLocation = o.optBoolean("weatherAutoLocation", false),
            weatherRefreshMins = o.optInt("weatherRefreshMins", 30).coerceIn(10, 240),
            weatherShowFeelsLike = o.optBoolean("weatherShowFeelsLike", true),
            weatherShowHumidity = o.optBoolean("weatherShowHumidity", true),
            weatherShowWind = o.optBoolean("weatherShowWind", true),
            weatherShowForecast = o.optBoolean("weatherShowForecast", true),
            batteryStyle = runCatching { BatteryVisualStyle.valueOf(o.optString("batteryStyle")) }.getOrDefault(BatteryVisualStyle.DOT_BAR),
            batteryShowEstimate = o.optBoolean("batteryShowEstimate", true),
            batteryShowBluetooth = o.optBoolean("batteryShowBluetooth", true),
            calendarStyle = runCatching { CalendarVisualStyle.valueOf(o.optString("calendarStyle")) }.getOrDefault(CalendarVisualStyle.MONTH),
            calendarStartMonday = o.optBoolean("calendarStartMonday", true),
            calendarFilter = o.optString("calendarFilter", "ALL"),
            todoStrikethrough = o.optBoolean("todoStrikethrough", true),
            todoShowCountBadge = o.optBoolean("todoShowCountBadge", true),
            noteIndex = o.optInt("noteIndex", 0).coerceIn(0, 5),
            noteTextColorHex = if (o.has("noteTextColorHex") && !o.isNull("noteTextColorHex")) runCatching { o.getLong("noteTextColorHex") }.getOrNull() else null,
            musicStyle = runCatching { MusicVisualStyle.valueOf(o.optString("musicStyle")) }.getOrDefault(MusicVisualStyle.COMPACT),
            countdownTitle = o.optString("countdownTitle", "Launch Day"),
            countdownTargetMillis = o.optLong("countdownTargetMillis", System.currentTimeMillis() + 14L * 86_400_000L),
            quickContactsCsv = o.optString("quickContactsCsv", "")
        )
    }
}

@Immutable
data class WidgetPreset(
    val id: String,
    val name: String,
    val config: WidgetStyleConfig
)

@Immutable
data class ForecastDay(
    val dayLabel: String,
    val code: Int,
    val highC: Int,
    val lowC: Int
)

@Immutable
data class LayoutProfile(
    val name: String, // e.g., "Work", "Night", "Minimal"
    val settingsJson: String,
    val savedAt: Long
)

fun serializeWidgetConfigs(map: Map<Long, WidgetStyleConfig>): String {
    val root = JSONObject()
    map.forEach { (id, cfg) -> root.put(id.toString(), cfg.toJson()) }
    return root.toString()
}

fun deserializeWidgetConfigs(raw: String): Map<Long, WidgetStyleConfig> = runCatching {
    if (raw.isBlank()) return emptyMap()
    val root = JSONObject(raw)
    buildMap {
        root.keys().forEach { k ->
            val id = k.toLongOrNull() ?: return@forEach
            val obj = root.optJSONObject(k) ?: return@forEach
            put(id, WidgetStyleConfig.fromJson(obj))
        }
    }
}.getOrDefault(emptyMap())

fun serializeWidgetPresets(list: List<WidgetPreset>): String = JSONArray().apply {
    list.forEach { p ->
        put(JSONObject().apply {
            put("id", p.id)
            put("name", p.name)
            put("config", p.config.toJson())
        })
    }
}.toString()

fun deserializeWidgetPresets(raw: String): List<WidgetPreset> = runCatching {
    if (raw.isBlank()) return emptyList()
    val arr = JSONArray(raw)
    buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
            val name = o.optString("name", "Preset")
            val cfgObj = o.optJSONObject("config") ?: continue
            add(WidgetPreset(id, name, WidgetStyleConfig.fromJson(cfgObj)))
        }
    }
}.getOrDefault(emptyList())

fun serializeThemePresets(list: List<ThemePreset>): String = JSONArray().apply {
    list.forEach { p ->
        put(JSONObject().apply {
            put("id", p.id)
            put("name", p.name)
            put("surfaceStyle", p.surfaceStyle.name)
            put("accentHex", p.accentHex)
            put("cornerRadiusDp", p.cornerRadiusDp)
            put("outlineThicknessDp", p.outlineThicknessDp.toDouble())
            put("fontChoice", p.fontChoice.name)
            put("monochromeIcons", p.monochromeIcons)
        })
    }
}.toString()

fun deserializeThemePresets(raw: String): List<ThemePreset> = runCatching {
    if (raw.isBlank()) return emptyList()
    val arr = JSONArray(raw)
    buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").takeIf { it.isNotBlank() } ?: continue
            val name = o.optString("name", "Theme")
            add(
                ThemePreset(
                    id = id,
                    name = name,
                    surfaceStyle = runCatching { SurfaceStyle.valueOf(o.optString("surfaceStyle")) }.getOrDefault(SurfaceStyle.PURE_BLACK),
                    accentHex = o.optLong("accentHex", 0xFFD71921),
                    cornerRadiusDp = o.optInt("cornerRadiusDp", 26),
                    outlineThicknessDp = o.optDouble("outlineThicknessDp", 1.0).toFloat(),
                    fontChoice = runCatching { FontChoice.valueOf(o.optString("fontChoice")) }.getOrDefault(FontChoice.MONO),
                    monochromeIcons = o.optBoolean("monochromeIcons", true),
                    isBuiltIn = false
                )
            )
        }
    }
}.getOrDefault(emptyList())

fun serializeGestureMap(map: Map<GestureType, GestureBinding>): String = JSONObject().apply {
    map.forEach { (g, b) ->
        put(g.name, JSONObject().apply {
            put("action", b.action.name)
            b.appKey?.let { put("appKey", it) }
        })
    }
}.toString()

fun deserializeGestureMap(raw: String): Map<GestureType, GestureBinding> = runCatching {
    val defaults = defaultGestureMap()
    if (raw.isBlank()) return defaults
    val o = JSONObject(raw)
    buildMap {
        GestureType.entries.forEach { g ->
            val fallback = defaults[g] ?: GestureBinding(GestureAction.NOTHING)
            val obj = o.optJSONObject(g.name)
            if (obj != null) {
                val action = runCatching { GestureAction.valueOf(obj.optString("action")) }
                    .getOrDefault(fallback.action)
                val appKey = if (obj.has("appKey") && !obj.isNull("appKey")) obj.optString("appKey").takeIf { it.isNotBlank() } else null
                put(g, GestureBinding(action, appKey))
            } else {
                put(g, fallback)
            }
        }
    }
}.getOrDefault(defaultGestureMap())

fun defaultGestureMap(): Map<GestureType, GestureBinding> = mapOf(
    GestureType.SWIPE_UP to GestureBinding(GestureAction.DRAWER),
    GestureType.SWIPE_DOWN to GestureBinding(GestureAction.CONTROL_PANEL),
    GestureType.SWIPE_LEFT to GestureBinding(GestureAction.NOTHING),
    GestureType.SWIPE_RIGHT to GestureBinding(GestureAction.NOTHING),
    GestureType.DOUBLE_TAP to GestureBinding(GestureAction.LOCK_SCREEN),
    GestureType.LONG_PRESS to GestureBinding(GestureAction.EDIT_MODE),
    GestureType.PINCH_IN to GestureBinding(GestureAction.EDIT_MODE),
    GestureType.PINCH_OUT to GestureBinding(GestureAction.DRAWER)
)

fun serializeStringList(list: List<String>): String = JSONArray(list).toString()
fun deserializeStringList(raw: String): List<String> = runCatching {
    if (raw.isBlank()) return emptyList()
    val arr = JSONArray(raw)
    List(arr.length()) { arr.optString(it, "") }
}.getOrDefault(emptyList())
