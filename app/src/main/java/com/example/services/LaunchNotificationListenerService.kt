package com.example.services

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.MediaTrackState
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
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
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
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshNotifications()
    }

    private fun refreshNotifications() {
        val counts = mutableMapOf<String, Int>()
        val entries = mutableListOf<NotificationEntry>()
        val pm = packageManager
        runCatching {
            activeNotifications?.forEach { sbn ->
                if (sbn.packageName == packageName) return@forEach
                val extras = sbn.notification.extras
                val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
                val text = (extras?.getCharSequence(Notification.EXTRA_TEXT)
                    ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT))
                    ?.toString()?.trim().orEmpty()
                if (!sbn.isOngoing) {
                    val count = sbn.notification.number.takeIf { it > 0 } ?: 1
                    counts[sbn.packageName] = (counts[sbn.packageName] ?: 0) + count
                }
                if (title.isNotEmpty() || text.isNotEmpty()) {
                    val appLabel = runCatching {
                        val ai = pm.getApplicationInfo(sbn.packageName, 0)
                        pm.getApplicationLabel(ai).toString()
                    }.getOrDefault(sbn.packageName)
                    entries.add(
                        NotificationEntry(
                            key = sbn.key,
                            packageName = sbn.packageName,
                            appLabel = appLabel,
                            title = title.ifEmpty { appLabel },
                            text = text,
                            postTime = sbn.postTime,
                            isClearable = sbn.isClearable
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
            _activeMedia.value = MediaTrackState()
            return
        }
        val meta = controller.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            ?: "Playing audio"
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
            ?: controller.packageName
        val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
        _activeMedia.value = MediaTrackState(
            title = title,
            artist = artist,
            isPlaying = isPlaying,
            packageName = controller.packageName,
            hasActiveSession = true
        )
    }

    private fun cleanupMedia() {
        runCatching { activeController?.unregisterCallback(mediaCallback) }
        activeController = null
        currentController = null
        runCatching {
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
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

        fun openNotification(key: String) {
            val svc = instance ?: return
            runCatching {
                val sbn = svc.activeNotifications?.firstOrNull { it.key == key }
                sbn?.notification?.contentIntent?.send()
                if (sbn?.isClearable == true) svc.cancelNotification(key)
            }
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
