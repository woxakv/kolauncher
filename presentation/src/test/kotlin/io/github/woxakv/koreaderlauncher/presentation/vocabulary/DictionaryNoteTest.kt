package io.github.woxakv.koreaderlauncher.presentation.vocabulary

import io.github.woxakv.koreaderlauncher.domain.model.SkippedDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DictionaryNoteTest {

    @Test
    fun `no skipped folder means no note`() {
        assertNull(skippedDictionariesNote(emptyList()))
        assertEquals(NO_DEFINITION, noDefinitionText(null))
    }

    @Test
    fun `each skipped folder is named with its reason`() {
        val note = skippedDictionariesNote(
            listOf(
                SkippedDictionary("Oxford", "the folder name is not dict-xx-xx or wikdict-xx-xx"),
                SkippedDictionary("dict-fr-fr", "it has no .ifo file"),
            ),
        )

        assertEquals(
            "Not used:\nOxford: the folder name is not dict-xx-xx or wikdict-xx-xx\ndict-fr-fr: it has no .ifo file",
            note,
        )
        assertEquals("$NO_DEFINITION\n\n$note", noDefinitionText(note))
    }
}
