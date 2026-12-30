package com.chibipet

import android.content.Intent
import android.content.ComponentName
import android.media.session.MediaSessionManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService

/**
 * Reads only Android media-session metadata and playback state after the user
 * explicitly enables Chibi Pet in Notification Access settings.
 */
class MediaSessionObserverService : NotificationListenerService() {
    private val controllers = mutableListOf<MediaController>()
    private var activeController: MediaController? = null

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            publishState(state)
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            publishState(activeController?.playbackState)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshSessions()
    }

    override fun onNotificationPosted(sbn: android.service.notification.StatusBarNotification?) {
        refreshSessions()
    }

    override fun onNotificationRemoved(sbn: android.service.notification.StatusBarNotification?) {
        refreshSessions()
    }

    override fun onListenerDisconnected() {
        controllers.forEach { it.unregisterCallback(callback) }
        controllers.clear()
        activeController = null
        publish(false, null)
        super.onListenerDisconnected()
    }

    private fun refreshSessions() {
        val sessions: List<MediaController> = try {
            val manager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            manager.getActiveSessions(ComponentName(packageName, javaClass.name))
        } catch (_: SecurityException) { emptyList() }
        controllers.forEach { it.unregisterCallback(callback) }
        controllers.clear()
        controllers.addAll(sessions)
        controllers.forEach { it.registerCallback(callback) }

        activeController = sessions.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: sessions.firstOrNull()
        publishState(activeController?.playbackState)
    }

    private fun publishState(state: PlaybackState?) {
        val title = activeController?.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
        publish(state?.state == PlaybackState.STATE_PLAYING, title)
    }

    private fun publish(playing: Boolean, title: String?) {
        sendBroadcast(Intent(ACTION_MEDIA_STATE).setPackage(packageName).apply {
            putExtra(EXTRA_PLAYING, playing)
            putExtra(EXTRA_TITLE, title)
        })
    }

    companion object {
        const val ACTION_MEDIA_STATE = "com.chibipet.MEDIA_STATE"
        const val EXTRA_PLAYING = "playing"
        const val EXTRA_TITLE = "title"
    }
}
