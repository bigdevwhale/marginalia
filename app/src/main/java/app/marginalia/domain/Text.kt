package app.marginalia.domain

import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** The app speaks Russian or English; set from the app's locale on start. */
object Lang {
    @Volatile var ru = true
}

/** Who runs: a man or a woman; set from the settings whenever the world changes. */
object Hero {
    @Volatile var female = false
    /** The id of what the runaway was sent down for; "" – doesn't remember. */
    @Volatile var crime = ""
}

/**
 * Words for the current language, with the hero's gender marks resolved: `{прошёл|прошла}`, `{his|her}`.
 * A mark is braces with exactly one bar; other braces (`{sin}`) stay as they are.
 */
fun tr(ru: String, en: String) = g(if (Lang.ru) ru else en)

private val MARK = Regex("""\{([^{}|]*)\|([^{}|]*)\}""")

fun g(s: String): String = if (s.indexOf('|') < 0) s else MARK.replace(s) { m -> m.groupValues[if (Hero.female) 2 else 1] }

/** The hero's pictures: hero_N / heroine_N, wanted_N / wantedf_N. */
fun heroPic(n: Int) = if (Hero.female) "heroine_$n" else "hero_$n"
fun wantedPic(n: Int) = if (Hero.female) "wantedf_$n" else "wanted_$n"

/** Russian plural: 1 ветка, 2 ветки, 5 веток. */
fun plural(n: Int, one: String, few: String, many: String): String {
    val a = kotlin.math.abs(n) % 100
    val b = a % 10
    return when {
        a in 11..14 -> many
        b == 1 -> one
        b in 2..4 -> few
        else -> many
    }
}

fun branches(n: Int) = if (Lang.ru) "$n " + plural(n, "ветка", "ветки", "веток") else "$n " + (if (n == 1) "branch" else "branches")
fun stepsWord(n: Int) = if (Lang.ru) plural(n, "шаг", "шага", "шагов") else if (n == 1) "step" else "steps"
fun daysWord(n: Int) = if (Lang.ru) plural(n, "день", "дня", "дней") else if (n == 1) "day" else "days"

/** 12 345 → «12 345» with a thin space, as in print. */
fun num(n: Int): String {
    val s = kotlin.math.abs(n).toString().reversed().chunked(3).joinToString(" ").reversed()
    return if (n < 0) "−$s" else s
}

/** «2 декабря» / "2 December". */
fun date(day: Long): String {
    val d = LocalDate.ofEpochDay(day)
    return if (Lang.ru) "${d.dayOfMonth} " + RU_MONTHS[d.monthValue - 1]
    else "${d.dayOfMonth} " + d.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
}

fun weekday(day: Long): String = LocalDate.ofEpochDay(day).dayOfWeek.getDisplayName(TextStyle.FULL, if (Lang.ru) Locale.forLanguageTag("ru") else Locale.ENGLISH)

private val RU_MONTHS = listOf("января", "февраля", "марта", "апреля", "мая", "июня", "июля", "августа", "сентября", "октября", "ноября", "декабря")

/** Roman numerals for circles and terraces. */
fun roman(n: Int): String {
    val v = listOf(10 to "X", 9 to "IX", 5 to "V", 4 to "IV", 1 to "I")
    var k = n
    val sb = StringBuilder()
    for ((a, s) in v) while (k >= a) { sb.append(s); k -= a }
    return sb.toString()
}
