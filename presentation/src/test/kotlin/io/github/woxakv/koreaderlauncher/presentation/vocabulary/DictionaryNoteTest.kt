package io.github.woxakv.koreaderlauncher.presentation.vocabulary

import android.content.Context
import android.content.res.Resources
import androidx.test.core.app.ApplicationProvider
import io.github.woxakv.koreaderlauncher.domain.model.SkipReason
import io.github.woxakv.koreaderlauncher.domain.model.SkippedDictionary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class DictionaryNoteTest {

    private val resources: Resources get() = ApplicationProvider.getApplicationContext<Context>().resources

    @Test
    fun `no skipped folder means no note`() {
        assertNull(skippedDictionariesNote(resources, emptyList()))
        assertEquals("No definition found", noDefinitionText(resources, emptyList()))
    }

    @Test
    fun `each skipped folder is named with its reason`() {
        val skipped = listOf(
            SkippedDictionary("Oxford", SkipReason.FolderName),
            SkippedDictionary("dict-fr-fr", SkipReason.NoIfoFile),
        )
        val note = "Not used:\nOxford: the folder name is not dict-xx-xx or wikdict-xx-xx\ndict-fr-fr: it has no .ifo file"

        assertEquals(note, skippedDictionariesNote(resources, skipped))
        assertEquals("No definition found\n\n$note", noDefinitionText(resources, skipped))
    }
}
