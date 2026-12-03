package app.marginalia.domain

/**
 * The chronicle: one line a day in the manner of an old annal, newest first.
 * «Декабря 2 дня, «Стикс». Беглец прошёл 8 412 шагов и получил ветку.»
 */
object Chronicle {
    fun lines(w: World, p: Progress, today: Long): List<String> {
        if (w.start < 0) return emptyList()
        return (today downTo maxOf(w.start, today - 60)).map { d ->
            val stage = Engine.progress(w, d).stage.coerceAtMost(Path.STAGES.lastIndex)
            line(w, p, d, today, stage)
        }
    }

    private fun line(w: World, p: Progress, d: Long, today: Long, stage: Int): String {
        val s = Path.STAGES[stage]
        val steps = w.steps(d)
        val met = Engine.met(w, d)
        val leaf = Engine.leaf(w, d)
        val passed = p.passed.entries.firstOrNull { it.value.day == d && Path.STAGES[it.key].hasGate }
        return g(if (Lang.ru) {
            val (n, m) = date(d).split(' ')
            buildString {
                append("${m.replaceFirstChar { it.uppercase() }} $n дня, «${s.ru}». {Беглец|Беглянка} ")
                append(if (steps == 0) "{отдыхал|отдыхала}" else "{прошёл|прошла} ${num(steps)} ${stepsWord(steps)}")
                append(
                    when {
                        d == today && !met -> ", день ещё идёт."
                        leaf -> " и {получил|получила} ветку с листочком."
                        met -> " и {получил|получила} ветку."
                        d in w.covered -> "; день прощён индульгенцией."
                        steps == 0 -> "."
                        else -> ", но урок не {выполнил|выполнила}."
                    },
                )
                if (passed != null) append(if (passed.value.bribed) " Страж взял взятку ветками." else " Страж {пропустил его|пропустил её}.")
            }
        } else buildString {
            append("${date(d)}, “${s.en}”. The runaway ")
            append(if (steps == 0) "rested" else "walked ${num(steps)} ${stepsWord(steps)}")
            append(
                when {
                    d == today && !met -> "; the day goes on."
                    leaf -> " and earned a branch in leaf."
                    met -> " and earned a branch."
                    d in w.covered -> "; the day forgiven by an indulgence."
                    steps == 0 -> "."
                    else -> ", but the lesson wasn't done."
                },
            )
            if (passed != null) append(if (passed.value.bribed) " The guardian took branches." else " The guardian let {him|her} by.")
        })
    }
}
