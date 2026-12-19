package com.example.services

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class BtDeviceItem(
    val address: String,
    val name: String,
    val isPaired: Boolean,
    val isConnected: Boolean,
    val isAudio: Boolean
)

/** Real paired & nearby Bluetooth helper with graceful Android 12–15 fallback to system Bluetooth panel. */
object BluetoothHelper {

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _nearbyDevices = MutableStateFlow<List<BtDeviceItem>>(emptyList())
    val nearbyDevices: StateFlow<List<BtDeviceItem>> = _nearbyDevices.asStateFlow()

    private var activeReceiver: BroadcastReceiver? = null

    private fun adapter(context: Context): BluetoothAdapter? = runCatching {
        val mgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        mgr?.adapter
    }.getOrNull()

    fun isEnabled(context: Context): Boolean = runCatching { adapter(context)?.isEnabled == true }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    fun getPairedDevices(context: Context): List<BtDeviceItem> {
        if (!PermissionHelper.hasBluetooth(context)) return emptyList()
        val bt = adapter(context) ?: return emptyList()
        if (!bt.isEnabled) return emptyList()

        val connectedAddrs = runCatching {
            val mgr = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            val fromA2dp = mgr?.getConnectedDevices(BluetoothProfile.HEADSET).orEmpty().map { it.address }
            fromA2dp.toSet()
        }.getOrDefault(emptySet())

        return runCatching {
            bt.bondedDevices.orEmpty().mapNotNull { dev ->
                val addr = runCatching { dev.address }.getOrNull()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val isConnected = addr in connectedAddrs || isDeviceConnectedReflect(dev)
                val major = runCatching { dev.bluetoothClass?.majorDeviceClass ?: 0 }.getOrDefault(0)
                val isAudio = major == 0x0400 // Audio/Video
                val devName = runCatching { dev.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: addr
                BtDeviceItem(
                    address = addr,
                    name = devName,
                    isPaired = true,
                    isConnected = isConnected,
                    isAudio = isAudio
                )
            }.sortedWith(compareByDescending<BtDeviceItem> { it.isConnected }.thenBy { it.name.lowercase() })
        }.getOrDefault(emptyList())
    }

    private fun isDeviceConnectedReflect(device: BluetoothDevice): Boolean = runCatching {
        val m = device.javaClass.getMethod("isConnected")
        m.invoke(device) as? Boolean == true
    }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    fun startDiscovery(context: Context) {
        if (!PermissionHelper.hasBluetooth(context)) return
        val bt = adapter(context) ?: return
        if (!bt.isEnabled) return
        stopDiscovery(context)
        _nearbyDevices.value = emptyList()
        val found = mutableMapOf<String, BtDeviceItem>()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    BluetoothDevice.ACTION_FOUND -> {
                        val dev = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                        } else {
                            @Suppress("DEPRECATION")
                            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                        } ?: return
                        val addr = runCatching { dev.address }.getOrNull()?.takeIf { it.isNotBlank() } ?: return
                        val name = runCatching { dev.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: return
                        val paired = runCatching { dev.bondState == BluetoothDevice.BOND_BONDED }.getOrDefault(false)
                        if (!paired) {
                            found[addr] = BtDeviceItem(addr, name, isPaired = false, isConnected = false, isAudio = false)
                            _nearbyDevices.value = found.values.toList()
                        }
                    }
                    BluetoothAdapter.ACTION_DISCOVERY_FINISHED -> {
                        _isScanning.value = false
                    }
                }
            }
        }
        runCatching {
            val filter = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_FOUND)
                addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED)
            }
            ContextCompat.registerReceiver(
                context.applicationContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_EXPORTED
            )
            activeReceiver = receiver
            bt.startDiscovery()
            _isScanning.value = true
        }.onFailure {
            activeReceiver = null
            _isScanning.value = false
        }
    }

    @SuppressLint("MissingPermission")
    fun stopDiscovery(context: Context) {
        activeReceiver?.let { r ->
            runCatching { context.applicationContext.unregisterReceiver(r) }
            activeReceiver = null
        }
        runCatching {
            if (PermissionHelper.hasBluetooth(context)) adapter(context)?.cancelDiscovery()
        }
        _isScanning.value = false
    }

    /**
     * Attempts best-effort connect/disconnect for paired devices; on modern Android where
     * direct hidden profile calls are restricted, opens system Bluetooth settings cleanly.
     */
    @SuppressLint("MissingPermission")
    fun toggleDeviceConnection(context: Context, item: BtDeviceItem): String {
        if (!PermissionHelper.hasBluetooth(context)) {
            SystemControlHelper.openSystemPanel(context, "bluetooth")
            return "Grant Nearby Devices or use system Bluetooth"
        }
        val bt = adapter(context) ?: run {
            SystemControlHelper.openSystemPanel(context, "bluetooth")
            return "Bluetooth unavailable"
        }
        val device = runCatching { bt.getRemoteDevice(item.address) }.getOrNull() ?: run {
            SystemControlHelper.openSystemPanel(context, "bluetooth")
            return "Opening system Bluetooth"
        }
        if (!item.isPaired) {
            val ok = runCatching { device.createBond() }.getOrDefault(false)
            return if (ok) "Pairing with ${item.name}..." else {
                SystemControlHelper.openSystemPanel(context, "bluetooth")
                "Open Bluetooth settings to pair ${item.name}"
            }
        }
        val invoked = runCatching {
            val methodName = if (item.isConnected) "disconnect" else "connect"
            bt.getProfileProxy(
                context,
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                        runCatching {
                            val m = proxy.javaClass.getMethod(methodName, BluetoothDevice::class.java)
                            m.invoke(proxy, device)
                        }
                        runCatching { bt.closeProfileProxy(profile, proxy) }
                    }
                    override fun onServiceDisconnected(profile: Int) = Unit
                },
                BluetoothProfile.A2DP
            )
            true
        }.getOrDefault(false)

        if (!invoked) {
            SystemControlHelper.openSystemPanel(context, "bluetooth")
            return "Android blocked direct control — opened Bluetooth settings"
        }
        return if (item.isConnected) "Disconnecting ${item.name}" else "Connecting ${item.name}"
    }
}
