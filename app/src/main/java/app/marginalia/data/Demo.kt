package app.marginalia.data

import app.marginalia.BuildConfig
import app.marginalia.domain.Day
import app.marginalia.domain.Engine
import app.marginalia.domain.Settings
import app.marginalia.domain.Story
import app.marginalia.domain.World
import java.util.Random

/**
 * A journey already under way, for demo builds and screenshots: [BuildConfig.DEMO_DAYS] days of walking
 * about 14 000 steps a day, with a lazy day now and then, one bribe and one indulgence. Today is half walked.
 */
object Demo {
    fun world(today: Long, story: Story, days: Int = BuildConfig.DEMO_DAYS): World {
        val r = Random(7)
        var w = World(start = today - days, settings = Settings(onboarded = true, firstQuota = 9000, hints = app.marginalia.ui.Hints.ALL.toSet()))
        var bribed = false
        for (d in w.start..today) {
            val h = IntArray(24)
            fun put(hours: IntRange, n: Int) {
                var rest = n
                while (rest > 0) { val k = hours.first + r.nextInt(hours.count()); val x = minOf(rest, 200 + r.nextInt(900)); h[k] += x; rest -= x }
            }
            if (d == today) put(7..12, 6200)
            else {
                val lazy = r.nextInt(9) == 0
                val total = if (lazy) 2500 + r.nextInt(2500) else 9000 + r.nextInt(11000)
                val morning = total * (15 + r.nextInt(15)) / 100
                val evening = total * (20 + r.nextInt(20)) / 100
                put(if (r.nextInt(5) == 0) 5..6 else 7..8, morning)
                put(if (r.nextInt(8) == 0) 21..23 else 18..20, evening)
                put(10..17, total - morning - evening)
            }
            w = w.copy(days = w.days + (d to Day(phone = h.sum(), ph = h.toList())))
            w = Engine.tick(w, d)
            val p = Engine.progress(w, d)
            if (!bribed && p.atGate && d > w.start + 20) Engine.bribe(w, p.current!!.id, d)?.let { w = Engine.tick(it, d); bribed = true }
            if (d == w.start + 30) Engine.buyIndulgence(w, d)?.let { w = it }
        }
        val pages = story.pages(Engine.progress(w, today), w.start).size
        return w.copy(seen = maxOf(0, pages - 2), told = pages)
    }
}
