package app.marginalia.domain

/** The four parts of the road. */
enum class Part { HELL, ANTE, PURGATORY, HEAVEN }

/**
 * What a guardian asks before letting the runaway on. Counted only from the day he reached the guardian.
 * [k] is a share of the day's lesson, so a slow walker is asked as much effort as a fast one.
 */
sealed interface Trial {
    /** One day of [k] lessons. */
    data class Day(val k: Float) : Trial
    /** [n] days in a row, each of [k] lessons. */
    data class Streak(val n: Int, val k: Float = 1f) : Trial
    /** Seven days in a row that together hold seven lessons. */
    data object Week : Trial
    /** [steps] before seven in the morning. */
    data class Dawn(val steps: Int) : Trial
    /** [steps] after nine at night. */
    data class Dusk(val steps: Int) : Trial
    data object None : Trial
}

data class Stage(
    val id: String,
    val part: Part,
    val length: Int,
    val ru: String,
    val en: String,
    val guardianRu: String = "",
    val guardianEn: String = "",
    val trial: Trial = Trial.None,
    /** Branches a guardian takes instead; 0 = can't be bribed. */
    val bribe: Int = 0,
    /** Picture on the guardians' sheets: g_<n>; -1 none. */
    val guardianPic: Int = -1,
) {
    val name: String get() = tr(ru, en)
    val guardian: String get() = tr(guardianRu, guardianEn)
    val hasGate: Boolean get() = trial != Trial.None
}

object Path {
    val STAGES = listOf(
        Stage("h0", Part.HELL, 45_000, "Преддверие и Ахерон", "The Vestibule and Acheron", "Харон", "Charon", Trial.Day(1f), 2, 0),
        Stage("h1", Part.HELL, 60_000, "Лимб", "Limbo", "Минос", "Minos", Trial.Streak(2), 3, 1),
        Stage("h2", Part.HELL, 75_000, "Вихрь", "The Whirlwind", "Бес с мехами", "The Bellows Demon", Trial.Day(1.3f), 3, 2),
        Stage("h3", Part.HELL, 80_000, "Дождь и грязь", "Rain and Mud", "Цербер", "Cerberus", Trial.Streak(3), 4, 3),
        Stage("h4", Part.HELL, 85_000, "Мешки", "The Sacks", "Плутос", "Plutus", Trial.Week, 4, 4),
        Stage("h5", Part.HELL, 100_000, "Стикс", "The Styx", "Флегий", "Phlegyas", Trial.Dawn(1500), 5, 5),
        Stage("h6", Part.HELL, 90_000, "Город Дит", "The City of Dis", "Фурии", "The Furies", Trial.Day(1.5f), 5, 6),
        Stage("h7", Part.HELL, 120_000, "Кипящая река", "The Boiling River", "Кентавр Несс", "Nessus the Centaur", Trial.Streak(3, 1.2f), 6, 7),
        Stage("h8", Part.HELL, 130_000, "Злые щели", "The Malebolge", "Злохвосты", "The Malebranche", Trial.Dusk(2000), 7, 8),
        Stage("h9", Part.HELL, 100_000, "Коцит", "Cocytus", "Великан Антей", "Antaeus the Giant", Trial.Day(2f), 8, 9),
        Stage("h10", Part.HELL, 70_000, "Люцифер", "Lucifer", "Спуск", "The Descent", Trial.Streak(5), 10, 15),
        Stage("a1", Part.ANTE, 57_000, "Берег Чистилища", "The Shore of Purgatory", "Катон", "Cato", Trial.Dawn(1000), 0, 12),
        Stage("a2", Part.ANTE, 80_000, "Подножие горы", "The Foot of the Mountain", "Ангел у врат", "The Angel at the Gate", Trial.Day(1.2f), 0, 13),
        Stage("p1", Part.PURGATORY, 85_000, "Уступ гордыни", "The Terrace of Pride", "Ангел уступа", "The Angel of the Terrace", Trial.Day(1.3f), 0, 14),
        Stage("p2", Part.PURGATORY, 85_000, "Уступ зависти", "The Terrace of Envy", "Ангел уступа", "The Angel of the Terrace", Trial.Streak(3), 0, 14),
        Stage("p3", Part.PURGATORY, 85_000, "Уступ гнева", "The Terrace of Wrath", "Ангел уступа", "The Angel of the Terrace", Trial.Dusk(1500), 0, 14),
        Stage("p4", Part.PURGATORY, 85_000, "Уступ уныния", "The Terrace of Sloth", "Ангел уступа", "The Angel of the Terrace", Trial.Day(1.5f), 0, 14),
        Stage("p5", Part.PURGATORY, 85_000, "Уступ скупости", "The Terrace of Avarice", "Ангел уступа", "The Angel of the Terrace", Trial.Week, 0, 14),
        Stage("p6", Part.PURGATORY, 85_000, "Уступ чревоугодия", "The Terrace of Gluttony", "Ангел уступа", "The Angel of the Terrace", Trial.Dawn(1500), 0, 14),
        Stage("p7", Part.PURGATORY, 85_000, "Уступ огня", "The Terrace of Fire", "Ангел уступа", "The Angel of the Terrace", Trial.Streak(4), 0, 14),
        Stage("p8", Part.PURGATORY, 88_000, "Земной рай", "The Earthly Paradise"),
        Stage("s1", Part.HEAVEN, 80_000, "Небо Луны", "The Heaven of the Moon"),
        Stage("s2", Part.HEAVEN, 85_000, "Небо Меркурия", "The Heaven of Mercury"),
        Stage("s3", Part.HEAVEN, 90_000, "Небо Венеры", "The Heaven of Venus"),
        Stage("s4", Part.HEAVEN, 95_000, "Небо Солнца", "The Heaven of the Sun"),
        Stage("s5", Part.HEAVEN, 95_000, "Небо Марса", "The Heaven of Mars"),
        Stage("s6", Part.HEAVEN, 95_000, "Небо Юпитера", "The Heaven of Jupiter"),
        Stage("s7", Part.HEAVEN, 100_000, "Небо Сатурна", "The Heaven of Saturn"),
        Stage("s8", Part.HEAVEN, 100_000, "Неподвижные звёзды", "The Fixed Stars"),
        Stage("s9", Part.HEAVEN, 105_000, "Перводвигатель", "The Primum Mobile"),
        Stage("s10", Part.HEAVEN, 110_000, "Эмпирей", "The Empyrean"),
    )

    val TOTAL = STAGES.sumOf { it.length }

    /** Where each stage begins on the whole road. */
    val OFFSET: List<Int> = STAGES.runningFold(0) { a, s -> a + s.length }

    fun stage(id: String) = STAGES.first { it.id == id }
    fun index(id: String) = STAGES.indexOfFirst { it.id == id }

    fun partName(p: Part) = when (p) {
        Part.HELL -> tr("Ад", "Hell")
        Part.ANTE -> tr("Предчистилище", "Ante-Purgatory")
        Part.PURGATORY -> tr("Чистилище", "Purgatory")
        Part.HEAVEN -> tr("Рай", "Paradise")
    }

    /** «Круг V», «Уступ II», «Сфера III» – the number on the stage's ribbon. */
    fun ordinal(i: Int): String {
        val s = STAGES[i]
        return when (s.part) {
            Part.HELL -> if (i == 0) tr("Преддверие", "Vestibule") else if (i == 10) tr("Дно", "The Bottom") else tr("Круг ", "Circle ") + roman(i)
            Part.ANTE -> tr("Берег", "Shore")
            Part.PURGATORY -> if (s.id == "p8") tr("Вершина", "Summit") else tr("Уступ ", "Terrace ") + roman(s.id.drop(1).toInt())
            Part.HEAVEN -> tr("Сфера ", "Sphere ") + roman(s.id.drop(1).toInt())
        }
    }

    /** What the trial asks, in words, for the gate page. */
    fun trialText(t: Trial, quota: Int): String = when (t) {
        is Trial.Day -> if (t.k == 1f) tr("Один раз выполнить урок.", "One day with the lesson done.")
        else tr("Пройти за день ${num(steps(quota, t.k))} шагов (урок ×${k(t.k)}).", "One day of ${num(steps(quota, t.k))} steps (lesson ×${k(t.k)}).")
        is Trial.Streak -> if (t.k == 1f) tr("Выполнять урок ${t.n} ${daysWord(t.n)} подряд.", "${t.n} days in a row with the lesson done.")
        else tr("Выполнять урок ×${k(t.k)} ${t.n} ${daysWord(t.n)} подряд.", "${t.n} days in a row of the lesson ×${k(t.k)}.")
        Trial.Week -> tr("За семь дней подряд набрать семь уроков в сумме.", "Seven lessons in seven days in a row, all told.")
        is Trial.Dawn -> tr("До семи утра пройти ${num(t.steps)} шагов.", "Walk ${num(t.steps)} steps before seven in the morning.")
        is Trial.Dusk -> tr("После девяти вечера пройти ${num(t.steps)} шагов.", "Walk ${num(t.steps)} steps after nine at night.")
        Trial.None -> ""
    }

    /** How far to the next thing on the road, in words: the guardian, the next heaven, or the end. */
    fun leftText(p: Progress): String {
        val s = p.current ?: return ""
        val n = num(p.left)
        return when {
            p.atGate -> tr("ждёт у стража", "waiting at the guardian")
            s.hasGate -> tr("$n ${stepsWord(p.left)} до стража", "$n steps to the guardian")
            s.id == "s10" -> tr("$n ${stepsWord(p.left)} до конца пути", "$n steps to the end of the road")
            s.id == "p8" -> tr("$n ${stepsWord(p.left)} до первого неба", "$n steps to the first heaven")
            else -> tr("$n ${stepsWord(p.left)} до следующего неба", "$n steps to the next heaven")
        }
    }

    fun steps(quota: Int, k: Float) = (quota * k / 100).toInt() * 100

    private fun k(f: Float) = if (f == f.toInt().toFloat()) f.toInt().toString() else f.toString().replace('.', if (Lang.ru) ',' else '.')
}
