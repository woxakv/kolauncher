package io.github.woxakv.koreaderlauncher.domain.appearance

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FontSettingsTest {

    private val serif = FontRef.Added("serif")
    private val script = FontRef.Added("script")
    private val fonts = FontSettings(
        fonts = listOf(CustomFont("serif", "Serif"), CustomFont("script", "Script")),
        default = serif,
        roles = mapOf(TextRole.QUOTE to script, TextRole.CAPTION to FontRef.System),
    )
    private val bothThere = setOf("serif", "script")

    @Test
    fun `a role without its own font uses the Default font`() {
        assertEquals("serif", fonts.resolve(TextRole.BODY, bothThere))
    }

    @Test
    fun `a role uses its own font, and the system font can be picked explicitly`() {
        assertEquals("script", fonts.resolve(TextRole.QUOTE, bothThere))
        assertNull(fonts.resolve(TextRole.CAPTION, bothThere))
    }

    @Test
    fun `a widget's font wins over the role and the Default`() {
        assertEquals("serif", fonts.resolve(TextRole.QUOTE, bothThere, override = serif))
        assertNull(fonts.resolve(TextRole.BODY, bothThere, override = FontRef.System))
    }

    @Test
    fun `a font whose file is missing is passed over`() {
        assertEquals("serif", fonts.resolve(TextRole.QUOTE, setOf("serif")))
        assertEquals("script", fonts.resolve(TextRole.QUOTE, bothThere, override = FontRef.Added("deleted")))
        assertNull(fonts.resolve(TextRole.BODY, emptySet()))
    }

    @Test
    fun `a new font gets a name no other font has`() {
        val added = fonts.added("new", "serif")

        assertEquals(CustomFont("new", "serif 2"), added.fonts.last())
    }

    @Test
    fun `renaming keeps names unique and ignores a blank name`() {
        assertEquals("Serif 2", fonts.renamed("script", " Serif ").fonts.last().name)
        assertEquals("Script", fonts.renamed("script", "  ").fonts.last().name)
    }

    @Test
    fun `removing a font sends the places that used it back to the Default`() {
        val removed = fonts.removed("serif").removed("script")

        assertEquals(emptyList<CustomFont>(), removed.fonts)
        assertEquals(FontRef.System, removed.default)
        assertEquals(mapOf(TextRole.CAPTION to FontRef.System), removed.roles)
    }

    @Test
    fun `a role given no font follows the Default again`() {
        assertNull(fonts.withRole(TextRole.QUOTE, null).roles[TextRole.QUOTE])
    }

    @Test
    fun `a widget size scales the widget's built-in sizes for that role`() {
        val overrides = WidgetTextOverrides(sizes = mapOf(TextRole.QUOTE to 21))

        assertEquals(1.5f, overrides.sizeFactor(ReadingWidgetKind.HIGHLIGHT_OF_THE_DAY, TextRole.QUOTE))
        assertEquals(1f, overrides.sizeFactor(ReadingWidgetKind.HIGHLIGHT_OF_THE_DAY, TextRole.CAPTION))
    }

    @Test
    fun `stepping a widget's size starts from the built-in one and stays in range`() {
        val kind = ReadingWidgetKind.HIGHLIGHT_OF_THE_DAY

        val bigger = WidgetTextOverrides().stepped(kind, TextRole.QUOTE, 2)
        assertEquals(16, bigger.sizes[TextRole.QUOTE])
        assertEquals(WidgetTextOverrides.MAX_SP, bigger.stepped(kind, TextRole.QUOTE, 99).sizes[TextRole.QUOTE])
        assertNull(bigger.withSize(TextRole.QUOTE, null).sizes[TextRole.QUOTE])
    }

    @Test
    fun `a widget's font for a role can be set and cleared`() {
        val set = WidgetTextOverrides().withFont(TextRole.QUOTE, script)
        assertEquals(mapOf(TextRole.QUOTE to script), set.fonts)
        assertEquals(WidgetTextOverrides(), set.withFont(TextRole.QUOTE, null))
    }
}
