package com.example.dsp

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log

private const val TAG = "EqMediaListener"

/**
 * Optional NotificationListenerService allowing Sonic31 to detect active playback sessions
 * from YouTube, Spotify, and other media players via MediaSessionManager.
 */
class EqNotificationListenerService : NotificationListenerService() {

    private var sessionManager: MediaSessionManager? = null

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        handleActiveControllers(controllers)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        runCatching {
            val manager = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            sessionManager = manager
            val component = ComponentName(this, EqNotificationListenerService::class.java)
            manager.addOnActiveSessionsChangedListener(sessionsListener, component)
            handleActiveControllers(manager.getActiveSessions(component))
        }.onFailure { Log.w(TAG, "Failed registering MediaSession listener", it) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        // Active media notifications are handled by OnActiveSessionsChangedListener
    }

    override fun onListenerDisconnected() {
        runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionsListener) }
        EqualizerForegroundService.updateActiveMediaApp(null)
        super.onListenerDisconnected()
    }

    private fun handleActiveControllers(controllers: List<MediaController>?) {
        val playing = controllers?.firstOrNull { controller ->
            controller.playbackState?.state == PlaybackState.STATE_PLAYING
        }
        if (playing != null) {
            val label = resolveAppLabel(playing.packageName)
            EqualizerForegroundService.updateActiveMediaApp(label)
        } else {
            EqualizerForegroundService.updateActiveMediaApp(null)
        }
    }

    private fun resolveAppLabel(pkg: String): String =
        runCatching {
            val info = packageManager.getApplicationInfo(pkg, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrElse {
            when {
                "youtube" in pkg -> "YouTube"
                "spotify" in pkg -> "Spotify"
                "soundcloud" in pkg -> "SoundCloud"
                "apple" in pkg -> "Apple Music"
                else -> pkg.substringAfterLast('.')
            }
        }
}
