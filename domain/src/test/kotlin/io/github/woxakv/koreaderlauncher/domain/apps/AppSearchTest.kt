package io.github.woxakv.koreaderlauncher.domain.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class AppSearchTest {

    private fun search(query: String, vararg labels: String): List<String> =
        searchByLabel(labels.toList(), query) { it }

    @Test
    fun `an empty query lists everything in alphabetical order, ignoring case`() {
        assertEquals(
            listOf("calendar", "Clock", "KOReader", "zebra"),
            search("", "zebra", "KOReader", "Clock", "calendar"),
        )
    }

    @Test
    fun `accented labels sort next to their unaccented letter`() {
        assertEquals(
            listOf("Eagle", "Écran", "Files"),
            search("", "Files", "Écran", "Eagle"),
        )
    }

    @Test
    fun `a query keeps only labels containing it, ignoring case`() {
        assertEquals(
            listOf("KOReader", "Reading stats"),
            search("rEaD", "Reading stats", "Clock", "KOReader", "Vocabulary"),
        )
    }

    @Test
    fun `a query without accents finds accented labels and the reverse`() {
        assertEquals(listOf("Écran", "Météo"), search("e", "Météo", "Écran", "Maps"))
        assertEquals(listOf("Ecran"), search("écr", "Ecran", "Files"))
    }

    @Test
    fun `spaces, dots and dashes are ignored on both sides`() {
        assertEquals(listOf("K-9 Mail"), search("k9m", "K-9 Mail", "Maps"))
        assertEquals(listOf("YouTube"), search("you tube", "YouTube", "Maps"))
        assertEquals(listOf("A.Notes"), search("anotes", "A.Notes", "Maps"))
    }

    @Test
    fun `surrounding whitespace in the query is ignored`() {
        assertEquals(listOf("Clock"), search("  clo ", "Clock", "Maps"))
    }

    @Test
    fun `a query that matches nothing gives an empty list`() {
        assertEquals(emptyList<String>(), search("xyz", "Clock", "Maps"))
    }
}
