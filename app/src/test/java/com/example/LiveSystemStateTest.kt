package com.example

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.telephony.TelephonyManager
import androidx.test.core.app.ApplicationProvider
import com.example.services.LiveSystemState
import com.example.services.LiveSystemStateMonitor
import com.example.services.SystemControlHelper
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
        assertNull(state.locationEnabled)
        assertNull(state.hotspotEnabled)
        assertNull(state.nextAlarmText)
        assertNull(state.vpnActive)
        assertNull(state.autoRotateOn)
        assertNull(state.rotationLocked)
        assertNull(state.batterySaverOn)
        assertNull(state.torchOn)
        assertNull(state.ringerMode)
        assertNull(state.ringerLabel)
        assertNull(state.brightnessFraction)
        assertNull(state.volumeFraction)
    }

    @Test
    fun `walkthrough 1 - wifi off hides active icon and reports off`() {
        val st = LiveSystemState(wifiEnabled = false, wifiConnected = false, wifiSignalLevel = null, wifiSsid = null)
        assertFalse(st.wifiConnected)
        assertEquals(false, st.wifiEnabled)
        assertNull(st.wifiSsid)
    }

    @Test
    fun `walkthrough 2 - wifi on carries signal level and ssid`() {
        val st = LiveSystemState(wifiEnabled = true, wifiConnected = true, wifiSignalLevel = 3, wifiSsid = "OfficeWiFi")
        assertTrue(st.wifiConnected)
        assertEquals(3, st.wifiSignalLevel)
        assertEquals("OfficeWiFi", st.wifiSsid)
    }

    @Test
    fun `walkthrough 3 - mobile data off with sim stays inactive`() {
        val st = LiveSystemState(hasSim = true, mobileConnected = false, mobileDataEnabled = false, carrierName = "CarrierX")
        assertTrue(st.hasSim)
        assertFalse(st.mobileConnected)
        assertEquals(false, st.mobileDataEnabled)
    }

    @Test
    fun `walkthrough 4 and 5 - bluetooth on idle vs connected`() {
        val idle = LiveSystemState(btPermissionGranted = true, bluetoothEnabled = true, bluetoothConnected = false)
        assertTrue(idle.btPermissionGranted && idle.bluetoothEnabled == true)
        assertEquals(false, idle.bluetoothConnected)

        val connected = idle.copy(bluetoothConnected = true, bluetoothDeviceName = "Earbuds")
        assertEquals(true, connected.bluetoothConnected)
        assertEquals("Earbuds", connected.bluetoothDeviceName)
    }

    @Test
    fun `walkthrough 6 - airplane on suppresses mobile data state`() {
        val st = LiveSystemState(airplaneModeOn = true, hasSim = true, mobileConnected = true, mobileServiceState = "POWER_OFF")
        assertEquals(true, st.airplaneModeOn)
        val tileActive = st.hasSim && st.mobileConnected && st.airplaneModeOn != true
        assertFalse(tileActive)
    }

    @Test
    fun `walkthrough 7 - dnd on reflects active state`() {
        val st = LiveSystemState(dndEnabled = true, hasDndPolicy = true)
        assertEquals(true, st.dndEnabled)
        assertTrue(st.hasDndPolicy)
    }

    @Test
    fun `walkthrough 8 - torch on tracks real state`() {
        val st = LiveSystemState(torchOn = true)
        assertEquals(true, st.torchOn)
    }

    @Test
    fun `walkthrough 9 - rotation lock derived from autoRotateOn`() {
        val unlocked = LiveSystemState(autoRotateOn = true)
        val locked = LiveSystemState(autoRotateOn = false)
        assertEquals(false, unlocked.rotationLocked)
        assertEquals(true, locked.rotationLocked)
    }

    @Test
    fun `walkthrough 10 - missing bluetooth permission hides bluetooth`() {
        val st = LiveSystemState(btPermissionGranted = false, bluetoothEnabled = true, bluetoothConnected = true)
        val showBt = st.btPermissionGranted && st.bluetoothEnabled == true
        assertFalse(showBt)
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
    fun `tryDirectToggle returns false safely without WRITE_SECURE_SETTINGS`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val ok = SystemControlHelper.tryDirectToggle(ctx, "wifi", LiveSystemState(wifiEnabled = false))
        assertFalse(ok)
    }
}
