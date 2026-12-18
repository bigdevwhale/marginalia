package app.marginalia

import app.marginalia.domain.Day
import app.marginalia.domain.Engine
import app.marginalia.domain.Path
import app.marginalia.domain.Settings
import app.marginalia.domain.Steps
import app.marginalia.domain.Trial
import app.marginalia.domain.World
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EngineTest {
    private val start = 20_000L

    private fun hours(total: Int, dawn: Int = 0, dusk: Int = 0): List<Int> {
        val h = IntArray(24)
        h[6] = dawn; h[22] = dusk
        val rest = total - dawn - dusk
        for (k in 9..18) h[k] = rest / 10
        h[12] += rest - rest / 10 * 10
        return h.toList()
    }

    private fun World.walk(d: Long, total: Int, dawn: Int = 0, dusk: Int = 0) =
        copy(days = days + (d to Day(phone = total, ph = hours(total, dawn, dusk)))).let { Engine.tick(it, d) }

    private fun fresh() = World(start = start, settings = Settings(onboarded = true, firstQuota = 13_500))

    @Test fun `the road is about half a year at 15 000 a day`() {
        assertEquals(2_730_000, Path.TOTAL)
        // a steady walker who rises to each trial when standing at a gate
        var w = fresh()
        var d = start
        while (Engine.progress(w, d - 1).finished == null && d < start + 400) {
            val p = Engine.progress(w, d - 1)
            val q = Engine.quota(w, d)
            val need = when (val t = p.current?.trial.takeIf { p.atGate }) {
                is Trial.Day -> Path.steps(q, t.k) + 100
                is Trial.Streak -> Path.steps(q, t.k) + 100
                else -> 0
            }
            w = w.walk(d, maxOf(15_000, need), dawn = 2_000, dusk = 2_500)
            d++
        }
        val days = (Engine.progress(w, d).finished ?: Long.MAX_VALUE) - start + 1
        assertTrue("finished in $days days", days in 170..215)
    }

    @Test fun `a guardian holds the steps and lets them on when passed`() {
        var w = fresh()
        // 45 000 to Charon, then 10 000 more waiting at his gate on a day the lesson isn't done
        w = w.walk(start, 12_000).walk(start + 1, 12_000).walk(start + 2, 12_000).walk(start + 3, 9_000)
        var p = Engine.progress(w, start + 3)
        assertEquals(0, p.stage)
        assertTrue(p.atGate)
        assertEquals(0, p.bank)
        w = w.walk(start + 4, 10_000)
        p = Engine.progress(w, start + 4)
        assertEquals(10_000, p.bank)
        // a day with the lesson done: through, and the banked steps go on with him
        w = w.walk(start + 5, 14_000)
        p = Engine.progress(w, start + 5)
        assertEquals(1, p.stage)
        assertEquals(24_000, p.pos)
    }

    @Test fun `a bribe opens the gate`() {
        var w = fresh()
        for (i in 0 until 4) w = w.walk(start + i, 14_000)
        w = w.walk(start + 4, 2_000)
        assertTrue(Engine.progress(w, start + 4).stage >= 1) // Charon passed fairly on the lessons
        // reach Minos (60 000 more) on small days that don't make a streak
        var d = start + 5
        while (!Engine.progress(w, d - 1).atGate) { w = w.walk(d, if (d % 2 == 0L) 20_000 else 4_000); d++ }
        val p = Engine.progress(w, d - 1)
        assertEquals("h1", p.current!!.id)
        val bribed = Engine.bribe(w, "h1", d - 1)!!
        val after = Engine.progress(bribed, d - 1)
        assertEquals(2, after.stage)
        assertTrue(after.passed[1]!!.bribed)
        assertEquals(Engine.purse(w, d - 1) - 3, Engine.purse(bribed, d - 1))
    }

    @Test fun `branches - one a lesson, another for a double`() {
        var w = fresh()
        w = w.walk(start, 13_500).walk(start + 1, 27_000).walk(start + 2, 5_000)
        assertEquals(3, Engine.earned(w, start + 2))
    }

    @Test fun `the lesson follows the median of the week`() {
        var w = fresh()
        for (i in 0 until 7) w = w.walk(start + i, listOf(8_000, 10_000, 300, 12_000, 10_000, 9_000, 11_000)[i])
        // walked days 8, 9, 10, 10, 11, 12 → median 10 000 → ×0.9 = 9 000
        assertEquals(9_000, Engine.newQuota(w, start + 7))
    }

    @Test fun `an indulgence forgives a missed day in a run`() {
        var w = fresh().copy(indulgences = 1)
        w = w.walk(start, 14_000).walk(start + 1, 14_000).walk(start + 2, 1_000).walk(start + 3, 14_000)
        assertTrue(start + 2 in w.covered)
        assertEquals(0, w.indulgences)
        assertEquals(3, Engine.streak(w, start + 3))
    }

    @Test fun `an indulgence kept in reserve isn't spent on an old miss that saves nothing`() {
        // a run of two, then two lazy days, then the lessons again: the run is already broken twice
        var w = fresh()
        w = w.walk(start, 14_000).walk(start + 1, 14_000).walk(start + 2, 1_000).walk(start + 3, 1_000).walk(start + 4, 14_000)
        // bought the next day, for later (#6)
        w = Engine.buyIndulgence(w.walk(start + 5, 14_000), start + 5)!!.let { Engine.tick(it, start + 5) }
        assertEquals(1, w.indulgences)
        assertTrue(w.covered.isEmpty())
        // and it does its work on the next missed day
        w = w.walk(start + 6, 1_000).walk(start + 7, 14_000)
        assertTrue(start + 6 in w.covered)
        assertEquals(0, w.indulgences)
    }

    @Test fun `dawn and dusk trials read the hours`() {
        var w = fresh()
        w = w.walk(start, 14_000, dawn = 1_600)
        assertTrue(Engine.trialMet(w, Trial.Dawn(1_500), start, start))
        assertFalse(Engine.trialMet(w, Trial.Dusk(1_500), start, start))
    }

    @Test fun `the counter after a reboot and against glitches`() {
        val t0 = 1_000_000_000L
        // normal
        assertEquals(500L, Steps.delta(10_000, t0, 10_500, t0 + 600_000, 0))
        // reboot: the counter starts from zero
        assertEquals(300L, Steps.delta(10_000, t0, 300, t0 + 600_000, t0 + 1_000))
        // smaller without a reboot: a glitch
        assertEquals(0L, Steps.delta(10_000, t0, 300, t0 + 600_000, t0 - 1_000))
        // more than could be walked in a minute
        assertEquals(1_240L, Steps.delta(10_000, t0, 60_000, t0 + 60_000, 0))
    }

    @Test fun `a long gap is spread over the days it covers, but not over the small hours`() {
        val zone = java.time.ZoneOffset.UTC
        val from = java.time.LocalDate.of(2026, 12, 1).atTime(20, 0).toInstant(zone).toEpochMilli()
        val to = from + 12 * 3_600_000L
        val m = Steps.spread(3_000, from, to, zone)
        assertEquals(2, m.size)
        assertEquals(2_000, m.values.first().sum())
        assertEquals(3_000, m.values.sumOf { it.sum() })
        assertEquals(0, m.values.last().take(Steps.DAWN).sum())
    }

    @Test fun `a band's morning record doesn't wake the rooster (#4)`() {
        val zone = java.time.ZoneOffset.UTC
        val day = java.time.LocalDate.of(2026, 12, 5)
        val midnight = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val noon = midnight + 12 * 3_600_000L
        val h = Steps.healthDays(listOf(Steps.Span("band", midnight, noon, 6_000)), zone).getValue(day.toEpochDay())
        assertEquals(6_000, h.sum())
        assertEquals(0, h.take(Steps.DAWN).sum())
        // a gap that lies wholly in the night is still the night's
        val n = Steps.spread(900, midnight + 3_600_000L, midnight + 4 * 3_600_000L, zone).getValue(day.toEpochDay())
        assertEquals(900, n.take(Steps.DAWN).sum())
        // a short gap at night is believed
        val s = Steps.spread(2_400, midnight + 4 * 3_600_000L, midnight + 5 * 3_600_000L + 30 * 60_000L, zone).getValue(day.toEpochDay())
        assertEquals(2_400, s.take(Steps.DAWN).sum())
    }

    @Test fun `the lesson set by hand stands from today, never taking a done lesson back (#5)`() {
        var w = fresh()
        for (d in start until start + 7) w = w.walk(d, 10_000)
        val today = start + 7
        w = Engine.tick(w, today)
        assertEquals(9_000, Engine.quota(w, today))
        w = Engine.setQuota(w, 5_000, today)
        assertEquals(5_000, Engine.quota(w, today))
        assertEquals(5_000, Engine.quota(Engine.tick(w, today + 1), today + 1))
        // back to following the week
        w = Engine.setQuota(w, 0, today)
        assertEquals(9_000, Engine.quota(w, today))
        // today's 9 000 walked: 15 000 by hand waits for tomorrow
        w = w.walk(today, 9_500)
        w = Engine.setQuota(w, 15_000, today)
        assertEquals(9_000, Engine.quota(w, today))
        assertEquals(15_000, Engine.quota(Engine.tick(w, today + 1), today + 1))
    }
}
