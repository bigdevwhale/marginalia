package app.marginalia

import app.marginalia.domain.Hero
import app.marginalia.domain.Lang
import app.marginalia.domain.Path
import app.marginalia.domain.Story
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CrimeTest {
    private val dir = File("src/main/assets/story")
    private val story = Story.parse(
        listOf("hell1", "hell2", "purgatory", "paradise").map { File(dir, "$it.json").readText() },
        File(dir, "sins.json").readText(), File(dir, "crimes.json").readText(),
    )

    @After fun reset() { Hero.crime = ""; Hero.female = false; Lang.ru = true }

    private fun finale() = story.gateText(story.of("s10").gate.text, "s10", 0L)

    @Test fun `no crime chosen keeps the off-key song`() {
        Lang.ru = true
        val t = finale()
        assertTrue(t, t.startsWith("«Пел в церкви фальшиво»"))
        assertFalse(t, '{' in t)
    }

    @Test fun `the chosen crime is read at the end and never by the guardians`() {
        Lang.ru = true; Hero.female = true; Hero.crime = "goose"
        val t = finale()
        assertTrue(t, t.startsWith("«Дразнила соседского гуся»"))
        assertTrue(t, "гусь" in t)
        assertFalse(t, '{' in t)
        assertEquals(7, story.crimes.size)
        val own = story.crime()!!.line.text
        for (s in Path.STAGES) for (start in 0L..40L) assertFalse(story.sin(s.id, start) == own)
    }

    @Test fun `every crime reads cleanly in both languages and genders`() {
        for (c in story.crimes) for (ru in listOf(true, false)) for (f in listOf(false, true)) {
            Lang.ru = ru; Hero.female = f; Hero.crime = c.id
            val t = finale()
            assertFalse("${c.id} $ru $f: $t", '{' in t || '|' in t)
        }
    }
}
