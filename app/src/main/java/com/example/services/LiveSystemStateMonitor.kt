package com.example.services

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.telephony.ServiceState
import android.telephony.TelephonyManager
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Immutable
data class LiveSystemState(
    val batteryPct: Int? = null,
    val isCharging: Boolean? = null,
    val btPermissionGranted: Boolean = false,
    val bluetoothEnabled: Boolean? = null,
    val bluetoothConnected: Boolean? = null,
    val bluetoothDeviceName: String? = null,
    val wifiEnabled: Boolean? = null,
    val wifiConnected: Boolean = false,
    val wifiSignalLevel: Int? = null, // 0..4
    val wifiSsid: String? = null,
    val hasSim: Boolean = false,
    val mobileConnected: Boolean = false,
    val mobileDataEnabled: Boolean? = null,
    val mobileNetworkType: String? = null, // "5G", "4G+", "4G", "LTE", "3G", "E", "2G"
    val mobileSignalLevel: Int? = null, // 0..4
    val mobileServiceState: String? = null, // "IN_SERVICE", "NO SERVICE", "SOS", "POWER_OFF"
    val carrierName: String? = null,
    val airplaneModeOn: Boolean? = null,
    val dndEnabled: Boolean? = null,
    val dndFilterRaw: Int? = null,
    val locationEnabled: Boolean? = null,
    val hotspotEnabled: Boolean? = null,
    val nextAlarmText: String? = null,
    val nextAlarmPackage: String? = null,
    val vpnActive: Boolean? = null,
    val autoRotateOn: Boolean? = null,
    val batterySaverOn: Boolean? = null,
    val torchOn: Boolean? = null,
    val ringerMode: Int? = null,
    val brightnessFraction: Float? = null,
    val volumeFraction: Float? = null,
    val hasReadPhoneState: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val hasDndPolicy: Boolean = false,
    val hasWriteSettings: Boolean = false,
    val hasWriteSecureSettings: Boolean = false
) {
    val rotationLocked: Boolean? get() = autoRotateOn?.not()
    val ringerMuted: Boolean? get() = ringerMode?.let { it != AudioManager.RINGER_MODE_NORMAL }
    val ringerLabel: String?
        get() = when (ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            AudioManager.RINGER_MODE_NORMAL -> "Ring"
            else -> null
        }
}

/**
 * Single lifecycle-aware source of truth for real device status (Home top status line,
 * Control Panel header, and Control Panel tiles). Every unread/unavailable field stays null
 * rather than guessing or defaulting to "on".
 */
class LiveSystemStateMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val _state = MutableStateFlow(LiveSystemState())
    val state: StateFlow<LiveSystemState> = _state.asStateFlow()

    @Volatile
    private var started = false
    private var receiverRegistered = false
    private var observerRegistered = false
    private var wifiCallbackRegistered = false
    private var cellCallbackRegistered = false
    private var vpnCallbackRegistered = false
    private var torchCallbackRegistered = false
    private var torchCameraId: String? = null

    @Volatile
    private var headsetProxy: BluetoothProfile? = null

    @Volatile
    private var a2dpProxy: BluetoothProfile? = null

    @Volatile
    private var bluetoothAdapterRef: BluetoothAdapter? = null

    private val connectivityManager by lazy {
        runCatching { appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager }.getOrNull()
    }
    private val cameraManager by lazy {
        runCatching { appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }.getOrNull()
    }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val action = intent?.action ?: return
            when (action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val (pct, charging) = parseBatteryIntent(intent)
                    _state.update { it.copy(batteryPct = pct, isCharging = charging) }
                }
                WifiManager.WIFI_STATE_CHANGED_ACTION -> {
                    refreshWifiAndNetwork()
                }
                BluetoothAdapter.ACTION_STATE_CHANGED,
                BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED -> refreshBluetooth()
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> refreshAirplaneMode()
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> refreshBatterySaver()
                NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> refreshDnd()
                AudioManager.RINGER_MODE_CHANGED_ACTION,
                "android.media.VOLUME_CHANGED_ACTION" -> refreshAudio()
                LocationManager.PROVIDERS_CHANGED_ACTION,
                LocationManager.MODE_CHANGED_ACTION -> refreshLocation()
                AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED -> refreshNextAlarm()
                "android.net.wifi.WIFI_AP_STATE_CHANGED" -> {
                    val apState = intent.getIntExtra("wifi_state", -1)
                    if (apState >= 10) {
                        // 13 == WIFI_AP_STATE_ENABLED, 11 == WIFI_AP_STATE_DISABLED
                        _state.update { it.copy(hotspotEnabled = apState == 13) }
                    } else {
                        refreshHotspot()
                    }
                }
                TelephonyManager.ACTION_PHONE_STATE_CHANGED -> refreshCarrierAndMobile()
            }
        }
    }

    private val settingsObserver = object : ContentObserver(null) {
        override fun onChange(selfChange: Boolean) {
            refreshBrightness()
            refreshRotation()
            refreshAirplaneMode()
            refreshCarrierAndMobile()
        }
    }

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshWifiAndNetwork()
        override fun onLost(network: Network) = refreshWifiAndNetwork()
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            refreshWifiAndNetwork(capabilities)
        }
    }

    private val cellCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshCarrierAndMobile()
        override fun onLost(network: Network) = refreshCarrierAndMobile()
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = refreshCarrierAndMobile()
    }

    private val vpnCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) = refreshVpn()
        override fun onLost(network: Network) = refreshVpn()
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) = refreshVpn()
    }

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (torchCameraId == null || torchCameraId == cameraId) {
                _state.update { it.copy(torchOn = enabled) }
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (torchCameraId == null || torchCameraId == cameraId) {
                _state.update { it.copy(torchOn = false) }
            }
        }
    }

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            when (profile) {
                BluetoothProfile.HEADSET -> headsetProxy = proxy
                BluetoothProfile.A2DP -> a2dpProxy = proxy
            }
            refreshBluetooth()
        }

        override fun onServiceDisconnected(profile: Int) {
            when (profile) {
                BluetoothProfile.HEADSET -> headsetProxy = null
                BluetoothProfile.A2DP -> a2dpProxy = null
            }
            refreshBluetooth()
        }
    }

    fun start() {
        if (started) {
            refreshAll()
            return
        }
        started = true
        torchCameraId = runCatching {
            val cm = cameraManager ?: return@runCatching null
            cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id)
                    .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        }.getOrNull()

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction("android.media.VOLUME_CHANGED_ACTION")
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                addAction(LocationManager.MODE_CHANGED_ACTION)
            }
            addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
            addAction("android.net.wifi.WIFI_AP_STATE_CHANGED")
            addAction(TelephonyManager.ACTION_PHONE_STATE_CHANGED)
        }
        runCatching {
            ContextCompat.registerReceiver(appContext, stateReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
            receiverRegistered = true
        }.onFailure { err ->
            Log.d(TAG, "registerReceiver failed: ${err.message}")
        }

        runCatching {
            val wifiReq = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivityManager?.registerNetworkCallback(wifiReq, wifiCallback)
            wifiCallbackRegistered = true
        }.onFailure { Log.d(TAG, "wifiCallback failed: ${it.message}") }

        runCatching {
            val cellReq = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .build()
            connectivityManager?.registerNetworkCallback(cellReq, cellCallback)
            cellCallbackRegistered = true
        }.onFailure { Log.d(TAG, "cellCallback failed: ${it.message}") }

        runCatching {
            val vpnReq = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_VPN)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN)
                .build()
            connectivityManager?.registerNetworkCallback(vpnReq, vpnCallback)
            vpnCallbackRegistered = true
        }.onFailure { Log.d(TAG, "vpnCallback failed: ${it.message}") }

        runCatching {
            val cr = appContext.contentResolver
            cr.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS), false, settingsObserver)
            cr.registerContentObserver(Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION), false, settingsObserver)
            cr.registerContentObserver(Settings.Global.getUriFor(Settings.Global.AIRPLANE_MODE_ON), false, settingsObserver)
            cr.registerContentObserver(Settings.Global.getUriFor("mobile_data"), false, settingsObserver)
            observerRegistered = true
        }.onFailure { Log.d(TAG, "settingsObserver failed: ${it.message}") }

        runCatching {
            cameraManager?.registerTorchCallback(torchCallback, mainHandler)
            torchCallbackRegistered = true
        }.onFailure { Log.d(TAG, "torchCallback failed: ${it.message}") }

        attachBluetoothProxiesIfAllowed()
        refreshAll()
    }

    fun stop() {
        if (!started) return
        started = false
        if (receiverRegistered) {
            runCatching { appContext.unregisterReceiver(stateReceiver) }
            receiverRegistered = false
        }
        if (wifiCallbackRegistered) {
            runCatching { connectivityManager?.unregisterNetworkCallback(wifiCallback) }
            wifiCallbackRegistered = false
        }
        if (cellCallbackRegistered) {
            runCatching { connectivityManager?.unregisterNetworkCallback(cellCallback) }
            cellCallbackRegistered = false
        }
        if (vpnCallbackRegistered) {
            runCatching { connectivityManager?.unregisterNetworkCallback(vpnCallback) }
            vpnCallbackRegistered = false
        }
        if (observerRegistered) {
            runCatching { appContext.contentResolver.unregisterContentObserver(settingsObserver) }
            observerRegistered = false
        }
        if (torchCallbackRegistered) {
            runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
            torchCallbackRegistered = false
        }
        detachBluetoothProxies()
    }

    private fun attachBluetoothProxiesIfAllowed() {
        if (!PermissionHelper.hasBluetooth(appContext)) return
        runCatching {
            val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return
            val adapter = bm.adapter ?: return
            bluetoothAdapterRef = adapter
            if (headsetProxy == null) {
                runCatching { adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.HEADSET) }
            }
            if (a2dpProxy == null) {
                runCatching { adapter.getProfileProxy(appContext, profileListener, BluetoothProfile.A2DP) }
            }
        }.onFailure { Log.d(TAG, "attachBluetoothProxies failed: ${it.message}") }
    }

    private fun detachBluetoothProxies() {
        val adapter = bluetoothAdapterRef
        headsetProxy?.let { p -> runCatching { adapter?.closeProfileProxy(BluetoothProfile.HEADSET, p) } }
        a2dpProxy?.let { p -> runCatching { adapter?.closeProfileProxy(BluetoothProfile.A2DP, p) } }
        headsetProxy = null
        a2dpProxy = null
        bluetoothAdapterRef = null
    }

    fun refreshAll() {
        runCatching {
            if (PermissionHelper.hasBluetooth(appContext) && started && (headsetProxy == null || a2dpProxy == null)) {
                attachBluetoothProxiesIfAllowed()
            }
            _state.value = readSnapshot(currentTorchOn = _state.value.torchOn)
        }.onFailure { err ->
            Log.d(TAG, "refreshAll failed: ${err.message}")
        }
    }

    fun setTorchStateFromToggle(enabled: Boolean) {
        _state.update { it.copy(torchOn = enabled) }
    }

    private fun readSnapshot(currentTorchOn: Boolean? = null): LiveSystemState {
        val batteryIntent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val (pct, charging) = parseBatteryIntent(batteryIntent)
        val bt = readBluetooth()
        val wifi = readWifi()
        val mob = readMobile()
        val vpn = readVpn()
        val dndRaw = SystemControlHelper.readDndFilterRawOrNull(appContext)
        val nextAlarm = readNextAlarmInfo()
        return LiveSystemState(
            batteryPct = pct,
            isCharging = charging,
            btPermissionGranted = bt.permGranted,
            bluetoothEnabled = bt.enabled,
            bluetoothConnected = bt.connected,
            bluetoothDeviceName = bt.deviceName,
            wifiEnabled = wifi.enabled,
            wifiConnected = wifi.connected,
            wifiSignalLevel = wifi.signalLevel,
            wifiSsid = wifi.ssid,
            hasSim = mob.hasSim,
            mobileConnected = mob.connected,
            mobileDataEnabled = mob.dataEnabled,
            mobileNetworkType = mob.networkType,
            mobileSignalLevel = mob.signalLevel,
            mobileServiceState = mob.serviceState,
            carrierName = mob.carrierName,
            airplaneModeOn = SystemControlHelper.readAirplaneModeOrNull(appContext),
            dndEnabled = SystemControlHelper.parseDndEnabledFromFilter(dndRaw),
            dndFilterRaw = dndRaw,
            locationEnabled = readLocationEnabled(),
            hotspotEnabled = readHotspotEnabled(),
            nextAlarmText = nextAlarm.first,
            nextAlarmPackage = nextAlarm.second,
            vpnActive = vpn,
            autoRotateOn = SystemControlHelper.readAutoRotateOrNull(appContext),
            batterySaverOn = SystemControlHelper.readBatterySaverOrNull(appContext),
            torchOn = currentTorchOn,
            ringerMode = SystemControlHelper.readRingerModeOrNull(appContext),
            brightnessFraction = SystemControlHelper.readBrightnessOrNull(appContext),
            volumeFraction = SystemControlHelper.readVolumeOrNull(appContext),
            hasReadPhoneState = PermissionHelper.hasReadPhoneState(appContext),
            hasLocationPermission = PermissionHelper.hasLocation(appContext),
            hasDndPolicy = PermissionHelper.hasDndPolicy(appContext),
            hasWriteSettings = PermissionHelper.hasWriteSettings(appContext),
            hasWriteSecureSettings = PermissionHelper.hasWriteSecureSettings(appContext)
        )
    }

    private data class BtSnapshot(
        val permGranted: Boolean,
        val enabled: Boolean?,
        val connected: Boolean?,
        val deviceName: String?
    )

    @SuppressLint("MissingPermission")
    private fun readBluetooth(): BtSnapshot {
        val granted = PermissionHelper.hasBluetooth(appContext)
        if (!granted) return BtSnapshot(false, null, null, null)
        return runCatching {
            val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
                ?: return BtSnapshot(true, null, null, null)
            val adapter = bm.adapter ?: return BtSnapshot(true, null, null, null)
            val enabled = adapter.isEnabled
            if (!enabled) return BtSnapshot(true, false, false, null)

            var connectedName: String? = null
            var connected = false

            // 1. Check real BluetoothProfile proxies (A2DP & HEADSET)
            val proxyDevices = buildList {
                runCatching { a2dpProxy?.connectedDevices?.let { addAll(it) } }
                runCatching { headsetProxy?.connectedDevices?.let { addAll(it) } }
            }
            if (proxyDevices.isNotEmpty()) {
                connected = true
                connectedName = proxyDevices.firstNotNullOfOrNull { d ->
                    runCatching { d.name }.getOrNull()?.takeIf { it.isNotBlank() }
                }
            } else {
                // 2. Fallback to BluetoothAdapter profile connection state
                val stateConnected = runCatching {
                    adapter.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED ||
                        adapter.getProfileConnectionState(BluetoothProfile.HEADSET) == BluetoothProfile.STATE_CONNECTED ||
                        bm.getConnectedDevices(BluetoothProfile.A2DP).isNotEmpty() ||
                        bm.getConnectedDevices(BluetoothProfile.HEADSET).isNotEmpty()
                }.getOrDefault(false)
                connected = stateConnected
            }
            BtSnapshot(true, true, connected, connectedName)
        }.getOrElse { err ->
            Log.d(TAG, "readBluetooth failed: ${err.message}")
            BtSnapshot(granted, null, null, null)
        }
    }

    private data class WifiSnapshot(
        val enabled: Boolean?,
        val connected: Boolean,
        val signalLevel: Int?,
        val ssid: String?
    )

    @Suppress("DEPRECATION")
    private fun readWifi(latestCaps: NetworkCapabilities? = null): WifiSnapshot {
        val wm = runCatching { appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager }.getOrNull()
        val enabled = runCatching { wm?.isWifiEnabled }.getOrNull()
        val cm = connectivityManager ?: return WifiSnapshot(enabled, false, null, null)
        var connected = false
        var signalLevel: Int? = null
        var ssid: String? = null

        runCatching {
            val capsList = buildList {
                if (latestCaps != null && latestCaps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    add(latestCaps)
                } else {
                    cm.allNetworks.forEach { net ->
                        val c = cm.getNetworkCapabilities(net)
                        if (c != null && c.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) add(c)
                    }
                }
            }
            val caps = capsList.firstOrNull()
            if (caps != null) {
                connected = true
                var wifiInfo: WifiInfo? = null
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    wifiInfo = caps.transportInfo as? WifiInfo
                }
                if (wifiInfo == null && PermissionHelper.hasWifiState(appContext)) {
                    wifiInfo = runCatching { wm?.connectionInfo }.getOrNull()
                }
                val rssi = when {
                    wifiInfo != null -> wifiInfo.rssi
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> caps.signalStrength
                    else -> -127
                }
                signalLevel = if (rssi != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED && rssi != -127) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
                        wm.calculateSignalLevel(rssi).coerceIn(0, 4)
                    } else {
                        WifiManager.calculateSignalLevel(rssi, 5).coerceIn(0, 4)
                    }
                } else null

                val rawSsid = runCatching { wifiInfo?.ssid }.getOrNull()?.trim()?.removeSurrounding("\"")
                ssid = rawSsid?.takeIf {
                    it.isNotBlank() && !it.equals("<unknown ssid>", ignoreCase = true)
                }
            }
        }.onFailure { Log.d(TAG, "readWifi failed: ${it.message}") }

        return WifiSnapshot(
            enabled = if (connected) true else enabled,
            connected = connected,
            signalLevel = if (connected) signalLevel else null,
            ssid = if (connected) ssid else null
        )
    }

    private data class MobileSnapshot(
        val hasSim: Boolean,
        val connected: Boolean,
        val dataEnabled: Boolean?,
        val networkType: String?,
        val signalLevel: Int?,
        val serviceState: String?,
        val carrierName: String?
    )

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    private fun readMobile(): MobileSnapshot {
        val cm = connectivityManager
        val cellConnected = runCatching {
            cm?.allNetworks?.any { net ->
                cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true
            } == true
        }.getOrDefault(false)

        val dataEnabled = runCatching {
            Settings.Global.getInt(appContext.contentResolver, "mobile_data") == 1
        }.getOrNull()

        val tm = runCatching { appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager }.getOrNull()
            ?: return MobileSnapshot(false, cellConnected, dataEnabled, null, null, null, null)

        val simReady = runCatching { tm.simState == TelephonyManager.SIM_STATE_READY }.getOrDefault(false)
        val carrier = if (simReady) {
            runCatching { tm.networkOperatorName?.takeIf { it.isNotBlank() }?.uppercase() }.getOrNull()
        } else null

        val serviceState = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                when (tm.serviceState?.state) {
                    ServiceState.STATE_IN_SERVICE -> "IN_SERVICE"
                    ServiceState.STATE_EMERGENCY_ONLY -> "SOS"
                    ServiceState.STATE_OUT_OF_SERVICE -> "NO SERVICE"
                    ServiceState.STATE_POWER_OFF -> "POWER_OFF"
                    else -> null
                }
            } else null
        }.getOrNull()

        val signalLevel = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                tm.signalStrength?.level?.takeIf { it in 0..4 }
            } else null
        }.getOrNull()

        val netType = if (simReady && (cellConnected || serviceState == "IN_SERVICE")) {
            val rawType = if (PermissionHelper.hasReadPhoneState(appContext)) {
                runCatching { tm.dataNetworkType }.getOrNull()
            } else {
                runCatching { tm.networkType }.getOrNull()
            }
            rawType?.let { mapNetworkType(it) }
        } else null

        return MobileSnapshot(
            hasSim = simReady,
            connected = simReady && cellConnected,
            dataEnabled = dataEnabled,
            networkType = netType,
            signalLevel = if (simReady) signalLevel else null,
            serviceState = serviceState,
            carrierName = carrier
        )
    }

    private fun readVpn(): Boolean? = runCatching {
        val cm = connectivityManager ?: return null
        @Suppress("DEPRECATION")
        cm.allNetworks.any { net ->
            cm.getNetworkCapabilities(net)?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        }
    }.getOrNull()

    private fun readLocationEnabled(): Boolean? = runCatching {
        val lm = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }.getOrNull()

    private fun readHotspotEnabled(): Boolean? = runCatching {
        val wm = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager ?: return null
        val method = wm.javaClass.getDeclaredMethod("isWifiApEnabled")
        method.isAccessible = true
        method.invoke(wm) as? Boolean
    }.getOrNull()

    private fun readNextAlarmInfo(): Pair<String?, String?> = runCatching {
        val am = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null to null
        val alarm = am.nextAlarmClock ?: return null to null
        val now = System.currentTimeMillis()
        // Guard against stale alarms whose trigger time has already passed.
        if (alarm.triggerTime <= now) return null to null
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val pkg = runCatching { alarm.showIntent?.creatorPackage }.getOrNull()
        fmt.format(Date(alarm.triggerTime)) to pkg
    }.getOrDefault(null to null)

    private fun refreshBluetooth() {
        val bt = readBluetooth()
        _state.update {
            it.copy(
                btPermissionGranted = bt.permGranted,
                bluetoothEnabled = bt.enabled,
                bluetoothConnected = bt.connected,
                bluetoothDeviceName = bt.deviceName
            )
        }
    }

    private fun refreshWifiAndNetwork(caps: NetworkCapabilities? = null) {
        val wifi = readWifi(caps)
        val vpn = readVpn()
        _state.update {
            it.copy(
                wifiEnabled = wifi.enabled,
                wifiConnected = wifi.connected,
                wifiSignalLevel = wifi.signalLevel,
                wifiSsid = wifi.ssid,
                vpnActive = vpn
            )
        }
    }

    private fun refreshCarrierAndMobile() {
        val mob = readMobile()
        _state.update {
            it.copy(
                hasSim = mob.hasSim,
                mobileConnected = mob.connected,
                mobileDataEnabled = mob.dataEnabled,
                mobileNetworkType = mob.networkType,
                mobileSignalLevel = mob.signalLevel,
                mobileServiceState = mob.serviceState,
                carrierName = mob.carrierName,
                hasReadPhoneState = PermissionHelper.hasReadPhoneState(appContext)
            )
        }
    }

    private fun refreshVpn() {
        _state.update { it.copy(vpnActive = readVpn()) }
    }

    private fun refreshLocation() {
        _state.update {
            it.copy(
                locationEnabled = readLocationEnabled(),
                hasLocationPermission = PermissionHelper.hasLocation(appContext)
            )
        }
    }

    private fun refreshHotspot() {
        _state.update { it.copy(hotspotEnabled = readHotspotEnabled()) }
    }

    private fun refreshNextAlarm() {
        val (text, pkg) = readNextAlarmInfo()
        _state.update { it.copy(nextAlarmText = text, nextAlarmPackage = pkg) }
    }

    private fun refreshAirplaneMode() {
        _state.update { it.copy(airplaneModeOn = SystemControlHelper.readAirplaneModeOrNull(appContext)) }
    }

    private fun refreshBatterySaver() {
        _state.update { it.copy(batterySaverOn = SystemControlHelper.readBatterySaverOrNull(appContext)) }
    }

    private fun refreshDnd() {
        val raw = SystemControlHelper.readDndFilterRawOrNull(appContext)
        _state.update {
            it.copy(
                dndEnabled = SystemControlHelper.parseDndEnabledFromFilter(raw),
                dndFilterRaw = raw,
                hasDndPolicy = PermissionHelper.hasDndPolicy(appContext)
            )
        }
    }

    private fun refreshAudio() {
        _state.update {
            it.copy(
                ringerMode = SystemControlHelper.readRingerModeOrNull(appContext),
                volumeFraction = SystemControlHelper.readVolumeOrNull(appContext)
            )
        }
    }

    private fun refreshBrightness() {
        _state.update {
            it.copy(
                brightnessFraction = SystemControlHelper.readBrightnessOrNull(appContext),
                hasWriteSettings = PermissionHelper.hasWriteSettings(appContext)
            )
        }
    }

    private fun refreshRotation() {
        _state.update { it.copy(autoRotateOn = SystemControlHelper.readAutoRotateOrNull(appContext)) }
    }

    companion object {
        private const val TAG = "LaunchLiveState"

        internal fun parseBatteryIntent(intent: Intent?): Pair<Int?, Boolean?> {
            if (intent == null) return null to null
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (level < 0 || scale <= 0) return null to null
            val pct = ((level * 100) / scale).coerceIn(0, 100)
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val charging = if (status == -1) null else {
                status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
            return pct to charging
        }

        @Suppress("DEPRECATION")
        internal fun mapNetworkType(type: Int): String? = when (type) {
            TelephonyManager.NETWORK_TYPE_NR -> "5G"
            TelephonyManager.NETWORK_TYPE_LTE -> "LTE"
            TelephonyManager.NETWORK_TYPE_HSPAP -> "4G+"
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA,
            TelephonyManager.NETWORK_TYPE_UMTS,
            TelephonyManager.NETWORK_TYPE_EVDO_0,
            TelephonyManager.NETWORK_TYPE_EVDO_A,
            TelephonyManager.NETWORK_TYPE_EVDO_B -> "3G"
            TelephonyManager.NETWORK_TYPE_EDGE -> "E"
            TelephonyManager.NETWORK_TYPE_GPRS,
            TelephonyManager.NETWORK_TYPE_CDMA,
            TelephonyManager.NETWORK_TYPE_1xRTT -> "2G"
            TelephonyManager.NETWORK_TYPE_IWLAN -> "4G"
            else -> null
        }
    }
}
