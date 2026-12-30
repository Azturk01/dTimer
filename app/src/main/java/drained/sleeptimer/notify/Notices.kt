package drained.sleeptimer.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import drained.sleeptimer.R
import drained.sleeptimer.core.S
import drained.sleeptimer.core.Status
import drained.sleeptimer.core.TimeText
import drained.sleeptimer.core.TimerState
import drained.sleeptimer.data.Store
import drained.sleeptimer.timer.ActionReceiver
import drained.sleeptimer.ui.QuickActivity

object Notices {
    const val ONGOING_ID = 1
    private const val WARNING_ID = 2
    private const val DONE_ID = 3

    private fun manager(c: Context) = c.getSystemService(NotificationManager::class.java)

    /** Channel sound and vibration are fixed once created, so each combination gets its own id. */
    private fun channel(c: Context, id: String, name: String, sound: Boolean, vibrate: Boolean, low: Boolean = false): String {
        val ch = NotificationChannel(
            id, name, if (low) NotificationManager.IMPORTANCE_LOW else NotificationManager.IMPORTANCE_DEFAULT,
        )
        if (!sound) ch.setSound(null, null)
        ch.enableVibration(vibrate)
        if (vibrate) ch.vibrationPattern = longArrayOf(0, 250, 150, 250)
        ch.setShowBadge(false)
        manager(c).createNotificationChannel(ch)
        return id
    }

    private fun action(c: Context, action: String, code: Int, mutable: Boolean = false): PendingIntent =
        PendingIntent.getBroadcast(
            c, code, Intent(c, ActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or when {
                !mutable -> PendingIntent.FLAG_IMMUTABLE
                Build.VERSION.SDK_INT >= 31 -> PendingIntent.FLAG_MUTABLE
                else -> 0
            },
        )

    private fun button(title: String, pi: PendingIntent) = Notification.Action.Builder(null, title, pi)

    fun ongoing(c: Context, s: TimerState): Notification {
        val paused = s.status == Status.PAUSED
        val running = s.status == Status.RUNNING
        val left = s.remaining(SystemClock.elapsedRealtime())
        fun views(expanded: Boolean) = RemoteViews(c.packageName, R.layout.notification).apply {
            setViewVisibility(R.id.chrono, if (running) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.still, if (running) View.GONE else View.VISIBLE)
            setChronometerCountDown(R.id.chrono, true)
            setChronometer(R.id.chrono, s.deadlineElapsed, null, running)
            setTextViewText(
                R.id.still,
                if (paused) "${TimeText.format(left)}  ${S.PAUSED_SUFFIX.text}" else TimeText.format(left),
            )
            setViewVisibility(R.id.adjust, if (expanded) View.VISIBLE else View.GONE)
            setTextViewText(R.id.minus, S.MINUS5.text)
            setTextViewText(R.id.plus, S.PLUS5.text)
            setOnClickPendingIntent(R.id.minus, action(c, ActionReceiver.MINUS, 14))
            setOnClickPendingIntent(R.id.plus, action(c, ActionReceiver.PLUS, 15))
        }
        val input = RemoteInput.Builder(ActionReceiver.KEY_TIME).setLabel(S.NOTIF_INPUT_HINT.text).build()
        val open = PendingIntent.getActivity(
            c, 20, Intent(c, QuickActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val b = Notification.Builder(c, channel(c, "timer", S.ACTIVE_CHANNEL.text, false, false, low = true))
            .setSmallIcon(R.drawable.ic_timer)
            .setStyle(Notification.DecoratedCustomViewStyle())
            .setCustomContentView(views(false))
            .setCustomBigContentView(views(true))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(open)
            // Android 14+ lets users swipe ongoing notifications away; post it again.
            .setDeleteIntent(action(c, ActionReceiver.REPOST, 16))
            .addAction(
                if (paused) button(S.NOTIF_RESUME.text, action(c, ActionReceiver.RESUME, 11)).build()
                else button(S.NOTIF_PAUSE.text, action(c, ActionReceiver.PAUSE, 10)).build(),
            )
            .addAction(button(S.NOTIF_CANCEL.text, action(c, ActionReceiver.CANCEL, 12)).build())
            .addAction(
                button(S.NOTIF_SET_TIME.text, action(c, ActionReceiver.SET, 13, mutable = true))
                    .addRemoteInput(input).build(),
            )
        if (Build.VERSION.SDK_INT >= 31) {
            b.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return b.build()
    }

    fun post(c: Context, id: Int, n: Notification) = manager(c).notify(id, n)
    fun cancelOngoing(c: Context) = manager(c).cancel(ONGOING_ID)
    fun clearResults(c: Context) { manager(c).cancel(WARNING_ID); manager(c).cancel(DONE_ID) }

    fun warning(c: Context, minutes: Int) {
        val store = Store(c)
        val sound = store.flag("warnSound")
        val vib = store.flag("warnVibrate", true)
        val id = channel(c, "warn_${sound}_$vib", S.WARNING_CHANNEL.text, sound, vib)
        post(
            c, WARNING_ID,
            Notification.Builder(c, id).setSmallIcon(R.drawable.ic_timer)
                .setContentTitle(S.WARN_TITLE.fmt(minutes))
                .setTimeoutAfter(30_000)
                .build(),
        )
    }

    fun finished(c: Context, vibrate: Boolean, stillPlaying: Boolean) {
        if (!vibrate && !stillPlaying) return
        val id = channel(c, "done_$vibrate", S.DONE_CHANNEL.text, false, vibrate)
        val b = Notification.Builder(c, id).setSmallIcon(R.drawable.ic_timer)
            .setContentTitle(if (stillPlaying) S.MEDIA_STILL.text else S.TIMER_DONE.text)
            .setAutoCancel(true)
        if (!stillPlaying) b.setTimeoutAfter(10_000)
        post(c, DONE_ID, b.build())
    }
}
