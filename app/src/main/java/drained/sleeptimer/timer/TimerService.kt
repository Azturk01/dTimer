package drained.sleeptimer.timer

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import drained.sleeptimer.notify.Notices

/** Keeps the process in the foreground; the countdown itself is deadline + AlarmManager. */
class TimerService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            TimerController.checkExpiry()
            if (TimerController.state.active) handler.postDelayed(this, 1000)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        instance = this
        val controller = TimerController.init(this)
        // startForeground must be called for every startForegroundService.
        try {
            refresh()
        } catch (e: RuntimeException) {
            stopSelf() // the system refused a background (re)start
            return START_NOT_STICKY
        }
        if (!controller.state.active && !controller.finishing) shutdown()
        return START_STICKY
    }

    fun refresh() {
        val n = Notices.ongoing(this, TimerController.state)
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(Notices.ONGOING_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(Notices.ONGOING_ID, n)
        }
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    private fun shutdown() {
        handler.removeCallbacks(tick)
        stopForeground(STOP_FOREGROUND_REMOVE)
        instance = null
        stopSelf()
    }

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        if (instance === this) instance = null
    }

    companion object {
        private var instance: TimerService? = null

        fun ensure(context: Context) {
            val running = instance
            try {
                if (running != null) running.refresh()
                else context.startForegroundService(Intent(context, TimerService::class.java))
            } catch (e: RuntimeException) {
                // Background start refused: the alarm still ends the timer, show a plain notification.
                Notices.post(context, Notices.ONGOING_ID, Notices.ongoing(context, TimerController.state))
            }
        }

        fun stop(context: Context) {
            // If a start is still queued, onStartCommand sees the inactive state and stops itself.
            instance?.shutdown()
            Notices.cancelOngoing(context)
        }
    }
}
