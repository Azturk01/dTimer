package drained.sleeptimer.core

import org.json.JSONArray
import org.json.JSONObject

data class Template(
    val id: String,
    val name: String,
    val seconds: Long,
    val description: String = "",
    val tileSlot: Int = 0, // 0 = none, 1..4 = Quick Settings template tile
)

object Templates {
    const val SLOTS = 4

    fun upsert(list: List<Template>, t: Template): List<Template> {
        val cleared = if (t.tileSlot == 0) list else
            list.map { if (it.id != t.id && it.tileSlot == t.tileSlot) it.copy(tileSlot = 0) else it }
        return if (cleared.any { it.id == t.id }) cleared.map { if (it.id == t.id) t else it } else cleared + t
    }

    fun copy(list: List<Template>, id: String, newId: String): List<Template> {
        val i = list.indexOfFirst { it.id == id }
        if (i < 0) return list
        val c = list[i].copy(id = newId, name = list[i].name + " (2)", tileSlot = 0)
        return list.toMutableList().apply { add(i + 1, c) }
    }

    fun move(list: List<Template>, id: String, by: Int): List<Template> {
        val i = list.indexOfFirst { it.id == id }
        val j = i + by
        if (i < 0 || j !in list.indices) return list
        return list.toMutableList().apply { add(j, removeAt(i)) }
    }

    fun toJson(list: List<Template>): JSONArray = JSONArray().also { a ->
        list.forEach {
            a.put(JSONObject().put("id", it.id).put("name", it.name).put("seconds", it.seconds)
                .put("description", it.description).put("slot", it.tileSlot))
        }
    }

    /** Throws on malformed data so an import never half-applies. */
    fun fromJson(a: JSONArray): List<Template> = (0 until a.length()).map { i ->
        val o = a.getJSONObject(i)
        val sec = o.getLong("seconds")
        require(sec in 1..TimerLogic.MAX_MS / 1000)
        Template(o.getString("id"), o.getString("name").take(60), sec,
            o.optString("description").take(200), o.optInt("slot").coerceIn(0, SLOTS))
    }.distinctBy { it.id }
}
