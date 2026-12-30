package drained.sleeptimer.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import drained.sleeptimer.R
import drained.sleeptimer.core.Loc
import drained.sleeptimer.core.S
import drained.sleeptimer.core.Status
import drained.sleeptimer.core.TimeText
import drained.sleeptimer.data.Store
import drained.sleeptimer.timer.ActionReceiver
import drained.sleeptimer.timer.TimerController
import drained.sleeptimer.ui.QuickActivity

class WidgetReceiver : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        TimerController.init(context)
        ids.forEach { Widgets.paint(context, manager, it) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) {
        TimerController.init(context)
        Widgets.paint(context, manager, id)
    }
}

/**
 * Compact control widget. Resizing it below [BIG_MIN_HEIGHT_DP] shows the one-row layout;
 * taller shows the full control row. Countdown uses the chronometer, so no periodic updates are needed.
 */
object Widgets {
    private const val BIG_MIN_HEIGHT_DP = 110

    fun refresh(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        mgr.getAppWidgetIds(ComponentName(context, WidgetReceiver::class.java))
            .forEach { paint(context, mgr, it) }
    }

    fun paint(context: Context, mgr: AppWidgetManager, id: Int) {
        val opts = mgr.getAppWidgetOptions(id)
        val hDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 40).toFloat()
        val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180).toFloat()
        val big = hDp >= BIG_MIN_HEIGHT_DP
        // Text grows with the widget in both directions; the width limit keeps "00:30:00" on one line.
        val timeSp = if (big) minOf(hDp * 0.30f, wDp / 6.5f).coerceIn(12f, 90f)
                     else minOf(hDp * 0.45f, wDp / 9f).coerceIn(10f, 44f)
        val btnSp = if (big) minOf(hDp * 0.12f, wDp / 15f).coerceIn(8f, 28f)
                    else minOf(hDp * 0.26f, wDp / 22f).coerceIn(8f, 22f)
        val s = TimerController.state
        val running = s.status == Status.RUNNING
        val shown = if (s.active) s.remaining(SystemClock.elapsedRealtime())
        else Store(context).quickSeconds() * 1000

        val sys = Loc.systemFont
        val layout = when {
            big && sys -> R.layout.widget_large_sys
            big -> R.layout.widget_large
            sys -> R.layout.widget_small_sys
            else -> R.layout.widget_small
        }
        val views = RemoteViews(context.packageName, layout)
        views.setViewVisibility(R.id.w_time, if (running) View.VISIBLE else View.GONE)
        views.setViewVisibility(R.id.w_still, if (running) View.GONE else View.VISIBLE)
        views.setChronometerCountDown(R.id.w_time, true)
        views.setTextViewTextSize(R.id.w_time, TypedValue.COMPLEX_UNIT_SP, timeSp)
        views.setTextViewTextSize(R.id.w_still, TypedValue.COMPLEX_UNIT_SP, timeSp)
        views.setTextViewTextSize(R.id.w_toggle, TypedValue.COMPLEX_UNIT_SP, btnSp)
        views.setChronometer(R.id.w_time, s.deadlineElapsed, null, running)
        views.setTextViewText(
            R.id.w_still,
            if (s.status == Status.PAUSED) "${TimeText.format(shown)} ${S.PAUSED_SUFFIX.text}"
            else TimeText.format(shown),
        )
        views.setTextViewText(
            R.id.w_toggle,
            when (s.status) {
                Status.RUNNING -> S.PAUSE.text
                Status.PAUSED -> S.RESUME.text
                else -> S.START.text
            },
        )
        views.setOnClickPendingIntent(R.id.w_toggle, broadcast(context, ActionReceiver.TOGGLE, 40))
        views.setOnClickPendingIntent(R.id.w_root, openApp(context))
        if (big) {
            views.setTextViewTextSize(R.id.w_minus, TypedValue.COMPLEX_UNIT_SP, btnSp)
            views.setTextViewTextSize(R.id.w_plus, TypedValue.COMPLEX_UNIT_SP, btnSp)
            views.setTextViewTextSize(R.id.w_cancel, TypedValue.COMPLEX_UNIT_SP, btnSp)
            views.setTextViewText(R.id.w_minus, S.MINUS5.text)
            views.setTextViewText(R.id.w_plus, S.PLUS5.text)
            views.setTextViewText(R.id.w_cancel, S.CANCEL_BTN.text)
            views.setOnClickPendingIntent(R.id.w_minus, broadcast(context, ActionReceiver.MINUS, 41))
            views.setOnClickPendingIntent(R.id.w_plus, broadcast(context, ActionReceiver.PLUS, 42))
            views.setOnClickPendingIntent(R.id.w_cancel, broadcast(context, ActionReceiver.CANCEL, 43))
        }
        mgr.updateAppWidget(id, views)
    }

    private fun broadcast(c: Context, action: String, code: Int): PendingIntent =
        PendingIntent.getBroadcast(
            c, code, Intent(c, ActionReceiver::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun openApp(c: Context): PendingIntent =
        PendingIntent.getActivity(
            c, 44, Intent(c, QuickActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}
