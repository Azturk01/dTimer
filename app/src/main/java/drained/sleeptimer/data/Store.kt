package drained.sleeptimer.data

import android.content.Context
import android.content.SharedPreferences
import drained.sleeptimer.core.Lang
import drained.sleeptimer.core.Loc
import drained.sleeptimer.core.Status
import drained.sleeptimer.core.Template
import drained.sleeptimer.core.Templates
import drained.sleeptimer.core.TimerState
import org.json.JSONArray
import org.json.JSONObject

/** All data is local. SharedPreferences gives synchronous reads for tiles and receivers. */
class Store(context: Context) {
    val appContext: Context = context.applicationContext
    private val p: SharedPreferences =
        appContext.getSharedPreferences("dtimer", Context.MODE_PRIVATE)

    var defaultSeconds: Long
        get() = p.getLong("defaultSeconds", 1800)
        set(v) { p.edit().putLong("defaultSeconds", v).apply() }
    var defaultTemplateId: String
        get() = p.getString("defaultTemplate", "") ?: ""
        set(v) { p.edit().putString("defaultTemplate", v).apply() }

    var lang: Lang
        get() = if (p.getString("lang", "en") == "az") Lang.AZ else Lang.EN
        set(v) { p.edit().putString("lang", v.name.lowercase()).apply(); Loc.lang = v }

    fun flag(key: String, def: Boolean = false) = p.getBoolean(key, def)
    fun setFlag(key: String, v: Boolean) {
        p.edit().putBoolean(key, v).apply()
        if (key == "systemFont") Loc.systemFont = v
    }

    var templates: List<Template>
        get() = runCatching { Templates.fromJson(JSONArray(p.getString("templates", "[]"))) }
            .getOrDefault(emptyList())
        set(v) { p.edit().putString("templates", Templates.toJson(v).toString()).apply() }

    /** Duration used by the main tile. */
    fun quickSeconds(): Long =
        templates.firstOrNull { it.id == defaultTemplateId }?.seconds ?: defaultSeconds

    fun loadState(): TimerState = TimerState(
        status = runCatching { Status.valueOf(p.getString("s.status", "IDLE")!!) }.getOrDefault(Status.IDLE),
        totalMs = p.getLong("s.total", 0),
        deadlineElapsed = p.getLong("s.elapsed", 0),
        deadlineWall = p.getLong("s.wall", 0),
        pausedMs = p.getLong("s.paused", 0),
        bootCount = p.getInt("s.boot", 0),
        stopMedia = p.getBoolean("s.stop", false),
        silentFinish = p.getBoolean("s.silent", false),
    )

    fun saveState(s: TimerState) {
        // commit(): must be on disk before the process can be killed.
        p.edit().putString("s.status", s.status.name).putLong("s.total", s.totalMs)
            .putLong("s.elapsed", s.deadlineElapsed).putLong("s.wall", s.deadlineWall)
            .putLong("s.paused", s.pausedMs).putInt("s.boot", s.bootCount)
            .putBoolean("s.stop", s.stopMedia).putBoolean("s.silent", s.silentFinish).commit()
    }

    fun export(): String {
        val o = JSONObject().put("version", 1).put("defaultSeconds", defaultSeconds)
            .put("defaultTemplate", defaultTemplateId).put("templates", Templates.toJson(templates))
        FLAGS.forEach { (k, d) -> o.put(k, flag(k, d)) }
        return o.toString(2)
    }

    fun import(text: String) {
        val o = JSONObject(text)
        require(o.getInt("version") == 1)
        val list = Templates.fromJson(o.getJSONArray("templates"))
        val seconds = o.getLong("defaultSeconds")
        require(seconds in 1..359999)
        templates = list
        defaultSeconds = seconds
        defaultTemplateId = o.optString("defaultTemplate")
        FLAGS.forEach { (k, d) -> setFlag(k, o.optBoolean(k, d)) }
    }

    companion object {
        /** key to default */
        val FLAGS = listOf(
            "warn1" to false, "warn5" to false, "warn10" to false,
            "warnSound" to false, "warnVibrate" to true, "endVibrate" to false,
            "stopMedia" to false, "silentFinish" to false, "systemFont" to false,
        )
    }
}
