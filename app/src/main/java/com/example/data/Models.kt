package com.example.data

import android.graphics.Bitmap
import android.os.UserHandle
import androidx.compose.runtime.Immutable

enum class ThemeMode { DARK, LIGHT, SYSTEM }
enum class SwipeDownAction { CONTROL_PANEL, NOTIFICATION_SHADE }
enum class DrawerLayout { GRID, LIST }
enum class DrawerSort { NAME, USAGE, INSTALL_DATE }

enum class BuiltInWidgetType(val label: String, val defaultColSpan: Int, val defaultRowSpan: Int) {
    CLOCK("Dot Clock", 4, 2),
    DATE("Date", 2, 1),
    WEATHER("Weather", 2, 1),
    BATTERY("Battery", 2, 1),
    CALENDAR("Calendar", 4, 2),
    TODO("To-Do", 4, 2),
    NOTES("Notes", 2, 2),
    STOPWATCH("Stopwatch", 2, 1),
    MUSIC("Media", 4, 1),
    COUNTDOWN("Countdown", 2, 1),
    QUOTE("Quote", 4, 1),
    STEPS("Steps", 2, 1),
    SYSTEM("Storage/RAM", 2, 1),
    CONTACTS("Contacts", 4, 1)
}

enum class ControlTileType(
    val label: String,
    val defaultWide: Boolean,
    val defaultSize: PanelTileSize = PanelTileSize.SMALL,
    val allowedSizes: List<PanelTileSize> = listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)
) {
    WIFI("Wi-Fi", true, PanelTileSize.WIDE, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    BLUETOOTH("Bluetooth", true, PanelTileSize.WIDE, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    BRIGHTNESS("Brightness", true, PanelTileSize.LARGE, listOf(PanelTileSize.WIDE, PanelTileSize.TALL, PanelTileSize.LARGE)),
    VOLUME("Volume", true, PanelTileSize.TALL, listOf(PanelTileSize.WIDE, PanelTileSize.TALL, PanelTileSize.LARGE)),
    MEDIA("Media", true, PanelTileSize.LARGE, listOf(PanelTileSize.WIDE, PanelTileSize.LARGE)),
    TORCH("Torch", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE, PanelTileSize.LARGE)),
    DND("DND", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    ROTATION("Rotate", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    BATTERY_SAVER("Saver", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    AIRPLANE("Airplane", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    MOBILE_DATA("Data", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    SOUND("Sound", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    LOCATION("Location", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    DARK_MODE("Theme", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    AOD("AOD", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    WALLPAPER("Walls", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
    SETTINGS("Settings", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE))
}

enum class PanelTileSize(val label: String, val colSpan: Int, val rowSpan: Int) {
    SMALL("Small 1×1", 1, 1),
    WIDE("Wide 2×1", 2, 1),
    TALL("Tall 1×2", 1, 2),
    LARGE("Large 2×2", 2, 2)
}

@Immutable
data class NotificationEntry(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val isClearable: Boolean
)

enum class WallpaperStyle(val label: String) {
    DOT_GRID("Dot Grid"),
    DOT_CLOCK("Dot Clock"),
    HALFTONE("Halftone"),
    PHOTO_HALFTONE("Photo")
}

enum class WallpaperPalette(val label: String, val bgHex: Int, val fgHex: Int, val accentHex: Int) {
    BLACK("Black", 0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFFD71921.toInt()),
    WHITE("White", 0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFFD71921.toInt()),
    RED("Red", 0xFFD71921.toInt(), 0xFFFFFFFF.toInt(), 0xFF000000.toInt())
}

@Immutable
data class AppInfo(
    val key: String, // packageName|userSerial
    val packageName: String,
    val activityName: String,
    val label: String,
    val userHandle: UserHandle?,
    val userSerial: Long,
    val isWorkProfile: Boolean,
    val icon: Bitmap?,
    val usageTimeMs: Long = 0L,
    val installTimeMs: Long = 0L
) {
    val indexLetter: String
        get() {
            val first = label.trim().firstOrNull()?.uppercaseChar() ?: '#'
            return if (first in 'A'..'Z') first.toString() else "#"
        }
}

@Immutable
data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val label: String,
    val userHandle: UserHandle?
)

@Immutable
data class ContactResult(
    val id: Long,
    val displayName: String,
    val phoneNumber: String
)

@Immutable
data class LauncherSettings(
    // Theme
    val themeMode: ThemeMode = ThemeMode.DARK,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.PURE_BLACK,
    val accentColorHex: Long = 0xFFD71921,
    val cornerRadiusDp: Int = 26,
    val outlineThicknessDp: Float = 1.0f,
    // Icons & labels
    val iconSizeDp: Int = 54,
    val iconShape: IconShapeStyle = IconShapeStyle.CIRCLE,
    val monochromeIcons: Boolean = true,
    val showLabelsOnHome: Boolean = true,
    val labelSizeSp: Int = 11,
    val labelFont: FontChoice = FontChoice.SANS,
    val showNotificationDots: Boolean = true,
    val notificationBadgeStyle: DotBadgeStyle = DotBadgeStyle.NUMBER,
    val notificationBadgeColorHex: Long? = null, // null = accent
    // Fonts
    val clockFont: FontChoice = FontChoice.DOT_MATRIX,
    val widgetFont: FontChoice = FontChoice.DOT_MATRIX,
    val fontScale: FontScaleChoice = FontScaleChoice.NORMAL,
    // Home Screen
    val gridColumns: Int = 4,
    val gridRows: Int = 6,
    val pageCount: Int = 2,
    val dockAppCount: Int = 4,
    val dockStyle: DockStyle = DockStyle.FLOATING,
    val pageIndicatorStyle: PageIndicatorStyle = PageIndicatorStyle.DOTS,
    val pageTransitionStyle: PageTransitionStyle = PageTransitionStyle.SLIDE,
    val lockLayout: Boolean = false,
    val hideStatusBar: Boolean = false,
    val hideNavBar: Boolean = false,
    // Drawer
    val drawerLayout: DrawerLayout = DrawerLayout.GRID,
    val drawerColumns: Int = 4,
    val drawerRailSide: DrawerRailSide = DrawerRailSide.RIGHT,
    val drawerBackgroundStyle: DrawerBackgroundStyle = DrawerBackgroundStyle.SOLID,
    val drawerSort: DrawerSort = DrawerSort.NAME,
    val searchBarPosition: SearchBarPosition = SearchBarPosition.TOP,
    // Gestures
    val swipeDownAction: SwipeDownAction = SwipeDownAction.CONTROL_PANEL,
    val doubleTapToLock: Boolean = true,
    val gestureSensitivity: Float = 0.5f,
    val gestureMapJson: String = serializeGestureMap(defaultGestureMap()),
    // Control Panel
    val panelTileShape: TileShapeStyle = TileShapeStyle.PILL,
    val panelTileScale: Float = 1.0f,
    val panelColumns: Int = 4,
    val panelShowMediaCard: Boolean = true,
    val panelActiveUseAccent: Boolean = false,
    val panelTileCornerDp: Int = 26,
    val panelTileSpacingDp: Int = 10,
    val panelLayoutJson: String = "",
    val hapticFeedback: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.LIGHT,
    // Animations
    val animationSpeed: Float = 1.0f,
    val animationBounciness: Float = 0.5f,
    val reduceMotion: Boolean = false,
    // Wallpaper defaults
    val wallDotSpacing: Int = 24,
    val wallDotSize: Float = 2.5f,
    val wallHalftoneStrength: Float = 0.5f,
    // Privacy & meta
    val hiddenAppsLocked: Boolean = false,
    val onboardingDone: Boolean = false,
    // Weather defaults
    val weatherCity: String = "Bengaluru",
    val weatherLat: Double = 12.9716,
    val weatherLon: Double = 77.5946,
    val weatherUseFahrenheit: Boolean = false,
    val weatherAutoLocation: Boolean = false,
    // Widget defaults JSON
    val globalWidgetStyleJson: String = ""
)

@Immutable
data class WeatherState(
    val city: String = "Bengaluru",
    val tempC: Int? = null,
    val feelsLikeC: Int? = null,
    val humidityPct: Int? = null,
    val windKph: Int? = null,
    val conditionCode: Int = 0,
    val conditionLabel: String = "Offline",
    val highC: Int? = null,
    val lowC: Int? = null,
    val forecast: List<ForecastDay> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null
)

@Immutable
data class MediaTrackState(
    val title: String = "Nothing playing",
    val artist: String = "Open a media app",
    val isPlaying: Boolean = false,
    val packageName: String? = null,
    val hasActiveSession: Boolean = false
)

enum class ActiveOverlay {
    NONE,
    DRAWER,
    CONTROL_PANEL,
    SETTINGS,
    CUSTOMIZATION,
    PERMISSIONS,
    WALLPAPER,
    AOD,
    WIDGET_PICKER,
    HIDDEN_MANAGE
}

enum class PermissionKind(val title: String, val description: String, val isRuntime: Boolean) {
    DEFAULT_HOME(
        "Default Home",
        "Set Launch as your primary home screen so the Home button returns here.",
        false
    ),
    ACCESSIBILITY(
        "Accessibility",
        "Powers double-tap to lock screen and swipe down to expand the system notification shade. Does not read screen content.",
        false
    ),
    NOTIFICATION_ACCESS(
        "Notifications & Media",
        "Enables live notification dots, unread counts on icons, and the Control Panel media card.",
        false
    ),
    WRITE_SETTINGS(
        "Modify System Settings",
        "Lets the Control Panel sliders adjust screen brightness and rotation lock directly.",
        false
    ),
    DND_POLICY(
        "Do Not Disturb",
        "Allows the Control Panel DND tile to toggle system Do Not Disturb mode.",
        false
    ),
    USAGE_ACCESS(
        "Usage Access",
        "Sorts the app drawer by your most-used apps. All usage stays strictly on your device.",
        false
    ),
    CONTACTS(
        "Contacts",
        "Optional permission so the app drawer search bar can also find people by name.",
        true
    ),
    LOCATION(
        "Approximate Location",
        "Optional permission for automatic Open-Meteo local weather. You can also enter a city manually.",
        true
    )
}

@Immutable
data class PermissionStatus(
    val kind: PermissionKind,
    val granted: Boolean
)
