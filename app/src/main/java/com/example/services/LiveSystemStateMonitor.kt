package com.example.services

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
import android.telephony.TelephonyManager
import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

@Immutable
data class LiveSystemState(
    val batteryPct: Int = 0,
    val isCharging: Boolean = false,
    val btPermissionGranted: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val bluetoothConnected: Boolean = false,
    val wifiConnected: Boolean = false,
    val wifiSignalLevel: Int = 0, // 0..4
    val mobileConnected: Boolean = false,
    val carrierName: String? = null,
    val hasSim: Boolean = false,
    val airplaneModeOn: Boolean = false,
    val dndEnabled: Boolean = false,
    val autoRotateOn: Boolean = true,
    val batterySaverOn: Boolean = false,
    val torchOn: Boolean = false,
    val ringerMode: Int = AudioManager.RINGER_MODE_NORMAL,
    val brightnessFraction: Float = 0.5f,
    val volumeFraction: Float = 0.5f
) {
    val rotationLocked: Boolean get() = !autoRotateOn
    val ringerMuted: Boolean get() = ringerMode != AudioManager.RINGER_MODE_NORMAL
    val ringerLabel: String
        get() = when (ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> "Silent"
            AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
            else -> "Ring"
        }
}

/**
 * Single lifecycle-aware source of truth for real device status (Home status line + Control Panel tiles).
 * Registers BroadcastReceivers, ConnectivityManager.NetworkCallback, ContentObservers, and TorchCallback
 * on start() and cleanly unregisters everything on stop() with zero leaks.
 */
class LiveSystemStateMonitor(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val _state = MutableStateFlow(LiveSystemState())
    val state: StateFlow<LiveSystemState> = _state.asStateFlow()

    @Volatile
    private var started = false
    private var torchCameraId: String? = null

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
                BluetoothAdapter.ACTION_STATE_CHANGED,
                BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED -> refreshBluetooth()
                Intent.ACTION_AIRPLANE_MODE_CHANGED -> refreshAirplaneMode()
                PowerManager.ACTION_POWER_SAVE_MODE_CHANGED -> refreshBatterySaver()
                android.app.NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> refreshDnd()
                AudioManager.RINGER_MODE_CHANGED_ACTION,
                "android.media.VOLUME_CHANGED_ACTION" -> refreshAudio()
            }
        }
    }

    private val settingsObserver = object : ContentObserver(mainHandler) {
        override fun onChange(selfChange: Boolean) {
            refreshBrightness()
            refreshRotation()
            refreshAirplaneMode()
        }
    }

    private val wifiCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshNetwork()
        }

        override fun onLost(network: Network) {
            refreshNetwork()
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            refreshNetwork()
        }
    }

    private val cellCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            refreshNetwork()
        }

        override fun onLost(network: Network) {
            refreshNetwork()
        }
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
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothAdapter.ACTION_CONNECTION_STATE_CHANGED)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
            addAction(android.app.NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction("android.media.VOLUME_CHANGED_ACTION")
        }
        runCatching {
            ContextCompat.registerReceiver(appContext, stateReceiver, filter, ContextCompat.RECEIVER_EXPORTED)
        }.onFailure { err ->
            Log.d("LaunchState", "registerReceiver failed: ${err.message}")
        }

        runCatching {
            val wifiReq = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            connectivityManager?.registerNetworkCallback(wifiReq, wifiCallback)
        }.onFailure { Log.d("LaunchState", "wifiCallback failed: ${it.message}") }

        runCatching {
            val cellReq = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_CELLULAR)
                .build()
            connectivityManager?.registerNetworkCallback(cellReq, cellCallback)
        }.onFailure { Log.d("LaunchState", "cellCallback failed: ${it.message}") }

        runCatching {
            val cr = appContext.contentResolver
            cr.registerContentObserver(Settings.System.getUriFor(Settings.System.SCREEN_BRIGHTNESS), false, settingsObserver)
            cr.registerContentObserver(Settings.System.getUriFor(Settings.System.ACCELEROMETER_ROTATION), false, settingsObserver)
            cr.registerContentObserver(Settings.Global.getUriFor(Settings.Global.AIRPLANE_MODE_ON), false, settingsObserver)
        }.onFailure { Log.d("LaunchState", "settingsObserver failed: ${it.message}") }

        runCatching {
            cameraManager?.registerTorchCallback(torchCallback, mainHandler)
        }.onFailure { Log.d("LaunchState", "torchCallback failed: ${it.message}") }

        refreshAll()
    }

    fun stop() {
        if (!started) return
        started = false
        runCatching { appContext.unregisterReceiver(stateReceiver) }
        runCatching { connectivityManager?.unregisterNetworkCallback(wifiCallback) }
        runCatching { connectivityManager?.unregisterNetworkCallback(cellCallback) }
        runCatching { appContext.contentResolver.unregisterContentObserver(settingsObserver) }
        runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
    }

    fun refreshAll() {
        runCatching {
            _state.value = readSnapshot(currentTorchOn = _state.value.torchOn)
        }.onFailure { err ->
            Log.d("LaunchState", "refreshAll failed: ${err.message}")
        }
    }

    private fun readSnapshot(currentTorchOn: Boolean = false): LiveSystemState {
        val batteryIntent = runCatching {
            appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()
        val (pct, charging) = parseBatteryIntent(batteryIntent)
        val (btPerm, btEnabled, btConnected) = readBluetooth()
        val (wifiOn, wifiLevel, cellOn) = readNetwork()
        val (hasSim, carrier) = readCarrier()
        return LiveSystemState(
            batteryPct = pct,
            isCharging = charging,
            btPermissionGranted = btPerm,
            bluetoothEnabled = btEnabled,
            bluetoothConnected = btConnected,
            wifiConnected = wifiOn,
            wifiSignalLevel = wifiLevel,
            mobileConnected = cellOn,
            carrierName = carrier,
            hasSim = hasSim,
            airplaneModeOn = SystemControlHelper.isAirplaneModeOn(appContext),
            dndEnabled = SystemControlHelper.isDndEnabled(appContext),
            autoRotateOn = SystemControlHelper.isAutoRotateOn(appContext),
            batterySaverOn = SystemControlHelper.isBatterySaverOn(appContext),
            torchOn = currentTorchOn,
            ringerMode = SystemControlHelper.getRingerMode(appContext),
            brightnessFraction = SystemControlHelper.getBrightnessFraction(appContext),
            volumeFraction = SystemControlHelper.getVolumeFraction(appContext)
        )
    }

    private fun parseBatteryIntent(intent: Intent?): Pair<Int, Boolean> {
        if (intent == null) return 0 to false
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val pct = if (level >= 0) ((level * 100) / scale).coerceIn(0, 100) else 0
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        return pct to charging
    }

    @Suppress("MissingPermission")
    private fun readBluetooth(): Triple<Boolean, Boolean, Boolean> {
        val granted = PermissionHelper.hasBluetooth(appContext)
        if (!granted) return Triple(false, false, false)
        return runCatching {
            val bm = appContext.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val adapter = bm?.adapter ?: return Triple(true, false, false)
            val enabled = adapter.isEnabled
            if (!enabled) return Triple(true, false, false)
            val connected = runCatching {
                bm.getConnectedDevices(BluetoothProfile.A2DP).isNotEmpty() ||
                    bm.getConnectedDevices(BluetoothProfile.HEADSET).isNotEmpty() ||
                    adapter.getProfileConnectionState(BluetoothProfile.HEADSET) == BluetoothProfile.STATE_CONNECTED ||
                    adapter.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothProfile.STATE_CONNECTED
            }.getOrDefault(false)
            Triple(true, true, connected)
        }.getOrDefault(Triple(granted, false, false))
    }

    @Suppress("DEPRECATION")
    private fun readNetwork(): Triple<Boolean, Int, Boolean> {
        val cm = connectivityManager ?: return Triple(false, 0, false)
        var wifiOn = false
        var wifiLevel = 0
        var cellOn = false
        runCatching {
            cm.allNetworks.forEach { net ->
                val caps = cm.getNetworkCapabilities(net) ?: return@forEach
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
                    wifiOn = true
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val rssi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            (caps.transportInfo as? WifiInfo)?.rssi ?: caps.signalStrength
                        } else {
                            caps.signalStrength
                        }
                        wifiLevel = if (rssi != NetworkCapabilities.SIGNAL_STRENGTH_UNSPECIFIED && rssi != -127) {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                val wm = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
                                wm?.calculateSignalLevel(rssi)?.coerceIn(0, 4) ?: 3
                            } else {
                                WifiManager.calculateSignalLevel(rssi, 5).coerceIn(0, 4)
                            }
                        } else 3
                    } else {
                        wifiLevel = 3
                    }
                }
                if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
                    cellOn = true
                }
            }
        }
        return Triple(wifiOn, wifiLevel, cellOn)
    }

    private fun readCarrier(): Pair<Boolean, String?> = runCatching {
        val tm = appContext.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
            ?: return false to null
        val simReady = tm.simState == TelephonyManager.SIM_STATE_READY
        if (!simReady) return false to null
        val name = tm.networkOperatorName?.takeIf { it.isNotBlank() }?.uppercase()
        true to name
    }.getOrDefault(false to null)

    private fun refreshBluetooth() {
        val (perm, enabled, connected) = readBluetooth()
        _state.update { it.copy(btPermissionGranted = perm, bluetoothEnabled = enabled, bluetoothConnected = connected) }
    }

    private fun refreshNetwork() {
        val (wifiOn, wifiLevel, cellOn) = readNetwork()
        val (hasSim, carrier) = readCarrier()
        _state.update { it.copy(wifiConnected = wifiOn, wifiSignalLevel = wifiLevel, mobileConnected = cellOn, hasSim = hasSim, carrierName = carrier) }
    }

    private fun refreshAirplaneMode() {
        _state.update { it.copy(airplaneModeOn = SystemControlHelper.isAirplaneModeOn(appContext)) }
    }

    private fun refreshBatterySaver() {
        _state.update { it.copy(batterySaverOn = SystemControlHelper.isBatterySaverOn(appContext)) }
    }

    private fun refreshDnd() {
        _state.update { it.copy(dndEnabled = SystemControlHelper.isDndEnabled(appContext)) }
    }

    private fun refreshAudio() {
        _state.update {
            it.copy(
                ringerMode = SystemControlHelper.getRingerMode(appContext),
                volumeFraction = SystemControlHelper.getVolumeFraction(appContext)
            )
        }
    }

    private fun refreshBrightness() {
        _state.update { it.copy(brightnessFraction = SystemControlHelper.getBrightnessFraction(appContext)) }
    }

    private fun refreshRotation() {
        _state.update { it.copy(autoRotateOn = SystemControlHelper.isAutoRotateOn(appContext)) }
    }
}
