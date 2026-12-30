package drained.sleeptimer.core

enum class Status { IDLE, RUNNING, PAUSED, COMPLETED }

/** Immutable timer state. All transitions are pure so they can be unit tested. */
data class TimerState(
    val status: Status = Status.IDLE,
    val totalMs: Long = 0,
    val deadlineElapsed: Long = 0,
    val deadlineWall: Long = 0,
    val pausedMs: Long = 0,
    val bootCount: Int = 0,
    val stopMedia: Boolean = false,
    val silentFinish: Boolean = false,
) {
    val active get() = status == Status.RUNNING || status == Status.PAUSED

    fun remaining(nowElapsed: Long): Long = when (status) {
        Status.RUNNING -> (deadlineElapsed - nowElapsed).coerceAtLeast(0)
        Status.PAUSED -> pausedMs
        else -> 0
    }
}

data class Clock(val elapsed: Long, val wall: Long, val boot: Int)

object TimerLogic {
    const val MAX_MS = (99 * 3600 + 59 * 60 + 59) * 1000L
    const val MIN_MS = 1000L

    private fun running(s: TimerState, ms: Long, c: Clock) = s.copy(
        status = Status.RUNNING, deadlineElapsed = c.elapsed + ms,
        deadlineWall = c.wall + ms, pausedMs = 0, bootCount = c.boot,
    )

    /** Starting never replaces an active timer. */
    fun start(s: TimerState, ms: Long, stop: Boolean, silent: Boolean, c: Clock): TimerState {
        if (s.active || ms < MIN_MS) return s
        val d = ms.coerceAtMost(MAX_MS)
        return running(TimerState(totalMs = d, stopMedia = stop, silentFinish = silent), d, c)
    }

    fun setDuration(s: TimerState, ms: Long, c: Clock): TimerState {
        if (!s.active || ms < MIN_MS) return s
        val d = ms.coerceAtMost(MAX_MS)
        return if (s.status == Status.PAUSED) s.copy(totalMs = d, pausedMs = d)
        else running(s.copy(totalMs = d), d, c)
    }

    /** A subtraction that would end the timer is ignored (protects against stray taps). */
    fun adjust(s: TimerState, delta: Long, c: Clock): TimerState {
        if (!s.active) return s
        val old = s.remaining(c.elapsed)
        val new = (old + delta).coerceAtMost(MAX_MS)
        if (old <= 0 || new < MIN_MS) return s
        val total = (s.totalMs + (new - old)).coerceIn(new, MAX_MS)
        return if (s.status == Status.PAUSED) s.copy(totalMs = total, pausedMs = new)
        else running(s.copy(totalMs = total), new, c)
    }

    fun pause(s: TimerState, c: Clock): TimerState {
        val left = s.remaining(c.elapsed)
        return if (s.status == Status.RUNNING && left > 0) s.copy(status = Status.PAUSED, pausedMs = left) else s
    }

    fun resume(s: TimerState, c: Clock) = if (s.status == Status.PAUSED) running(s, s.pausedMs, c) else s

    fun reset(s: TimerState, c: Clock) = setDuration(s, s.totalMs, c)

    fun isExpired(s: TimerState, nowElapsed: Long) =
        s.status == Status.RUNNING && nowElapsed >= s.deadlineElapsed

    /** elapsedRealtime restarts at boot, so after a reboot the wall-clock deadline is used. */
    fun afterReboot(s: TimerState, c: Clock): TimerState {
        if (s.bootCount == c.boot) return s
        if (s.status != Status.RUNNING) return s.copy(bootCount = c.boot)
        val left = (s.deadlineWall - c.wall).coerceAtMost(s.totalMs)
        return if (left <= 0) s.copy(status = Status.COMPLETED, bootCount = c.boot)
        else running(s, left, c)
    }

    /** Keeps the reboot fallback correct after the user or network changes the system clock. */
    fun wallClockChanged(s: TimerState, c: Clock) =
        if (s.status == Status.RUNNING) s.copy(deadlineWall = c.wall + s.remaining(c.elapsed)) else s
}
