package app.marginalia

import app.marginalia.domain.Hero
import app.marginalia.domain.Lang
import app.marginalia.domain.g
import app.marginalia.domain.tr
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test

class TextTest {
    @After fun reset() { Hero.female = false; Lang.ru = true }

    @Test fun `gender marks pick a side and leave other braces alone`() {
        val s = "{Беглец прошёл|Беглянка прошла} мимо, страж вспомнил: {sin}."
        Hero.female = false
        assertEquals("Беглец прошёл мимо, страж вспомнил: {sin}.", g(s))
        Hero.female = true
        assertEquals("Беглянка прошла мимо, страж вспомнил: {sin}.", g(s))
        assertEquals("ей", g("{ему|ей}"))
        assertEquals("а", g("{|а}"))
    }

    @Test fun `tr resolves marks in both languages`() {
        Hero.female = true
        Lang.ru = false
        assertEquals("let her by", tr("{его|её}", "let {him|her} by"))
    }
}
