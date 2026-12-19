package com.example.services

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.AppOpsManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Typeface
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.provider.Settings
import android.util.Log
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.resume

enum class DirectToggleAccessStatus(val label: String) {
    READY("Ready"),
    RESTRICTED_BLOCKED("Restricted settings blocked"),
    ACCESSIBILITY_OFF("Accessibility off")
}

enum class QsOpenMethod(val displayLabel: String) {
    GLOBAL_QUICK_SETTINGS("GLOBAL_ACTION_QUICK_SETTINGS"),
    GLOBAL_NOTIFICATIONS_EXPAND("GLOBAL_ACTION_NOTIFICATIONS + expand"),
    SWIPE_TOP_RIGHT("Swipe top-right (Control Center)"),
    SWIPE_TOP_LEFT("Swipe top-left")
}

data class ToggleExecutionResult(
    val succeeded: Boolean,
    val methodUsed: QsOpenMethod?,
    val tilesFound: List<String>,
    val reason: String
)

/**
 * User-initiated Quick Settings toggle helper using AccessibilityService, tuned for HyperOS 3 (Android 16).
 *
 * Privacy contract:
 * - Screen content is inspected ONLY during an explicit user tile tap.
 * - Arbitrary node text, notification text, and contentDescriptions are NEVER stored or logged.
 * - Only predefined canonical tile alias names (e.g., "Wi-Fi", "Bluetooth") are recorded for self-check.
 */
object AccessibilityToggleController {
    private const val TAG = "LaunchA11yToggle"
    private const val PREFS_NAME = "launch_accessibility_toggles"
    private const val KEY_LAST_OPEN_METHOD = "last_open_method"
    private const val KEY_LAST_RESULT = "last_result"
    private const val KEY_LAST_TILES_FOUND = "last_tiles_found"

    private const val WINDOW_WAIT_TIMEOUT_MS = 1500L
    private const val STATE_CHANGE_TIMEOUT_MS = 1500L
    private const val CLOSE_CHECK_TIMEOUT_MS = 450L
    private const val GESTURE_TIMEOUT_MS = 900L

    private const val OP_ACCESS_RESTRICTED_SETTINGS = "android:access_restricted_settings"

    private val busyFlag = AtomicBoolean(false)
    private val _isRunning = MutableStateFlow(false)
    val isRunningState: StateFlow<Boolean> = _isRunning.asStateFlow()

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var screenOffCancelled = false

    @Volatile
    private var windowEventSignal: Channel<Unit>? = null

    @Volatile
    private var contentEventSignal: Channel<Unit>? = null

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    @Volatile
    private var coverView: View? = null

    @Volatile
    private var coverWindowManager: WindowManager? = null

    @Volatile
    private var cachedLastMethod: QsOpenMethod? = null

    @Volatile
    private var cachedLastResult: String? = null

    @Volatile
    private var cachedLastTiles: List<String>? = null

    private val rejectedTokens = listOf(
        "calling", "call", "assistant", "scanning", "printing",
        "direct", "share", "casting", "cast", "tethered"
    )

    internal data class TileSpec(
        val target: String,
        val canonicalLabel: String,
        val englishAliases: List<String>,
        val idPatterns: List<String>,
        val systemUiStringKeys: List<String>
    )

    internal val supportedSpecs: List<TileSpec> = listOf(
        TileSpec(
            target = "wifi",
            canonicalLabel = "Wi-Fi",
            englishAliases = listOf("wi-fi", "wifi", "wlan", "wi-fi network", "wifi network", "wireless lan"),
            idPatterns = listOf("tile_wifi", "qs_tile_wifi", "wifi_tile", "wlan", "wifi"),
            systemUiStringKeys = listOf("quick_settings_wifi_label", "quick_settings_internet_label")
        ),
        TileSpec(
            target = "data",
            canonicalLabel = "Mobile data",
            englishAliases = listOf("mobile data", "cellular data", "mobile network", "cellular network", "cellular"),
            idPatterns = listOf("mobile_data", "mobiledata", "tile_cell", "qs_tile_mobile", "cellular", "mobile_network"),
            systemUiStringKeys = listOf("quick_settings_cellular_detail_title", "mobile_data_settings_title", "data_connection")
        ),
        TileSpec(
            target = "bluetooth",
            canonicalLabel = "Bluetooth",
            englishAliases = listOf("bluetooth"),
            idPatterns = listOf("bluetooth", "bt_tile", "tile_bt", "qs_tile_bt"),
            systemUiStringKeys = listOf("quick_settings_bluetooth_label")
        ),
        TileSpec(
            target = "airplane",
            canonicalLabel = "Airplane mode",
            englishAliases = listOf("airplane mode", "flight mode", "aeroplane mode", "airplane", "flight"),
            idPatterns = listOf("airplane", "flight_mode", "aeroplane", "flight"),
            systemUiStringKeys = listOf("quick_settings_airplane_mode_label", "airplane_mode")
        ),
        TileSpec(
            target = "hotspot",
            canonicalLabel = "Hotspot",
            englishAliases = listOf("hotspot", "mobile hotspot", "personal hotspot", "wi-fi hotspot", "wifi hotspot", "tethering"),
            idPatterns = listOf("hotspot", "wifi_ap", "tether"),
            systemUiStringKeys = listOf("quick_settings_hotspot_label")
        ),
        TileSpec(
            target = "location",
            canonicalLabel = "Location",
            englishAliases = listOf("location", "gps", "location services"),
            idPatterns = listOf("location", "gps_tile"),
            systemUiStringKeys = listOf("quick_settings_location_label")
        )
    )

    private val localizedAliasesByLang: Map<String, Map<String, List<String>>> = mapOf(
        "es" to mapOf(
            "wifi" to listOf("wi-fi", "wlan"),
            "data" to listOf("datos móviles", "datos moviles", "red móvil", "red movil"),
            "bluetooth" to listOf("bluetooth"),
            "airplane" to listOf("modo avión", "modo avion"),
            "hotspot" to listOf("punto de acceso", "zona wifi", "zona wi-fi"),
            "location" to listOf("ubicación", "ubicacion")
        ),
        "fr" to mapOf(
            "wifi" to listOf("wi-fi", "wlan"),
            "data" to listOf("données mobiles", "donnees mobiles", "réseau mobile"),
            "bluetooth" to listOf("bluetooth"),
            "airplane" to listOf("mode avion"),
            "hotspot" to listOf("point d'accès", "partage de connexion"),
            "location" to listOf("localisation", "position")
        ),
        "de" to mapOf(
            "wifi" to listOf("wlan", "wi-fi"),
            "data" to listOf("mobile daten", "mobilfunknetz"),
            "bluetooth" to listOf("bluetooth"),
            "airplane" to listOf("flugmodus"),
            "hotspot" to listOf("hotspot", "mobiler hotspot"),
            "location" to listOf("standort")
        ),
        "pt" to mapOf(
            "wifi" to listOf("wi-fi", "wlan"),
            "data" to listOf("dados móveis", "dados moveis", "rede móvel"),
            "bluetooth" to listOf("bluetooth"),
            "airplane" to listOf("modo avião", "modo aviao"),
            "hotspot" to listOf("ponto de acesso", "hotspot"),
            "location" to listOf("localização", "localizacao")
        ),
        "it" to mapOf(
            "wifi" to listOf("wi-fi", "wlan"),
            "data" to listOf("dati mobili", "rete mobile"),
            "bluetooth" to listOf("bluetooth"),
            "airplane" to listOf("modalità aereo", "modalita aereo"),
            "hotspot" to listOf("hotspot", "hotspot personale"),
            "location" to listOf("posizione")
        ),
        "tr" to mapOf(
            "wifi" to listOf("wi-fi", "kablosuz"),
            "data" to listOf("mobil veri", "hücresel veri"),
            "bluetooth" to listOf("bluetooth"),
            "airplane" to listOf("uçak modu", "ucak modu"),
            "hotspot" to listOf("hotspot", "etkin nokta"),
            "location" to listOf("konum")
        ),
        "ru" to mapOf(
            "wifi" to listOf("wi-fi", "wlan"),
            "data" to listOf("мобильные данные", "передача данных", "мобильная сеть"),
            "bluetooth" to listOf("bluetooth"),
            "airplane" to listOf("режим полета", "в самолете"),
            "hotspot" to listOf("точка доступа"),
            "location" to listOf("местоположение", "геоданные")
        ),
        "ar" to mapOf(
            "wifi" to listOf("واي فاي", "wi-fi", "wlan"),
            "data" to listOf("بيانات الجوال", "بيانات الهاتف", "الشبكة الخلوية"),
            "bluetooth" to listOf("البلوتوث", "بلوتوث", "bluetooth"),
            "airplane" to listOf("وضع الطيران"),
            "hotspot" to listOf("نقطة الاتصال", "نقطة اتصال"),
            "location" to listOf("الموقع")
        ),
        "hi" to mapOf(
            "wifi" to listOf("वाई-फ़ाई", "वाई-फाई", "wi-fi", "wlan"),
            "data" to listOf("मोबाइल डेटा", "सेल्युलर डेटा"),
            "bluetooth" to listOf("ब्लूटूथ", "bluetooth"),
            "airplane" to listOf("हवाई जहाज़ मोड", "एयरप्लेन मोड", "फ़्लाइट मोड"),
            "hotspot" to listOf("हॉटस्पॉट", "मोबाइल हॉटस्पॉट"),
            "location" to listOf("लोकेशन", "स्थान")
        ),
        "id" to mapOf(
            "wifi" to listOf("wi-fi", "wlan"),
            "data" to listOf("data seluler", "jaringan seluler"),
            "bluetooth" to listOf("bluetooth"),
            "airplane" to listOf("mode pesawat"),
            "hotspot" to listOf("hotspot", "hotspot seluler"),
            "location" to listOf("lokasi")
        ),
        "zh" to mapOf(
            "wifi" to listOf("wlan", "wi-fi", "无线局域网", "無線網路"),
            "data" to listOf("移动数据", "行動數據", "蜂窝数据"),
            "bluetooth" to listOf("蓝牙", "藍牙", "bluetooth"),
            "airplane" to listOf("飞行模式", "飛航模式"),
            "hotspot" to listOf("热点", "個人熱點", "移动热点"),
            "location" to listOf("位置信息", "定位", "位置")
        ),
        "ja" to mapOf(
            "wifi" to listOf("wi-fi", "wlan"),
            "data" to listOf("モバイルデータ", "モバイルネットワーク"),
            "bluetooth" to listOf("bluetooth"),
            "airplane" to listOf("機内モード"),
            "hotspot" to listOf("テザリング", "ホットスポット"),
            "location" to listOf("位置情報")
        ),
        "ko" to mapOf(
            "wifi" to listOf("wi-fi", "와이파이"),
            "data" to listOf("모바일 데이터", "모바일 네트워크"),
            "bluetooth" to listOf("bluetooth", "블루투스"),
            "airplane" to listOf("비행기 탑승 모드", "비행기 모드"),
            "hotspot" to listOf("핫스팟", "모바일 핫스팟"),
            "location" to listOf("위치")
        )
    )

    fun isRunning(): Boolean = busyFlag.get()

    fun isTargetSupported(target: String): Boolean = supportedSpecs.any { it.target == target }

    fun getAccessStatus(context: Context): DirectToggleAccessStatus {
        val connected = LaunchAccessibilityService.isAvailable()
        if (connected) return DirectToggleAccessStatus.READY
        val restrictedState = readRestrictedSettingsState(context)
        return evaluateAccessStatus(
            serviceConnected = false,
            restrictedBlocked = restrictedState == "BLOCKED"
        )
    }

    /**
     * Checks Android 13+ (API 33+) restricted settings AppOps status without throwing.
     * Returns "ALLOWED", "BLOCKED", "N/A", or "UNKNOWN".
     */
    fun readRestrictedSettingsState(context: Context): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return "N/A"
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager
                ?: return "UNKNOWN"
            val mode = appOps.unsafeCheckOpNoThrow(
                OP_ACCESS_RESTRICTED_SETTINGS,
                Process.myUid(),
                context.packageName
            )
            when (mode) {
                AppOpsManager.MODE_ALLOWED -> "ALLOWED"
                AppOpsManager.MODE_IGNORED, AppOpsManager.MODE_ERRORED -> "BLOCKED"
                else -> "UNKNOWN"
            }
        } catch (e: SecurityException) {
            Log.d(TAG, "readRestrictedSettingsState denied: ${e.message}")
            "UNKNOWN"
        } catch (e: Exception) {
            Log.d(TAG, "readRestrictedSettingsState failed: ${e.message}")
            "UNKNOWN"
        }
    }

    fun getLastWorkingMethod(context: Context): QsOpenMethod? {
        cachedLastMethod?.let { return it }
        val raw = runCatching {
            prefs(context).getString(KEY_LAST_OPEN_METHOD, null)
        }.getOrNull() ?: return null
        return QsOpenMethod.entries.firstOrNull { it.name == raw }?.also { cachedLastMethod = it }
    }

    fun getLastResult(context: Context): String {
        cachedLastResult?.let { return it }
        return runCatching {
            prefs(context).getString(KEY_LAST_RESULT, null)
        }.getOrNull()?.also { cachedLastResult = it } ?: "NONE YET"
    }

    fun getLastTilesFound(context: Context): List<String> {
        cachedLastTiles?.let { return it }
        val raw = runCatching {
            prefs(context).getString(KEY_LAST_TILES_FOUND, null)
        }.getOrNull().orEmpty()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.also { cachedLastTiles = it }
    }

    private fun saveMeta(
        context: Context,
        method: QsOpenMethod? = null,
        result: String,
        tilesFound: List<String>? = null
    ) {
        if (method != null) cachedLastMethod = method
        cachedLastResult = result
        if (tilesFound != null) cachedLastTiles = tilesFound
        runCatching {
            val ed = prefs(context).edit().putString(KEY_LAST_RESULT, result)
            if (method != null) ed.putString(KEY_LAST_OPEN_METHOD, method.name)
            if (tilesFound != null) ed.putString(KEY_LAST_TILES_FOUND, tilesFound.joinToString(", "))
            ed.apply()
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /**
     * Called from LaunchAccessibilityService.onAccessibilityEvent.
     * STRICT PRIVACY: immediately returns when idle and never reads, stores, or logs event text/content.
     */
    fun onAccessibilityEvent(eventType: Int) {
        if (!busyFlag.get()) return
        when (eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> windowEventSignal?.trySend(Unit)
            AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED -> contentEventSignal?.trySend(Unit)
        }
    }

    /** Called immediately when ACTION_SCREEN_OFF fires or AccessibilityService disconnects. */
    fun cancelActive(reason: String = "Cancelled: screen turned off") {
        screenOffCancelled = true
        activeJob?.cancel(CancellationException(reason))
        removeCoverOverlay()
    }

    /**
     * Executes a single user-initiated toggle through the AccessibilityService.
     * Guarantees: no repeat taps while running, opaque overlay removed on exit, no toasts, no crashes.
     */
    suspend fun executeToggle(
        context: Context,
        target: String,
        darkTheme: Boolean
    ): ToggleExecutionResult {
        val spec = supportedSpecs.firstOrNull { it.target == target }
            ?: return ToggleExecutionResult(false, null, emptyList(), "Unsupported target: $target")

        val svc = LaunchAccessibilityService.getInstance()
        if (svc == null) {
            val st = getAccessStatus(context)
            val reason = st.label
            saveMeta(context, result = "FALLBACK: $reason (${spec.canonicalLabel})")
            return ToggleExecutionResult(false, null, emptyList(), reason)
        }

        if (!busyFlag.compareAndSet(false, true)) {
            Log.d(TAG, "Ignoring repeat tap while toggle action is running")
            return ToggleExecutionResult(false, null, emptyList(), "Busy")
        }

        _isRunning.value = true
        screenOffCancelled = false
        activeJob = currentCoroutineContext()[Job]
        val winChan = Channel<Unit>(Channel.CONFLATED)
        val contentChan = Channel<Unit>(Channel.CONFLATED)
        windowEventSignal = winChan
        contentEventSignal = contentChan

        var screenOffReceiver: BroadcastReceiver? = null
        var panelMayBeOpen = false
        var methodUsed: QsOpenMethod? = null
        var foundAliases: List<String> = emptyList()

        try {
            screenOffReceiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context?, intent: Intent?) {
                    if (intent?.action == Intent.ACTION_SCREEN_OFF) {
                        cancelActive("Cancelled: screen turned off")
                    }
                }
            }
            runCatching {
                ContextCompat.registerReceiver(
                    svc,
                    screenOffReceiver,
                    IntentFilter(Intent.ACTION_SCREEN_OFF),
                    ContextCompat.RECEIVER_NOT_EXPORTED
                )
            }

            // Hide the flash while SystemUI Quick Settings / HyperOS Control Center opens and closes.
            showCoverOverlay(svc, "Toggling ${spec.canonicalLabel}…", darkTheme)

            val aliasMap = buildAliasMap(svc)
            val methods = orderedOpenMethods(getLastWorkingMethod(context))

            // Step 1 & 2: Try each opening method in order until toggle tiles are visible in node tree.
            var targetMatch: MatchedTileNode? = null
            for (method in methods) {
                currentCoroutineContext().ensureActive()
                if (screenOffCancelled) break

                // Drain stale events before firing the action.
                drainChannel(winChan)
                drainChannel(contentChan)

                val triggered = triggerOpenMethod(svc, method)
                if (!triggered) {
                    Log.d(TAG, "Open method ${method.name} returned false")
                    continue
                }
                panelMayBeOpen = true

                // Wait for TYPE_WINDOW_STATE_CHANGED with 1.5s timeout (no blind fixed sleep).
                val windowChanged = withTimeoutOrNull(WINDOW_WAIT_TIMEOUT_MS) {
                    winChan.receive()
                    true
                } ?: false

                if (!windowChanged) {
                    // One last instant check in case the window was already updated before channel listen.
                    val scanNow = scanVisibleTiles(svc, aliasMap, spec.target)
                    if (scanNow.matchedAliases.isEmpty()) {
                        Log.d(TAG, "Method ${method.name} timed out waiting for window state")
                        continue
                    }
                }

                // Wait briefly for content tree population if needed (event-driven, max 1.5s).
                val scanResult = findTilesEventDriven(svc, aliasMap, spec.target, contentChan, WINDOW_WAIT_TIMEOUT_MS)
                if (scanResult.matchedAliases.isNotEmpty()) {
                    methodUsed = method
                    foundAliases = scanResult.matchedAliases
                    targetMatch = scanResult.targetNode
                    break
                }
                // For GLOBAL_NOTIFICATIONS_EXPAND, try a second expand pass if QS tiles weren't visible yet.
                if (method == QsOpenMethod.GLOBAL_NOTIFICATIONS_EXPAND) {
                    drainChannel(contentChan)
                    if (performSecondaryExpand(svc)) {
                        val afterExpand = findTilesEventDriven(svc, aliasMap, spec.target, contentChan, WINDOW_WAIT_TIMEOUT_MS)
                        if (afterExpand.matchedAliases.isNotEmpty()) {
                            methodUsed = method
                            foundAliases = afterExpand.matchedAliases
                            targetMatch = afterExpand.targetNode
                            break
                        }
                    }
                }
            }

            if (screenOffCancelled) {
                saveMeta(context, method = methodUsed, result = "CANCELLED: screen turned off (${spec.canonicalLabel})", tilesFound = foundAliases)
                return ToggleExecutionResult(false, methodUsed, foundAliases, "Cancelled: screen turned off")
            }

            if (methodUsed == null) {
                val reason = "Panel did not open or no tiles detected"
                saveMeta(context, result = "FALLBACK: $reason (${spec.canonicalLabel})", tilesFound = foundAliases)
                return ToggleExecutionResult(false, null, foundAliases, reason)
            }

            val matched = targetMatch
            if (matched == null) {
                val reason = "Tile not found (${spec.canonicalLabel})"
                saveMeta(context, method = methodUsed, result = "FALLBACK: $reason", tilesFound = foundAliases)
                return ToggleExecutionResult(false, methodUsed, foundAliases, reason)
            }

            val beforeSnapshot = captureToggleState(matched.node)
            val dm = svc.resources.displayMetrics
            val clickTarget = findToggleClickTarget(matched.node, dm.widthPixels, dm.heightPixels)

            drainChannel(contentChan)
            val clicked = executeClickTarget(svc, clickTarget)
            if (!clicked) {
                val reason = "Click action failed (${spec.canonicalLabel})"
                saveMeta(context, method = methodUsed, result = "FALLBACK: $reason", tilesFound = foundAliases)
                return ToggleExecutionResult(false, methodUsed, foundAliases, reason)
            }

            // Step 4: Wait until the tile's checked/selected state flips (event-driven, up to 1.5s).
            val flipped = waitForStateFlip(svc, aliasMap, spec.target, beforeSnapshot, contentChan, STATE_CHANGE_TIMEOUT_MS)
            if (!flipped) {
                val reason = "Timed out waiting for state change (${spec.canonicalLabel})"
                saveMeta(context, method = methodUsed, result = "FALLBACK: $reason", tilesFound = foundAliases)
                return ToggleExecutionResult(false, methodUsed, foundAliases, reason)
            }

            val okMsg = "OK: ${spec.canonicalLabel} (${methodUsed.name})"
            saveMeta(context, method = methodUsed, result = okMsg, tilesFound = foundAliases)
            Log.d(TAG, okMsg)
            return ToggleExecutionResult(true, methodUsed, foundAliases, okMsg)
        } catch (ce: CancellationException) {
            val reason = ce.message ?: "Cancelled"
            saveMeta(context, method = methodUsed, result = "CANCELLED: $reason (${spec.canonicalLabel})", tilesFound = foundAliases)
            return ToggleExecutionResult(false, methodUsed, foundAliases, reason)
        } catch (e: SecurityException) {
            val reason = "SecurityException: ${e.message ?: "denied"}"
            saveMeta(context, result = "FALLBACK: $reason (${spec.canonicalLabel})", tilesFound = foundAliases)
            return ToggleExecutionResult(false, methodUsed, foundAliases, reason)
        } catch (e: Exception) {
            val reason = e.javaClass.simpleName
            Log.d(TAG, "executeToggle($target) failed: ${e.message}")
            saveMeta(context, result = "FALLBACK: $reason (${spec.canonicalLabel})", tilesFound = foundAliases)
            return ToggleExecutionResult(false, methodUsed, foundAliases, reason)
        } finally {
            if (panelMayBeOpen && !screenOffCancelled) {
                closePanelSafely(svc, winChan, aliasMapOrNull = runCatching { buildAliasMap(svc) }.getOrNull())
            }
            screenOffReceiver?.let { r -> runCatching { svc.unregisterReceiver(r) } }
            removeCoverOverlay()
            windowEventSignal = null
            contentEventSignal = null
            winChan.close()
            contentChan.close()
            activeJob = null
            busyFlag.set(false)
            _isRunning.value = false
        }
    }

    private suspend fun triggerOpenMethod(svc: AccessibilityService, method: QsOpenMethod): Boolean {
        return when (method) {
            QsOpenMethod.GLOBAL_QUICK_SETTINGS -> runCatching {
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
            }.getOrDefault(false)

            QsOpenMethod.GLOBAL_NOTIFICATIONS_EXPAND -> runCatching {
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
            }.getOrDefault(false)

            QsOpenMethod.SWIPE_TOP_RIGHT -> {
                val dm = svc.resources.displayMetrics
                val x = dm.widthPixels * 0.85f
                dispatchSwipe(svc, x, (dm.heightPixels * 0.015f).coerceAtLeast(10f), x, dm.heightPixels * 0.42f, 240L)
            }

            QsOpenMethod.SWIPE_TOP_LEFT -> {
                val dm = svc.resources.displayMetrics
                val x = dm.widthPixels * 0.15f
                dispatchSwipe(svc, x, (dm.heightPixels * 0.015f).coerceAtLeast(10f), x, dm.heightPixels * 0.42f, 240L)
            }
        }
    }

    private suspend fun performSecondaryExpand(svc: AccessibilityService): Boolean {
        val dm = svc.resources.displayMetrics
        val cx = dm.widthPixels * 0.5f
        return dispatchSwipe(svc, cx, dm.heightPixels * 0.18f, cx, dm.heightPixels * 0.62f, 220L)
    }

    private suspend fun closePanelSafely(
        svc: AccessibilityService,
        winChan: Channel<Unit>,
        aliasMapOrNull: Map<String, List<String>>?
    ) {
        try {
            drainChannel(winChan)
            svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
            withTimeoutOrNull(CLOSE_CHECK_TIMEOUT_MS) {
                winChan.receive()
                true
            }
            val stillOpen = if (aliasMapOrNull != null) {
                scanVisibleTiles(svc, aliasMapOrNull, targetFilter = null).matchedAliases.size >= 2
            } else {
                false
            }
            if (stillOpen) {
                svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME)
            }
        } catch (e: Exception) {
            Log.d(TAG, "closePanelSafely error: ${e.message}")
        }
    }

    private data class ToggleStateSnapshot(
        val checked: Boolean,
        val selected: Boolean,
        val stateDesc: String?
    )

    private fun captureToggleState(node: AccessibilityNodeInfo): ToggleStateSnapshot {
        val container = findTileContainer(node)
        val checkNode = findCheckableNode(container) ?: node
        return ToggleStateSnapshot(
            checked = runCatching { checkNode.isChecked }.getOrDefault(false),
            selected = runCatching { checkNode.isSelected }.getOrDefault(false),
            stateDesc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                runCatching { checkNode.stateDescription?.toString() }.getOrNull()
            } else null
        )
    }

    private suspend fun waitForStateFlip(
        svc: AccessibilityService,
        aliasMap: Map<String, List<String>>,
        target: String,
        before: ToggleStateSnapshot,
        contentChan: Channel<Unit>,
        timeoutMs: Long
    ): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            currentCoroutineContext().ensureActive()
            if (screenOffCancelled) return false
            val remaining = (deadline - System.currentTimeMillis()).coerceAtLeast(1L)
            withTimeoutOrNull(remaining.coerceAtMost(300L)) {
                contentChan.receive()
            }
            val scan = scanVisibleTiles(svc, aliasMap, target)
            val node = scan.targetNode?.node ?: continue
            val after = captureToggleState(node)
            if (hasStateChanged(before.checked, before.selected, before.stateDesc, after.checked, after.selected, after.stateDesc)) {
                return true
            }
        }
        return false
    }

    internal fun hasStateChanged(
        beforeChecked: Boolean,
        beforeSelected: Boolean,
        beforeStateDesc: String?,
        afterChecked: Boolean,
        afterSelected: Boolean,
        afterStateDesc: String?
    ): Boolean {
        return beforeChecked != afterChecked ||
            beforeSelected != afterSelected ||
            (beforeStateDesc != null && afterStateDesc != null && beforeStateDesc != afterStateDesc)
    }

    private data class MatchedTileNode(
        val spec: TileSpec,
        val node: AccessibilityNodeInfo
    )

    private data class TileScanResult(
        val matchedAliases: List<String>,
        val targetNode: MatchedTileNode?
    )

    private suspend fun findTilesEventDriven(
        svc: AccessibilityService,
        aliasMap: Map<String, List<String>>,
        target: String,
        contentChan: Channel<Unit>,
        timeoutMs: Long
    ): TileScanResult {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (true) {
            currentCoroutineContext().ensureActive()
            if (screenOffCancelled) return TileScanResult(emptyList(), null)
            val scan = scanVisibleTiles(svc, aliasMap, target)
            if (scan.targetNode != null || scan.matchedAliases.size >= 2) return scan
            val remaining = deadline - System.currentTimeMillis()
            if (remaining <= 0L) return scan
            withTimeoutOrNull(remaining.coerceAtMost(300L)) {
                contentChan.receive()
            }
        }
    }

    private fun scanVisibleTiles(
        svc: AccessibilityService,
        aliasMap: Map<String, List<String>>,
        targetFilter: String?
    ): TileScanResult {
        val roots = collectCandidateRoots(svc)
        if (roots.isEmpty()) return TileScanResult(emptyList(), null)

        val matchedCanonical = LinkedHashSet<String>()
        var targetMatch: MatchedTileNode? = null

        val queue = ArrayDeque<AccessibilityNodeInfo>()
        var visited = 0
        val maxNodes = 450
        roots.forEach { queue.addLast(it) }

        while (queue.isNotEmpty() && visited < maxNodes) {
            val node = queue.removeFirst()
            visited++

            val text = runCatching { node.text?.toString() }.getOrNull()
            val desc = runCatching { node.contentDescription?.toString() }.getOrNull()
            val viewId = runCatching { node.viewIdResourceName }.getOrNull()

            for (spec in supportedSpecs) {
                val aliases = aliasMap[spec.target].orEmpty()
                if (matchesTileNode(text, desc, viewId, aliases, spec.idPatterns)) {
                    matchedCanonical.add(spec.canonicalLabel)
                    if (targetFilter == spec.target && targetMatch == null) {
                        targetMatch = MatchedTileNode(spec, node)
                    }
                }
            }

            val childCount = runCatching { node.childCount }.getOrDefault(0)
            for (i in 0 until childCount) {
                runCatching { node.getChild(i) }.getOrNull()?.let { queue.addLast(it) }
            }
        }
        return TileScanResult(matchedCanonical.toList(), targetMatch)
    }

    private fun collectCandidateRoots(svc: AccessibilityService): List<AccessibilityNodeInfo> {
        val out = mutableListOf<AccessibilityNodeInfo>()
        runCatching {
            svc.windows?.forEach { win ->
                val root = win.root ?: return@forEach
                val pkg = runCatching { root.packageName?.toString() }.getOrNull()
                // Prefer SystemUI / HyperOS Control Center / Settings shade windows first; skip our own app.
                if (pkg != svc.packageName) {
                    out.add(root)
                }
            }
        }
        if (out.isEmpty()) {
            runCatching { svc.rootInActiveWindow }.getOrNull()?.let { root ->
                val pkg = runCatching { root.packageName?.toString() }.getOrNull()
                if (pkg != svc.packageName) out.add(root)
            }
        }
        return out
    }

    private sealed class ClickTarget {
        data class Node(val node: AccessibilityNodeInfo) : ClickTarget()
        data class TapPoint(val x: Float, val y: Float) : ClickTarget()
    }

    private fun findToggleClickTarget(
        matchedNode: AccessibilityNodeInfo,
        screenWidth: Int,
        screenHeight: Int
    ): ClickTarget {
        val container = findTileContainer(matchedNode, screenWidth, screenHeight)
        val toggleChild = findDedicatedToggleChild(container)
        if (toggleChild != null) return ClickTarget.Node(toggleChild)

        val bounds = Rect()
        runCatching { container.getBoundsInScreen(bounds) }
        val width = bounds.width()
        val height = bounds.height()
        // HyperOS 3 wide tiles: tap the left toggle icon area instead of the text label (which opens Settings).
        if (width > 0 && height > 0 && width > height * 1.45f) {
            val tapX = bounds.left + (height * 0.5f).coerceAtMost(width * 0.28f)
            val tapY = bounds.exactCenterY()
            return ClickTarget.TapPoint(tapX, tapY)
        }

        val clickable = findClickableNodeUpward(matchedNode) ?: container
        return ClickTarget.Node(clickable)
    }

    private fun findTileContainer(
        node: AccessibilityNodeInfo,
        screenWidth: Int = 1440,
        screenHeight: Int = 3200
    ): AccessibilityNodeInfo {
        var current: AccessibilityNodeInfo = node
        var best: AccessibilityNodeInfo = node
        val bounds = Rect()
        repeat(3) {
            val parent = runCatching { current.parent }.getOrNull() ?: return best
            runCatching { parent.getBoundsInScreen(bounds) }
            val fitsTileBounds = bounds.width() in 1..(screenWidth * 0.65).toInt() &&
                bounds.height() in 1..(screenHeight * 0.30).toInt()
            if (fitsTileBounds) {
                best = parent
                current = parent
            } else {
                return best
            }
        }
        return best
    }

    private fun findDedicatedToggleChild(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.addLast(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 30) {
            val n = queue.removeFirst()
            visited++
            val vid = runCatching { n.viewIdResourceName?.lowercase(Locale.ROOT) }.getOrNull().orEmpty()
            val isLabelLike = vid.contains("label") || vid.contains("title") ||
                vid.contains("text") || vid.contains("detail") ||
                vid.contains("arrow") || vid.contains("expand") || vid.contains("chevron")
            val isToggleLike = vid.contains("toggle") || vid.contains("switch") ||
                vid.contains("tile_icon") || vid.contains("icon_frame") ||
                runCatching { n.isCheckable }.getOrDefault(false)
            if (!isLabelLike && isToggleLike && runCatching { n.isClickable }.getOrDefault(false)) {
                return n
            }
            val count = runCatching { n.childCount }.getOrDefault(0)
            for (i in 0 until count) {
                runCatching { n.getChild(i) }.getOrNull()?.let { queue.addLast(it) }
            }
        }
        return null
    }

    private fun findCheckableNode(root: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        val queue = ArrayDeque<AccessibilityNodeInfo>()
        queue.addLast(root)
        var visited = 0
        while (queue.isNotEmpty() && visited < 25) {
            val n = queue.removeFirst()
            visited++
            if (runCatching { n.isCheckable }.getOrDefault(false)) return n
            val count = runCatching { n.childCount }.getOrDefault(0)
            for (i in 0 until count) {
                runCatching { n.getChild(i) }.getOrNull()?.let { queue.addLast(it) }
            }
        }
        return null
    }

    private fun findClickableNodeUpward(start: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        var cur: AccessibilityNodeInfo? = start
        repeat(4) {
            val n = cur ?: return null
            if (runCatching { n.isClickable }.getOrDefault(false)) return n
            cur = runCatching { n.parent }.getOrNull()
        }
        return null
    }

    private suspend fun executeClickTarget(svc: AccessibilityService, target: ClickTarget): Boolean {
        return when (target) {
            is ClickTarget.Node -> runCatching {
                target.node.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }.getOrDefault(false)

            is ClickTarget.TapPoint -> dispatchTap(svc, target.x, target.y)
        }
    }

    private suspend fun dispatchSwipe(
        svc: AccessibilityService,
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        durationMs: Long
    ): Boolean = withContext(Dispatchers.Main) {
        withTimeoutOrNull(GESTURE_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                try {
                    val path = Path().apply {
                        moveTo(startX, startY)
                        lineTo(endX, endY)
                    }
                    val gesture = GestureDescription.Builder()
                        .addStroke(GestureDescription.StrokeDescription(path, 0L, durationMs))
                        .build()
                    val started = svc.dispatchGesture(
                        gesture,
                        object : AccessibilityService.GestureResultCallback() {
                            override fun onCompleted(gestureDescription: GestureDescription?) {
                                if (cont.isActive) cont.resume(true)
                            }

                            override fun onCancelled(gestureDescription: GestureDescription?) {
                                if (cont.isActive) cont.resume(false)
                            }
                        },
                        mainHandler
                    )
                    if (!started && cont.isActive) cont.resume(false)
                } catch (e: Exception) {
                    Log.d(TAG, "dispatchSwipe failed: ${e.message}")
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    private suspend fun dispatchTap(
        svc: AccessibilityService,
        x: Float,
        y: Float
    ): Boolean = withContext(Dispatchers.Main) {
        withTimeoutOrNull(GESTURE_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                try {
                    val path = Path().apply { moveTo(x, y) }
                    val gesture = GestureDescription.Builder()
                        .addStroke(GestureDescription.StrokeDescription(path, 0L, 60L))
                        .build()
                    val started = svc.dispatchGesture(
                        gesture,
                        object : AccessibilityService.GestureResultCallback() {
                            override fun onCompleted(gestureDescription: GestureDescription?) {
                                if (cont.isActive) cont.resume(true)
                            }

                            override fun onCancelled(gestureDescription: GestureDescription?) {
                                if (cont.isActive) cont.resume(false)
                            }
                        },
                        mainHandler
                    )
                    if (!started && cont.isActive) cont.resume(false)
                } catch (e: Exception) {
                    Log.d(TAG, "dispatchTap failed: ${e.message}")
                    if (cont.isActive) cont.resume(false)
                }
            }
        } ?: false
    }

    private fun showCoverOverlay(svc: AccessibilityService, label: String, darkTheme: Boolean) {
        mainHandler.post {
            try {
                if (coverView != null) return@post
                val wm = svc.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return@post
                val bgColor = if (darkTheme) Color.BLACK else Color.rgb(244, 244, 244)
                val fgColor = if (darkTheme) Color.rgb(220, 220, 220) else Color.rgb(34, 34, 34)
                val frame = FrameLayout(svc).apply {
                    setBackgroundColor(bgColor)
                    val tv = TextView(svc).apply {
                        text = label
                        setTextColor(fgColor)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                        typeface = Typeface.MONOSPACE
                        gravity = Gravity.CENTER
                    }
                    addView(
                        tv,
                        FrameLayout.LayoutParams(
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            FrameLayout.LayoutParams.WRAP_CONTENT,
                            Gravity.CENTER
                        )
                    )
                }
                val params = WindowManager.LayoutParams(
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.MATCH_PARENT,
                    WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                        WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    PixelFormat.OPAQUE
                )
                wm.addView(frame, params)
                coverView = frame
                coverWindowManager = wm
            } catch (e: WindowManager.BadTokenException) {
                Log.d(TAG, "showCoverOverlay BadTokenException: ${e.message}")
            } catch (e: IllegalStateException) {
                Log.d(TAG, "showCoverOverlay IllegalStateException: ${e.message}")
            } catch (e: Exception) {
                Log.d(TAG, "showCoverOverlay failed: ${e.message}")
            }
        }
    }

    private fun removeCoverOverlay() {
        mainHandler.post {
            val view = coverView ?: return@post
            val wm = coverWindowManager
            coverView = null
            coverWindowManager = null
            try {
                if (view.isAttachedToWindow) {
                    wm?.removeViewImmediate(view)
                }
            } catch (e: IllegalArgumentException) {
                Log.d(TAG, "removeCoverOverlay IllegalArgumentException: ${e.message}")
            } catch (e: IllegalStateException) {
                Log.d(TAG, "removeCoverOverlay IllegalStateException: ${e.message}")
            } catch (e: Exception) {
                Log.d(TAG, "removeCoverOverlay failed: ${e.message}")
            }
        }
    }

    private fun buildAliasMap(context: Context): Map<String, List<String>> {
        val lang = Locale.getDefault().language.lowercase(Locale.ROOT)
        val sysUiRes = runCatching {
            context.packageManager.getResourcesForApplication("com.android.systemui")
        }.getOrNull()
        val localeExtra = localizedAliasesByLang[lang].orEmpty()
        return supportedSpecs.associate { spec ->
            val set = LinkedHashSet<String>()
            set.addAll(spec.englishAliases)
            localeExtra[spec.target]?.let { set.addAll(it) }
            if (sysUiRes != null) {
                for (key in spec.systemUiStringKeys) {
                    val id = runCatching { sysUiRes.getIdentifier(key, "string", "com.android.systemui") }.getOrDefault(0)
                    if (id != 0) {
                        val str = runCatching { sysUiRes.getString(id) }.getOrNull()?.trim()?.lowercase(Locale.ROOT)
                        if (!str.isNullOrBlank()) set.add(str)
                    }
                }
            }
            spec.target to set.toList()
        }
    }

    private fun drainChannel(channel: Channel<Unit>) {
        while (channel.tryReceive().isSuccess) {
            // Drain stale signals before awaiting the next event.
        }
    }

    internal fun evaluateAccessStatus(
        serviceConnected: Boolean,
        restrictedBlocked: Boolean
    ): DirectToggleAccessStatus = when {
        serviceConnected -> DirectToggleAccessStatus.READY
        restrictedBlocked -> DirectToggleAccessStatus.RESTRICTED_BLOCKED
        else -> DirectToggleAccessStatus.ACCESSIBILITY_OFF
    }

    internal fun orderedOpenMethods(preferred: QsOpenMethod?): List<QsOpenMethod> {
        val canonical = QsOpenMethod.entries
        if (preferred == null) return canonical
        return listOf(preferred) + canonical.filter { it != preferred }
    }

    internal fun matchesTileNode(
        text: String?,
        contentDescription: String?,
        viewIdResourceName: String?,
        aliases: List<String>,
        idPatterns: List<String>
    ): Boolean {
        if (matchesAliasText(text, aliases) || matchesAliasText(contentDescription, aliases)) {
            return true
        }
        val cleanId = viewIdResourceName?.substringAfterLast('/')?.lowercase(Locale.ROOT)?.trim()
        if (!cleanId.isNullOrEmpty()) {
            for (pattern in idPatterns) {
                val p = pattern.lowercase(Locale.ROOT)
                if (cleanId == p || cleanId.contains(p)) {
                    return true
                }
            }
        }
        return false
    }

    internal fun matchesAliasText(raw: String?, aliases: List<String>): Boolean {
        if (raw.isNullOrBlank()) return false
        val normalized = raw
            .lowercase(Locale.ROOT)
            .replace(Regex("[,.:;\\n\\r]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (normalized.isEmpty()) return false
        val words = normalized.split(" ").toSet()
        if (rejectedTokens.any { it in words }) return false
        for (aliasRaw in aliases) {
            val alias = aliasRaw.lowercase(Locale.ROOT).trim()
            if (alias.isEmpty()) continue
            if (normalized == alias) return true
            if (normalized.startsWith("$alias ") || normalized.endsWith(" $alias") || normalized.contains(" $alias ")) {
                return true
            }
        }
        return false
    }

    fun openAppInfo(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = android.net.Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { Log.d(TAG, "openAppInfo failed: ${it.message}") }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
            .onFailure { Log.d(TAG, "openAccessibilitySettings failed: ${it.message}") }
    }
}
