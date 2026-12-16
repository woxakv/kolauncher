package io.github.woxakv.koreaderlauncher.presentation.language

import androidx.test.core.app.ApplicationProvider
import io.github.woxakv.koreaderlauncher.domain.navigation.NavTab
import io.github.woxakv.koreaderlauncher.domain.page.PagePreset
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "fr")
class ResourceNamesTest {

    private val names = ResourceNames(ApplicationProvider.getApplicationContext())

    @Test
    fun `Pages created in French are named in French`() {
        assertEquals("Accueil", names.home())
        assertEquals("Page 2", names.page(2))
        assertEquals("Lecture", names.preset(PagePreset.READING_DASHBOARD))
        assertEquals("Ouvrir Bibliothèque", names.openScreen(NavTab.LIBRARY))
    }
}
