package com.example

import com.example.data.AppCategory
import com.example.data.AppExtraConfig
import com.example.data.AppInfo
import com.example.data.AutoThemeSchedule
import com.example.data.DrawerPagingMode
import com.example.data.FeedCardConfig
import com.example.data.FeedCardType
import com.example.data.FeedTaskItem
import com.example.data.FolderStyle
import com.example.data.HomeShortcutItem
import com.example.data.IconGestureAction
import com.example.data.LauncherExtrasState
import com.example.data.LauncherSettings
import com.example.data.ShortcutKind
import com.example.services.AppCategoryHelper
import com.example.services.LayoutPinHelper
import com.example.services.LocalRssClient
import com.example.services.SearchShortcutParser
import com.example.services.ThemeScheduleHelper
import com.example.data.SettingsStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EnhancementsTest {

    @Test
    fun pinHashingAndVerification() {
        val hash = LayoutPinHelper.hashPin("1234")
        assertTrue(LayoutPinHelper.verifyPin("1234", hash))
        assertFalse(LayoutPinHelper.verifyPin("0000", hash))
        assertTrue(LayoutPinHelper.verifyPin("anything", null))
    }

    @Test
    fun searchUnitConverter() {
        assertEquals("10 km = 6.21 mi", SearchShortcutParser.convertUnits("10 km to mi"))
        assertEquals("0 c = 32 f", SearchShortcutParser.convertUnits("0 c in f"))
        assertNull(SearchShortcutParser.convertUnits("not a conversion"))
    }

    @Test
    fun themeScheduleSunriseSunsetBounds() {
        val (sunrise, sunset) = ThemeScheduleHelper.estimateSunriseSunsetHours(172, 37.77, -122.42)
        assertTrue(sunrise in 3.0..10.0)
        assertTrue(sunset in 15.0..22.0)
        assertNull(ThemeScheduleHelper.shouldBeDarkNow(AutoThemeSchedule.OFF, 20, 7, 0.0, 0.0))
    }

    @Test
    fun appCategoryClassifier() {
        val social = AppInfo("k1", "com.whatsapp", "com.whatsapp.Main", "WhatsApp", null, 0L, isWorkProfile = false, icon = null)
        assertEquals(AppCategory.SOCIAL, AppCategoryHelper.classify(social))
        val game = AppInfo("k2", "com.mojang.minecraft", "Main", "Minecraft", null, 0L, isWorkProfile = false, icon = null)
        assertEquals(AppCategory.GAMES, AppCategoryHelper.classify(game))
        val work = AppInfo("k3", "com.whatsapp", "Main", "WhatsApp", null, 1L, isWorkProfile = true, icon = null)
        assertEquals(AppCategory.WORK, AppCategoryHelper.classify(work))
    }

    @Test
    fun extrasStateJsonRoundTrip() {
        val state = LauncherExtrasState(
            appConfigs = mapOf(
                "pkg/cls" to AppExtraConfig(
                    customLabel = "Chat",
                    swipeUpAction = IconGestureAction.OPEN_APP,
                    swipeUpTarget = "com.example.other",
                    lockedBiometric = true,
                    hiddenFromSearch = true,
                    dailyTimerMinutes = 30,
                    isFavorite = true
                )
            ),
            customCategories = listOf("Study"),
            homeShortcuts = listOf(HomeShortcutItem("s1", ShortcutKind.WEBSITE, "Docs", "https://example.com", 0)),
            recentSearches = listOf("notes", "calc"),
            feedTasks = listOf(FeedTaskItem("t1", "Buy milk", false, null)),
            feedQuickNote = "Hello",
            focusModeHiddenApps = setOf("com.game"),
            folderBgColorHex = mapOf(1L to 0xFF112233L),
            folderTitleColorHex = mapOf(1L to 0xFFFFFFFFL),
            perPageGridCols = mapOf(0 to 5),
            feedCards = listOf(FeedCardConfig(FeedCardType.WEATHER, true, 0, true))
        )
        val parsed = LauncherExtrasState.fromJsonString(state.toJsonString())
        assertEquals("Chat", parsed.appConfigs["pkg/cls"]?.customLabel)
        assertEquals(true, parsed.appConfigs["pkg/cls"]?.lockedBiometric)
        assertEquals(listOf("Study"), parsed.customCategories)
        assertEquals(1, parsed.homeShortcuts.size)
        assertEquals(listOf("notes", "calc"), parsed.recentSearches)
        assertEquals("Hello", parsed.feedQuickNote)
        assertEquals(setOf("com.game"), parsed.focusModeHiddenApps)
        assertEquals(5, parsed.perPageGridCols[0])
    }

    @Test
    fun rssXmlParserExtractsItems() {
        val xml = """
            <rss><channel>
              <item><title>First</title><link>https://a.example/1</link></item>
              <item><title>Second</title><link>https://a.example/2</link></item>
            </channel></rss>
        """.trimIndent()
        val parsed = LocalRssClient.parseXml(xml, "a.example", 5)
        assertEquals(2, parsed.size)
        assertEquals("First", parsed[0].title)
        assertEquals("https://a.example/1", parsed[0].link)
    }

    @Test
    fun defaultNewSettingsAreOffByDefault() {
        val s = LauncherSettings()
        assertFalse(s.scrollableWidgetsEnabled)
        assertFalse(s.overlappingWidgetsEnabled)
        assertFalse(s.infinitePageScrollEnabled)
        assertFalse(s.drawerCategoriesEnabled)
        assertFalse(s.feedPageEnabled)
        assertFalse(s.focusModeEnabled)
        assertFalse(s.materialYouEnabled)
        assertFalse(s.voiceSearchEnabled)
        assertFalse(s.clipboardSuggestionsEnabled)
        assertFalse(s.stackAutoRotateEnabled)
        assertFalse(s.stackVerticalSwipeEnabled)
        assertFalse(s.feedCalendarEnabled)
        assertEquals("Never", s.lastAutoBackupStatus)
        assertFalse(s.autoBackupPermissionRevoked)
        assertEquals(FolderStyle.GRID, s.folderStyle)
        assertEquals(DrawerPagingMode.VERTICAL, s.drawerPagingMode)
    }

    @Test
    fun newSettingsAndShortcutGestureRoundTrip() {
        val orig = LauncherSettings(
            stackAutoRotateEnabled = true,
            stackVerticalSwipeEnabled = true,
            feedCalendarEnabled = true,
            lastAutoBackupStatus = "Success",
            autoBackupPermissionRevoked = true
        )
        val parsed = SettingsStore.parseSettings(SettingsStore.serializeSettings(orig))
        assertTrue(parsed.stackAutoRotateEnabled)
        assertTrue(parsed.stackVerticalSwipeEnabled)
        assertTrue(parsed.feedCalendarEnabled)
        assertEquals("Success", parsed.lastAutoBackupStatus)
        assertTrue(parsed.autoBackupPermissionRevoked)

        val ex = LauncherExtrasState(
            appConfigs = mapOf(
                "pkg/cls" to AppExtraConfig(
                    swipeDownAction = IconGestureAction.SHORTCUT,
                    swipeDownTarget = "s1",
                    dailyTimerMinutes = 45
                )
            ),
            stackWidgetTypesCsv = mapOf(7L to "WEATHER,BATTERY")
        )
        val parsedEx = LauncherExtrasState.fromJsonString(ex.toJsonString())
        assertEquals(IconGestureAction.SHORTCUT, parsedEx.appConfigs["pkg/cls"]?.swipeDownAction)
        assertEquals("s1", parsedEx.appConfigs["pkg/cls"]?.swipeDownTarget)
        assertEquals(45, parsedEx.appConfigs["pkg/cls"]?.dailyTimerMinutes)
        assertEquals("WEATHER,BATTERY", parsedEx.stackWidgetTypesCsv[7L])
    }

    @Test
    fun appTimerSnoozeFiveMinutesWorks() {
        val pkg = "com.example.timedapp"
        com.example.services.AppTimerManager.reportLimitHit(pkg, 30)
        assertNotNull(com.example.services.AppTimerManager.limitHit.value)
        com.example.services.AppTimerManager.snoozeFiveMinutes(pkg)
        assertNull(com.example.services.AppTimerManager.limitHit.value)
        val now = System.currentTimeMillis()
        assertTrue(com.example.services.AppTimerManager.isSnoozed(pkg, now + 60_000L))
        assertFalse(com.example.services.AppTimerManager.isSnoozed(pkg, now + 6 * 60_000L))
    }

    @Test
    fun typographicClockFormatsWordsAccurately() {
        val quarterPast = com.example.services.TypographicClockFormatter.format(17, 15).lowercase()
        assertTrue("Expected 'quarter past five', got '$quarterPast'", quarterPast.contains("quarter past five"))
        val halfPast = com.example.services.TypographicClockFormatter.format(9, 30).lowercase()
        assertTrue("Expected 'half past nine', got '$halfPast'", halfPast.contains("half past nine"))
        val oClock = com.example.services.TypographicClockFormatter.format(12, 0).lowercase()
        assertTrue("Expected 'twelve o'clock', got '$oClock'", oClock.contains("twelve"))
    }

    @Test
    fun miniGames2048AndTicTacToeLogic() {
        val (slid, score) = com.example.services.MiniGamesLogic.slideLineLeft(intArrayOf(2, 2, 4, 0))
        assertEquals(listOf(4, 4, 0, 0), slid.toList())
        assertEquals(4, score)

        val (slid2, score2) = com.example.services.MiniGamesLogic.slideLineLeft(intArrayOf(0, 2, 0, 2))
        assertEquals(listOf(4, 0, 0, 0), slid2.toList())
        assertEquals(4, score2)

        val winBoard = listOf("X", "X", "X", "", "O", "", "O", "", "")
        assertEquals("X", com.example.services.MiniGamesLogic.checkTicTacToeWinner(winBoard))

        val blockBoard = listOf("X", "X", "", "O", "", "", "", "", "")
        assertEquals(2, com.example.services.MiniGamesLogic.bestAiMove(blockBoard))

        val playableGrid = intArrayOf(
            2, 4, 2, 4,
            4, 2, 4, 2,
            2, 4, 2, 4,
            4, 2, 4, 4
        )
        assertTrue(com.example.services.MiniGamesLogic.has2048Moves(playableGrid))
        val lockedGrid = intArrayOf(
            2, 4, 2, 4,
            4, 2, 4, 2,
            2, 4, 2, 4,
            4, 2, 4, 2
        )
        assertFalse(com.example.services.MiniGamesLogic.has2048Moves(lockedGrid))
        assertNull(com.example.services.OnlineCategoryLookup.getCached("com.nonexistent.pkg"))
    }

    @Test
    fun everythingStyleAndDockSettingsRoundTrip() {
        val defaults = LauncherSettings()
        assertEquals(com.example.data.SurfaceMaterialStyle.STANDARD, defaults.materialStyle)
        assertEquals(com.example.data.GlowMode.OFF, defaults.glowMode)
        assertEquals(com.example.data.CornerShapeMode.ROUND, defaults.cornerShapeMode)
        assertEquals(com.example.data.DockMode.APPS_ONLY, defaults.dockMode)
        assertFalse(defaults.drawerAutoKeyboard)
        assertFalse(defaults.drawerFoldersEnabled)
        assertFalse(defaults.onlineCategoryLookupEnabled)
        assertFalse(defaults.onlineAlbumArtEnabled)
        assertFalse(defaults.twoFingerPrivateSpaceEnabled)

        val custom = LauncherSettings(
            materialStyle = com.example.data.SurfaceMaterialStyle.LIQUID_GLASS,
            glowMode = com.example.data.GlowMode.STRONG,
            glowColorHex = 0xFF4FC3F7L,
            cornerShapeMode = com.example.data.CornerShapeMode.SQUIRCLE,
            dockMode = com.example.data.DockMode.APPS_MUSIC,
            dockHiddenPagesCsv = "1,2",
            drawerAutoKeyboard = true,
            drawerFoldersEnabled = true,
            onlineCategoryLookupEnabled = true,
            onlineAlbumArtEnabled = true,
            recentWidgetsCsv = "TYPOGRAPHIC_CLOCK,PHOTOS",
            twoFingerPrivateSpaceEnabled = true
        )
        val restored = SettingsStore.parseSettings(SettingsStore.serializeSettings(custom))
        assertEquals(com.example.data.SurfaceMaterialStyle.LIQUID_GLASS, restored.materialStyle)
        assertEquals(com.example.data.GlowMode.STRONG, restored.glowMode)
        assertEquals(0xFF4FC3F7L, restored.glowColorHex)
        assertEquals(com.example.data.CornerShapeMode.SQUIRCLE, restored.cornerShapeMode)
        assertEquals(com.example.data.DockMode.APPS_MUSIC, restored.dockMode)
        assertEquals("1,2", restored.dockHiddenPagesCsv)
        assertTrue(restored.drawerAutoKeyboard)
        assertTrue(restored.drawerFoldersEnabled)
        assertTrue(restored.onlineCategoryLookupEnabled)
        assertTrue(restored.onlineAlbumArtEnabled)
        assertEquals("TYPOGRAPHIC_CLOCK,PHOTOS", restored.recentWidgetsCsv)
        assertTrue(restored.twoFingerPrivateSpaceEnabled)
    }
}
