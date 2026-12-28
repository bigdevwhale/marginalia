package app.marginalia.data

import app.marginalia.domain.Hero
import android.content.Context
import android.util.Log
import app.marginalia.domain.Engine
import app.marginalia.domain.Settings
import app.marginalia.domain.Steps
import app.marginalia.domain.Story
import app.marginalia.domain.World
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.ZoneId

/**
 * The whole journey is one small JSON document, written after every change; [RoadFiles] keeps it and its copies.
 */
class Store(private val ctx: Context, private val scope: CoroutineScope) {
    private val files = RoadFiles(ctx.filesDir, JSON)
    private val found = files.load()
    /** There was a road on this phone, and none of its copies can be read. */
    val lost: Boolean = found.lost
    private var saved: World? = null
    private val lock = Mutex()
    private val _world = MutableStateFlow(found.world.also { Hero.female = it.settings.female; Hero.crime = it.settings.crime })
    val world: StateFlow<World> = _world

    val story: Story by lazy { loadStory(ctx) }

    fun now() = _world.value
    fun today(): Long = LocalDate.now().toEpochDay()

    /** Applies a change and saves it. */
    @Synchronized
    fun update(change: (World) -> World) {
        val w = change(_world.value)
        if (w == _world.value) return
        Hero.female = w.settings.female
        Hero.crime = w.settings.crime
        _world.value = w
        scope.launch { flush() }
    }

    /** Writes down the latest road, unless it is written already; waits for it to reach the disk. */
    suspend fun flush() = withContext(Dispatchers.IO) {
        lock.withLock {
            val w = _world.value
            if (w !== saved) runCatching { files.save(w); saved = w }.onFailure { Log.w("Store", "save", it) }
        }
        Unit
    }

    fun replace(w: World) = update { w }

    fun export(): String = JSON.encodeToString(World.serializer(), _world.value)

    fun import(text: String): Boolean {
        val w = parse(text) ?: return false
        replace(w); return true
    }

    // ——— actions ———

    fun tick() = update { Engine.tick(it, today()) }

    fun settings(change: (Settings) -> Settings) = update { it.copy(settings = change(it.settings)) }

    fun begin(firstQuota: Int, female: Boolean, crime: String) = update { w ->
        Engine.tick(w.copy(start = if (w.start < 0) today() else w.start, settings = w.settings.copy(onboarded = true, firstQuota = firstQuota, female = female, crime = crime)), today())
    }

    /**
     * A reading of the phone's step counter: what it gained since the last one goes to the hours it was walked in.
     * The first reading only sets the baseline – steps from before the journey don't count.
     */
    fun reading(value: Long, at: Long, bootAt: Long) = update { w ->
        val c = w.counter
        val d = Steps.delta(c.value, c.at, value, at, bootAt)
        val from = if (c.at > 0) c.at else at
        val add = Steps.spread(d, from, at, ZoneId.systemDefault()).filterKeys { w.start >= 0 && it >= w.start }
        Engine.tick(Steps.addPhone(w, add).copy(counter = app.marginalia.domain.Counter(value, at)), today())
    }

    fun health(days: Map<Long, IntArray>) = update { Engine.tick(Steps.setHealth(it, days), today()) }

    fun bribe(stageId: String): Boolean {
        var ok = false
        update { w -> Engine.bribe(w, stageId, today())?.let { ok = true; Engine.tick(it, today()) } ?: w }
        return ok
    }

    fun buyIndulgence(): Boolean {
        var ok = false
        update { w -> Engine.buyIndulgence(w, today())?.also { ok = true } ?: w }
        return ok
    }

    fun seen(n: Int) = update { if (n > it.seen) it.copy(seen = n) else it }
    fun hintSeen(id: String) = settings { if (id in it.hints) it else it.copy(hints = it.hints + id) }

    fun setQuota(n: Int) = update { Engine.setQuota(it, n, today()) }

    fun toldFound(ids: Set<String>) = update { it.copy(toldFound = ids) }

    fun told(n: Int) = update { if (n > it.told) it.copy(told = n) else it }

    /** Steps added by hand (debug and demo builds). */
    fun addSteps(n: Int, hour: Int = java.time.LocalTime.now().hour) = update { w ->
        val h = IntArray(24).also { it[hour] = n }
        Engine.tick(Steps.addPhone(w, mapOf(today() to h)), today())
    }

    companion object {
        val JSON = Json { ignoreUnknownKeys = true; encodeDefaults = false }

        /** A saved road, or null for any other file: with unknown keys ignored, every JSON would pass for an empty road. */
        fun parse(text: String): World? = runCatching { JSON.decodeFromString(World.serializer(), text) }.getOrNull()
            ?.takeIf { it.start >= 0 && it.settings.onboarded }

        fun loadStory(ctx: Context): Story = runCatching {
            val am = ctx.assets
            val files = listOf("hell1", "hell2", "purgatory", "paradise").mapNotNull { n ->
                runCatching { am.open("story/$n.json").bufferedReader().use { it.readText() } }.getOrNull()
            }
            val sins = runCatching { am.open("story/sins.json").bufferedReader().use { it.readText() } }.getOrNull()
            val crimes = runCatching { am.open("story/crimes.json").bufferedReader().use { it.readText() } }.getOrNull()
            Story.parse(files, sins, crimes)
        }.getOrDefault(Story.EMPTY)
    }
}
