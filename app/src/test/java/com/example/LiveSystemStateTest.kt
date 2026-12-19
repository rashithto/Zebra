package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.BatteryManager
import android.telephony.TelephonyManager
import androidx.test.core.app.ApplicationProvider
import com.example.services.AccessibilityToggleController
import com.example.services.DirectToggleAccessStatus
import com.example.services.LiveSystemState
import com.example.services.LiveSystemStateMonitor
import com.example.services.QsOpenMethod
import com.example.services.SystemControlHelper
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LiveSystemStateTest {

    @Test
    fun `default LiveSystemState keeps all unread fields unknown rather than on`() {
        val state = LiveSystemState()
        assertNull(state.batteryPct)
        assertNull(state.isCharging)
        assertNull(state.wifiEnabled)
        assertFalse(state.wifiConnected)
        assertNull(state.wifiSignalLevel)
        assertNull(state.wifiSsid)
        assertFalse(state.hasSim)
        assertFalse(state.mobileConnected)
        assertNull(state.mobileDataEnabled)
        assertNull(state.mobileNetworkType)
        assertNull(state.mobileServiceState)
        assertNull(state.bluetoothEnabled)
        assertNull(state.bluetoothConnected)
        assertNull(state.airplaneModeOn)
        assertNull(state.dndEnabled)
        assertNull(state.dndFilterRaw)
        assertNull(state.locationEnabled)
        assertNull(state.hotspotEnabled)
        assertNull(state.nextAlarmText)
        assertNull(state.nextAlarmPackage)
        assertNull(state.vpnActive)
        assertNull(state.autoRotateOn)
        assertNull(state.rotationLocked)
        assertNull(state.batterySaverOn)
        assertNull(state.torchOn)
        assertNull(state.ringerMode)
        assertNull(state.ringerMuted)
        assertNull(state.ringerLabel)
        assertNull(state.brightnessFraction)
        assertNull(state.volumeFraction)
    }

    @Test
    fun `alarm set and cleared reflect real nextAlarmText state`() {
        val set = LiveSystemState(nextAlarmText = "07:30", nextAlarmPackage = "com.android.deskclock")
        assertEquals("07:30", set.nextAlarmText)
        assertEquals("com.android.deskclock", set.nextAlarmPackage)

        val cleared = set.copy(nextAlarmText = null, nextAlarmPackage = null)
        assertNull(cleared.nextAlarmText)
        assertNull(cleared.nextAlarmPackage)
    }

    @Test
    fun `silent mode on, vibrate, and normal off derive ringerMuted and ringerLabel`() {
        val silent = LiveSystemState(ringerMode = AudioManager.RINGER_MODE_SILENT)
        assertEquals(true, silent.ringerMuted)
        assertEquals("Silent", silent.ringerLabel)

        val vibrate = LiveSystemState(ringerMode = AudioManager.RINGER_MODE_VIBRATE)
        assertEquals(true, vibrate.ringerMuted)
        assertEquals("Vibrate", vibrate.ringerLabel)

        val normal = LiveSystemState(ringerMode = AudioManager.RINGER_MODE_NORMAL)
        assertEquals(false, normal.ringerMuted)
        assertEquals("Ring", normal.ringerLabel)
    }

    @Test
    fun `wifi off, searching, and connected carry distinct real states`() {
        val off = LiveSystemState(wifiEnabled = false, wifiConnected = false, wifiSignalLevel = null, wifiSsid = null)
        assertFalse(off.wifiConnected)
        assertEquals(false, off.wifiEnabled)
        assertNull(off.wifiSsid)

        val searching = LiveSystemState(wifiEnabled = true, wifiConnected = false, wifiSignalLevel = null, wifiSsid = null)
        assertEquals(true, searching.wifiEnabled)
        assertFalse(searching.wifiConnected)
        assertNull(searching.wifiSsid)

        val connected = LiveSystemState(wifiEnabled = true, wifiConnected = true, wifiSignalLevel = 3, wifiSsid = "OfficeWiFi")
        assertTrue(connected.wifiConnected)
        assertEquals(3, connected.wifiSignalLevel)
        assertEquals("OfficeWiFi", connected.wifiSsid)
    }

    @Test
    fun `mobile data off, on, and no sim remain independent from wifi`() {
        val noSim = LiveSystemState(hasSim = false, mobileDataEnabled = true, wifiConnected = true, wifiEnabled = true)
        assertFalse(noSim.hasSim)
        val noSimActive = noSim.hasSim && noSim.mobileDataEnabled == true && noSim.airplaneModeOn != true
        assertFalse(noSimActive)

        val off = LiveSystemState(hasSim = true, mobileConnected = false, mobileDataEnabled = false, carrierName = "CARRIERX")
        assertTrue(off.hasSim)
        assertFalse(off.mobileConnected)
        assertEquals(false, off.mobileDataEnabled)

        val on = LiveSystemState(
            hasSim = true,
            mobileConnected = true,
            mobileDataEnabled = true,
            carrierName = "CARRIERX",
            mobileNetworkType = "5G",
            airplaneModeOn = false
        )
        assertTrue(on.hasSim && on.mobileDataEnabled == true && on.airplaneModeOn != true)
        assertEquals("5G", on.mobileNetworkType)
    }

    @Test
    fun `bluetooth on idle vs connected and hidden without permission`() {
        val idle = LiveSystemState(btPermissionGranted = true, bluetoothEnabled = true, bluetoothConnected = false)
        assertTrue(idle.btPermissionGranted && idle.bluetoothEnabled == true)
        assertEquals(false, idle.bluetoothConnected)

        val connected = idle.copy(bluetoothConnected = true, bluetoothDeviceName = "Earbuds")
        assertEquals(true, connected.bluetoothConnected)
        assertEquals("Earbuds", connected.bluetoothDeviceName)

        val missingPerm = LiveSystemState(btPermissionGranted = false, bluetoothEnabled = true, bluetoothConnected = true)
        assertFalse(missingPerm.btPermissionGranted && missingPerm.bluetoothEnabled == true)
    }

    @Test
    fun `airplane on suppresses mobile data state`() {
        val st = LiveSystemState(
            airplaneModeOn = true,
            hasSim = true,
            mobileConnected = true,
            mobileDataEnabled = true,
            mobileServiceState = "POWER_OFF"
        )
        assertEquals(true, st.airplaneModeOn)
        val tileActive = st.hasSim && st.mobileDataEnabled == true && st.airplaneModeOn != true
        assertFalse(tileActive)
    }

    @Test
    fun `dnd filter parsing treats unknown as null instead of falsely on`() {
        assertEquals(false, SystemControlHelper.parseDndEnabledFromFilter(NotificationManager.INTERRUPTION_FILTER_ALL))
        assertEquals(true, SystemControlHelper.parseDndEnabledFromFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY))
        assertEquals(true, SystemControlHelper.parseDndEnabledFromFilter(NotificationManager.INTERRUPTION_FILTER_NONE))
        assertEquals(true, SystemControlHelper.parseDndEnabledFromFilter(NotificationManager.INTERRUPTION_FILTER_ALARMS))
        assertNull(SystemControlHelper.parseDndEnabledFromFilter(NotificationManager.INTERRUPTION_FILTER_UNKNOWN))
        assertNull(SystemControlHelper.parseDndEnabledFromFilter(null))

        val dndOn = LiveSystemState(
            dndEnabled = true,
            dndFilterRaw = NotificationManager.INTERRUPTION_FILTER_PRIORITY,
            hasDndPolicy = true
        )
        assertEquals(true, dndOn.dndEnabled)
        assertTrue(dndOn.hasDndPolicy)
    }

    @Test
    fun `torch on and rotation lock track real state`() {
        assertEquals(true, LiveSystemState(torchOn = true).torchOn)
        assertEquals(false, LiveSystemState(autoRotateOn = true).rotationLocked)
        assertEquals(true, LiveSystemState(autoRotateOn = false).rotationLocked)
    }

    @Test
    fun `parseBatteryIntent handles exact percentage, charging, and missing extras`() {
        val unknown = LiveSystemStateMonitor.parseBatteryIntent(null)
        assertNull(unknown.first)
        assertNull(unknown.second)

        val chargingIntent = Intent(Intent.ACTION_BATTERY_CHANGED).apply {
            putExtra(BatteryManager.EXTRA_LEVEL, 73)
            putExtra(BatteryManager.EXTRA_SCALE, 100)
            putExtra(BatteryManager.EXTRA_STATUS, BatteryManager.BATTERY_STATUS_CHARGING)
        }
        val parsed = LiveSystemStateMonitor.parseBatteryIntent(chargingIntent)
        assertEquals(73, parsed.first)
        assertEquals(true, parsed.second)
    }

    @Test
    fun `mapNetworkType maps telephony constants accurately`() {
        assertEquals("5G", LiveSystemStateMonitor.mapNetworkType(TelephonyManager.NETWORK_TYPE_NR))
        assertEquals("LTE", LiveSystemStateMonitor.mapNetworkType(TelephonyManager.NETWORK_TYPE_LTE))
        assertEquals("4G+", LiveSystemStateMonitor.mapNetworkType(TelephonyManager.NETWORK_TYPE_HSPAP))
        assertEquals("3G", LiveSystemStateMonitor.mapNetworkType(TelephonyManager.NETWORK_TYPE_UMTS))
        assertEquals("E", LiveSystemStateMonitor.mapNetworkType(TelephonyManager.NETWORK_TYPE_EDGE))
        assertEquals("2G", LiveSystemStateMonitor.mapNetworkType(TelephonyManager.NETWORK_TYPE_GPRS))
        assertNull(LiveSystemStateMonitor.mapNetworkType(TelephonyManager.NETWORK_TYPE_UNKNOWN))
    }

    @Test
    fun `accessibility toggle access status covers off, restricted blocked, and ready`() {
        assertEquals(
            DirectToggleAccessStatus.ACCESSIBILITY_OFF,
            AccessibilityToggleController.evaluateAccessStatus(serviceConnected = false, restrictedBlocked = false)
        )
        assertEquals(
            DirectToggleAccessStatus.RESTRICTED_BLOCKED,
            AccessibilityToggleController.evaluateAccessStatus(serviceConnected = false, restrictedBlocked = true)
        )
        assertEquals(
            DirectToggleAccessStatus.READY,
            AccessibilityToggleController.evaluateAccessStatus(serviceConnected = true, restrictedBlocked = true)
        )
    }

    @Test
    fun `accessibility toggle remembers last working open method first`() {
        val defaultOrder = AccessibilityToggleController.orderedOpenMethods(null)
        assertEquals(
            listOf(
                QsOpenMethod.GLOBAL_QUICK_SETTINGS,
                QsOpenMethod.GLOBAL_NOTIFICATIONS_EXPAND,
                QsOpenMethod.SWIPE_TOP_RIGHT,
                QsOpenMethod.SWIPE_TOP_LEFT
            ),
            defaultOrder
        )

        val remembered = AccessibilityToggleController.orderedOpenMethods(QsOpenMethod.SWIPE_TOP_RIGHT)
        assertEquals(QsOpenMethod.SWIPE_TOP_RIGHT, remembered.first())
        assertEquals(4, remembered.size)
        assertTrue(remembered.contains(QsOpenMethod.GLOBAL_QUICK_SETTINGS))
        assertTrue(remembered.contains(QsOpenMethod.GLOBAL_NOTIFICATIONS_EXPAND))
        assertTrue(remembered.contains(QsOpenMethod.SWIPE_TOP_LEFT))
    }

    @Test
    fun `accessibility toggle matches wifi, data, bluetooth, airplane, hotspot, and location aliases and ids`() {
        fun spec(target: String) = AccessibilityToggleController.supportedSpecs.first { it.target == target }

        val wifi = spec("wifi")
        assertTrue(AccessibilityToggleController.matchesTileNode("Wi-Fi", null, null, wifi.englishAliases, wifi.idPatterns))
        assertTrue(AccessibilityToggleController.matchesTileNode("WLAN", null, null, wifi.englishAliases, wifi.idPatterns))
        assertTrue(AccessibilityToggleController.matchesTileNode(null, "Wi-Fi network, On", null, wifi.englishAliases, wifi.idPatterns))
        assertTrue(AccessibilityToggleController.matchesTileNode(null, null, "com.android.systemui:id/qs_tile_wifi", wifi.englishAliases, wifi.idPatterns))
        assertFalse(AccessibilityToggleController.matchesTileNode("Wi-Fi Calling", null, null, wifi.englishAliases, wifi.idPatterns))

        val data = spec("data")
        assertTrue(AccessibilityToggleController.matchesTileNode("Mobile data", null, null, data.englishAliases, data.idPatterns))
        assertTrue(AccessibilityToggleController.matchesTileNode("Cellular data", null, null, data.englishAliases, data.idPatterns))
        assertTrue(AccessibilityToggleController.matchesTileNode(null, "Mobile network", null, data.englishAliases, data.idPatterns))
        assertTrue(AccessibilityToggleController.matchesTileNode(null, null, "com.android.systemui:id/mobile_data_tile", data.englishAliases, data.idPatterns))

        val bt = spec("bluetooth")
        assertTrue(AccessibilityToggleController.matchesTileNode("Bluetooth", null, null, bt.englishAliases, bt.idPatterns))
        assertTrue(AccessibilityToggleController.matchesTileNode(null, null, "com.android.systemui:id/bt_tile", bt.englishAliases, bt.idPatterns))

        val air = spec("airplane")
        assertTrue(AccessibilityToggleController.matchesTileNode("Airplane mode", null, null, air.englishAliases, air.idPatterns))
        assertTrue(AccessibilityToggleController.matchesTileNode("Flight mode", null, null, air.englishAliases, air.idPatterns))
        assertTrue(AccessibilityToggleController.matchesTileNode(null, null, "com.android.systemui:id/tile_airplane", air.englishAliases, air.idPatterns))

        val hotspot = spec("hotspot")
        assertTrue(AccessibilityToggleController.matchesTileNode("Hotspot", null, null, hotspot.englishAliases, hotspot.idPatterns))
        assertTrue(AccessibilityToggleController.matchesTileNode(null, null, "com.android.systemui:id/wifi_ap_tile", hotspot.englishAliases, hotspot.idPatterns))

        val loc = spec("location")
        assertTrue(AccessibilityToggleController.matchesTileNode("Location", null, null, loc.englishAliases, loc.idPatterns))
        assertTrue(AccessibilityToggleController.matchesTileNode(null, null, "com.android.systemui:id/location_tile", loc.englishAliases, loc.idPatterns))

        // Unmatched tile returns false
        assertFalse(AccessibilityToggleController.matchesTileNode("Calculator", null, "com.android.systemui:id/calc", wifi.englishAliases, wifi.idPatterns))
    }

    @Test
    fun `accessibility toggle state flip detection handles checked, selected, and stateDescription`() {
        assertFalse(AccessibilityToggleController.hasStateChanged(false, false, "Off", false, false, "Off"))
        assertTrue(AccessibilityToggleController.hasStateChanged(false, false, "Off", true, false, "Off"))
        assertTrue(AccessibilityToggleController.hasStateChanged(true, false, "On", false, false, "On"))
        assertTrue(AccessibilityToggleController.hasStateChanged(false, false, null, false, true, null))
        assertTrue(AccessibilityToggleController.hasStateChanged(false, false, "Off", false, false, "On"))
    }

    @Test
    fun `accessibility toggle falls back safely when service is off or target unsupported`() = runTest {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        for (target in listOf("wifi", "data", "bluetooth", "airplane", "hotspot", "location")) {
            val res = SystemControlHelper.tryDirectToggle(ctx, target, darkTheme = true)
            assertFalse(res.succeeded)
            assertEquals("Accessibility off", res.reason)
        }
        val unsupported = SystemControlHelper.tryDirectToggle(ctx, "unknown_tile", darkTheme = true)
        assertFalse(unsupported.succeeded)
        assertTrue(unsupported.reason.contains("Unsupported"))
    }
}
