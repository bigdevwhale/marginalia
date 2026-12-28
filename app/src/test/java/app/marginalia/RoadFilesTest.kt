package app.marginalia

import app.marginalia.data.RoadFiles
import app.marginalia.data.Store
import app.marginalia.domain.Day
import app.marginalia.domain.Settings
import app.marginalia.domain.World
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** The road survives whatever happens to its files (#9). */
class RoadFilesTest {
    @get:Rule val folder = TemporaryFolder()
    private val dayMs = 86_400_000L
    private var now = System.currentTimeMillis()
    private val dir: File get() = folder.root
    private fun files() = RoadFiles(dir, Store.JSON) { now }
    private fun road(steps: Int) = World(start = 20_800, days = mapOf(20_800L to Day(phone = steps)), settings = Settings(onboarded = true))
    private fun f(name: String) = File(dir, name)
    private fun steps() = files().load().world.steps(20_800)

    @Test fun nothingYet() {
        val r = files().load()
        assertEquals(World(), r.world)
        assertFalse(r.lost)
    }

    @Test fun savedAndRead() {
        files().save(road(5_000)); files().save(road(6_000))
        assertEquals(6_000, steps())
        assertFalse(f("road.json.tmp").exists())
    }

    /** The phone died: both files empty, as the old way of saving could leave them. A day's copy is still there. */
    @Test fun emptyFiles() {
        files().save(road(5_000))
        f("road.json").writeText(""); f("road.bak").writeText("")
        val r = files().load()
        assertEquals(5_000, r.world.steps(20_800))
        assertFalse(r.lost)
    }

    /** A bad road.json must not reach the copies, nor vanish. */
    @Test fun badMainStaysOutOfCopies() {
        files().save(road(5_000))
        f("road.json").writeText("{\"start\":20800,\"da")
        assertEquals(5_000, steps())
        assertTrue(f("road-broken.json").exists())
        now += 60_000 // the copy is still fresh enough to be left alone
        files().save(road(7_000))
        f("road.json").writeText("")
        assertEquals("the copy is whole", 5_000, steps())
    }

    @Test fun nothingReadable() {
        f("road.json").writeText("{\"start\":20"); f("road.bak").writeText("")
        val r = files().load()
        assertTrue(r.lost)
        assertEquals(-1L, r.world.start)
        assertEquals("{\"start\":20", f("road-broken.json").readText())
    }

    /** An empty new road in road.json doesn't hide the walked one in a copy. */
    @Test fun walkedRoadWins() {
        files().save(road(5_000))
        f("road.json").writeText("{}")
        assertEquals(5_000, steps())
    }

    @Test fun copiesByDay() {
        for (i in 1..6) { files().save(road(i * 1_000)); now += dayMs }
        assertEquals(3, dir.listFiles()!!.count { it.name.startsWith("road-day-") })
        f("road.json").delete(); f("road.bak").delete()
        assertEquals("the newest day", 6_000, steps())
    }

    /** Files of 1.2.1 are read as they are. */
    @Test fun oldFiles() {
        f("road.bak").writeText(Store.JSON.encodeToString(World.serializer(), road(4_000)))
        assertEquals(4_000, steps())
    }

    @Test fun onlyRoadsAreRestored() {
        assertNull(Store.parse("{}"))
        assertNull(Store.parse("{\"mail\":[1],\"version\":3}"))
        assertNull(Store.parse("not json"))
        val w = road(5_000)
        assertEquals(w, Store.parse(Store.JSON.encodeToString(World.serializer(), w)))
    }
}
