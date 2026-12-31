package com.chibipet

import android.content.ComponentName
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService

/**
 * Reads only Android media-session metadata and playback state after the user
 * explicitly enables Chibi Pet in Notification Access settings.
 */
class MediaSessionObserverService : NotificationListenerService() {
    private var activeController: MediaController? = null
    private var sessionManager: MediaSessionManager? = null
    private val filterChangedReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: Intent?) {
            if (intent?.action == ACTION_MEDIA_TITLE_FILTER_CHANGED) refreshSessions()
        }
    }

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publishState(state)
        override fun onMetadataChanged(metadata: MediaMetadata?) =
            publishState(activeController?.playbackState)
    }

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { sessions ->
        refreshSessions(sessions)
    }

    override fun onCreate() {
        super.onCreate()
        val filter = android.content.IntentFilter(ACTION_MEDIA_TITLE_FILTER_CHANGED)
        if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(filterChangedReceiver, filter, RECEIVER_NOT_EXPORTED)
        else registerReceiver(filterChangedReceiver, filter)
    }

    override fun onDestroy() {
        try { unregisterReceiver(filterChangedReceiver) } catch (_: Exception) {}
        super.onDestroy()
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        sessionManager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
        try {
            sessionManager?.addOnActiveSessionsChangedListener(
                sessionsListener,
                ComponentName(packageName, javaClass.name),
                Handler(Looper.getMainLooper())
            )
        } catch (_: SecurityException) {
            // Notification access may have been revoked while the service reconnects.
        }
        refreshSessions()
    }

    override fun onNotificationPosted(sbn: android.service.notification.StatusBarNotification?) {
        refreshSessions()
    }

    override fun onNotificationRemoved(sbn: android.service.notification.StatusBarNotification?) {
        refreshSessions()
    }

    override fun onListenerDisconnected() {
        try { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        catch (_: SecurityException) {}
        activeController?.unregisterCallback(callback)
        activeController = null
        sessionManager = null
        publish(false, null, null)
        super.onListenerDisconnected()
    }

    private fun refreshSessions(provided: List<MediaController>? = null) {
        val sessions = provided ?: try {
            (sessionManager ?: (getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager))
                .getActiveSessions(ComponentName(packageName, javaClass.name))
        } catch (_: SecurityException) {
            emptyList()
        }
        val allowedPackages = getSharedPreferences("chibi_pet_media_title_prefs", MODE_PRIVATE)
            .getStringSet("allowed_packages", emptySet()).orEmpty()
        val selected = sessions.firstOrNull {
            it.packageName in allowedPackages &&
                it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: sessions.firstOrNull { it.packageName in allowedPackages }
        if (selected !== activeController) {
            activeController?.unregisterCallback(callback)
            activeController = selected
            activeController?.registerCallback(callback)
        }
        publishState(activeController?.playbackState)
    }

    private fun publishState(state: PlaybackState?) {
        val metadata = activeController?.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_DESCRIPTION)?.takeIf { it.isNotBlank() }
        publish(state?.state == PlaybackState.STATE_PLAYING, title, activeController?.packageName)
    }

    private fun publish(playing: Boolean, title: String?, sourcePackage: String?) {
        sendBroadcast(Intent(ACTION_MEDIA_STATE).setPackage(packageName).apply {
            putExtra(EXTRA_PLAYING, playing)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_PACKAGE, sourcePackage)
        })
    }

    companion object {
        const val EXTRA_PACKAGE = "source_package"
        const val ACTION_MEDIA_TITLE_FILTER_CHANGED = "com.chibipet.MEDIA_TITLE_FILTER_CHANGED"
        const val ACTION_MEDIA_STATE = "com.chibipet.MEDIA_STATE"
        const val EXTRA_PLAYING = "playing"
        const val EXTRA_TITLE = "title"
    }
}
