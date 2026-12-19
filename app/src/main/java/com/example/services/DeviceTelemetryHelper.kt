package com.example.services

import android.app.ActivityManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Environment
import android.os.StatFs
import androidx.core.content.ContextCompat
import android.Manifest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/** Live hardware telemetry helpers for Storage/RAM, Bluetooth devices, and Steps counter widgets. */
object DeviceTelemetryHelper {

    data class SystemUsage(
        val storageUsedGb: Float,
        val storageTotalGb: Float,
        val ramUsedGb: Float,
        val ramTotalGb: Float
    ) {
        val storagePct: Int get() = if (storageTotalGb > 0f) ((storageUsedGb / storageTotalGb) * 100).roundToInt().coerceIn(0, 100) else 0
        val ramPct: Int get() = if (ramTotalGb > 0f) ((ramUsedGb / ramTotalGb) * 100).roundToInt().coerceIn(0, 100) else 0
    }

    fun getSystemUsage(context: Context): SystemUsage {
        val stat = runCatching { StatFs(Environment.getDataDirectory().path) }.getOrNull()
        val totalBytes = stat?.totalBytes ?: 1L
        val availBytes = stat?.availableBytes ?: 0L
        val storageTotalGb = totalBytes / (1024f * 1024f * 1024f)
        val storageUsedGb = (totalBytes - availBytes).coerceAtLeast(0L) / (1024f * 1024f * 1024f)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        runCatching { am.getMemoryInfo(mi) }
        val ramTotalGb = mi.totalMem / (1024f * 1024f * 1024f)
        val ramUsedGb = (mi.totalMem - mi.availMem).coerceAtLeast(0L) / (1024f * 1024f * 1024f)
        return SystemUsage(storageUsedGb, storageTotalGb, ramUsedGb, ramTotalGb)
    }

    fun getConnectedBluetoothNames(context: Context): List<String> {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.BLUETOOTH_CONNECT
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) return emptyList()
        return runCatching {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager
            val adapter: BluetoothAdapter = bm.adapter ?: return emptyList()
            @Suppress("MissingPermission")
            adapter.bondedDevices?.take(3)?.mapNotNull { d -> d.name?.takeIf { it.isNotBlank() } }.orEmpty()
        }.getOrDefault(emptyList())
    }

    private val _stepsCount = MutableStateFlow(0)
    val stepsCount: StateFlow<Int> = _stepsCount.asStateFlow()
    private var stepListenerRegistered = false

    fun ensureStepCounterListening(context: Context) {
        if (stepListenerRegistered) return
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return
        runCatching {
            sm.registerListener(
                object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        val v = event?.values?.firstOrNull()?.toInt() ?: return
                        _stepsCount.value = v
                    }
                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
                },
                sensor,
                SensorManager.SENSOR_DELAY_UI
            )
            stepListenerRegistered = true
        }
    }
}
