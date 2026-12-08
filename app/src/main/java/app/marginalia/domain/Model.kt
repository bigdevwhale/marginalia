package app.marginalia.domain

import kotlinx.serialization.Serializable

/**
 * The whole journey, kept as one small JSON document. Almost everything the player sees (where the runaway is,
 * which scenes are open, how many branches he has) is worked out from the steps per day by [Engine]; only what the
 * player chose (bribes, indulgences) and what was found on a given day is written down.
 */
@Serializable
data class World(
    /** The day the runaway woke on the shore of Acheron; -1 before the first page. */
    val start: Long = -1,
    val days: Map<Long, Day> = emptyMap(),
    /** The day's lesson (steps), fixed the first time the day is seen. */
    val quotas: Map<Long, Int> = emptyMap(),
    /** Gates passed with branches: stage id → day. */
    val bribes: Map<String, Long> = emptyMap(),
    val spent: Int = 0,
    val indulgences: Int = 0,
    /** Missed days an indulgence covered. */
    val covered: Set<Long> = emptySet(),
    /** Drolleries: id → the day found. */
    val found: Map<String, Long> = emptyMap(),
    /** How many scenes (counting gates and passings) the player has opened in the book. */
    val seen: Int = 0,
    /** Scenes already told of in a notification. */
    val told: Int = 0,
    /** Drolleries already told of in a notification; null until the first check, which tells of none. */
    val toldFound: Set<String>? = null,
    val counter: Counter = Counter(),
    val settings: Settings = Settings(),
) {
    fun day(d: Long): Day = days[d] ?: Day()
    fun steps(d: Long): Int = day(d).total
}

/**
 * One day's steps from both sources. The day counts the larger of the two, never their sum: a watch and the phone
 * counting the same walk would otherwise count it twice, and a phone left on the table loses nothing to the watch.
 * Steps per hour (24 numbers) are kept for the trials at dawn and at night.
 */
@Serializable
data class Day(
    val phone: Int = 0,
    val health: Int = 0,
    val ph: List<Int> = emptyList(),
    val hh: List<Int> = emptyList(),
) {
    val total: Int get() = maxOf(phone, health)
    val hours: List<Int> get() = if (health > phone) hh else ph
    fun between(from: Int, to: Int): Int = hours.withIndex().filter { it.index in from until to }.sumOf { it.value }
}

/** The phone's step counter at the last reading: it counts from the last reboot. */
@Serializable
data class Counter(val value: Long = -1, val at: Long = 0)

@Serializable
data class Settings(
    val onboarded: Boolean = false,
    /** The first lessons, before there is a week of walking to go by. */
    val firstQuota: Int = 8000,
    /** The daily lesson set by hand in the settings (#5); 0 – it follows the week before. */
    val fixedQuota: Int = 0,
    /** Health Connect is read as well as the phone, from this day; -1 = not used. */
    val healthFrom: Long = -1,
    /** Count with the screen off through a quiet notification. */
    val background: Boolean = true,
    val notify: Boolean = true,
    val roman: Boolean = false,
    /** The runaway is a woman (беглянка). */
    val female: Boolean = false,
    /** What the runaway was sent down for (a crimes.json id); "" – doesn't remember. */
    val crime: String = "",
    /** Screens whose first-visit note has been dismissed. */
    val hints: Set<String> = emptySet(),
)
