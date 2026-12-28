package app.marginalia.data

import app.marginalia.domain.World
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream

/**
 * The journey on disk (#9). Every write goes to a side file, is pushed down to the disk and only then takes the
 * place of the old one, so a phone that dies halfway leaves either the old road or the new one, never an empty file.
 * Besides road.json there are road.bak, up to [BAK_AGE] older, and one copy for each of the last [DAYS] days: each
 * is written on its own from a good road, never copied from a file that may have gone bad.
 */
class RoadFiles(private val dir: File, private val json: Json, private val clock: () -> Long = System::currentTimeMillis) {
    private val main = File(dir, "road.json")
    private val tmp = File(dir, "road.json.tmp")
    private val bak = File(dir, "road.bak")
    /** A road that couldn't be read, put aside instead of being written over. */
    private val broken = File(dir, "road-broken.json")

    /** What was found on the disk; [lost] when there was a road and none of its copies can be read. */
    class Found(val world: World, val lost: Boolean)

    fun load(): Found {
        val all = listOf(main, tmp, bak) + days().asReversed() + broken
        val there = all.filter { it.exists() }
        var plain: World? = null
        for (f in there) {
            val w = read(f) ?: continue
            if (w.start >= 0) { putAside(); return Found(w, false) }
            if (plain == null) plain = w
        }
        putAside()
        return Found(plain ?: World(), plain == null && there.isNotEmpty())
    }

    /** Throws if the disk won't take it; the files there before stay as they were. */
    fun save(w: World) {
        val text = json.encodeToString(World.serializer(), w)
        write(main, text)
        if (w.start < 0) return
        val now = clock()
        if (!bak.exists() || now - bak.lastModified() !in 0 until BAK_AGE) write(bak, text)
        val day = File(dir, "$DAY${now / 86_400_000L}.json")
        if (!day.exists()) {
            write(day, text)
            days().dropLast(DAYS).forEach { it.delete() }
        }
    }

    private fun read(f: File): World? = runCatching { json.decodeFromString(World.serializer(), f.readText()) }.getOrNull()

    private fun putAside() {
        if (main.exists() && main.length() > 0 && read(main) == null) { broken.delete(); main.renameTo(broken) }
    }

    /** The daily copies, the oldest first. */
    private fun days(): List<File> = dir.listFiles { f -> f.name.startsWith(DAY) && f.name.endsWith(".json") }.orEmpty()
        .sortedBy { it.name.removePrefix(DAY).removeSuffix(".json").toLongOrNull() ?: 0 }

    private fun write(to: File, text: String) {
        val side = if (to == main) tmp else File(dir, to.name + ".tmp")
        FileOutputStream(side).use { it.write(text.toByteArray()); it.flush(); it.fd.sync() }
        if (!side.renameTo(to)) throw java.io.IOException("can't rename ${side.name}")
    }

    companion object {
        const val BAK_AGE = 10 * 60_000L
        const val DAYS = 3
        private const val DAY = "road-day-"
    }
}
