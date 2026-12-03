package app.marginalia.domain

import java.time.DayOfWeek
import java.time.LocalDate

/**
 * The odd little creatures of the manuscript margins. The first 31 sit at the end of each stage of the road;
 * the rest come out for a kind of walk. Their pictures are dr_<n> in the order of this list.
 */
class Drollery(
    val n: Int,
    val ru: String,
    val en: String,
    val hintRu: String,
    val hintEn: String,
    val got: (World, Progress, Long) -> Boolean,
) {
    val id: String get() = "d$n"
    val pic: String get() = "dr_$n"
    val name: String get() = tr(ru, en)
    val hint: String get() = tr(hintRu, hintEn)
    val story: Boolean get() = n < Path.STAGES.size
}

object Drolleries {
    private val STORY = listOf(
        "Лягушка-перевозчица" to "The Ferry Frog",
        "Сова-книжница" to "The Bookish Owl",
        "Заяц ловит шапку" to "Hare After a Hat",
        "Трёхглавый щенок" to "The Three-Headed Pup",
        "Улитка с мешком" to "Snail with a Sack",
        "Цапля в лодке" to "Heron in a Boat",
        "Саламандра у лампы" to "Salamander by the Lamp",
        "Заяц-кентавр" to "The Hare Centaur",
        "Обезьяна-писарь" to "The Monkey Clerk",
        "Рыба на коньках" to "Fish on Skates",
        "Летучая мышь с книгой" to "Bat with a Book",
        "Журавль умывается" to "The Crane Washing",
        "Рыцарь и улитка" to "The Knight and the Snail",
        "Гордый осёл" to "The Proud Donkey",
        "Кошка с лютней" to "Cat with a Lute",
        "Лис с кадилом" to "Fox with a Censer",
        "Бегущий кролик" to "The Running Rabbit",
        "Дракончик на монете" to "Dragon on a Coin",
        "Свинья и яблоко" to "The Pig and the Apple",
        "Птичка в огне" to "Bird in the Fire",
        "Единорог у ручья" to "Unicorn at the Stream",
        "Лунный заяц" to "The Moon Hare",
        "Павлин-гонец" to "The Peacock Courier",
        "Медведь с арфой" to "Bear with a Harp",
        "Солнечный лев" to "The Sun Lion",
        "Кролик-рыцарь" to "The Rabbit Knight",
        "Орёл с весами" to "Eagle with Scales",
        "Монах на лестнице" to "Monk on a Ladder",
        "Ёж со звездой" to "Hedgehog with a Star",
        "Крылатый львёнок" to "The Winged Cub",
        "Птица на розе" to "Bird on the Rose",
    )

    private fun d(n: Int, ru: String, en: String, hr: String, he: String, got: (World, Progress, Long) -> Boolean) = Drollery(n, ru, en, hr, he, got)

    private fun days(w: World, today: Long) = if (w.start < 0) LongRange.EMPTY else w.start..today
    private fun anyDay(w: World, today: Long, f: (Long) -> Boolean) = days(w, today).any(f)
    private fun leafDays(w: World, today: Long) = days(w, today).count { Engine.leaf(w, it) }

    /** Lessons done on [n] days in a row at some point. */
    private fun run(w: World, today: Long, n: Int): Boolean {
        var k = 0
        for (d in days(w, today)) { k = if (Engine.met(w, d)) k + 1 else 0; if (k >= n) return true }
        return false
    }

    val ALL: List<Drollery> = STORY.mapIndexed { i, (ru, en) ->
        val s = Path.STAGES[i]
        Drollery(i, ru, en, "На полях главы «${s.ru}».", "In the margins of the chapter “${s.en}”.") { _, p, _ -> p.passed.containsKey(i) }
    } + listOf(
        d(31, "Задом на козе", "Backwards on a Goat", "15 000 шагов за день.", "A day of 15,000 steps.") { w, _, t -> anyDay(w, t) { w.steps(it) >= 15_000 } },
        d(32, "Заяц с топором", "Hare with an Axe", "20 000 шагов за день.", "A day of 20,000 steps.") { w, _, t -> anyDay(w, t) { w.steps(it) >= 20_000 } },
        d(33, "Улитка-замок", "The Castle Snail", "25 000 шагов за день.", "A day of 25,000 steps.") { w, _, t -> anyDay(w, t) { w.steps(it) >= 25_000 } },
        d(34, "Пёс-епископ", "The Bishop Dog", "30 000 шагов за день.", "A day of 30,000 steps.") { w, _, t -> anyDay(w, t) { w.steps(it) >= 30_000 } },
        d(35, "Лис-проповедник", "The Preaching Fox", "Три урока подряд.", "Three lessons in a row.") { w, _, t -> run(w, t, 3) },
        d(36, "Кошка с крысой", "Cat with a Rat", "Семь уроков подряд.", "A week of lessons in a row.") { w, _, t -> run(w, t, 7) },
        d(37, "Обезьяна с волынкой", "Monkey with Bagpipes", "Четырнадцать уроков подряд.", "Two weeks of lessons in a row.") { w, _, t -> run(w, t, 14) },
        d(38, "Улитка на коне", "Snail on Horseback", "Тридцать уроков подряд.", "Thirty lessons in a row.") { w, _, t -> run(w, t, 30) },
        d(39, "Петух с трубой", "Rooster with a Trumpet", "2 000 шагов до шести утра.", "2,000 steps before six in the morning.") { w, _, t -> anyDay(w, t) { w.day(it).between(0, 6) >= 2000 } },
        d(40, "Сова с фонарём", "Owl with a Lantern", "1 000 шагов после одиннадцати вечера.", "1,000 steps after eleven at night.") { w, _, t -> anyDay(w, t) { w.day(it).between(23, 24) >= 1000 } },
        d(41, "Волк в капюшоне", "The Hooded Wolf", "Урок в полнолуние.", "A lesson done at full moon.") { w, _, t -> anyDay(w, t) { Engine.fullMoon(it) && Engine.met(w, it) } },
        d(42, "Ёж со свечой", "Hedgehog with a Candle", "Урок в новолуние.", "A lesson done at new moon.") { w, _, t -> anyDay(w, t) { Engine.newMoon(it) && Engine.met(w, it) } },
        d(43, "Осёл в очках", "Donkey in Spectacles", "Урок в четыре понедельника.", "Four Mondays with the lesson done.") { w, _, t -> days(w, t).count { LocalDate.ofEpochDay(it).dayOfWeek == DayOfWeek.MONDAY && Engine.met(w, it) } >= 4 },
        d(44, "Чёрный кот под лестницей", "Black Cat under a Ladder", "Урок в пятницу, тринадцатое.", "A lesson on Friday the 13th.") { w, _, t -> anyDay(w, t) { val x = LocalDate.ofEpochDay(it); x.dayOfMonth == 13 && x.dayOfWeek == DayOfWeek.FRIDAY && Engine.met(w, it) } },
        d(45, "Медведь с бубном", "Bear with a Tambourine", "Урок и в субботу, и в воскресенье.", "Both weekend days with the lesson done.") { w, _, t -> anyDay(w, t) { LocalDate.ofEpochDay(it).dayOfWeek == DayOfWeek.SUNDAY && it - 1 >= w.start && Engine.met(w, it) && Engine.met(w, it - 1) } },
        d(46, "Вепрь с венком", "Boar with a Wreath", "5 000 шагов первого января.", "5,000 steps on the first of January.") { w, _, t -> anyDay(w, t) { val x = LocalDate.ofEpochDay(it); x.dayOfYear == 1 && w.steps(it) >= 5000 } },
        d(47, "Олень с листьями", "Stag in Leaf", "Первая ветка с листочком (двойной урок).", "The first branch in leaf (a double lesson).") { w, _, t -> leafDays(w, t) >= 1 },
        d(48, "Человек с деревцем", "Man with a Sapling", "Десять веток с листочком.", "Ten branches in leaf.") { w, _, t -> leafDays(w, t) >= 10 },
        d(49, "Улитка-паломница", "The Pilgrim Snail", "100 000 шагов по дороге.", "100,000 steps along the road.") { _, p, _ -> p.walked + p.bank >= 100_000 },
        d(50, "Пёс-паломник", "The Pilgrim Dog", "500 000 шагов по дороге.", "500,000 steps along the road.") { _, p, _ -> p.walked + p.bank >= 500_000 },
        d(51, "Цапля в сапогах", "Heron in Boots", "Миллион шагов по дороге.", "A million steps along the road.") { _, p, _ -> p.walked + p.bank >= 1_000_000 },
        d(52, "Черепаха с колокольней", "Turtle with a Belfry", "Два миллиона шагов по дороге.", "Two million steps.") { _, p, _ -> p.walked + p.bank >= 2_000_000 },
        d(53, "Свинья с грамотой", "Pig with a Charter", "Купить индульгенцию.", "Buy an indulgence.") { w, _, _ -> w.indulgences > 0 || w.covered.isNotEmpty() },
        d(54, "Ворона и лягушка", "The Crow and the Frog", "Дать стражу взятку.", "Bribe a guardian.") { w, _, _ -> w.bribes.isNotEmpty() },
        d(55, "Лев с веткой", "Lion with a Branch", "Честно пройти пятерых стражей ада.", "Pass five guardians of hell honestly.") { _, p, _ -> p.passed.count { (i, x) -> i <= 10 && !x.bribed } >= 5 },
        d(56, "Грифон с узелком", "Griffin with a Bundle", "Три двойных урока подряд.", "Three double lessons in a row.") { w, _, t -> anyDay(w, t) { it - 2 >= w.start && (0..2).all { k -> Engine.leaf(w, it - k) } } },
        d(57, "Коза идёт домой", "The Goat Comes Home", "Вернуться к урокам после трёх пропущенных дней.", "Come back to the lessons after three missed days.") { w, _, t -> anyDay(w, t) { it - 3 > w.start && Engine.met(w, it) && (1..3).all { k -> !Engine.met(w, it - k) } } },
        d(58, "Бесёнок считает", "The Imp Counting", "Закончить день на 6 66x шагах.", "End a day on 6,66x steps.") { w, _, t -> anyDay(w, t) { it < t && w.steps(it) in 6660..6669 } },
        d(59, "Семь птиц", "Seven Birds", "Урок в каждый день недели.", "A lesson on each of the seven weekdays.") { w, _, t -> days(w, t).filter { Engine.met(w, it) }.map { LocalDate.ofEpochDay(it).dayOfWeek }.toSet().size == 7 },
    )

    fun of(id: String) = ALL.first { it.id == id }
}
