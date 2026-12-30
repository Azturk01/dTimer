package drained.sleeptimer.timer

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import drained.sleeptimer.core.Clock
import drained.sleeptimer.core.Loc
import drained.sleeptimer.core.Status
import drained.sleeptimer.core.TimerLogic
import drained.sleeptimer.core.TimerState
import drained.sleeptimer.data.Store
import drained.sleeptimer.media.MediaStopper
import drained.sleeptimer.notify.Notices
import drained.sleeptimer.tile.Tiles
import drained.sleeptimer.widget.Widgets

/**
 * The single source of truth. Every caller (activities, tiles, receivers, service) runs on the
 * main thread, so transitions are serialized without locks.
 */
object TimerController {
    private lateinit var app: Context
    private var loaded = false
    var state = TimerState()
        private set
    var finishing = false
        private set
    private val listeners = LinkedHashSet<() -> Unit>()

    fun init(context: Context): TimerController {
        val prefs = Store(context)
        Loc.lang = prefs.lang
        Loc.systemFont = prefs.flag("systemFont")
        if (loaded) return this
        app = context.applicationContext
        loaded = true
        val saved = Store(app).loadState()
        val now = clock()
        state = saved
        val restored = TimerLogic.afterReboot(saved, now)
        when {
            restored !== saved -> apply(restored)
            TimerLogic.isExpired(saved, now.elapsed) ->
                // Long overdue (process was force-stopped): don't pause unrelated media now.
                if (now.elapsed - saved.deadlineElapsed < 900_000) finish()
                else apply(saved.copy(status = Status.COMPLETED))
        }
        return this
    }

    fun clock() = Clock(
        SystemClock.elapsedRealtime(), System.currentTimeMillis(),
        Settings.Global.getInt(app.contentResolver, Settings.Global.BOOT_COUNT, 0),
    )

    fun remaining() = state.remaining(SystemClock.elapsedRealtime())

    fun observe(l: () -> Unit) { listeners.add(l) }
    fun remove(l: () -> Unit) { listeners.remove(l) }

    fun start(ms: Long) {
        if (state.active) return
        val store = Store(app)
        MediaStopper.cancel()
        finishing = false
        apply(TimerLogic.start(state, ms, store.flag("stopMedia"), store.flag("silentFinish"), clock()))
    }

    fun setDuration(ms: Long) = apply(TimerLogic.setDuration(state, ms, clock()))
    fun adjust(delta: Long) = apply(TimerLogic.adjust(state, delta, clock()))
    fun pause() = apply(TimerLogic.pause(state, clock()))
    fun resume() = apply(TimerLogic.resume(state, clock()))
    fun reset() = apply(TimerLogic.reset(state, clock()))
    fun cancel() { if (state.active) apply(state.copy(status = Status.IDLE)) }
    fun wallClockChanged() = apply(TimerLogic.wallClockChanged(state, clock()))

    fun checkExpiry() { if (TimerLogic.isExpired(state, SystemClock.elapsedRealtime())) finish() }

    /** Re-creates alarms, notification and service (boot, app update, app opened). */
    fun sync() {
        if (!state.active) return
        schedule()
        TimerService.ensure(app)
    }

    private fun apply(new: TimerState) {
        if (new == state) return
        state = new
        Store(app).saveState(new)
        schedule()
        when {
            new.active -> { Notices.clearResults(app); TimerService.ensure(app) }
            !finishing -> TimerService.stop(app)
        }
        publish()
    }

    private fun publish() {
        Tiles.refresh(app)
        Widgets.refresh(app)
        listeners.toList().forEach { it() }
    }

    private fun finish() {
        if (state.status != Status.RUNNING) return
        val lock = app.getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "dtimer:finish")
        lock.setReferenceCounted(false)
        lock.acquire(15_000)
        finishing = true
        val silent = state.silentFinish
        val stop = state.stopMedia
        apply(state.copy(status = Status.COMPLETED))
        TimerService.ensure(app) // stay in the foreground while media is being stopped
        MediaStopper.run(app, stop) { stillPlaying ->
            finishing = false
            if (!silent) Notices.finished(app, Store(app).flag("endVibrate"), stillPlaying)
            if (!state.active) TimerService.stop(app)
            if (lock.isHeld) lock.release()
        }
    }

    private fun schedule() {
        val alarms = app.getSystemService(AlarmManager::class.java)
        listOf(0, 1, 5, 10).forEach { minutes ->
            val pi = PendingIntent.getBroadcast(
                app, minutes, Intent(app, AlarmReceiver::class.java).putExtra("warn", minutes),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            alarms.cancel(pi)
            val at = state.deadlineElapsed - minutes * 60_000L
            val wanted = state.status == Status.RUNNING &&
                (minutes == 0 || (Store(app).flag("warn$minutes") && at > SystemClock.elapsedRealtime()))
            if (!wanted) return@forEach
            if (Build.VERSION.SDK_INT < 31 || alarms.canScheduleExactAlarms()) {
                alarms.setExactAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi)
            } else {
                alarms.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, at, pi)
            }
        }
    }
}
