package com.example.data

import android.graphics.Bitmap
import android.os.UserHandle
import androidx.compose.runtime.Immutable

enum class ThemeMode { DARK, LIGHT, SYSTEM }
enum class SwipeDownAction { CONTROL_PANEL, NOTIFICATION_SHADE, NOTHING }
enum class DrawerLayout { GRID, LIST }
enum class DrawerSort { NAME, USAGE, INSTALL_DATE }
enum class EdgeStripWidth(val label: String) { FULL("Full"), LEFT_HALF("Left"), RIGHT_HALF("Right"), CENTER("Center") }
enum class SurfaceMaterialStyle(val label: String) { STANDARD("Standard"), BLUR("Blur"), LIQUID_GLASS("Liquid Glass") }
enum class GlowMode(val label: String) { OFF("Off"), SOFT("Soft"), STRONG("Strong") }
enum class CornerShapeMode(val label: String) { ROUND("Round"), SQUIRCLE("Squircle"), SQUARE("Square") }
enum class DockMode(val label: String) { APPS_ONLY("Apps"), APPS_SEARCH("Apps+Search"), APPS_MUSIC("Apps+Music") }

enum class BuiltInWidgetType(val label: String, val defaultColSpan: Int, val defaultRowSpan: Int) {
    TEXT_STATUS("Status", 4, 2),
    CLOCK("Dot Clock", 2, 2),
    ANALOG_CLOCK("Analog", 2, 2),
    CALM_CLOCK("Calm", 2, 2),
    OUTLINE_CLOCK("Outline", 2, 2),
    DATE("Date", 2, 2),
    WEATHER("Weather", 2, 1),
    BATTERY("Battery", 2, 1),
    CALENDAR("Calendar", 4, 2),
    TODO("To-Do", 4, 2),
    NOTES("Notes", 2, 2),
    STOPWATCH("Stopwatch", 2, 1),
    RECORD_PILL("Record", 2, 1),
    TORCH_BUTTON("Torch", 1, 1),
    MUSIC("Media", 4, 1),
    COUNTDOWN("Timer", 2, 1),
    AWAY_TIME("Away Time", 2, 1),
    CAPTURE("Capture", 4, 2),
    QUOTE("Quote", 4, 1),
    STEPS("Steps", 2, 1),
    SYSTEM("Storage/RAM", 2, 1),
    CONTACTS("Contacts", 4, 1),
    TYPOGRAPHIC_CLOCK("Word Clock", 4, 2),
    PHOTOS("Photos", 4, 2),
    GAME_2048("2048", 4, 3),
    GAME_REACTION("Reaction", 2, 2),
    GAME_TICTACTOE("Tic-Tac-Toe", 2, 2)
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
    HOTSPOT("Hotspot", false, PanelTileSize.SMALL, listOf(PanelTileSize.SMALL, PanelTileSize.WIDE)),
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
data class NotificationActionItem(
    val index: Int,
    val title: String,
    val hasRemoteInput: Boolean = false
)

@Immutable
data class NotificationEntry(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val isClearable: Boolean,
    val actions: List<NotificationActionItem> = emptyList()
)

enum class WallpaperStyle(val label: String) {
    PASTEL_GRAIN("Pastel"),
    GLOSSY_SWIRL("Swirl"),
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
    val key: String, // packageName|activityName|userSerial
    val packageName: String,
    val activityName: String,
    val label: String,
    val userHandle: UserHandle?,
    val userSerial: Long,
    val isWorkProfile: Boolean,
    val icon: Bitmap?,
    val monochromeGlyph: Bitmap? = null,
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
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val surfaceStyle: SurfaceStyle = SurfaceStyle.AUTO,
    val accentColorHex: Long = 0xFFD71921,
    val wallpaperColorsEnabled: Boolean = true,
    val cornerRadiusDp: Int = 24,
    val outlineThicknessDp: Float = 1.0f,
    // Icons & labels
    val iconSizeDp: Int = 58,
    val iconScale: Float = 1.0f,
    val iconPaddingDp: Int = 0,
    val iconBorderEnabled: Boolean = true,
    val iconContrast: Float = 1.25f,
    val iconShape: IconShapeStyle = IconShapeStyle.CIRCLE,
    val iconStyleMode: IconStyleMode = IconStyleMode.TINTED,
    val monochromeIcons: Boolean = true,
    val iconTintEnabled: Boolean = true,
    val iconTintColorHex: Long = 0xFFF1F1EC,
    val iconTintStrength: Float = 0.72f,
    val selectedIconPackPackage: String? = null,
    val showLabelsOnHome: Boolean = false,
    val labelSizeSp: Int = 11,
    val labelFont: FontChoice = FontChoice.SANS,
    val showNotificationDots: Boolean = true,
    val notificationBadgeStyle: DotBadgeStyle = DotBadgeStyle.DOT,
    val notificationBadgeColorHex: Long? = 0xFFA8A878, // sage-olive default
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
    val showPullHandle: Boolean = true,
    val showGesturePill: Boolean = true,
    val showHomeSearchPill: Boolean = true,
    val showTopStatusLine: Boolean = true,
    val statusShowAlarm: Boolean = true,
    val statusShowRinger: Boolean = true,
    val statusShowDnd: Boolean = true,
    val statusShowWifi: Boolean = true,
    val statusShowMobile: Boolean = true,
    val statusShowBluetooth: Boolean = true,
    val statusShowAirplane: Boolean = true,
    val statusShowLocation: Boolean = true,
    val statusShowHotspot: Boolean = true,
    val statusShowVpn: Boolean = true,
    val statusShowRotationLock: Boolean = true,
    val statusShowBatterySaver: Boolean = true,
    val statusShowBattery: Boolean = true,
    val textStatusShowDate: Boolean = true,
    val textStatusShowWeather: Boolean = true,
    val textStatusShowEvent: Boolean = true,
    val textStatusShowCountdown: Boolean = true,
    val homeBgOpacity: Float = 0.0f,
    val dotGridOpacity: Float = 0.28f,
    val dotGridSpacingDp: Int = 18,
    // Drawer
    val drawerLayout: DrawerLayout = DrawerLayout.GRID,
    val drawerColumns: Int = 4,
    val drawerRailSide: DrawerRailSide = DrawerRailSide.RIGHT,
    val drawerBackgroundStyle: DrawerBackgroundStyle = DrawerBackgroundStyle.BLUR,
    val drawerSort: DrawerSort = DrawerSort.NAME,
    val searchBarPosition: SearchBarPosition = SearchBarPosition.BOTTOM,
    // Gestures
    val swipeDownAction: SwipeDownAction = SwipeDownAction.CONTROL_PANEL,
    val doubleTapToLock: Boolean = true,
    val doubleTapControlPanel: Boolean = false,
    val twoFingerSwipeDownPanel: Boolean = true,
    val controlPanelHintDismissed: Boolean = false,
    val debugGestureToasts: Boolean = false,
    val developerSectionUnlocked: Boolean = false,
    val gestureSensitivity: Float = 0.5f,
    val gestureMapJson: String = serializeGestureMap(defaultGestureMap()),
    val dynamicIslandJson: String = "",
    // Control Panel
    val panelTileShape: TileShapeStyle = TileShapeStyle.PILL,
    val panelTileScale: Float = 1.0f,
    val panelColumns: Int = 4,
    val panelSplitMode: Boolean = false,
    val panelShowMediaCard: Boolean = true,
    val panelActiveUseAccent: Boolean = true,
    val panelTileCornerDp: Int = 24,
    val panelTileSpacingDp: Int = 12,
    val panelLayoutJson: String = "",
    val directTogglesEnabled: Boolean = false,
    // Control Panel over apps overlay
    val overlayPanelEnabled: Boolean = false,
    val overlayEdgeStripEnabled: Boolean = true,
    val overlayEdgeStripWidth: EdgeStripWidth = EdgeStripWidth.FULL,
    val overlayEdgeStripHeightDp: Int = 24,
    val overlayEdgeStripOffsetYDp: Int = 0,
    val overlayEdgeStripSensitivity: Float = 0.5f,
    val overlayEdgeStripDoubleTap: Boolean = false,
    val overlayEdgeStripTwoFingerSwipe: Boolean = false,
    val overlayFloatingHandleEnabled: Boolean = false,
    val overlayFloatingHandleAutoHide: Boolean = true,
    val overlayFloatingHandleOffsetXDp: Int = 0,
    val overlayFloatingHandleOffsetYDp: Int = 8,
    val overlayHideInFullscreen: Boolean = true,
    val overlayHideWhenKeyboardOpen: Boolean = true,
    val overlayPillTriggerEnabled: Boolean = true,
    val overlayHapticOnOpen: Boolean = true,
    // Built-in Accessibility navigation gestures
    val navGesturesEnabled: Boolean = false,
    val navGestureLeftBack: Boolean = true,
    val navGestureRightBack: Boolean = true,
    val navGestureBottomHome: Boolean = true,
    val navGestureBottomRecents: Boolean = true,
    val navGestureSideWidthDp: Int = 22,
    val navGestureBottomHeightDp: Int = 22,
    val navGestureSensitivity: Float = 0.5f,
    val navGestureHideInLandscape: Boolean = true,
    val navGestureHideWhenKeyboardOpen: Boolean = true,
    val hapticFeedback: Boolean = true,
    val hapticStrength: HapticStrength = HapticStrength.LIGHT,
    // Animations & Performance
    val animationSpeed: Float = 1.0f,
    val animationBounciness: Float = 0.5f,
    val reduceMotion: Boolean = false,
    val performanceMode: Boolean = false,
    val showFrameTimeOverlay: Boolean = false,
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
    // Widget defaults
    val widgetDefaultBgStyle: WidgetBgStyle = WidgetBgStyle.TRANSPARENT,
    val widgetTransparency: Float = 0.62f, // frosted glass default translucency
    val globalWidgetStyleJson: String = "",
    // Home Screen extras (all off by default)
    val scrollableWidgetsEnabled: Boolean = false,
    val overlappingWidgetsEnabled: Boolean = false,
    val stackWidgetsEnabled: Boolean = false,
    val stackAutoRotateEnabled: Boolean = false,
    val stackVerticalSwipeEnabled: Boolean = false,
    val folderStyle: FolderStyle = FolderStyle.GRID,
    val homeLabelColorHex: Long? = null,
    val homeLabelOutlineEnabled: Boolean = false,
    val homeLabelMaxLines: Int = 1,
    val infinitePageScrollEnabled: Boolean = false,
    val wallpaperParallaxEnabled: Boolean = false,
    val layoutLockPinHash: String? = null,
    val iconSwipeGesturesEnabled: Boolean = false,
    val dynamicCalendarIconEnabled: Boolean = false,
    val dynamicClockIconEnabled: Boolean = false,
    // Drawer extras (all off by default)
    val drawerCategoriesEnabled: Boolean = false,
    val drawerRecentRowEnabled: Boolean = false,
    val drawerSuggestedRowEnabled: Boolean = false,
    val drawerRecentlyInstalledEnabled: Boolean = false,
    val drawerFavoritesRowEnabled: Boolean = false,
    val drawerPagingMode: DrawerPagingMode = DrawerPagingMode.VERTICAL,
    val drawerBlurOnOpenEnabled: Boolean = false,
    val drawerShowClearRecentsButton: Boolean = false,
    val workPrivateBadgeTabEnabled: Boolean = false,
    // Gestures & Search extras (all off by default)
    val dockSwipeActionsEnabled: Boolean = false,
    val dockDoubleTapAction: GestureAction = GestureAction.NOTHING,
    val volumeKeyShortcutsEnabled: Boolean = false,
    val shakeShortcutEnabled: Boolean = false,
    val voiceSearchEnabled: Boolean = false,
    val clipboardSuggestionsEnabled: Boolean = false,
    val recentSearchesEnabled: Boolean = false,
    val searchShortcutsEnabled: Boolean = false,
    // Feed page (off by default)
    val feedPageEnabled: Boolean = false,
    val feedCalendarEnabled: Boolean = false,
    // Smart features (all off by default)
    val wellbeingSummaryEnabled: Boolean = false,
    val appTimersEnabled: Boolean = false,
    val focusModeEnabled: Boolean = false,
    val autoThemeSchedule: AutoThemeSchedule = AutoThemeSchedule.OFF,
    val autoThemeDarkStartHour: Int = 20,
    val autoThemeLightStartHour: Int = 7,
    val nightDockTintEnabled: Boolean = false,
    val contextualSuggestionsEnabled: Boolean = false,
    val batteryAwareModeEnabled: Boolean = false,
    val batteryAwareThresholdPct: Int = 20,
    // Customization & Backup extras (all off by default)
    val customFontPath: String? = null,
    val customFontWeight: Int = 400,
    val globalFontScaleMultiplier: Float = 1.0f,
    val customSurfaceHex: Long? = null,
    val customTextHex: Long? = null,
    val materialYouEnabled: Boolean = false,
    val appTransitionStyle: AppTransitionStyle = AppTransitionStyle.DEFAULT,
    val landscapeColumns: Int = 6,
    val landscapeRows: Int = 4,
    val landscapeSeparateGridEnabled: Boolean = false,
    val defaultLauncherCardEnabled: Boolean = false,
    val localBackupTreeUri: String? = null,
    val autoBackupIntervalHours: Int = 0, // 0 = off, 24 = daily, 168 = weekly
    val lastAutoBackupMillis: Long = 0L,
    val lastAutoBackupStatus: String = "Never",
    val autoBackupPermissionRevoked: Boolean = false,
    // Everything Launcher-inspired optional styles, dock, drawer & privacy settings
    val materialStyle: SurfaceMaterialStyle = SurfaceMaterialStyle.STANDARD,
    val glowMode: GlowMode = GlowMode.OFF,
    val glowColorHex: Long = 0xFFD71921,
    val cornerShapeMode: CornerShapeMode = CornerShapeMode.ROUND,
    val dockMode: DockMode = DockMode.APPS_ONLY,
    val dockHiddenPagesCsv: String = "",
    val drawerAutoKeyboard: Boolean = false,
    val drawerFoldersEnabled: Boolean = false,
    val onlineCategoryLookupEnabled: Boolean = false,
    val onlineAlbumArtEnabled: Boolean = false,
    val recentWidgetsCsv: String = "",
    val twoFingerPrivateSpaceEnabled: Boolean = false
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
    val hasActiveSession: Boolean = false,
    val artBitmap: Bitmap? = null,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L
)

enum class ActiveOverlay {
    NONE,
    DRAWER,
    CONTROL_PANEL,
    NOTIFICATIONS_PANEL,
    SETTINGS,
    CUSTOMIZATION,
    PERMISSIONS,
    WALLPAPER,
    AOD,
    WIDGET_PICKER,
    HIDDEN_MANAGE,
    AWAY_TIME,
    CAPTURE,
    COLLECTOR,
    DYNAMIC_ISLAND,
    PRIVACY
}

enum class PermissionKind(val title: String, val description: String, val isRuntime: Boolean) {
    DEFAULT_HOME(
        "Default Home",
        "Set Launch as your primary home screen so the Home button returns here.",
        false
    ),
    ACCESSIBILITY(
        "Accessibility",
        "Powers optional double-tap to lock screen. Launch's Control Panel does NOT need this permission and never reads screen content.",
        false
    ),
    NOTIFICATION_ACCESS(
        "Notifications & Media",
        "Enables live notification dots, unread counts on icons, the Notifications panel, and the Media card.",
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
    ),
    MICROPHONE(
        "Microphone",
        "Optional permission for live speech-to-text voice notes inside Capture.",
        true
    ),
    BLUETOOTH(
        "Nearby Devices",
        "Optional permission to list paired and nearby Bluetooth devices in the Control Panel Bluetooth tile.",
        true
    ),
    OVERLAY(
        "Display Over Other Apps",
        "Lets the Dynamic Island pill float around the front camera above other apps. Touch-through when idle.",
        false
    ),
    CALENDAR(
        "Calendar",
        "Optional permission to display today's and tomorrow's events in the Calendar widget, Feed, and Dock panel.",
        true
    )
}

@Immutable
data class PermissionStatus(
    val kind: PermissionKind,
    val granted: Boolean
)
