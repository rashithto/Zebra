package com.example.services

import android.content.Context
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.media.AudioManager
import android.os.Build
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class PrivacyState(
    val cameraInUse: Boolean = false,
    val micInUse: Boolean = false,
    val locationActive: Boolean = false
) {
    val anyActive: Boolean get() = cameraInUse || micInUse || locationActive
}

/**
 * Monitors camera/mic/location activity using public Android callbacks where allowed.
 * Note: Android 12+ restricts third-party apps from reading exact *other-app* privacy indicators,
 * so camera availability reflects sensors currently held, mic checks active recording configurations,
 * and location checks whether system location services are actively enabled.
 */
object PrivacyIndicatorHelper {
    private val _state = MutableStateFlow(PrivacyState())
    val state: StateFlow<PrivacyState> = _state.asStateFlow()

    private var registered = false
    private val unavailableCameras = ConcurrentHashMap.newKeySet<String>()

    fun ensureRegistered(context: Context) {
        if (registered) return
        registered = true
        val appCtx = context.applicationContext

        runCatching {
            val cm = appCtx.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return@runCatching
            cm.registerAvailabilityCallback(object : CameraManager.AvailabilityCallback() {
                override fun onCameraAvailable(cameraId: String) {
                    unavailableCameras.remove(cameraId)
                    _state.value = _state.value.copy(cameraInUse = unavailableCameras.isNotEmpty())
                }

                override fun onCameraUnavailable(cameraId: String) {
                    unavailableCameras.add(cameraId)
                    _state.value = _state.value.copy(cameraInUse = unavailableCameras.isNotEmpty())
                }
            }, null)
        }

        refresh(appCtx)
    }

    fun refresh(context: Context) {
        val mic = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                am?.activeRecordingConfigurations?.isNotEmpty() == true
            } else false
        }.getOrDefault(false)

        val loc = runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@runCatching false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lm.isLocationEnabled
            } else {
                lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
            }
        }.getOrDefault(false)

        _state.value = _state.value.copy(
            micInUse = mic,
            locationActive = loc && PermissionHelper.hasLocation(context)
        )
    }
}
