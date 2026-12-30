package drained.sleeptimer.timer

import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import drained.sleeptimer.core.Status
import drained.sleeptimer.core.TimeText
import drained.sleeptimer.data.Store
import drained.sleeptimer.notify.Notices

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c = TimerController.init(context)
        val warn = intent.getIntExtra("warn", 0)
        if (warn == 0) {
            c.checkExpiry()
        } else if (c.state.active && kotlin.math.abs(c.remaining() - warn * 60_000L) < 60_000) {
            Notices.warning(context, warn)
        }
    }
}

/** Notification buttons, including the keyboard input. */
class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c = TimerController.init(context)
        when (intent.action) {
            PAUSE -> c.pause()
            RESUME -> c.resume()
            CANCEL -> c.cancel()
            TOGGLE -> when (c.state.status) {
                Status.RUNNING -> c.pause()
                Status.PAUSED -> c.resume()
                else -> c.start(Store(context).quickSeconds() * 1000)
            }
            PLUS -> c.adjust(300_000)
            MINUS -> c.adjust(-300_000)
            SET -> {
                val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(KEY_TIME)
                val input = TimeText.parse(text?.toString().orEmpty())
                if (input != null) {
                    if (input.sign == 0) c.setDuration(input.ms) else c.adjust(input.sign * input.ms)
                }
            }
        }
        // Re-post: restores a swiped notification and clears the RemoteInput spinner.
        if (c.state.active) TimerService.ensure(context)
    }

    companion object {
        const val PAUSE = "drained.sleeptimer.PAUSE"
        const val RESUME = "drained.sleeptimer.RESUME"
        const val CANCEL = "drained.sleeptimer.CANCEL"
        const val PLUS = "drained.sleeptimer.PLUS"
        const val MINUS = "drained.sleeptimer.MINUS"
        const val SET = "drained.sleeptimer.SET"
        const val REPOST = "drained.sleeptimer.REPOST"
        const val TOGGLE = "drained.sleeptimer.TOGGLE"
        const val KEY_TIME = "time"
    }
}

/** Boot, app update and clock changes. */
class SystemReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val c = TimerController.init(context) // init() handles the reboot conversion
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED -> c.wallClockChanged()
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> c.sync()
        }
    }
}
