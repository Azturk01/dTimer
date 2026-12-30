package drained.sleeptimer.core

/** sign: 0 = absolute duration, +1 = add, -1 = subtract. */
data class TimeInput(val ms: Long, val sign: Int)

object TimeText {
    private val unit = Regex("(\\d{1,6})\\s*(saat|sa|h|dəq|deq|dq|d|m|san|sn|s)")

    /** "90" = minutes, "1:30" = h:mm, "1:30:15", "1h 30m", "45s", "+5", "-10". */
    fun parse(raw: String): TimeInput? {
        var t = raw.trim().lowercase()
        var sign = 0
        if (t.startsWith("+")) { sign = 1; t = t.drop(1).trim() }
        else if (t.startsWith("-") || t.startsWith("−")) { sign = -1; t = t.drop(1).trim() }
        val seconds: Long = when {
            t.matches(Regex("\\d{1,4}")) -> t.toLong() * 60
            t.matches(Regex("\\d{1,2}:\\d{1,2}(:\\d{1,2})?")) -> {
                val p = t.split(":").map { it.toLong() }
                if (p[1] > 59 || p.getOrElse(2) { 0 } > 59) return null
                p[0] * 3600 + p[1] * 60 + p.getOrElse(2) { 0 }
            }
            t.isNotEmpty() && unit.replace(t, "").isBlank() -> unit.findAll(t).sumOf {
                val n = it.groupValues[1].toLong()
                when (it.groupValues[2]) {
                    "saat", "sa", "h" -> n * 3600
                    "san", "sn", "s" -> n
                    else -> n * 60
                }
            }
            else -> return null
        }
        val ms = seconds * 1000
        return if (ms < 1000 || ms > TimerLogic.MAX_MS) null else TimeInput(ms, sign)
    }

    /** Rounds up, so 00:00:00 is shown only when the time is really over. */
    fun format(ms: Long): String {
        val s = (ms.coerceAtLeast(0) + 999) / 1000
        return "%02d:%02d:%02d".format(java.util.Locale.ROOT, s / 3600, s / 60 % 60, s % 60)
    }
}
