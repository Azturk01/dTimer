package drained.sleeptimer.tile

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import drained.sleeptimer.core.S
import drained.sleeptimer.core.TimeText
import drained.sleeptimer.data.Store
import drained.sleeptimer.timer.TimerController
import drained.sleeptimer.ui.QuickActivity

/** slot 0 is the main tile; 1..4 are bound to templates. */
abstract class BaseTile(private val slot: Int) : TileService() {
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() { render(); handler.postDelayed(this, 1000) }
    }

    override fun onStartListening() { TimerController.init(this); handler.post(tick) }
    override fun onStopListening() { handler.removeCallbacks(tick) }
    override fun onDestroy() { handler.removeCallbacks(tick) }

    private fun template() = Store(this).templates.firstOrNull { it.tileSlot == slot }

    private fun render() {
        val tile = qsTile ?: return
        val c = TimerController
        val t = if (slot == 0) null else template()
        tile.label = if (slot == 0) "dTimer" else t?.name ?: S.TILE_TEMPLATE_LABEL.fmt(slot)
        tile.state = when {
            slot != 0 && t == null -> Tile.STATE_UNAVAILABLE
            c.state.active && slot == 0 -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        if (Build.VERSION.SDK_INT >= 29) {
            val seconds = if (slot == 0) Store(this).quickSeconds() else t?.seconds ?: 0
            tile.subtitle = if (slot == 0 && c.state.active) TimeText.format(c.remaining())
            else TimeText.format(seconds * 1000)
        }
        tile.updateTile()
    }

    override fun onClick() {
        val c = TimerController.init(this)
        if (c.state.active) { open(); return } // never reset a running timer from a tile
        val seconds = if (slot == 0) Store(this).quickSeconds() else template()?.seconds ?: return
        c.start(seconds * 1000)
        render()
    }

    private fun open() {
        if (isLocked) unlockAndRun { launch() } else launch()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun launch() {
        val intent = Intent(this, QuickActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 30, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            startActivityAndCollapse(intent)
        }
    }
}

class MainTile : BaseTile(0)
class TemplateTile1 : BaseTile(1)
class TemplateTile2 : BaseTile(2)
class TemplateTile3 : BaseTile(3)
class TemplateTile4 : BaseTile(4)

object Tiles {
    fun refresh(context: Context) {
        listOf(
            MainTile::class.java, TemplateTile1::class.java, TemplateTile2::class.java,
            TemplateTile3::class.java, TemplateTile4::class.java,
        ).forEach { runCatching { TileService.requestListeningState(context, ComponentName(context, it)) } }
    }
}
