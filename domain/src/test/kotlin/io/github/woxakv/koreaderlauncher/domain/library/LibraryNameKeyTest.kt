package io.github.woxakv.koreaderlauncher.domain.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class LibraryNameKeyTest {

    @Test
    fun `names differing only in case, punctuation or spacing are the same`() {
        val key = libraryNameKey("J. R. R. Tolkien")

        listOf("j.r.r. tolkien", "JRR  Tolkien", " J R R Tolkien ").forEach {
            assertEquals(it, key, libraryNameKey(it))
        }
        assertEquals(libraryNameKey("The Wheel of Time"), libraryNameKey("the wheel-of-time!"))
    }

    @Test
    fun `a different word order is a different name`() {
        assertNotEquals(libraryNameKey("Le Guin, Ursula"), libraryNameKey("Ursula Le Guin"))
    }

    @Test
    fun `composed and decomposed accents are the same, accented and plain letters are not`() {
        assertEquals(libraryNameKey("Zoë"), libraryNameKey("Zoë"))
        assertNotEquals(libraryNameKey("Zoë"), libraryNameKey("Zoe"))
    }

    @Test
    fun `a name of only punctuation still tells itself apart`() {
        assertNotEquals(libraryNameKey("?"), libraryNameKey("!"))
    }
}
