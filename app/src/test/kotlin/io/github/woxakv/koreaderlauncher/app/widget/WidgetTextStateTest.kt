package io.github.woxakv.koreaderlauncher.app.widget

import androidx.datastore.preferences.core.mutablePreferencesOf
import io.github.woxakv.koreaderlauncher.domain.appearance.FontRef
import io.github.woxakv.koreaderlauncher.domain.appearance.TextRole
import io.github.woxakv.koreaderlauncher.domain.appearance.WidgetTextOverrides
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetTextStateTest {

    @Test
    fun `a widget with nothing stored follows the global look`() {
        assertEquals(WidgetTextOverrides(), mutablePreferencesOf().toTextOverrides())
    }

    @Test
    fun `fonts and sizes are read back as stored, and cleared ones are gone`() {
        val state = mutablePreferencesOf()
        val overrides = WidgetTextOverrides(
            fonts = mapOf(TextRole.QUOTE to FontRef.Added("a"), TextRole.CAPTION to FontRef.System),
            sizes = mapOf(TextRole.QUOTE to 20),
        )

        state.putTextOverrides(overrides)
        assertEquals(overrides, state.toTextOverrides())

        state.putTextOverrides(WidgetTextOverrides())
        assertEquals(WidgetTextOverrides(), state.toTextOverrides())
    }
}
