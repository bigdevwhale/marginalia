package app.marginalia.domain

import java.time.LocalDate

data class Pass(val day: Long, val bribed: Boolean)

/** Where the runaway is, worked out from the steps (see [Engine.progress]). */
data class Progress(
    /** The current stage; == STAGES.size once the road is done. */
    val stage: Int,
    /** Steps into the current stage. */
    val pos: Int,
    /** Steps walked while waiting at a guardian: they carry on once he lets the runaway through. */
    val bank: Int,
    /** Steps along the whole road. */
    val walked: Int,
    val arrived: Map<Int, Long>,
    val passed: Map<Int, Pass>,
    val finished: Long?,
) {
    val done: Boolean get() = stage >= Path.STAGES.size
    val current: Stage? get() = Path.STAGES.getOrNull(stage)
    /** At a guardian who hasn't let him through yet. */
    val atGate: Boolean get() = current?.let { pos >= it.length && it.hasGate && stage !in passed } ?: false
    val left: Int get() = current?.let { it.length - pos } ?: 0
    val part: Part get() = current?.part ?: Part.HEAVEN
}

/** The rules of the road. Pure functions of [World] and the day, so they are easy to test and to replay. */
object Engine {
    const val MIN_QUOTA = 3_000
    const val MAX_QUOTA = 25_000
    const val INDULGENCE = 5
    const val MAX_INDULGENCES = 2

    fun quota(w: World, d: Long): Int = w.quotas[d] ?: newQuota(w, d)

    /**
     * The lesson for day [d]: nine tenths of the median of the week before, in round hundreds of steps,
     * so it follows the person – walking more raises it, a slow week lowers it. Days with almost no steps
     * (the phone left at home) don't count; until three walked days there is the first lesson from the welcome.
     * A lesson set by hand in the settings stands instead.
     */
    fun newQuota(w: World, d: Long): Int {
        if (w.settings.fixedQuota > 0) return w.settings.fixedQuota
        val week = ((d - 7) until d).map { w.steps(it) }.filter { it >= 500 }.sorted()
        if (week.size < 3) return w.settings.firstQuota
        val median = if (week.size % 2 == 1) week[week.size / 2] else (week[week.size / 2 - 1] + week[week.size / 2]) / 2
        return ((median * 0.9 / 500).toInt() * 500).coerceIn(MIN_QUOTA, MAX_QUOTA)
    }

    fun met(w: World, d: Long) = w.steps(d) >= quota(w, d)

    /**
     * The lesson set by hand ([n] steps, or 0 to follow the week): from today on, except that a lesson already done
     * today is never taken back by a bigger one.
     */
    fun setQuota(w: World, n: Int, today: Long): World {
        val v = w.copy(settings = w.settings.copy(fixedQuota = n))
        if (v.start < 0) return v
        val now = newQuota(v.copy(quotas = v.quotas - today), today)
        val keep = met(w, today) && now > quota(w, today)
        return if (keep) v else tick(v.copy(quotas = v.quotas + (today to now)), today)
    }
    fun leaf(w: World, d: Long) = w.steps(d) >= 2 * quota(w, d)

    /** Branches earned: one for each lesson done, one more for a double one (a branch with a leaf). */
    fun earned(w: World, today: Long): Int {
        if (w.start < 0) return 0
        var n = 0
        for (d in w.start..today) { if (met(w, d)) n++; if (leaf(w, d)) n++ }
        return n
    }

    fun purse(w: World, today: Long) = earned(w, today) - w.spent

    /** Days in a row with the lesson done (or forgiven by an indulgence); today counts once it is done. */
    fun streak(w: World, today: Long): Int {
        if (w.start < 0) return 0
        var d = if (met(w, today)) today else today - 1
        var n = 0
        while (d >= w.start && (met(w, d) || d in w.covered)) { if (met(w, d)) n++; d-- }
        return n
    }

    // ——— the road ———

    fun progress(w: World, today: Long): Progress {
        var stage = 0
        var pos = 0
        var bank = 0
        var walked = 0
        val arrived = mutableMapOf<Int, Long>()
        val passed = mutableMapOf<Int, Pass>()
        var finished: Long? = null
        if (w.start < 0) return Progress(0, 0, 0, 0, arrived, passed, null)
        val stages = Path.STAGES
        for (d in w.start..today) {
            var left = w.steps(d)
            while (stage < stages.size) {
                val s = stages[stage]
                if (pos >= s.length) {
                    if (!s.hasGate) {
                        passed[stage] = Pass(d, false); stage++; pos = 0; continue
                    }
                    val bribe = w.bribes[s.id]?.takeIf { it <= d }
                    val from = arrived.getOrPut(stage) { d }
                    if (bribe != null || trialMet(w, s.trial, from, d)) {
                        passed[stage] = Pass(d, bribe != null)
                        stage++; pos = 0; left += bank; bank = 0
                        continue
                    }
                    bank += left; left = 0
                    break
                }
                if (left <= 0) break
                val take = minOf(s.length - pos, left)
                pos += take; left -= take; walked += take
            }
            if (stage >= stages.size && finished == null) finished = d
        }
        return Progress(stage, pos, bank, walked, arrived, passed, finished)
    }

    /** Whether a trial is met by the days from the arrival at the guardian [from] to [to]. */
    fun trialMet(w: World, t: Trial, from: Long, to: Long): Boolean = when (t) {
        is Trial.Day -> (from..to).any { w.steps(it) >= Path.steps(quota(w, it), t.k) }
        // a run or a week ending at the guardian may have begun on the way there
        is Trial.Streak -> (from..to).any { end -> (0 until t.n).all { w.steps(end - it) >= Path.steps(quota(w, end - it), t.k) && end - it >= w.start } }
        Trial.Week -> (from..to).any { end -> (0 until 7).all { end - it >= w.start } && (0 until 7).sumOf { w.steps(end - it) } >= (0 until 7).sumOf { quota(w, end - it) } }
        is Trial.Dawn -> (from..to).any { w.day(it).between(0, 7) >= t.steps }
        is Trial.Dusk -> (from..to).any { w.day(it).between(21, 24) >= t.steps }
        Trial.None -> true
    }

    /** How far today has come towards the trial: (done, of) in the trial's own units. */
    fun trialState(w: World, t: Trial, today: Long): Pair<Int, Int> = when (t) {
        is Trial.Day -> w.steps(today) to Path.steps(quota(w, today), t.k)
        is Trial.Streak -> {
            var n = 0
            var d = today
            if (w.steps(d) < Path.steps(quota(w, d), t.k)) d--
            while (d >= w.start && w.steps(d) >= Path.steps(quota(w, d), t.k) && n < t.n) { n++; d-- }
            n to t.n
        }
        Trial.Week -> (0 until 7).sumOf { w.steps(today - it).takeIf { _ -> today - it >= w.start } ?: 0 } to (0 until 7).sumOf { quota(w, today - it) }
        is Trial.Dawn -> w.day(today).between(0, 7) to t.steps
        is Trial.Dusk -> w.day(today).between(21, 24) to t.steps
        Trial.None -> 0 to 0
    }

    // ——— the days ———

    /**
     * Runs once on every open and every quarter of an hour: fixes the lessons of the days gone by and today,
     * lets an indulgence forgive a missed day in a good run, and marks the drolleries found.
     */
    fun tick(w0: World, today: Long): World {
        if (w0.start < 0) return w0
        var w = w0
        val quotas = w.quotas.toMutableMap()
        for (d in maxOf(w.start, today - 60)..today) if (d !in quotas) { quotas[d] = newQuota(w.copy(quotas = quotas), d) }
        w = w.copy(quotas = quotas)
        // an indulgence forgives a missed day, if there was a run worth keeping and forgiving it saves the run that
        // goes on today: an old miss with another gap after it saves nothing, so one kept in reserve isn't spent on it (#6)
        var ind = w.indulgences
        val covered = w.covered.toMutableSet()
        fun ok(d: Long) = met(w, d) || d in covered
        for (d in maxOf(w.start + 1, today - 7) until today) {
            if (ind > 0 && !met(w, d) && d !in covered && ok(d - 1) && (d + 1 until today).all { ok(it) } && streak(w.copy(covered = covered), d - 1) >= 2) { covered += d; ind-- }
        }
        w = w.copy(indulgences = ind, covered = covered)
        val p = progress(w, today)
        val found = w.found.toMutableMap()
        for (dr in Drolleries.ALL) if (dr.id !in found && runCatching { dr.got(w, p, today) }.getOrDefault(false)) found[dr.id] = today
        return w.copy(found = found)
    }

    fun bribe(w: World, stageId: String, today: Long): World? {
        val p = progress(w, today)
        val s = p.current ?: return null
        if (s.id != stageId || !p.atGate || s.bribe <= 0 || purse(w, today) < s.bribe) return null
        return w.copy(bribes = w.bribes + (s.id to today), spent = w.spent + s.bribe)
    }

    fun buyIndulgence(w: World, today: Long): World? {
        if (w.indulgences >= MAX_INDULGENCES || purse(w, today) < INDULGENCE) return null
        return w.copy(indulgences = w.indulgences + 1, spent = w.spent + INDULGENCE)
    }

    /** Hell's circles left behind: how good the wanted poster has got (0–3). */
    fun posterLevel(p: Progress): Int {
        val circles = p.passed.keys.count { it <= 10 }
        return when {
            circles >= 9 -> 3
            circles >= 6 -> 2
            circles >= 3 -> 1
            else -> 0
        }
    }

    /** The P on his forehead: carved at the gate (a2), one erased on each terrace. */
    fun pLeft(p: Progress): Int {
        if (!p.passed.containsKey(Path.index("a2"))) return -1
        return 7 - (1..7).count { p.passed.containsKey(Path.index("p$it")) }
    }

    fun moon(day: Long): Double {
        val ref = LocalDate.of(2000, 1, 6).toEpochDay() + 0.76
        val x = ((day + 0.5 - ref) / 29.530588853) % 1.0
        return if (x < 0) x + 1 else x
    }

    fun fullMoon(day: Long) = kotlin.math.abs(moon(day) - 0.5) < 0.034
    fun newMoon(day: Long) = moon(day).let { it < 0.034 || it > 0.966 }
}
