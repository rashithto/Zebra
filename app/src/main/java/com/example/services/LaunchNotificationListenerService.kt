package com.example.services

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.data.MediaTrackState
import com.example.data.NotificationActionItem
import com.example.data.NotificationEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Tracks active notification counts, live notification cards, and current MediaController for the Control Panel & Music widget. */
class LaunchNotificationListenerService : NotificationListenerService() {

    private var activeController: MediaController? = null

    private val mediaCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushMediaState(activeController)
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushMediaState(activeController)
        }
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        attachController(controllers?.firstOrNull())
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        instance = this
        _isConnected.value = true
        refreshNotifications()
        runCatching {
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return@runCatching
            val cn = ComponentName(this, LaunchNotificationListenerService::class.java)
            manager.addOnActiveSessionsChangedListener(sessionsListener, cn)
            attachController(manager.getActiveSessions(cn).firstOrNull())
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        cleanupMedia()
        if (instance === this) {
            instance = null
            _isConnected.value = false
        }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        refreshNotifications()
        sbn?.let { pushToDynamicIsland(it) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        sbn?.key?.let { DynamicIslandManager.removeByNotificationKey(it) }
        refreshNotifications()
    }

    private fun pushToDynamicIsland(sbn: StatusBarNotification) {
        val pkgName = sbn.packageName?.takeIf { it.isNotBlank() } ?: return
        if (pkgName == packageName) return
        val n = sbn.notification ?: return
        val extras = n.extras ?: return
        val key = sbn.key ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = (extras.getCharSequence(Notification.EXTRA_TEXT)
            ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT))
            ?.toString()?.trim().orEmpty()
        if (title.isEmpty() && text.isEmpty()) return
        val pkg = pkgName.lowercase()
        val isCall = n.category == Notification.CATEGORY_CALL
        val isNav = n.category == Notification.CATEGORY_NAVIGATION || pkg.contains("maps")
        val isTimer = n.category == Notification.CATEGORY_ALARM || n.category == Notification.CATEGORY_STOPWATCH || pkg.contains("clock")
        val isRecording = title.contains("recording", ignoreCase = true) || text.contains("recording", ignoreCase = true)
        val appLabel = runCatching {
            val ai = packageManager.getApplicationInfo(pkgName, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(pkgName)
        DynamicIslandManager.updateNotificationActivity(
            key = key,
            packageName = pkgName,
            appLabel = appLabel,
            title = title,
            text = text,
            isCall = isCall,
            isNav = isNav,
            isRecording = isRecording,
            isTimer = isTimer
        )
    }

    private fun refreshNotifications() {
        val counts = mutableMapOf<String, Int>()
        val entries = mutableListOf<NotificationEntry>()
        val pm = packageManager
        runCatching {
            activeNotifications?.forEach { sbn ->
                val sbnPkg = sbn?.packageName?.takeIf { it.isNotBlank() } ?: return@forEach
                if (sbnPkg == packageName) return@forEach
                val notif = sbn.notification ?: return@forEach
                val extras = notif.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = (extras?.getCharSequence(Notification.EXTRA_TEXT)
                    ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT))
                    ?.toString()?.trim().orEmpty()
                if (!sbn.isOngoing) {
                    val count = notif.number.takeIf { it > 0 } ?: 1
                    counts[sbnPkg] = (counts[sbnPkg] ?: 0) + count
                }
                if (title.isNotEmpty() || text.isNotEmpty()) {
                    val key = sbn.key ?: return@forEach
                    val appLabel = runCatching {
                        val ai = pm.getApplicationInfo(sbnPkg, 0)
                        pm.getApplicationLabel(ai).toString()
                    }.getOrDefault(sbnPkg)
                    val notifActions = notif.actions
                        ?.mapIndexedNotNull { idx, act ->
                            val label = act?.title?.toString()?.trim().orEmpty()
                            if (label.isEmpty() || act.actionIntent == null) null
                            else NotificationActionItem(
                                index = idx,
                                title = label,
                                hasRemoteInput = !act.remoteInputs.isNullOrEmpty()
                            )
                        }
                        ?.take(3)
                        .orEmpty()
                    entries.add(
                        NotificationEntry(
                            key = key,
                            packageName = sbnPkg,
                            appLabel = appLabel,
                            title = title.ifEmpty { appLabel },
                            text = text,
                            postTime = sbn.postTime,
                            isClearable = sbn.isClearable,
                            actions = notifActions
                        )
                    )
                }
            }
        }
        _notificationCounts.value = counts
        _notificationsList.value = entries.sortedByDescending { it.postTime }.take(25)
    }

    private fun attachController(controller: MediaController?) {
        if (activeController === controller) {
            pushMediaState(controller)
            return
        }
        runCatching { activeController?.unregisterCallback(mediaCallback) }
        activeController = controller
        currentController = controller
        runCatching { controller?.registerCallback(mediaCallback) }
        pushMediaState(controller)
    }

    private fun pushMediaState(controller: MediaController?) {
        if (controller == null) {
            val empty = MediaTrackState()
            _activeMedia.value = empty
            DynamicIslandManager.updateMedia(empty)
            return
        }
        runCatching {
            val meta = controller.metadata
            val pkg = controller.packageName.orEmpty()
            val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
                ?: "Playing audio"
            val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
                ?: pkg
            val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
            val pos = controller.playbackState?.position ?: 0L
            val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            val next = MediaTrackState(
                title = title,
                artist = artist,
                isPlaying = isPlaying,
                packageName = pkg,
                hasActiveSession = true,
                artBitmap = art,
                durationMs = duration,
                positionMs = pos
            )
            _activeMedia.value = next
            DynamicIslandManager.updateMedia(next)
        }.onFailure {
            Log.d("LaunchNotif", "Failed reading media controller state: ${it.message}")
        }
    }

    private fun cleanupMedia() {
        runCatching { activeController?.unregisterCallback(mediaCallback) }
        activeController = null
        currentController = null
        runCatching {
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager ?: return@runCatching
            manager.removeOnActiveSessionsChangedListener(sessionsListener)
        }
    }

    companion object {
        @Volatile
        private var instance: LaunchNotificationListenerService? = null

        @Volatile
        private var currentController: MediaController? = null

        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val _notificationCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val notificationCounts: StateFlow<Map<String, Int>> = _notificationCounts.asStateFlow()

        private val _notificationsList = MutableStateFlow<List<NotificationEntry>>(emptyList())
        val notificationsList: StateFlow<List<NotificationEntry>> = _notificationsList.asStateFlow()

        private val _activeMedia = MutableStateFlow(MediaTrackState())
        val activeMedia: StateFlow<MediaTrackState> = _activeMedia.asStateFlow()

        fun dismissNotification(key: String) {
            runCatching { instance?.cancelNotification(key) }
        }

        fun clearAllNotifications() {
            runCatching { instance?.cancelAllNotifications() }
        }

        private fun sendPendingIntentWithBgStart(context: Context, pi: PendingIntent): Boolean {
            return runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val opts = ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                    pi.send(context, 0, null, null, null, null, opts.toBundle())
                } else {
                    pi.send()
                }
                true
            }.onFailure { err ->
                Log.d("LaunchNotif", "PendingIntent.send failed: ${err.message}")
            }.getOrDefault(false)
        }

        fun openNotification(key: String, fallbackContext: Context? = null, fallbackPackage: String? = null) {
            val svc = instance
            val ctx = svc ?: fallbackContext
            val sbn = runCatching { svc?.activeNotifications?.firstOrNull { it.key == key } }.getOrNull()
            val pkg = sbn?.packageName ?: fallbackPackage

            var launched = false
            val pi = sbn?.notification?.contentIntent
            if (pi != null && ctx != null) {
                launched = sendPendingIntentWithBgStart(ctx, pi)
            }
            if (!launched && ctx != null && !pkg.isNullOrBlank()) {
                launched = runCatching {
                    val launchIntent = ctx.packageManager.getLaunchIntentForPackage(pkg)?.apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    if (launchIntent != null) {
                        ctx.startActivity(launchIntent)
                        true
                    } else false
                }.onFailure { err ->
                    Log.d("LaunchNotif", "Fallback launch failed for $pkg: ${err.message}")
                }.getOrDefault(false)
            }
            if (launched && sbn?.isClearable == true && ((sbn.notification?.flags ?: 0) and Notification.FLAG_AUTO_CANCEL) != 0) {
                runCatching { svc?.cancelNotification(key) }
            }
            Log.d("LaunchNotif", "openNotification key=$key pkg=$pkg launched=$launched")
        }

        fun invokeNotificationAction(key: String, actionIndex: Int, fallbackContext: Context? = null) {
            val svc = instance ?: return
            val sbn = runCatching { svc.activeNotifications?.firstOrNull { it.key == key } }.getOrNull() ?: return
            val act = sbn.notification?.actions?.getOrNull(actionIndex) ?: return
            val pi = act.actionIntent ?: return
            val hasRemoteInput = !act.remoteInputs.isNullOrEmpty()
            if (hasRemoteInput) {
                // Direct reply requires an input UI; open the notification's app so the user can reply immediately
                openNotification(key, fallbackContext ?: svc, sbn.packageName)
                return
            }
            val ok = sendPendingIntentWithBgStart(fallbackContext ?: svc, pi)
            Log.d("LaunchNotif", "invokeAction key=$key idx=$actionIndex title=${act.title} ok=$ok")
        }

        fun playPause() {
            val c = currentController ?: return
            runCatching {
                if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
                else c.transportControls.play()
            }
        }

        fun skipNext() {
            runCatching { currentController?.transportControls?.skipToNext() }
        }

        fun skipPrevious() {
            runCatching { currentController?.transportControls?.skipToPrevious() }
        }
    }
}
