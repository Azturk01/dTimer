package drained.sleeptimer.media

import android.content.ComponentName
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.view.KeyEvent

/** Exists only to unlock MediaSessionManager. It deliberately reads no notifications. */
class MediaAccessService : NotificationListenerService()

/**
 * Stages: 1) pause/stop each active MediaSession (needs notification access),
 * 2) take permanent audio focus, 3) send a media key, 4) verify and retry.
 * PLAY_PAUSE is never sent, so nothing can be started by accident.
 */
object MediaStopper {
    private val handler = Handler(Looper.getMainLooper())
    private var focus: AudioFocusRequest? = null
    private var audio: AudioManager? = null

    fun hasAccess(context: Context): Boolean =
        Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
            .orEmpty().split(":")
            .any { ComponentName.unflattenFromString(it)?.packageName == context.packageName }

    private fun playing(context: Context): List<MediaController> {
        if (!hasAccess(context)) return emptyList()
        return try {
            context.getSystemService(MediaSessionManager::class.java)
                .getActiveSessions(ComponentName(context, MediaAccessService::class.java))
                .filter {
                    val s = it.playbackState?.state
                    s == PlaybackState.STATE_PLAYING || s == PlaybackState.STATE_BUFFERING
                }
        } catch (e: SecurityException) {
            emptyList()
        }
    }

    private fun key(am: AudioManager, code: Int) {
        try {
            val now = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, code, 0))
            am.dispatchMediaKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, code, 0))
        } catch (e: SecurityException) {
            // Refused by the system: the pause/stop calls above and the timeout checks still run.
        }
    }

    fun run(context: Context, stop: Boolean, done: (stillPlaying: Boolean) -> Unit) {
        cancel()
        val am = context.getSystemService(AudioManager::class.java)
        audio = am
        playing(context).forEach {
            runCatching { if (stop) it.transportControls.stop() else it.transportControls.pause() }
        }
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
            )
            .setOnAudioFocusChangeListener({ }, handler)
            .build()
        focus = request
        am.requestAudioFocus(request) // may be refused on Android 17; the other stages still run
        key(am, if (stop) KeyEvent.KEYCODE_MEDIA_STOP else KeyEvent.KEYCODE_MEDIA_PAUSE)

        handler.postDelayed({
            playing(context).forEach { runCatching { it.transportControls.pause() } }
            if (am.isMusicActive) key(am, KeyEvent.KEYCODE_MEDIA_PAUSE)
        }, 1500)
        handler.postDelayed({
            // Last resort for sessions that ignored pause.
            playing(context).forEach { runCatching { it.transportControls.stop() } }
        }, 3000)
        handler.postDelayed({
            val still = playing(context).isNotEmpty() || am.isMusicActive
            cancel()
            done(still)
        }, 4500)
    }

    fun cancel() {
        handler.removeCallbacksAndMessages(null)
        focus?.let { audio?.abandonAudioFocusRequest(it) }
        focus = null
    }
}
