package drained.sleeptimer

import drained.sleeptimer.core.*
import org.json.JSONArray
import org.junit.Assert.*
import org.junit.Test

class CoreTest {
    private val c = Clock(elapsed = 10_000, wall = 1_000_000, boot = 1)
    private fun later(ms: Long) = c.copy(elapsed = c.elapsed + ms, wall = c.wall + ms)
    private fun started(ms: Long = 1_800_000) = TimerLogic.start(TimerState(), ms, false, false, c)

    @Test fun startUsesMonotonicDeadline() {
        val s = started()
        assertEquals(Status.RUNNING, s.status)
        assertEquals(1_740_000, s.remaining(c.elapsed + 60_000))
    }

    @Test fun activeTimerIsNeverReplacedByStart() {
        val s = started()
        assertSame(s, TimerLogic.start(s, 5_000, false, false, later(1000)))
    }

    @Test fun pauseFreezesAndResumeContinues() {
        val p = TimerLogic.pause(started(), later(60_000))
        assertEquals(1_740_000, p.remaining(c.elapsed + 999_999))
        val r = TimerLogic.resume(p, later(600_000))
        assertEquals(1_740_000, r.remaining(later(600_000).elapsed))
    }

    @Test fun adjustAddsSubtractsAndRefusesToEndTimer() {
        val s = started(600_000)
        assertEquals(900_000, TimerLogic.adjust(s, 300_000, c).remaining(c.elapsed))
        assertEquals(300_000, TimerLogic.adjust(s, -300_000, c).remaining(c.elapsed))
        assertSame(s, TimerLogic.adjust(s, -600_000, c))
    }

    @Test fun resetRestoresFullDuration() {
        val r = TimerLogic.reset(started(600_000), later(100_000))
        assertEquals(600_000, r.remaining(later(100_000).elapsed))
    }

    @Test fun rebootUsesWallDeadline() {
        val s = started(600_000)
        val boot = Clock(elapsed = 5_000, wall = c.wall + 100_000, boot = 2)
        assertEquals(500_000, TimerLogic.afterReboot(s, boot).remaining(boot.elapsed))
        assertEquals(Status.COMPLETED, TimerLogic.afterReboot(s, boot.copy(wall = c.wall + 700_000)).status)
        // A clock moved backwards cannot make the timer longer than it was.
        assertEquals(600_000, TimerLogic.afterReboot(s, boot.copy(wall = 0)).remaining(boot.elapsed))
    }

    @Test fun clockChangeDoesNotChangeRemaining() {
        val jumped = later(100_000).copy(wall = 5_000_000)
        val s = TimerLogic.wallClockChanged(started(600_000), jumped)
        assertEquals(500_000, s.remaining(jumped.elapsed))
        assertEquals(5_500_000, s.deadlineWall)
    }

    @Test fun expiry() {
        val s = started(1000)
        assertFalse(TimerLogic.isExpired(s, c.elapsed + 999))
        assertTrue(TimerLogic.isExpired(s, c.elapsed + 1000))
    }

    @Test fun parsing() {
        assertEquals(TimeInput(5_400_000, 0), TimeText.parse("90"))
        assertEquals(TimeInput(5_400_000, 0), TimeText.parse("1:30"))
        assertEquals(TimeInput(3_723_000, 0), TimeText.parse("1:02:03"))
        assertEquals(TimeInput(5_400_000, 0), TimeText.parse("1h 30m"))
        assertEquals(TimeInput(45_000, 0), TimeText.parse(" 45S "))
        assertEquals(TimeInput(600_000, 1), TimeText.parse("+10"))
        assertEquals(TimeInput(300_000, -1), TimeText.parse("-5 dəq"))
        listOf("", "abc", "0", "1:75", "100:00", "12x", "99999").forEach { assertNull(it, TimeText.parse(it)) }
    }

    @Test fun formatting() {
        assertEquals("00:30:00", TimeText.format(1_800_000))
        assertEquals("00:00:01", TimeText.format(1))
        assertEquals("00:00:00", TimeText.format(0))
    }

    @Test fun templates() {
        val a = Template("a", "A", 60, tileSlot = 1)
        val b = Template("b", "B", 120, "d")
        var l = Templates.upsert(Templates.upsert(emptyList(), a), b)
        l = Templates.upsert(l, b.copy(tileSlot = 1)) // slot moves to b
        assertEquals(listOf(0, 1), l.map { it.tileSlot })
        assertEquals(listOf("b", "a"), Templates.move(l, "b", -1).map { it.id })
        assertEquals(l, Templates.move(l, "a", -1))
        assertEquals(listOf("a", "c", "b"), Templates.copy(l, "a", "c").map { it.id })
        assertEquals(l, Templates.fromJson(JSONArray(Templates.toJson(l).toString())))
    }

    @Test(expected = IllegalArgumentException::class)
    fun badImportIsRejected() {
        Templates.fromJson(JSONArray("""[{"id":"x","name":"x","seconds":-1}]"""))
    }
}
